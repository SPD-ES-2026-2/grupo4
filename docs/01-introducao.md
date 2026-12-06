# 1. Introducao

## 1.1 Contexto e Motivacao

Empresas de assistencia tecnica e manutencao de equipamentos frequentemente operam em dois cenarios complementares que impoem requisitos distintos a infraestrutura de software. No atendimento presencial de balcao e na bancada tecnica, a operacao nao pode parar diante de oscilacoes na conexao com a internet: atendentes e tecnicos precisam cadastrar clientes, registrar entradas de equipamentos e atualizar o andamento de ordens de servico continuamente. Por outro lado, gestores e clientes externos demandam acesso web atualizado para consultar situacoes de atendimento, visualizar historicos e aprovar orcamentos a distancia.

Sistemas puramente locais isolam os dados na estacao de trabalho, dificultando a consolidacao gerencial e o acompanhamento pelo cliente. Sistemas exclusivamente dependentes da nuvem, por sua vez, interrompem o fluxo de atendimento sempre que ocorre indisponibilidade de rede. O **OrdemSync** foi concebido para conciliar esses dois requisitos por meio de uma arquitetura hibrida que combina persistencia relacional local em modo *offline-first* com persistencia documental centralizada e sincronizacao assincrona orientada a eventos.

## 1.2 Objetivo do Sistema

O objetivo do OrdemSync e fornecer uma plataforma integrada para gestao de ordens de servico de assistencia tecnica, abrangendo desde o cadastro de clientes e equipamentos ate o ciclo completo de diagnostico, orcamento, execucao e entrega, mantendo consistencia eventual entre:

1. **Aplicacao Desktop (`os-desktop`)**: interface JavaFX 21 no padrao MVC acoplada ao modulo de persistencia relacional `os-core-orm` (ORMLite + SQLite), capaz de operar sem conectividade de rede registrando alteracoes locais em uma fila transacional (*Transactional Outbox*).
2. **API REST Documental (`os-api`)**: servico backend em Spring Boot 4.2 com Spring Data MongoDB (ODM), documentacao OpenAPI 3, validacao Jakarta Validation, respostas de erro no padrao RFC 9457 (`ProblemDetail`) e negociacao de conteudo em JSON e XML.
3. **Integrador Assincrono (`os-integrador`)**: servico Java conectado ao barramento Redis 7.4 via Lettuce (Pub/Sub), responsavel por traduzir registros entre SQLite e MongoDB usando um Modelo de Dados Canonico, manter tabela local de correlacao de chaves (`MapeamentoId`) e impedir loops infinitos de sincronizacao por meio de resumo criptografico SHA-256.
4. **Portal Web (`os-web`)**: interface responsiva em Next.js 16.5, React 19, TypeScript estrito e Tailwind CSS consumindo a `os-api`, mantendo identidade visual unificada com o cliente desktop.

## 1.3 Escopo da Entrega Inicial (Fatia 1)

Para validar a arquitetura de ponta a ponta antes de expandir o dominio completo, adotou-se a estrategia de entregas por fatias verticais. A **Fatia 1** estabelece toda a fundacao multi-modulo do projeto (Maven pai em Java 21 e ambiente Docker Compose com MongoDB 7 e Redis 7.4) e implementa integralmente a vertical da entidade **Cliente** em todas as camadas:

- Persistencia relacional SQLite (`Cliente`, `EventoOutbox`, `Database` e repositorios genericos em `os-core-orm`).
- Interface desktop MVC com menu lateral preparado para os modulos futuros e CRUD completo de clientes gravando na fila `EventoOutbox`.
- Endpoints REST `/api/v1/clientes` na `os-api` com persistencia ODM no MongoDB, CORS configurado para o portal web, validacao e suporte a JSON e XML.
- Base de integracao Redis Pub/Sub no canal `ordemsync:clientes` com `ClienteCanonico`, `EventoCrud`, `MapeamentoId` e sincronizacao com deteccao de duplicidade via SHA-256.
- Portal web com layout base, cliente HTTP centralizado (`src/lib/api.ts`) e pagina `/clientes` integrada a `os-api`.

## 1.4 Publico-Alvo e Beneficios Esperados

O sistema atende tres perfis principais: **atendentes de balcao** (cadastro rapido e abertura de atendimentos mesmo sem internet), **tecnicos e gestores** (acompanhamento de fila, diagnosticos e historicos no desktop ou navegador) e **clientes finais** (acompanhamento remoto e aprovacao de orcamentos nas etapas seguintes do projeto). A separacao modular garante baixo acoplamento entre camadas de persistencia, facilita testes unitarios totalmente offline e permite evolucao incremental controlada.
