"use client";

import { useCallback, useEffect, useMemo, useState } from "react";
import {
  ErroApi,
  listarRegistrosSincronizacao,
  RegistroSincronizacao,
} from "@/lib/api";

function formatarHorario(iso?: string | null): string {
  if (!iso) {
    return "-";
  }
  const data = new Date(iso);
  if (Number.isNaN(data.getTime())) {
    return iso;
  }
  return new Intl.DateTimeFormat("pt-BR", {
    dateStyle: "short",
    timeStyle: "medium",
  }).format(data);
}

function resumirHash(hash?: string | null): string {
  if (!hash) {
    return "-";
  }
  return hash.length > 16 ? `${hash.slice(0, 16)}...` : hash;
}

function resumirIdMongo(idMongo?: string | null): string {
  if (!idMongo) {
    return "-";
  }
  return idMongo.length > 12
    ? `${idMongo.slice(0, 6)}...${idMongo.slice(-6)}`
    : idMongo;
}

/**
 * Monitor ao vivo de telemetria da sincronizacao bidirecional ORM <-> ODM,
 * consultando GET /api/v1/sincronizacoes com atualizacao periodica automatica.
 */
export function MonitorSincronizacao() {
  const [registros, setRegistros] = useState<RegistroSincronizacao[]>([]);
  const [filtroDirecao, setFiltroDirecao] = useState("");
  const [filtroEntidade, setFiltroEntidade] = useState("");
  const [autoAtualizar, setAutoAtualizar] = useState(true);
  const [carregando, setCarregando] = useState(true);
  const [erro, setErro] = useState<string | null>(null);
  const [ultimaAtualizacao, setUltimaAtualizacao] = useState<string | null>(
    null,
  );

  const carregar = useCallback(async () => {
    try {
      const dados = await listarRegistrosSincronizacao({
        direcao: filtroDirecao || undefined,
        entidade: filtroEntidade || undefined,
      });
      setRegistros(dados);
      setErro(null);
      setUltimaAtualizacao(new Date().toISOString());
    } catch (e) {
      setErro(
        e instanceof ErroApi
          ? e.message
          : "Falha ao carregar telemetria de sincronizacao.",
      );
    } finally {
      setCarregando(false);
    }
  }, [filtroDirecao, filtroEntidade]);

  useEffect(() => {
    let ativo = true;
    listarRegistrosSincronizacao({
      direcao: filtroDirecao || undefined,
      entidade: filtroEntidade || undefined,
    })
      .then((dados) => {
        if (!ativo) {
          return;
        }
        setRegistros(dados);
        setErro(null);
        setUltimaAtualizacao(new Date().toISOString());
      })
      .catch((e: unknown) => {
        if (!ativo) {
          return;
        }
        setErro(
          e instanceof ErroApi
            ? e.message
            : "Falha ao carregar telemetria de sincronizacao.",
        );
      })
      .finally(() => {
        if (ativo) {
          setCarregando(false);
        }
      });

    return () => {
      ativo = false;
    };
  }, [filtroDirecao, filtroEntidade]);

  useEffect(() => {
    if (!autoAtualizar) {
      return;
    }
    const timer = setInterval(() => {
      void carregar();
    }, 5000);
    return () => clearInterval(timer);
  }, [autoAtualizar, carregar]);

  const indicadores = useMemo(() => {
    const total = registros.length;
    let ormParaOdm = 0;
    let odmParaOrm = 0;
    let bloqueiosAntiLoop = 0;
    let somaLatencia = 0;

    for (const reg of registros) {
      if (reg.direcao === "ORM_PARA_ODM") {
        ormParaOdm += 1;
      } else if (reg.direcao === "ODM_PARA_ORM") {
        odmParaOrm += 1;
      }
      if (reg.status === "BLOQUEADO_ANTILOOP") {
        bloqueiosAntiLoop += 1;
      }
      somaLatencia += reg.latenciaMs ?? 0;
    }

    const latenciaMediaMs = total > 0 ? Math.round(somaLatencia / total) : 0;
    return {
      total,
      ormParaOdm,
      odmParaOrm,
      bloqueiosAntiLoop,
      latenciaMediaMs,
    };
  }, [registros]);

  return (
    <div className="space-y-5">
      <header className="flex flex-col gap-4 rounded-lg border border-slate-200 bg-white p-5 shadow-xs lg:flex-row lg:items-center lg:justify-between">
        <div>
          <div className="flex items-center gap-2">
            <h1 className="text-2xl font-bold text-slate-900">
              Monitor de Sincronizacao ORM &lt;-&gt; ODM
            </h1>
            <span
              className={`rounded-full px-2.5 py-0.5 text-xs font-semibold ${
                autoAtualizar
                  ? "bg-emerald-100 text-emerald-800"
                  : "bg-slate-100 text-slate-600"
              }`}
            >
              {autoAtualizar ? "Ao vivo (5s)" : "Pausado"}
            </span>
          </div>
          <p className="mt-1 text-sm text-slate-600">
            Telemetria em tempo real dos canais Redis Pub/Sub exibindo
            correlacao idSql/idMongo, direcao ORM &lt;-&gt; ODM, hash anti-loop
            SHA-256 e latencia em milissegundos.
          </p>
          {ultimaAtualizacao && (
            <p className="mt-1 text-xs text-slate-400">
              Ultima leitura: {formatarHorario(ultimaAtualizacao)}
            </p>
          )}
        </div>

        <div className="flex flex-wrap items-center gap-2.5">
          <select
            value={filtroDirecao}
            onChange={(e) => setFiltroDirecao(e.target.value)}
            aria-label="Filtrar por direcao"
            className="rounded-md border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 focus:border-sky-700 focus:outline-none"
          >
            <option value="">Todas as direcoes</option>
            <option value="ORM_PARA_ODM">ORM -&gt; ODM (Desktop -&gt; Web)</option>
            <option value="ODM_PARA_ORM">ODM -&gt; ORM (Web -&gt; Desktop)</option>
          </select>

          <select
            value={filtroEntidade}
            onChange={(e) => setFiltroEntidade(e.target.value)}
            aria-label="Filtrar por entidade"
            className="rounded-md border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 focus:border-sky-700 focus:outline-none"
          >
            <option value="">Todas as entidades</option>
            <option value="ORDEM_SERVICO">ORDEM_SERVICO</option>
            <option value="CLIENTE">CLIENTE</option>
            <option value="ATIVO">ATIVO</option>
            <option value="TECNICO">TECNICO</option>
            <option value="CATALOGO">CATALOGO</option>
          </select>

          <button
            type="button"
            onClick={() => setAutoAtualizar((ativo) => !ativo)}
            className="rounded-md border border-slate-300 bg-white px-3.5 py-2 text-sm font-medium text-slate-700 hover:bg-slate-100"
          >
            {autoAtualizar ? "Pausar" : "Retomar Ao Vivo"}
          </button>

          <button
            type="button"
            onClick={() => void carregar()}
            className="rounded-md bg-sky-700 px-4 py-2 text-sm font-semibold text-white transition-colors hover:bg-sky-800"
          >
            Atualizar
          </button>
        </div>
      </header>

      <section className="grid grid-cols-2 gap-3 lg:grid-cols-5">
        <div className="rounded-lg border border-slate-200 bg-white p-4">
          <p className="text-xs font-medium text-slate-500">Eventos Listados</p>
          <p className="mt-1 font-mono text-2xl font-bold text-slate-900">
            {indicadores.total}
          </p>
        </div>
        <div className="rounded-lg border border-slate-200 bg-white p-4">
          <p className="text-xs font-medium text-slate-500">ORM -&gt; ODM</p>
          <p className="mt-1 font-mono text-2xl font-bold text-sky-700">
            {indicadores.ormParaOdm}
          </p>
        </div>
        <div className="rounded-lg border border-slate-200 bg-white p-4">
          <p className="text-xs font-medium text-slate-500">ODM -&gt; ORM</p>
          <p className="mt-1 font-mono text-2xl font-bold text-violet-700">
            {indicadores.odmParaOrm}
          </p>
        </div>
        <div className="rounded-lg border border-slate-200 bg-white p-4">
          <p className="text-xs font-medium text-slate-500">Latencia Media</p>
          <p className="mt-1 font-mono text-2xl font-bold text-emerald-700">
            {indicadores.latenciaMediaMs} ms
          </p>
        </div>
        <div className="rounded-lg border border-slate-200 bg-white p-4">
          <p className="text-xs font-medium text-slate-500">
            Bloqueios Anti-Loop
          </p>
          <p className="mt-1 font-mono text-2xl font-bold text-amber-700">
            {indicadores.bloqueiosAntiLoop}
          </p>
        </div>
      </section>

      {erro && (
        <div
          role="alert"
          className="rounded-lg border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-800"
        >
          {erro}
        </div>
      )}

      <section className="rounded-lg border border-slate-200 bg-white shadow-xs overflow-hidden">
        <div className="overflow-x-auto">
          <table className="min-w-full divide-y divide-slate-200 text-xs">
            <thead className="bg-slate-50 text-left text-slate-600">
              <tr>
                <th className="px-4 py-3 font-semibold">Horario</th>
                <th className="px-4 py-3 font-semibold">Entidade</th>
                <th className="px-4 py-3 font-semibold">Direcao</th>
                <th className="px-4 py-3 font-semibold">idSql</th>
                <th className="px-4 py-3 font-semibold">idMongo</th>
                <th className="px-4 py-3 font-semibold">Status</th>
                <th className="px-4 py-3 font-semibold">Hash Anti-Loop (SHA-256)</th>
                <th className="px-4 py-3 text-right font-semibold">Latencia</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 bg-white">
              {carregando ? (
                <tr>
                  <td
                    colSpan={8}
                    className="px-4 py-8 text-center text-slate-500"
                  >
                    Carregando telemetria de sincronizacao...
                  </td>
                </tr>
              ) : registros.length === 0 ? (
                <tr>
                  <td
                    colSpan={8}
                    className="px-4 py-8 text-center text-slate-500"
                  >
                    Nenhum evento de sincronizacao registrado ate o momento.
                    Inicie o os-integrador ou realize uma aprovacao no portal do
                    cliente.
                  </td>
                </tr>
              ) : (
                registros.map((reg) => {
                  const ehReverso = reg.direcao === "ODM_PARA_ORM";
                  const classeStatus =
                    reg.status === "SUCESSO"
                      ? "bg-emerald-100 text-emerald-800"
                      : reg.status === "BLOQUEADO_ANTILOOP"
                        ? "bg-amber-100 text-amber-800"
                        : "bg-rose-100 text-rose-800";

                  return (
                    <tr key={reg.id} className="hover:bg-slate-50/70">
                      <td className="whitespace-nowrap px-4 py-3 text-slate-600">
                        {formatarHorario(reg.registradoEm)}
                      </td>
                      <td className="whitespace-nowrap px-4 py-3">
                        <p className="font-semibold text-slate-900">
                          {reg.entidade}
                        </p>
                        <p className="text-[10px] text-slate-500">
                          {reg.operacao}
                        </p>
                      </td>
                      <td className="whitespace-nowrap px-4 py-3">
                        <span
                          className={`inline-flex rounded-full px-2.5 py-0.5 font-mono text-[11px] font-semibold ${
                            ehReverso
                              ? "bg-violet-100 text-violet-800"
                              : "bg-sky-100 text-sky-800"
                          }`}
                        >
                          {ehReverso ? "ODM -> ORM" : "ORM -> ODM"}
                        </span>
                      </td>
                      <td className="whitespace-nowrap px-4 py-3 font-mono font-semibold text-slate-800">
                        {reg.idSql !== null && reg.idSql !== undefined
                          ? `#${reg.idSql}`
                          : "-"}
                      </td>
                      <td
                        className="whitespace-nowrap px-4 py-3 font-mono text-slate-700"
                        title={reg.idMongo ?? ""}
                      >
                        {resumirIdMongo(reg.idMongo)}
                      </td>
                      <td className="whitespace-nowrap px-4 py-3">
                        <span
                          className={`inline-flex rounded-full px-2 py-0.5 text-[10px] font-semibold ${classeStatus}`}
                        >
                          {reg.status}
                        </span>
                        {reg.detalhes && (
                          <p
                            className="mt-0.5 max-w-xs truncate text-[10px] text-slate-500"
                            title={reg.detalhes}
                          >
                            {reg.detalhes}
                          </p>
                        )}
                      </td>
                      <td
                        className="whitespace-nowrap px-4 py-3 font-mono text-[11px] text-slate-600"
                        title={reg.hashConteudo}
                      >
                        {resumirHash(reg.hashConteudo)}
                      </td>
                      <td className="whitespace-nowrap px-4 py-3 text-right font-mono font-bold text-slate-900">
                        {reg.latenciaMs} ms
                      </td>
                    </tr>
                  );
                })
              )}
            </tbody>
          </table>
        </div>
      </section>
    </div>
  );
}
