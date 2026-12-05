package br.ufg.inf.ordemsync.api.modelo;

import org.springframework.data.annotation.TypeAlias;

/**
 * Ficha tecnica polimorfica especializada para ativos prediais e sistemas de climatizacao.
 */
@TypeAlias("ficha_predial_climatizacao")
public class FichaPredialClimatizacao extends FichaTecnicaBase {

    private Integer capacidadeBtu;
    private String tensaoEletrica;
    private String tipoGasRefrigerante;
    private String localInstalacao;
    private String ambiente;
    private String pressaoTrabalho;

    /**
     * Construtor padrao para desserializacao ODM e REST.
     */
    public FichaPredialClimatizacao() {
    }

    /**
     * Cria uma ficha tecnica para equipamento predial ou de climatizacao.
     *
     * @param capacidadeBtu       capacidade termica em BTU/h
     * @param tensaoEletrica      tensao de alimentacao (ex.: {@code 220V Monofasico}, {@code 380V Trifasico})
     * @param tipoGasRefrigerante fluido refrigerante (ex.: {@code R-410A}, {@code R-32})
     * @param localInstalacao     ponto fisico de instalacao (ex.: {@code Bloco B - 2o andar})
     * @param ambiente            tipo de ambiente atendido (ex.: {@code Laboratorio de Redes})
     * @param pressaoTrabalho     faixa de pressao de operacao medida
     * @param observacoesTecnicas notas adicionais
     */
    public FichaPredialClimatizacao(
            Integer capacidadeBtu,
            String tensaoEletrica,
            String tipoGasRefrigerante,
            String localInstalacao,
            String ambiente,
            String pressaoTrabalho,
            String observacoesTecnicas) {
        super(observacoesTecnicas);
        this.capacidadeBtu = capacidadeBtu;
        this.tensaoEletrica = tensaoEletrica;
        this.tipoGasRefrigerante = tipoGasRefrigerante;
        this.localInstalacao = localInstalacao;
        this.ambiente = ambiente;
        this.pressaoTrabalho = pressaoTrabalho;
    }

    @Override
    public String obterTipoFicha() {
        return "PREDIAL_CLIMATIZACAO";
    }

    /**
     * Retorna a capacidade termica em BTU/h.
     *
     * @return capacidade em BTU/h
     */
    public Integer getCapacidadeBtu() {
        return capacidadeBtu;
    }

    /**
     * Define a capacidade termica em BTU/h.
     *
     * @param capacidadeBtu capacidade em BTU/h
     */
    public void setCapacidadeBtu(Integer capacidadeBtu) {
        this.capacidadeBtu = capacidadeBtu;
    }

    /**
     * Retorna a tensao eletrica de alimentacao.
     *
     * @return tensao eletrica
     */
    public String getTensaoEletrica() {
        return tensaoEletrica;
    }

    /**
     * Define a tensao eletrica de alimentacao.
     *
     * @param tensaoEletrica tensao eletrica
     */
    public void setTensaoEletrica(String tensaoEletrica) {
        this.tensaoEletrica = tensaoEletrica;
    }

    /**
     * Retorna o fluido refrigerante utilizado.
     *
     * @return tipo de gas refrigerante
     */
    public String getTipoGasRefrigerante() {
        return tipoGasRefrigerante;
    }

    /**
     * Define o fluido refrigerante utilizado.
     *
     * @param tipoGasRefrigerante tipo de gas refrigerante
     */
    public void setTipoGasRefrigerante(String tipoGasRefrigerante) {
        this.tipoGasRefrigerante = tipoGasRefrigerante;
    }

    /**
     * Retorna o local fisico de instalacao.
     *
     * @return local de instalacao
     */
    public String getLocalInstalacao() {
        return localInstalacao;
    }

    /**
     * Define o local fisico de instalacao.
     *
     * @param localInstalacao local de instalacao
     */
    public void setLocalInstalacao(String localInstalacao) {
        this.localInstalacao = localInstalacao;
    }

    /**
     * Retorna o ambiente atendido pelo equipamento.
     *
     * @return ambiente
     */
    public String getAmbiente() {
        return ambiente;
    }

    /**
     * Define o ambiente atendido pelo equipamento.
     *
     * @param ambiente ambiente
     */
    public void setAmbiente(String ambiente) {
        this.ambiente = ambiente;
    }

    /**
     * Retorna a pressao de trabalho registrada.
     *
     * @return pressao de trabalho
     */
    public String getPressaoTrabalho() {
        return pressaoTrabalho;
    }

    /**
     * Define a pressao de trabalho registrada.
     *
     * @param pressaoTrabalho pressao de trabalho
     */
    public void setPressaoTrabalho(String pressaoTrabalho) {
        this.pressaoTrabalho = pressaoTrabalho;
    }
}
