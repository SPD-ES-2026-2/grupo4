"use client";

import { FormEvent, useCallback, useEffect, useMemo, useState } from "react";
import {
  atualizarItemCatalogo,
  CatalogoItem,
  criarItemCatalogo,
  ErroApi,
  formatarMoedaBrl,
  listarCatalogo,
  removerItemCatalogo,
  TipoCatalogoItem,
} from "@/lib/api";

export function GestaoCatalogo() {
  const [itens, setItens] = useState<CatalogoItem[]>([]);
  const [filtroTipo, setFiltroTipo] = useState<"" | TipoCatalogoItem>("");
  const [filtroTermo, setFiltroTermo] = useState("");
  const [carregando, setCarregando] = useState(true);
  const [salvando, setSalvando] = useState(false);
  const [mensagemErro, setMensagemErro] = useState<string | null>(null);
  const [mensagemSucesso, setMensagemSucesso] = useState<string | null>(null);

  const [editandoId, setEditandoId] = useState<string | null>(null);
  const [codigo, setCodigo] = useState("");
  const [nome, setNome] = useState("");
  const [tipo, setTipo] = useState<TipoCatalogoItem>("PECA");
  const [unidadeMedida, setUnidadeMedida] = useState("UN");
  const [valorUnitarioPadrao, setValorUnitarioPadrao] = useState("0.00");
  const [estoqueAtual, setEstoqueAtual] = useState("0");

  const carregar = useCallback(async () => {
    setCarregando(true);
    setMensagemErro(null);
    try {
      const lista = await listarCatalogo({
        tipo: filtroTipo || undefined,
        termo: filtroTermo || undefined,
      });
      setItens(lista);
    } catch (erro) {
      setMensagemErro(
        erro instanceof ErroApi
          ? erro.message
          : "Falha ao carregar itens do catalogo.",
      );
    } finally {
      setCarregando(false);
    }
  }, [filtroTipo, filtroTermo]);

  useEffect(() => {
    let ativo = true;
    listarCatalogo({
      tipo: filtroTipo || undefined,
      termo: filtroTermo || undefined,
    })
      .then((lista) => {
        if (!ativo) {
          return;
        }
        setItens(lista);
        setMensagemErro(null);
      })
      .catch((erro: unknown) => {
        if (!ativo) {
          return;
        }
        setMensagemErro(
          erro instanceof ErroApi
            ? erro.message
            : "Falha ao carregar itens do catalogo.",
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
  }, [filtroTipo, filtroTermo]);

  const metricas = useMemo(() => {
    const pecas = itens.filter((i) => i.tipo === "PECA").length;
    const servicos = itens.filter((i) => i.tipo === "SERVICO").length;
    return { total: itens.length, pecas, servicos };
  }, [itens]);

  const limparFormulario = () => {
    setEditandoId(null);
    setCodigo("");
    setNome("");
    setTipo("PECA");
    setUnidadeMedida("UN");
    setValorUnitarioPadrao("0.00");
    setEstoqueAtual("0");
  };

  const selecionarParaEdicao = (item: CatalogoItem) => {
    setEditandoId(item.id);
    setCodigo(item.codigo);
    setNome(item.nome);
    setTipo(item.tipo);
    setUnidadeMedida(item.unidadeMedida);
    setValorUnitarioPadrao(String(item.valorUnitarioPadrao));
    setEstoqueAtual(String(item.estoqueAtual));
    setMensagemErro(null);
    setMensagemSucesso(null);
  };

  const aoAlterarTipo = (novoTipo: TipoCatalogoItem) => {
    setTipo(novoTipo);
    if (novoTipo === "SERVICO") {
      if (unidadeMedida === "UN" || !unidadeMedida.trim()) {
        setUnidadeMedida("HR");
      }
      setEstoqueAtual("0");
    } else if (!unidadeMedida.trim() || unidadeMedida === "HR") {
      setUnidadeMedida("UN");
    }
  };

  const submeter = async (evento: FormEvent) => {
    evento.preventDefault();
    setSalvando(true);
    setMensagemErro(null);
    setMensagemSucesso(null);

    const valorNum = Number.parseFloat(valorUnitarioPadrao.replace(",", "."));
    const estoqueNum = Number.parseInt(estoqueAtual, 10);

    if (Number.isNaN(valorNum) || valorNum < 0) {
      setMensagemErro("Informe um valor unitario padrao valido.");
      setSalvando(false);
      return;
    }
    if (Number.isNaN(estoqueNum) || estoqueNum < 0) {
      setMensagemErro("Informe um estoque atual valido (inteiro >= 0).");
      setSalvando(false);
      return;
    }

    const payload = {
      codigo: codigo.trim().toUpperCase(),
      nome: nome.trim(),
      tipo,
      unidadeMedida: unidadeMedida.trim().toUpperCase(),
      valorUnitarioPadrao: valorNum,
      estoqueAtual: tipo === "SERVICO" ? 0 : estoqueNum,
    };

    try {
      if (editandoId) {
        const atualizado = await atualizarItemCatalogo(editandoId, payload);
        setItens((lista) =>
          lista.map((i) => (i.id === atualizado.id ? atualizado : i)),
        );
        setMensagemSucesso(`Item ${atualizado.codigo} atualizado com sucesso.`);
      } else {
        const criado = await criarItemCatalogo(payload);
        setItens((lista) => [...lista, criado]);
        setMensagemSucesso(`Item ${criado.codigo} cadastrado no catalogo.`);
      }
      limparFormulario();
    } catch (erro) {
      setMensagemErro(
        erro instanceof ErroApi
          ? erro.message
          : "Nao foi possivel salvar o item de catalogo.",
      );
    } finally {
      setSalvando(false);
    }
  };

  const excluir = async (item: CatalogoItem) => {
    setMensagemErro(null);
    setMensagemSucesso(null);
    try {
      await removerItemCatalogo(item.id);
      setItens((lista) => lista.filter((i) => i.id !== item.id));
      if (editandoId === item.id) {
        limparFormulario();
      }
      setMensagemSucesso(`Item ${item.codigo} removido do catalogo.`);
    } catch (erro) {
      setMensagemErro(
        erro instanceof ErroApi
          ? erro.message
          : "Nao foi possivel remover o item de catalogo.",
      );
    }
  };

  return (
    <div className="space-y-5">
      <header className="flex flex-col gap-4 rounded-lg border border-slate-200 bg-white p-5 shadow-xs lg:flex-row lg:items-center lg:justify-between">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">
            Catalogo de Pecas e Servicos
          </h1>
          <p className="mt-1 text-sm text-slate-600">
            Itens padronizados reutilizados na composicao de orcamentos N:M das
            ordens de servico.
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2.5">
          <select
            aria-label="Filtrar tipo no catalogo"
            value={filtroTipo}
            onChange={(e) =>
              setFiltroTipo(e.target.value as "" | TipoCatalogoItem)
            }
            className="rounded-md border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 focus:border-sky-700 focus:outline-none"
          >
            <option value="">Todos os tipos</option>
            <option value="PECA">Pecas</option>
            <option value="SERVICO">Servicos</option>
          </select>
          <input
            type="text"
            value={filtroTermo}
            onChange={(e) => setFiltroTermo(e.target.value)}
            placeholder="Buscar codigo ou nome..."
            className="w-56 rounded-md border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 focus:border-sky-700 focus:outline-none"
          />
          <button
            type="button"
            onClick={() => void carregar()}
            className="rounded-md border border-slate-300 bg-white px-3.5 py-2 text-sm font-medium text-slate-700 hover:bg-slate-100"
          >
            Atualizar
          </button>
        </div>
      </header>

      <section className="grid grid-cols-1 gap-3 sm:grid-cols-3">
        <div className="rounded-lg border border-slate-200 bg-white p-4">
          <p className="text-xs font-medium text-slate-500">Total no Catalogo</p>
          <p className="mt-1 font-mono text-2xl font-bold text-slate-900">
            {metricas.total}
          </p>
        </div>
        <div className="rounded-lg border border-slate-200 bg-white p-4">
          <p className="text-xs font-medium text-slate-500">Pecas</p>
          <p className="mt-1 font-mono text-2xl font-bold text-sky-700">
            {metricas.pecas}
          </p>
        </div>
        <div className="rounded-lg border border-slate-200 bg-white p-4">
          <p className="text-xs font-medium text-slate-500">Servicos</p>
          <p className="mt-1 font-mono text-2xl font-bold text-violet-700">
            {metricas.servicos}
          </p>
        </div>
      </section>

      {mensagemErro && (
        <div
          role="alert"
          className="rounded-md border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-800"
        >
          {mensagemErro}
        </div>
      )}

      {mensagemSucesso && (
        <div
          role="status"
          className="rounded-md border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-800"
        >
          {mensagemSucesso}
        </div>
      )}

      <div className="grid grid-cols-1 gap-5 lg:grid-cols-3">
        <section className="rounded-lg border border-slate-200 bg-white p-5 shadow-xs lg:col-span-2">
          <h2 className="text-base font-bold text-slate-900">
            Itens Cadastrados
          </h2>

          {carregando ? (
            <p className="mt-6 text-center text-sm text-slate-500">
              Carregando catalogo...
            </p>
          ) : itens.length === 0 ? (
            <p className="mt-6 rounded-md border border-dashed border-slate-300 p-6 text-center text-sm text-slate-500">
              Nenhum item encontrado no catalogo.
            </p>
          ) : (
            <div className="mt-4 overflow-x-auto">
              <table className="w-full text-left text-sm">
                <thead>
                  <tr className="border-b border-slate-200 text-xs uppercase text-slate-500">
                    <th className="py-2 pr-3">Codigo</th>
                    <th className="py-2 pr-3">Nome</th>
                    <th className="py-2 pr-3">Tipo</th>
                    <th className="py-2 pr-3">Unid.</th>
                    <th className="py-2 pr-3 text-right">Valor Padrao</th>
                    <th className="py-2 pr-3 text-right">Estoque</th>
                    <th className="py-2 text-right">Acoes</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {itens.map((item) => (
                    <tr key={item.id} className="hover:bg-slate-50">
                      <td className="py-2.5 pr-3 font-mono text-xs font-semibold text-sky-800">
                        {item.codigo}
                      </td>
                      <td className="py-2.5 pr-3 font-medium text-slate-900">
                        {item.nome}
                      </td>
                      <td className="py-2.5 pr-3">
                        <span
                          className={`rounded-full px-2 py-0.5 text-[11px] font-semibold ${
                            item.tipo === "PECA"
                              ? "bg-sky-100 text-sky-800"
                              : "bg-violet-100 text-violet-800"
                          }`}
                        >
                          {item.tipo === "PECA" ? "Peca" : "Servico"}
                        </span>
                      </td>
                      <td className="py-2.5 pr-3 font-mono text-xs text-slate-600">
                        {item.unidadeMedida}
                      </td>
                      <td className="py-2.5 pr-3 text-right font-mono text-xs font-semibold text-slate-900">
                        {formatarMoedaBrl(Number(item.valorUnitarioPadrao) || 0)}
                      </td>
                      <td className="py-2.5 pr-3 text-right font-mono text-xs text-slate-600">
                        {item.tipo === "SERVICO" ? "-" : item.estoqueAtual}
                      </td>
                      <td className="py-2.5 text-right whitespace-nowrap">
                        <button
                          type="button"
                          onClick={() => selecionarParaEdicao(item)}
                          className="mr-2 rounded px-2 py-1 text-xs font-semibold text-sky-700 hover:bg-sky-50"
                        >
                          Editar
                        </button>
                        <button
                          type="button"
                          onClick={() => void excluir(item)}
                          className="rounded px-2 py-1 text-xs font-semibold text-rose-700 hover:bg-rose-50"
                        >
                          Excluir
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </section>

        <section className="rounded-lg border border-slate-200 bg-white p-5 shadow-xs">
          <div className="flex items-center justify-between">
            <h2 className="text-base font-bold text-slate-900">
              {editandoId ? "Editar Item" : "Novo Item"}
            </h2>
            {editandoId && (
              <button
                type="button"
                onClick={limparFormulario}
                className="text-xs font-semibold text-slate-500 hover:text-slate-800"
              >
                Cancelar edicao
              </button>
            )}
          </div>

          <form onSubmit={submeter} className="mt-4 space-y-3.5">
            <div>
              <label className="block text-xs font-semibold text-slate-700">
                Codigo unico *
              </label>
              <input
                type="text"
                required
                value={codigo}
                onChange={(e) => setCodigo(e.target.value)}
                placeholder="Ex.: PEC-001 ou SRV-010"
                className="mt-1 w-full rounded-md border border-slate-300 bg-white px-3 py-2 font-mono text-sm text-slate-900 focus:border-sky-700 focus:outline-none"
              />
            </div>

            <div>
              <label className="block text-xs font-semibold text-slate-700">
                Nome descritivo *
              </label>
              <input
                type="text"
                required
                value={nome}
                onChange={(e) => setNome(e.target.value)}
                placeholder="Ex.: Fonte 600W ou Mao de obra tecnica"
                className="mt-1 w-full rounded-md border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 focus:border-sky-700 focus:outline-none"
              />
            </div>

            <div className="grid grid-cols-2 gap-3">
              <div>
                <label className="block text-xs font-semibold text-slate-700">
                  Tipo *
                </label>
                <select
                  value={tipo}
                  onChange={(e) =>
                    aoAlterarTipo(e.target.value as TipoCatalogoItem)
                  }
                  className="mt-1 w-full rounded-md border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 focus:border-sky-700 focus:outline-none"
                >
                  <option value="PECA">Peca</option>
                  <option value="SERVICO">Servico</option>
                </select>
              </div>
              <div>
                <label className="block text-xs font-semibold text-slate-700">
                  Unidade *
                </label>
                <input
                  type="text"
                  required
                  value={unidadeMedida}
                  onChange={(e) => setUnidadeMedida(e.target.value)}
                  placeholder="UN / HR / KIT"
                  className="mt-1 w-full rounded-md border border-slate-300 bg-white px-3 py-2 font-mono text-sm text-slate-900 focus:border-sky-700 focus:outline-none"
                />
              </div>
            </div>

            <div className="grid grid-cols-2 gap-3">
              <div>
                <label className="block text-xs font-semibold text-slate-700">
                  Valor Padrao (R$) *
                </label>
                <input
                  type="number"
                  step="0.01"
                  min="0"
                  required
                  value={valorUnitarioPadrao}
                  onChange={(e) => setValorUnitarioPadrao(e.target.value)}
                  className="mt-1 w-full rounded-md border border-slate-300 bg-white px-3 py-2 font-mono text-sm text-slate-900 focus:border-sky-700 focus:outline-none"
                />
              </div>
              <div>
                <label className="block text-xs font-semibold text-slate-700">
                  Estoque Atual *
                </label>
                <input
                  type="number"
                  min="0"
                  step="1"
                  required
                  disabled={tipo === "SERVICO"}
                  value={estoqueAtual}
                  onChange={(e) => setEstoqueAtual(e.target.value)}
                  className="mt-1 w-full rounded-md border border-slate-300 bg-white px-3 py-2 font-mono text-sm text-slate-900 disabled:bg-slate-100 focus:border-sky-700 focus:outline-none"
                />
              </div>
            </div>

            <button
              type="submit"
              disabled={salvando}
              className="w-full rounded-md bg-sky-700 px-4 py-2 text-sm font-semibold text-white transition-colors hover:bg-sky-800 disabled:opacity-60"
            >
              {salvando
                ? "Salvando..."
                : editandoId
                  ? "Atualizar Item"
                  : "Cadastrar Item"}
            </button>
          </form>
        </section>
      </div>
    </div>
  );
}
