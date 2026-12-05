# 3. Divisao de Tarefas, Issues e Cronograma

Este documento organiza a distribuicao de responsabilidades entre os **5 integrantes** da equipe, o backlog estruturado em **issues** rastreaveis ao longo das 5 fatias verticais e o cronograma realista de execucao ao longo do semestre.

---

## 3.1 Papeis e Responsabilidades dos 5 Integrantes

Para evitar gargalos de integracao e garantir autonomia entre modulos com fronteiras bem definidas, cada integrante assumiu a titularidade de uma frente tecnica principal e atuou em revisoes cruzadas de pull requests:

| Integrante | Papel Principal | Modulos Titulares | Entregas Chave |
| :--- | :--- | :--- | :--- |
| **Integrante 1** | Arquiteto de Persistencia Relacional (ORM) | `os-core-orm`, `pom.xml` pai | Entidades ORMLite (`Cliente`, `Ativo`, `Tecnico`, `CatalogoItem`, `OrdemServico`, `ItemOrdemServico`, `LaudoTecnico`, `EventoOutbox`), `Database` transacional, maquina de estados, `aplicarDecisaoCliente` e testes SQLite em memoria. |
| **Integrante 2** | Desenvolvedor Desktop Offline-First (JavaFX MVC) | `os-desktop` | Casca MVC (`principal.fxml`, `estilo.css`), Dashboard inicial (cards por status, OS urgentes, indicador Online/Offline), CRUDs offline-first gravando no Outbox, modal de laudo 1:1 e `ExportadorOSService` (JSON/XML). |
| **Integrante 3** | Engenheiro Backend REST & MongoDB ODM | `os-api`, `docker-compose.yml` | Spring Boot 4.2 + Jackson 3 (JSON/XML), OpenAPI 3, `ProblemDetail` RFC 9457, polimorfismo `@TypeAlias` (4 fichas + Attribute Pattern), `MigradorSchemaOS` (v1 -> v2), revisoes imutaveis de orcamento, `MetricasOrdensService` (Aggregation Pipeline), telemetria `/api/v1/sincronizacoes` e `PublicadorRedisReverso`. |
| **Integrante 4** | Especialista em Integracao & Mensageria Assincrona | `os-integrador` | Conexao Lettuce 7.9 (Redis Pub/Sub), modelos canonicos (`ClienteCanonico`, `AtivoCanonico`, `TecnicoCanonico`, `CatalogoCanonico`, `OrdemServicoCanonica`), `MapeamentoId`, `AntiLoopHashService` (SHA-256), `MonitorOutboxService` com retries, `SincronizadorOsOrmParaOdm`, `SincronizadorOsOdmParaOrm` e `TelemetriaSincronizacaoApiClient`. |
| **Integrante 5** | Engenheiro Frontend Web, QA & Documentacao | `os-web`, `docs/` | Portal Next.js 16.5 + React 19 + Tailwind CSS (`/painel` Kanban com metricas reais, `/acompanhar/[protocolo]` mobile-first para aprovacao do cliente, `/sincronizacao` monitor ao vivo, `/catalogo`, `/clientes`, `/ativos`, `/templates`), suite Vitest + React Testing Library, diagramas PlantUML e consolidacao das 6 secoes oficiais. |

---

## 3.2 Backlog de Issues por Fatia Vertical

| Issue | Fatia | Titulo | Modulo(s) | Responsavel | Status |
| :--- | :---: | :--- | :--- | :--- | :---: |
| `#01` | 1 | Configurar monorepositorio Maven multi-modulo (Java 21) e Docker Compose (MongoDB 7 + Redis 7.4) | Raiz, `docker-compose.yml` | Integrante 1 & 3 | Concluida |
| `#02` | 1 | Implementar `Database`, `RepositorioGenerico`, `Cliente` e `EventoOutbox` no SQLite | `os-core-orm` | Integrante 1 | Concluida |
| `#03` | 1 | Construir casca JavaFX MVC e CRUD de Clientes gravando no Outbox | `os-desktop` | Integrante 2 | Concluida |
| `#04` | 1 | Estruturar `os-api` (CORS, OpenAPI, JSON/XML, RFC 9457) e CRUD `/api/v1/clientes` | `os-api` | Integrante 3 | Concluida |
| `#05` | 1 | Criar base Lettuce Pub/Sub (`ordemsync:clientes`), `EventoCrud`, `MapeamentoId` e `ClienteCanonico` | `os-integrador` | Integrante 4 | Concluida |
| `#06` | 1 | Configurar projeto Next.js 16.5, cliente HTTP `src/lib/api.ts` e pagina `/clientes` | `os-web` | Integrante 5 | Concluida |
| `#07` | 2 | Modelar `Ativo` (1:N com Cliente), `Tecnico` e `CategoriaAtivo` no ORM e telas desktop | `os-core-orm`, `os-desktop` | Integrante 1 & 2 | Concluida |
| `#08` | 2 | Implementar fichas polimorficas `@TypeAlias`, Attribute Pattern (`FichaServicoGeral`) e `TemplateCategoriaDocumento` | `os-api` | Integrante 3 | Concluida |
| `#09` | 2 | Implementar `AntiLoopHashService` (SHA-256), `AtivoCanonico`, `TecnicoCanonico` e canais Redis | `os-integrador` | Integrante 4 | Concluida |
| `#10` | 2 | Desenvolver `/ativos`, `/templates` e diagramas UML iniciais (ORM e ODM) | `os-web`, `docs/` | Integrante 5 | Concluida |
| `#11` | 3 | Implementar `OrdemServico`, `LaudoTecnico` (1:1), protocolo `OS-2026-NNNN` e maquina de estados | `os-core-orm`, `os-desktop` | Integrante 1 & 2 | Concluida |
| `#12` | 3 | Implementar `OrdemServicoDocumento` (Extended References, `linhaDoTempo[]`) e `MigradorSchemaOS` (v1 -> v2) | `os-api` | Integrante 3 | Concluida |
| `#13` | 3 | Criar `MonitorOutboxService` (poller com retries) e `SincronizadorOsOrmParaOdm` | `os-integrador` | Integrante 4 | Concluida |
| `#14` | 3 | Construir `/painel` Kanban interativo e `FormularioFichaDinamica` | `os-web` | Integrante 5 | Concluida |
| `#15` | 4 | Modelar `CatalogoItem` e `ItemOrdemServico` (N:M) com recalculo automatico e exportacao JSON/XML | `os-core-orm`, `os-desktop` | Integrante 1 & 2 | Concluida |
| `#16` | 4 | Implementar Computed Pattern, `RevisaoOrcamentoService` (snapshots v1 -> v2 -> v3) e catalogo REST | `os-api`, `os-integrador` | Integrante 3 & 4 | Concluida |
| `#17` | 4 | Criar `/catalogo`, `HistoricoRevisoes` em BRL e guia de execucao (`docs/05-documentacao-codigo.md`) | `os-web`, `docs/` | Integrante 5 | Concluida |
| `#18` | 5 | Implementar `aplicarDecisaoCliente` no ORM e Dashboard operacional com indicador Online/Offline no Desktop | `os-core-orm`, `os-desktop` | Integrante 1 & 2 | Concluida |
| `#19` | 5 | Implementar `PATCH /aprovacao-cliente`, `PublicadorRedisReverso`, `/api/v1/sincronizacoes`, `GET /metricas` (Aggregation Pipeline) e `SincronizadorOsOdmParaOrm` | `os-api`, `os-integrador` | Integrante 3 & 4 | Concluida |
| `#20` | 5 | Criar `/acompanhar/[protocolo]`, `/sincronizacao`, cards de metricas no `/painel`, suite Vitest, diagrama de sequencia e consolidacao final | `os-web`, `docs/`, `README.md` | Integrante 5 | Concluida |

---

## 3.3 Cronograma Realista de Execucao (10 Semanas)

O cronograma foi distribuido em 5 ciclos quinzenais (2 semanas por fatia vertical), sempre encerrando com compilacao completa, testes automatizados 100% offline e revisao de Javadoc/documentacao:

| Periodo | Ciclo / Marco | Atividades Principais | Entregavel Verificavel |
| :--- | :--- | :--- | :--- |
| **Semanas 1–2** | **Sprint 1 — Fatia 1** | Definicao da arquitetura hibrida, setup Maven + Docker Compose, vertical de `Cliente` (ORM -> Desktop -> Redis -> API -> Web) e docs 1–2. | Build verde, CRUD de Clientes sincronizado ponta a ponta. |
| **Semanas 3–4** | **Sprint 2 — Fatia 2** | Relacionamento 1:N (`Cliente -> Ativo`), `Tecnico`, polimorfismo `@TypeAlias`, Attribute Pattern, templates de categoria, anti-loop SHA-256 e UML ORM/ODM. | Fichas tecnicas dinamicas em JSON/XML e bloqueio de eco validado em JUnit 5. |
| **Semanas 5–6** | **Sprint 3 — Fatia 3** | Nucleo `OrdemServico` + `LaudoTecnico` 1:1, maquina de estados, `MigradorSchemaOS` (v1 -> v2), `MonitorOutboxService` e `/painel` Kanban. | Abertura de OS offline drenada para MongoDB e exibida no Kanban. |
| **Semanas 7–8** | **Sprint 4 — Fatia 4** | Relacionamento N:M (`ItemOrdemServico`), catalogo de pecas/servicos, Computed Pattern, snapshots imutaveis de revisoes (`v1 -> v2 -> v3`) e exportacao JSON/XML. | Controle de revisoes imutaveis e documentacao de execucao (`docs/05`). |
| **Semanas 9–10** | **Sprint 5 — Fatia 5** | Portal do cliente mobile-first (`/acompanhar/[protocolo]`), sync reverso ODM -> ORM, telemetria (`/sincronizacao`), `MongoTemplate` Aggregation Pipeline, Dashboard desktop, suite Vitest e auditoria final. | Plataforma consolidada, diagramas PNG renderizados, 100% dos testes JUnit 5 + Vitest verdes e `README.md` final. |
