package br.ufg.inf.ordemsync.orm;

import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.table.DatabaseTable;

import java.time.Instant;
import java.util.Objects;

/**
 * Entidade relacional que representa o laudo tecnico vinculado em relacionamento 1:1 unico
 * a uma {@link OrdemServico} no SQLite (restricao {@code UNIQUE} em {@code ordem_servico_id}).
 */
@DatabaseTable(tableName = "laudos_tecnicos")
public class LaudoTecnico {

    @DatabaseField(generatedId = true)
    private Integer id;

    @DatabaseField(
            foreign = true,
            foreignAutoRefresh = true,
            canBeNull = false,
            unique = true,
            columnName = "ordem_servico_id")
    private OrdemServico ordemServico;

    @DatabaseField(canBeNull = false)
    private String diagnostico;

    @DatabaseField(columnName = "causa_raiz", canBeNull = false)
    private String causaRaiz;

    @DatabaseField(canBeNull = false)
    private String solucao;

    @DatabaseField(columnName = "garantia_dias", canBeNull = false)
    private int garantiaDias;

    @DatabaseField
    private String observacoes;

    @DatabaseField(columnName = "emitido_em", canBeNull = false)
    private String emitidoEm;

    @DatabaseField(columnName = "atualizado_em", canBeNull = false)
    private String atualizadoEm;

    /**
     * Construtor sem argumentos exigido pelo ORMLite.
     */
    public LaudoTecnico() {
        String agora = Instant.now().toString();
        this.garantiaDias = 90;
        this.emitidoEm = agora;
        this.atualizadoEm = agora;
    }

    /**
     * Cria um novo laudo tecnico associado em relacionamento 1:1 a uma ordem de servico.
     *
     * @param ordemServico ordem de servico proprietaria do laudo
     * @param diagnostico  analise tecnica do defeito encontrado
     * @param causaRaiz    causa raiz identificada durante o diagnostico
     * @param solucao      procedimento corretivo ou preventivo aplicado
     * @param garantiaDias prazo de garantia do servico em dias (maior ou igual a zero)
     * @param observacoes  recomendacoes ou observacoes tecnicas adicionais
     */
    public LaudoTecnico(
            OrdemServico ordemServico,
            String diagnostico,
            String causaRaiz,
            String solucao,
            int garantiaDias,
            String observacoes) {
        this();
        this.ordemServico = ordemServico;
        this.diagnostico = diagnostico;
        this.causaRaiz = causaRaiz;
        this.solucao = solucao;
        this.garantiaDias = garantiaDias;
        this.observacoes = observacoes;
    }

    /**
     * Retorna o identificador numerico do laudo no SQLite.
     *
     * @return identificador do laudo
     */
    public Integer getId() {
        return id;
    }

    /**
     * Define o identificador numerico do laudo.
     *
     * @param id identificador do laudo
     */
    public void setId(Integer id) {
        this.id = id;
    }

    /**
     * Retorna a ordem de servico vinculada em relacionamento 1:1.
     *
     * @return ordem de servico proprietaria
     */
    public OrdemServico getOrdemServico() {
        return ordemServico;
    }

    /**
     * Define a ordem de servico vinculada em relacionamento 1:1.
     *
     * @param ordemServico ordem de servico proprietaria
     */
    public void setOrdemServico(OrdemServico ordemServico) {
        this.ordemServico = ordemServico;
    }

    /**
     * Retorna o diagnostico tecnico registrado.
     *
     * @return texto do diagnostico
     */
    public String getDiagnostico() {
        return diagnostico;
    }

    /**
     * Define o diagnostico tecnico registrado.
     *
     * @param diagnostico texto do diagnostico
     */
    public void setDiagnostico(String diagnostico) {
        this.diagnostico = diagnostico;
    }

    /**
     * Retorna a causa raiz identificada.
     *
     * @return descricao da causa raiz
     */
    public String getCausaRaiz() {
        return causaRaiz;
    }

    /**
     * Define a causa raiz identificada.
     *
     * @param causaRaiz descricao da causa raiz
     */
    public void setCausaRaiz(String causaRaiz) {
        this.causaRaiz = causaRaiz;
    }

    /**
     * Retorna a solucao aplicada ao ativo.
     *
     * @return descricao da solucao
     */
    public String getSolucao() {
        return solucao;
    }

    /**
     * Define a solucao aplicada ao ativo.
     *
     * @param solucao descricao da solucao
     */
    public void setSolucao(String solucao) {
        this.solucao = solucao;
    }

    /**
     * Retorna o prazo de garantia concedido em dias.
     *
     * @return garantia em dias
     */
    public int getGarantiaDias() {
        return garantiaDias;
    }

    /**
     * Define o prazo de garantia concedido em dias.
     *
     * @param garantiaDias garantia em dias
     */
    public void setGarantiaDias(int garantiaDias) {
        this.garantiaDias = garantiaDias;
    }

    /**
     * Retorna as observacoes complementares do laudo.
     *
     * @return observacoes do laudo
     */
    public String getObservacoes() {
        return observacoes;
    }

    /**
     * Define as observacoes complementares do laudo.
     *
     * @param observacoes observacoes do laudo
     */
    public void setObservacoes(String observacoes) {
        this.observacoes = observacoes;
    }

    /**
     * Retorna o instante de emissao do laudo em formato ISO-8601.
     *
     * @return data/hora de emissao
     */
    public String getEmitidoEm() {
        return emitidoEm;
    }

    /**
     * Define o instante de emissao do laudo em formato ISO-8601.
     *
     * @param emitidoEm data/hora de emissao
     */
    public void setEmitidoEm(String emitidoEm) {
        this.emitidoEm = emitidoEm;
    }

    /**
     * Retorna o instante da ultima atualizacao do laudo em formato ISO-8601.
     *
     * @return data/hora de atualizacao
     */
    public String getAtualizadoEm() {
        return atualizadoEm;
    }

    /**
     * Define o instante da ultima atualizacao do laudo em formato ISO-8601.
     *
     * @param atualizadoEm data/hora de atualizacao
     */
    public void setAtualizadoEm(String atualizadoEm) {
        this.atualizadoEm = atualizadoEm;
    }

    @Override
    public boolean equals(Object outro) {
        if (this == outro) {
            return true;
        }
        if (!(outro instanceof LaudoTecnico that)) {
            return false;
        }
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        Integer idOs = ordemServico != null ? ordemServico.getId() : null;
        return "LaudoTecnico{id=" + id + ", ordemServicoId=" + idOs + ", garantiaDias=" + garantiaDias + "}";
    }
}
