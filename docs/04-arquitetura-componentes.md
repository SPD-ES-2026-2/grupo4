# 4. Arquitetura de Componentes, Maquina de Estados, Migrador de Schema e Integracao

Este documento detalha a arquitetura de componentes do **OrdemSync** apos a conclusao do nucleo de Ordens de Servico, Laudo Tecnico 1:1, evolucao de esquema ODM (`versaoSchema` v1 para v2), drenagem periodica do *Transactional Outbox* e painel Kanban interativo.

## 4.1 Visao Geral de Componentes

O sistema e composto por cinco modulos desacoplados que cooperam por meio de persistencia local (SQLite), mensageria assincrona (Redis Pub/Sub) e API REST com negociacao JSON/XML (Spring Boot 4.2 + MongoDB):

| Modulo | Tecnologia Principal | Responsabilidade Arquitetural |
| :--- | :--- | :--- |
| `os-core-orm` | Java 21, ORMLite, SQLite | Entidades relacionais (`Cliente`, `Ativo`, `Tecnico`, `OrdemServico`, `LaudoTecnico`, `EventoOutbox`), gerador de protocolo `OS-2026-NNNN`, maquina de estados e suporte transacional (`Database.executarEmTransacao`). |
| `os-desktop` | JavaFX 21 MVC | Aplicativo de balcao 100% *offline-first* com tela principal de Ordens de Servico, filtro por status/protocolo, modal de Laudo Tecnico 1:1 e gravacao atomica na tabela `eventos_outbox`. |
| `os-api` | Spring Boot 4.2, Jackson 3, Spring Data MongoDB | API REST `/api/v1/*` com `OrdemServicoDocumento` (Extended References, ficha tecnica polimorfica, laudo embutido e `linhaDoTempo[]`), `MigradorSchemaOS` (v1 -> v2) e erros RFC 9457 (`ProblemDetail`). |
| `os-integrador` | Java 21, Lettuce 7.9, `HttpClient` | `MonitorOutboxService` (poller com controle de retries), modelos canonicos, `AntiLoopHashService` (SHA-256), `SincronizadorOsOrmParaOdm` no canal `ordemsync:os:orm-para-odm` e tabela `mapeamento_ids`. |
| `os-web` | Next.js 16.5, React 19, TypeScript, Tailwind CSS | Portal responsivo com `/painel` (Quadro Kanban agrupado por status, drag-and-drop validado, filtros por categoria/protocolo e `FormularioFichaDinamica` guiado por `TemplateCategoriaDocumento`). |

![Diagrama de Componentes](diagramas/componentes.png)

Codigo fonte do diagrama: [componentes.puml](diagramas/componentes.puml).

## 4.2 Nucleo Relacional: Ordem de Servico, Maquina de Estados e Laudo 1:1

No modulo `os-core-orm`, `OrdemServico` centraliza o atendimento mantendo tres relacionamentos **1:N** (`cliente_id`, `ativo_id` e `tecnico_id` opcional) e um relacionamento **1:1 unico** com `LaudoTecnico` (garantido no esquema SQLite pela restricao `UNIQUE` em `laudos_tecnicos.ordem_servico_id`).

O protocolo e gerado sequencialmente por `OrdemServicoRepositorio.gerarProximoProtocolo()` no padrao `OS-2026-NNNN` (ex.: `OS-2026-0001`). As transicoes de ciclo de vida sao controladas pela maquina de estados em `StatusOrdemServico`:

| Status Atual | Proximos Status Permitidos | Observacao |
| :--- | :--- | :--- |
| `ABERTA` | `EM_DIAGNOSTICO`, `CANCELADA` | Estado inicial na abertura |
| `EM_DIAGNOSTICO` | `AGUARDANDO_APROVACAO`, `EM_EXECUCAO`, `CANCELADA` | Permite execucao direta sem orcamento |
| `AGUARDANDO_APROVACAO` | `EM_EXECUCAO`, `EM_DIAGNOSTICO`, `CANCELADA` | Permite retorno a diagnostico |
| `EM_EXECUCAO` | `CONCLUIDA`, `AGUARDANDO_APROVACAO`, `CANCELADA` | Ao concluir, preenche `concluidaEm` |
| `CONCLUIDA` | Nenhum | Estado terminal |
| `CANCELADA` | Nenhum | Estado terminal |

No `os-desktop`, o `OrdemServicoDesktopService` encapsula toda criacao/edicao de OS e emissao/edicao de `LaudoTecnico` dentro de `Database.executarEmTransacao(...)`, garantindo que a gravacao da entidade e a insercao do `EventoOutbox` ocorram de maneira atomica no SQLite.

## 4.3 Nucleo ODM: Extended References, Schema Versioning e Endpoints REST

Na colecao `ordens_servico` do MongoDB (`OrdemServicoDocumento`, `@TypeAlias("ordem_servico")`), tres padroes de modelagem documental trabalham em conjunto:

1. **Extended Reference Pattern**: embute `ClienteResumo`, `AtivoResumo` e `TecnicoResumo` com os campos necessarios para renderizar cartoes do Kanban sem executar multiplos `$lookup`.
2. **Polimorfismo e Subdocumentos**: reutiliza a hierarquia `FichaTecnicaBase` (`@TypeAlias`) da Fatia 2, embute `LaudoTecnicoEmbutido` (1:1) e registra toda alteracao relevante no vetor `linhaDoTempo[]` (`EventoLinhaTempo`).
3. **Schema Versioning (`versaoSchema = 2`) com `MigradorSchemaOS`**: componente registrado como `AbstractMongoEventListener<OrdemServicoDocumento>` (`onAfterLoad` + `onAfterConvert`) e invocado no `OrdemServicoService`. Ao ler documentos legados `versaoSchema = 1` (com campos planos como `clienteId`/`clienteNome`, `ativoDescricao` ou `descricaoProblema`, e sem `prioridade` ou `linhaDoTempo`), converte automaticamente para a estrutura v2 em memoria, acrescentando um evento auditavel `MIGRACAO_SCHEMA` na linha do tempo de forma idempotente.

Endpoints expostos por `OrdemServicoController` em `/api/v1/ordens-servico` (com negociacao JSON/XML):

- `GET /api/v1/ordens-servico` (filtros opcionais `status`, `categoria` e `protocolo`)
- `GET /api/v1/ordens-servico/{id}`
- `GET /api/v1/ordens-servico/protocolo/{codigo}`
- `POST /api/v1/ordens-servico`
- `PUT /api/v1/ordens-servico/{id}`
- `PATCH /api/v1/ordens-servico/{id}/ficha-tecnica`
- `PATCH /api/v1/ordens-servico/{id}/status`
- `PATCH /api/v1/ordens-servico/{id}/aprovacao-cliente` (grava `AprovacaoCliente`, anexa em `linhaDoTempo[]` e publica evento reverso no canal `ordemsync:os:odm-para-orm`)
- `PUT /api/v1/ordens-servico/{id}/itens` e `GET /api/v1/ordens-servico/{id}/revisoes`
- `GET /api/v1/ordens-servico/metricas` (Aggregation Pipeline via `MongoTemplate` retornando totais por status, faturamento previsto, faturamento concluido e taxa de aprovacao)
- `POST` e `GET /api/v1/sincronizacoes` (telemetria ORM <-> ODM com `idSql`, `idMongo`, hash anti-loop e latencia em ms)
- `DELETE /api/v1/ordens-servico/{id}`

## 4.4 Modelo Canonico, MonitorOutboxService e Sincronizacao ORM para ODM

Para transportar ordens de servico e seus laudos 1:1 do SQLite para o MongoDB sem acoplar os esquemas, o `os-integrador` utiliza `OrdemServicoCanonica` (com a subestrutura `LaudoCanonico`) encapsulada em `EventoCrud`.

1. **Poller com Retries (`MonitorOutboxService`)**: consulta `OutboxRepositorio.listarPendentes()` periodicamente. Para eventos `ORDEM_SERVICO`, reconstroi `OrdemServicoCanonica.dePayloadOutbox(...)`, enriquece os IDs MongoDB de cliente, ativo e tecnico a partir de `MapeamentoIdRepositorio`, publica no canal Redis `ordemsync:os:orm-para-odm` e marca o registro como `ENVIADO`. Em caso de falha (ex.: Redis indisponivel), incrementa `tentativas` via `OutboxRepositorio.registrarFalhaEnvio(...)` e marca como `ERRO` ao atingir o limite de retries.
2. **Consumidor e Upsert Idempotente (`SincronizadorOsOrmParaOdm`)**: acionado por `AssinanteOsOrmParaOdmRedis`, verifica bloqueio anti-loop SHA-256 via `AntiLoopHashService`, localiza o documento remoto pelo `MapeamentoId` ou por `GET /api/v1/ordens-servico/protocolo/{codigo}` via `OrdemServicoApiClient` (`java.net.http.HttpClient`), executa `POST` (criacao) ou `PUT` (atualizacao) e grava a correlacao `(idSql, idMongo, ultimoHash)` em `mapeamento_ids`.

![Diagrama do Modelo Canonico](diagramas/modelo-canonico.png)

Codigo fonte do diagrama: [modelo-canonico.puml](diagramas/modelo-canonico.puml).

### Fluxo Reverso ODM para ORM (Aprovacao do Cliente)

Quando o cliente acessa o portal publico `/acompanhar/[protocolo]` e aciona **Aprovar Orcamento** ou **Solicitar Revisao**, a `os-api` persiste o subdocumento `AprovacaoCliente`, registra o evento na `linhaDoTempo[]` e dispara o `PublicadorRedisReverso` no canal `ordemsync:os:odm-para-orm`. O `AssinanteOsOdmParaOrmRedis` aciona `SincronizadorOsOdmParaOrm`, que valida o hash SHA-256 no `AntiLoopHashService`, localiza o `idSql` no `MapeamentoIdRepositorio`, executa `OrdemServicoRepositorio.aplicarDecisaoCliente(...)` diretamente no SQLite (sem gerar novo `EventoOutbox`) e reporta a latencia medida em `POST /api/v1/sincronizacoes`.

![Diagrama de Sequencia de Integracao](diagramas/sequencia-integracao.png)

Codigo fonte do diagrama: [sequencia-integracao.puml](diagramas/sequencia-integracao.puml).

## 4.5 Painel Kanban e Formulario Dinamico (`os-web`)

A rota `/painel` (`PainelKanban.tsx`) agrupa as ordens nas seis colunas de status com a mesma paleta de badges do aplicativo JavaFX, oferecendo busca por protocolo/titulo, filtro por categoria, arrastar e soltar entre colunas com validacao de transicoes e modais de abertura e detalhamento com quatro abas (Resumo/Status, Ficha Tecnica, Laudo 1:1 e Linha do Tempo). O componente `FormularioFichaDinamica.tsx` adapta os campos exibidos ao `TemplateCategoriaDocumento` selecionado e disponibiliza edicao dinamica de pares `chave / valor / unidade` no modo `SERVICO_GERAL` (Attribute Pattern).
