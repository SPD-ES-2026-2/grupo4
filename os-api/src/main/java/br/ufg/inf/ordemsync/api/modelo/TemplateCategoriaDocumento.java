package br.ufg.inf.ordemsync.api.modelo;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.TypeAlias;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Documento MongoDB (ODM) na colecao {@code templates_categoria} que define checklists
 * de inspecao e campos tecnicos por categoria/setor de ativo, permitindo extensao dinamica
 * sem alteracao de esquema relacional.
 */
@Document(collection = "templates_categoria")
@TypeAlias("template_categoria")
public class TemplateCategoriaDocumento {

    @Id
    private String id;

    @Indexed(unique = true)
    private String codigoCategoria;

    private String nomeExibicao;

    private String descricao;

    private boolean padraoSistema;

    private List<String> checklistInspecao = new ArrayList<>();

    private List<CampoTemplate> camposTecnicos = new ArrayList<>();

    private Instant criadoEm;

    private Instant atualizadoEm;

    /**
     * Construtor padrao utilizado pelo Spring Data MongoDB.
     */
    public TemplateCategoriaDocumento() {
    }

    /**
     * Cria um template de categoria completo.
     *
     * @param codigoCategoria   codigo identificador unico em maiusculas (ex.: {@code ELETRONICO})
     * @param nomeExibicao      nome amigavel exibido no portal web
     * @param descricao         descricao resumida do setor atendido
     * @param padraoSistema     indica se o template foi provisionado inicialmente pelo sistema
     * @param checklistInspecao lista de itens de verificacao de entrada/saida
     * @param camposTecnicos    definicoes de campos tecnicos recomendados para a ficha
     */
    public TemplateCategoriaDocumento(
            String codigoCategoria,
            String nomeExibicao,
            String descricao,
            boolean padraoSistema,
            List<String> checklistInspecao,
            List<CampoTemplate> camposTecnicos) {
        this.codigoCategoria = codigoCategoria;
        this.nomeExibicao = nomeExibicao;
        this.descricao = descricao;
        this.padraoSistema = padraoSistema;
        this.checklistInspecao = checklistInspecao != null ? new ArrayList<>(checklistInspecao) : new ArrayList<>();
        this.camposTecnicos = camposTecnicos != null ? new ArrayList<>(camposTecnicos) : new ArrayList<>();
        Instant agora = Instant.now();
        this.criadoEm = agora;
        this.atualizadoEm = agora;
    }

    /**
     * Retorna o identificador do documento no MongoDB.
     *
     * @return identificador do template
     */
    public String getId() {
        return id;
    }

    /**
     * Define o identificador do documento no MongoDB.
     *
     * @param id identificador do template
     */
    public void setId(String id) {
        this.id = id;
    }

    /**
     * Retorna o codigo unico da categoria.
     *
     * @return codigo da categoria
     */
    public String getCodigoCategoria() {
        return codigoCategoria;
    }

    /**
     * Define o codigo unico da categoria.
     *
     * @param codigoCategoria codigo da categoria
     */
    public void setCodigoCategoria(String codigoCategoria) {
        this.codigoCategoria = codigoCategoria;
    }

    /**
     * Retorna o nome de exibicao da categoria.
     *
     * @return nome de exibicao
     */
    public String getNomeExibicao() {
        return nomeExibicao;
    }

    /**
     * Define o nome de exibicao da categoria.
     *
     * @param nomeExibicao nome de exibicao
     */
    public void setNomeExibicao(String nomeExibicao) {
        this.nomeExibicao = nomeExibicao;
    }

    /**
     * Retorna a descricao do template de categoria.
     *
     * @return descricao
     */
    public String getDescricao() {
        return descricao;
    }

    /**
     * Define a descricao do template de categoria.
     *
     * @param descricao descricao
     */
    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    /**
     * Indica se o template pertence ao conjunto padrao provisionado pelo sistema.
     *
     * @return {@code true} se padrao de sistema
     */
    public boolean isPadraoSistema() {
        return padraoSistema;
    }

    /**
     * Define se o template pertence ao conjunto padrao do sistema.
     *
     * @param padraoSistema indicador de template padrao
     */
    public void setPadraoSistema(boolean padraoSistema) {
        this.padraoSistema = padraoSistema;
    }

    /**
     * Retorna os itens de checklist de inspecao do setor.
     *
     * @return lista de itens de checklist
     */
    public List<String> getChecklistInspecao() {
        return checklistInspecao;
    }

    /**
     * Define os itens de checklist de inspecao do setor.
     *
     * @param checklistInspecao lista de itens de checklist
     */
    public void setChecklistInspecao(List<String> checklistInspecao) {
        this.checklistInspecao = checklistInspecao != null ? new ArrayList<>(checklistInspecao) : new ArrayList<>();
    }

    /**
     * Retorna as definicoes de campos tecnicos do template.
     *
     * @return lista de {@link CampoTemplate}
     */
    public List<CampoTemplate> getCamposTecnicos() {
        return camposTecnicos;
    }

    /**
     * Define as definicoes de campos tecnicos do template.
     *
     * @param camposTecnicos lista de {@link CampoTemplate}
     */
    public void setCamposTecnicos(List<CampoTemplate> camposTecnicos) {
        this.camposTecnicos = camposTecnicos != null ? new ArrayList<>(camposTecnicos) : new ArrayList<>();
    }

    /**
     * Retorna o instante de criacao do template.
     *
     * @return data/hora de criacao em UTC
     */
    public Instant getCriadoEm() {
        return criadoEm;
    }

    /**
     * Define o instante de criacao do template.
     *
     * @param criadoEm data/hora de criacao em UTC
     */
    public void setCriadoEm(Instant criadoEm) {
        this.criadoEm = criadoEm;
    }

    /**
     * Retorna o instante da ultima atualizacao do template.
     *
     * @return data/hora de atualizacao em UTC
     */
    public Instant getAtualizadoEm() {
        return atualizadoEm;
    }

    /**
     * Define o instante da ultima atualizacao do template.
     *
     * @param atualizadoEm data/hora de atualizacao em UTC
     */
    public void setAtualizadoEm(Instant atualizadoEm) {
        this.atualizadoEm = atualizadoEm;
    }

    @Override
    public boolean equals(Object outro) {
        if (this == outro) {
            return true;
        }
        if (!(outro instanceof TemplateCategoriaDocumento that)) {
            return false;
        }
        return Objects.equals(id, that.id) && Objects.equals(codigoCategoria, that.codigoCategoria);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, codigoCategoria);
    }
}
