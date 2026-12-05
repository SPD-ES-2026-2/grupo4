package br.ufg.inf.ordemsync.api.modelo;

import jakarta.validation.Valid;
import org.springframework.data.annotation.TypeAlias;

import java.util.ArrayList;
import java.util.List;

/**
 * Ficha tecnica polimorfica extensivel que implementa o Attribute Pattern no MongoDB,
 * armazenando atributos arbitrarios no formato {@code chave / valor / unidade}.
 */
@TypeAlias("ficha_servico_geral")
public class FichaServicoGeral extends FichaTecnicaBase {

    @Valid
    private List<AtributoDinamico> atributos = new ArrayList<>();

    /**
     * Construtor padrao para desserializacao ODM e REST.
     */
    public FichaServicoGeral() {
    }

    /**
     * Cria uma ficha de servico geral com lista de atributos dinamicos.
     *
     * @param atributos           lista de atributos tecnicos no padrao chave/valor/unidade
     * @param observacoesTecnicas notas tecnicas gerais
     */
    public FichaServicoGeral(List<AtributoDinamico> atributos, String observacoesTecnicas) {
        super(observacoesTecnicas);
        this.atributos = atributos != null ? new ArrayList<>(atributos) : new ArrayList<>();
    }

    @Override
    public String obterTipoFicha() {
        return "SERVICO_GERAL";
    }

    /**
     * Adiciona um novo atributo dinamico a ficha tecnica.
     *
     * @param chave   nome tecnico do atributo
     * @param valor   valor registrado
     * @param unidade unidade de medida opcional
     */
    public void adicionarAtributo(String chave, String valor, String unidade) {
        this.atributos.add(new AtributoDinamico(chave, valor, unidade));
    }

    /**
     * Retorna a lista de atributos dinamicos registrados na ficha.
     *
     * @return lista de {@link AtributoDinamico}
     */
    public List<AtributoDinamico> getAtributos() {
        return atributos;
    }

    /**
     * Define a lista de atributos dinamicos da ficha.
     *
     * @param atributos lista de {@link AtributoDinamico}
     */
    public void setAtributos(List<AtributoDinamico> atributos) {
        this.atributos = atributos != null ? new ArrayList<>(atributos) : new ArrayList<>();
    }
}
