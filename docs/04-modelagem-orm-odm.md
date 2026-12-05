# 4. Modelagem ORM, ODM Polimorfico e Integracao Canonica

## 4.1 Modelagem Relacional (SQLite / ORMLite)

No modulo `os-core-orm`, a persistencia local do aplicativo desktop utiliza SQLite com ORMLite e restricoes de integridade referencial ativas (`PRAGMA foreign_keys = ON`). A Fatia 2 expande o esquema inicial com as entidades `Ativo`, `Tecnico` e o enum `CategoriaAtivo`:

- **Relacionamento 1:N (`Cliente` -> `Ativo`)**: um cliente pode possuir zero ou muitos ativos cadastrados na tabela `ativos`. No lado N, `Ativo` declara a chave estrangeira `cliente_id` mapeada com `@DatabaseField(foreign = true, foreignAutoRefresh = true, canBeNull = false, columnName = "cliente_id")`.
- **Classificacao por categoria (`CategoriaAtivo`)**: enum persistido como texto (`DataType.ENUM_STRING`) com os valores `ELETRONICO`, `VEICULO`, `PREDIAL_CLIMATIZACAO` e `SERVICO_GERAL`.
- **Restricoes de unicidade**: `Cliente.documento`, `Ativo.identificador_unico` (numero de serie, placa ou codigo patrimonial) e `Tecnico.registro_profissional` possuem indices unicos que servem tanto para validacao local quanto para correlacao na sincronizacao.
- **Fila transacional local (`EventoOutbox`)**: cada operacao de criacao, atualizacao ou exclusao nas telas JavaFX de Clientes, Ativos e Tecnicos grava o estado serializado na tabela `eventos_outbox` para entrega assincrona via Redis.

![Diagrama de Classes ORM](diagramas/classes-orm.png)

Codigo fonte do diagrama: [classes-orm.puml](diagramas/classes-orm.puml).

## 4.2 Modelagem Documental ODM (MongoDB + Polimorfismo `@TypeAlias`)

Na `os-api` (Spring Boot 4.2 + Spring Data MongoDB), o dominio combina referencias entre colecoes e documentos embutidos polimorficos:

1. **Colecao `clientes` (`ClienteDocumento`, `@TypeAlias("cliente")`)**: armazena dados cadastrais do cliente e o `idSql` correlacionado quando originado do ambiente desktop.
2. **Colecao `ativos` (`AtivoDocumento`, `@TypeAlias("ativo")`)**: referencia o proprietario via `clienteId` (indexado) e embute `fichaTecnica` do tipo abstrato `FichaTecnicaBase`.
3. **Hierarquia polimorfica de fichas tecnicas (`@TypeAlias`)**:
   - `FichaEletronico` (`@TypeAlias("ficha_eletronico")`): `numeroSerie`, `processador`, `memoriaRam`, `armazenamento`, `sistemaOperacional`, `voltagem` e `acessoriosEntregues`.
   - `FichaVeiculo` (`@TypeAlias("ficha_veiculo")`): `placa`, `chassi`, `anoFabricacao`, `quilometragem`, `combustivel` e `cor`.
   - `FichaPredialClimatizacao` (`@TypeAlias("ficha_predial_climatizacao")`): `capacidadeBtu`, `tensaoEletrica`, `tipoGasRefrigerante`, `localInstalacao`, `ambiente` e `pressaoTrabalho`.
   - `FichaServicoGeral` (`@TypeAlias("ficha_servico_geral")`): aplica o **Attribute Pattern** por meio de `List<AtributoDinamico>` contendo `chave`, `valor` e `unidade`, atendendo equipamentos atipicos e categorias customizadas sem exigir migracoes de esquema.
4. **Colecao `tecnicos` (`TecnicoDocumento`, `@TypeAlias("tecnico")`)**: armazena `nome`, `especialidade`, `registroProfissional` (unico) e indicador `ativo`.
5. **Colecao `templates_categoria` (`TemplateCategoriaDocumento`, `@TypeAlias("template_categoria")`)**: mantem os checklists de inspecao e definicoes de `CampoTemplate` por setor. O componente `InicializadorTemplatesCategoria` (`CommandLineRunner`) provisiona de forma idempotente os 4 templates iniciais (`ELETRONICO`, `VEICULO`, `PREDIAL_CLIMATIZACAO` e `SERVICO_GERAL`) na inicializacao da API, e o endpoint `POST /api/v1/templates-categoria` permite criar novas categorias customizadas em tempo de execucao.

O uso de `@TypeAlias` garante que o campo discriminador `_class` no BSON armazene apelidos curtos e estaveis em vez de nomes qualificados de classes Java, protegendo documentos ja persistidos contra refatoracoes de pacotes. Na camada REST (Jackson 3), a anotacao `@JsonTypeInfo(property = "tipoFicha")` permite serializar e desserializar as quatro fichas tanto em `application/json` quanto em `application/xml`.

![Diagrama ODM MongoDB](diagramas/odm-mongo.png)

Codigo fonte do diagrama: [odm-mongo.puml](diagramas/odm-mongo.puml).

## 4.3 Modelo Canonico e Protecao Anti-Loop SHA-256

Para desacoplar o banco relacional local do banco documental central, o modulo `os-integrador` utiliza tres modelos canonicos (`ClienteCanonico`, `AtivoCanonico` e `TecnicoCanonico`) transportados no envelope `EventoCrud` pelos canais Redis Pub/Sub:

| Entidade | Canal Redis | Chave Natural | Correlacao de IDs |
| :--- | :--- | :--- | :--- |
| Cliente | `ordemsync:clientes` | `documento` (CPF/CNPJ) | `mapeamento_ids` (`CLIENTE`) |
| Ativo | `ordemsync:ativos` | `identificadorUnico` | `mapeamento_ids` (`ATIVO`) + resolucao de `clienteId` |
| Tecnico | `ordemsync:tecnicos` | `registroProfissional` | `mapeamento_ids` (`TECNICO`) |

O componente `AntiLoopHashService` evita ciclos infinitos de sincronizacao combinando tres mecanismos:

1. **Normalizacao canonica e SHA-256**: gera um resumo SHA-256 deterministico sobre o payload canonico (ordenando chaves JSON recursivamente antes do hash) ou sobre os campos de negocio normalizados.
2. **Bloqueio de retorno a propria origem**: rejeita imediatamente qualquer `EventoCrud` cuja `origem` (`DESKTOP_SQLITE` ou `API_MONGODB`) coincida com o ambiente de destino que esta processando a mensagem.
3. **Bloqueio de eco por hash identico**: compara o hash atual com `MapeamentoId.ultimoHash` (persistido no SQLite) e com o historico concorrente em memoria, descartando mensagens repetidas que nao representam alteracao efetiva de dados.
