# Relatório Individual de Contribuição — Nicole Liecheski

## 1. Identificação

| Campo | Informação |
| :--- | :--- |
| **Projeto** | OrdemSync — Sistema Híbrido de Gestão e Sincronização de Ordens de Serviço |
| **Instituição / Curso** | Instituto de Informática (INF) — Universidade Federal de Goiás (UFG) |
| **Integrante** | `Nicole Liecheski` |
| **Usuário GitHub** | `nicoleliecheski` |
| **Papel Principal na Equipe** | Desenvolvedor Desktop Offline-First (JavaFX MVC) e Modelagem de Ativos/ODM Polimórfico (`os-desktop`) |
| **Fatia Vertical Entregue** | Fatia 2 (Sprint 2 — Semanas 3–4): Ativos 1:N, Técnicos, Fichas Polimórficas ODM (`@TypeAlias`), Anti-Loop SHA-256 e Diagramas UML |
| **Mensagem do Commit** | `feat(ativos-odm): ativos 1:N, tecnicos, fichas polimorficas ODM (@TypeAlias), anti-loop SHA-256 e diagramas UML` |

---

## 2. Resumo Executivo da Contribuição

Na segunda etapa do projeto (Fatia 2), fui responsável por expandir o domínio do **OrdemSync** para além de clientes, implementando as entidades **Ativo** (em relacionamento relacional **1:N** com `Cliente`) e **Técnico**, além de estruturar o principal recurso de modelagem NoSQL do sistema: **polimorfismo de documentos no MongoDB com `@TypeAlias`**, **Attribute Pattern** para categorias dinâmicas e **templates extensíveis de categoria**.

No plano arquitetural de integração, centralizei a proteção contra ciclos infinitos no componente `AntiLoopHashService` com normalização recursiva de JSON antes do cálculo SHA-256 e adicionei os canais Redis de ativos e técnicos. Também consolidei as novas telas MVC no cliente desktop (`os-desktop`), as páginas `/ativos` e `/templates` no portal web (`os-web`) e a documentação inicial de modelagem ORM/ODM com seus diagramas PlantUML.

---

## 3. Alinhamento com o Backlog e Cronograma

De acordo com `docs/03-divisao-tarefas.md`, minha entrega concluiu integralmente as quatro issues da Fatia 2:

| Issue | Título | Módulo(s) | Situação |
| :---: | :--- | :--- | :---: |
| `#07` | Modelar `Ativo` (1:N com Cliente), `Tecnico` e `CategoriaAtivo` no ORM e telas desktop | `os-core-orm`, `os-desktop` | Concluída |
| `#08` | Implementar fichas polimórficas `@TypeAlias`, Attribute Pattern (`FichaServicoGeral`) e `TemplateCategoriaDocumento` | `os-api` | Concluída |
| `#09` | Implementar `AntiLoopHashService` (SHA-256), `AtivoCanonico`, `TecnicoCanonico` e canais Redis | `os-integrador` | Concluída |
| `#10` | Desenvolver `/ativos`, `/templates` e diagramas UML iniciais (ORM e ODM) | `os-web`, `docs/` | Concluída |

---

## 4. Detalhamento Técnico das Entregas por Módulo

### 4.1 Persistência Relacional 1:N (`os-core-orm`)
- **`CategoriaAtivo`**: enum padronizando os quatro setores base (`ELETRONICO`, `VEICULO`, `PREDIAL_CLIMATIZACAO` e `SERVICO_GERAL`), persistido como `DataType.ENUM_STRING`.
- **`Ativo` e `AtivoRepositorio`**: mapeamento da tabela `ativos` contendo chave estrangeira `@DatabaseField(columnName = "cliente_id", foreign = true, foreignAutoRefresh = true, canBeNull = false)` para o relacionamento **1:N (`Cliente -> Ativo`)**, além de restrição de unicidade em `identificador_unico` e consultas por cliente, identificador, categoria e termo textual.
- **`Tecnico` e `TecnicoRepositorio`**: mapeamento da tabela `tecnicos` com `registro_profissional` único, especialidade e indicador `ativo`, além de consultas por registro profissional, nome e disponibilidade.
- **`Database`**: atualização do inicializador de esquema SQLite para registrar as tabelas `ativos` e `tecnicos`.

### 4.2 Interface Desktop JavaFX Offline-First (`os-desktop`)
- **`AtivoDesktopService` e `TecnicoDesktopService`**: regras de negócio locais garantindo existência prévia do cliente proprietário, unicidade do identificador do ativo e do registro profissional do técnico, com gravação de eventos `ATIVO` e `TECNICO` na tabela `eventos_outbox`.
- **`AtivoController`, `ativos.fxml`, `TecnicoController` e `tecnicos.fxml`**: ativação dos módulos **Ativos** e **Técnicos** no menu lateral (`PrincipalController`, `principal.fxml`, `MainApp`), oferecendo seleção de `Cliente` e `CategoriaAtivo` via `ComboBox`, filtragem em tempo real e edição offline completa.

### 4.3 API REST e Polimorfismo ODM no MongoDB (`os-api`)
- **Hierarquia polimórfica de fichas técnicas**:
  - `FichaTecnicaBase`: classe base abstrata com `@JsonTypeInfo(property = "tipoFicha")` e `@JsonSubTypes` para desserialização polimórfica transparente em JSON e XML.
  - `FichaEletronico` (`@TypeAlias("ficha_eletronico")`): atributos de hardware, número de série e acessórios.
  - `FichaVeiculo` (`@TypeAlias("ficha_veiculo")`): placa, chassi, ano, quilometragem e combustível.
  - `FichaPredialClimatizacao` (`@TypeAlias("ficha_predial_climatizacao")`): capacidade em BTU, tensão, gás refrigerante e local de instalação.
  - `FichaServicoGeral` (`@TypeAlias("ficha_servico_geral")`) + `AtributoDinamico`: implementação do **Attribute Pattern** (`List<AtributoDinamico>` com pares `chave`, `valor`, `unidade`) para suportar atributos heterogêneos de categorias customizadas.
- **Templates extensíveis de categoria**:
  - `TemplateCategoriaDocumento`, `CampoTemplate`, `TemplateCategoriaMongoRepository`, `TemplateCategoriaService` e `TemplateCategoriaController` (`GET/POST /api/v1/templates-categoria`).
  - `InicializadorTemplatesCategoria`: `CommandLineRunner` idempotente que verifica `existsByCodigoCategoria(...)` antes de popular os 4 templates padrão na subida da aplicação.
- **Recursos REST de Ativos e Técnicos**:
  - `AtivoDocumento`, `AtivoMongoRepository`, `AtivoService`, `AtivoController` (`/api/v1/ativos`) e respectivos DTOs (`AtivoRequisicao`, `AtivoResposta`).
  - `TecnicoDocumento`, `TecnicoMongoRepository`, `TecnicoService`, `TecnicoController` (`/api/v1/tecnicos`) e respectivos DTOs (`TecnicoRequisicao`, `TecnicoResposta`).

### 4.4 Integrador Assíncrono e Anti-Loop SHA-256 (`os-integrador`)
- **`AntiLoopHashService`**: serviço centralizado que ordena recursivamente as chaves de qualquer payload JSON usando `TreeMap` antes de calcular o resumo SHA-256 de 64 caracteres, e expõe `deveBloquearEvento(...)` para bloquear tanto retornos à própria origem produtora quanto ecos cujo hash já consta em `MapeamentoId` ou no cache concorrente em memória. Refatoração de `SincronizadorCliente` para reutilizar este serviço.
- **`AtivoCanonico` e `TecnicoCanonico`**: modelos canônicos neutros com fallback seguro (`resolverCategoriaSql()`) convertendo categorias customizadas do MongoDB para `CategoriaAtivo.SERVICO_GERAL` ao sincronizar de volta para o SQLite.
- **Canais e sincronizadores**: expansão de `CanaisRedis` (`ordemsync:ativos` e `ordemsync:tecnicos`), criação de `AtivoApiClient`, `DestinoApiAtivo`, `SincronizadorAtivo`, `AssinanteAtivosRedis`, `TecnicoApiClient`, `DestinoApiTecnico`, `SincronizadorTecnico`, `AssinanteTecnicosRedis` e registro no `IntegradorMain`.

### 4.5 Portal Web (`os-web`) e Documentação UML (`docs/`)
- **Páginas Web**: implementação de `/ativos` (`GestaoAtivos.tsx`, com formulário que adapta dinamicamente os campos conforme o tipo de ficha técnica polimórfica selecionada) e `/templates` (`GestaoTemplates.tsx`, permitindo visualizar checklists e cadastrar novas categorias customizadas), além da atualização da `BarraLateral.tsx`, `page.tsx` e `src/lib/api.ts`.
- **Documentação e diagramas**: criação de `docs/04-modelagem-orm-odm.md`, `docs/diagramas/classes-orm.puml` e `docs/diagramas/odm-mongo.puml`, refletindo fielmente entidades, relacionamentos 1:N e subdocumentos `@TypeAlias`.

---

## 5. Decisões Arquiteturais e Desafios Técnicos Enfrentados

1. **Polimorfismo no MongoDB em vez de herança multi-tabela no SQLite**: manter o SQLite com uma tabela `ativos` enxuta evitou proliferação de tabelas filhas esparsas e JOINs desnecessários no atendimento offline do balcão, enquanto o MongoDB absorveu as quatro fichas especializadas embutidas em `AtivoDocumento` com discriminadores curtos via `@TypeAlias` (imunes a refatorações de pacote Java).
2. **Determinismo do hash SHA-256 entre serializadores diferentes**: como o projeto combina Jackson 2 (`os-integrador`), Jackson 3 (`os-api`) e JSON vindo do navegador (`os-web`), propriedades poderiam ser serializadas em ordens diferentes. A solução no `AntiLoopHashService` foi normalizar a árvore JSON com chaves ordenadas alfabeticamente (`TreeMap`) antes do digest SHA-256, eliminando falsos negativos na detecção de eco.
3. **Compatibilidade entre categorias customizadas no MongoDB e enum fixo no SQLite**: para impedir falhas na fila de sincronização quando um gestor cria uma categoria nova em `/templates` (por exemplo, `ENERGIA_SOLAR`), o `AtivoCanonico` preserva o código original no MongoDB e aplica fallback controlado para `CategoriaAtivo.SERVICO_GERAL` ao persistir no SQLite.
4. **Prova offline do mapeamento `_class` do Spring Data MongoDB**: em vez de testar apenas POJOs em Java, o teste `FichaTecnicaPolimorfismoTest` instancia o próprio `MappingMongoConverter` sobre `MongoMappingContext` com `NoOpDbRefResolver.INSTANCE`, validando a escrita e leitura real dos aliases `_class` no `org.bson.Document` sem exigir um servidor MongoDB ativo.

---

## 6. Validação, Testes Automatizados e Qualidade

Esta fatia adicionou **14 arquivos de teste (37 novos casos automatizados)** executando integralmente offline:

| Módulo | Arquivo de Teste | Casos | Escopo Validado |
| :--- | :--- | :---: | :--- |
| `os-core-orm` | `AtivoRepositorioTest.java` | 4 | Relacionamento 1:N (`Cliente -> Ativo`), integridade da FK `cliente_id`, unicidade de identificador e filtros. |
| `os-core-orm` | `TecnicoRepositorioTest.java` | 2 | CRUD de técnicos, unicidade de registro profissional e listagem de técnicos ativos. |
| `os-desktop` | `AtivoDesktopServiceTest.java` | 2 | Validação de cliente existente, cadastro de ativo e geração de `EventoOutbox`. |
| `os-desktop` | `TecnicoDesktopServiceTest.java` | 2 | Regras locais de cadastro/edição de técnicos e enfileiramento no Outbox. |
| `os-api` | `FichaTecnicaPolimorfismoTest.java` | 6 | Serialização/desserialização das 4 fichas polimórficas em JSON, XML e BSON real (`_class` via `MappingMongoConverter`) e Attribute Pattern. |
| `os-api` | `InicializadorTemplatesCategoriaTest.java` | 2 | Carga inicial dos 4 templates padrão e idempotência em execuções repetidas. |
| `os-api` | `AtivoServiceTest.java` | 3 | Validação de cliente existente, unicidade de identificador e regras de CRUD na camada de serviço. |
| `os-api` | `TecnicoServiceTest.java` | 2 | Unicidade de registro profissional e manutenção de técnicos via Mockito. |
| `os-api` | `AtivoControllerTest.java` | 2 | Endpoints `/api/v1/ativos` com fichas polimórficas e negociação JSON/XML via `MockMvc`. |
| `os-api` | `TemplateCategoriaControllerTest.java` | 2 | Endpoints `GET/POST /api/v1/templates-categoria`, validação e erros RFC 9457. |
| `os-integrador` | `AntiLoopHashServiceTest.java` | 4 | Determinismo SHA-256 com ordens distintas de chaves JSON, bloqueio de retorno à origem e bloqueio de eco. |
| `os-integrador` | `SincronizadorAtivoTest.java` | 2 | Sincronização de ativos com resolução de `clienteId` via `MapeamentoId` e bloqueio anti-loop. |
| `os-integrador` | `SincronizadorTecnicoTest.java` | 2 | Drenagem de Outbox e consumo no canal `ordemsync:tecnicos` com idempotência. |
| `os-web` | `src/lib/api.test.ts` | 2 | Chamadas tipadas para `/api/v1/ativos` e `/api/v1/templates-categoria` em Vitest. |

**Comandos de verificação utilizados antes do push:**
```bash
mvn clean test javadoc:javadoc
cd os-web && npm test && npm run lint && npm run build
```

---

### Inventário de Arquivos Entregues por Módulo
- **`docs/` (3 arquivos)**: `docs/04-modelagem-orm-odm.md`, `docs/diagramas/classes-orm.puml`, `docs/diagramas/odm-mongo.puml`.
- **`os-core-orm` (8 arquivos)**: `CategoriaAtivo.java`, `Ativo.java`, `AtivoRepositorio.java`, `Tecnico.java`, `TecnicoRepositorio.java`, `Database.java`, `AtivoRepositorioTest.java`, `TecnicoRepositorioTest.java`.
- **`os-desktop` (11 arquivos)**: `MainApp.java`, `PrincipalController.java`, `principal.fxml`, `AtivoController.java`, `ativos.fxml`, `AtivoDesktopService.java`, `TecnicoController.java`, `tecnicos.fxml`, `TecnicoDesktopService.java`, `AtivoDesktopServiceTest.java`, `TecnicoDesktopServiceTest.java`.
- **`os-api` (32 arquivos)**: `FichaTecnicaBase.java`, `FichaEletronico.java`, `FichaVeiculo.java`, `FichaPredialClimatizacao.java`, `FichaServicoGeral.java`, `AtributoDinamico.java`, `TemplateCategoriaDocumento.java`, `CampoTemplate.java`, `InicializadorTemplatesCategoria.java`, `AtivoDocumento.java`, `TecnicoDocumento.java`, repositórios Mongo (`Ativo`, `Tecnico`, `TemplateCategoria`), serviços (`Ativo`, `Tecnico`, `TemplateCategoria`), controllers (`Ativo`, `Tecnico`, `TemplateCategoria`), DTOs (`Requisicao`/`Resposta` dos 3 recursos) e 6 classes de teste JUnit 5.
- **`os-integrador` (17 arquivos)**: `IntegradorMain.java`, `CanaisRedis.java`, `AntiLoopHashService.java`, `AtivoCanonico.java`, `TecnicoCanonico.java`, `AtivoApiClient.java`, `DestinoApiAtivo.java`, `SincronizadorAtivo.java`, `AssinanteAtivosRedis.java`, `TecnicoApiClient.java`, `DestinoApiTecnico.java`, `SincronizadorTecnico.java`, `AssinanteTecnicosRedis.java`, `SincronizadorCliente.java`, `AntiLoopHashServiceTest.java`, `SincronizadorAtivoTest.java`, `SincronizadorTecnicoTest.java`.
- **`os-web` (8 arquivos)**: `src/app/ativos/page.tsx`, `src/app/templates/page.tsx`, `src/app/page.tsx`, `src/components/BarraLateral.tsx`, `src/components/GestaoAtivos.tsx`, `src/components/GestaoTemplates.tsx`, `src/lib/api.ts`, `src/lib/api.test.ts`.

---

## 7. Autoavaliação e Aprendizados

O desenvolvimento da Fatia 2 evidenciou na prática quando adotar normalização relacional versus modelagem documental orientada a agregados. Implementar simultaneamente a relação 1:N com chave estrangeira no SQLite, o polimorfismo `@TypeAlias` com Attribute Pattern no MongoDB e a normalização canônica de hash SHA-256 no integrador trouxe compreensão concreta sobre evolução de esquemas heterogêneos e prevenção de inconsistências em arquiteturas distribuídas.
