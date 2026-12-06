# 2. Plano de Desenvolvimento

## 2.1 Estrategia Arquitetural e Pilha Tecnologica

O OrdemSync e estruturado como um monorepositorio com build Maven multi-modulo para os componentes Java 21 e projeto Node.js independente para o frontend web. A tabela a seguir resume os modulos planejados, suas responsabilidades e restricoes de acoplamento:

| Modulo | Tecnologia Principal | Responsabilidade | Restricoes Arquiteturais |
| :--- | :--- | :--- | :--- |
| `os-core-orm` | Java 21, ORMLite 6.1, SQLite JDBC | Entidades relacionais, gerenciamento de conexao SQLite, repositorios genericos e tabela `EventoOutbox` | Nenhuma dependencia de Spring ou JavaFX |
| `os-desktop` | Java 21, JavaFX 21 (FXML + CSS), Jackson | Interface grafica MVC para operacao local *offline-first* | Toda escrita persiste no SQLite e gera evento na fila `EventoOutbox` |
| `os-api` | Java 21, Spring Boot 4.2, Spring Data MongoDB, Springdoc OpenAPI 3 | API REST centralizada com persistencia ODM, negociacao JSON/XML e contrato OpenAPI | Tratamento global com `ProblemDetail` e CORS restrito ao portal web |
| `os-integrador` | Java 21, Lettuce 7.9 (Redis Pub/Sub), `HttpClient` | Drenagem do outbox, publicacao/assinatura em canais Redis, modelo canonico e `MapeamentoId` | Sem frameworks ESB pesados; controle anti-loop por hash SHA-256 |
| `os-web` | Next.js 16.5, React 19, TypeScript estrito, Tailwind CSS | Portal web responsivo para gestores e clientes | Chamadas HTTP centralizadas em `src/lib/api.ts`; sem uso de `any` |

A infraestrutura de apoio em ambiente de desenvolvimento e padronizada via `docker-compose.yml`, provisionando **MongoDB 7** na porta `27017` (banco `ordemsync`) e **Redis 7.4** na porta `6379`, ambos com volumes persistentes e verificacoes de integridade (*healthcheck*).

## 2.2 Planejamento por Fatias Verticais

Em vez de construir cada camada isoladamente e adiar a integracao para o fim do semestre, o desenvolvimento segue fatias verticais executaveis e testaveis:

1. **Fatia 1 — Infraestrutura e Vertical de Clientes (concluida nesta etapa)**
   - Configuracao do `pom.xml` pai multi-modulo e `docker-compose.yml`.
   - Implementacao completa de `Cliente` e `EventoOutbox` em `os-core-orm`.
   - Casca JavaFX MVC e CRUD de Clientes em `os-desktop`.
   - Configuracao da `os-api` (MongoDB, CORS, OpenAPI, JSON/XML, `ProblemDetail`) e CRUD `/api/v1/clientes`.
   - Implementacao de `RedisConexao`, `EventoCrud`, `MapeamentoId`, `ClienteCanonico` e sincronizacao no canal `ordemsync:clientes`.
   - Layout base e pagina `/clientes` em `os-web`.
2. **Fatia 2 — Catalogo de Equipamentos, Tecnicos e Relacionamentos 1:N / N:M**
   - Inclusao de `Equipamento`, `Tecnico` e `Especialidade` no ORM (chaves estrangeiras e tabela associativa) e no ODM (referencias e documentos embutidos).
   - Telas desktop e paginas web correspondentes, alem dos canais Redis de sincronizacao.
3. **Fatia 3 — Nucleo de Ordens de Servico e Evolucao de Esquema**
   - Entidade `OrdemServico` com itens de pecas/servicos, historico de mudancas de status, atributos tecnicos flexiveis (*Attribute Pattern* no MongoDB) e migrador de esquema.
   - Fluxo completo de abertura, diagnostico, orcamento e aprovacao pelo cliente em layout mobile-first.
4. **Fatia 4 — Consultas Gerenciais, Agregacoes e Consolidacao Final**
   - Painel gerencial com agregacoes `MongoTemplate` (faturamento, volume por status e desempenho por tecnico).
   - Sincronizacao de tipos OpenAPI para TypeScript, cobertura completa de testes unitarios, diagramas PlantUML atualizados e revisao final da documentacao.

## 2.3 Politica de Qualidade, Testes e Integracao

Para manter o projeto estavel durante toda a evolucao, adotam-se os seguintes criterios obrigatorios ao encerramento de cada fatia:

- **Testes automatizados 100% offline**: todos os testes JUnit 5 de `os-core-orm`, `os-desktop` e `os-integrador` executam sobre SQLite em memoria (`jdbc:sqlite::memory:`) com colaboradores simulados; os testes da `os-api` utilizam Mockito e `MockMvc` sem depender de MongoDB ou Redis ativos.
- **Validacao de frontend**: `os-web` passa por verificacao estatica (`npm run lint`), testes unitarios em Vitest (`npm test`) e compilacao de producao (`npm run build`).
- **Documentacao de codigo e API**: classes publicas, interfaces e servicos com regra de negocio possuem Javadoc validado via `mvn javadoc:javadoc`, e a `os-api` expoe especificacao OpenAPI 3 em `/v3/api-docs`.
- **Padronizacao linguistica e visual**: todo o dominio (classes, atributos, rotas, tabelas, colecoes e interfaces) e redigido em portugues do Brasil, compartilhando paleta consistente entre JavaFX e Next.js (navegacao `#0f172a`, fundo `#f8fafc`, destaque `#0369a1` e cores fixas por status de OS).

## 2.4 Riscos Identificados e Mitigacoes

| Risco | Impacto | Mitigacao Adotada |
| :--- | :--- | :--- |
| Loop infinito na sincronizacao bidirecional SQLite <-> MongoDB | Degradacao do barramento Redis e sobrescrita continua de registros | Persistencia de `ultimoHash` (SHA-256 dos campos de negocio) em `MapeamentoId` e gravacao direta no SQLite sem gerar novo `EventoOutbox` ao aplicar eventos vindos da API |
| Incompatibilidade de bibliotecas com Spring Boot 4.2 (Jackson 3) | Falha de compilacao ou serializacao XML quebrada | Uso explicito do artefato `tools.jackson.dataformat:jackson-dataformat-xml` e testes automatizados `MockMvc` validando `Accept: application/xml` |
| Divergencia de identificadores entre bancos (inteiro SQLite vs ObjectId MongoDB) | Perda de rastreabilidade entre atualizacoes e exclusoes | Tabela dedicada `mapeamento_ids` mantendo correlacao `(entidade, id_sql, id_mongo, ultimo_hash)` |
| Indisponibilidade temporaria de rede no balcao | Paralisacao do atendimento presencial | Padrao *Transactional Outbox* com retentativas controladas e status `PENDENTE`, `ENVIADO` e `ERRO` |
