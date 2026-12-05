package br.ufg.inf.ordemsync.orm;

import com.j256.ormlite.jdbc.JdbcConnectionSource;
import com.j256.ormlite.misc.TransactionManager;
import com.j256.ormlite.support.ConnectionSource;
import com.j256.ormlite.support.DatabaseConnection;
import com.j256.ormlite.table.TableUtils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.concurrent.Callable;

/**
 * Gerencia a conexao JDBC com o banco de dados SQLite e a criacao automatica do esquema via ORMLite.
 * Suporta operacao em arquivo local (modo producao/desktop) e em memoria (testes unitarios).
 */
public class Database implements AutoCloseable {

    private static final String URL_MEMORIA = "jdbc:sqlite::memory:";

    private final JdbcConnectionSource connectionSource;
    private final String urlJdbc;

    /**
     * Abre uma conexao SQLite para a URL JDBC informada e ativa restricoes de chave estrangeira.
     *
     * @param urlJdbc URL JDBC no formato {@code jdbc:sqlite:...}
     * @throws PersistenciaException caso nao seja possivel abrir a conexao ou configurar o SQLite
     */
    public Database(String urlJdbc) {
        this.urlJdbc = urlJdbc;
        try {
            this.connectionSource = new JdbcConnectionSource(urlJdbc);
            habilitarChavesEstrangeiras();
        } catch (SQLException e) {
            throw new PersistenciaException("Falha ao abrir conexao SQLite em " + urlJdbc, e);
        }
    }

    /**
     * Abre ou cria um banco SQLite persistido em disco no caminho especificado.
     *
     * @param caminhoArquivo caminho do arquivo de banco (ex.: {@code dados/ordemsync.db})
     * @return instancia configurada de {@link Database} com o esquema basico inicializado
     * @throws PersistenciaException caso ocorra erro ao criar o diretorio ou abrir o banco
     */
    public static Database abrirArquivo(String caminhoArquivo) {
        try {
            Path caminho = Path.of(caminhoArquivo).toAbsolutePath();
            Path diretorioPai = caminho.getParent();
            if (diretorioPai != null && !Files.exists(diretorioPai)) {
                Files.createDirectories(diretorioPai);
            }
            Database db = new Database("jdbc:sqlite:" + caminho);
            db.inicializarEsquemaPadrao();
            return db;
        } catch (IOException e) {
            throw new PersistenciaException("Falha ao preparar diretorio do banco SQLite: " + caminhoArquivo, e);
        }
    }

    /**
     * Cria uma instancia SQLite inteiramente em memoria para testes automatizados isolados.
     *
     * @return instancia configurada de {@link Database} em memoria com o esquema basico criado
     * @throws PersistenciaException caso ocorra erro ao inicializar o banco em memoria
     */
    public static Database abrirEmMemoria() {
        Database db = new Database(URL_MEMORIA);
        db.inicializarEsquemaPadrao();
        return db;
    }

    /**
     * Cria as tabelas padrao do modulo {@code os-core-orm} caso ainda nao existam.
     *
     * @throws PersistenciaException caso ocorra erro SQL na criacao das tabelas
     */
    public void inicializarEsquemaPadrao() {
        criarTabelas(
                Cliente.class,
                Ativo.class,
                Tecnico.class,
                CatalogoItem.class,
                OrdemServico.class,
                ItemOrdemServico.class,
                LaudoTecnico.class,
                EventoOutbox.class);
    }

    /**
     * Executa um bloco de operacoes de persistencia de forma atomica dentro de uma transacao SQLite.
     *
     * @param operacao bloco a ser executado sob controle transacional
     * @param <T>      tipo do retorno da operacao
     * @return resultado retornado pelo bloco
     * @throws PersistenciaException caso ocorra erro SQL durante a transacao
     */
    public <T> T executarEmTransacao(Callable<T> operacao) {
        try {
            return TransactionManager.callInTransaction(connectionSource, operacao);
        } catch (SQLException e) {
            if (e.getCause() instanceof RuntimeException runtime) {
                throw runtime;
            }
            throw new PersistenciaException("Falha ao executar transacao no SQLite", e);
        }
    }

    /**
     * Cria tabelas no SQLite para as classes de entidade ORMLite informadas caso ainda nao existam.
     *
     * @param classesEntidade classes anotadas com {@code @DatabaseTable}
     * @throws PersistenciaException caso ocorra erro ao executar {@code CREATE TABLE IF NOT EXISTS}
     */
    public void criarTabelas(Class<?>... classesEntidade) {
        try {
            for (Class<?> classe : classesEntidade) {
                TableUtils.createTableIfNotExists(connectionSource, classe);
            }
        } catch (SQLException e) {
            throw new PersistenciaException("Falha ao criar tabelas no SQLite", e);
        }
    }

    /**
     * Retorna a fonte de conexoes utilizada pelos repositorios ORMLite.
     *
     * @return {@link ConnectionSource} ativa
     */
    public ConnectionSource getConnectionSource() {
        return connectionSource;
    }

    /**
     * Retorna a URL JDBC associada a esta instancia.
     *
     * @return URL JDBC configurada
     */
    public String getUrlJdbc() {
        return urlJdbc;
    }

    private void habilitarChavesEstrangeiras() throws SQLException {
        DatabaseConnection conexao = connectionSource.getReadWriteConnection(null);
        try {
            conexao.executeStatement("PRAGMA foreign_keys = ON;", DatabaseConnection.DEFAULT_RESULT_FLAGS);
        } finally {
            connectionSource.releaseConnection(conexao);
        }
    }

    /**
     * Fecha a fonte de conexoes com o banco SQLite.
     *
     * @throws PersistenciaException caso ocorra erro ao encerrar a conexao
     */
    @Override
    public void close() {
        try {
            connectionSource.close();
        } catch (Exception e) {
            throw new PersistenciaException("Falha ao fechar conexao com SQLite", e);
        }
    }
}
