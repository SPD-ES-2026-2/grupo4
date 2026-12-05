package br.ufg.inf.ordemsync.api.dto;

import br.ufg.inf.ordemsync.api.modelo.AtivoResumo;
import br.ufg.inf.ordemsync.api.modelo.ClienteResumo;
import br.ufg.inf.ordemsync.api.modelo.FichaTecnicaBase;
import br.ufg.inf.ordemsync.api.modelo.ItemOrdemEmbutido;
import br.ufg.inf.ordemsync.api.modelo.LaudoTecnicoEmbutido;
import br.ufg.inf.ordemsync.api.modelo.PrioridadeOS;
import br.ufg.inf.ordemsync.api.modelo.StatusOrdemServico;
import br.ufg.inf.ordemsync.api.modelo.TecnicoResumo;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

/**
 * Payload de entrada validado para criacao ou atualizacao de uma ordem de servico via REST (JSON ou XML).
 *
 * @param idSql            identificador correlacionado no SQLite quando originado do desktop
 * @param protocolo        codigo de protocolo opcional (gerado automaticamente como {@code OS-2026-NNNN} se omitido)
 * @param clienteId        identificador do cliente no MongoDB para montagem da Extended Reference
 * @param ativoId          identificador do ativo no MongoDB para montagem da Extended Reference
 * @param tecnicoId        identificador opcional do tecnico no MongoDB
 * @param cliente          resumo do cliente opcional (usado quando sincronizado sem busca previa ou complemento)
 * @param ativo            resumo do ativo opcional
 * @param tecnico          resumo do tecnico opcional
 * @param categoria        codigo opcional da categoria/template (derivado do ativo quando omitido)
 * @param status           status inicial ou atualizado da ordem
 * @param prioridade       prioridade de atendimento (padrao {@code NORMAL})
 * @param titulo           titulo resumido da ordem de servico
 * @param problemaRelatado descricao do defeito ou solicitacao
 * @param observacoes      observacoes complementares
 * @param valorEstimado    valor estimado inicial em reais
 * @param fichaTecnica     ficha tecnica polimorfica opcional
 * @param laudoTecnico     laudo tecnico 1:1 embutido opcional
 * @param itens            lista opcional de itens N:M (pecas e servicos) do orcamento
 */
public record OrdemServicoRequisicao(
        Integer idSql,
        @Size(max = 32, message = "O protocolo deve ter no maximo 32 caracteres.")
        String protocolo,
        String clienteId,
        String ativoId,
        String tecnicoId,
        ClienteResumo cliente,
        AtivoResumo ativo,
        TecnicoResumo tecnico,
        @Size(max = 60, message = "A categoria deve ter no maximo 60 caracteres.")
        String categoria,
        StatusOrdemServico status,
        PrioridadeOS prioridade,
        @NotBlank(message = "O titulo da ordem de servico e obrigatorio.")
        @Size(max = 160, message = "O titulo deve ter no maximo 160 caracteres.")
        String titulo,
        @NotBlank(message = "A descricao do problema relatado e obrigatoria.")
        @Size(max = 2000, message = "O problema relatado deve ter no maximo 2000 caracteres.")
        String problemaRelatado,
        @Size(max = 1000, message = "As observacoes devem ter no maximo 1000 caracteres.")
        String observacoes,
        @DecimalMin(value = "0.0", message = "O valor estimado nao pode ser negativo.")
        BigDecimal valorEstimado,
        @Valid
        FichaTecnicaBase fichaTecnica,
        @Valid
        LaudoTecnicoEmbutido laudoTecnico,
        List<@Valid ItemOrdemEmbutido> itens) {

    /**
     * Construtor de conveniencia sem a lista inicial de itens N:M.
     *
     * @param idSql            identificador SQLite
     * @param protocolo        codigo de protocolo
     * @param clienteId        ID do cliente
     * @param ativoId          ID do ativo
     * @param tecnicoId        ID do tecnico
     * @param cliente          resumo do cliente
     * @param ativo            resumo do ativo
     * @param tecnico          resumo do tecnico
     * @param categoria        categoria da OS
     * @param status           status da OS
     * @param prioridade       prioridade da OS
     * @param titulo           titulo da OS
     * @param problemaRelatado problema relatado
     * @param observacoes      observacoes
     * @param valorEstimado    valor estimado
     * @param fichaTecnica     ficha tecnica
     * @param laudoTecnico     laudo tecnico
     */
    public OrdemServicoRequisicao(
            Integer idSql,
            String protocolo,
            String clienteId,
            String ativoId,
            String tecnicoId,
            ClienteResumo cliente,
            AtivoResumo ativo,
            TecnicoResumo tecnico,
            String categoria,
            StatusOrdemServico status,
            PrioridadeOS prioridade,
            String titulo,
            String problemaRelatado,
            String observacoes,
            BigDecimal valorEstimado,
            FichaTecnicaBase fichaTecnica,
            LaudoTecnicoEmbutido laudoTecnico) {
        this(idSql, protocolo, clienteId, ativoId, tecnicoId, cliente, ativo, tecnico,
                categoria, status, prioridade, titulo, problemaRelatado, observacoes,
                valorEstimado, fichaTecnica, laudoTecnico, null);
    }
}
