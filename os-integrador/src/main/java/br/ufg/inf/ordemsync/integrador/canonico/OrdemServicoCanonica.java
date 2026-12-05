package br.ufg.inf.ordemsync.integrador.canonico;

import br.ufg.inf.ordemsync.integrador.sincronizacao.AntiLoopHashService;
import br.ufg.inf.ordemsync.orm.Ativo;
import br.ufg.inf.ordemsync.orm.CatalogoItem;
import br.ufg.inf.ordemsync.orm.CategoriaAtivo;
import br.ufg.inf.ordemsync.orm.Cliente;
import br.ufg.inf.ordemsync.orm.ItemOrdemServico;
import br.ufg.inf.ordemsync.orm.LaudoTecnico;
import br.ufg.inf.ordemsync.orm.OrdemServico;
import br.ufg.inf.ordemsync.orm.PrioridadeOS;
import br.ufg.inf.ordemsync.orm.StatusOrdemServico;
import br.ufg.inf.ordemsync.orm.Tecnico;
import br.ufg.inf.ordemsync.orm.TipoCatalogoItem;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Modelo de Dados Canonico para a entidade Ordem de Servico (incluindo seu laudo tecnico 1:1
 * e os resumos de cliente, ativo e tecnico), desacoplando a representacao SQLite (ORMLite)
 * da representacao documental MongoDB (ODM) no barramento Redis Pub/Sub.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class OrdemServicoCanonica {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final AntiLoopHashService HASH_SERVICE = new AntiLoopHashService();

    private Integer idSql;
    private String idMongo;
    private String protocolo;
    private String status;
    private String prioridade;
    private String categoria;
    private String titulo;
    private String problemaRelatado;
    private String observacoes;
    private Double valorEstimado;
    private Double valorTotal;
    private String abertaEm;
    private String atualizadaEm;
    private String concluidaEm;

    private Integer clienteIdSql;
    private String clienteIdMongo;
    private String clienteNome;
    private String clienteDocumento;
    private String clienteTelefone;

    private Integer ativoIdSql;
    private String ativoIdMongo;
    private String ativoIdentificadorUnico;
    private String ativoMarca;
    private String ativoModelo;

    private Integer tecnicoIdSql;
    private String tecnicoIdMongo;
    private String tecnicoNome;
    private String tecnicoEspecialidade;
    private String tecnicoRegistroProfissional;

    private LaudoCanonico laudoTecnico;

    private List<ItemOrdemCanonico> itens = new ArrayList<>();

    /**
     * Subestrutura canonica que transporta uma linha do orcamento N:M (peca ou servico) da OS.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ItemOrdemCanonico {

        private Integer catalogoItemIdSql;
        private String catalogoItemIdMongo;
        private String codigo;
        private String nome;
        private String tipo;
        private String unidadeMedida;
        private Double quantidade;
        private Double valorUnitario;
        private Double desconto;
        private Double subtotal;

        /**
         * Construtor padrao para desserializacao JSON.
         */
        public ItemOrdemCanonico() {
        }

        /**
         * Cria um item de orcamento canonico preenchido.
         *
         * @param catalogoItemIdSql   ID SQLite do item de catalogo
         * @param catalogoItemIdMongo ObjectId MongoDB do item de catalogo
         * @param codigo              codigo unico do item
         * @param nome                nome descritivo da peca ou servico
         * @param tipo                tipo ({@code PECA} ou {@code SERVICO})
         * @param unidadeMedida       unidade comercial
         * @param quantidade          quantidade aplicada
         * @param valorUnitario       valor unitario em reais
         * @param desconto            desconto em reais
         * @param subtotal            subtotal calculado em reais
         */
        public ItemOrdemCanonico(
                Integer catalogoItemIdSql,
                String catalogoItemIdMongo,
                String codigo,
                String nome,
                String tipo,
                String unidadeMedida,
                Double quantidade,
                Double valorUnitario,
                Double desconto,
                Double subtotal) {
            this.catalogoItemIdSql = catalogoItemIdSql;
            this.catalogoItemIdMongo = catalogoItemIdMongo;
            this.codigo = codigo;
            this.nome = nome;
            this.tipo = tipo;
            this.unidadeMedida = unidadeMedida;
            this.quantidade = quantidade;
            this.valorUnitario = valorUnitario;
            this.desconto = desconto;
            this.subtotal = subtotal;
        }

        /**
         * Converte um {@link ItemOrdemServico} relacional para o formato canonico.
         *
         * @param item                entidade associativa SQLite
         * @param catalogoItemIdMongo ObjectId correlacionado do item de catalogo no MongoDB
         * @return instancia preenchida de {@link ItemOrdemCanonico}
         */
        public static ItemOrdemCanonico deItemSql(ItemOrdemServico item, String catalogoItemIdMongo) {
            if (item == null) {
                return null;
            }
            CatalogoItem cat = item.getCatalogoItem();
            return new ItemOrdemCanonico(
                    cat != null ? cat.getId() : null,
                    catalogoItemIdMongo,
                    cat != null ? cat.getCodigo() : null,
                    cat != null ? cat.getNome() : null,
                    cat != null && cat.getTipo() != null ? cat.getTipo().name() : TipoCatalogoItem.PECA.name(),
                    cat != null ? cat.getUnidadeMedida() : "UN",
                    item.getQuantidade(),
                    item.getValorUnitario(),
                    item.getDesconto(),
                    item.getSubtotal() != null ? item.getSubtotal() : item.recalcularSubtotal());
        }

        /** @return ID SQLite do item de catalogo */
        public Integer getCatalogoItemIdSql() { return catalogoItemIdSql; }
        /** @param catalogoItemIdSql ID SQLite do item de catalogo */
        public void setCatalogoItemIdSql(Integer catalogoItemIdSql) { this.catalogoItemIdSql = catalogoItemIdSql; }
        /** @return ObjectId MongoDB do item de catalogo */
        public String getCatalogoItemIdMongo() { return catalogoItemIdMongo; }
        /** @param catalogoItemIdMongo ObjectId MongoDB do item de catalogo */
        public void setCatalogoItemIdMongo(String catalogoItemIdMongo) { this.catalogoItemIdMongo = catalogoItemIdMongo; }
        /** @return codigo do item */
        public String getCodigo() { return codigo; }
        /** @param codigo codigo do item */
        public void setCodigo(String codigo) { this.codigo = codigo; }
        /** @return nome do item */
        public String getNome() { return nome; }
        /** @param nome nome do item */
        public void setNome(String nome) { this.nome = nome; }
        /** @return tipo ({@code PECA} ou {@code SERVICO}) */
        public String getTipo() { return tipo; }
        /** @param tipo tipo ({@code PECA} ou {@code SERVICO}) */
        public void setTipo(String tipo) { this.tipo = tipo; }
        /** @return unidade de medida */
        public String getUnidadeMedida() { return unidadeMedida; }
        /** @param unidadeMedida unidade de medida */
        public void setUnidadeMedida(String unidadeMedida) { this.unidadeMedida = unidadeMedida; }
        /** @return quantidade */
        public Double getQuantidade() { return quantidade; }
        /** @param quantidade quantidade */
        public void setQuantidade(Double quantidade) { this.quantidade = quantidade; }
        /** @return valor unitario */
        public Double getValorUnitario() { return valorUnitario; }
        /** @param valorUnitario valor unitario */
        public void setValorUnitario(Double valorUnitario) { this.valorUnitario = valorUnitario; }
        /** @return desconto */
        public Double getDesconto() { return desconto; }
        /** @param desconto desconto */
        public void setDesconto(Double desconto) { this.desconto = desconto; }
        /** @return subtotal */
        public Double getSubtotal() { return subtotal; }
        /** @param subtotal subtotal */
        public void setSubtotal(Double subtotal) { this.subtotal = subtotal; }
    }

    /**
     * Subestrutura canonica que transporta o laudo tecnico 1:1 vinculado a ordem de servico.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class LaudoCanonico {

        private String diagnostico;
        private String causaRaiz;
        private String solucao;
        private Integer garantiaDias;
        private String observacoes;
        private String emitidoEm;
        private String atualizadoEm;

        /**
         * Construtor padrao para desserializacao JSON.
         */
        public LaudoCanonico() {
        }

        /**
         * Cria um laudo canonico preenchido.
         *
         * @param diagnostico  diagnostico tecnico
         * @param causaRaiz    causa raiz identificada
         * @param solucao      solucao aplicada
         * @param garantiaDias prazo de garantia em dias
         * @param observacoes  observacoes complementares
         * @param emitidoEm    instante de emissao ISO-8601
         * @param atualizadoEm instante de atualizacao ISO-8601
         */
        public LaudoCanonico(
                String diagnostico,
                String causaRaiz,
                String solucao,
                Integer garantiaDias,
                String observacoes,
                String emitidoEm,
                String atualizadoEm) {
            this.diagnostico = diagnostico;
            this.causaRaiz = causaRaiz;
            this.solucao = solucao;
            this.garantiaDias = garantiaDias;
            this.observacoes = observacoes;
            this.emitidoEm = emitidoEm;
            this.atualizadoEm = atualizadoEm;
        }

        /**
         * Converte um {@link LaudoTecnico} relacional para o formato canonico.
         *
         * @param laudo entidade SQLite
         * @return instancia de {@link LaudoCanonico}
         */
        public static LaudoCanonico deLaudoSql(LaudoTecnico laudo) {
            if (laudo == null) {
                return null;
            }
            return new LaudoCanonico(
                    laudo.getDiagnostico(),
                    laudo.getCausaRaiz(),
                    laudo.getSolucao(),
                    laudo.getGarantiaDias(),
                    laudo.getObservacoes(),
                    laudo.getEmitidoEm(),
                    laudo.getAtualizadoEm());
        }

        /**
         * Retorna diagnostico tecnico.
         *
         * @return diagnostico tecnico
         */
        public String getDiagnostico() {
            return diagnostico;
        }

        /**
         * Define diagnostico tecnico.
         *
         * @param diagnostico diagnostico tecnico
         */
        public void setDiagnostico(String diagnostico) {
            this.diagnostico = diagnostico;
        }

        /**
         * Retorna causa raiz.
         *
         * @return causa raiz
         */
        public String getCausaRaiz() {
            return causaRaiz;
        }

        /**
         * Define causa raiz.
         *
         * @param causaRaiz causa raiz
         */
        public void setCausaRaiz(String causaRaiz) {
            this.causaRaiz = causaRaiz;
        }

        /**
         * Retorna solucao aplicada.
         *
         * @return solucao aplicada
         */
        public String getSolucao() {
            return solucao;
        }

        /**
         * Define solucao aplicada.
         *
         * @param solucao solucao aplicada
         */
        public void setSolucao(String solucao) {
            this.solucao = solucao;
        }

        /**
         * Retorna garantia em dias.
         *
         * @return garantia em dias
         */
        public Integer getGarantiaDias() {
            return garantiaDias;
        }

        /**
         * Define garantia em dias.
         *
         * @param garantiaDias garantia em dias
         */
        public void setGarantiaDias(Integer garantiaDias) {
            this.garantiaDias = garantiaDias;
        }

        /**
         * Retorna observacoes do laudo.
         *
         * @return observacoes do laudo
         */
        public String getObservacoes() {
            return observacoes;
        }

        /**
         * Define observacoes do laudo.
         *
         * @param observacoes observacoes do laudo
         */
        public void setObservacoes(String observacoes) {
            this.observacoes = observacoes;
        }

        /**
         * Retorna data/hora de emissao em ISO-8601.
         *
         * @return data/hora de emissao em ISO-8601
         */
        public String getEmitidoEm() {
            return emitidoEm;
        }

        /**
         * Define data/hora de emissao em ISO-8601.
         *
         * @param emitidoEm data/hora de emissao em ISO-8601
         */
        public void setEmitidoEm(String emitidoEm) {
            this.emitidoEm = emitidoEm;
        }

        /**
         * Retorna data/hora de atualizacao em ISO-8601.
         *
         * @return data/hora de atualizacao em ISO-8601
         */
        public String getAtualizadoEm() {
            return atualizadoEm;
        }

        /**
         * Define data/hora de atualizacao em ISO-8601.
         *
         * @param atualizadoEm data/hora de atualizacao em ISO-8601
         */
        public void setAtualizadoEm(String atualizadoEm) {
            this.atualizadoEm = atualizadoEm;
        }
    }

    /**
     * Construtor padrao para desserializacao JSON.
     */
    public OrdemServicoCanonica() {
    }

    /**
     * Converte uma entidade relacional {@link OrdemServico} e seu eventual {@link LaudoTecnico} 1:1
     * para o modelo canonico.
     *
     * @param ordem          entidade SQLite de origem
     * @param laudo          laudo tecnico 1:1 associado ou {@code null}
     * @param idMongo        identificador da ordem no MongoDB, quando ja conhecido
     * @param clienteIdMongo identificador do cliente no MongoDB, quando conhecido
     * @param ativoIdMongo   identificador do ativo no MongoDB, quando conhecido
     * @param tecnicoIdMongo identificador do tecnico no MongoDB, quando conhecido
     * @return instancia preenchida de {@link OrdemServicoCanonica}
     */
    public static OrdemServicoCanonica deOrdemServicoSql(
            OrdemServico ordem,
            LaudoTecnico laudo,
            String idMongo,
            String clienteIdMongo,
            String ativoIdMongo,
            String tecnicoIdMongo) {
        return deOrdemServicoSql(ordem, laudo, List.of(), idMongo, clienteIdMongo, ativoIdMongo, tecnicoIdMongo);
    }

    /**
     * Converte uma entidade relacional {@link OrdemServico}, seu eventual {@link LaudoTecnico} 1:1
     * e sua lista de {@link ItemOrdemServico} N:M para o modelo canonico.
     *
     * @param ordem          entidade SQLite de origem
     * @param laudo          laudo tecnico 1:1 associado ou {@code null}
     * @param itensSql       lista de itens N:M vinculados a ordem
     * @param idMongo        identificador da ordem no MongoDB, quando ja conhecido
     * @param clienteIdMongo identificador do cliente no MongoDB, quando conhecido
     * @param ativoIdMongo   identificador do ativo no MongoDB, quando conhecido
     * @param tecnicoIdMongo identificador do tecnico no MongoDB, quando conhecido
     * @return instancia preenchida de {@link OrdemServicoCanonica}
     */
    public static OrdemServicoCanonica deOrdemServicoSql(
            OrdemServico ordem,
            LaudoTecnico laudo,
            List<ItemOrdemServico> itensSql,
            String idMongo,
            String clienteIdMongo,
            String ativoIdMongo,
            String tecnicoIdMongo) {
        OrdemServicoCanonica c = new OrdemServicoCanonica();
        c.idSql = ordem.getId();
        c.idMongo = idMongo;
        c.protocolo = ordem.getProtocolo();
        c.status = ordem.getStatus() != null ? ordem.getStatus().name() : StatusOrdemServico.ABERTA.name();
        c.prioridade = ordem.getPrioridade() != null ? ordem.getPrioridade().name() : PrioridadeOS.NORMAL.name();
        c.titulo = ordem.getTitulo();
        c.problemaRelatado = ordem.getProblemaRelatado();
        c.observacoes = ordem.getObservacoes();
        c.valorEstimado = ordem.getValorEstimado() != null ? ordem.getValorEstimado() : 0.0;
        c.valorTotal = ordem.getValorTotal() != null ? ordem.getValorTotal() : 0.0;
        c.abertaEm = ordem.getAbertaEm();
        c.atualizadaEm = ordem.getAtualizadaEm();
        c.concluidaEm = ordem.getConcluidaEm();

        Cliente cli = ordem.getCliente();
        if (cli != null) {
            c.clienteIdSql = cli.getId();
            c.clienteIdMongo = clienteIdMongo;
            c.clienteNome = cli.getNome();
            c.clienteDocumento = cli.getDocumento();
            c.clienteTelefone = cli.getTelefone();
        }

        Ativo atv = ordem.getAtivo();
        if (atv != null) {
            c.ativoIdSql = atv.getId();
            c.ativoIdMongo = ativoIdMongo;
            c.categoria = atv.getCategoria() != null
                    ? atv.getCategoria().name()
                    : CategoriaAtivo.SERVICO_GERAL.name();
            c.ativoIdentificadorUnico = atv.getIdentificadorUnico();
            c.ativoMarca = atv.getMarca();
            c.ativoModelo = atv.getModelo();
        } else {
            c.categoria = CategoriaAtivo.SERVICO_GERAL.name();
        }

        Tecnico tec = ordem.getTecnico();
        if (tec != null) {
            c.tecnicoIdSql = tec.getId();
            c.tecnicoIdMongo = tecnicoIdMongo;
            c.tecnicoNome = tec.getNome();
            c.tecnicoEspecialidade = tec.getEspecialidade();
            c.tecnicoRegistroProfissional = tec.getRegistroProfissional();
        }

        c.laudoTecnico = LaudoCanonico.deLaudoSql(laudo);
        if (itensSql != null && !itensSql.isEmpty()) {
            List<ItemOrdemCanonico> lista = new ArrayList<>(itensSql.size());
            for (ItemOrdemServico item : itensSql) {
                ItemOrdemCanonico convertido = ItemOrdemCanonico.deItemSql(item, null);
                if (convertido != null) {
                    lista.add(convertido);
                }
            }
            c.itens = lista;
        }
        return c;
    }

    /**
     * Reconstroi uma instancia de {@link OrdemServicoCanonica} a partir do payload JSON gravado
     * pelo {@code OrdemServicoDesktopService} na tabela {@code eventos_outbox}.
     *
     * @param payloadOutboxJson texto JSON gravado em {@code EventoOutbox.payloadJson}
     * @param idMongo           identificador correlacionado da OS no MongoDB, se conhecido
     * @param clienteIdMongo    identificador correlacionado do cliente no MongoDB, se conhecido
     * @param ativoIdMongo      identificador correlacionado do ativo no MongoDB, se conhecido
     * @param tecnicoIdMongo    identificador correlacionado do tecnico no MongoDB, se conhecido
     * @return instancia preenchida de {@link OrdemServicoCanonica}
     */
    public static OrdemServicoCanonica dePayloadOutbox(
            String payloadOutboxJson,
            String idMongo,
            String clienteIdMongo,
            String ativoIdMongo,
            String tecnicoIdMongo) {
        try {
            JsonNode raiz = MAPPER.readTree(payloadOutboxJson);
            OrdemServicoCanonica c = new OrdemServicoCanonica();
            c.idSql = textoOuInt(raiz, "id");
            c.idMongo = idMongo;
            c.protocolo = texto(raiz, "protocolo");
            c.status = textoOuPadrao(raiz, "status", StatusOrdemServico.ABERTA.name());
            c.prioridade = textoOuPadrao(raiz, "prioridade", PrioridadeOS.NORMAL.name());
            c.titulo = texto(raiz, "titulo");
            c.problemaRelatado = texto(raiz, "problemaRelatado");
            c.observacoes = texto(raiz, "observacoes");
            c.valorEstimado = raiz.hasNonNull("valorEstimado") ? raiz.get("valorEstimado").asDouble() : 0.0;
            c.valorTotal = raiz.hasNonNull("valorTotal") ? raiz.get("valorTotal").asDouble() : 0.0;
            c.abertaEm = texto(raiz, "abertaEm");
            c.atualizadaEm = texto(raiz, "atualizadaEm");
            c.concluidaEm = texto(raiz, "concluidaEm");

            JsonNode cli = raiz.path("cliente");
            if (cli.isObject()) {
                c.clienteIdSql = textoOuInt(cli, "id");
                c.clienteIdMongo = clienteIdMongo;
                c.clienteNome = texto(cli, "nome");
                c.clienteDocumento = texto(cli, "documento");
                c.clienteTelefone = texto(cli, "telefone");
            }

            JsonNode atv = raiz.path("ativo");
            if (atv.isObject()) {
                c.ativoIdSql = textoOuInt(atv, "id");
                c.ativoIdMongo = ativoIdMongo;
                c.categoria = textoOuPadrao(atv, "categoria", CategoriaAtivo.SERVICO_GERAL.name());
                c.ativoIdentificadorUnico = texto(atv, "identificadorUnico");
                c.ativoMarca = texto(atv, "marca");
                c.ativoModelo = texto(atv, "modelo");
            } else {
                c.categoria = textoOuPadrao(raiz, "categoria", CategoriaAtivo.SERVICO_GERAL.name());
            }

            JsonNode tec = raiz.path("tecnico");
            if (tec.isObject()) {
                c.tecnicoIdSql = textoOuInt(tec, "id");
                c.tecnicoIdMongo = tecnicoIdMongo;
                c.tecnicoNome = texto(tec, "nome");
                c.tecnicoEspecialidade = texto(tec, "especialidade");
                c.tecnicoRegistroProfissional = texto(tec, "registroProfissional");
            }

            JsonNode laudo = raiz.path("laudoTecnico");
            if (laudo.isObject()) {
                c.laudoTecnico = new LaudoCanonico(
                        texto(laudo, "diagnostico"),
                        texto(laudo, "causaRaiz"),
                        texto(laudo, "solucao"),
                        laudo.hasNonNull("garantiaDias") ? laudo.get("garantiaDias").asInt() : 90,
                        texto(laudo, "observacoes"),
                        texto(laudo, "emitidoEm"),
                        texto(laudo, "atualizadoEm"));
            }

            JsonNode itensNode = raiz.path("itens");
            if (itensNode.isArray()) {
                List<ItemOrdemCanonico> listaItens = new ArrayList<>();
                for (JsonNode itemNode : itensNode) {
                    if (itemNode.isObject()) {
                        listaItens.add(new ItemOrdemCanonico(
                                textoOuInt(itemNode, "catalogoItemIdSql"),
                                texto(itemNode, "catalogoItemIdMongo"),
                                texto(itemNode, "codigo"),
                                texto(itemNode, "nome"),
                                textoOuPadrao(itemNode, "tipo", TipoCatalogoItem.PECA.name()),
                                textoOuPadrao(itemNode, "unidadeMedida", "UN"),
                                itemNode.hasNonNull("quantidade") ? itemNode.get("quantidade").asDouble() : 1.0,
                                itemNode.hasNonNull("valorUnitario") ? itemNode.get("valorUnitario").asDouble() : 0.0,
                                itemNode.hasNonNull("desconto") ? itemNode.get("desconto").asDouble() : 0.0,
                                itemNode.hasNonNull("subtotal") ? itemNode.get("subtotal").asDouble() : 0.0));
                    }
                }
                c.itens = listaItens;
            }
            return c;
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Payload outbox de OrdemServico invalido", e);
        }
    }

    /**
     * Calcula o resumo SHA-256 deterministico dos atributos de negocio da ordem e de seu laudo 1:1
     * para bloqueio anti-loop na sincronizacao.
     *
     * @return hash SHA-256 em hexadecimal minusculo
     */
    public String calcularHashSha256() {
        String valorFormatado = valorEstimado != null
                ? String.format(Locale.ROOT, "%.2f", valorEstimado)
                : "0.00";
        String valorTotalFormatado = valorTotal != null
                ? String.format(Locale.ROOT, "%.2f", valorTotal)
                : "0.00";
        StringBuilder resumoItens = new StringBuilder();
        if (itens != null) {
            for (ItemOrdemCanonico item : itens) {
                if (item != null) {
                    resumoItens.append(item.getCodigo() != null ? item.getCodigo().trim().toUpperCase(Locale.ROOT) : "")
                            .append(':')
                            .append(item.getNome() != null ? item.getNome().trim() : "")
                            .append(':')
                            .append(item.getTipo() != null ? item.getTipo().trim().toUpperCase(Locale.ROOT) : "")
                            .append(':')
                            .append(String.format(Locale.ROOT, "%.2f", item.getQuantidade() != null ? item.getQuantidade() : 0.0))
                            .append(':')
                            .append(String.format(Locale.ROOT, "%.2f", item.getValorUnitario() != null ? item.getValorUnitario() : 0.0))
                            .append(':')
                            .append(String.format(Locale.ROOT, "%.2f", item.getDesconto() != null ? item.getDesconto() : 0.0))
                            .append(';');
                }
            }
        }
        return HASH_SERVICE.calcularHashCampos(
                protocolo != null ? protocolo.trim().toUpperCase(Locale.ROOT) : "",
                status != null ? status.trim().toUpperCase(Locale.ROOT) : "",
                prioridade != null ? prioridade.trim().toUpperCase(Locale.ROOT) : "",
                categoria != null ? categoria.trim().toUpperCase(Locale.ROOT) : "",
                titulo,
                problemaRelatado,
                observacoes,
                valorFormatado,
                valorTotalFormatado,
                resumoItens.toString(),
                clienteDocumento,
                ativoIdentificadorUnico,
                tecnicoRegistroProfissional,
                laudoTecnico != null ? laudoTecnico.getDiagnostico() : "",
                laudoTecnico != null ? laudoTecnico.getCausaRaiz() : "",
                laudoTecnico != null ? laudoTecnico.getSolucao() : "",
                laudoTecnico != null && laudoTecnico.getGarantiaDias() != null
                        ? String.valueOf(laudoTecnico.getGarantiaDias())
                        : "",
                laudoTecnico != null ? laudoTecnico.getObservacoes() : "");
    }

    /**
     * Serializa este objeto canonico em JSON.
     *
     * @return string JSON
     */
    public String paraJson() {
        try {
            return MAPPER.writeValueAsString(this);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Falha ao serializar OrdemServicoCanonica para JSON", e);
        }
    }

    /**
     * Desserializa um JSON em {@link OrdemServicoCanonica}.
     *
     * @param json texto JSON
     * @return instancia desserializada
     */
    public static OrdemServicoCanonica deJson(String json) {
        try {
            return MAPPER.readValue(json, OrdemServicoCanonica.class);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("JSON de OrdemServicoCanonica invalido", e);
        }
    }

    private static String texto(JsonNode node, String campo) {
        return node.hasNonNull(campo) ? node.get(campo).asText() : null;
    }

    private static String textoOuPadrao(JsonNode node, String campo, String padrao) {
        String valor = texto(node, campo);
        return (valor == null || valor.isBlank()) ? padrao : valor;
    }

    private static Integer textoOuInt(JsonNode node, String campo) {
        return node.hasNonNull(campo) ? node.get(campo).asInt() : null;
    }

    /**
     * Retorna ID numerico SQLite da OS.
     *
     * @return ID numerico SQLite da OS
     */
    public Integer getIdSql() {
        return idSql;
    }

    /**
     * Define ID numerico SQLite da OS.
     *
     * @param idSql ID numerico SQLite da OS
     */
    public void setIdSql(Integer idSql) {
        this.idSql = idSql;
    }

    /**
     * Retorna ObjectId MongoDB da OS.
     *
     * @return ObjectId MongoDB da OS
     */
    public String getIdMongo() {
        return idMongo;
    }

    /**
     * Define ObjectId MongoDB da OS.
     *
     * @param idMongo ObjectId MongoDB da OS
     */
    public void setIdMongo(String idMongo) {
        this.idMongo = idMongo;
    }

    /**
     * Retorna protocolo unico da OS.
     *
     * @return protocolo unico da OS
     */
    public String getProtocolo() {
        return protocolo;
    }

    /**
     * Define protocolo unico da OS.
     *
     * @param protocolo protocolo unico da OS
     */
    public void setProtocolo(String protocolo) {
        this.protocolo = protocolo;
    }

    /**
     * Retorna status atual.
     *
     * @return status atual
     */
    public String getStatus() {
        return status;
    }

    /**
     * Define status atual.
     *
     * @param status status atual
     */
    public void setStatus(String status) {
        this.status = status;
    }

    /**
     * Retorna prioridade da OS.
     *
     * @return prioridade da OS
     */
    public String getPrioridade() {
        return prioridade;
    }

    /**
     * Define prioridade da OS.
     *
     * @param prioridade prioridade da OS
     */
    public void setPrioridade(String prioridade) {
        this.prioridade = prioridade;
    }

    /**
     * Retorna categoria do ativo.
     *
     * @return categoria do ativo
     */
    public String getCategoria() {
        return categoria;
    }

    /**
     * Define categoria do ativo.
     *
     * @param categoria categoria do ativo
     */
    public void setCategoria(String categoria) {
        this.categoria = categoria;
    }

    /**
     * Retorna titulo resumido.
     *
     * @return titulo resumido
     */
    public String getTitulo() {
        return titulo;
    }

    /**
     * Define titulo resumido.
     *
     * @param titulo titulo resumido
     */
    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    /**
     * Retorna problema relatado.
     *
     * @return problema relatado
     */
    public String getProblemaRelatado() {
        return problemaRelatado;
    }

    /**
     * Define problema relatado.
     *
     * @param problemaRelatado problema relatado
     */
    public void setProblemaRelatado(String problemaRelatado) {
        this.problemaRelatado = problemaRelatado;
    }

    /**
     * Retorna observacoes da OS.
     *
     * @return observacoes da OS
     */
    public String getObservacoes() {
        return observacoes;
    }

    /**
     * Define observacoes da OS.
     *
     * @param observacoes observacoes da OS
     */
    public void setObservacoes(String observacoes) {
        this.observacoes = observacoes;
    }

    /**
     * Retorna valor estimado.
     *
     * @return valor estimado
     */
    public Double getValorEstimado() {
        return valorEstimado;
    }

    /**
     * Define valor estimado.
     *
     * @param valorEstimado valor estimado
     */
    public void setValorEstimado(Double valorEstimado) {
        this.valorEstimado = valorEstimado;
    }

    /**
     * Retorna instante de abertura ISO-8601.
     *
     * @return instante de abertura ISO-8601
     */
    public String getAbertaEm() {
        return abertaEm;
    }

    /**
     * Define instante de abertura ISO-8601.
     *
     * @param abertaEm instante de abertura ISO-8601
     */
    public void setAbertaEm(String abertaEm) {
        this.abertaEm = abertaEm;
    }

    /**
     * Retorna instante da ultima atualizacao ISO-8601.
     *
     * @return instante da ultima atualizacao ISO-8601
     */
    public String getAtualizadaEm() {
        return atualizadaEm;
    }

    /**
     * Define instante da ultima atualizacao ISO-8601.
     *
     * @param atualizadaEm instante da ultima atualizacao ISO-8601
     */
    public void setAtualizadaEm(String atualizadaEm) {
        this.atualizadaEm = atualizadaEm;
    }

    /**
     * Retorna instante de conclusao ISO-8601.
     *
     * @return instante de conclusao ISO-8601
     */
    public String getConcluidaEm() {
        return concluidaEm;
    }

    /**
     * Define instante de conclusao ISO-8601.
     *
     * @param concluidaEm instante de conclusao ISO-8601
     */
    public void setConcluidaEm(String concluidaEm) {
        this.concluidaEm = concluidaEm;
    }

    /**
     * Retorna ID SQLite do cliente.
     *
     * @return ID SQLite do cliente
     */
    public Integer getClienteIdSql() {
        return clienteIdSql;
    }

    /**
     * Define ID SQLite do cliente.
     *
     * @param clienteIdSql ID SQLite do cliente
     */
    public void setClienteIdSql(Integer clienteIdSql) {
        this.clienteIdSql = clienteIdSql;
    }

    /**
     * Retorna ID MongoDB do cliente.
     *
     * @return ID MongoDB do cliente
     */
    public String getClienteIdMongo() {
        return clienteIdMongo;
    }

    /**
     * Define ID MongoDB do cliente.
     *
     * @param clienteIdMongo ID MongoDB do cliente
     */
    public void setClienteIdMongo(String clienteIdMongo) {
        this.clienteIdMongo = clienteIdMongo;
    }

    /**
     * Retorna nome do cliente.
     *
     * @return nome do cliente
     */
    public String getClienteNome() {
        return clienteNome;
    }

    /**
     * Define nome do cliente.
     *
     * @param clienteNome nome do cliente
     */
    public void setClienteNome(String clienteNome) {
        this.clienteNome = clienteNome;
    }

    /**
     * Retorna CPF/CNPJ do cliente.
     *
     * @return CPF/CNPJ do cliente
     */
    public String getClienteDocumento() {
        return clienteDocumento;
    }

    /**
     * Define CPF/CNPJ do cliente.
     *
     * @param clienteDocumento CPF/CNPJ do cliente
     */
    public void setClienteDocumento(String clienteDocumento) {
        this.clienteDocumento = clienteDocumento;
    }

    /**
     * Retorna telefone do cliente.
     *
     * @return telefone do cliente
     */
    public String getClienteTelefone() {
        return clienteTelefone;
    }

    /**
     * Define telefone do cliente.
     *
     * @param clienteTelefone telefone do cliente
     */
    public void setClienteTelefone(String clienteTelefone) {
        this.clienteTelefone = clienteTelefone;
    }

    /**
     * Retorna ID SQLite do ativo.
     *
     * @return ID SQLite do ativo
     */
    public Integer getAtivoIdSql() {
        return ativoIdSql;
    }

    /**
     * Define ID SQLite do ativo.
     *
     * @param ativoIdSql ID SQLite do ativo
     */
    public void setAtivoIdSql(Integer ativoIdSql) {
        this.ativoIdSql = ativoIdSql;
    }

    /**
     * Retorna ID MongoDB do ativo.
     *
     * @return ID MongoDB do ativo
     */
    public String getAtivoIdMongo() {
        return ativoIdMongo;
    }

    /**
     * Define ID MongoDB do ativo.
     *
     * @param ativoIdMongo ID MongoDB do ativo
     */
    public void setAtivoIdMongo(String ativoIdMongo) {
        this.ativoIdMongo = ativoIdMongo;
    }

    /**
     * Retorna identificador unico do ativo.
     *
     * @return identificador unico do ativo
     */
    public String getAtivoIdentificadorUnico() {
        return ativoIdentificadorUnico;
    }

    /**
     * Define identificador unico do ativo.
     *
     * @param ativoIdentificadorUnico identificador unico do ativo
     */
    public void setAtivoIdentificadorUnico(String ativoIdentificadorUnico) {
        this.ativoIdentificadorUnico = ativoIdentificadorUnico;
    }

    /**
     * Retorna marca do ativo.
     *
     * @return marca do ativo
     */
    public String getAtivoMarca() {
        return ativoMarca;
    }

    /**
     * Define marca do ativo.
     *
     * @param ativoMarca marca do ativo
     */
    public void setAtivoMarca(String ativoMarca) {
        this.ativoMarca = ativoMarca;
    }

    /**
     * Retorna modelo do ativo.
     *
     * @return modelo do ativo
     */
    public String getAtivoModelo() {
        return ativoModelo;
    }

    /**
     * Define modelo do ativo.
     *
     * @param ativoModelo modelo do ativo
     */
    public void setAtivoModelo(String ativoModelo) {
        this.ativoModelo = ativoModelo;
    }

    /**
     * Retorna ID SQLite do tecnico.
     *
     * @return ID SQLite do tecnico
     */
    public Integer getTecnicoIdSql() {
        return tecnicoIdSql;
    }

    /**
     * Define ID SQLite do tecnico.
     *
     * @param tecnicoIdSql ID SQLite do tecnico
     */
    public void setTecnicoIdSql(Integer tecnicoIdSql) {
        this.tecnicoIdSql = tecnicoIdSql;
    }

    /**
     * Retorna ID MongoDB do tecnico.
     *
     * @return ID MongoDB do tecnico
     */
    public String getTecnicoIdMongo() {
        return tecnicoIdMongo;
    }

    /**
     * Define ID MongoDB do tecnico.
     *
     * @param tecnicoIdMongo ID MongoDB do tecnico
     */
    public void setTecnicoIdMongo(String tecnicoIdMongo) {
        this.tecnicoIdMongo = tecnicoIdMongo;
    }

    /**
     * Retorna nome do tecnico.
     *
     * @return nome do tecnico
     */
    public String getTecnicoNome() {
        return tecnicoNome;
    }

    /**
     * Define nome do tecnico.
     *
     * @param tecnicoNome nome do tecnico
     */
    public void setTecnicoNome(String tecnicoNome) {
        this.tecnicoNome = tecnicoNome;
    }

    /**
     * Retorna especialidade do tecnico.
     *
     * @return especialidade do tecnico
     */
    public String getTecnicoEspecialidade() {
        return tecnicoEspecialidade;
    }

    /**
     * Define especialidade do tecnico.
     *
     * @param tecnicoEspecialidade especialidade do tecnico
     */
    public void setTecnicoEspecialidade(String tecnicoEspecialidade) {
        this.tecnicoEspecialidade = tecnicoEspecialidade;
    }

    /**
     * Retorna registro profissional do tecnico.
     *
     * @return registro profissional do tecnico
     */
    public String getTecnicoRegistroProfissional() {
        return tecnicoRegistroProfissional;
    }

    /**
     * Define registro profissional do tecnico.
     *
     * @param tecnicoRegistroProfissional registro profissional do tecnico
     */
    public void setTecnicoRegistroProfissional(String tecnicoRegistroProfissional) {
        this.tecnicoRegistroProfissional = tecnicoRegistroProfissional;
    }

    /**
     * Retorna laudo tecnico 1:1 canonico ou {@code null}.
     *
     * @return laudo tecnico 1:1 canonico ou {@code null}
     */
    public LaudoCanonico getLaudoTecnico() {
        return laudoTecnico;
    }

    /**
     * Define laudo tecnico 1:1 canonico.
     *
     * @param laudoTecnico laudo tecnico 1:1 canonico
     */
    public void setLaudoTecnico(LaudoCanonico laudoTecnico) {
        this.laudoTecnico = laudoTecnico;
    }

    /**
     * Retorna o valor total consolidado dos itens da OS.
     *
     * @return valor total em reais
     */
    public Double getValorTotal() {
        return valorTotal;
    }

    /**
     * Define o valor total consolidado dos itens da OS.
     *
     * @param valorTotal valor total em reais
     */
    public void setValorTotal(Double valorTotal) {
        this.valorTotal = valorTotal;
    }

    /**
     * Retorna a lista canonica de itens N:M (pecas e servicos) da ordem de servico.
     *
     * @return lista de {@link ItemOrdemCanonico}
     */
    public List<ItemOrdemCanonico> getItens() {
        return itens;
    }

    /**
     * Define a lista canonica de itens N:M da ordem de servico.
     *
     * @param itens lista de itens
     */
    public void setItens(List<ItemOrdemCanonico> itens) {
        this.itens = itens != null ? new ArrayList<>(itens) : new ArrayList<>();
    }

    @Override
    public boolean equals(Object outro) {
        if (this == outro) {
            return true;
        }
        if (!(outro instanceof OrdemServicoCanonica that)) {
            return false;
        }
        return Objects.equals(idSql, that.idSql)
                && Objects.equals(idMongo, that.idMongo)
                && Objects.equals(protocolo, that.protocolo);
    }

    @Override
    public int hashCode() {
        return Objects.hash(idSql, idMongo, protocolo);
    }
}
