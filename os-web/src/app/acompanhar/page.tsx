"use client";

import { FormEvent, useState } from "react";
import { useRouter } from "next/navigation";

export default function PaginaAcompanharOS() {
  const router = useRouter();
  const [protocolo, setProtocolo] = useState("");
  const [erro, setErro] = useState<string | null>(null);

  const aoConsultar = (evento: FormEvent) => {
    evento.preventDefault();
    const codigo = protocolo.trim().toUpperCase();
    if (!codigo) {
      setErro("Informe o numero de protocolo da sua ordem de servico.");
      return;
    }
    setErro(null);
    router.push(`/acompanhar/${encodeURIComponent(codigo)}`);
  };

  return (
    <div className="mx-auto max-w-xl py-4 sm:py-10">
      <div className="rounded-xl border border-slate-200 bg-white p-6 shadow-xs sm:p-8">
        <span className="inline-block rounded-full bg-sky-100 px-3 py-1 text-xs font-semibold text-sky-800">
          Portal Publico do Cliente
        </span>
        <h1 className="mt-3 text-2xl font-bold text-slate-900">
          Acompanhe sua Ordem de Servico
        </h1>
        <p className="mt-2 text-sm leading-relaxed text-slate-600">
          Digite o protocolo recebido no atendimento para consultar o andamento
          em tempo real, conferir pecas e servicos em BRL e aprovar ou solicitar
          revisao do orcamento diretamente pelo celular.
        </p>

        <form onSubmit={aoConsultar} className="mt-6 space-y-4">
          <div>
            <label
              htmlFor="protocolo-consulta"
              className="block text-xs font-semibold uppercase tracking-wide text-slate-700"
            >
              Codigo do Protocolo
            </label>
            <input
              id="protocolo-consulta"
              type="text"
              value={protocolo}
              onChange={(e) => setProtocolo(e.target.value)}
              placeholder="Ex.: OS-2026-0001"
              className="mt-1.5 w-full rounded-lg border border-slate-300 bg-white px-4 py-3 font-mono text-base uppercase text-slate-900 focus:border-sky-700 focus:outline-none"
            />
          </div>

          {erro && (
            <p role="alert" className="text-xs font-medium text-rose-700">
              {erro}
            </p>
          )}

          <button
            type="submit"
            className="w-full rounded-lg bg-sky-700 px-5 py-3 text-sm font-bold text-white transition-colors hover:bg-sky-800"
          >
            Consultar Protocolo
          </button>
        </form>

        <div className="mt-6 rounded-lg bg-slate-50 p-4 text-xs text-slate-600">
          <p className="font-semibold text-slate-800">
            Sincronizacao instantanea com a oficina
          </p>
          <p className="mt-1">
            Ao aprovar um orcamento ou solicitar revisao, sua decisao e gravada
            na linha do tempo e sincronizada automaticamente com o aplicativo da
            bancada via Redis.
          </p>
        </div>
      </div>
    </div>
  );
}
