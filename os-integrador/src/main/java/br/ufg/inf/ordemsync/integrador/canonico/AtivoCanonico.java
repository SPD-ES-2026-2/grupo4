package br.ufg.inf.ordemsync.integrador.canonico;

import br.ufg.inf.ordemsync.integrador.sincronizacao.AntiLoopHashService;
import br.ufg.inf.ordemsync.orm.Ativo;
import br.ufg.inf.ordemsync.orm.CategoriaAtivo;
import br.ufg.inf.ordemsync.orm.Cliente;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.Locale;
import java.util.Objects;

/**
 * Modelo de Dados Canonico para a entidade Ativo, desacoplando a representacao SQLite (ORMLite)
 * da representacao documental MongoDB (ODM) durante a sincronizacao via Redis Pub/Sub.
 */
public class AtivoCanonico {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final AntiLoopHashService HASH_SERVICE = new AntiLoopHashService();

    private Integer idSql;
    private String idMongo;
    private Integer clienteIdSql;
    private String clienteIdMongo;
    private String categoria;
    private String identificadorUnico;
    private String marca;
    private String modelo;
    private String descricaoResumida;
    private String criadoEm;

    /**
     * Construtor padrao para desserializacao JSON.
     */
    public AtivoCanonico() {
    }

    /**
     * Cria uma instancia completa de ativo canonico.
     *
     * @param idSql              chave primaria do ativo no SQLite
     * @param idMongo            identificador do ativo no MongoDB
     * @param clienteIdSql       chave primaria do cliente no SQLite
     * @param clienteIdMongo     identificador do cliente no MongoDB
     * @param categoria          codigo da categoria (ex.: {@code ELETRONICO}, {@code VEICULO})
     * @param identificadorUnico numero de serie, placa ou patrimonio unico
     * @param marca              marca do ativo
     * @param modelo             modelo do ativo
     * @param descricaoResumida  descricao resumida
     * @param criadoEm           instante de criacao em ISO-8601
     */
    public AtivoCanonico(
            Integer idSql,
            String idMongo,
            Integer clienteIdSql,
            String clienteIdMongo,
            String categoria,
            String identificadorUnico,
            String marca,
            String modelo,
            String descricaoResumida,
            String criadoEm) {
        this.idSql = idSql;
        this.idMongo = idMongo;
        this.clienteIdSql = clienteIdSql;
        this.clienteIdMongo = clienteIdMongo;
        this.categoria = categoria;
        this.identificadorUnico = identificadorUnico;
        this.marca = marca;
        this.modelo = modelo;
        this.descricaoResumida = descricaoResumida;
        this.criadoEm = criadoEm;
    }

    /**
     * Converte uma entidade relacional {@link Ativo} do SQLite para o modelo canonico.
     *
     * @param ativo          entidade SQLite de origem
     * @param idMongo        identificador correlacionado do ativo no MongoDB, quando conhecido
     * @param clienteIdMongo identificador correlacionado do cliente no MongoDB, quando conhecido
     * @return instancia de {@link AtivoCanonico}
     */
    public static AtivoCanonico deAtivoSql(Ativo ativo, String idMongo, String clienteIdMongo) {
        Integer idClienteSql = ativo.getCliente() != null ? ativo.getCliente().getId() : null;
        String codigoCategoria = ativo.getCategoria() != null
                ? ativo.getCategoria().name()
                : CategoriaAtivo.SERVICO_GERAL.name();
        return new AtivoCanonico(
                ativo.getId(),
                idMongo,
                idClienteSql,
                clienteIdMongo,
                codigoCategoria,
                ativo.getIdentificadorUnico(),
                ativo.getMarca(),
                ativo.getModelo(),
                ativo.getDescricaoResumida(),
                ativo.getCriadoEm());
    }

    /**
     * Converte este modelo canonico em uma entidade {@link Ativo} para persistencia no SQLite.
     * Categorias customizadas do MongoDB nao presentes no enum SQLite sao mapeadas para
     * {@link CategoriaAtivo#SERVICO_GERAL}.
     *
     * @param cliente cliente proprietario ja persistido no SQLite
     * @return entidade {@link Ativo} preenchida
     */
    public Ativo paraAtivoSql(Cliente cliente) {
        CategoriaAtivo categoriaEnum = resolverCategoriaSql(categoria);
        Ativo ativo = new Ativo(
                cliente,
                categoriaEnum,
                identificadorUnico,
                marca,
                modelo,
                descricaoResumida);
        ativo.setId(idSql);
        if (criadoEm != null && !criadoEm.isBlank()) {
            ativo.setCriadoEm(criadoEm);
        }
        return ativo;
    }

    /**
     * Calcula o hash SHA-256 deterministico dos atributos de negocio normalizados do ativo.
     *
     * @return resumo criptografico SHA-256 em hexadecimal minusculo
     */
    public String calcularHashSha256() {
        return HASH_SERVICE.calcularHashCampos(
                categoria != null ? categoria.trim().toUpperCase(Locale.ROOT) : "",
                identificadorUnico,
                marca,
                modelo,
                descricaoResumida,
                clienteIdSql != null ? String.valueOf(clienteIdSql) : "",
                clienteIdMongo);
    }

    /**
     * Compara o hash atual deste objeto com um hash previamente sincronizado.
     *
     * @param outroHash hash SHA-256 de referencia
     * @return {@code true} se o conteudo de negocio for identico
     */
    public boolean possuiMesmoConteudo(String outroHash) {
        return HASH_SERVICE.ehEcoMesmoHash(calcularHashSha256(), outroHash);
    }

    /**
     * Serializa este objeto canonico para JSON.
     *
     * @return string JSON
     */
    public String paraJson() {
        try {
            return MAPPER.writeValueAsString(this);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Falha ao serializar AtivoCanonico para JSON", e);
        }
    }

    /**
     * Desserializa um texto JSON em {@link AtivoCanonico}.
     *
     * @param json texto JSON
     * @return instancia desserializada
     */
    public static AtivoCanonico deJson(String json) {
        try {
            return MAPPER.readValue(json, AtivoCanonico.class);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("JSON de AtivoCanonico invalido", e);
        }
    }

    private CategoriaAtivo resolverCategoriaSql(String codigo) {
        if (codigo == null || codigo.isBlank()) {
            return CategoriaAtivo.SERVICO_GERAL;
        }
        try {
            return CategoriaAtivo.valueOf(codigo.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return CategoriaAtivo.SERVICO_GERAL;
        }
    }

    /**
     * Retorna o ID numerico do ativo no SQLite.
     *
     * @return ID SQLite
     */
    public Integer getIdSql() {
        return idSql;
    }

    /**
     * Define o ID numerico do ativo no SQLite.
     *
     * @param idSql ID SQLite
     */
    public void setIdSql(Integer idSql) {
        this.idSql = idSql;
    }

    /**
     * Retorna o ID do ativo no MongoDB.
     *
     * @return ID MongoDB
     */
    public String getIdMongo() {
        return idMongo;
    }

    /**
     * Define o ID do ativo no MongoDB.
     *
     * @param idMongo ID MongoDB
     */
    public void setIdMongo(String idMongo) {
        this.idMongo = idMongo;
    }

    /**
     * Retorna o ID numerico do cliente proprietario no SQLite.
     *
     * @return ID SQLite do cliente
     */
    public Integer getClienteIdSql() {
        return clienteIdSql;
    }

    /**
     * Define o ID numerico do cliente proprietario no SQLite.
     *
     * @param clienteIdSql ID SQLite do cliente
     */
    public void setClienteIdSql(Integer clienteIdSql) {
        this.clienteIdSql = clienteIdSql;
    }

    /**
     * Retorna o ID do cliente proprietario no MongoDB.
     *
     * @return ID MongoDB do cliente
     */
    public String getClienteIdMongo() {
        return clienteIdMongo;
    }

    /**
     * Define o ID do cliente proprietario no MongoDB.
     *
     * @param clienteIdMongo ID MongoDB do cliente
     */
    public void setClienteIdMongo(String clienteIdMongo) {
        this.clienteIdMongo = clienteIdMongo;
    }

    /**
     * Retorna o codigo da categoria do ativo.
     *
     * @return codigo da categoria
     */
    public String getCategoria() {
        return categoria;
    }

    /**
     * Define o codigo da categoria do ativo.
     *
     * @param categoria codigo da categoria
     */
    public void setCategoria(String categoria) {
        this.categoria = categoria;
    }

    /**
     * Retorna o identificador unico do ativo.
     *
     * @return identificador unico
     */
    public String getIdentificadorUnico() {
        return identificadorUnico;
    }

    /**
     * Define o identificador unico do ativo.
     *
     * @param identificadorUnico identificador unico
     */
    public void setIdentificadorUnico(String identificadorUnico) {
        this.identificadorUnico = identificadorUnico;
    }

    /**
     * Retorna a marca do ativo.
     *
     * @return marca
     */
    public String getMarca() {
        return marca;
    }

    /**
     * Define a marca do ativo.
     *
     * @param marca marca
     */
    public void setMarca(String marca) {
        this.marca = marca;
    }

    /**
     * Retorna o modelo do ativo.
     *
     * @return modelo
     */
    public String getModelo() {
        return modelo;
    }

    /**
     * Define o modelo do ativo.
     *
     * @param modelo modelo
     */
    public void setModelo(String modelo) {
        this.modelo = modelo;
    }

    /**
     * Retorna a descricao resumida do ativo.
     *
     * @return descricao resumida
     */
    public String getDescricaoResumida() {
        return descricaoResumida;
    }

    /**
     * Define a descricao resumida do ativo.
     *
     * @param descricaoResumida descricao resumida
     */
    public void setDescricaoResumida(String descricaoResumida) {
        this.descricaoResumida = descricaoResumida;
    }

    /**
     * Retorna o instante de criacao em ISO-8601.
     *
     * @return data/hora em ISO-8601
     */
    public String getCriadoEm() {
        return criadoEm;
    }

    /**
     * Define o instante de criacao em ISO-8601.
     *
     * @param criadoEm data/hora em ISO-8601
     */
    public void setCriadoEm(String criadoEm) {
        this.criadoEm = criadoEm;
    }

    @Override
    public boolean equals(Object outro) {
        if (this == outro) {
            return true;
        }
        if (!(outro instanceof AtivoCanonico that)) {
            return false;
        }
        return Objects.equals(idSql, that.idSql)
                && Objects.equals(idMongo, that.idMongo)
                && Objects.equals(identificadorUnico, that.identificadorUnico);
    }

    @Override
    public int hashCode() {
        return Objects.hash(idSql, idMongo, identificadorUnico);
    }
}
