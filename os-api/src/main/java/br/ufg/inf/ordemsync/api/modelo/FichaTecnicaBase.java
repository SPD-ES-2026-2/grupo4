package br.ufg.inf.ordemsync.api.modelo;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

/**
 * Classe base abstrata da hierarquia polimorfica de fichas tecnicas embutidas em {@link AtivoDocumento}.
 * Cada subclasse define {@code @TypeAlias} no Spring Data MongoDB para persistir um discriminador
 * estavel no campo {@code _class} e usa {@code tipoFicha} na serializacao REST JSON/XML.
 */
@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        include = JsonTypeInfo.As.PROPERTY,
        property = "tipoFicha")
@JsonSubTypes({
        @JsonSubTypes.Type(value = FichaEletronico.class, name = "ELETRONICO"),
        @JsonSubTypes.Type(value = FichaVeiculo.class, name = "VEICULO"),
        @JsonSubTypes.Type(value = FichaPredialClimatizacao.class, name = "PREDIAL_CLIMATIZACAO"),
        @JsonSubTypes.Type(value = FichaServicoGeral.class, name = "SERVICO_GERAL")
})
public abstract class FichaTecnicaBase {

    private String observacoesTecnicas;

    /**
     * Construtor padrao para subclasses polimorficas.
     */
    protected FichaTecnicaBase() {
    }

    /**
     * Construtor com observacoes tecnicas gerais.
     *
     * @param observacoesTecnicas notas tecnicas gerais da ficha
     */
    protected FichaTecnicaBase(String observacoesTecnicas) {
        this.observacoesTecnicas = observacoesTecnicas;
    }

    /**
     * Retorna o codigo discriminador logico da ficha tecnica.
     *
     * @return codigo do tipo de ficha
     */
    @JsonIgnore
    public abstract String obterTipoFicha();

    /**
     * Retorna as observacoes tecnicas gerais registradas na ficha.
     *
     * @return observacoes tecnicas
     */
    public String getObservacoesTecnicas() {
        return observacoesTecnicas;
    }

    /**
     * Define as observacoes tecnicas gerais da ficha.
     *
     * @param observacoesTecnicas notas tecnicas gerais
     */
    public void setObservacoesTecnicas(String observacoesTecnicas) {
        this.observacoesTecnicas = observacoesTecnicas;
    }
}
