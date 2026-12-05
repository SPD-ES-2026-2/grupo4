# 5. Documentacao de Codigo — Instalacao, Execucao, Testes e Javadoc

Este documento descreve os procedimentos tecnicos para preparar o ambiente, subir os servicos de infraestrutura com Docker, executar cada modulo da arquitetura **OrdemSync**, rodar as suites de testes automatizados (JUnit 5 e Vitest) e gerar a documentacao Javadoc e OpenAPI.

---

## 5.1 Requisitos de Ambiente

Antes de iniciar, confirme que as ferramentas abaixo estao instaladas e disponiveis no `PATH`:

| Ferramenta | Versao Minima Recomendada | Verificacao |
| :--- | :--- | :--- |
| **JDK** | OpenJDK 21 (LTS) | `java -version` |
| **Apache Maven** | 3.9+ | `mvn -version` |
| **Node.js / npm** | Node.js 20+ e npm 10+ | `node -v && npm -v` |
| **Docker & Docker Compose** | Docker Engine 24+ / Compose v2 | `docker --version && docker compose version` |

---

## 5.2 Estrutura Multi-Modulo do Repositorio

O projeto segue arquitetura Maven multi-modulo no backend/desktop e aplicacao Next.js independente no frontend:

```text
ordemsync/
├── pom.xml                  # POM agregador (Java 21, ORMLite, JavaFX, Lettuce, JUnit 5, Javadoc)
├── docker-compose.yml       # Infraestrutura local: MongoDB 7 (27017) e Redis 7.4 (6379)
├── os-core-orm/             # Persistencia relacional SQLite + ORMLite (1:1, 1:N, N:M, Outbox)
├── os-desktop/              # Aplicacao desktop offline-first JavaFX 21 (MVC + Exportacao JSON/XML)
├── os-api/                  # API REST Spring Boot 4.2 + MongoDB ODM + OpenAPI 3 + JSON/XML
├── os-integrador/           # Integrador assincrono Redis Pub/Sub (Lettuce 7.9) + Modelo Canonico
├── os-web/                  # Portal web Next.js 16.5 + React 19 + Tailwind CSS + Vitest
└── docs/                    # Documentacao academica e diagramas PlantUML
```

---

## 5.3 Infraestrutura com Docker Compose (MongoDB e Redis)

O arquivo [docker-compose.yml](../docker-compose.yml) provisiona os dois servicos de persistencia e mensageria necessarios para execucao integrada:

- **MongoDB 7** (`ordemsync-mongodb`): exposto na porta `27017`, banco inicial `ordemsync`, com volume persistente `ordemsync_mongo_data` e healthcheck via `mongosh`.
- **Redis 7.4** (`ordemsync-redis`): exposto na porta `6379`, com volume persistente `ordemsync_redis_data` e healthcheck via `redis-cli ping`.

### Subir a infraestrutura

```bash
docker compose up -d
```

### Verificar saude dos containers

```bash
docker compose ps
```

Os servicos `ordemsync-mongodb` e `ordemsync-redis` devem apresentar estado `Up (healthy)`.

### Encerrar a infraestrutura

```bash
docker compose down
```

Para remover tambem os volumes de dados locais:

```bash
docker compose down -v
```

---

## 5.4 Compilacao e Instalacao das Dependencias

### Modulos Java (Maven)

Na raiz do repositorio, compile e instale todos os modulos Java no repositorio local do Maven:

```bash
mvn clean install -DskipTests
```

### Portal Web (`os-web`)

Instale as dependencias Node.js/Next.js:

```bash
cd os-web
npm install
```

---

## 5.5 Execucao de Cada Modulo

Para operar o sistema completo de ponta a ponta (Desktop Offline -> Outbox -> Redis -> API MongoDB -> Portal Web), execute os modulos na ordem abaixo em terminais separados:

### 1. API REST (`os-api` — Porta 8080)

Certifique-se de que o MongoDB esta ativo via Docker Compose e execute:

```bash
cd os-api
mvn spring-boot:run
```

Principais endpoints e recursos disponiveis apos a inicializacao:

- **Swagger UI (OpenAPI 3.1):** `http://localhost:8080/swagger-ui.html`
- **Contrato OpenAPI JSON:** `http://localhost:8080/v3/api-docs`
- **Recursos REST:**
  - `/api/v1/clientes`
  - `/api/v1/ativos`
  - `/api/v1/tecnicos`
  - `/api/v1/templates-categoria`
  - `/api/v1/catalogo`
  - `/api/v1/ordens-servico`
  - `/api/v1/ordens-servico/metricas` (`GET` — Aggregation Pipeline MongoDB)
  - `/api/v1/ordens-servico/{id}/itens` (`PUT`)
  - `/api/v1/ordens-servico/{id}/revisoes` (`GET`)
  - `/api/v1/ordens-servico/{id}/ficha-tecnica` (`PATCH`)
  - `/api/v1/ordens-servico/{id}/status` (`PATCH`)
  - `/api/v1/ordens-servico/{id}/aprovacao-cliente` (`PATCH` — grava decisao e publica no Redis reverso)
  - `/api/v1/sincronizacoes` (`POST` e `GET` — telemetria ORM <-> ODM)

#### Configuracoes opcionais da `os-api`

O arquivo `os-api/src/main/resources/application.properties` configura por padrao:
- `spring.mongodb.uri=mongodb://localhost:27017/ordemsync`
- `server.port=8080`

#### Negociacao de Conteudo JSON e XML (`Accept`)

Todos os endpoints de `OrdemServicoController` e `CatalogoItemController` suportam negociacao de conteudo via cabecalho HTTP `Accept`:

```bash
# Consulta de OS em JSON (padrao)
curl -H "Accept: application/json" http://localhost:8080/api/v1/ordens-servico

# Consulta de OS em XML
curl -H "Accept: application/xml" http://localhost:8080/api/v1/ordens-servico

# Historico imutavel de revisoes de orcamento (v1, v2, v3...) em XML
curl -H "Accept: application/xml" http://localhost:8080/api/v1/ordens-servico/{id}/revisoes
```

### 2. Aplicacao Desktop Offline-First (`os-desktop`)

O aplicativo JavaFX 21 opera 100% offline sobre o banco SQLite local (`dados/ordemsync.db`), registrando eventos na tabela `eventos_outbox` de forma atomica:

```bash
mvn -pl os-desktop javafx:run
```

Para indicar um caminho alternativo de banco SQLite:

```bash
mvn -pl os-desktop javafx:run -Dordemsync.db.path=dados/teste-local.db
```

Na tela **Ordens de Servico**, os botoes **Exportar JSON** e **Exportar XML** acionam o `ExportadorOSService` via `FileChooser`, gravando o documento completo da OS (dados gerais, cliente, ativo, tecnico, laudo 1:1 e itens N:M com subtotais e totais).

### 3. Integrador Assincrono (`os-integrador`)

Com o Redis e a `os-api` em execucao, inicie o daemon `IntegradorMain` que drena a fila `EventoOutbox` do SQLite a cada 5 segundos e assina os canais Redis Pub/Sub (`ordemsync:clientes`, `ordemsync:ativos`, `ordemsync:tecnicos`, `ordemsync:catalogo` e `ordemsync:os:orm-para-odm`):

```bash
mvn -pl os-integrador exec:java -Dexec.mainClass="br.ufg.inf.ordemsync.integrador.IntegradorMain"
```

Propriedades JVM aceitas pelo integrador:

| Propriedade | Valor Padrao | Descricao |
| :--- | :--- | :--- |
| `-Dordemsync.db.path` | `dados/ordemsync.db` | Caminho do arquivo SQLite compartilhado com `os-desktop` |
| `-Dordemsync.redis.uri` | `redis://localhost:6379` | URI de conexao Lettuce ao servidor Redis |
| `-Dordemsync.api.url` | `http://localhost:8080` | URL base da `os-api` para upsert HTTP |

### 4. Portal Web (`os-web` — Porta 3000)

Configure opcionalmente a variavel `NEXT_PUBLIC_API_URL` (padrao `http://localhost:8080`) e execute:

```bash
cd os-web
npm run dev
```

Acesse o portal em `http://localhost:3000`:
- `/painel`: Painel Kanban de ordens de servico com cards de metricas reais (MongoDB Aggregation), gestao de itens N:M e historico visual de revisoes (`v1 -> v2`).
- `/acompanhar` e `/acompanhar/[protocolo]`: Portal publico mobile-first do cliente com linha do tempo, ficha tecnica, itens/revisoes em BRL e botoes **Aprovar Orcamento** e **Solicitar Revisao**.
- `/sincronizacao`: Monitor ao vivo exibindo `idSql`, `idMongo`, direcao `ORM <-> ODM`, hash anti-loop SHA-256 e latencia em ms.
- `/catalogo`: CRUD de pecas e servicos.
- `/clientes`: Cadastro de clientes.
- `/ativos`: Cadastro de ativos com fichas tecnicas polimorficas.
- `/templates`: Gestao de templates de categoria e checklists.

---

## 5.6 Execucao dos Testes Automatizados

Todos os testes unitarios e de camada web rodam **100% offline**, sem exigir instancias ativas de MongoDB ou Redis (utilizando SQLite em memoria no ORM/Desktop/Integrador e `Mockito`/`MockMvc`/`Vitest` na API e no Frontend).

### Suite Java (JUnit 5 — todos os modulos)

```bash
mvn test
```

Para executar testes de um modulo especifico:

```bash
mvn -pl os-core-orm test
mvn -pl os-desktop test
mvn -pl os-api test
mvn -pl os-integrador test
```

Principais coberturas da suite JUnit 5:
- **`os-core-orm`**: CRUD relacional 1:1 (`LaudoTecnico`), 1:N (`Cliente -> Ativo`, `OrdemServico`), N:M (`OrdemServico <-> CatalogoItem` via `ItemOrdemServico`), calculo de subtotais, recalculo automatico de `valorTotal`, maquina de estados e `OutboxRepositorio`.
- **`os-desktop`**: servicos offline-first com gravacao atomica no outbox (`ClienteDesktopService`, `AtivoDesktopService`, `TecnicoDesktopService`, `CatalogoDesktopService`, `OrdemServicoDesktopService`) e exportacao completa JSON/XML (`ExportadorOSServiceTest`).
- **`os-api`**: polimorfismo `@TypeAlias`, migracao de schema v1 para v2 (`MigradorSchemaOSTest`), Computed Pattern e snapshots imutaveis `v1 -> v2 -> v3` (`RevisaoOrcamentoServiceTest`), e testes `MockMvc` com negociacao `Accept: application/xml` (`OrdemServicoControllerTest`, `CatalogoItemControllerTest`).
- **`os-integrador`**: modelos canonicos (`ClienteCanonico`, `OrdemServicoCanonica`, `CatalogoCanonico`), correlacao de IDs (`MapeamentoIdRepositorioTest`), protecao anti-loop SHA-256 (`AntiLoopHashServiceTest`), poller com retries (`MonitorOutboxServiceTest`) e sincronizadores Redis.

### Suite Frontend (`os-web` — Vitest + ESLint + Build)

```bash
cd os-web
npm run lint
npm test
npm run build
```

---

## 5.7 Geracao de Documentacao Javadoc

O `maven-javadoc-plugin` (versao `3.11.2`, configurado em UTF-8 e locale `pt_BR` no `pom.xml` raiz e em `os-api/pom.xml`) valida e gera a documentacao HTML de todas as classes publicas, interfaces e metodos de regra de negocio.

### Gerar Javadoc de todos os modulos

```bash
mvn javadoc:javadoc
```

### Localizacao dos relatorios gerados

Apos a execucao, abra o arquivo `index.html` de cada modulo no navegador:

- `os-core-orm/target/reports/apidocs/index.html`
- `os-desktop/target/reports/apidocs/index.html`
- `os-api/target/reports/apidocs/index.html`
- `os-integrador/target/reports/apidocs/index.html`

Para gerar um Javadoc agregado unico na raiz:

```bash
mvn javadoc:aggregate
```

O indice agregado sera disponibilizado em `target/reports/apidocs/index.html`.
