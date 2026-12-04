package br.ufg.inf.ordemsync.orm;

import com.j256.ormlite.field.DataType;
import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.table.DatabaseTable;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Entidade relacional central que representa uma ordem de servico no banco SQLite,
 * mantendo relacionamentos 1:N com {@link Cliente}, {@link Ativo} e {@link Tecnico},
 * protocolo unico no padrao {@code OS-2026-NNNN} e validacao de transicoes de estado.
 */
@DatabaseTable(tableName = "ordens_servico")
public class OrdemServico {

    @DatabaseField(generatedId = true)
    private Integer id;

    @DatabaseField(canBeNull = false, unique = true)
    private String protocolo;

    @DatabaseField(foreign = true, foreignAutoRefresh = true, canBeNull = false, columnName = "cliente_id")
    private Cliente cliente;

    @DatabaseField(foreign = true, foreignAutoRefresh = true, canBeNull = false, columnName = "ativo_id")
    private Ativo ativo;

    @DatabaseField(foreign = true, foreignAutoRefresh = true, canBeNull = true, columnName = "tecnico_id")
    private Tecnico tecnico;

    @DatabaseField(canBeNull = false, dataType = DataType.ENUM_STRING)
    private StatusOrdemServico status;

    @DatabaseField(canBeNull = false, dataType = DataType.ENUM_STRING)
    private PrioridadeOS prioridade;

    @DatabaseField(canBeNull = false)
    private String titulo;

    @DatabaseField(columnName = "problema_relatado", canBeNull = false)
    private String problemaRelatado;

    @DatabaseField
    private String observacoes;

    @DatabaseField(columnName = "valor_estimado")
    private Double valorEstimado;

    @DatabaseField(columnName = "valor_total")
    private Double valorTotal;

    @DatabaseField(columnName = "aberta_em", canBeNull = false)
    private String abertaEm;

    @DatabaseField(columnName = "atualizada_em", canBeNull = false)
    private String atualizadaEm;

    @DatabaseField(columnName = "concluida_em")
    private String concluidaEm;

    @DatabaseField(columnName = "aprovada_pelo_cliente")
    private Boolean aprovadaPeloCliente;

    @DatabaseField(columnName = "comentario_cliente")
    private String comentarioCliente;

    @DatabaseField(columnName = "decisao_cliente_em")
    private String decisaoClienteEm;

    /**
     * Construtor sem argumentos exigido pelo ORMLite.
     */
    public OrdemServico() {
        String agora = Instant.now().toString();
        this.status = StatusOrdemServico.ABERTA;
        this.prioridade = PrioridadeOS.NORMAL;
        this.valorEstimado = 0.0;
        this.valorTotal = 0.0;
        this.abertaEm = agora;
        this.atualizadaEm = agora;
    }

    /**
     * Cria uma nova instancia de ordem de servico no status inicial {@link StatusOrdemServico#ABERTA}.
     *
     * @param cliente          cliente solicitante (relacao 1:N)
     * @param ativo            ativo alvo da manutencao (relacao 1:N)
     * @param tecnico          tecnico responsavel opcional (relacao 1:N)
     * @param prioridade       nivel de prioridade do atendimento
     * @param titulo           titulo resumido da solicitacao
     * @param problemaRelatado descricao detalhada do defeito ou sintoma informado
     * @param observacoes      observacoes complementares opcionais
     * @param valorEstimado    valor estimado inicial em reais
     */
    public OrdemServico(
            Cliente cliente,
            Ativo ativo,
            Tecnico tecnico,
            PrioridadeOS prioridade,
            String titulo,
            String problemaRelatado,
            String observacoes,
            Double valorEstimado) {
        this();
        this.cliente = cliente;
        this.ativo = ativo;
        this.tecnico = tecnico;
        this.prioridade = prioridade != null ? prioridade : PrioridadeOS.NORMAL;
        this.titulo = titulo;
        this.problemaRelatado = problemaRelatado;
        this.observacoes = observacoes;
        this.valorEstimado = valorEstimado != null ? valorEstimado : 0.0;
    }

    /**
     * Executa uma transicao de estado validada pela maquina de estados de {@link StatusOrdemServico}.
     * Atualiza {@code atualizadaEm} e registra {@code concluidaEm} ao atingir {@link StatusOrdemServico#CONCLUIDA}.
     *
     * @param novoStatus estado de destino desejado
     * @throws IllegalArgumentException caso {@code novoStatus} seja nulo
     * @throws IllegalStateException    caso a transicao nao seja permitida a partir do status atual
     */
    public void transicionarStatus(StatusOrdemServico novoStatus) {
        if (this.status == null) {
            this.status = StatusOrdemServico.ABERTA;
        }
        this.status.validarTransicaoPara(novoStatus);
        String agora = Instant.now().toString();
        this.status = novoStatus;
        this.atualizadaEm = agora;
        if (novoStatus == StatusOrdemServico.CONCLUIDA) {
            this.concluidaEm = agora;
        }
    }

    /**
     * Recalcula o {@code valorTotal} da ordem de servico somando os subtotais de todos os itens
     * associados (relacao N:M) com precisao de duas casas decimais.
     *
     * @param itens lista de {@link ItemOrdemServico} pertencentes a esta ordem
     * @return valor total recalculado em reais
     */
    public Double recalcularValorTotal(List<ItemOrdemServico> itens) {
        BigDecimal soma = BigDecimal.ZERO;
        if (itens != null) {
            for (ItemOrdemServico item : itens) {
                if (item != null) {
                    Double sub = item.getSubtotal() != null ? item.getSubtotal() : item.recalcularSubtotal();
                    soma = soma.add(BigDecimal.valueOf(sub));
                }
            }
        }
        this.valorTotal = soma.setScale(2, RoundingMode.HALF_UP).doubleValue();
        this.atualizadaEm = Instant.now().toString();
        return this.valorTotal;
    }

    /**
     * Verifica se a ordem pode transicionar diretamente para o estado informado.
     *
     * @param destino status de destino pretendido
     * @return {@code true} quando a transicao e permitida
     */
    public boolean podeTransicionarPara(StatusOrdemServico destino) {
        return this.status != null && this.status.podeTransicionarPara(destino);
    }

    /**
     * Retorna o identificador numerico gerado pelo SQLite.
     *
     * @return identificador da ordem de servico
     */
    public Integer getId() {
        return id;
    }

    /**
     * Define o identificador numerico da ordem de servico.
     *
     * @param id identificador da ordem de servico
     */
    public void setId(Integer id) {
        this.id = id;
    }

    /**
     * Retorna o codigo de protocolo unico no formato {@code OS-AAAA-NNNN}.
     *
     * @return codigo de protocolo
     */
    public String getProtocolo() {
        return protocolo;
    }

    /**
     * Define o codigo de protocolo unico da ordem de servico.
     *
     * @param protocolo codigo de protocolo
     */
    public void setProtocolo(String protocolo) {
        this.protocolo = protocolo;
    }

    /**
     * Retorna o cliente vinculado a esta ordem de servico.
     *
     * @return cliente solicitante
     */
    public Cliente getCliente() {
        return cliente;
    }

    /**
     * Define o cliente vinculado a esta ordem de servico.
     *
     * @param cliente cliente solicitante
     */
    public void setCliente(Cliente cliente) {
        this.cliente = cliente;
    }

    /**
     * Retorna o ativo alvo desta ordem de servico.
     *
     * @return ativo atendido
     */
    public Ativo getAtivo() {
        return ativo;
    }

    /**
     * Define o ativo alvo desta ordem de servico.
     *
     * @param ativo ativo atendido
     */
    public void setAtivo(Ativo ativo) {
        this.ativo = ativo;
    }

    /**
     * Retorna o tecnico responsavel atribuido a ordem, quando houver.
     *
     * @return tecnico atribuido ou {@code null}
     */
    public Tecnico getTecnico() {
        return tecnico;
    }

    /**
     * Define o tecnico responsavel pela ordem de servico.
     *
     * @param tecnico tecnico atribuido
     */
    public void setTecnico(Tecnico tecnico) {
        this.tecnico = tecnico;
    }

    /**
     * Retorna o status atual da ordem de servico.
     *
     * @return status atual
     */
    public StatusOrdemServico getStatus() {
        return status;
    }

    /**
     * Define o status da ordem de servico diretamente (utilizado pelo ORMLite e hidratacao de dados).
     * Para mudancas de regra de negocio, prefira {@link #transicionarStatus(StatusOrdemServico)}.
     *
     * @param status status da ordem
     */
    public void setStatus(StatusOrdemServico status) {
        this.status = status;
    }

    /**
     * Retorna o nivel de prioridade da ordem de servico.
     *
     * @return prioridade configurada
     */
    public PrioridadeOS getPrioridade() {
        return prioridade;
    }

    /**
     * Define o nivel de prioridade da ordem de servico.
     *
     * @param prioridade prioridade da ordem
     */
    public void setPrioridade(PrioridadeOS prioridade) {
        this.prioridade = prioridade;
    }

    /**
     * Retorna o titulo resumido da ordem de servico.
     *
     * @return titulo da ordem
     */
    public String getTitulo() {
        return titulo;
    }

    /**
     * Define o titulo resumido da ordem de servico.
     *
     * @param titulo titulo da ordem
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
     * Retorna observacoes adicionais da ordem de servico.
     *
     * @return observacoes complementares
     */
    public String getObservacoes() {
        return observacoes;
    }

    /**
     * Define observacoes adicionais da ordem de servico.
     *
     * @param observacoes observacoes complementares
     */
    public void setObservacoes(String observacoes) {
        this.observacoes = observacoes;
    }

    /**
     * Retorna o valor estimado inicial do atendimento em reais.
     *
     * @return valor estimado
     */
    public Double getValorEstimado() {
        return valorEstimado;
    }

    /**
     * Define o valor estimado inicial do atendimento em reais.
     *
     * @param valorEstimado valor estimado
     */
    public void setValorEstimado(Double valorEstimado) {
        this.valorEstimado = valorEstimado;
    }

    /**
     * Retorna o valor total consolidado dos itens (pecas e servicos) da ordem em reais.
     *
     * @return valor total calculado dos itens
     */
    public Double getValorTotal() {
        return valorTotal;
    }

    /**
     * Define o valor total consolidado dos itens da ordem em reais.
     *
     * @param valorTotal valor total em reais
     */
    public void setValorTotal(Double valorTotal) {
        this.valorTotal = valorTotal;
    }

    /**
     * Retorna o instante de abertura da ordem em formato ISO-8601.
     *
     * @return data/hora de abertura
     */
    public String getAbertaEm() {
        return abertaEm;
    }

    /**
     * Define o instante de abertura da ordem em formato ISO-8601.
     *
     * @param abertaEm data/hora de abertura
     */
    public void setAbertaEm(String abertaEm) {
        this.abertaEm = abertaEm;
    }

    /**
     * Retorna o instante da ultima atualizacao da ordem em formato ISO-8601.
     *
     * @return data/hora da ultima atualizacao
     */
    public String getAtualizadaEm() {
        return atualizadaEm;
    }

    /**
     * Define o instante da ultima atualizacao da ordem em formato ISO-8601.
     *
     * @param atualizadaEm data/hora da ultima atualizacao
     */
    public void setAtualizadaEm(String atualizadaEm) {
        this.atualizadaEm = atualizadaEm;
    }

    /**
     * Retorna o instante de conclusao da ordem em formato ISO-8601, quando concluida.
     *
     * @return data/hora de conclusao ou {@code null}
     */
    public String getConcluidaEm() {
        return concluidaEm;
    }

    /**
     * Define o instante de conclusao da ordem em formato ISO-8601.
     *
     * @param concluidaEm data/hora de conclusao
     */
    public void setConcluidaEm(String concluidaEm) {
        this.concluidaEm = concluidaEm;
    }

    /**
     * Retorna a decisao registrada pelo cliente sobre o orcamento da ordem de servico.
     *
     * @return {@code true} se aprovada, {@code false} se solicitada revisao, ou {@code null} se pendente
     */
    public Boolean getAprovadaPeloCliente() {
        return aprovadaPeloCliente;
    }

    /**
     * Define a decisao registrada pelo cliente sobre o orcamento da ordem de servico.
     *
     * @param aprovadaPeloCliente {@code true} para aprovacao, {@code false} para revisao solicitada
     */
    public void setAprovadaPeloCliente(Boolean aprovadaPeloCliente) {
        this.aprovadaPeloCliente = aprovadaPeloCliente;
    }

    /**
     * Retorna o comentario opcional enviado pelo cliente ao aprovar ou solicitar revisao.
     *
     * @return comentario do cliente ou {@code null}
     */
    public String getComentarioCliente() {
        return comentarioCliente;
    }

    /**
     * Define o comentario enviado pelo cliente na aprovacao ou pedido de revisao.
     *
     * @param comentarioCliente comentario registrado pelo cliente
     */
    public void setComentarioCliente(String comentarioCliente) {
        this.comentarioCliente = comentarioCliente;
    }

    /**
     * Retorna o instante ISO-8601 em que a ultima decisao do cliente foi aplicada no SQLite.
     *
     * @return data/hora da decisao do cliente ou {@code null}
     */
    public String getDecisaoClienteEm() {
        return decisaoClienteEm;
    }

    /**
     * Define o instante ISO-8601 em que a decisao do cliente foi registrada.
     *
     * @param decisaoClienteEm data/hora da decisao do cliente
     */
    public void setDecisaoClienteEm(String decisaoClienteEm) {
        this.decisaoClienteEm = decisaoClienteEm;
    }

    @Override
    public boolean equals(Object outro) {
        if (this == outro) {
            return true;
        }
        if (!(outro instanceof OrdemServico that)) {
            return false;
        }
        return Objects.equals(id, that.id) && Objects.equals(protocolo, that.protocolo);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, protocolo);
    }

    @Override
    public String toString() {
        return "OrdemServico{id=" + id + ", protocolo='" + protocolo + "', status=" + status + "}";
    }
}
