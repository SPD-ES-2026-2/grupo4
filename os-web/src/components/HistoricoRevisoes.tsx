"use client";

import {
  formatarMoedaBrl,
  RevisaoOrcamento,
  StatusOrdemServico,
} from "@/lib/api";

interface HistoricoRevisoesProps {
  revisoes: RevisaoOrcamento[];
  carregando?: boolean;
}

const BADGE_STATUS: Record<StatusOrdemServico, string> = {
  ABERTA: "bg-sky-100 text-sky-800 border-sky-200",
  EM_DIAGNOSTICO: "bg-violet-100 text-violet-800 border-violet-200",
  AGUARDANDO_APROVACAO: "bg-amber-100 text-amber-800 border-amber-200",
  EM_EXECUCAO: "bg-cyan-100 text-cyan-800 border-cyan-200",
  CONCLUIDA: "bg-emerald-100 text-emerald-800 border-emerald-200",
  CANCELADA: "bg-rose-100 text-rose-800 border-rose-200",
};

const ROTULO_STATUS: Record<StatusOrdemServico, string> = {
  ABERTA: "Aberta",
  EM_DIAGNOSTICO: "Em Diagnostico",
  AGUARDANDO_APROVACAO: "Aguardando Aprovacao",
  EM_EXECUCAO: "Em Execucao",
  CONCLUIDA: "Concluida",
  CANCELADA: "Cancelada",
};

function formatarDataBr(iso?: string | null): string {
  if (!iso) {
    return "-";
  }
  const data = new Date(iso);
  if (Number.isNaN(data.getTime())) {
    return iso;
  }
  return new Intl.DateTimeFormat("pt-BR", {
    dateStyle: "short",
    timeStyle: "short",
  }).format(data);
}

/**
 * Componente visual que exibe a evolucao imutavel de revisoes de orcamento (v1 -> v2 -> v3...)
 * de uma ordem de servico com valores formatados em BRL, variacao entre versoes e snapshot de itens.
 */
export function HistoricoRevisoes({
  revisoes,
  carregando = false,
}: HistoricoRevisoesProps) {
  if (carregando) {
    return (
      <div className="rounded-lg border border-slate-200 bg-white p-6 text-center text-sm text-slate-500">
        Carregando historico de revisoes de orcamento...
      </div>
    );
  }

  if (!revisoes || revisoes.length === 0) {
    return (
      <div className="rounded-lg border border-dashed border-slate-300 bg-white p-6 text-center text-sm text-slate-500">
        Nenhuma revisao de orcamento registrada ate o momento.
      </div>
    );
  }

  const ordenadas = [...revisoes].sort((a, b) => a.versao - b.versao);

  return (
    <div className="space-y-4">
      <section className="rounded-lg border border-slate-200 bg-white p-4">
        <p className="text-xs font-semibold uppercase tracking-wide text-slate-500">
          Evolucao do Orcamento (Snapshots Imutaveis)
        </p>
        <div className="mt-3 flex flex-wrap items-center gap-2">
          {ordenadas.map((rev, idx) => {
            const totalAtual = Number(rev.valorTotalGeral) || 0;
            const anterior = idx > 0 ? ordenadas[idx - 1] : null;
            const delta =
              anterior !== null
                ? totalAtual - (Number(anterior.valorTotalGeral) || 0)
                : 0;

            return (
              <div key={rev.versao} className="flex items-center gap-2">
                {idx > 0 && (
                  <span
                    aria-hidden="true"
                    className="font-mono text-sm font-bold text-slate-400"
                  >
                    -&gt;
                  </span>
                )}
                <div className="rounded-md border border-slate-200 bg-slate-50 px-3 py-2">
                  <div className="flex items-center gap-1.5">
                    <span className="rounded bg-sky-700 px-1.5 py-0.5 font-mono text-[11px] font-bold text-white">
                      v{rev.versao}
                    </span>
                    <span className="font-mono text-xs font-bold text-slate-900">
                      {formatarMoedaBrl(totalAtual)}
                    </span>
                  </div>
                  {anterior !== null && delta !== 0 && (
                    <p
                      className={`mt-0.5 font-mono text-[11px] font-semibold ${
                        delta > 0 ? "text-amber-700" : "text-emerald-700"
                      }`}
                    >
                      {delta > 0 ? "+" : ""}
                      {formatarMoedaBrl(delta)}
                    </p>
                  )}
                </div>
              </div>
            );
          })}
        </div>
      </section>

      <div className="space-y-3">
        {[...ordenadas].reverse().map((rev) => {
          const indiceOriginal = ordenadas.findIndex(
            (r) => r.versao === rev.versao,
          );
          const revisaoAnterior =
            indiceOriginal > 0 ? ordenadas[indiceOriginal - 1] : null;
          const totalAtual = Number(rev.valorTotalGeral) || 0;
          const delta = revisaoAnterior
            ? totalAtual - (Number(revisaoAnterior.valorTotalGeral) || 0)
            : 0;

          return (
            <article
              key={rev.versao}
              className="rounded-lg border border-slate-200 bg-white p-4 shadow-xs"
            >
              <div className="flex flex-wrap items-center justify-between gap-2 border-b border-slate-100 pb-2.5">
                <div className="flex flex-wrap items-center gap-2">
                  <span className="rounded bg-slate-900 px-2 py-0.5 font-mono text-xs font-bold text-white">
                    v{rev.versao}
                  </span>
                  {rev.statusNoMomento && (
                    <span
                      className={`rounded-full border px-2 py-0.5 text-[11px] font-semibold ${
                        BADGE_STATUS[rev.statusNoMomento] ??
                        "bg-slate-100 text-slate-700"
                      }`}
                    >
                      {ROTULO_STATUS[rev.statusNoMomento] ??
                        rev.statusNoMomento}
                    </span>
                  )}
                  <span className="rounded bg-slate-100 px-2 py-0.5 font-mono text-[11px] text-slate-700">
                    {rev.motivo}
                  </span>
                  {revisaoAnterior && delta !== 0 && (
                    <span
                      className={`rounded px-2 py-0.5 font-mono text-[11px] font-semibold ${
                        delta > 0
                          ? "bg-amber-50 text-amber-800"
                          : "bg-emerald-50 text-emerald-800"
                      }`}
                    >
                      v{revisaoAnterior.versao} -&gt; v{rev.versao}:{" "}
                      {delta > 0 ? "+" : ""}
                      {formatarMoedaBrl(delta)}
                    </span>
                  )}
                </div>

                <div className="text-right text-xs text-slate-500">
                  <span className="font-mono">
                    {formatarDataBr(rev.registradaEm)}
                  </span>
                  <span className="ml-2">por {rev.autor || "Sistema"}</span>
                </div>
              </div>

              <div className="mt-3 grid grid-cols-1 gap-2 sm:grid-cols-3">
                <div className="rounded bg-slate-50 px-3 py-2">
                  <p className="text-[11px] text-slate-500">Total de Pecas</p>
                  <p className="font-mono text-sm font-semibold text-slate-800">
                    {formatarMoedaBrl(Number(rev.valorTotalPecas) || 0)}
                  </p>
                </div>
                <div className="rounded bg-slate-50 px-3 py-2">
                  <p className="text-[11px] text-slate-500">
                    Total de Servicos
                  </p>
                  <p className="font-mono text-sm font-semibold text-slate-800">
                    {formatarMoedaBrl(Number(rev.valorTotalServicos) || 0)}
                  </p>
                </div>
                <div className="rounded bg-sky-50 px-3 py-2">
                  <p className="text-[11px] text-sky-700">Total Geral</p>
                  <p className="font-mono text-sm font-bold text-sky-900">
                    {formatarMoedaBrl(totalAtual)}
                  </p>
                </div>
              </div>

              {rev.itensSnapshot && rev.itensSnapshot.length > 0 && (
                <div className="mt-3 overflow-x-auto">
                  <table className="w-full text-left text-xs">
                    <thead>
                      <tr className="border-b border-slate-200 text-slate-500">
                        <th className="py-1.5 pr-2">Codigo</th>
                        <th className="py-1.5 pr-2">Item</th>
                        <th className="py-1.5 pr-2">Tipo</th>
                        <th className="py-1.5 pr-2 text-right">Qtd</th>
                        <th className="py-1.5 pr-2 text-right">Unitario</th>
                        <th className="py-1.5 pr-2 text-right">Desconto</th>
                        <th className="py-1.5 text-right">Subtotal</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-slate-100">
                      {rev.itensSnapshot.map((item, idx) => (
                        <tr key={`${item.codigo ?? item.nome}-${idx}`}>
                          <td className="py-1.5 pr-2 font-mono text-slate-600">
                            {item.codigo || "-"}
                          </td>
                          <td className="py-1.5 pr-2 font-medium text-slate-800">
                            {item.nome}
                          </td>
                          <td className="py-1.5 pr-2 text-slate-600">
                            {item.tipo === "PECA" ? "Peca" : "Servico"}
                          </td>
                          <td className="py-1.5 pr-2 text-right font-mono text-slate-700">
                            {item.quantidade}
                          </td>
                          <td className="py-1.5 pr-2 text-right font-mono text-slate-700">
                            {formatarMoedaBrl(Number(item.valorUnitario) || 0)}
                          </td>
                          <td className="py-1.5 pr-2 text-right font-mono text-slate-700">
                            {formatarMoedaBrl(Number(item.desconto) || 0)}
                          </td>
                          <td className="py-1.5 text-right font-mono font-semibold text-slate-900">
                            {formatarMoedaBrl(Number(item.subtotal) || 0)}
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </article>
          );
        })}
      </div>
    </div>
  );
}
