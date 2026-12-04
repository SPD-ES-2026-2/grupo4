# 6. Testes Unitarios e Validacao Automatizada

Este documento apresenta a estrategia de testes automatizados do **OrdemSync**, o inventario completo das suites **JUnit 5** (modulos Java 21) e **Vitest + React Testing Library** (`os-web`), bem como os comandos de execucao e verificacao de qualidade.

---

## 6.1 Estrategia de Testes 100% Offline

Um principio arquitetural central do projeto e que toda a bateria de testes automatizados execute de forma **deterministica e 100% offline**, sem exigir servidores MongoDB ou Redis em execucao no ambiente de CI ou na maquina do avaliador:

- **`os-core-orm`**: utiliza instancias descartaveis de SQLite em memoria (`Database.abrirEmMemoria()` com `jdbc:sqlite::memory:` e `PRAGMA foreign_keys = ON`), recriando todas as tabelas via ORMLite em `@BeforeEach` e encerrando a conexao em `@AfterEach`.
- **`os-desktop`**: testa integralmente a camada de servicos (`*DesktopService`, `DashboardDesktopService` e `ExportadorOSService`) sobre SQLite em memoria, verificando atomicidade com `EventoOutbox`, consolidacao de indicadores do dashboard e serializacao JSON/XML sem depender da thread grafica JavaFX.
- **`os-api`**: valida servicos ODM e agregacoes (`MongoTemplate`) com **Mockito** (`@ExtendWith(MockitoExtension.class)`), valida contratos HTTP, negociacao JSON/XML (`Accept: application/xml`), Jakarta Validation e erros RFC 9457 (`ProblemDetail`) com **`@WebMvcTest` + `MockMvc`**, e mantem `ordemsync.redis.publicacao-habilitada=false` em `os-api/src/test/resources/application.properties`.
- **`os-integrador`**: combina SQLite em memoria (para `OutboxRepositorio`, `MapeamentoIdRepositorio` e `OrdemServicoRepositorio`) com implementacoes falsas em memoria de `PublicadorEventos`, `DestinoApi*` e `DestinoTelemetriaSincronizacao`, validando o ciclo completo ORM -> ODM, sync reverso ODM -> ORM e bloqueio anti-loop SHA-256.
- **`os-web`**: executa **Vitest 5** com ambiente `jsdom` e **React Testing Library**, interceptando `fetch` via `vi.spyOn(globalThis, "fetch")` para validar formatacao BRL, badges de status, ficha tecnica dinamica, revisoes de orcamento e fluxo completo de aprovacao/revisao pelo cliente.

---

## 6.2 Cobertura JUnit 5 por Modulo Java

### 6.2.1 `os-core-orm` (Persistencia Relacional ORMLite + SQLite)

| Classe de Teste | Escopo Validado |
| :--- | :--- |
| `ClienteRepositorioTest` | CRUD completo de clientes, unicidade de documento (CPF/CNPJ) e busca por filtro textual. |
| `AtivoRepositorioTest` | Relacionamento 1:N (`Cliente -> Ativo`), chave estrangeira `cliente_id`, unicidade de identificador e filtros. |
| `TecnicoRepositorioTest` | CRUD de tecnicos, unicidade de registro profissional e listagem de ativos. |
| `CatalogoEItemOrdemServicoRepositorioTest` | Relacionamento N:M (`OrdemServico <-> CatalogoItem` via `ItemOrdemServico`), calculo de subtotal e recalculo automatico de `OrdemServico.valorTotal`. |
| `OrdemServicoLaudoRepositorioTest` | Geracao sequencial de protocolo `OS-2026-NNNN`, relacionamento 1:1 unico com `LaudoTecnico` (restricao `UNIQUE`) e remocao controlada. |
| `OrdemServicoMaquinaEstadosTest` | Transicoes validas da maquina de estados (`ABERTA -> EM_DIAGNOSTICO -> AGUARDANDO_APROVACAO -> EM_EXECUCAO -> CONCLUIDA`), preenchimento de `concluidaEm` e rejeicao de transicoes proibidas. |
| `OrdemServicoDecisaoClienteTest` | Metodo `aplicarDecisaoCliente(Long osId, boolean aprovado, String comentario)`: transicao `AGUARDANDO_APROVACAO -> EM_EXECUCAO` (aprovado) ou `EM_DIAGNOSTICO` (revisao), gravacao de `aprovadaPeloCliente`/`comentarioCliente` e rejeicao fora do estado adequado. |
| `OutboxRepositorioTest` | Registro de eventos `PENDENTE`, marcacao `ENVIADO`, contagem de tentativas e transicao para `ERRO` ao atingir limite. |

### 6.2.2 `os-desktop` (Servicos Offline-First, Exportacao e Dashboard)

| Classe de Teste | Escopo Validado |
| :--- | :--- |
| `ClienteDesktopServiceTest` | Validacao de campos, gravacao no SQLite e enfileiramento no `EventoOutbox`. |
| `AtivoDesktopServiceTest` | Vinculacao obrigatoria a cliente existente e registro de eventos outbox. |
| `TecnicoDesktopServiceTest` | Manutencao de tecnicos e eventos outbox correspondentes. |
| `CatalogoDesktopServiceTest` | CRUD transacional de pecas/servicos gravando `CATALOGO` na fila outbox. |
| `OrdemServicoDesktopServiceTest` | Abertura atomica de OS + Outbox, emissao/atualizacao de `LaudoTecnico` 1:1 com inclusao no payload e validacao da maquina de estados. |
| `ExportadorOSServiceTest` | Exportacao completa da OS (cabecalho, cliente, ativo, tecnico, laudo 1:1 e itens N:M) para arquivos JSON e XML bem formados. |
| `DashboardDesktopServiceTest` | Contagem consolidada dos 6 status, priorizacao de OS urgentes/altas ativas, exibicao de decisoes vindas da Web no SQLite (`aprovadaPeloCliente`) e indicador Online/Offline. |

### 6.2.3 `os-api` (REST, ODM Polimorfico, Migrador, Agregacoes e Telemetria)

| Classe de Teste | Escopo Validado |
| :--- | :--- |
| `FichaTecnicaPolimorfismoTest` | Serializacao e desserializacao polimorfica (`@TypeAlias` e `@JsonTypeInfo`) das 4 fichas (`ELETRONICO`, `VEICULO`, `PREDIAL_CLIMATIZACAO` e `SERVICO_GERAL` com Attribute Pattern) em JSON e XML. |
| `MigradorSchemaOSTest` | Migracao automatica e idempotente de documentos BSON e POJO legados (`versaoSchema = 1`) para `versaoSchema = 2`, promovendo Extended References e gravando evento `MIGRACAO_SCHEMA`. |
| `RevisaoOrcamentoServiceTest` | Computed Pattern (`valorTotalPecas`, `valorTotalServicos`, `valorTotalGeral`) e geracao de snapshots imutaveis `v1 -> v2 -> v3` em `historicoRevisoes[]`. |
| `MetricasOrdensServiceTest` | Execucao dos pipelines de agregacao via `MongoTemplate` (`construirPipelineStatusEFaturamento` e `construirPipelineTaxaAprovacao`), validando totais por status, faturamento previsto excluindo canceladas, faturamento concluido, taxa de aprovacao e cenario de colecao vazia. |
| `PublicadorRedisReversoTest` | Garantia de desativacao da conexao Redis quando `ordemsync.redis.publicacao-habilitada=false` e montagem deterministica do envelope `EventoCrud` com hash SHA-256. |
| `OrdemServicoServiceTest` | Criacao com Extended References, busca por protocolo com migracao v1 -> v2, atualizacao de ficha/status e `registrarAprovacaoCliente` (gravando `AprovacaoCliente`, `linhaDoTempo[]` e acionando `PublicadorEventoReverso`). |
| `ClienteServiceTest`, `AtivoServiceTest`, `TecnicoServiceTest`, `InicializadorTemplatesCategoriaTest` | Regras de negocio de cadastros, prevencao de duplicidade e carga idempotente dos 4 templates padrao. |
| `OrdemServicoControllerTest` | Endpoints REST `/api/v1/ordens-servico` via `MockMvc`, negociacao `Accept: application/xml`, `PUT /{id}/itens`, `GET /{id}/revisoes`, `PATCH /{id}/ficha-tecnica`, `PATCH /{id}/status`, `PATCH /{id}/aprovacao-cliente`, `GET /metricas` e erros HTTP 409 `ProblemDetail`. |
| `SincronizacaoControllerTest` | Endpoints `POST /api/v1/sincronizacoes` e `GET /api/v1/sincronizacoes` em JSON e XML via `MockMvc`. |
| `ClienteControllerTest`, `AtivoControllerTest`, `CatalogoItemControllerTest`, `TemplateCategoriaControllerTest` | Contratos REST, codigos HTTP 200/201/204/400/404/409 e suporte JSON/XML. |

### 6.2.4 `os-integrador` (Canais Redis, Anti-Loop SHA-256 e Sync Reverso)

| Classe de Teste | Escopo Validado |
| :--- | :--- |
| `ClienteCanonicoTest`, `OrdemServicoCanonicaTest` | Traducao SQLite -> Canonico, calculo de hash SHA-256 e serializacao JSON. |
| `MapeamentoIdRepositorioTest` | Persistencia e consulta bidirecional por `idSql` e `idMongo` na tabela `mapeamento_ids`. |
| `AntiLoopHashServiceTest` | Determinismo SHA-256 independente da ordem das chaves JSON, bloqueio de retorno a propria origem e bloqueio de eco por hash identico. |
| `MonitorOutboxServiceTest` | Drenagem de eventos pendentes para canais Redis, enriquecimento de IDs correlacionados e controle de retries ate marcacao `ERRO`. |
| `SincronizadorClienteTest`, `SincronizadorAtivoTest`, `SincronizadorTecnicoTest`, `SincronizadorCatalogoTest`, `SincronizadorOsOrmParaOdmTest` | Upsert idempotente ORM -> ODM, correlacao de chaves estrangeiras e prevencao de eco. |
| `SincronizadorOsOdmParaOrmTest` | Consumo do canal reverso `ordemsync:os:odm-para-orm`, localizacao de `idSql` via `MapeamentoId`, atualizacao no SQLite via `aplicarDecisaoCliente` **sem gerar novo `EventoOutbox`**, bloqueio de reenvio duplicado (anti-loop SHA-256) e postagem de telemetria (`direcao=ODM_PARA_ORM`, `latenciaMs`, `hashConteudo`) em `/api/v1/sincronizacoes`. |

---

## 6.3 Cobertura Vitest + React Testing Library (`os-web`)

| Arquivo de Teste | Cenarios Cobertos |
| :--- | :--- |
| `src/lib/api.test.ts` | Formatacao monetaria BRL (`formatarMoedaBrl` para zero, centavos e valores altos), tratamento de `ProblemDetail` (`ErroApi`), e integracao tipada com clientes, ativos, templates, catalogo, OS, revisoes, `PATCH /aprovacao-cliente`, `GET /metricas` e `GET /sincronizacoes`. |
| `src/components/BadgeStatusOS.test.tsx` | Renderizacao dos 6 status oficiais (`ABERTA`, `EM_DIAGNOSTICO`, `AGUARDANDO_APROVACAO`, `EM_EXECUCAO`, `CONCLUIDA`, `CANCELADA`), conferindo rotulo em pt-BR e classes de cor padronizadas. |
| `src/components/FormularioFichaDinamica.test.tsx` | Adaptacao dinamica de campos para `ELETRONICO`, `VEICULO`, `PREDIAL_CLIMATIZACAO` e `SERVICO_GERAL` (Attribute Pattern com checklist do template e adicao dinamica de atributos `chave / valor / unidade`). |
| `src/components/HistoricoRevisoes.test.tsx` | Exibicao da evolucao de revisoes `v1 -> v2` formatada em BRL, itens snapshot e estado vazio. |
| `src/components/PortalAcompanhamentoCliente.test.tsx` | Fluxo completo do portal mobile-first: carregamento por protocolo, exibicao de valores em BRL, ficha tecnica e itens, clique em **Aprovar Orcamento** (chamada `PATCH /aprovacao-cliente` com `aprovado: true` e transicao do badge para `Em Execucao`) e clique em **Solicitar Revisao** (`aprovado: false` e transicao para `Em Diagnostico`). |

---

## 6.4 Execucao e Reproducao dos Resultados

### Modulos Java (JUnit 5 + Javadoc)

```bash
# Compilar e executar toda a suite JUnit 5 multi-modulo (100% offline)
mvn clean test

# Validar construcao de toda a documentacao Javadoc em pt-BR
mvn javadoc:javadoc
```

### Portal Web (`os-web` — Vitest + ESLint + Next.js Build)

```bash
cd os-web
npm test
npm run lint
npm run build
```
