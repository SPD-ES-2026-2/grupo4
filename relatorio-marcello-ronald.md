

## 1. Identificação

| Campo | Descrição |
| :--- | :--- |
| **Projeto** | OrdemSync, gestão e sincronização de ordens de serviço (SQLite offline-first, MongoDB e Redis) |
| **Instituição / Curso** | Instituto de Informática (INF), Universidade Federal de Goiás (UFG) |
| **Disciplina** | Software para Persistência de Dados |
| **Integrante** | `Marcello Ronald` |
| **Matrícula** | `202302618` |
| **Usuário GitHub** | `mronaldjs` |
| **Fatia entregue** | Fatia 3: núcleo de Ordens de Serviço e evolução de esquema |
| **Commits no `main`** | 7 commits, de `c721e03` a `0fff6c3` (hash final: **`0fff6c3`**) |

---

## 2. Resumo da contribuição

Fiquei responsável pela **Ordem de Serviço**, a entidade central do sistema. Montei a entidade no banco relacional, o documento equivalente no MongoDB, a API REST, o caminho que leva a OS do SQLite até o Mongo pelo Redis, as telas (desktop e web) e a documentação. Em vez de um commit único, dividi a entrega em 7 commits por camada, para o histórico ficar legível e dar para ver o tamanho do trabalho.

Pelo `git diff` entre `823cde5` e `0fff6c3`, foram 48 arquivos e 12.820 linhas adicionadas, nenhuma removida. Arquivos já idênticos aos do repositório (por exemplo `Database.java`, `IntegradorMain.java`, `api.ts`) e os diagramas `classes-orm` e `odm-mongo`, que a Fatia 2 já tinha subido, ficaram de fora para não gerar ruído no diff.

### Commits

| # | Hash | Camada | Mensagem |
| :-: | :--- | :--- | :--- |
| 1 | `c721e03` | ORM | `feat(os-orm): mapeia ordem de servico, laudo 1:1 e maquina de estados com testes` |
| 2 | `1fe4187` | ODM | `feat(os-odm): modela documento de OS com extended references, linha do tempo e migrador de schema v1->v2` |
| 3 | `d9579d4` | API | `feat(api-os): expoe CRUD de ordens de servico, ficha tecnica e status com DTOs, servico e testes` |
| 4 | `cb66d94` | Integrador | `feat(integrador-os): drena outbox e sincroniza OS ORM->ODM via Redis com forma canonica e anti-loop` |
| 5 | `a19291a` | Desktop | `feat(desktop-os): adiciona tela de ordens de servico e modal de laudo tecnico JavaFX` |
| 6 | `a560705` | Web | `feat(web-kanban): adiciona painel Kanban e formulario dinamico de ficha tecnica` |
| 7 | `0fff6c3` | Docs | `docs(os-core): documenta arquitetura de componentes, modelo canonico e diagramas de OS` |

---

## 3. Entregas por camada

### 3.1 Modelo relacional (`os-core-orm`)
- `OrdemServico` com chaves estrangeiras para `Cliente`, `Ativo` e `Tecnico` (relações 1:N), protocolo no formato `OS-2026-NNNN` e o método `transicionarStatus()`.
- `StatusOrdemServico` implementa a máquina de estados: `ABERTA → EM_DIAGNOSTICO → AGUARDANDO_APROVACAO → EM_EXECUCAO → CONCLUIDA`, e `CANCELADA` pode ser alcançada a partir dos estados intermediários. `CONCLUIDA` e `CANCELADA` são terminais, e ao concluir o campo `concluidaEm` é preenchido automaticamente.
- `LaudoTecnico` em relação 1:1 com a OS. A coluna `ordem_servico_id` é `unique`, então o próprio SQLite impede dois laudos para a mesma OS.
- Repositórios (`OrdemServicoRepositorio`, `LaudoTecnicoRepositorio`) com a geração sequencial do protocolo e consultas por status, protocolo, cliente, ativo e técnico.

### 3.2 Modelo documental e API (`os-api`)
- `OrdemServicoDocumento` usa três padrões de MongoDB: Extended Reference (`ClienteResumo`, `AtivoResumo`, `TecnicoResumo`), subdocumentos (`LaudoTecnicoEmbutido`, ficha técnica polimórfica, `linhaDoTempo[]`) e Schema Versioning (`versaoSchema = 2`).
- `MigradorSchemaOS`: um `AbstractMongoEventListener` que converte documentos antigos (v1) para o formato v2 na hora da leitura, sem script de migração em massa. Ele registra um evento `MIGRACAO_SCHEMA` na linha do tempo e pode rodar mais de uma vez sem efeito colateral.
- `OrdemServicoController` / `OrdemServicoService` em `/api/v1/ordens-servico`: CRUD, busca por protocolo, `PATCH` da ficha técnica e `PATCH` de status. Aceitam JSON e XML, erros no formato `ProblemDetail`, e uma transição de status inválida devolve `409`.

### 3.3 Integração Redis (`os-integrador`)
- `OrdemServicoCanonica` (com `LaudoCanonico`): o formato neutro que trafega entre os dois bancos, com hash SHA-256 determinístico.
- `MonitorOutboxService`: lê eventos `PENDENTE` do `eventos_outbox`, completa os IDs do Mongo via `MapeamentoIdRepositorio`, publica no Redis e marca `ENVIADO`. Se falha, incrementa `tentativas` e, ao chegar no limite (padrão 5), marca `ERRO`.
- `AssinanteOsOrmParaOdmRedis` + `SincronizadorOsOrmParaOdm`: escutam o canal `ordemsync:os:orm-para-odm`, evitam laço de sincronização com o anti-loop SHA-256 e fazem o upsert na API. Quando não há mapeamento de ID, consultam `GET .../protocolo/{codigo}` antes de decidir entre criar ou atualizar (`buscarIdPorProtocolo`).

### 3.4 Desktop (`os-desktop`)
- `OrdemServicoDesktopService` grava a OS (e o laudo) junto com o evento do outbox, na mesma transação (`Database.executarEmTransacao`).
- Tela de OS com filtro por status e protocolo, e modal próprio para o laudo técnico 1:1.

### 3.5 Web (`os-web`)
- `/painel` com `PainelKanban`: seis colunas de status, arrastar e soltar que respeita a máquina de estados, filtros por categoria e protocolo e modal de detalhes em abas (resumo, ficha, laudo, linha do tempo).
- `FormularioFichaDinamica`: o formulário muda conforme o template da categoria, com editor de pares chave/valor/unidade para `SERVICO_GERAL`.

### 3.6 Documentação
- `docs/04-arquitetura-componentes.md`, `docs/diagramas/componentes.puml` e `docs/diagramas/modelo-canonico.puml`.

---

## 4. Decisões de persistência

1. **Laudo separado no SQLite, embutido no Mongo.** No relacional, uma tabela própria com `UNIQUE` evita colunas nulas em OS recém-abertas e garante a relação 1:1 no esquema. No Mongo o laudo não tem vida independente da OS, então embuti-lo permite ler tudo numa consulta só.
2. **Outbox na mesma transação.** Gravar a OS e o evento de sincronização juntos impede o caso "OS salva, mas nunca sincronizada". Se o Redis cair, o outbox acumula e o poller drena depois, com consistência eventual e sem perda de dado.
3. **Migração sob demanda.** Atualizar o esquema do Mongo convertendo na leitura evita parar o sistema para migrar documentos antigos.
4. **Extended Reference.** Os cartões do Kanban precisam do nome do cliente, do ativo e do técnico. Embutir esse resumo evita `$lookup` a cada renderização, ao custo de duplicar alguns campos.
5. **Mesma máquina de estados em todo lugar.** Banco, API e Kanban seguem as mesmas transições, para o balcão offline e o portal não divergirem.

---

## 5. Testes

Contei 29 casos de teste (anotações `@Test`) nos 9 arquivos de teste Java do pacote:

| Módulo | Arquivo | Casos |
| :--- | :--- | :-: |
| `os-core-orm` | `OrdemServicoMaquinaEstadosTest` | 4 |
| `os-core-orm` | `OrdemServicoLaudoRepositorioTest` | 3 |
| `os-api` | `OrdemServicoControllerTest` | 6 |
| `os-api` | `OrdemServicoServiceTest` | 5 |
| `os-api` | `MigradorSchemaOSTest` | 3 |
| `os-desktop` | `OrdemServicoDesktopServiceTest` | 3 |
| `os-integrador` | `OrdemServicoCanonicaTest` | 1 |
| `os-integrador` | `MonitorOutboxServiceTest` | 2 |
| `os-integrador` | `SincronizadorOsOrmParaOdmTest` | 2 |

---

## 6. Dificuldades e aprendizados

- Na prática, um 1:1 se modela de um jeito no banco relacional e de outro no documental, e a mesma regra de negócio (a máquina de estados) precisa valer em todas as camadas.
- Dividir a entrega por camadas me fez pensar nas dependências. O `OrdemServico` do ORM já referencia classes de outras fatias, então a ordem de commit entre os membros importa.
