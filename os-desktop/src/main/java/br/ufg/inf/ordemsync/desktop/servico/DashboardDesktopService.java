package br.ufg.inf.ordemsync.desktop.servico;

import br.ufg.inf.ordemsync.orm.OrdemServico;
import br.ufg.inf.ordemsync.orm.OrdemServicoRepositorio;
import br.ufg.inf.ordemsync.orm.OutboxRepositorio;
import br.ufg.inf.ordemsync.orm.PrioridadeOS;
import br.ufg.inf.ordemsync.orm.StatusOrdemServico;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Servico de consolidacao de indicadores para o painel inicial (Dashboard) do aplicativo
 * {@code os-desktop}, lendo contadores por status, ordens urgentes, decisoes de clientes
 * sincronizadas da Web para o SQLite e estado de conectividade (Online/Offline).
 */
public class DashboardDesktopService {

    /**
     * Contrato funcional para verificacao da disponibilidade da API central ({@code os-api}).
     */
    @FunctionalInterface
    public interface VerificadorConectividade {

        /**
         * Verifica se o servico remoto esta acessivel no momento.
         *
         * @return {@code true} quando a comunicacao HTTP responde com sucesso; {@code false} em modo offline
         */
        boolean estaOnline();
    }

    /**
     * Retorno consolidado de indicadores exibidos no Dashboard inicial do desktop.
     *
     * @param contadoresPorStatus    mapa contendo a contagem de ordens para cada {@link StatusOrdemServico}
     * @param totalOrdens            total geral de ordens cadastradas no SQLite
     * @param ordensUrgentes         lista de ordens ativas de prioridade {@code URGENTE} ou {@code ALTA}
     * @param decisoesRecentesWeb    lista de ordens que ja receberam aprovacao ou pedido de revisao
     * @param eventosOutboxPendentes quantidade de eventos aguardando drenagem pelo integrador
     * @param online                 indica se a {@code os-api} respondeu a verificacao de conectividade
     * @param verificadoEm           instante ISO-8601 da coleta dos indicadores
     */
    public record ResumoDashboard(
            Map<StatusOrdemServico, Long> contadoresPorStatus,
            long totalOrdens,
            List<OrdemServico> ordensUrgentes,
            List<OrdemServico> decisoesRecentesWeb,
            int eventosOutboxPendentes,
            boolean online,
            String verificadoEm) {
    }

    private final OrdemServicoRepositorio ordemRepositorio;
    private final OutboxRepositorio outboxRepositorio;
    private final VerificadorConectividade verificadorConectividade;

    /**
     * Inicializa o servico de dashboard utilizando sonda HTTP padrao contra a URL da {@code os-api}.
     *
     * @param ordemRepositorio  repositorio SQLite de ordens de servico
     * @param outboxRepositorio repositorio SQLite da fila outbox
     * @param urlBaseApi        URL base da {@code os-api} (ex.: {@code http://localhost:8080})
     */
    public DashboardDesktopService(
            OrdemServicoRepositorio ordemRepositorio,
            OutboxRepositorio outboxRepositorio,
            String urlBaseApi) {
        this(ordemRepositorio, outboxRepositorio, criarVerificadorHttpPadrao(urlBaseApi));
    }

    /**
     * Inicializa o servico de dashboard com um verificador de conectividade customizado
     * (util em testes unitarios offline).
     *
     * @param ordemRepositorio         repositorio SQLite de ordens de servico
     * @param outboxRepositorio        repositorio SQLite da fila outbox
     * @param verificadorConectividade verificador de status Online/Offline
     */
    public DashboardDesktopService(
            OrdemServicoRepositorio ordemRepositorio,
            OutboxRepositorio outboxRepositorio,
            VerificadorConectividade verificadorConectividade) {
        this.ordemRepositorio = ordemRepositorio;
        this.outboxRepositorio = outboxRepositorio;
        this.verificadorConectividade = verificadorConectividade != null
                ? verificadorConectividade
                : () -> false;
    }

    /**
     * Coleta uma fotografia atualizada do banco SQLite local e do status Online/Offline,
     * refletindo inclusive decisoes de clientes sincronizadas no sentido ODM para ORM.
     *
     * @return {@link ResumoDashboard} preenchido com contadores, fila urgente e decisoes recentes
     */
    public ResumoDashboard carregarResumo() {
        List<OrdemServico> todas = ordemRepositorio.listarMaisRecentes();

        Map<StatusOrdemServico, Long> contadores = new EnumMap<>(StatusOrdemServico.class);
        for (StatusOrdemServico status : StatusOrdemServico.values()) {
            contadores.put(status, 0L);
        }
        for (OrdemServico ordem : todas) {
            StatusOrdemServico status = ordem.getStatus() != null
                    ? ordem.getStatus()
                    : StatusOrdemServico.ABERTA;
            contadores.put(status, contadores.getOrDefault(status, 0L) + 1L);
        }

        List<OrdemServico> urgentes = todas.stream()
                .filter(os -> os.getStatus() == null || !os.getStatus().isTerminal())
                .filter(os -> os.getPrioridade() == PrioridadeOS.URGENTE || os.getPrioridade() == PrioridadeOS.ALTA)
                .sorted(Comparator
                        .comparingInt((OrdemServico os) -> os.getPrioridade() == PrioridadeOS.URGENTE ? 0 : 1)
                        .thenComparing(Comparator.comparing(OrdemServico::getId, Comparator.nullsLast(Comparator.reverseOrder()))))
                .toList();

        List<OrdemServico> decisoes = ordemRepositorio.listarComDecisaoCliente();
        int pendentesOutbox = outboxRepositorio.listarPendentes().size();
        boolean online = verificadorConectividade.estaOnline();

        return new ResumoDashboard(
                Map.copyOf(contadores),
                todas.size(),
                urgentes,
                decisoes,
                pendentesOutbox,
                online,
                Instant.now().toString());
    }

    private static VerificadorConectividade criarVerificadorHttpPadrao(String urlBaseApi) {
        String base = (urlBaseApi != null && !urlBaseApi.isBlank())
                ? urlBaseApi.replaceAll("/+$", "")
                : "http://localhost:8080";
        HttpClient clienteHttp = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(1200))
                .build();
        return () -> {
            try {
                HttpRequest requisicao = HttpRequest.newBuilder()
                        .uri(URI.create(base + "/v3/api-docs"))
                        .timeout(Duration.ofMillis(1500))
                        .GET()
                        .build();
                HttpResponse<Void> resposta = clienteHttp.send(requisicao, HttpResponse.BodyHandlers.discarding());
                return resposta.statusCode() >= 200 && resposta.statusCode() < 500;
            } catch (Exception e) {
                return false;
            }
        };
    }
}
