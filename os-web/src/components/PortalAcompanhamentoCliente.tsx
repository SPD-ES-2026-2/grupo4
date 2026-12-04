"use client";

import Link from "next/link";
import { FormEvent, useCallback, useEffect, useState } from "react";
import {
  buscarOrdemServicoPorProtocolo,
  ErroApi,
  FichaTecnica,
  formatarMoedaBrl,
  OrdemServico,
  registrarAprovacaoClienteOS,
} from "@/lib/api";
import { BadgeStatusOS } from "@/components/BadgeStatusOS";
import { HistoricoRevisoes } from "@/components/HistoricoRevisoes";

interface PropriedadesPortalCliente {
  protocoloInicial: string;
}

function formatarDataHoraBr(iso?: string | null): string {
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

function extrairParesFichaTecnica(
  ficha: FichaTecnica | null,
): Array<{ rotulo: string; valor: string }> {
  if (!ficha) {
    return [];
  }
  const pares: Array<{ rotulo: string; valor: string }> = [];
  if (ficha.tipoFicha === "ELETRONICO") {
    if (ficha.numeroSerie)
      pares.push({ rotulo: "Numero de Serie", valor: ficha.numeroSerie });
    if (ficha.processador)
      pares.push({ rotulo: "Processador", valor: ficha.processador });
    if (ficha.memoriaRam)
      pares.push({ rotulo: "Memoria RAM", valor: ficha.memoriaRam });
    if (ficha.armazenamento)
      pares.push({ rotulo: "Armazenamento", valor: ficha.armazenamento });
    if (ficha.sistemaOperacional)
      pares.push({
        rotulo: "Sistema Operacional",
        valor: ficha.sistemaOperacional,
      });
    if (ficha.voltagem)
      pares.push({ rotulo: "Voltagem", valor: ficha.voltagem });
    if (ficha.acessoriosEntregues)
      pares.push({
        rotulo: "Acessorios Entregues",
        valor: ficha.acessoriosEntregues,
      });
  } else if (ficha.tipoFicha === "VEICULO") {
    if (ficha.placa) pares.push({ rotulo: "Placa", valor: ficha.placa });
    if (ficha.chassi) pares.push({ rotulo: "Chassi", valor: ficha.chassi });
    if (ficha.anoFabricacao)
      pares.push({
        rotulo: "Ano de Fabricacao",
        valor: String(ficha.anoFabricacao),
      });
    if (ficha.quilometragem !== null && ficha.quilometragem !== undefined)
      pares.push({
        rotulo: "Quilometragem",
        valor: `${ficha.quilometragem} km`,
      });
    if (ficha.combustivel)
      pares.push({ rotulo: "Combustivel", valor: ficha.combustivel });
    if (ficha.cor) pares.push({ rotulo: "Cor", valor: ficha.cor });
  } else if (ficha.tipoFicha === "PREDIAL_CLIMATIZACAO") {
    if (ficha.capacidadeBtu)
      pares.push({
        rotulo: "Capacidade Termica",
        valor: `${ficha.capacidadeBtu} BTU/h`,
      });
    if (ficha.tensaoEletrica)
      pares.push({ rotulo: "Tensao Eletrica", valor: ficha.tensaoEletrica });
    if (ficha.tipoGasRefrigerante)
      pares.push({
        rotulo: "Gas Refrigerante",
        valor: ficha.tipoGasRefrigerante,
      });
    if (ficha.localInstalacao)
      pares.push({ rotulo: "Local de Instalacao", valor: ficha.localInstalacao });
    if (ficha.ambiente)
      pares.push({ rotulo: "Ambiente", valor: ficha.ambiente });
    if (ficha.pressaoTrabalho)
      pares.push({ rotulo: "Pressao de Trabalho", valor: ficha.pressaoTrabalho });
  } else if (ficha.tipoFicha === "SERVICO_GERAL") {
    for (const attr of ficha.atributos ?? []) {
      const unidade = attr.unidade ? ` ${attr.unidade}` : "";
      pares.push({
        rotulo: attr.chave,
        valor: `${attr.valor}${unidade}`,
      });
    }
  }
  if (ficha.observacoesTecnicas) {
    pares.push({
      rotulo: "Observacoes Tecnicas",
      valor: ficha.observacoesTecnicas,
    });
  }
  return pares;
}

/**
 * Portal publico mobile-first de acompanhamento de ordem de servico por protocolo,
 * permitindo ao cliente visualizar linha do tempo, ficha tecnica, itens e revisoes
 * em BRL, alem de aprovar o orcamento ou solicitar revisao.
 */
export function PortalAcompanhamentoCliente({
  protocoloInicial,
}: PropriedadesPortalCliente) {
  const [ordem, setOrdem] = useState<OrdemServico | null>(null);
  const [carregando, setCarregando] = useState(true);
  const [erro, setErro] = useState<string | null>(null);
  const [sucesso, setSucesso] = useState<string | null>(null);

  const [nomeCliente, setNomeCliente] = useState("");
  const [comentario, setComentario] = useState("");
  const [enviandoDecisao, setEnviandoDecisao] = useState(false);

  const carregarOrdem = useCallback(async () => {
    setCarregando(true);
    setErro(null);
    try {
      const resultado = await buscarOrdemServicoPorProtocolo(protocoloInicial);
      setOrdem(resultado);
      if (resultado.cliente?.nome) {
        setNomeCliente((atual) => atual || resultado.cliente?.nome || "");
      }
    } catch (e) {
      setOrdem(null);
      setErro(
        e instanceof ErroApi
          ? e.message
          : "Nao foi possivel localizar a ordem de servico informada.",
      );
    } finally {
      setCarregando(false);
    }
  }, [protocoloInicial]);

  useEffect(() => {
    let ativo = true;
    buscarOrdemServicoPorProtocolo(protocoloInicial)
      .then((resultado) => {
        if (!ativo) {
          return;
        }
        setOrdem(resultado);
        setErro(null);
        if (resultado.cliente?.nome) {
          setNomeCliente((atual) => atual || resultado.cliente?.nome || "");
        }
      })
      .catch((e: unknown) => {
        if (!ativo) {
          return;
        }
        setOrdem(null);
        setErro(
          e instanceof ErroApi
            ? e.message
            : "Nao foi possivel localizar a ordem de servico informada.",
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
  }, [protocoloInicial]);

  const enviarDecisao = async (aprovado: boolean, evento?: FormEvent) => {
    if (evento) {
      evento.preventDefault();
    }
    if (!ordem) {
      return;
    }
    setEnviandoDecisao(true);
    setErro(null);
    setSucesso(null);
    try {
      const atualizada = await registrarAprovacaoClienteOS(ordem.id, {
        aprovado,
        comentario: comentario.trim() || undefined,
        nomeCliente: nomeCliente.trim() || undefined,
      });
      setOrdem(atualizada);
      setComentario("");
      setSucesso(
        aprovado
          ? "Orcamento aprovado com sucesso! A oficina ja foi notificada para iniciar a execucao."
          : "Solicitacao de revisao enviada com sucesso! A equipe tecnica revisara o orcamento.",
      );
    } catch (e) {
      setErro(
        e instanceof ErroApi
          ? e.message
          : "Falha ao registrar sua decisao. Tente novamente.",
      );
    } finally {
      setEnviandoDecisao(false);
    }
  };

  if (carregando) {
    return (
      <div className="mx-auto max-w-3xl rounded-xl border border-slate-200 bg-white p-6 text-center shadow-xs">
        <p className="text-sm font-medium text-slate-600">
          Carregando detalhes do protocolo{" "}
          <span className="font-mono font-bold text-slate-900">
            {protocoloInicial}
          </span>
          ...
        </p>
      </div>
    );
  }

  if (!ordem) {
    return (
      <div className="mx-auto max-w-2xl space-y-4 rounded-xl border border-rose-200 bg-white p-6 shadow-xs">
        <h1 className="text-lg font-bold text-slate-900">
          Ordem de servico nao encontrada
        </h1>
        <p className="text-sm text-rose-700">
          {erro ??
            `Nenhum atendimento localizado para o protocolo ${protocoloInicial}.`}
        </p>
        <div className="flex flex-wrap gap-3">
          <Link
            href="/acompanhar"
            className="rounded-md bg-sky-700 px-4 py-2 text-sm font-semibold text-white hover:bg-sky-800"
          >
            Consultar outro protocolo
          </Link>
          <button
            type="button"
            onClick={() => void carregarOrdem()}
            className="rounded-md border border-slate-300 bg-white px-4 py-2 text-sm font-medium text-slate-700 hover:bg-slate-100"
          >
            Tentar novamente
          </button>
        </div>
      </div>
    );
  }

  const valorOrcamentoExibido =
    ordem.valorTotalGeral > 0 ? ordem.valorTotalGeral : ordem.valorEstimado;
  const paresFicha = extrairParesFichaTecnica(ordem.fichaTecnica);
  const podeDecidir = ordem.status === "AGUARDANDO_APROVACAO";

  return (
    <div className="mx-auto max-w-3xl space-y-5 pb-10">
      <div className="flex items-center justify-between gap-2">
        <Link
          href="/acompanhar"
          className="text-xs font-semibold text-sky-700 hover:underline"
        >
          &larr; Consultar outro protocolo
        </Link>
        <button
          type="button"
          onClick={() => void carregarOrdem()}
          className="rounded-md border border-slate-300 bg-white px-3 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-100"
        >
          Atualizar status
        </button>
      </div>

      {/* Cabecalho principal mobile-first */}
      <header className="rounded-xl border border-slate-200 bg-white p-5 shadow-xs">
        <div className="flex flex-wrap items-start justify-between gap-3">
          <div>
            <p className="font-mono text-xs font-semibold tracking-wider text-sky-700">
              {ordem.protocolo}
            </p>
            <h1 className="mt-1 text-xl font-bold text-slate-900 sm:text-2xl">
              {ordem.titulo}
            </h1>
            <p className="mt-1 text-xs text-slate-500">
              Aberta em {formatarDataHoraBr(ordem.abertaEm)} | Atualizada em{" "}
              {formatarDataHoraBr(ordem.atualizadaEm)}
            </p>
          </div>
          <BadgeStatusOS status={ordem.status} className="text-xs px-3 py-1" />
        </div>

        <p className="mt-4 rounded-lg bg-slate-50 p-3 text-sm text-slate-700">
          <span className="font-semibold text-slate-900">
            Problema relatado:{" "}
          </span>
          {ordem.problemaRelatado}
        </p>

        <div className="mt-4 grid grid-cols-1 gap-3 border-t border-slate-100 pt-4 text-xs sm:grid-cols-3">
          <div>
            <p className="font-semibold text-slate-500">Cliente</p>
            <p className="mt-0.5 font-medium text-slate-900">
              {ordem.cliente?.nome ?? "-"}
            </p>
          </div>
          <div>
            <p className="font-semibold text-slate-500">Equipamento / Ativo</p>
            <p className="mt-0.5 font-medium text-slate-900">
              {ordem.ativo
                ? `${ordem.ativo.marca ?? ""} ${ordem.ativo.modelo ?? ""}`.trim()
                : "-"}
            </p>
            {ordem.ativo?.identificadorUnico && (
              <p className="font-mono text-[11px] text-slate-500">
                {ordem.ativo.identificadorUnico}
              </p>
            )}
          </div>
          <div>
            <p className="font-semibold text-slate-500">Tecnico Responsavel</p>
            <p className="mt-0.5 font-medium text-slate-900">
              {ordem.tecnico?.nome ?? "Em triagem tecnica"}
            </p>
          </div>
        </div>
      </header>

      {erro && (
        <div
          role="alert"
          className="rounded-lg border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-800"
        >
          {erro}
        </div>
      )}

      {sucesso && (
        <div
          role="status"
          className="rounded-lg border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm font-medium text-emerald-800"
        >
          {sucesso}
        </div>
      )}

      {/* Acao de aprovacao ou pedido de revisao */}
      {podeDecidir && (
        <section
          aria-label="Decisao sobre o orcamento"
          className="rounded-xl border-2 border-amber-300 bg-amber-50/70 p-5 shadow-xs"
        >
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div>
              <h2 className="text-base font-bold text-slate-900">
                Orcamento aguardando sua aprovacao
              </h2>
              <p className="mt-0.5 text-xs text-slate-700">
                Revise os itens abaixo e confirme se autoriza o inicio da
                execucao ou se deseja ajustes no orcamento.
              </p>
            </div>
            <div className="rounded-lg bg-white px-4 py-2 text-right shadow-2xs border border-amber-200">
              <p className="text-[11px] font-semibold uppercase tracking-wide text-slate-500">
                Total do Orcamento
              </p>
              <p className="font-mono text-xl font-bold text-slate-900">
                {formatarMoedaBrl(valorOrcamentoExibido)}
              </p>
            </div>
          </div>

          <form
            onSubmit={(e) => void enviarDecisao(true, e)}
            className="mt-4 space-y-3"
          >
            <div>
              <label
                htmlFor="nome-cliente-decisao"
                className="block text-xs font-semibold text-slate-700"
              >
                Seu nome
              </label>
              <input
                id="nome-cliente-decisao"
                type="text"
                value={nomeCliente}
                onChange={(e) => setNomeCliente(e.target.value)}
                placeholder="Nome de quem aprova ou solicita revisao"
                className="mt-1 w-full rounded-md border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 focus:border-sky-700 focus:outline-none"
              />
            </div>

            <div>
              <label
                htmlFor="comentario-cliente-decisao"
                className="block text-xs font-semibold text-slate-700"
              >
                Comentario ou observacao para a oficina (opcional)
              </label>
              <textarea
                id="comentario-cliente-decisao"
                rows={2}
                value={comentario}
                onChange={(e) => setComentario(e.target.value)}
                placeholder="Ex.: Autorizo a execucao com pecas originais / Gostaria de revisar o item..."
                className="mt-1 w-full rounded-md border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 focus:border-sky-700 focus:outline-none"
              />
            </div>

            <div className="grid grid-cols-1 gap-3 pt-1 sm:grid-cols-2">
              <button
                type="submit"
                disabled={enviandoDecisao}
                className="w-full rounded-lg bg-emerald-600 px-4 py-3 text-sm font-bold text-white transition-colors hover:bg-emerald-700 disabled:opacity-60"
              >
                {enviandoDecisao ? "Enviando..." : "Aprovar Orcamento"}
              </button>
              <button
                type="button"
                disabled={enviandoDecisao}
                onClick={() => void enviarDecisao(false)}
                className="w-full rounded-lg border border-amber-600 bg-white px-4 py-3 text-sm font-bold text-amber-800 transition-colors hover:bg-amber-100 disabled:opacity-60"
              >
                {enviandoDecisao ? "Enviando..." : "Solicitar Revisao"}
              </button>
            </div>
          </form>
        </section>
      )}

      {/* Resumo da decisao registrada */}
      {ordem.aprovacaoCliente && (
        <section
          className={`rounded-xl border p-4 ${
            ordem.aprovacaoCliente.aprovado
              ? "border-emerald-200 bg-emerald-50/70"
              : "border-amber-200 bg-amber-50/70"
          }`}
        >
          <div className="flex flex-wrap items-center justify-between gap-2">
            <h2 className="text-sm font-bold text-slate-900">
              {ordem.aprovacaoCliente.aprovado
                ? "Orcamento aprovado pelo cliente"
                : "Revisao de orcamento solicitada pelo cliente"}
            </h2>
            <span className="text-xs text-slate-600">
              {formatarDataHoraBr(ordem.aprovacaoCliente.decididoEm)}
            </span>
          </div>
          <p className="mt-1 text-xs text-slate-700">
            Responsavel:{" "}
            <span className="font-semibold">
              {ordem.aprovacaoCliente.nomeCliente || "Cliente"}
            </span>
            {ordem.aprovacaoCliente.versaoOrcamento
              ? ` | Revisao v${ordem.aprovacaoCliente.versaoOrcamento}`
              : ""}
          </p>
          {ordem.aprovacaoCliente.comentario && (
            <p className="mt-2 rounded-md bg-white/80 p-2.5 text-xs text-slate-800">
              &ldquo;{ordem.aprovacaoCliente.comentario}&rdquo;
            </p>
          )}
        </section>
      )}

      {/* Itens do orcamento em BRL */}
      <section className="rounded-xl border border-slate-200 bg-white p-5 shadow-xs space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <h2 className="text-base font-bold text-slate-900">
            Itens e Resumo Financeiro
          </h2>
          <span className="font-mono text-base font-bold text-sky-700">
            {formatarMoedaBrl(valorOrcamentoExibido)}
          </span>
        </div>

        <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-3">
          <div className="rounded-lg bg-slate-50 p-3">
            <p className="text-[11px] font-medium text-slate-500">Pecas</p>
            <p className="mt-0.5 font-mono text-sm font-bold text-slate-900">
              {formatarMoedaBrl(ordem.valorTotalPecas ?? 0)}
            </p>
          </div>
          <div className="rounded-lg bg-slate-50 p-3">
            <p className="text-[11px] font-medium text-slate-500">Servicos</p>
            <p className="mt-0.5 font-mono text-sm font-bold text-slate-900">
              {formatarMoedaBrl(ordem.valorTotalServicos ?? 0)}
            </p>
          </div>
          <div className="rounded-lg bg-sky-50 p-3">
            <p className="text-[11px] font-medium text-sky-800">Total Geral</p>
            <p className="mt-0.5 font-mono text-sm font-bold text-sky-900">
              {formatarMoedaBrl(valorOrcamentoExibido)}
            </p>
          </div>
        </div>

        {ordem.itens && ordem.itens.length > 0 ? (
          <div className="overflow-x-auto">
            <table className="min-w-full divide-y divide-slate-200 text-xs">
              <thead>
                <tr className="text-left text-slate-500">
                  <th className="py-2 pr-3 font-semibold">Item</th>
                  <th className="py-2 px-2 font-semibold">Tipo</th>
                  <th className="py-2 px-2 text-right font-semibold">Qtd</th>
                  <th className="py-2 px-2 text-right font-semibold">
                    Unitario
                  </th>
                  <th className="py-2 pl-2 text-right font-semibold">
                    Subtotal
                  </th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {ordem.itens.map((item, idx) => {
                  const sub =
                    item.subtotal ??
                    Math.max(
                      0,
                      item.quantidade * item.valorUnitario -
                        (item.desconto ?? 0),
                    );
                  return (
                    <tr key={`${item.codigo ?? item.nome}-${idx}`}>
                      <td className="py-2.5 pr-3">
                        <p className="font-medium text-slate-900">
                          {item.nome}
                        </p>
                        {item.codigo && (
                          <p className="font-mono text-[10px] text-slate-500">
                            {item.codigo}
                          </p>
                        )}
                      </td>
                      <td className="py-2.5 px-2">
                        <span
                          className={`rounded-full px-2 py-0.5 text-[10px] font-semibold ${
                            item.tipo === "SERVICO"
                              ? "bg-violet-100 text-violet-800"
                              : "bg-sky-100 text-sky-800"
                          }`}
                        >
                          {item.tipo === "SERVICO" ? "Servico" : "Peca"}
                        </span>
                      </td>
                      <td className="py-2.5 px-2 text-right font-mono text-slate-700">
                        {item.quantidade}
                      </td>
                      <td className="py-2.5 px-2 text-right font-mono text-slate-700">
                        {formatarMoedaBrl(item.valorUnitario)}
                      </td>
                      <td className="py-2.5 pl-2 text-right font-mono font-semibold text-slate-900">
                        {formatarMoedaBrl(sub)}
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        ) : (
          <p className="text-xs text-slate-500">
            Nenhum item detalhado lancado ainda. Valor estimado inicial:{" "}
            <span className="font-mono font-semibold text-slate-800">
              {formatarMoedaBrl(ordem.valorEstimado ?? 0)}
            </span>
            .
          </p>
        )}

        {ordem.historicoRevisoes && ordem.historicoRevisoes.length > 0 && (
          <div className="border-t border-slate-100 pt-4">
            <h3 className="mb-3 text-xs font-bold uppercase tracking-wide text-slate-600">
              Historico de Revisoes do Orcamento
            </h3>
            <HistoricoRevisoes revisoes={ordem.historicoRevisoes} />
          </div>
        )}
      </section>

      {/* Ficha Tecnica */}
      {ordem.fichaTecnica && (
        <section className="rounded-xl border border-slate-200 bg-white p-5 shadow-xs space-y-3">
          <div className="flex items-center justify-between gap-2">
            <h2 className="text-base font-bold text-slate-900">
              Ficha Tecnica do Ativo
            </h2>
            <span className="rounded bg-slate-100 px-2 py-0.5 font-mono text-[11px] font-semibold text-slate-700">
              {ordem.fichaTecnica.tipoFicha}
            </span>
          </div>
          {paresFicha.length > 0 ? (
            <dl className="grid grid-cols-1 gap-2.5 sm:grid-cols-2">
              {paresFicha.map((par, idx) => (
                <div
                  key={`${par.rotulo}-${idx}`}
                  className="rounded-md bg-slate-50 px-3 py-2"
                >
                  <dt className="text-[11px] font-semibold text-slate-500">
                    {par.rotulo}
                  </dt>
                  <dd className="mt-0.5 text-sm font-medium text-slate-900">
                    {par.valor}
                  </dd>
                </div>
              ))}
            </dl>
          ) : (
            <p className="text-xs text-slate-500">
              Ficha tecnica registrada sem campos preenchidos.
            </p>
          )}
        </section>
      )}

      {/* Laudo Tecnico 1:1 */}
      {ordem.laudoTecnico && (
        <section className="rounded-xl border border-slate-200 bg-white p-5 shadow-xs space-y-2.5">
          <div className="flex items-center justify-between gap-2">
            <h2 className="text-base font-bold text-slate-900">
              Laudo Tecnico
            </h2>
            <span className="rounded-full bg-emerald-100 px-2.5 py-0.5 text-xs font-semibold text-emerald-800">
              Garantia: {ordem.laudoTecnico.garantiaDias} dias
            </span>
          </div>
          <div className="space-y-2 text-xs text-slate-700">
            <p>
              <span className="font-semibold text-slate-900">Diagnostico: </span>
              {ordem.laudoTecnico.diagnostico}
            </p>
            <p>
              <span className="font-semibold text-slate-900">Causa Raiz: </span>
              {ordem.laudoTecnico.causaRaiz}
            </p>
            <p>
              <span className="font-semibold text-slate-900">Solucao: </span>
              {ordem.laudoTecnico.solucao}
            </p>
          </div>
        </section>
      )}

      {/* Linha do Tempo */}
      <section className="rounded-xl border border-slate-200 bg-white p-5 shadow-xs">
        <h2 className="text-base font-bold text-slate-900">
          Linha do Tempo do Atendimento
        </h2>
        {ordem.linhaDoTempo && ordem.linhaDoTempo.length > 0 ? (
          <ol className="mt-4 space-y-4 border-l-2 border-sky-200 pl-4">
            {[...ordem.linhaDoTempo].reverse().map((evento, idx) => (
              <li key={`${evento.instante}-${idx}`} className="relative">
                <span className="absolute -left-[21px] top-1.5 h-2.5 w-2.5 rounded-full bg-sky-700 ring-4 ring-white" />
                <div className="flex flex-wrap items-center justify-between gap-1">
                  <span className="font-mono text-[11px] font-bold text-sky-800">
                    {evento.tipo}
                  </span>
                  <span className="text-[11px] text-slate-500">
                    {formatarDataHoraBr(evento.instante)}
                  </span>
                </div>
                <p className="mt-0.5 text-sm text-slate-800">
                  {evento.descricao}
                </p>
                {evento.autor && (
                  <p className="mt-0.5 text-[11px] text-slate-500">
                    Por: {evento.autor}
                  </p>
                )}
              </li>
            ))}
          </ol>
        ) : (
          <p className="mt-3 text-xs text-slate-500">
            Nenhum evento registrado na linha do tempo.
          </p>
        )}
      </section>
    </div>
  );
}
