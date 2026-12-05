package br.ufg.inf.ordemsync.orm;

import com.j256.ormlite.stmt.QueryBuilder;
import com.j256.ormlite.stmt.Where;
import com.j256.ormlite.support.ConnectionSource;

import java.sql.SQLException;
import java.time.Instant;
import java.time.Year;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Repositorio ORMLite especializado para {@link OrdemServico}, incluindo geracao
 * sequencial de protocolo unico no padrao {@code OS-2026-NNNN} e filtros combinados.
 */
public class OrdemServicoRepositorio extends RepositorioGenerico<OrdemServico, Integer> {

    private static final String PREFIXO_PROTOCOLO = "OS-";

    /**
     * Cria o repositorio de ordens de servico conectado a fonte de conexoes informada.
     *
     * @param connectionSource fonte de conexoes SQLite
     */
    public OrdemServicoRepositorio(ConnectionSource connectionSource) {
        super(connectionSource, OrdemServico.class);
    }

    /**
     * Insere uma nova ordem de servico no SQLite, gerando automaticamente um protocolo
     * sequencial unico no padrao {@code OS-AAAA-NNNN} caso o protocolo nao tenha sido informado.
     *
     * @param entidade ordem de servico a persistir
     * @return ordem de servico persistida com ID e protocolo preenchidos
     * @throws PersistenciaException caso ocorra violacao de restricao ou erro SQL
     */
    @Override
    public OrdemServico criar(OrdemServico entidade) {
        if (entidade.getProtocolo() == null || entidade.getProtocolo().isBlank()) {
            entidade.setProtocolo(gerarProximoProtocolo());
        }
        return super.criar(entidade);
    }

    /**
     * Gera o proximo codigo de protocolo unico para o ano corrente no formato {@code OS-AAAA-NNNN}.
     *
     * @return proximo protocolo disponivel (ex.: {@code OS-2026-0001})
     * @throws PersistenciaException caso ocorra erro SQL ao consultar a sequencia
     */
    public String gerarProximoProtocolo() {
        return gerarProximoProtocolo(Year.now().getValue());
    }

    /**
     * Gera o proximo codigo de protocolo unico para um ano especifico no formato {@code OS-AAAA-NNNN}.
     *
     * @param ano ano de referencia de quatro digitos
     * @return proximo protocolo sequencial para o ano informado
     * @throws PersistenciaException caso ocorra erro SQL ao consultar protocolos existentes
     */
    public String gerarProximoProtocolo(int ano) {
        String prefixoAno = PREFIXO_PROTOCOLO + ano + "-";
        try {
            QueryBuilder<OrdemServico, Integer> consulta = getDao().queryBuilder();
            consulta.where().like("protocolo", prefixoAno + "%");
            List<OrdemServico> existentes = consulta.query();

            int maiorSequencial = 0;
            for (OrdemServico ordem : existentes) {
                String codigo = ordem.getProtocolo();
                if (codigo != null && codigo.startsWith(prefixoAno)) {
                    String sufixo = codigo.substring(prefixoAno.length());
                    try {
                        int valor = Integer.parseInt(sufixo);
                        if (valor > maiorSequencial) {
                            maiorSequencial = valor;
                        }
                    } catch (NumberFormatException ignored) {
                        // Ignora protocolos fora do sufixo numerico padrao
                    }
                }
            }
            return String.format(Locale.ROOT, "%s%04d", prefixoAno, maiorSequencial + 1);
        } catch (SQLException e) {
            throw new PersistenciaException("Falha ao gerar proximo protocolo para o ano " + ano, e);
        }
    }

    /**
     * Localiza uma ordem de servico pelo seu codigo de protocolo unico.
     *
     * @param protocolo codigo de protocolo (ex.: {@code OS-2026-0001})
     * @return {@link Optional} com a ordem encontrada ou vazio
     * @throws PersistenciaException caso ocorra erro SQL na consulta
     */
    public Optional<OrdemServico> buscarPorProtocolo(String protocolo) {
        try {
            QueryBuilder<OrdemServico, Integer> consulta = getDao().queryBuilder();
            consulta.where().eq("protocolo", protocolo);
            return Optional.ofNullable(consulta.queryForFirst());
        } catch (SQLException e) {
            throw new PersistenciaException("Falha ao buscar ordem por protocolo: " + protocolo, e);
        }
    }

    /**
     * Lista todas as ordens de servico que se encontram em um status especifico.
     *
     * @param status status desejado
     * @return lista de ordens ordenada da mais recente para a mais antiga
     * @throws PersistenciaException caso ocorra erro SQL na consulta
     */
    public List<OrdemServico> buscarPorStatus(StatusOrdemServico status) {
        try {
            QueryBuilder<OrdemServico, Integer> consulta = getDao().queryBuilder();
            consulta.where().eq("status", status);
            consulta.orderBy("id", false);
            return consulta.query();
        } catch (SQLException e) {
            throw new PersistenciaException("Falha ao listar ordens por status: " + status, e);
        }
    }

    /**
     * Lista ordens de servico vinculadas a um cliente especifico (relacao 1:N).
     *
     * @param clienteId identificador do cliente no SQLite
     * @return lista de ordens do cliente
     * @throws PersistenciaException caso ocorra erro SQL na consulta
     */
    public List<OrdemServico> buscarPorClienteId(Integer clienteId) {
        try {
            QueryBuilder<OrdemServico, Integer> consulta = getDao().queryBuilder();
            consulta.where().eq("cliente_id", clienteId);
            consulta.orderBy("id", false);
            return consulta.query();
        } catch (SQLException e) {
            throw new PersistenciaException("Falha ao listar ordens do cliente ID " + clienteId, e);
        }
    }

    /**
     * Lista ordens de servico vinculadas a um ativo especifico (relacao 1:N).
     *
     * @param ativoId identificador do ativo no SQLite
     * @return lista de ordens do ativo
     * @throws PersistenciaException caso ocorra erro SQL na consulta
     */
    public List<OrdemServico> buscarPorAtivoId(Integer ativoId) {
        try {
            QueryBuilder<OrdemServico, Integer> consulta = getDao().queryBuilder();
            consulta.where().eq("ativo_id", ativoId);
            consulta.orderBy("id", false);
            return consulta.query();
        } catch (SQLException e) {
            throw new PersistenciaException("Falha ao listar ordens do ativo ID " + ativoId, e);
        }
    }

    /**
     * Lista ordens de servico atribuidas a um tecnico especifico (relacao 1:N).
     *
     * @param tecnicoId identificador do tecnico no SQLite
     * @return lista de ordens do tecnico
     * @throws PersistenciaException caso ocorra erro SQL na consulta
     */
    public List<OrdemServico> buscarPorTecnicoId(Integer tecnicoId) {
        try {
            QueryBuilder<OrdemServico, Integer> consulta = getDao().queryBuilder();
            consulta.where().eq("tecnico_id", tecnicoId);
            consulta.orderBy("id", false);
            return consulta.query();
        } catch (SQLException e) {
            throw new PersistenciaException("Falha ao listar ordens do tecnico ID " + tecnicoId, e);
        }
    }

    /**
     * Pesquisa ordens de servico combinando filtro opcional por status e trecho de protocolo ou titulo.
     *
     * @param status status opcional para filtragem
     * @param termo  trecho opcional de protocolo ou titulo
     * @return lista de ordens correspondentes ordenada da mais recente para a mais antiga
     * @throws PersistenciaException caso ocorra erro SQL na consulta
     */
    public List<OrdemServico> buscarPorFiltro(StatusOrdemServico status, String termo) {
        try {
            QueryBuilder<OrdemServico, Integer> consulta = getDao().queryBuilder();
            boolean temStatus = status != null;
            boolean temTermo = termo != null && !termo.isBlank();

            if (temStatus || temTermo) {
                Where<OrdemServico, Integer> where = consulta.where();
                if (temStatus && temTermo) {
                    String padrao = "%" + termo.trim() + "%";
                    where.and(
                            where.eq("status", status),
                            where.or(
                                    where.like("protocolo", padrao),
                                    where.like("titulo", padrao)));
                } else if (temStatus) {
                    where.eq("status", status);
                } else {
                    String padrao = "%" + termo.trim() + "%";
                    where.or(
                            where.like("protocolo", padrao),
                            where.like("titulo", padrao));
                }
            }
            consulta.orderBy("id", false);
            return consulta.query();
        } catch (SQLException e) {
            throw new PersistenciaException("Falha ao filtrar ordens de servico", e);
        }
    }

    /**
     * Lista todas as ordens de servico ordenadas da mais recente para a mais antiga.
     *
     * @return lista completa ordenada
     * @throws PersistenciaException caso ocorra erro SQL na listagem
     */
    public List<OrdemServico> listarMaisRecentes() {
        try {
            QueryBuilder<OrdemServico, Integer> consulta = getDao().queryBuilder();
            consulta.orderBy("id", false);
            return consulta.query();
        } catch (SQLException e) {
            throw new PersistenciaException("Falha ao listar ordens de servico", e);
        }
    }

    /**
     * Aplica a decisao do cliente (aprovacao ou solicitacao de revisao) diretamente no SQLite,
     * atualizando {@code aprovadaPeloCliente}, {@code comentarioCliente}, {@code decisaoClienteEm}
     * e transitando o status a partir de {@link StatusOrdemServico#AGUARDANDO_APROVACAO} para
     * {@link StatusOrdemServico#EM_EXECUCAO} (se aprovado) ou {@link StatusOrdemServico#EM_DIAGNOSTICO}
     * (se solicitada revisao).
     *
     * @param osId       identificador da ordem de servico no SQLite
     * @param aprovado   {@code true} para aprovar o orcamento; {@code false} para solicitar revisao
     * @param comentario comentario opcional informado pelo cliente
     * @return ordem de servico persistida apos a transicao de status
     * @throws IllegalArgumentException caso {@code osId} seja nulo ou nao corresponda a uma ordem existente
     * @throws IllegalStateException    caso a ordem nao esteja em {@link StatusOrdemServico#AGUARDANDO_APROVACAO}
     * @throws PersistenciaException    caso ocorra erro SQL durante a atualizacao
     */
    public OrdemServico aplicarDecisaoCliente(Long osId, boolean aprovado, String comentario) {
        if (osId == null) {
            throw new IllegalArgumentException("O identificador da ordem de servico e obrigatorio.");
        }
        int idInt;
        try {
            idInt = Math.toIntExact(osId);
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException("Identificador de ordem de servico fora do intervalo suportado: " + osId, e);
        }

        OrdemServico ordem = buscarPorId(idInt)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Ordem de servico nao encontrada no SQLite: ID " + osId));

        if (ordem.getStatus() != StatusOrdemServico.AGUARDANDO_APROVACAO) {
            throw new IllegalStateException(
                    "A decisao do cliente so pode ser aplicada quando a ordem estiver em AGUARDANDO_APROVACAO"
                            + " (status atual: " + ordem.getStatus() + ").");
        }

        StatusOrdemServico statusDestino = aprovado
                ? StatusOrdemServico.EM_EXECUCAO
                : StatusOrdemServico.EM_DIAGNOSTICO;

        ordem.transicionarStatus(statusDestino);
        ordem.setAprovadaPeloCliente(aprovado);
        ordem.setComentarioCliente(comentario != null ? comentario.trim() : "");
        ordem.setDecisaoClienteEm(Instant.now().toString());
        return atualizar(ordem);
    }

    /**
     * Lista ordens de servico que ja possuem decisao registrada pelo cliente,
     * ordenadas da atualizacao mais recente para a mais antiga.
     *
     * @return lista de ordens com decisao de cliente registrada
     * @throws PersistenciaException caso ocorra erro SQL na consulta
     */
    public List<OrdemServico> listarComDecisaoCliente() {
        try {
            QueryBuilder<OrdemServico, Integer> consulta = getDao().queryBuilder();
            consulta.where().isNotNull("aprovada_pelo_cliente");
            consulta.orderBy("atualizada_em", false);
            return consulta.query();
        } catch (SQLException e) {
            throw new PersistenciaException("Falha ao listar ordens com decisao do cliente", e);
        }
    }
}
