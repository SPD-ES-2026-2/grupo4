# OrdemSync — Sistema Hibrido de Gestao e Sincronizacao de Ordens de Servico

O **OrdemSync** e uma plataforma multi-modulo para gestao de ordens de servico de assistencia tecnica, concebida para operar de forma **offline-first no balcao** (Desktop JavaFX + SQLite/ORMLite com fila *Transactional Outbox*) e oferecer **acompanhamento em tempo real, metricas gerenciais e aprovacao remota de orcamentos na Web** (Spring Boot 4.2 + MongoDB ODM + Next.js 16.5), mantendo sincronizacao bidirecional assincrona via **Redis Pub/Sub (Lettuce)** protegida por hash **SHA-256 anti-loop**.

---

## Sumario das 6 Secoes Oficiais de Documentacao

| Secao | Documento | Conteudo |
| :---: | :--- | :--- |
| **1** | [1. Introducao](docs/01-introducao.md) | Contexto, motivacao, objetivos arquiteturais e publico-alvo do sistema. |
| **2** | [2. Plano de Desenvolvimento](docs/02-plano.md) | Pilha tecnologica, estrategia por fatias verticais, politica de qualidade e gestao de riscos. |
| **3** | [3. Divisao de Tarefas e Cronograma](docs/03-divisao-tarefas.md) | Papeis dos 5 integrantes, backlog de 20 issues concluidas e cronograma de 10 semanas. |
| **4** | [4. Modelagem ORM, ODM Polimorfico e Integracao](docs/04-modelagem-orm-odm.md) | Relacionamentos 1:1, 1:N e N:M no SQLite, polimorfismo `@TypeAlias`, Attribute Pattern e protecao anti-loop. |
| **4 (Cont.)** | [4. Arquitetura de Componentes e Fluxo Bidirecional](docs/04-arquitetura-componentes.md) | Componentes multi-modulo, maquina de estados, `MigradorSchemaOS` (v1 -> v2), Outbox Poller e sync reverso ODM -> ORM. |
| **5** | [5. Documentacao de Codigo e Execucao](docs/05-documentacao-codigo.md) | Requisitos, Docker Compose, instalacao, execucao de cada modulo, negociacao JSON/XML e Javadoc. |
| **6** | [6. Testes Unitarios](docs/06-testes-unitarios.md) | Estrategia 100% offline, inventario completo das suites JUnit 5 (Java) e Vitest + React Testing Library (Web). |

---

## Arquitetura Multi-Modulo e Diagramas UML

| Modulo | Pilha Tecnologica | Responsabilidade |
| :--- | :--- | :--- |
| `os-core-orm` | Java 21, ORMLite 6.1, SQLite JDBC | Entidades relacionais (1:1, 1:N, N:M), protocolo `OS-2026-NNNN`, maquina de estados, `aplicarDecisaoCliente` e `EventoOutbox`. |
| `os-desktop` | Java 21, JavaFX 21 MVC, Jackson | Aplicativo desktop offline-first com Dashboard operacional (contadores, OS urgentes, indicador Online/Offline), CRUDs transacionais e exportacao JSON/XML. |
| `os-api` | Java 21, Spring Boot 4.2, Jackson 3, Spring Data MongoDB, Springdoc OpenAPI 3, Lettuce 7.9 | API REST JSON/XML, Extended References, fichas polimorficas `@TypeAlias`, `MigradorSchemaOS` v1 -> v2, revisoes imutaveis de orcamento, Aggregation Pipelines (`MongoTemplate`), telemetria `/api/v1/sincronizacoes` e publicacao reversa Redis. |
| `os-integrador` | Java 21, Lettuce 7.9, `java.net.http.HttpClient` | `MonitorOutboxService` com retries, modelos canonicos, tabela `MapeamentoId`, `AntiLoopHashService` (SHA-256), `SincronizadorOsOrmParaOdm`, `SincronizadorOsOdmParaOrm` e postagem de latencia. |
| `os-web` | Next.js 16.5, React 19, TypeScript estrito, Tailwind CSS, Vitest | Painel Kanban `/painel` com metricas reais, portal publico mobile-first `/acompanhar/[protocolo]` para aprovacao do cliente, monitor ao vivo `/sincronizacao`, `/catalogo`, `/clientes`, `/ativos` e `/templates`. |

### Diagrama de Componentes

![Diagrama de Componentes](docs/diagramas/componentes.png)

Fonte PlantUML: [docs/diagramas/componentes.puml](docs/diagramas/componentes.puml)

### Diagrama de Sequencia — Integracao Bidirecional ORM <-> ODM

![Diagrama de Sequencia de Integracao](docs/diagramas/sequencia-integracao.png)

Fonte PlantUML: [docs/diagramas/sequencia-integracao.puml](docs/diagramas/sequencia-integracao.puml)

### Diagrama de Classes Relacional (ORM / SQLite — 1:1, 1:N e N:M)

![Diagrama de Classes ORM](docs/diagramas/classes-orm.png)

Fonte PlantUML: [docs/diagramas/classes-orm.puml](docs/diagramas/classes-orm.puml)

### Diagrama Documental ODM (MongoDB + `@TypeAlias` + Schema v2)

![Diagrama ODM MongoDB](docs/diagramas/odm-mongo.png)

Fonte PlantUML: [docs/diagramas/odm-mongo.puml](docs/diagramas/odm-mongo.puml)

### Diagrama do Modelo Canonico e Controle Anti-Loop SHA-256

![Diagrama do Modelo Canonico](docs/diagramas/modelo-canonico.png)

Fonte PlantUML: [docs/diagramas/modelo-canonico.puml](docs/diagramas/modelo-canonico.puml)

---

## Guia Rapido de Execucao

### 1. Subir Infraestrutura (MongoDB 7 e Redis 7.4)

```bash
docker compose up -d
```

### 2. Compilar Modulos Java e Executar API REST (`os-api` — Porta 8080)

```bash
mvn clean install -DskipTests
cd os-api && mvn spring-boot:run
```

Swagger UI disponivel em `http://localhost:8080/swagger-ui.html`.

### 3. Executar Integrador Assincrono (`os-integrador`) e Desktop (`os-desktop`)

```bash
# Terminal 2 — Integrador Redis Pub/Sub (ORM <-> ODM)
    mvn -pl os-integrador exec:java "-Dexec.mainClass=br.ufg.inf.ordemsync.integrador.IntegradorMain" "-Dordemsync.db.path=os-desktop/dados/ordemsync.db"

# Terminal 3 — Aplicativo Desktop JavaFX 21 (Offline-First)
mvn -pl os-desktop javafx:run
```

### 4. Executar Portal Web (`os-web` — Porta 3000)

```bash
cd os-web
npm install
npm run dev
```

Rotas principais em `http://localhost:3000`:
- `/painel` — Quadro Kanban interativo com metricas agregadas do MongoDB e revisoes de orcamento em BRL.
- `/acompanhar` e `/acompanhar/[protocolo]` — Portal publico mobile-first do cliente para consultar linha do tempo, ficha tecnica, itens e aprovar ou solicitar revisao do orcamento.
- `/sincronizacao` — Monitor ao vivo exibindo `idSql`, `idMongo`, direcao `ORM <-> ODM`, hash anti-loop SHA-256 e latencia em ms.
- `/catalogo`, `/clientes`, `/ativos`, `/templates` — Cadastros e configuracao de templates dinamicos por categoria.

---

## Principais Endpoints REST (`os-api`)

Todos os recursos suportam negociacao de conteudo `application/json` e `application/xml` e retornam erros estruturados no padrao **RFC 9457 (`ProblemDetail`)**:

- `GET/POST/PUT/DELETE /api/v1/clientes`
- `GET/POST/PUT/DELETE /api/v1/ativos`
- `GET/POST/PUT/DELETE /api/v1/tecnicos`
- `GET/POST/PUT/DELETE /api/v1/catalogo`
- `GET/POST /api/v1/templates-categoria`
- `GET/POST/PUT/DELETE /api/v1/ordens-servico`
- `GET /api/v1/ordens-servico/protocolo/{codigo}`
- `GET /api/v1/ordens-servico/metricas` *(Aggregation Pipeline via `MongoTemplate`)*
- `PATCH /api/v1/ordens-servico/{id}/status`
- `PATCH /api/v1/ordens-servico/{id}/ficha-tecnica`
- `PATCH /api/v1/ordens-servico/{id}/aprovacao-cliente` *(grava `AprovacaoCliente`, `linhaDoTempo[]` e publica em `ordemsync:os:odm-para-orm`)*
- `PUT /api/v1/ordens-servico/{id}/itens` e `GET /api/v1/ordens-servico/{id}/revisoes`
- `POST/GET /api/v1/sincronizacoes` *(telemetria ORM <-> ODM)*

---

## Validacao, Testes e Javadoc

Todos os testes executam **100% offline** (sem necessidade de MongoDB ou Redis ativos):

```bash
# Suite completa Java (JUnit 5) e geracao de Javadoc em pt-BR
mvn clean test javadoc:javadoc

# Suite completa Frontend (Vitest + React Testing Library + ESLint + Build)
cd os-web && npm test && npm run lint && npm run build
```

Consulte detalhes completos em [docs/05-documentacao-codigo.md](docs/05-documentacao-codigo.md) e [docs/06-testes-unitarios.md](docs/06-testes-unitarios.md).
