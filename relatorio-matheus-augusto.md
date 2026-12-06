# Relatório Individual de Produção — Etapa 1

**Projeto:** OrdemSync — gestão e sincronização de Ordens de Serviço entre balcão (desktop) e web
**Disciplina:** Sistemas de Persistência de Dados — INF/UFG
**Aluno:** Matheus Augusto Ferreira Medeiros — Matrícula 202305532 — GitHub `@matheusaugustodev`
**Papel no grupo:** Integrante 5 — frontend web, testes e consolidação da documentação

---

## 1. O que eu entreguei, em resumo

Minha parte na Etapa 1 foi a **Fatia 5** do backlog, que corresponde à issue `#20` em `docs/03-divisao-tarefas.md`. Ela fecha o caminho de volta da sincronização. O cliente aprova ou pede revisão do orçamento pelo navegador. Essa decisão é gravada no MongoDB, publicada no Redis e aplicada no SQLite do balcão, e cada sincronização fica registrada com a latência medida.

Além do código, fiquei responsável por juntar a documentação do grupo: escrevi as Seções 3 e 6, desenhei o diagrama de sequência da integração, gerei os PNGs de todos os diagramas e reescrevi o `README.md` da raiz.

Toda essa produção está em **um commit** na branch `main`:

| Commit | Mensagem | Volume |
| :--- | :--- | :--- |
| [`99bf9c8`](https://github.com/victor-gabriel-pach/grupo4/commit/99bf9c8) | `feat(aprovacao-sync): portal do cliente, sync reverso ODM-ORM, metricas MongoDB, testes Vitest e consolidacao` | 45 arquivos (43 novos, 2 alterados), +4.834 / −12 linhas |

---

## 2. Relação com os itens pedidos na Etapa 1

| Item do enunciado | Minha contribuição |
| :--- | :--- |
| Seção 3 — Divisão de tarefas | Criei `docs/03-divisao-tarefas.md` com o backlog de issues por fatia, os responsáveis e o cronograma das sprints. |
| Seção 4 — Modelagem | Criei `docs/diagramas/sequencia-integracao.puml`, o diagrama de sequência das operações de integração, e renderizei os 5 diagramas do projeto em PNG (`classes-orm`, `componentes`, `modelo-canonico`, `odm-mongo` e `sequencia-integracao`). |
| Seção 5 — Documentação de código | Reescrevi o `README.md` da raiz com links para todos os diagramas e escrevi Javadoc/TSDoc em todas as classes e componentes que criei. |
| Seção 6 — Testes unitários | Criei `docs/06-testes-unitarios.md` e escrevi 9 arquivos de teste com 17 casos, em JUnit 5 e em Vitest. |
| Desktop MVC + ORM (JavaFX, ORMLite, SQLite) | Tela de Dashboard do desktop (service, controller e FXML). |
| API RESTful + ODM (Spring Boot, MongoDB) | Métricas com Aggregation Pipeline, telemetria de sincronização e publicação reversa no Redis. |
| Integrador (Redis, Lettuce, Pub/Sub) | Consumidor do canal reverso `ordemsync:os:odm-para-orm` e cliente de telemetria. |

---

## 3. Descrição técnica por módulo

Esta seção descreve **apenas os arquivos que estão no meu commit**. Quando meu código usa algo feito por colegas, eu indico isso no texto.

### 3.1 `os-api` — Spring Boot + MongoDB (13 arquivos de código + 3 de teste + 1 de configuração)

**Métricas gerenciais com Aggregation Pipeline.** O `MetricasOrdensService` usa o `MongoTemplate` para executar dois pipelines na coleção `ordens_servico`:
- o primeiro faz `project`, converte os valores com `ToDouble` e agrupa por `status` (`group`), calculando a quantidade e o faturamento previsto e concluído;
- o segundo filtra (`match`) as ordens que têm `aprovacaoCliente` e agrupa por `aprovacaoCliente.aprovado`, o que dá a taxa de aprovação.

Escolhi fazer a agregação no servidor do MongoDB, e não buscar tudo com `findAll()` e somar em Java. Os documentos de OS carregam arrays grandes (`itens`, `historicoRevisoes`, `linhaDoTempo`), e com o pipeline só os totais trafegam pela rede. O resultado volta no DTO `MetricasOrdensResposta`.

**Subdocumento de aprovação.** `AprovacaoCliente` é a classe embutida que guarda a decisão do cliente (aprovado ou revisão, comentário, data e versão do orçamento). `AprovacaoClienteRequisicao` é o DTO de entrada. O endpoint `PATCH /aprovacao-cliente` e o método de serviço que os utiliza ficam no `OrdemServicoService`/`OrdemServicoController`, que foram feitos pelo colega responsável pela Fatia 3.

**Publicação reversa no Redis.** Separei o contrato na interface `PublicadorEventoReverso` e fiz a implementação com Lettuce em `PublicadorRedisReverso`. Ela monta o envelope do evento, calcula um hash **SHA-256** determinístico do conteúdo e publica no canal `ordemsync:os:odm-para-orm`. A publicação pode ser desligada pela flag `ordemsync.redis.publicacao-habilitada`. Adicionei `os-api/src/test/resources/application.properties` com essa flag em `false`, para os testes da API rodarem sem nenhum Redis ativo.

**Telemetria de sincronização.** Fiz a cadeia completa para registrar cada sincronização no MongoDB:
- `RegistroSincronizacaoDocumento` guarda a direção (`ORM_PARA_ODM` / `ODM_PARA_ORM`), o `idSql`, o `idMongo`, o hash, a latência em ms e o status (`SUCESSO`, `BLOQUEADO_ANTILOOP` ou `ERRO`);
- `RegistroSincronizacaoMongoRepository` é o Spring Data com filtro por direção;
- `RegistroSincronizacaoService` contém as regras;
- `SincronizacaoController` expõe `POST` e `GET /api/v1/sincronizacoes`, que aceitam e devolvem **JSON e XML**;
- os DTOs são `RegistroSincronizacaoRequisicao` e `RegistroSincronizacaoResposta`.

### 3.2 `os-integrador` — Redis Pub/Sub com Lettuce (4 arquivos de código + 1 de teste)

- **`AssinanteOsOdmParaOrmRedis`**: assina o canal reverso e repassa as mensagens ao sincronizador.
- **`SincronizadorOsOdmParaOrm`**: é o centro do fluxo reverso. Para cada evento recebido, ele:
  1. consulta o `AntiLoopHashService` (feito por um colega) e descarta o evento se o hash já tiver sido aplicado;
  2. encontra o `idSql` correspondente ao `idMongo` no `MapeamentoIdRepositorio`;
  3. aplica a decisão no SQLite chamando `OrdemServicoRepositorio.aplicarDecisaoCliente(...)`, método que já existia no `os-core-orm`. Como esse método **não grava `EventoOutbox`**, a alteração não volta para o MongoDB, e isso evita o eco;
  4. atualiza o `ultimoHash` do mapeamento;
  5. mede a latência e envia a telemetria. Se o evento foi descartado, envia o status `BLOQUEADO_ANTILOOP`.
- **`DestinoTelemetriaSincronizacao`** (interface) e **`TelemetriaSincronizacaoApiClient`** (cliente HTTP): enviam os registros para `POST /api/v1/sincronizacoes`. A interface permite trocar o cliente por um *fake* nos testes.

### 3.3 `os-desktop` — JavaFX MVC (3 arquivos de código + 1 de teste)

- **`DashboardDesktopService`**: consolida os dados do SQLite em um `ResumoDashboard` com os contadores das 6 situações de OS, as ordens urgentes ou de alta prioridade ainda ativas e as decisões de clientes que chegaram da web. A verificação de conectividade é feita por uma interface (`VerificadorConectividade`), para poder ser simulada nos testes.
- **`DashboardController`** e **`dashboard.fxml`**: montam a tela com os cards, as duas tabelas e o indicador **Online/Offline**. Uma `Timeline` atualiza tudo a cada 5 segundos.

### 3.4 `os-web` — Next.js + React (6 arquivos de código + 3 de teste)

- **Portal do cliente** (`/acompanhar` e `/acompanhar/[protocolo]`, componente `PortalAcompanhamentoCliente.tsx`): é uma página pública pensada primeiro para celular. O cliente digita o protocolo e vê a situação da OS, a linha do tempo, a ficha técnica, os itens com valores em BRL e o histórico de revisões (reaproveitando o componente `HistoricoRevisoes` feito por um colega). Nela ele pode **Aprovar Orçamento** ou **Solicitar Revisão** com um comentário. A página de protocolo envolve a leitura de `params` em `<Suspense>`, que é o que o build do Next.js exige.
- **Monitor de sincronização** (`/sincronizacao`, componente `MonitorSincronizacao.tsx`): mostra uma tabela que se atualiza a cada 5 s com os registros de telemetria, com filtro por direção, totais por direção, contagem de bloqueios anti-loop, hash SHA-256 abreviado e latência.
- **`BadgeStatusOS.tsx`**: componente reutilizável que dá rótulo em pt-BR e cor padronizada a cada uma das 6 situações da OS.

### 3.5 Documentação e diagramas

- `docs/03-divisao-tarefas.md`: backlog das issues `#1` a `#20` por fatia vertical, responsáveis e cronograma em 5 sprints.
- `docs/06-testes-unitarios.md`: estratégia de testes (SQLite em memória, MongoDB e Redis simulados com Mockito, Vitest com jsdom), mapa dos testes por módulo e comandos para executar.
- `docs/diagramas/sequencia-integracao.puml`: sequência completa ida e volta. Na ida, o desktop grava no Outbox, o integrador publica no Redis e a API grava no MongoDB. Na volta, o portal envia o `PATCH`, a API publica no Redis e o integrador grava no SQLite. O diagrama também mostra o ponto em que o anti-loop bloqueia o eco.
- PNGs dos 5 diagramas em `docs/diagramas/` e `README.md` da raiz reescrito com links para eles.
---

## 4. Problemas que enfrentei e como resolvi

**Evitar loop infinito na volta.** O maior risco do fluxo reverso era a aprovação vinda da web ser gravada no SQLite, gerar um novo evento no Outbox e voltar para o MongoDB, repetindo o ciclo sem fim. Usei três proteções:
1. a gravação no SQLite é feita por `aplicarDecisaoCliente`, que não gera Outbox;
2. o hash SHA-256 do evento é conferido no `AntiLoopHashService` antes de aplicar;
3. o `ultimoHash` do `MapeamentoId` é atualizado logo depois de aplicar, então uma reentrega da mesma mensagem é descartada.

O teste `SincronizadorOsOdmParaOrmTest` reenvia o mesmo evento e confirma que a segunda tentativa termina como `BLOQUEADO_ANTILOOP`.

**Testes da API sem Redis.** Com a publicação reversa ligada, o contexto Spring dos testes tentava conectar no Redis e falhava em máquinas sem Docker. Resolvi separando a interface `PublicadorEventoReverso` da implementação e desligando a publicação pela flag no `application.properties` de teste. Isso também protege o uso real: se o Redis estiver fora do ar, a aprovação continua sendo salva no MongoDB.

**Build do Next.js com rotas dinâmicas.** O `npm run build` falhava porque a página `/acompanhar/[protocolo]` lia `params` fora de um limite `<Suspense>`. Coloquei o componente dentro de `<Suspense>`, sem precisar desligar a pré-renderização.

---

## 5. Testes que escrevi

São 9 arquivos de teste novos com 17 casos, todos executados sem depender de MongoDB, Redis ou servidor rodando:

| Módulo | Arquivo | Casos | O que verifica |
| :--- | :--- | :---: | :--- |
| `os-core-orm` | `OrdemServicoDecisaoClienteTest` | 3 | Aprovação leva a `EM_EXECUCAO`; revisão leva a `EM_DIAGNOSTICO`; decisão fora de `AGUARDANDO_APROVACAO` é rejeitada. |
| `os-desktop` | `DashboardDesktopServiceTest` | 1 | Contadores por situação, lista de urgentes, decisões vindas da web e estado Online/Offline. |
| `os-api` | `MetricasOrdensServiceTest` | 2 | Cálculo das métricas a partir dos pipelines (com `MongoTemplate` simulado) e coleção vazia. |
| `os-api` | `PublicadorRedisReversoTest` | 1 | Flag desligada não abre conexão; envelope e hash SHA-256 são determinísticos. |
| `os-api` | `SincronizacaoControllerTest` | 1 | `POST`/`GET /api/v1/sincronizacoes` em JSON e XML via `MockMvc`. |
| `os-integrador` | `SincronizadorOsOdmParaOrmTest` | 3 | Aprovação e revisão aplicadas no SQLite sem gerar Outbox, bloqueio de reentrega por hash e envio de telemetria. |
| `os-web` | `BadgeStatusOS.test.tsx` | 1 | Rótulo e cor das 6 situações. |
| `os-web` | `FormularioFichaDinamica.test.tsx` | 3 | Campos específicos por categoria de ativo e atributos dinâmicos (Attribute Pattern). Testa um componente criado por um colega. |
| `os-web` | `PortalAcompanhamentoCliente.test.tsx` | 2 | Fluxo completo de aprovar e de solicitar revisão, com `fetch` simulado. |

**Como executar:**
```bash
mvn clean test                       # requer JDK 21
cd os-web && npm install && npm test
```

**Resultado:** o `npm test` executou **5 arquivos e 17 testes, todos aprovados** (inclui os testes de colegas que estão no mesmo pacote web). O `mvn clean test` passou nos quatro módulos Java (`BUILD SUCCESS`).

---

## 6. Autoavaliação

O que mais aprendi nesta etapa foi como a sincronização bidirecional exige cuidado com eventos que voltam para a origem. Ligar os dois sentidos foi fácil. O difícil foi garantir que uma mudança não ficasse indo e voltando, e para isso o hash do conteúdo e a decisão de não gerar Outbox na volta foram essenciais. Também vi na prática a diferença entre agregar no banco e agregar na aplicação, e a importância de separar interfaces (publicador, telemetria, conectividade) para conseguir testar tudo sem infraestrutura.

O ponto que eu melhoraria: concentrei toda a entrega em um único commit grande. Nas próximas etapas pretendo dividir o trabalho em commits menores, um por módulo ou funcionalidade, para que o histórico mostre melhor a evolução.
