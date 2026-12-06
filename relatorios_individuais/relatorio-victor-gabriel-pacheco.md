# Relatório Individual de Contribuição — Victor Gabriel Pacheco

## 1. Identificação

| Campo | Informação |
| :--- | :--- |
| **Projeto** | OrdemSync — Sistema Híbrido de Gestão e Sincronização de Ordens de Serviço |
| **Instituição / Curso** | Instituto de Informática (INF) — Universidade Federal de Goiás (UFG) |
| **Integrante** | `Victor Gabriel Pacheco Gontijo` |
| **Matrícula** | `202302631` |
| **Usuário GitHub** | `victor-gabriel-pach` |
| **Papel Principal na Equipe** | Arquiteto de Persistência Relacional (ORM) e Fundação Multi-Módulo (`os-core-orm`, `pom.xml` pai) |
| **Fatia Vertical Entregue** | Fatia 1: Infraestrutura Multi-Módulo, Docker e Vertical de Clientes |
| **Mensagem do Commit Principal** | `feat(clientes): infraestrutura multi-modulo, docker e vertical de clientes (ORM, Desktop, ODM, Redis e Web)` |
| **Hash do Commit Principal no GitHub** | `df45ca7` |

---

## 2. Resumo Executivo da Contribuição

Na primeira etapa do projeto (Fatia 1), fui responsável por estruturar a fundação técnica do monorepositório **OrdemSync** e conduzir a entrega da primeira fatia vertical completa — o ciclo de vida da entidade **Cliente** atravessando todas as camadas da arquitetura híbrida (SQLite/ORMLite, JavaFX MVC, Spring Boot 4.2 + MongoDB ODM, Redis Pub/Sub via Lettuce e Next.js 16.5).

O objetivo principal dessa entrega foi validar, logo nas duas primeiras semanas, a comunicação entre os cinco módulos e eliminar precocemente riscos de integração (incompatibilidades de versão entre Java 21, Spring Boot 4.2/Jackson 3, JavaFX 21 e Lettuce 7.9). Como titular do módulo `os-core-orm` e do `pom.xml` pai, estabeleci o gerenciamento centralizado de dependências Java, a infraestrutura Docker para MongoDB 7 e Redis 7.4, a base de persistência relacional com suporte ao padrão *Transactional Outbox* e os contratos iniciais que sustentaram as quatro fatias subsequentes do grupo.

---

## 3. Alinhamento com o Backlog e Cronograma

De acordo com o planejamento documentado em `docs/03-divisao-tarefas.md`, minha entrega cobriu integralmente as issues de fundação e da vertical de clientes:

| Issue | Título | Módulo(s) | Situação |
| :---: | :--- | :--- | :---: |
| `#01` | Configurar monorepositório Maven multi-módulo (Java 21) e Docker Compose (MongoDB 7 + Redis 7.4) | Raiz, `docker-compose.yml` | Concluída |
| `#02` | Implementar `Database`, `RepositorioGenerico`, `Cliente` e `EventoOutbox` no SQLite | `os-core-orm` | Concluída |
| `#03` | Construir casca JavaFX MVC e CRUD de Clientes gravando no Outbox | `os-desktop` | Concluída |
| `#04` | Estruturar `os-api` (CORS, OpenAPI, JSON/XML, RFC 9457) e CRUD `/api/v1/clientes` | `os-api` | Concluída |
| `#05` | Criar base Lettuce Pub/Sub (`ordemsync:clientes`), `EventoCrud`, `MapeamentoId` e `ClienteCanonico` | `os-integrador` | Concluída |
| `#06` | Configurar projeto Next.js 16.5, cliente HTTP `src/lib/api.ts` e página `/clientes` | `os-web` | Concluída |

---

## 4. Detalhamento Técnico das Entregas por Módulo

### 4.1 Infraestrutura e Build Multi-Módulo (Raiz)
- **`pom.xml` pai**: configurado para Java 21 agregando os quatro módulos Java (`os-core-orm`, `os-desktop`, `os-integrador` e `os-api`), com gestão centralizada de versões (ORMLite 6.1, SQLite JDBC, JavaFX 21, Lettuce 7.9, Jackson 2.18.2, JUnit 5) e configuração do `maven-javadoc-plugin` para geração da documentação em português.
- **`docker-compose.yml`**: provisionamento padronizado de **MongoDB 7** (porta `27017`, banco `ordemsync`) e **Redis 7.4** (porta `6379`) com volumes persistentes e verificações de integridade (*healthchecks*).
- **`.gitignore`**: definição de regras de higiene de repositório para ignorar diretórios de compilação (`target/`, `.next/`, `node_modules/`), bancos SQLite locais (`*.db`, `*.sqlite`) e arquivos temporários de ambiente.

### 4.2 Persistência Relacional Offline-First (`os-core-orm`)
- **`Database`**: gerenciamento unificado de conexões JDBC/ORMLite suportando persistência em arquivo local e modo em memória (`Database.abrirEmMemoria()` com `jdbc:sqlite::memory:`) para execução determinística de testes, ativando explicitamente `PRAGMA foreign_keys = ON` e criando tabelas via `TableUtils.createTableIfNotExists`.
- **`RepositorioGenerico<T, ID>` e `PersistenciaException`**: encapsulamento das operações CRUD do DAO ORMLite, traduzindo `SQLException` em exceção de domínio não checada e eliminando repetição de código nos repositórios especializados.
- **`Cliente` e `ClienteRepositorio`**: mapeamento `@DatabaseTable(tableName = "clientes")` com restrição `unique = true` no campo `documento` (CPF/CNPJ), timestamp ISO-8601 em `criado_em` e consultas especializadas por documento, trecho de nome e ordenação alfabética.
- **`EventoOutbox`, `OperacaoOutbox`, `StatusEnvioOutbox` e `OutboxRepositorio`**: implementação do padrão *Transactional Outbox* na tabela `eventos_outbox` (`CRIACAO`, `ATUALIZACAO`, `EXCLUSAO`; estados `PENDENTE`, `ENVIADO`, `ERRO`), permitindo enfileirar alterações locais durante ausência de rede com controle de tentativas.

### 4.3 Aplicativo Desktop Offline-First (`os-desktop`)
- **`MainApp` e `InicializadorDesktop`**: ponto de entrada JavaFX 21 inicializando o banco SQLite local, injetando repositórios e serviços e aplicando a folha de estilos `estilo.css` com paleta unificada (`#0f172a` na navegação lateral, `#f8fafc` no fundo e `#0369a1` como cor de destaque).
- **`PrincipalController` e `principal.fxml`**: estrutura de navegação lateral preparada para os módulos futuros do domínio e exibindo contador de eventos pendentes no Outbox.
- **`ClienteDesktopService`, `ClienteController` e `clientes.fxml`**: camada de serviço desacoplada da interface gráfica responsável por validar campos obrigatórios e unicidade de documento, persistir o cliente no SQLite e registrar o `EventoOutbox` correspondente na fila local; interface MVC com tabela pesquisável e formulário CRUD completo.

### 4.4 API REST e Persistência Documental (`os-api`)
- **`OsApiApplication`, `ConfiguracaoApi` e `application.properties`**: configuração do serviço Spring Boot 4.2 conectado ao MongoDB (`ordemsync`), política de CORS para o portal web (`http://localhost:3000`) e metadados OpenAPI 3 via Springdoc (`/swagger-ui.html` e `/v3/api-docs`).
- **`TratadorExcecoesGlobal`, `ConflitoNegocioException` e `RecursoNaoEncontradoException`**: tratamento centralizado via `@RestControllerAdvice` emitindo respostas estruturadas no padrão **RFC 9457 (`ProblemDetail`)** com códigos HTTP `400`, `404` e `409` e detalhamento de erros por campo de validação.
- **`ClienteDocumento`, `ClienteMongoRepository`, `ClienteService` e `ClienteController`**: documento ODM mapeado para a coleção `clientes` com `@TypeAlias("cliente")` e índice único em `documento`; endpoints `/api/v1/clientes` com suporte nativo à negociação de conteúdo JSON e XML (`application/json` e `application/xml`) via Jackson 3 (`tools.jackson.dataformat:jackson-dataformat-xml`).

### 4.5 Integrador Assíncrono via Redis Pub/Sub (`os-integrador`)
- **`RedisConexao`, `CanaisRedis`, `PublicadorEventos` e `PublicadorRedis`**: abstração de conexão Lettuce 7.9 separando canais de comandos e assinatura Pub/Sub, iniciando pelo canal `ordemsync:clientes`.
- **`EventoCrud`, `ClienteCanonico`, `MapeamentoId` e `MapeamentoIdRepositorio`**: definição do envelope de mensageria JSON, do Modelo de Dados Canônico para tradução SQLite <-> MongoDB com cálculo determinístico de resumo **SHA-256** e da tabela local `mapeamento_ids` correlacionando `(entidade, id_sql, id_mongo, ultimo_hash)`.
- **`ClienteApiClient`, `DestinoApiCliente`, `SincronizadorCliente`, `AssinanteClientesRedis` e `IntegradorMain`**: drenagem dos eventos pendentes do Outbox para o Redis, assinatura assíncrona via `RedisPubSubAdapter`, envio HTTP via `java.net.http.HttpClient` e descarte de ecos quando o hash SHA-256 coincide com `MapeamentoId.ultimoHash`.

### 4.6 Portal Web (`os-web`) e Documentação Inicial (`docs/`)
- **Estrutura Next.js 16.5 + React 19 + TypeScript estrito + Tailwind CSS**: configuração inicial (`package.json`, `tsconfig.json`, `vitest.config.ts`, `eslint.config.mjs`, `layout.tsx`, `globals.css`), componente `BarraLateral.tsx`, cliente HTTP tipado `src/lib/api.ts` com tratamento de `ProblemDetail` e página `/clientes` (`GestaoClientes.tsx`).
- **Documentação acadêmica inicial**: redação de `docs/01-introducao.md` (contexto, motivação, objetivos e público-alvo) e `docs/02-plano.md` (pilha tecnológica, planejamento por fatias verticais, política de qualidade e matriz de riscos).

---

## 5. Decisões Arquiteturais e Desafios Técnicos Enfrentados

1. **Desacoplamento da camada de persistência local (`os-core-orm`)**: optei por manter `os-core-orm` totalmente livre de dependências de Spring Boot e JavaFX. Isso permitiu reutilizar exatamente as mesmas entidades e repositórios tanto no `os-desktop` quanto no `os-integrador`, além de viabilizar testes unitários rápidos sobre SQLite em memória.
2. **Adoção do Jackson 3 no Spring Boot 4.2 vs. Jackson 2 nos módulos leves**: ao estruturar a negociação de conteúdo `application/xml` na `os-api`, foi necessário utilizar o artefato `tools.jackson.dataformat:jackson-dataformat-xml` (namespace `tools.jackson.*` do Spring Boot 4.2), mantendo o Jackson 2 (`com.fasterxml.jackson.*`) isolado nos módulos sem Spring (`os-desktop` e `os-integrador`) sem conflito de classpath.
3. **Correlação entre chaves incompatíveis (SQLite `Integer` vs. MongoDB `ObjectId`)**: como o aplicativo desktop opera desconectado e gera chaves inteiras sequenciais locais, criei a tabela `mapeamento_ids` (`MapeamentoId`) para vincular o par `(idSql, idMongo)` junto ao campo `ultimoHash` (SHA-256), permitindo atualizações/exclusões idempotentes e estabelecendo a base contra loops infinitos na sincronização.
4. **Testabilidade 100% offline desde a primeira fatia**: defini interfaces de fronteira (`PublicadorEventos`, `DestinoApiCliente`) e `Database.abrirEmMemoria()` para que todo o ciclo `mvn test` e `npm test` execute sem depender de instâncias ativas de MongoDB ou Redis.

---

## 6. Validação, Testes Automatizados e Qualidade

Todos os testes implementados nesta fatia executam de forma isolada e 100% offline, somando **9 arquivos de teste (27 casos automatizados)** distribuídos nos cinco módulos:

| Módulo | Arquivo de Teste | Casos | Escopo Validado |
| :--- | :--- | :---: | :--- |
| `os-core-orm` | `ClienteRepositorioTest.java` | 4 | CRUD completo de clientes em SQLite em memória, unicidade de documento (CPF/CNPJ) e busca por filtro textual. |
| `os-core-orm` | `OutboxRepositorioTest.java` | 1 | Enfileiramento `PENDENTE`, listagem cronológica, marcação `ENVIADO` e controle de falhas até `ERRO`. |
| `os-desktop` | `ClienteDesktopServiceTest.java` | 2 | Validação de entrada, persistência no SQLite e geração automática de `EventoOutbox` sem depender da thread JavaFX. |
| `os-api` | `ClienteServiceTest.java` | 5 | Regras de negócio da API (criação, conflito de documento duplicado, atualização, remoção e recurso inexistente) com Mockito. |
| `os-api` | `ClienteControllerTest.java` | 7 | Contratos REST `/api/v1/clientes` via `@WebMvcTest` + `MockMvc`, negociação `Accept: application/xml`, validação Jakarta e respostas RFC 9457 (`ProblemDetail`). |
| `os-integrador` | `ClienteCanonicoTest.java` | 2 | Conversão SQLite <-> Canônico, serialização JSON e determinismo do hash SHA-256. |
| `os-integrador` | `MapeamentoIdRepositorioTest.java` | 1 | Persistência e consulta bidirecional por `idSql` e `idMongo` na tabela `mapeamento_ids`. |
| `os-integrador` | `SincronizadorClienteTest.java` | 2 | Drenagem de Outbox para o canal Redis, upsert na API simulada e descarte de ecos com hash SHA-256 repetido. |
| `os-web` | `src/lib/api.test.ts` | 3 | Integração tipada do cliente HTTP de clientes e mapeamento de erros `ProblemDetail` via Vitest (`vi.spyOn(globalThis, "fetch")`). |

**Comandos de verificação utilizados antes do push:**
```bash
mvn clean test javadoc:javadoc
cd os-web && npm test && npm run lint && npm run build
```

---

## 7. Evidências de Rastreabilidade no Repositório

- **Commit no histórico da branch `main`**:
  - Mensagem: `feat(clientes): infraestrutura multi-modulo, docker e vertical de clientes (ORM, Desktop, ODM, Redis e Web)`
  - Hash no repositório do grupo: `df45ca7`
  - Volume entregue: **86 arquivos** criados na fundação do projeto.

### Inventário de Arquivos Entregues por Módulo
- **Raiz (3 arquivos)**: `.gitignore`, `docker-compose.yml`, `pom.xml`.
- **`docs/` (2 arquivos)**: `docs/01-introducao.md`, `docs/02-plano.md`.
- **`os-core-orm` (12 arquivos)**: `pom.xml`, `Database.java`, `RepositorioGenerico.java`, `PersistenciaException.java`, `Cliente.java`, `ClienteRepositorio.java`, `EventoOutbox.java`, `OperacaoOutbox.java`, `StatusEnvioOutbox.java`, `OutboxRepositorio.java`, `ClienteRepositorioTest.java`, `OutboxRepositorioTest.java`.
- **`os-desktop` (10 arquivos)**: `pom.xml`, `InicializadorDesktop.java`, `MainApp.java`, `PrincipalController.java`, `ClienteController.java`, `ClienteDesktopService.java`, `principal.fxml`, `clientes.fxml`, `estilo.css`, `ClienteDesktopServiceTest.java`.
- **`os-api` (20 arquivos)**: `pom.xml`, wrapper Maven (`mvnw`, `mvnw.cmd`, `.mvn/...`), `.gitattributes`, `.gitignore`, `application.properties`, `OsApiApplication.java`, `ConfiguracaoApi.java`, `TratadorExcecoesGlobal.java`, `ConflitoNegocioException.java`, `RecursoNaoEncontradoException.java`, `ClienteDocumento.java`, `ClienteMongoRepository.java`, `ClienteService.java`, `ClienteController.java`, `ClienteRequisicao.java`, `ClienteResposta.java`, `ClienteServiceTest.java`, `ClienteControllerTest.java`.
- **`os-integrador` (17 arquivos)**: `pom.xml`, `IntegradorMain.java`, `RedisConexao.java`, `CanaisRedis.java`, `PublicadorEventos.java`, `PublicadorRedis.java`, `EventoCrud.java`, `ClienteCanonico.java`, `MapeamentoId.java`, `MapeamentoIdRepositorio.java`, `ClienteApiClient.java`, `DestinoApiCliente.java`, `SincronizadorCliente.java`, `AssinanteClientesRedis.java`, `ClienteCanonicoTest.java`, `MapeamentoIdRepositorioTest.java`, `SincronizadorClienteTest.java`.
- **`os-web` (22 arquivos)**: configuração Next.js/Vitest/ESLint/TypeScript (`package.json`, `package-lock.json`, `next.config.ts`, `tsconfig.json`, `vitest.config.ts`, `eslint.config.mjs`, `.gitignore`, `README.md`), assets em `public/`, `src/app/layout.tsx`, `src/app/globals.css`, `src/app/page.tsx`, `src/app/clientes/page.tsx`, `src/components/BarraLateral.tsx`, `src/components/GestaoClientes.tsx`, `src/lib/api.ts`, `src/lib/api.test.ts`.

---

## 8. Autoavaliação e Aprendizados

A construção da Fatia 1 consolidou na prática a diferença de responsabilidades entre persistência relacional embutida (SQLite/ORMLite) e persistência documental distribuída (MongoDB ODM). O principal aprendizado técnico foi projetar o padrão *Transactional Outbox* aliado a uma tabela de mapeamento de identificadores e hash SHA-256 desde o primeiro dia, evitando retrabalho arquitetural nas etapas seguintes. Como ponto de atenção identificado durante a entrega, ficou evidente a necessidade de centralizar o cálculo de hash canônico com normalização de chaves JSON em um componente dedicado, evolução posteriormente concretizada pelo grupo na Fatia 2.
