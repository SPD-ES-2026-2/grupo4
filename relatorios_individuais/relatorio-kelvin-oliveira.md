# Relatório Individual de Produção: Etapa 1

**Projeto:** OrdemSync, Sistema Universal de Gestão de Ordens de Serviço com Persistência Poliglota
**Grupo:** 4 | **Integrante:** Kelvin de Oliveira - 202105042

---

## 1. Contexto: objetivo do projeto e estado do repositório

O OrdemSync atende empresas que prestam serviços com Ordens de Serviço (oficinas, assistências técnicas, manutenção predial). Ele combina um aplicativo desktop que funciona offline sobre SQLite (JavaFX, ORMLite), uma API REST com banco documental (Spring Boot, MongoDB), um integrador assíncrono entre os dois bancos (Redis, Lettuce, Pub/Sub) e um portal web (Next.js).

Quando comecei, a `main` (estado imediatamente anterior ao commit `90e2658`) já tinha clientes, ativos, técnicos, ordem de serviço com laudo, Outbox, integração das OS e Kanban. Porém vários arquivos já citavam classes que ainda não existiam, como `CatalogoItem`, `ItemOrdemServico`, `ExportadorOSService`, `RevisaoOrcamento` e `SincronizadorCatalogo`, então os módulos `os-core-orm`, `os-desktop`, `os-api` e `os-integrador` não compilavam. Também não existia o catálogo de peças e serviços, o versionamento de orçamentos, a exportação JSON/XML nem a documentação de código (Seção 5). O `README.md` tinha duas linhas.

## 2. Responsabilidades combinadas com o grupo e como as atendi

Em grupo combinamos que eu atenderia os pontos abaixo. Para cada um, descrevo o que fiz e em qual commit.

**2.1 Catálogo de peças e serviços e relação N:M com a OS no banco relacional.**
Criei `CatalogoItem` (código único, tipo `PECA` ou `SERVICO`, unidade, valor padrão e estoque) e `TipoCatalogoItem`, com repositório de busca por código, tipo e termo (`90e2658`). Em seguida criei `ItemOrdemServico`, entidade associativa que resolve o relacionamento **N:M** entre `OrdemServico` e `CatalogoItem`, guardando quantidade, valor unitário aplicado, desconto e subtotal calculado com `BigDecimal`. O repositório recalcula o valor total da OS a partir dos itens (`e6283d7`). Escrevi 3 testes sobre SQLite em memória, cobrindo código único, o N:M com recálculo do total e validação dos valores numéricos (`4f67d3c`).

**2.2 Desktop: tela de catálogo, itens no orçamento e exportação JSON/XML.**
Implementei `CatalogoDesktopService`, que grava o item no SQLite e o evento no Outbox na mesma transação, permitindo operar offline (`a7d87f5`, com 2 testes). Implementei `ExportadorOSService`, que exporta a OS completa (cliente, ativo, técnico, laudo 1:1 e itens N:M com subtotais) em **JSON e XML** com Jackson, em texto ou em arquivo (`808b061`, com 2 testes). A tela em MVC (`CatalogoController` e `catalogo.fxml`) entrou junto do commit da API (`5d57810`).

**2.3 API REST e ODM: catálogo e versionamento imutável de orçamentos.**
Criei o CRUD `/api/v1/catalogo` em JSON e XML, o documento `catalogo_itens` com índice único e `@TypeAlias`, o serviço com validação de código duplicado e 3 testes com MockMvc (`5d57810`). Depois implementei os itens embutidos na OS (`ItemOrdemEmbutido`) e o **Document Versioning**: `RevisaoOrcamentoService` grava um snapshot imutável (v1, v2, v3...) em `historicoRevisoes[]` somente quando há mudança efetiva, e mantém totais pré-computados de peças, serviços e geral (`fe2234e`, com 2 testes). Isso resolve o problema do cliente que pergunta por que o orçamento mudou de valor, pois cada versão fica registrada com itens e totais.

**2.4 Integrador: sincronização do catálogo entre SQLite e MongoDB.**
Criei `CatalogoCanonico` (modelo canônico), `SincronizadorCatalogo` (Outbox para Redis e Redis para API), `AssinanteCatalogoRedis` no canal `ordemsync:catalogo`, `CatalogoApiClient` com `HttpClient` e a interface `DestinoApiCatalogo`. A correlação de IDs usa `MapeamentoId`, e a proteção anti-loop usa hash SHA-256. Um teste valida a sincronização nos dois sentidos e outro valida que os itens alteram o hash do modelo canônico da OS (`fd92d8e`).

**2.5 Portal web: catálogo e histórico de revisões.**
Criei a página `/catalogo` (`GestaoCatalogo`, com filtro por tipo e termo, cadastro, edição e remoção) e o componente `HistoricoRevisoes`, que exibe a evolução do orçamento versão a versão em reais, com 2 testes em Vitest (`db82524`).

**2.6 Documentação de código (Seção 5).**
Escrevi `docs/05-documentacao-codigo.md` (260 linhas), com requisitos de ambiente, estrutura dos módulos, Docker Compose, execução de cada módulo, execução dos testes e geração do Javadoc (`ee9f2da`). As classes que entreguei têm Javadoc.

**2.7 Integração do catálogo e dos itens com a Ordem de Serviço.**
Também fazia parte da minha entrega que a OS passasse a usar os itens: grade de itens e botões de exportação na tela de OS do desktop, endpoints `PUT /api/v1/ordens-servico/{id}/itens` e `GET /api/v1/ordens-servico/{id}/revisoes`, itens no modelo canônico da OS e edição de itens com histórico no Kanban. Esses 27 arquivos já estavam na `main` antes do meu primeiro commit, com conteúdo idêntico ao da minha versão, por isso o Git não registrou diferença e eles não aparecem nos commits abaixo.

## 3. Resumo da produção

| Item | Resultado |
| :--- | :--- |
| Arquivos novos | 36 |
| Testes unitários novos | 16 (JUnit 5, Mockito, MockMvc e Vitest), escritos para rodar offline |
| Documentação | Seção 5 completa e Javadoc nas classes entregues |

| # | Hash | Mensagem | Arquivos | 
| :--- | :--- | :--- | ---: | 
| 1 | `90e2658a967b7acdc38f2c58a6003e5df30fa9cb` | feat(orm): adiciona CatalogoItem e TipoCatalogoItem com repositorio | 3 | 
| 2 | `e6283d7db9623ad8b29796863a55653a754b8a93` | feat(orm): implementa relacao N:M entre OrdemServico e CatalogoItem via ItemOrdemServico | 2 | 
| 3 | `4f67d3c0bbed7b5843a1e70da72a4befc97c5b79` | test(orm): cobre catalogo e itens N:M com SQLite em memoria | 1 | 
| 4 | `a7d87f5b9b459bce188a2460768155c02e9e81f0` | feat(desktop): servico de catalogo com gravacao atomica no outbox | 2 | 
| 5 | `808b061ca585ffab460d34267b891a401f0ca4eb` | feat(desktop): exporta OS em JSON e XML com Jackson | 2 | 
| 6 | `5d57810c2fdcc36623ee1ddc7aadc16e079b63f2` | feat(api): catalogo de pecas e servicos no MongoDB com CRUD REST /api/v1/catalogo | 10 | 
| 7 | `fe2234e1008385e19309a6ac5688427097311075` | feat(api): itens N:M embutidos e versionamento imutavel de orcamentos com endpoints de itens e revisoes | 5 | 
| 8 | `fd92d8e7a9651be618bd87368e98bb60b4977701` | feat(integrador): sincroniza catalogo e itens N:M da OS via Redis Pub/Sub com modelo canonico | 6 | 
| 9 | `db82524675b444ac8c358d94b854ba6b9dabc59e` | feat(web): pagina /catalogo e historico de revisoes do orcamento no Kanban com testes Vitest | 4 | 
| 10 | `ee9f2da4ef1a98706f589993c600e5fef13dacb2` | docs: Secao 5 com instalacao, execucao, testes e Javadoc | 1 | 

Para ver os arquivos de qualquer commit: `git show --stat <hash>`.

## 4. Testes executados

Além de escrever os testes, executei os que já podiam rodar com a `main` no estado atual, nos módulos `os-core-orm` e `os-web`. Os módulos `os-desktop`, `os-api` e `os-integrador` ainda dependem de classes de outro integrante que não foram entregues, então seus testes só poderão ser executados quando a compilação for possível.

**os-core-orm** (`mvn -pl os-core-orm test`, 05/12/2026 às 17:30): 21 testes executados, 0 falhas, 0 erros, 0 ignorados, `BUILD SUCCESS` em 4,3 s. Os 3 testes que escrevi (`CatalogoEItemOrdemServicoRepositorioTest`, commit `4f67d3c`) fazem parte desse total, junto com os demais testes do módulo.

![Resultado do mvn test no os-core-orm: 21 testes, 0 falhas, BUILD SUCCESS](os-core-orm-test.png)

**os-web** (`npm test`, 05/12/2026 às 17:33): 2 arquivos de teste e 11 testes aprovados, 0 falhas, em 3,68 s. Os 2 testes de `HistoricoRevisoes.test.tsx` (commit `db82524`) passaram, assim como os 9 de `api.test.ts`, que incluem o caso das funções de catálogo, itens da OS e revisões. O aviso do Vite sobre o `configLoader` é só uma recomendação de configuração e não afetou o resultado.

![Resultado do npm test no os-web: 2 arquivos e 11 testes aprovados](os-web-test.png)

## 5. Como deixei o repositório

Depois dos meus commits, todas as classes que o projeto referenciava sobre catálogo, itens N:M, revisões de orçamento, exportação e sincronização do catálogo passaram a existir, e as camadas relacional, desktop, API, integrador e web passaram a ter o fluxo do catálogo e do orçamento versionado de ponta a ponta, com testes e com a Seção 5 explicando como instalar, executar e testar cada módulo. A compilação completa ainda depende de classes de outra parte do grupo (aprovação do cliente, métricas e sincronização reversa), que estão referenciadas na `main` mas ainda não foram entregues.