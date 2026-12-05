package br.ufg.inf.ordemsync.api.modelo;

import org.springframework.data.annotation.TypeAlias;

/**
 * Ficha tecnica polimorfica especializada para ativos do setor de eletronicos e informatica.
 */
@TypeAlias("ficha_eletronico")
public class FichaEletronico extends FichaTecnicaBase {

    private String numeroSerie;
    private String processador;
    private String memoriaRam;
    private String armazenamento;
    private String sistemaOperacional;
    private String voltagem;
    private String acessoriosEntregues;

    /**
     * Construtor padrao para desserializacao ODM e REST.
     */
    public FichaEletronico() {
    }

    /**
     * Cria uma ficha tecnica para equipamento eletronico.
     *
     * @param numeroSerie         numero de serie do fabricante
     * @param processador         CPU ou controlador principal
     * @param memoriaRam          capacidade de memoria RAM
     * @param armazenamento       tipo e capacidade de armazenamento
     * @param sistemaOperacional  sistema operacional ou firmware
     * @param voltagem            tensao de alimentacao (ex.: {@code Bivolt}, {@code 19V})
     * @param acessoriosEntregues acessorios recebidos junto ao equipamento
     * @param observacoesTecnicas notas adicionais de diagnostico
     */
    public FichaEletronico(
            String numeroSerie,
            String processador,
            String memoriaRam,
            String armazenamento,
            String sistemaOperacional,
            String voltagem,
            String acessoriosEntregues,
            String observacoesTecnicas) {
        super(observacoesTecnicas);
        this.numeroSerie = numeroSerie;
        this.processador = processador;
        this.memoriaRam = memoriaRam;
        this.armazenamento = armazenamento;
        this.sistemaOperacional = sistemaOperacional;
        this.voltagem = voltagem;
        this.acessoriosEntregues = acessoriosEntregues;
    }

    @Override
    public String obterTipoFicha() {
        return "ELETRONICO";
    }

    /**
     * Retorna o numero de serie do equipamento.
     *
     * @return numero de serie
     */
    public String getNumeroSerie() {
        return numeroSerie;
    }

    /**
     * Define o numero de serie do equipamento.
     *
     * @param numeroSerie numero de serie
     */
    public void setNumeroSerie(String numeroSerie) {
        this.numeroSerie = numeroSerie;
    }

    /**
     * Retorna a especificacao do processador.
     *
     * @return processador
     */
    public String getProcessador() {
        return processador;
    }

    /**
     * Define a especificacao do processador.
     *
     * @param processador processador
     */
    public void setProcessador(String processador) {
        this.processador = processador;
    }

    /**
     * Retorna a capacidade de memoria RAM.
     *
     * @return memoria RAM
     */
    public String getMemoriaRam() {
        return memoriaRam;
    }

    /**
     * Define a capacidade de memoria RAM.
     *
     * @param memoriaRam memoria RAM
     */
    public void setMemoriaRam(String memoriaRam) {
        this.memoriaRam = memoriaRam;
    }

    /**
     * Retorna a especificacao de armazenamento.
     *
     * @return armazenamento
     */
    public String getArmazenamento() {
        return armazenamento;
    }

    /**
     * Define a especificacao de armazenamento.
     *
     * @param armazenamento armazenamento
     */
    public void setArmazenamento(String armazenamento) {
        this.armazenamento = armazenamento;
    }

    /**
     * Retorna o sistema operacional ou firmware instalado.
     *
     * @return sistema operacional
     */
    public String getSistemaOperacional() {
        return sistemaOperacional;
    }

    /**
     * Define o sistema operacional ou firmware instalado.
     *
     * @param sistemaOperacional sistema operacional
     */
    public void setSistemaOperacional(String sistemaOperacional) {
        this.sistemaOperacional = sistemaOperacional;
    }

    /**
     * Retorna a voltagem de operacao.
     *
     * @return voltagem
     */
    public String getVoltagem() {
        return voltagem;
    }

    /**
     * Define a voltagem de operacao.
     *
     * @param voltagem voltagem
     */
    public void setVoltagem(String voltagem) {
        this.voltagem = voltagem;
    }

    /**
     * Retorna a lista textual de acessorios entregues na entrada.
     *
     * @return acessorios entregues
     */
    public String getAcessoriosEntregues() {
        return acessoriosEntregues;
    }

    /**
     * Define os acessorios entregues na entrada.
     *
     * @param acessoriosEntregues acessorios entregues
     */
    public void setAcessoriosEntregues(String acessoriosEntregues) {
        this.acessoriosEntregues = acessoriosEntregues;
    }
}
