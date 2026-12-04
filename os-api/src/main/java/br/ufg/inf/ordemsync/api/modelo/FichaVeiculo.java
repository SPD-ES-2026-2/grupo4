package br.ufg.inf.ordemsync.api.modelo;

import org.springframework.data.annotation.TypeAlias;

/**
 * Ficha tecnica polimorfica especializada para ativos do setor automotivo e frotas.
 */
@TypeAlias("ficha_veiculo")
public class FichaVeiculo extends FichaTecnicaBase {

    private String placa;
    private String chassi;
    private Integer anoFabricacao;
    private Integer quilometragem;
    private String combustivel;
    private String cor;

    /**
     * Construtor padrao para desserializacao ODM e REST.
     */
    public FichaVeiculo() {
    }

    /**
     * Cria uma ficha tecnica para veiculo.
     *
     * @param placa               placa do veiculo
     * @param chassi              codigo VIN / chassi
     * @param anoFabricacao       ano de fabricacao
     * @param quilometragem       quilometragem registrada no hodometro
     * @param combustivel         tipo de combustivel (ex.: {@code Flex}, {@code Diesel}, {@code Eletrico})
     * @param cor                 cor predominante do veiculo
     * @param observacoesTecnicas notas adicionais
     */
    public FichaVeiculo(
            String placa,
            String chassi,
            Integer anoFabricacao,
            Integer quilometragem,
            String combustivel,
            String cor,
            String observacoesTecnicas) {
        super(observacoesTecnicas);
        this.placa = placa;
        this.chassi = chassi;
        this.anoFabricacao = anoFabricacao;
        this.quilometragem = quilometragem;
        this.combustivel = combustivel;
        this.cor = cor;
    }

    @Override
    public String obterTipoFicha() {
        return "VEICULO";
    }

    /**
     * Retorna a placa do veiculo.
     *
     * @return placa
     */
    public String getPlaca() {
        return placa;
    }

    /**
     * Define a placa do veiculo.
     *
     * @param placa placa
     */
    public void setPlaca(String placa) {
        this.placa = placa;
    }

    /**
     * Retorna o chassi (VIN) do veiculo.
     *
     * @return chassi
     */
    public String getChassi() {
        return chassi;
    }

    /**
     * Define o chassi (VIN) do veiculo.
     *
     * @param chassi chassi
     */
    public void setChassi(String chassi) {
        this.chassi = chassi;
    }

    /**
     * Retorna o ano de fabricacao.
     *
     * @return ano de fabricacao
     */
    public Integer getAnoFabricacao() {
        return anoFabricacao;
    }

    /**
     * Define o ano de fabricacao.
     *
     * @param anoFabricacao ano de fabricacao
     */
    public void setAnoFabricacao(Integer anoFabricacao) {
        this.anoFabricacao = anoFabricacao;
    }

    /**
     * Retorna a quilometragem atual registrada.
     *
     * @return quilometragem em km
     */
    public Integer getQuilometragem() {
        return quilometragem;
    }

    /**
     * Define a quilometragem atual registrada.
     *
     * @param quilometragem quilometragem em km
     */
    public void setQuilometragem(Integer quilometragem) {
        this.quilometragem = quilometragem;
    }

    /**
     * Retorna o tipo de combustivel do veiculo.
     *
     * @return combustivel
     */
    public String getCombustivel() {
        return combustivel;
    }

    /**
     * Define o tipo de combustivel do veiculo.
     *
     * @param combustivel combustivel
     */
    public void setCombustivel(String combustivel) {
        this.combustivel = combustivel;
    }

    /**
     * Retorna a cor do veiculo.
     *
     * @return cor
     */
    public String getCor() {
        return cor;
    }

    /**
     * Define a cor do veiculo.
     *
     * @param cor cor
     */
    public void setCor(String cor) {
        this.cor = cor;
    }
}
