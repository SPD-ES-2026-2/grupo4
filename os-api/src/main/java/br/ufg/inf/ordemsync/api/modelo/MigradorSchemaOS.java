package br.ufg.inf.ordemsync.api.modelo;

import org.bson.Document;
import org.springframework.data.mongodb.core.mapping.event.AbstractMongoEventListener;
import org.springframework.data.mongodb.core.mapping.event.AfterConvertEvent;
import org.springframework.data.mongodb.core.mapping.event.AfterLoadEvent;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Locale;

/**
 * Componente de evolucao de esquema (Schema Versioning Pattern) que converte automaticamente
 * documentos legados de {@link OrdemServicoDocumento} na versao 1 para a versao 2 durante a leitura
 * no Spring Data MongoDB (via {@code onAfterLoad} e {@code onAfterConvert}) ou sob demanda no servico.
 */
@Component
public class MigradorSchemaOS extends AbstractMongoEventListener<OrdemServicoDocumento> {

    /** Versao inicial legada do documento de ordem de servico. */
    public static final int VERSAO_LEGADA_V1 = 1;

    /** Versao alvo atual do documento de ordem de servico. */
    public static final int VERSAO_ATUAL_V2 = OrdemServicoDocumento.VERSAO_SCHEMA_ATUAL;

    /**
     * Construtor padrao utilizado pelo container Spring.
     */
    public MigradorSchemaOS() {
    }

    /**
     * Intercepta o documento BSON bruto logo apos o carregamento do MongoDB e antes da conversao
     * para {@link OrdemServicoDocumento}, migrando estruturas legadas v1 para o formato v2.
     *
     * @param event evento de leitura BSON disparado pelo Spring Data MongoDB
     */
    @Override
    public void onAfterLoad(AfterLoadEvent<OrdemServicoDocumento> event) {
        Document bson = event.getSource();
        if (bson != null) {
            migrarDocumentoBson(bson);
        }
    }

    /**
     * Intercepta a instancia convertida de {@link OrdemServicoDocumento} garantindo consistencia
     * de todos os campos obrigatorios da versao 2.
     *
     * @param event evento pos-conversao disparado pelo Spring Data MongoDB
     */
    @Override
    public void onAfterConvert(AfterConvertEvent<OrdemServicoDocumento> event) {
        OrdemServicoDocumento documento = event.getSource();
        if (documento != null) {
            migrarSeNecessario(documento);
        }
    }

    /**
     * Converte um documento BSON bruto da versao 1 (ou sem {@code versaoSchema}) para a versao 2:
     * <ul>
     *   <li>Promove campos planos legados ({@code clienteId}/{@code clienteNome},
     *       {@code ativoId}/{@code ativoDescricao}, {@code tecnicoId}/{@code tecnicoNome})
     *       para Extended References estruturadas ({@code cliente}, {@code ativo}, {@code tecnico}).</li>
     *   <li>Renomeia {@code descricaoProblema} legado para {@code problemaRelatado}.</li>
     *   <li>Normaliza {@code prioridade} (padrao {@code NORMAL}) e {@code categoria}.</li>
     *   <li>Mantem marcador temporario para registro na linha do tempo durante a etapa de objeto.</li>
     * </ul>
     *
     * @param bson documento BSON carregado da colecao {@code ordens_servico}
     * @return o proprio documento BSON migrado para a versao 2
     */
    public Document migrarDocumentoBson(Document bson) {
        if (bson == null) {
            return null;
        }
        Integer versao = bson.getInteger("versaoSchema");
        if (versao != null && versao >= VERSAO_ATUAL_V2) {
            return bson;
        }

        int versaoOrigem = versao != null && versao > 0 ? versao : VERSAO_LEGADA_V1;

        if (!bson.containsKey("cliente")
                && (bson.containsKey("clienteId") || bson.containsKey("clienteNome"))) {
            Document clienteResumo = new Document();
            clienteResumo.put("id", bson.getString("clienteId"));
            clienteResumo.put("nome", bson.getString("clienteNome"));
            clienteResumo.put("documento", bson.getString("clienteDocumento"));
            clienteResumo.put("telefone", bson.getString("clienteTelefone"));
            bson.put("cliente", clienteResumo);
            bson.remove("clienteId");
            bson.remove("clienteNome");
            bson.remove("clienteDocumento");
            bson.remove("clienteTelefone");
        }

        if (!bson.containsKey("ativo")
                && (bson.containsKey("ativoId") || bson.containsKey("ativoDescricao") || bson.containsKey("ativoModelo"))) {
            Document ativoResumo = new Document();
            ativoResumo.put("id", bson.getString("ativoId"));
            ativoResumo.put("categoria", bson.getString("categoria"));
            ativoResumo.put("identificadorUnico", bson.getString("ativoIdentificador"));
            ativoResumo.put("marca", bson.getString("ativoMarca"));
            String modeloLegado = bson.getString("ativoModelo");
            if (modeloLegado == null || modeloLegado.isBlank()) {
                modeloLegado = bson.getString("ativoDescricao");
            }
            ativoResumo.put("modelo", modeloLegado);
            bson.put("ativo", ativoResumo);
            bson.remove("ativoId");
            bson.remove("ativoDescricao");
            bson.remove("ativoIdentificador");
            bson.remove("ativoMarca");
            bson.remove("ativoModelo");
        }

        if (!bson.containsKey("tecnico")
                && (bson.containsKey("tecnicoId") || bson.containsKey("tecnicoNome"))) {
            Document tecnicoResumo = new Document();
            tecnicoResumo.put("id", bson.getString("tecnicoId"));
            tecnicoResumo.put("nome", bson.getString("tecnicoNome"));
            tecnicoResumo.put("especialidade", bson.getString("tecnicoEspecialidade"));
            bson.put("tecnico", tecnicoResumo);
            bson.remove("tecnicoId");
            bson.remove("tecnicoNome");
            bson.remove("tecnicoEspecialidade");
        }

        if ((!bson.containsKey("problemaRelatado") || bson.getString("problemaRelatado") == null)
                && bson.containsKey("descricaoProblema")) {
            bson.put("problemaRelatado", bson.getString("descricaoProblema"));
            bson.remove("descricaoProblema");
        }

        if (!bson.containsKey("titulo") || bson.getString("titulo") == null) {
            String problema = bson.getString("problemaRelatado");
            String tituloGerado = (problema != null && !problema.isBlank())
                    ? problema.substring(0, Math.min(60, problema.length()))
                    : "Ordem de Servico Migrada";
            bson.put("titulo", tituloGerado);
        }

        if (!bson.containsKey("prioridade") || bson.get("prioridade") == null) {
            bson.put("prioridade", PrioridadeOS.NORMAL.name());
        }

        if (!bson.containsKey("status") || bson.get("status") == null) {
            bson.put("status", StatusOrdemServico.ABERTA.name());
        }

        if (!bson.containsKey("categoria") || bson.getString("categoria") == null) {
            Document ativoDoc = bson.get("ativo", Document.class);
            String cat = ativoDoc != null ? ativoDoc.getString("categoria") : null;
            bson.put("categoria", cat != null && !cat.isBlank() ? cat.toUpperCase(Locale.ROOT) : "SERVICO_GERAL");
        }

        // Mantem a versao de origem para que migrarSeNecessario registre a auditoria na linhaDoTempo
        bson.put("versaoSchema", versaoOrigem);
        return bson;
    }

    /**
     * Aplica migracao automatica em memoria de {@link OrdemServicoDocumento} da versao 1 para a versao 2,
     * preenchendo valores padrao da v2 e registrando um evento de auditoria {@code MIGRACAO_SCHEMA}
     * em {@code linhaDoTempo}. Documentos ja na versao 2 permanecem intactos (operacao idempotente).
     *
     * @param documento instancia de {@link OrdemServicoDocumento} carregada
     * @return a propria instancia normalizada na versao 2
     */
    public OrdemServicoDocumento migrarSeNecessario(OrdemServicoDocumento documento) {
        if (documento == null) {
            return null;
        }
        if (documento.getVersaoSchema() >= VERSAO_ATUAL_V2) {
            normalizarColecoesETotais(documento);
            return documento;
        }

        int versaoAnterior = documento.getVersaoSchema() > 0 ? documento.getVersaoSchema() : VERSAO_LEGADA_V1;
        Instant agora = Instant.now();

        if (documento.getStatus() == null) {
            documento.setStatus(StatusOrdemServico.ABERTA);
        }
        if (documento.getPrioridade() == null) {
            documento.setPrioridade(PrioridadeOS.NORMAL);
        }
        if (documento.getValorEstimado() == null) {
            documento.setValorEstimado(BigDecimal.ZERO);
        }
        if (documento.getCategoria() == null || documento.getCategoria().isBlank()) {
            documento.setCategoria(derivarCategoria(documento));
        } else {
            documento.setCategoria(documento.getCategoria().trim().toUpperCase(Locale.ROOT));
        }
        if (documento.getAbertaEm() == null) {
            documento.setAbertaEm(agora);
        }
        if (documento.getAtualizadaEm() == null) {
            documento.setAtualizadaEm(agora);
        }
        if (documento.getLinhaDoTempo() == null) {
            documento.setLinhaDoTempo(new ArrayList<>());
        }
        if (documento.getLinhaDoTempo().isEmpty()) {
            documento.adicionarEventoLinhaTempo(new EventoLinhaTempo(
                    documento.getAbertaEm(),
                    "ABERTURA",
                    null,
                    documento.getStatus().name(),
                    "Registro inicial reconstruido a partir do documento legado v" + versaoAnterior + ".",
                    "MigradorSchemaOS"));
        }

        documento.adicionarEventoLinhaTempo(new EventoLinhaTempo(
                agora,
                "MIGRACAO_SCHEMA",
                null,
                documento.getStatus().name(),
                "Documento migrado automaticamente da versao " + versaoAnterior
                        + " para a versao " + VERSAO_ATUAL_V2 + " na leitura.",
                "MigradorSchemaOS"));

        documento.setVersaoSchema(VERSAO_ATUAL_V2);
        normalizarColecoesETotais(documento);
        return documento;
    }

    private void normalizarColecoesETotais(OrdemServicoDocumento documento) {
        if (documento.getLinhaDoTempo() == null) {
            documento.setLinhaDoTempo(new ArrayList<>());
        }
        if (documento.getItens() == null) {
            documento.setItens(new ArrayList<>());
        }
        if (documento.getHistoricoRevisoes() == null) {
            documento.setHistoricoRevisoes(new ArrayList<>());
        }
        if (documento.getValorTotalPecas() == null) {
            documento.setValorTotalPecas(BigDecimal.ZERO);
        }
        if (documento.getValorTotalServicos() == null) {
            documento.setValorTotalServicos(BigDecimal.ZERO);
        }
        if (documento.getValorTotalGeral() == null) {
            documento.setValorTotalGeral(BigDecimal.ZERO);
        }
    }

    private String derivarCategoria(OrdemServicoDocumento documento) {
        if (documento.getAtivo() != null
                && documento.getAtivo().getCategoria() != null
                && !documento.getAtivo().getCategoria().isBlank()) {
            return documento.getAtivo().getCategoria().trim().toUpperCase(Locale.ROOT);
        }
        if (documento.getFichaTecnica() != null && documento.getFichaTecnica().obterTipoFicha() != null) {
            return documento.getFichaTecnica().obterTipoFicha().trim().toUpperCase(Locale.ROOT);
        }
        return "SERVICO_GERAL";
    }
}
