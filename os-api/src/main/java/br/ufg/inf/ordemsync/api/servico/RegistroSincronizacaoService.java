package br.ufg.inf.ordemsync.api.servico;

import br.ufg.inf.ordemsync.api.dto.RegistroSincronizacaoRequisicao;
import br.ufg.inf.ordemsync.api.dto.RegistroSincronizacaoResposta;
import br.ufg.inf.ordemsync.api.modelo.RegistroSincronizacaoDocumento;
import br.ufg.inf.ordemsync.api.repositorio.RegistroSincronizacaoMongoRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Locale;

/**
 * Servico responsavel por registrar e consultar a telemetria de sincronizacao bidirecional
 * entre ORM e ODM na colecao {@code registros_sincronizacao}.
 */
@Service
public class RegistroSincronizacaoService {

    private final RegistroSincronizacaoMongoRepository repositorio;

    /**
     * Inicializa o servico com o repositorio MongoDB de telemetria.
     *
     * @param repositorio repositorio da colecao {@code registros_sincronizacao}
     */
    public RegistroSincronizacaoService(RegistroSincronizacaoMongoRepository repositorio) {
        this.repositorio = repositorio;
    }

    /**
     * Registra um novo evento de telemetria de sincronizacao enviado pelo {@code os-integrador}.
     *
     * @param requisicao dados validados do evento de sincronizacao
     * @return registro persistido com ID e carimbo de data/hora UTC
     */
    public RegistroSincronizacaoResposta registrar(RegistroSincronizacaoRequisicao requisicao) {
        RegistroSincronizacaoDocumento doc = new RegistroSincronizacaoDocumento(
                requisicao.entidade().trim().toUpperCase(Locale.ROOT),
                requisicao.direcao().trim().toUpperCase(Locale.ROOT),
                requisicao.idSql(),
                normalizarOpcional(requisicao.idMongo()),
                requisicao.operacao().trim().toUpperCase(Locale.ROOT),
                requisicao.status().trim().toUpperCase(Locale.ROOT),
                normalizarOpcional(requisicao.hashConteudo()),
                requisicao.latenciaMs(),
                normalizarOpcional(requisicao.canalRedis()),
                normalizarOpcional(requisicao.detalhes()),
                Instant.now());

        RegistroSincronizacaoDocumento salvo = repositorio.save(doc);
        return RegistroSincronizacaoResposta.deDocumento(salvo);
    }

    /**
     * Lista os registros mais recentes de telemetria com filtros opcionais por direcao e entidade.
     *
     * @param direcao  direcao opcional ({@code ORM_PARA_ODM} ou {@code ODM_PARA_ORM})
     * @param entidade entidade opcional (ex.: {@code ORDEM_SERVICO})
     * @return lista ordenada do evento mais recente para o mais antigo
     */
    public List<RegistroSincronizacaoResposta> listar(String direcao, String entidade) {
        List<RegistroSincronizacaoDocumento> documentos;
        boolean temDirecao = direcao != null && !direcao.isBlank();
        boolean temEntidade = entidade != null && !entidade.isBlank();

        if (temDirecao) {
            documentos = repositorio.findByDirecaoOrderByRegistradoEmDesc(
                    direcao.trim().toUpperCase(Locale.ROOT));
        } else if (temEntidade) {
            documentos = repositorio.findByEntidadeOrderByRegistradoEmDesc(
                    entidade.trim().toUpperCase(Locale.ROOT));
        } else {
            documentos = repositorio.findTop100ByOrderByRegistradoEmDesc();
        }

        return documentos.stream()
                .filter(d -> !temEntidade || entidade.trim().equalsIgnoreCase(d.getEntidade()))
                .filter(d -> !temDirecao || direcao.trim().equalsIgnoreCase(d.getDirecao()))
                .map(RegistroSincronizacaoResposta::deDocumento)
                .toList();
    }

    private String normalizarOpcional(String valor) {
        return valor == null ? "" : valor.trim();
    }
}
