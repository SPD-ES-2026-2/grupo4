package br.ufg.inf.ordemsync.api.modelo;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.TypeAlias;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Documento central ODM na colecao {@code ordens_servico} do MongoDB.
 * Combina os padroes Extended Reference ({@link ClienteResumo}, {@link AtivoResumo}, {@link TecnicoResumo}),
 * Polimorfismo ({@link FichaTecnicaBase}), Subdocumento 1:1 ({@link LaudoTecnicoEmbutido}),
 * historico cronologico ({@code linhaDoTempo[]}) e Schema Versioning ({@code versaoSchema = 2}).
 */
@Document(collection = "ordens_servico")
@TypeAlias("ordem_servico")
public class OrdemServicoDocumento {

    /** Versao atual do esquema documental suportada pela API. */
    public static final int VERSAO_SCHEMA_ATUAL = 2;

    @Id
    private String id;

    private Integer idSql;

    @Indexed(unique = true)
    private String protocolo;

    @Indexed
    private StatusOrdemServico status;

    private PrioridadeOS prioridade;

    @Indexed
    private String categoria;

    private String titulo;

    private String problemaRelatado;

    private String observacoes;

    private BigDecimal valorEstimado;

    private ClienteResumo cliente;

    private AtivoResumo ativo;

    private TecnicoResumo tecnico;

    private FichaTecnicaBase fichaTecnica;

    private LaudoTecnicoEmbutido laudoTecnico;

    private List<EventoLinhaTempo> linhaDoTempo = new ArrayList<>();

    private int versaoSchema = VERSAO_SCHEMA_ATUAL;

    private Instant abertaEm;

    private Instant atualizadaEm;

    private Instant concluidaEm;

    /**
     * Construtor padrao utilizado pelo Spring Data MongoDB.
     */
    public OrdemServicoDocumento() {
    }

    /**
     * Adiciona um novo evento auditavel a {@code linhaDoTempo} garantindo inicializacao da lista.
     *
     * @param evento evento cronologico a registrar
     */
    public void adicionarEventoLinhaTempo(EventoLinhaTempo evento) {
        if (this.linhaDoTempo == null) {
            this.linhaDoTempo = new ArrayList<>();
        }
        this.linhaDoTempo.add(evento);
    }

    /**
     * Retorna o ObjectId hexadecimal no MongoDB.
     *
     * @return identificador do documento
     */
    public String getId() {
        return id;
    }

    /**
     * Define o ObjectId hexadecimal no MongoDB.
     *
     * @param id identificador do documento
     */
    public void setId(String id) {
        this.id = id;
    }

    /**
     * Retorna o identificador correlacionado no SQLite quando originado do desktop.
     *
     * @return ID SQLite ou {@code null}
     */
    public Integer getIdSql() {
        return idSql;
    }

    /**
     * Define o identificador correlacionado no SQLite.
     *
     * @param idSql ID SQLite
     */
    public void setIdSql(Integer idSql) {
        this.idSql = idSql;
    }

    /**
     * Retorna o codigo de protocolo unico da ordem (ex.: {@code OS-2026-0001}).
     *
     * @return codigo de protocolo
     */
    public String getProtocolo() {
        return protocolo;
    }

    /**
     * Define o codigo de protocolo unico da ordem.
     *
     * @param protocolo codigo de protocolo
     */
    public void setProtocolo(String protocolo) {
        this.protocolo = protocolo;
    }

    /**
     * Retorna o status atual da ordem de servico.
     *
     * @return status da OS
     */
    public StatusOrdemServico getStatus() {
        return status;
    }

    /**
     * Define o status atual da ordem de servico.
     *
     * @param status status da OS
     */
    public void setStatus(StatusOrdemServico status) {
        this.status = status;
    }

    /**
     * Retorna a prioridade configurada para a ordem.
     *
     * @return prioridade
     */
    public PrioridadeOS getPrioridade() {
        return prioridade;
    }

    /**
     * Define a prioridade da ordem.
     *
     * @param prioridade prioridade
     */
    public void setPrioridade(PrioridadeOS prioridade) {
        this.prioridade = prioridade;
    }

    /**
     * Retorna o codigo da categoria do ativo/template associado a ordem.
     *
     * @return codigo da categoria (ex.: {@code ELETRONICO}, {@code SERVICO_GERAL})
     */
    public String getCategoria() {
        return categoria;
    }

    /**
     * Define o codigo da categoria associada a ordem.
     *
     * @param categoria codigo da categoria
     */
    public void setCategoria(String categoria) {
        this.categoria = categoria;
    }

    /**
     * Retorna o titulo resumido da ordem de servico.
     *
     * @return titulo
     */
    public String getTitulo() {
        return titulo;
    }

    /**
     * Define o titulo resumido da ordem de servico.
     *
     * @param titulo titulo
     */
    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    /**
     * Retorna a descricao do problema relatado pelo cliente.
     *
     * @return problema relatado
     */
    public String getProblemaRelatado() {
        return problemaRelatado;
    }

    /**
     * Define a descricao do problema relatado pelo cliente.
     *
     * @param problemaRelatado problema relatado
     */
    public void setProblemaRelatado(String problemaRelatado) {
        this.problemaRelatado = problemaRelatado;
    }

    /**
     * Retorna observacoes gerais da ordem.
     *
     * @return observacoes
     */
    public String getObservacoes() {
        return observacoes;
    }

    /**
     * Define observacoes gerais da ordem.
     *
     * @param observacoes observacoes
     */
    public void setObservacoes(String observacoes) {
        this.observacoes = observacoes;
    }

    /**
     * Retorna o valor estimado inicial em reais.
     *
     * @return valor estimado
     */
    public BigDecimal getValorEstimado() {
        return valorEstimado;
    }

    /**
     * Define o valor estimado inicial em reais.
     *
     * @param valorEstimado valor estimado
     */
    public void setValorEstimado(BigDecimal valorEstimado) {
        this.valorEstimado = valorEstimado;
    }

    /**
     * Retorna a Extended Reference do cliente solicitante.
     *
     * @return resumo do cliente
     */
    public ClienteResumo getCliente() {
        return cliente;
    }

    /**
     * Define a Extended Reference do cliente solicitante.
     *
     * @param cliente resumo do cliente
     */
    public void setCliente(ClienteResumo cliente) {
        this.cliente = cliente;
    }

    /**
     * Retorna a Extended Reference do ativo atendido.
     *
     * @return resumo do ativo
     */
    public AtivoResumo getAtivo() {
        return ativo;
    }

    /**
     * Define a Extended Reference do ativo atendido.
     *
     * @param ativo resumo do ativo
     */
    public void setAtivo(AtivoResumo ativo) {
        this.ativo = ativo;
    }

    /**
     * Retorna a Extended Reference do tecnico responsavel, quando atribuido.
     *
     * @return resumo do tecnico ou {@code null}
     */
    public TecnicoResumo getTecnico() {
        return tecnico;
    }

    /**
     * Define a Extended Reference do tecnico responsavel.
     *
     * @param tecnico resumo do tecnico
     */
    public void setTecnico(TecnicoResumo tecnico) {
        this.tecnico = tecnico;
    }

    /**
     * Retorna a ficha tecnica polimorfica embutida na ordem de servico.
     *
     * @return instancia concreta de {@link FichaTecnicaBase} ou {@code null}
     */
    public FichaTecnicaBase getFichaTecnica() {
        return fichaTecnica;
    }

    /**
     * Define a ficha tecnica polimorfica embutida na ordem de servico.
     *
     * @param fichaTecnica instancia concreta de {@link FichaTecnicaBase}
     */
    public void setFichaTecnica(FichaTecnicaBase fichaTecnica) {
        this.fichaTecnica = fichaTecnica;
    }

    /**
     * Retorna o laudo tecnico 1:1 embutido na ordem, quando ja emitido.
     *
     * @return laudo tecnico embutido ou {@code null}
     */
    public LaudoTecnicoEmbutido getLaudoTecnico() {
        return laudoTecnico;
    }

    /**
     * Define o laudo tecnico 1:1 embutido na ordem.
     *
     * @param laudoTecnico laudo tecnico embutido
     */
    public void setLaudoTecnico(LaudoTecnicoEmbutido laudoTecnico) {
        this.laudoTecnico = laudoTecnico;
    }

    /**
     * Retorna a lista cronologica de eventos da linha do tempo.
     *
     * @return lista de {@link EventoLinhaTempo}
     */
    public List<EventoLinhaTempo> getLinhaDoTempo() {
        return linhaDoTempo;
    }

    /**
     * Define a lista cronologica de eventos da linha do tempo.
     *
     * @param linhaDoTempo lista de eventos
     */
    public void setLinhaDoTempo(List<EventoLinhaTempo> linhaDoTempo) {
        this.linhaDoTempo = linhaDoTempo != null ? new ArrayList<>(linhaDoTempo) : new ArrayList<>();
    }

    /**
     * Retorna a versao do esquema documental (atual {@value #VERSAO_SCHEMA_ATUAL}).
     *
     * @return numero da versao de schema
     */
    public int getVersaoSchema() {
        return versaoSchema;
    }

    /**
     * Define a versao do esquema documental.
     *
     * @param versaoSchema numero da versao de schema
     */
    public void setVersaoSchema(int versaoSchema) {
        this.versaoSchema = versaoSchema;
    }

    /**
     * Retorna o instante de abertura da ordem em UTC.
     *
     * @return instante de abertura
     */
    public Instant getAbertaEm() {
        return abertaEm;
    }

    /**
     * Define o instante de abertura da ordem em UTC.
     *
     * @param abertaEm instante de abertura
     */
    public void setAbertaEm(Instant abertaEm) {
        this.abertaEm = abertaEm;
    }

    /**
     * Retorna o instante da ultima atualizacao da ordem em UTC.
     *
     * @return instante de atualizacao
     */
    public Instant getAtualizadaEm() {
        return atualizadaEm;
    }

    /**
     * Define o instante da ultima atualizacao da ordem em UTC.
     *
     * @param atualizadaEm instante de atualizacao
     */
    public void setAtualizadaEm(Instant atualizadaEm) {
        this.atualizadaEm = atualizadaEm;
    }

    /**
     * Retorna o instante de conclusao da ordem em UTC, quando concluida.
     *
     * @return instante de conclusao ou {@code null}
     */
    public Instant getConcluidaEm() {
        return concluidaEm;
    }

    /**
     * Define o instante de conclusao da ordem em UTC.
     *
     * @param concluidaEm instante de conclusao
     */
    public void setConcluidaEm(Instant concluidaEm) {
        this.concluidaEm = concluidaEm;
    }

    @Override
    public boolean equals(Object outro) {
        if (this == outro) {
            return true;
        }
        if (!(outro instanceof OrdemServicoDocumento that)) {
            return false;
        }
        return Objects.equals(id, that.id) && Objects.equals(protocolo, that.protocolo);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, protocolo);
    }
}
