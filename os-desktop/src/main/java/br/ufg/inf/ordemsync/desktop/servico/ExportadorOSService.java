package br.ufg.inf.ordemsync.desktop.servico;

import br.ufg.inf.ordemsync.orm.Ativo;
import br.ufg.inf.ordemsync.orm.CatalogoItem;
import br.ufg.inf.ordemsync.orm.Cliente;
import br.ufg.inf.ordemsync.orm.ItemOrdemServico;
import br.ufg.inf.ordemsync.orm.ItemOrdemServicoRepositorio;
import br.ufg.inf.ordemsync.orm.LaudoTecnico;
import br.ufg.inf.ordemsync.orm.LaudoTecnicoRepositorio;
import br.ufg.inf.ordemsync.orm.OrdemServico;
import br.ufg.inf.ordemsync.orm.OrdemServicoRepositorio;
import br.ufg.inf.ordemsync.orm.Tecnico;
import br.ufg.inf.ordemsync.orm.TipoCatalogoItem;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlElementWrapper;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlProperty;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlRootElement;
import com.fasterxml.jackson.dataformat.xml.ser.ToXmlGenerator;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Servico responsavel por exportar uma {@link OrdemServico} completa (dados gerais, cliente,
 * ativo, tecnico, laudo tecnico 1:1 e itens N:M com subtotais e totais consolidados)
 * para arquivos JSON e XML formatados.
 */
public class ExportadorOSService {

    private final OrdemServicoRepositorio ordemRepositorio;
    private final LaudoTecnicoRepositorio laudoRepositorio;
    private final ItemOrdemServicoRepositorio itemRepositorio;
    private final ObjectMapper jsonMapper;
    private final XmlMapper xmlMapper;

    /**
     * Inicializa o exportador sem repositorios para exportacao direta a partir de objetos em memoria.
     */
    public ExportadorOSService() {
        this(null, null, null);
    }

    /**
     * Inicializa o exportador conectado aos repositorios SQLite para exportacao por ID da OS.
     *
     * @param ordemRepositorio repositorio de ordens de servico
     * @param laudoRepositorio repositorio de laudos tecnicos 1:1
     * @param itemRepositorio  repositorio de itens N:M da ordem de servico
     */
    public ExportadorOSService(
            OrdemServicoRepositorio ordemRepositorio,
            LaudoTecnicoRepositorio laudoRepositorio,
            ItemOrdemServicoRepositorio itemRepositorio) {
        this.ordemRepositorio = ordemRepositorio;
        this.laudoRepositorio = laudoRepositorio;
        this.itemRepositorio = itemRepositorio;

        this.jsonMapper = new ObjectMapper();
        this.jsonMapper.enable(SerializationFeature.INDENT_OUTPUT);

        this.xmlMapper = new XmlMapper();
        this.xmlMapper.enable(SerializationFeature.INDENT_OUTPUT);
        this.xmlMapper.configure(ToXmlGenerator.Feature.WRITE_XML_DECLARATION, true);
    }

    /**
     * Serializa a ordem de servico completa em texto JSON identado.
     *
     * @param ordem ordem de servico principal
     * @param laudo laudo tecnico 1:1 opcional
     * @param itens lista de itens N:M vinculados a ordem
     * @return documento JSON formatado
     */
    public String exportarParaJsonString(
            OrdemServico ordem,
            LaudoTecnico laudo,
            List<ItemOrdemServico> itens) {
        OrdemServicoExportacao dto = montarDocumentoExportacao(ordem, laudo, itens);
        try {
            return jsonMapper.writeValueAsString(dto);
        } catch (IOException e) {
            throw new IllegalStateException("Falha ao serializar ordem de servico para JSON.", e);
        }
    }

    /**
     * Serializa a ordem de servico completa em texto XML identado com cabecalho UTF-8.
     *
     * @param ordem ordem de servico principal
     * @param laudo laudo tecnico 1:1 opcional
     * @param itens lista de itens N:M vinculados a ordem
     * @return documento XML formatado
     */
    public String exportarParaXmlString(
            OrdemServico ordem,
            LaudoTecnico laudo,
            List<ItemOrdemServico> itens) {
        OrdemServicoExportacao dto = montarDocumentoExportacao(ordem, laudo, itens);
        try {
            return xmlMapper.writeValueAsString(dto);
        } catch (IOException e) {
            throw new IllegalStateException("Falha ao serializar ordem de servico para XML.", e);
        }
    }

    /**
     * Exporta a ordem de servico completa para um arquivo JSON no caminho informado.
     *
     * @param ordem   ordem de servico principal
     * @param laudo   laudo tecnico 1:1 opcional
     * @param itens   lista de itens N:M vinculados a ordem
     * @param destino caminho do arquivo {@code .json} de destino
     * @return caminho do arquivo gravado
     */
    public Path exportarParaJson(
            OrdemServico ordem,
            LaudoTecnico laudo,
            List<ItemOrdemServico> itens,
            Path destino) {
        validarDestino(destino);
        String conteudo = exportarParaJsonString(ordem, laudo, itens);
        return gravarArquivo(destino, conteudo);
    }

    /**
     * Exporta a ordem de servico completa para um arquivo XML no caminho informado.
     *
     * @param ordem   ordem de servico principal
     * @param laudo   laudo tecnico 1:1 opcional
     * @param itens   lista de itens N:M vinculados a ordem
     * @param destino caminho do arquivo {@code .xml} de destino
     * @return caminho do arquivo gravado
     */
    public Path exportarParaXml(
            OrdemServico ordem,
            LaudoTecnico laudo,
            List<ItemOrdemServico> itens,
            Path destino) {
        validarDestino(destino);
        String conteudo = exportarParaXmlString(ordem, laudo, itens);
        return gravarArquivo(destino, conteudo);
    }

    /**
     * Carrega a ordem de servico completa pelo ID no SQLite e exporta para JSON.
     *
     * @param idOrdem identificador da ordem de servico no SQLite
     * @param destino caminho do arquivo {@code .json}
     * @return caminho do arquivo gravado
     */
    public Path exportarPorIdParaJson(Integer idOrdem, Path destino) {
        DadosOrdemCarregada dados = carregarDoBanco(idOrdem);
        return exportarParaJson(dados.ordem(), dados.laudo(), dados.itens(), destino);
    }

    /**
     * Carrega a ordem de servico completa pelo ID no SQLite e exporta para XML.
     *
     * @param idOrdem identificador da ordem de servico no SQLite
     * @param destino caminho do arquivo {@code .xml}
     * @return caminho do arquivo gravado
     */
    public Path exportarPorIdParaXml(Integer idOrdem, Path destino) {
        DadosOrdemCarregada dados = carregarDoBanco(idOrdem);
        return exportarParaXml(dados.ordem(), dados.laudo(), dados.itens(), destino);
    }

    private DadosOrdemCarregada carregarDoBanco(Integer idOrdem) {
        if (ordemRepositorio == null) {
            throw new IllegalStateException("ExportadorOSService nao foi inicializado com repositorios SQLite.");
        }
        if (idOrdem == null) {
            throw new IllegalArgumentException("Informe o identificador da ordem de servico para exportacao.");
        }
        OrdemServico ordem = ordemRepositorio.buscarPorId(idOrdem)
                .orElseThrow(() -> new IllegalArgumentException("Ordem de servico nao encontrada: ID " + idOrdem));
        LaudoTecnico laudo = laudoRepositorio != null
                ? laudoRepositorio.buscarPorOrdemServicoId(idOrdem).orElse(null)
                : null;
        List<ItemOrdemServico> itens = itemRepositorio != null
                ? itemRepositorio.listarPorOrdemServicoId(idOrdem)
                : List.of();
        return new DadosOrdemCarregada(ordem, laudo, itens);
    }

    private OrdemServicoExportacao montarDocumentoExportacao(
            OrdemServico ordem,
            LaudoTecnico laudo,
            List<ItemOrdemServico> itens) {
        if (ordem == null) {
            throw new IllegalArgumentException("A ordem de servico e obrigatoria para exportacao.");
        }
        OrdemServicoExportacao dto = new OrdemServicoExportacao();
        dto.setId(ordem.getId());
        dto.setProtocolo(ordem.getProtocolo());
        dto.setStatus(ordem.getStatus() != null ? ordem.getStatus().name() : null);
        dto.setPrioridade(ordem.getPrioridade() != null ? ordem.getPrioridade().name() : null);
        dto.setTitulo(ordem.getTitulo());
        dto.setProblemaRelatado(ordem.getProblemaRelatado());
        dto.setObservacoes(ordem.getObservacoes());
        dto.setValorEstimado(arredondar(ordem.getValorEstimado()));
        dto.setAbertaEm(ordem.getAbertaEm());
        dto.setAtualizadaEm(ordem.getAtualizadaEm());
        dto.setConcluidaEm(ordem.getConcluidaEm());
        dto.setExportadoEm(Instant.now().toString());

        Cliente cli = ordem.getCliente();
        if (cli != null) {
            ClienteExportacao cliDto = new ClienteExportacao();
            cliDto.setId(cli.getId());
            cliDto.setNome(cli.getNome());
            cliDto.setDocumento(cli.getDocumento());
            cliDto.setTelefone(cli.getTelefone());
            cliDto.setEmail(cli.getEmail());
            cliDto.setEndereco(cli.getEndereco());
            dto.setCliente(cliDto);
        }

        Ativo atv = ordem.getAtivo();
        if (atv != null) {
            AtivoExportacao atvDto = new AtivoExportacao();
            atvDto.setId(atv.getId());
            atvDto.setCategoria(atv.getCategoria() != null ? atv.getCategoria().name() : null);
            atvDto.setIdentificadorUnico(atv.getIdentificadorUnico());
            atvDto.setMarca(atv.getMarca());
            atvDto.setModelo(atv.getModelo());
            atvDto.setDescricaoResumida(atv.getDescricaoResumida());
            dto.setAtivo(atvDto);
        }

        Tecnico tec = ordem.getTecnico();
        if (tec != null) {
            TecnicoExportacao tecDto = new TecnicoExportacao();
            tecDto.setId(tec.getId());
            tecDto.setNome(tec.getNome());
            tecDto.setEspecialidade(tec.getEspecialidade());
            tecDto.setRegistroProfissional(tec.getRegistroProfissional());
            dto.setTecnico(tecDto);
        }

        if (laudo != null) {
            LaudoExportacao laudoDto = new LaudoExportacao();
            laudoDto.setDiagnostico(laudo.getDiagnostico());
            laudoDto.setCausaRaiz(laudo.getCausaRaiz());
            laudoDto.setSolucao(laudo.getSolucao());
            laudoDto.setGarantiaDias(laudo.getGarantiaDias());
            laudoDto.setObservacoes(laudo.getObservacoes());
            laudoDto.setEmitidoEm(laudo.getEmitidoEm());
            laudoDto.setAtualizadoEm(laudo.getAtualizadoEm());
            dto.setLaudoTecnico(laudoDto);
        }

        BigDecimal totalPecas = BigDecimal.ZERO;
        BigDecimal totalServicos = BigDecimal.ZERO;
        List<ItemExportacao> listaItens = new ArrayList<>();
        if (itens != null) {
            for (ItemOrdemServico item : itens) {
                CatalogoItem cat = item.getCatalogoItem();
                Double subtotal = item.getSubtotal() != null ? item.getSubtotal() : item.recalcularSubtotal();

                ItemExportacao itemDto = new ItemExportacao();
                itemDto.setId(item.getId());
                if (cat != null) {
                    itemDto.setCatalogoItemId(cat.getId());
                    itemDto.setCodigo(cat.getCodigo());
                    itemDto.setNome(cat.getNome());
                    itemDto.setTipo(cat.getTipo() != null ? cat.getTipo().name() : TipoCatalogoItem.PECA.name());
                    itemDto.setUnidadeMedida(cat.getUnidadeMedida());
                }
                itemDto.setQuantidade(item.getQuantidade());
                itemDto.setValorUnitario(arredondar(item.getValorUnitario()));
                itemDto.setDesconto(arredondar(item.getDesconto()));
                itemDto.setSubtotal(arredondar(subtotal));
                listaItens.add(itemDto);

                BigDecimal valorSub = BigDecimal.valueOf(subtotal);
                if (cat != null && cat.getTipo() == TipoCatalogoItem.SERVICO) {
                    totalServicos = totalServicos.add(valorSub);
                } else {
                    totalPecas = totalPecas.add(valorSub);
                }
            }
        }

        BigDecimal totalGeral = totalPecas.add(totalServicos);
        dto.setItens(listaItens);
        dto.setValorTotalPecas(totalPecas.setScale(2, RoundingMode.HALF_UP).doubleValue());
        dto.setValorTotalServicos(totalServicos.setScale(2, RoundingMode.HALF_UP).doubleValue());
        dto.setValorTotal(totalGeral.setScale(2, RoundingMode.HALF_UP).doubleValue());
        return dto;
    }

    private Double arredondar(Double valor) {
        if (valor == null) {
            return 0.0;
        }
        return BigDecimal.valueOf(valor).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    private void validarDestino(Path destino) {
        if (destino == null) {
            throw new IllegalArgumentException("Informe o caminho de destino para exportacao.");
        }
    }

    private Path gravarArquivo(Path destino, String conteudo) {
        try {
            Path pai = destino.toAbsolutePath().getParent();
            if (pai != null && !Files.exists(pai)) {
                Files.createDirectories(pai);
            }
            Files.writeString(destino, conteudo, StandardCharsets.UTF_8);
            return destino;
        } catch (IOException e) {
            throw new IllegalStateException("Falha ao gravar arquivo de exportacao em " + destino, e);
        }
    }

    private record DadosOrdemCarregada(OrdemServico ordem, LaudoTecnico laudo, List<ItemOrdemServico> itens) {
    }

    /**
     * Estrutura raiz serializada em JSON e XML representando uma ordem de servico completa.
     */
    @JacksonXmlRootElement(localName = "ordemServico")
    public static class OrdemServicoExportacao {
        private Integer id;
        private String protocolo;
        private String status;
        private String prioridade;
        private String titulo;
        private String problemaRelatado;
        private String observacoes;
        private Double valorEstimado;
        private Double valorTotalPecas;
        private Double valorTotalServicos;
        private Double valorTotal;
        private String abertaEm;
        private String atualizadaEm;
        private String concluidaEm;
        private String exportadoEm;
        private ClienteExportacao cliente;
        private AtivoExportacao ativo;
        private TecnicoExportacao tecnico;
        private LaudoExportacao laudoTecnico;

        @JacksonXmlElementWrapper(localName = "itens")
        @JacksonXmlProperty(localName = "item")
        private List<ItemExportacao> itens = new ArrayList<>();

        /** Construtor padrao para serializacao. */
        public OrdemServicoExportacao() {
        }

        /** @return ID da OS */
        public Integer getId() { return id; }
        /** @param id ID da OS */
        public void setId(Integer id) { this.id = id; }

        /** @return protocolo da OS */
        public String getProtocolo() { return protocolo; }
        /** @param protocolo protocolo da OS */
        public void setProtocolo(String protocolo) { this.protocolo = protocolo; }

        /** @return status da OS */
        public String getStatus() { return status; }
        /** @param status status da OS */
        public void setStatus(String status) { this.status = status; }

        /** @return prioridade da OS */
        public String getPrioridade() { return prioridade; }
        /** @param prioridade prioridade da OS */
        public void setPrioridade(String prioridade) { this.prioridade = prioridade; }

        /** @return titulo da OS */
        public String getTitulo() { return titulo; }
        /** @param titulo titulo da OS */
        public void setTitulo(String titulo) { this.titulo = titulo; }

        /** @return problema relatado */
        public String getProblemaRelatado() { return problemaRelatado; }
        /** @param problemaRelatado problema relatado */
        public void setProblemaRelatado(String problemaRelatado) { this.problemaRelatado = problemaRelatado; }

        /** @return observacoes da OS */
        public String getObservacoes() { return observacoes; }
        /** @param observacoes observacoes da OS */
        public void setObservacoes(String observacoes) { this.observacoes = observacoes; }

        /** @return valor estimado */
        public Double getValorEstimado() { return valorEstimado; }
        /** @param valorEstimado valor estimado */
        public void setValorEstimado(Double valorEstimado) { this.valorEstimado = valorEstimado; }

        /** @return total de pecas */
        public Double getValorTotalPecas() { return valorTotalPecas; }
        /** @param valorTotalPecas total de pecas */
        public void setValorTotalPecas(Double valorTotalPecas) { this.valorTotalPecas = valorTotalPecas; }

        /** @return total de servicos */
        public Double getValorTotalServicos() { return valorTotalServicos; }
        /** @param valorTotalServicos total de servicos */
        public void setValorTotalServicos(Double valorTotalServicos) { this.valorTotalServicos = valorTotalServicos; }

        /** @return valor total consolidado */
        public Double getValorTotal() { return valorTotal; }
        /** @param valorTotal valor total consolidado */
        public void setValorTotal(Double valorTotal) { this.valorTotal = valorTotal; }

        /** @return data de abertura */
        public String getAbertaEm() { return abertaEm; }
        /** @param abertaEm data de abertura */
        public void setAbertaEm(String abertaEm) { this.abertaEm = abertaEm; }

        /** @return data da ultima atualizacao */
        public String getAtualizadaEm() { return atualizadaEm; }
        /** @param atualizadaEm data da ultima atualizacao */
        public void setAtualizadaEm(String atualizadaEm) { this.atualizadaEm = atualizadaEm; }

        /** @return data de conclusao */
        public String getConcluidaEm() { return concluidaEm; }
        /** @param concluidaEm data de conclusao */
        public void setConcluidaEm(String concluidaEm) { this.concluidaEm = concluidaEm; }

        /** @return instante de exportacao */
        public String getExportadoEm() { return exportadoEm; }
        /** @param exportadoEm instante de exportacao */
        public void setExportadoEm(String exportadoEm) { this.exportadoEm = exportadoEm; }

        /** @return dados do cliente */
        public ClienteExportacao getCliente() { return cliente; }
        /** @param cliente dados do cliente */
        public void setCliente(ClienteExportacao cliente) { this.cliente = cliente; }

        /** @return dados do ativo */
        public AtivoExportacao getAtivo() { return ativo; }
        /** @param ativo dados do ativo */
        public void setAtivo(AtivoExportacao ativo) { this.ativo = ativo; }

        /** @return dados do tecnico */
        public TecnicoExportacao getTecnico() { return tecnico; }
        /** @param tecnico dados do tecnico */
        public void setTecnico(TecnicoExportacao tecnico) { this.tecnico = tecnico; }

        /** @return laudo tecnico 1:1 */
        public LaudoExportacao getLaudoTecnico() { return laudoTecnico; }
        /** @param laudoTecnico laudo tecnico 1:1 */
        public void setLaudoTecnico(LaudoExportacao laudoTecnico) { this.laudoTecnico = laudoTecnico; }

        /** @return lista de itens N:M da OS */
        public List<ItemExportacao> getItens() { return itens; }
        /** @param itens lista de itens N:M da OS */
        public void setItens(List<ItemExportacao> itens) { this.itens = itens; }
    }

    /** Dados resumidos do cliente para exportacao da OS. */
    public static class ClienteExportacao {
        private Integer id;
        private String nome;
        private String documento;
        private String telefone;
        private String email;
        private String endereco;

        /** Construtor padrao. */
        public ClienteExportacao() {
        }

        /** @return id */
        public Integer getId() { return id; }
        /** @param id id */
        public void setId(Integer id) { this.id = id; }
        /** @return nome */
        public String getNome() { return nome; }
        /** @param nome nome */
        public void setNome(String nome) { this.nome = nome; }
        /** @return documento */
        public String getDocumento() { return documento; }
        /** @param documento documento */
        public void setDocumento(String documento) { this.documento = documento; }
        /** @return telefone */
        public String getTelefone() { return telefone; }
        /** @param telefone telefone */
        public void setTelefone(String telefone) { this.telefone = telefone; }
        /** @return email */
        public String getEmail() { return email; }
        /** @param email email */
        public void setEmail(String email) { this.email = email; }
        /** @return endereco */
        public String getEndereco() { return endereco; }
        /** @param endereco endereco */
        public void setEndereco(String endereco) { this.endereco = endereco; }
    }

    /** Dados resumidos do ativo para exportacao da OS. */
    public static class AtivoExportacao {
        private Integer id;
        private String categoria;
        private String identificadorUnico;
        private String marca;
        private String modelo;
        private String descricaoResumida;

        /** Construtor padrao. */
        public AtivoExportacao() {
        }

        /** @return id */
        public Integer getId() { return id; }
        /** @param id id */
        public void setId(Integer id) { this.id = id; }
        /** @return categoria */
        public String getCategoria() { return categoria; }
        /** @param categoria categoria */
        public void setCategoria(String categoria) { this.categoria = categoria; }
        /** @return identificadorUnico */
        public String getIdentificadorUnico() { return identificadorUnico; }
        /** @param identificadorUnico identificadorUnico */
        public void setIdentificadorUnico(String identificadorUnico) { this.identificadorUnico = identificadorUnico; }
        /** @return marca */
        public String getMarca() { return marca; }
        /** @param marca marca */
        public void setMarca(String marca) { this.marca = marca; }
        /** @return modelo */
        public String getModelo() { return modelo; }
        /** @param modelo modelo */
        public void setModelo(String modelo) { this.modelo = modelo; }
        /** @return descricaoResumida */
        public String getDescricaoResumida() { return descricaoResumida; }
        /** @param descricaoResumida descricaoResumida */
        public void setDescricaoResumida(String descricaoResumida) { this.descricaoResumida = descricaoResumida; }
    }

    /** Dados resumidos do tecnico para exportacao da OS. */
    public static class TecnicoExportacao {
        private Integer id;
        private String nome;
        private String especialidade;
        private String registroProfissional;

        /** Construtor padrao. */
        public TecnicoExportacao() {
        }

        /** @return id */
        public Integer getId() { return id; }
        /** @param id id */
        public void setId(Integer id) { this.id = id; }
        /** @return nome */
        public String getNome() { return nome; }
        /** @param nome nome */
        public void setNome(String nome) { this.nome = nome; }
        /** @return especialidade */
        public String getEspecialidade() { return especialidade; }
        /** @param especialidade especialidade */
        public void setEspecialidade(String especialidade) { this.especialidade = especialidade; }
        /** @return registroProfissional */
        public String getRegistroProfissional() { return registroProfissional; }
        /** @param registroProfissional registroProfissional */
        public void setRegistroProfissional(String registroProfissional) { this.registroProfissional = registroProfissional; }
    }

    /** Dados do laudo tecnico 1:1 para exportacao da OS. */
    public static class LaudoExportacao {
        private String diagnostico;
        private String causaRaiz;
        private String solucao;
        private int garantiaDias;
        private String observacoes;
        private String emitidoEm;
        private String atualizadoEm;

        /** Construtor padrao. */
        public LaudoExportacao() {
        }

        /** @return diagnostico */
        public String getDiagnostico() { return diagnostico; }
        /** @param diagnostico diagnostico */
        public void setDiagnostico(String diagnostico) { this.diagnostico = diagnostico; }
        /** @return causaRaiz */
        public String getCausaRaiz() { return causaRaiz; }
        /** @param causaRaiz causaRaiz */
        public void setCausaRaiz(String causaRaiz) { this.causaRaiz = causaRaiz; }
        /** @return solucao */
        public String getSolucao() { return solucao; }
        /** @param solucao solucao */
        public void setSolucao(String solucao) { this.solucao = solucao; }
        /** @return garantiaDias */
        public int getGarantiaDias() { return garantiaDias; }
        /** @param garantiaDias garantiaDias */
        public void setGarantiaDias(int garantiaDias) { this.garantiaDias = garantiaDias; }
        /** @return observacoes */
        public String getObservacoes() { return observacoes; }
        /** @param observacoes observacoes */
        public void setObservacoes(String observacoes) { this.observacoes = observacoes; }
        /** @return emitidoEm */
        public String getEmitidoEm() { return emitidoEm; }
        /** @param emitidoEm emitidoEm */
        public void setEmitidoEm(String emitidoEm) { this.emitidoEm = emitidoEm; }
        /** @return atualizadoEm */
        public String getAtualizadoEm() { return atualizadoEm; }
        /** @param atualizadoEm atualizadoEm */
        public void setAtualizadoEm(String atualizadoEm) { this.atualizadoEm = atualizadoEm; }
    }

    /** Linha de item N:M serializada dentro do bloco {@code itens} na exportacao da OS. */
    public static class ItemExportacao {
        private Integer id;
        private Integer catalogoItemId;
        private String codigo;
        private String nome;
        private String tipo;
        private String unidadeMedida;
        private Double quantidade;
        private Double valorUnitario;
        private Double desconto;
        private Double subtotal;

        /** Construtor padrao. */
        public ItemExportacao() {
        }

        /** @return id */
        public Integer getId() { return id; }
        /** @param id id */
        public void setId(Integer id) { this.id = id; }
        /** @return catalogoItemId */
        public Integer getCatalogoItemId() { return catalogoItemId; }
        /** @param catalogoItemId catalogoItemId */
        public void setCatalogoItemId(Integer catalogoItemId) { this.catalogoItemId = catalogoItemId; }
        /** @return codigo */
        public String getCodigo() { return codigo; }
        /** @param codigo codigo */
        public void setCodigo(String codigo) { this.codigo = codigo; }
        /** @return nome */
        public String getNome() { return nome; }
        /** @param nome nome */
        public void setNome(String nome) { this.nome = nome; }
        /** @return tipo */
        public String getTipo() { return tipo; }
        /** @param tipo tipo */
        public void setTipo(String tipo) { this.tipo = tipo; }
        /** @return unidadeMedida */
        public String getUnidadeMedida() { return unidadeMedida; }
        /** @param unidadeMedida unidadeMedida */
        public void setUnidadeMedida(String unidadeMedida) { this.unidadeMedida = unidadeMedida; }
        /** @return quantidade */
        public Double getQuantidade() { return quantidade; }
        /** @param quantidade quantidade */
        public void setQuantidade(Double quantidade) { this.quantidade = quantidade; }
        /** @return valorUnitario */
        public Double getValorUnitario() { return valorUnitario; }
        /** @param valorUnitario valorUnitario */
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
}
