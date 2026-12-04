"use client";

import { FormEvent, useCallback, useEffect, useMemo, useState } from "react";
import {
  Ativo,
  AtivoRequisicao,
  AtributoDinamico,
  atualizarAtivo,
  Cliente,
  criarAtivo,
  ErroApi,
  FichaTecnica,
  listarAtivos,
  listarClientes,
  listarTemplatesCategoria,
  removerAtivo,
  TemplateCategoria,
} from "@/lib/api";

const CATEGORIAS_FALLBACK: Array<{ codigo: string; nome: string }> = [
  { codigo: "ELETRONICO", nome: "Eletronicos e Informatica" },
  { codigo: "VEICULO", nome: "Veiculos e Frotas" },
  { codigo: "PREDIAL_CLIMATIZACAO", nome: "Predial e Climatizacao" },
  { codigo: "SERVICO_GERAL", nome: "Servicos Gerais (Atributos Dinamicos)" },
];

interface EstadoFormularioAtivo {
  clienteId: string;
  categoria: string;
  identificadorUnico: string;
  marca: string;
  modelo: string;
  descricaoResumida: string;
  observacoesTecnicas: string;
  // Ficha Eletronico
  numeroSerie: string;
  processador: string;
  memoriaRam: string;
  armazenamento: string;
  sistemaOperacional: string;
  voltagem: string;
  acessoriosEntregues: string;
  // Ficha Veiculo
  placa: string;
  chassi: string;
  anoFabricacao: string;
  quilometragem: string;
  combustivel: string;
  cor: string;
  // Ficha Predial / Climatizacao
  capacidadeBtu: string;
  tensaoEletrica: string;
  tipoGasRefrigerante: string;
  localInstalacao: string;
  ambiente: string;
  pressaoTrabalho: string;
  // Ficha Servico Geral (Attribute Pattern)
  atributos: AtributoDinamico[];
}

const FORMULARIO_INICIAL: EstadoFormularioAtivo = {
  clienteId: "",
  categoria: "ELETRONICO",
  identificadorUnico: "",
  marca: "",
  modelo: "",
  descricaoResumida: "",
  observacoesTecnicas: "",
  numeroSerie: "",
  processador: "",
  memoriaRam: "",
  armazenamento: "",
  sistemaOperacional: "",
  voltagem: "",
  acessoriosEntregues: "",
  placa: "",
  chassi: "",
  anoFabricacao: "",
  quilometragem: "",
  combustivel: "",
  cor: "",
  capacidadeBtu: "",
  tensaoEletrica: "",
  tipoGasRefrigerante: "",
  localInstalacao: "",
  ambiente: "",
  pressaoTrabalho: "",
  atributos: [{ chave: "", valor: "", unidade: "" }],
};

function parseInteiroOpcional(texto: string): number | null {
  const limpo = texto.trim();
  if (!limpo) {
    return null;
  }
  const numero = Number.parseInt(limpo, 10);
  return Number.isNaN(numero) ? null : numero;
}

function construirFichaTecnica(
  form: EstadoFormularioAtivo,
): FichaTecnica | null {
  const obs = form.observacoesTecnicas.trim();
  switch (form.categoria) {
    case "ELETRONICO":
      return {
        tipoFicha: "ELETRONICO",
        numeroSerie: form.numeroSerie.trim() || form.identificadorUnico.trim(),
        processador: form.processador.trim(),
        memoriaRam: form.memoriaRam.trim(),
        armazenamento: form.armazenamento.trim(),
        sistemaOperacional: form.sistemaOperacional.trim(),
        voltagem: form.voltagem.trim(),
        acessoriosEntregues: form.acessoriosEntregues.trim(),
        observacoesTecnicas: obs,
      };
    case "VEICULO":
      return {
        tipoFicha: "VEICULO",
        placa: form.placa.trim() || form.identificadorUnico.trim(),
        chassi: form.chassi.trim(),
        anoFabricacao: parseInteiroOpcional(form.anoFabricacao),
        quilometragem: parseInteiroOpcional(form.quilometragem),
        combustivel: form.combustivel.trim(),
        cor: form.cor.trim(),
        observacoesTecnicas: obs,
      };
    case "PREDIAL_CLIMATIZACAO":
      return {
        tipoFicha: "PREDIAL_CLIMATIZACAO",
        capacidadeBtu: parseInteiroOpcional(form.capacidadeBtu),
        tensaoEletrica: form.tensaoEletrica.trim(),
        tipoGasRefrigerante: form.tipoGasRefrigerante.trim(),
        localInstalacao: form.localInstalacao.trim(),
        ambiente: form.ambiente.trim(),
        pressaoTrabalho: form.pressaoTrabalho.trim(),
        observacoesTecnicas: obs,
      };
    default: {
      const atributosValidos = form.atributos
        .map((item) => ({
          chave: item.chave.trim(),
          valor: item.valor.trim(),
          unidade: (item.unidade ?? "").trim(),
        }))
        .filter((item) => item.chave.length > 0 && item.valor.length > 0);
      return {
        tipoFicha: "SERVICO_GERAL",
        atributos: atributosValidos,
        observacoesTecnicas: obs,
      };
    }
  }
}

function resumirFicha(ficha: FichaTecnica | null): string {
  if (!ficha) {
    return "Sem ficha tecnica";
  }
  switch (ficha.tipoFicha) {
    case "ELETRONICO":
      return [ficha.processador, ficha.memoriaRam, ficha.armazenamento]
        .filter(Boolean)
        .join(" | ") || "Ficha Eletronico";
    case "VEICULO":
      return [
        ficha.placa ? `Placa ${ficha.placa}` : "",
        ficha.quilometragem != null ? `${ficha.quilometragem} km` : "",
        ficha.combustivel ?? "",
      ]
        .filter(Boolean)
        .join(" | ") || "Ficha Veiculo";
    case "PREDIAL_CLIMATIZACAO":
      return [
        ficha.capacidadeBtu != null ? `${ficha.capacidadeBtu} BTU` : "",
        ficha.tensaoEletrica ?? "",
        ficha.localInstalacao ?? "",
      ]
        .filter(Boolean)
        .join(" | ") || "Ficha Predial";
    case "SERVICO_GERAL":
      return ficha.atributos.length > 0
        ? `${ficha.atributos.length} atributo(s) dinamico(s)`
        : "Attribute Pattern (vazio)";
  }
}

export function GestaoAtivos() {
  const [ativos, setAtivos] = useState<Ativo[]>([]);
  const [clientes, setClientes] = useState<Cliente[]>([]);
  const [templates, setTemplates] = useState<TemplateCategoria[]>([]);
  const [busca, setBusca] = useState("");
  const [filtroCategoria, setFiltroCategoria] = useState("");
  const [carregando, setCarregando] = useState(true);
  const [salvando, setSalvando] = useState(false);
  const [erroGeral, setErroGeral] = useState<string | null>(null);
  const [mensagemSucesso, setMensagemSucesso] = useState<string | null>(null);
  const [errosCampos, setErrosCampos] = useState<Record<string, string>>({});
  const [idEdicao, setIdEdicao] = useState<string | null>(null);
  const [formulario, setFormulario] =
    useState<EstadoFormularioAtivo>(FORMULARIO_INICIAL);

  const mapaClientes = useMemo(() => {
    const mapa = new Map<string, Cliente>();
    for (const cliente of clientes) {
      mapa.set(cliente.id, cliente);
    }
    return mapa;
  }, [clientes]);

  const opcoesCategoria = useMemo(() => {
    if (templates.length === 0) {
      return CATEGORIAS_FALLBACK;
    }
    return templates.map((t) => ({
      codigo: t.codigoCategoria,
      nome: t.nomeExibicao,
    }));
  }, [templates]);

  const carregarAtivos = useCallback(
    async (termo?: string, categoria?: string) => {
      setCarregando(true);
      setErroGeral(null);
      try {
        const lista = await listarAtivos({ termo, categoria });
        setAtivos(lista);
      } catch (erro) {
        if (erro instanceof ErroApi) {
          setErroGeral(erro.message);
        } else {
          setErroGeral("Erro inesperado ao carregar a lista de ativos.");
        }
      } finally {
        setCarregando(false);
      }
    },
    [],
  );

  useEffect(() => {
    let montado = true;

    Promise.all([listarAtivos(), listarClientes(), listarTemplatesCategoria()])
      .then(([listaAtivos, listaClientes, listaTemplates]) => {
        if (!montado) {
          return;
        }
        setAtivos(listaAtivos);
        setClientes(listaClientes);
        setTemplates(listaTemplates);
      })
      .catch((erro: unknown) => {
        if (!montado) {
          return;
        }
        if (erro instanceof ErroApi) {
          setErroGeral(erro.message);
        } else {
          setErroGeral("Nao foi possivel carregar dados iniciais de ativos.");
        }
      })
      .finally(() => {
        if (montado) {
          setCarregando(false);
        }
      });

    return () => {
      montado = false;
    };
  }, []);

  function limparFormulario() {
    setIdEdicao(null);
    setFormulario(FORMULARIO_INICIAL);
    setErrosCampos({});
  }

  function aoAlterarCategoria(novaCategoria: string) {
    const templateSelecionado = templates.find(
      (t) => t.codigoCategoria === novaCategoria,
    );
    const usarAtributosDinamicos =
      novaCategoria !== "ELETRONICO" &&
      novaCategoria !== "VEICULO" &&
      novaCategoria !== "PREDIAL_CLIMATIZACAO";

    setFormulario((prev) => {
      let atributosSugeridos = prev.atributos;
      if (
        usarAtributosDinamicos &&
        templateSelecionado &&
        templateSelecionado.camposTecnicos.length > 0
      ) {
        atributosSugeridos = templateSelecionado.camposTecnicos.map((c) => ({
          chave: c.chave,
          valor: "",
          unidade: c.unidade ?? "",
        }));
      } else if (usarAtributosDinamicos && prev.atributos.length === 0) {
        atributosSugeridos = [{ chave: "", valor: "", unidade: "" }];
      }
      return {
        ...prev,
        categoria: novaCategoria,
        atributos: atributosSugeridos,
      };
    });
  }

  function selecionarParaEdicao(ativo: Ativo) {
    setIdEdicao(ativo.id);
    const ficha = ativo.fichaTecnica;
    setFormulario({
      ...FORMULARIO_INICIAL,
      clienteId: ativo.clienteId,
      categoria: ativo.categoria,
      identificadorUnico: ativo.identificadorUnico,
      marca: ativo.marca,
      modelo: ativo.modelo,
      descricaoResumida: ativo.descricaoResumida ?? "",
      observacoesTecnicas: ficha?.observacoesTecnicas ?? "",
      numeroSerie:
        ficha?.tipoFicha === "ELETRONICO" ? (ficha.numeroSerie ?? "") : "",
      processador:
        ficha?.tipoFicha === "ELETRONICO" ? (ficha.processador ?? "") : "",
      memoriaRam:
        ficha?.tipoFicha === "ELETRONICO" ? (ficha.memoriaRam ?? "") : "",
      armazenamento:
        ficha?.tipoFicha === "ELETRONICO" ? (ficha.armazenamento ?? "") : "",
      sistemaOperacional:
        ficha?.tipoFicha === "ELETRONICO"
          ? (ficha.sistemaOperacional ?? "")
          : "",
      voltagem:
        ficha?.tipoFicha === "ELETRONICO" ? (ficha.voltagem ?? "") : "",
      acessoriosEntregues:
        ficha?.tipoFicha === "ELETRONICO"
          ? (ficha.acessoriosEntregues ?? "")
          : "",
      placa: ficha?.tipoFicha === "VEICULO" ? (ficha.placa ?? "") : "",
      chassi: ficha?.tipoFicha === "VEICULO" ? (ficha.chassi ?? "") : "",
      anoFabricacao:
        ficha?.tipoFicha === "VEICULO" && ficha.anoFabricacao != null
          ? String(ficha.anoFabricacao)
          : "",
      quilometragem:
        ficha?.tipoFicha === "VEICULO" && ficha.quilometragem != null
          ? String(ficha.quilometragem)
          : "",
      combustivel:
        ficha?.tipoFicha === "VEICULO" ? (ficha.combustivel ?? "") : "",
      cor: ficha?.tipoFicha === "VEICULO" ? (ficha.cor ?? "") : "",
      capacidadeBtu:
        ficha?.tipoFicha === "PREDIAL_CLIMATIZACAO" &&
        ficha.capacidadeBtu != null
          ? String(ficha.capacidadeBtu)
          : "",
      tensaoEletrica:
        ficha?.tipoFicha === "PREDIAL_CLIMATIZACAO"
          ? (ficha.tensaoEletrica ?? "")
          : "",
      tipoGasRefrigerante:
        ficha?.tipoFicha === "PREDIAL_CLIMATIZACAO"
          ? (ficha.tipoGasRefrigerante ?? "")
          : "",
      localInstalacao:
        ficha?.tipoFicha === "PREDIAL_CLIMATIZACAO"
          ? (ficha.localInstalacao ?? "")
          : "",
      ambiente:
        ficha?.tipoFicha === "PREDIAL_CLIMATIZACAO"
          ? (ficha.ambiente ?? "")
          : "",
      pressaoTrabalho:
        ficha?.tipoFicha === "PREDIAL_CLIMATIZACAO"
          ? (ficha.pressaoTrabalho ?? "")
          : "",
      atributos:
        ficha?.tipoFicha === "SERVICO_GERAL" && ficha.atributos.length > 0
          ? ficha.atributos.map((a) => ({
              chave: a.chave,
              valor: a.valor,
              unidade: a.unidade ?? "",
            }))
          : [{ chave: "", valor: "", unidade: "" }],
    });
    setErrosCampos({});
    setErroGeral(null);
    setMensagemSucesso(null);
  }

  function atualizarAtributo(
    indice: number,
    campo: keyof AtributoDinamico,
    valor: string,
  ) {
    setFormulario((prev) => {
      const proximos = prev.atributos.map((item, idx) =>
        idx === indice ? { ...item, [campo]: valor } : item,
      );
      return { ...prev, atributos: proximos };
    });
  }

  function adicionarAtributo() {
    setFormulario((prev) => ({
      ...prev,
      atributos: [...prev.atributos, { chave: "", valor: "", unidade: "" }],
    }));
  }

  function removerAtributo(indice: number) {
    setFormulario((prev) => {
      const filtrados = prev.atributos.filter((_, idx) => idx !== indice);
      return {
        ...prev,
        atributos:
          filtrados.length > 0
            ? filtrados
            : [{ chave: "", valor: "", unidade: "" }],
      };
    });
  }

  async function aoPesquisar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault();
    await carregarAtivos(busca, filtroCategoria);
  }

  async function aoSubmeter(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault();
    setSalvando(true);
    setErroGeral(null);
    setMensagemSucesso(null);
    setErrosCampos({});

    const payload: AtivoRequisicao = {
      clienteId: formulario.clienteId,
      categoria: formulario.categoria,
      identificadorUnico: formulario.identificadorUnico.trim(),
      marca: formulario.marca.trim(),
      modelo: formulario.modelo.trim(),
      descricaoResumida: formulario.descricaoResumida.trim(),
      fichaTecnica: construirFichaTecnica(formulario),
    };

    try {
      if (idEdicao) {
        await atualizarAtivo(idEdicao, payload);
        setMensagemSucesso("Ativo e ficha tecnica atualizados com sucesso.");
      } else {
        await criarAtivo(payload);
        setMensagemSucesso("Ativo cadastrado com ficha tecnica polimorfica.");
      }
      limparFormulario();
      await carregarAtivos(busca, filtroCategoria);
    } catch (erro) {
      if (erro instanceof ErroApi) {
        setErroGeral(erro.message);
        setErrosCampos(erro.errosPorCampo);
      } else {
        setErroGeral("Nao foi possivel salvar os dados do ativo.");
      }
    } finally {
      setSalvando(false);
    }
  }

  async function aoRemover(ativo: Ativo) {
    setErroGeral(null);
    setMensagemSucesso(null);
    try {
      await removerAtivo(ativo.id);
      if (idEdicao === ativo.id) {
        limparFormulario();
      }
      setMensagemSucesso(
        `Ativo "${ativo.marca} ${ativo.modelo}" removido com sucesso.`,
      );
      await carregarAtivos(busca, filtroCategoria);
    } catch (erro) {
      if (erro instanceof ErroApi) {
        setErroGeral(erro.message);
      } else {
        setErroGeral("Erro ao remover o ativo selecionado.");
      }
    }
  }

  const ehFichaDinamica =
    formulario.categoria !== "ELETRONICO" &&
    formulario.categoria !== "VEICULO" &&
    formulario.categoria !== "PREDIAL_CLIMATIZACAO";

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-end sm:justify-between">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Ativos</h1>
          <p className="mt-1 text-sm text-slate-600">
            Cadastro de ativos vinculados 1:N a clientes com fichas tecnicas
            polimorficas no MongoDB.
          </p>
        </div>

        <form onSubmit={aoPesquisar} className="flex flex-wrap gap-2">
          <select
            aria-label="Filtrar por categoria"
            value={filtroCategoria}
            onChange={(e) => setFiltroCategoria(e.target.value)}
            className="rounded-md border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 focus:border-sky-700 focus:outline-none"
          >
            <option value="">Todas categorias</option>
            {opcoesCategoria.map((cat) => (
              <option key={cat.codigo} value={cat.codigo}>
                {cat.nome}
              </option>
            ))}
          </select>
          <input
            type="search"
            value={busca}
            onChange={(e) => setBusca(e.target.value)}
            placeholder="Serial, placa, marca ou modelo..."
            className="w-full rounded-md border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 placeholder:text-slate-400 focus:border-sky-700 focus:outline-none sm:w-56"
          />
          <button
            type="submit"
            className="rounded-md bg-slate-800 px-4 py-2 text-sm font-medium text-white transition-colors hover:bg-slate-700"
          >
            Filtrar
          </button>
        </form>
      </div>

      {erroGeral && (
        <div
          role="alert"
          className="rounded-md border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-800"
        >
          {erroGeral}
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

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-3">
        <section className="rounded-lg border border-slate-200 bg-white p-5 shadow-xs lg:col-span-2">
          <div className="mb-4 flex items-center justify-between">
            <h2 className="text-base font-semibold text-slate-900">
              Ativos Cadastrados
            </h2>
            <span className="font-mono text-xs text-slate-500">
              {ativos.length} registro(s)
            </span>
          </div>

          {carregando ? (
            <p className="py-8 text-center text-sm text-slate-500">
              Carregando ativos...
            </p>
          ) : ativos.length === 0 ? (
            <p className="py-8 text-center text-sm text-slate-500">
              Nenhum ativo encontrado. Utilize o formulario ao lado para
              cadastrar um ativo vinculado a um cliente.
            </p>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full border-collapse text-left text-sm">
                <thead>
                  <tr className="border-b border-slate-200 text-xs uppercase tracking-wider text-slate-500">
                    <th className="py-2.5 pr-3">Ativo / Ficha</th>
                    <th className="py-2.5 pr-3">Cliente</th>
                    <th className="py-2.5 pr-3">Categoria</th>
                    <th className="py-2.5 pr-3">Identificador</th>
                    <th className="py-2.5 text-right">Acoes</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {ativos.map((ativo) => {
                    const cliente = mapaClientes.get(ativo.clienteId);
                    return (
                      <tr key={ativo.id} className="hover:bg-slate-50">
                        <td className="py-3 pr-3">
                          <div className="font-medium text-slate-900">
                            {ativo.marca} {ativo.modelo}
                          </div>
                          <div className="text-xs text-slate-500">
                            {resumirFicha(ativo.fichaTecnica)}
                          </div>
                        </td>
                        <td className="py-3 pr-3 text-xs text-slate-700">
                          {cliente ? cliente.nome : ativo.clienteId}
                        </td>
                        <td className="py-3 pr-3">
                          <span className="inline-block rounded-full bg-sky-100 px-2.5 py-0.5 font-mono text-[11px] font-semibold text-sky-800">
                            {ativo.categoria}
                          </span>
                        </td>
                        <td className="py-3 pr-3 font-mono text-xs text-slate-700">
                          {ativo.identificadorUnico}
                        </td>
                        <td className="py-3 text-right whitespace-nowrap">
                          <button
                            type="button"
                            onClick={() => selecionarParaEdicao(ativo)}
                            className="mr-2 rounded border border-slate-300 px-2.5 py-1 text-xs font-medium text-slate-700 hover:bg-slate-100"
                          >
                            Editar
                          </button>
                          <button
                            type="button"
                            onClick={() => void aoRemover(ativo)}
                            className="rounded border border-rose-200 bg-rose-50 px-2.5 py-1 text-xs font-medium text-rose-700 hover:bg-rose-100"
                          >
                            Excluir
                          </button>
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            </div>
          )}
        </section>

        <section className="rounded-lg border border-slate-200 bg-white p-5 shadow-xs">
          <div className="mb-4 flex items-center justify-between">
            <h2 className="text-base font-semibold text-slate-900">
              {idEdicao ? "Editar Ativo" : "Novo Ativo"}
            </h2>
            {idEdicao && (
              <button
                type="button"
                onClick={limparFormulario}
                className="text-xs font-medium text-sky-700 hover:underline"
              >
                Cancelar edicao
              </button>
            )}
          </div>

          <form onSubmit={aoSubmeter} className="space-y-3.5">
            <div>
              <label
                htmlFor="clienteId"
                className="block text-xs font-semibold text-slate-700"
              >
                Cliente proprietario *
              </label>
              <select
                id="clienteId"
                required
                value={formulario.clienteId}
                onChange={(e) =>
                  setFormulario((prev) => ({
                    ...prev,
                    clienteId: e.target.value,
                  }))
                }
                className="mt-1 w-full rounded-md border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 focus:border-sky-700 focus:outline-none"
              >
                <option value="">Selecione um cliente...</option>
                {clientes.map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.nome} ({c.documento})
                  </option>
                ))}
              </select>
              {errosCampos.clienteId && (
                <p className="mt-1 text-xs text-rose-700">
                  {errosCampos.clienteId}
                </p>
              )}
            </div>

            <div>
              <label
                htmlFor="categoria"
                className="block text-xs font-semibold text-slate-700"
              >
                Categoria *
              </label>
              <select
                id="categoria"
                required
                value={formulario.categoria}
                onChange={(e) => aoAlterarCategoria(e.target.value)}
                className="mt-1 w-full rounded-md border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 focus:border-sky-700 focus:outline-none"
              >
                {opcoesCategoria.map((cat) => (
                  <option key={cat.codigo} value={cat.codigo}>
                    {cat.nome} ({cat.codigo})
                  </option>
                ))}
              </select>
            </div>

            <div>
              <label
                htmlFor="identificadorUnico"
                className="block text-xs font-semibold text-slate-700"
              >
                Identificador unico *
              </label>
              <input
                id="identificadorUnico"
                type="text"
                required
                value={formulario.identificadorUnico}
                onChange={(e) =>
                  setFormulario((prev) => ({
                    ...prev,
                    identificadorUnico: e.target.value,
                  }))
                }
                placeholder="Serial, placa ou patrimonio"
                className="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 font-mono text-sm text-slate-900 focus:border-sky-700 focus:outline-none"
              />
              {errosCampos.identificadorUnico && (
                <p className="mt-1 text-xs text-rose-700">
                  {errosCampos.identificadorUnico}
                </p>
              )}
            </div>

            <div className="grid grid-cols-2 gap-3">
              <div>
                <label
                  htmlFor="marca"
                  className="block text-xs font-semibold text-slate-700"
                >
                  Marca *
                </label>
                <input
                  id="marca"
                  type="text"
                  required
                  value={formulario.marca}
                  onChange={(e) =>
                    setFormulario((prev) => ({
                      ...prev,
                      marca: e.target.value,
                    }))
                  }
                  placeholder="Ex.: Dell"
                  className="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-sm text-slate-900 focus:border-sky-700 focus:outline-none"
                />
              </div>

              <div>
                <label
                  htmlFor="modelo"
                  className="block text-xs font-semibold text-slate-700"
                >
                  Modelo *
                </label>
                <input
                  id="modelo"
                  type="text"
                  required
                  value={formulario.modelo}
                  onChange={(e) =>
                    setFormulario((prev) => ({
                      ...prev,
                      modelo: e.target.value,
                    }))
                  }
                  placeholder="Ex.: Latitude 5440"
                  className="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-sm text-slate-900 focus:border-sky-700 focus:outline-none"
                />
              </div>
            </div>

            <div>
              <label
                htmlFor="descricaoResumida"
                className="block text-xs font-semibold text-slate-700"
              >
                Descricao resumida
              </label>
              <input
                id="descricaoResumida"
                type="text"
                value={formulario.descricaoResumida}
                onChange={(e) =>
                  setFormulario((prev) => ({
                    ...prev,
                    descricaoResumida: e.target.value,
                  }))
                }
                placeholder="Resumo do equipamento ou ativo"
                className="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-sm text-slate-900 focus:border-sky-700 focus:outline-none"
              />
            </div>

            <div className="rounded-md border border-slate-200 bg-slate-50 p-3 space-y-2.5">
              <div className="flex items-center justify-between">
                <span className="text-xs font-semibold text-slate-800">
                  Ficha Tecnica Polimorfica
                </span>
                <span className="font-mono text-[10px] text-sky-700">
                  {ehFichaDinamica ? "SERVICO_GERAL" : formulario.categoria}
                </span>
              </div>

              {formulario.categoria === "ELETRONICO" && (
                <div className="space-y-2">
                  <input
                    type="text"
                    placeholder="Processador (ex.: Core i7)"
                    value={formulario.processador}
                    onChange={(e) =>
                      setFormulario((prev) => ({
                        ...prev,
                        processador: e.target.value,
                      }))
                    }
                    className="w-full rounded border border-slate-300 bg-white px-2.5 py-1.5 text-xs text-slate-900"
                  />
                  <div className="grid grid-cols-2 gap-2">
                    <input
                      type="text"
                      placeholder="RAM (ex.: 16 GB)"
                      value={formulario.memoriaRam}
                      onChange={(e) =>
                        setFormulario((prev) => ({
                          ...prev,
                          memoriaRam: e.target.value,
                        }))
                      }
                      className="w-full rounded border border-slate-300 bg-white px-2.5 py-1.5 text-xs text-slate-900"
                    />
                    <input
                      type="text"
                      placeholder="Armazenamento (ex.: 512 GB SSD)"
                      value={formulario.armazenamento}
                      onChange={(e) =>
                        setFormulario((prev) => ({
                          ...prev,
                          armazenamento: e.target.value,
                        }))
                      }
                      className="w-full rounded border border-slate-300 bg-white px-2.5 py-1.5 text-xs text-slate-900"
                    />
                  </div>
                  <div className="grid grid-cols-2 gap-2">
                    <input
                      type="text"
                      placeholder="Sistema Operacional"
                      value={formulario.sistemaOperacional}
                      onChange={(e) =>
                        setFormulario((prev) => ({
                          ...prev,
                          sistemaOperacional: e.target.value,
                        }))
                      }
                      className="w-full rounded border border-slate-300 bg-white px-2.5 py-1.5 text-xs text-slate-900"
                    />
                    <input
                      type="text"
                      placeholder="Voltagem (ex.: Bivolt)"
                      value={formulario.voltagem}
                      onChange={(e) =>
                        setFormulario((prev) => ({
                          ...prev,
                          voltagem: e.target.value,
                        }))
                      }
                      className="w-full rounded border border-slate-300 bg-white px-2.5 py-1.5 text-xs text-slate-900"
                    />
                  </div>
                </div>
              )}

              {formulario.categoria === "VEICULO" && (
                <div className="space-y-2">
                  <div className="grid grid-cols-2 gap-2">
                    <input
                      type="text"
                      placeholder="Placa (ex.: ABC1D23)"
                      value={formulario.placa}
                      onChange={(e) =>
                        setFormulario((prev) => ({
                          ...prev,
                          placa: e.target.value,
                        }))
                      }
                      className="w-full rounded border border-slate-300 bg-white px-2.5 py-1.5 font-mono text-xs text-slate-900"
                    />
                    <input
                      type="text"
                      placeholder="Chassi (VIN)"
                      value={formulario.chassi}
                      onChange={(e) =>
                        setFormulario((prev) => ({
                          ...prev,
                          chassi: e.target.value,
                        }))
                      }
                      className="w-full rounded border border-slate-300 bg-white px-2.5 py-1.5 font-mono text-xs text-slate-900"
                    />
                  </div>
                  <div className="grid grid-cols-2 gap-2">
                    <input
                      type="number"
                      placeholder="Ano fabricacao"
                      value={formulario.anoFabricacao}
                      onChange={(e) =>
                        setFormulario((prev) => ({
                          ...prev,
                          anoFabricacao: e.target.value,
                        }))
                      }
                      className="w-full rounded border border-slate-300 bg-white px-2.5 py-1.5 text-xs text-slate-900"
                    />
                    <input
                      type="number"
                      placeholder="Quilometragem (km)"
                      value={formulario.quilometragem}
                      onChange={(e) =>
                        setFormulario((prev) => ({
                          ...prev,
                          quilometragem: e.target.value,
                        }))
                      }
                      className="w-full rounded border border-slate-300 bg-white px-2.5 py-1.5 text-xs text-slate-900"
                    />
                  </div>
                  <div className="grid grid-cols-2 gap-2">
                    <input
                      type="text"
                      placeholder="Combustivel (Flex/Diesel)"
                      value={formulario.combustivel}
                      onChange={(e) =>
                        setFormulario((prev) => ({
                          ...prev,
                          combustivel: e.target.value,
                        }))
                      }
                      className="w-full rounded border border-slate-300 bg-white px-2.5 py-1.5 text-xs text-slate-900"
                    />
                    <input
                      type="text"
                      placeholder="Cor"
                      value={formulario.cor}
                      onChange={(e) =>
                        setFormulario((prev) => ({
                          ...prev,
                          cor: e.target.value,
                        }))
                      }
                      className="w-full rounded border border-slate-300 bg-white px-2.5 py-1.5 text-xs text-slate-900"
                    />
                  </div>
                </div>
              )}

              {formulario.categoria === "PREDIAL_CLIMATIZACAO" && (
                <div className="space-y-2">
                  <div className="grid grid-cols-2 gap-2">
                    <input
                      type="number"
                      placeholder="Capacidade (BTU/h)"
                      value={formulario.capacidadeBtu}
                      onChange={(e) =>
                        setFormulario((prev) => ({
                          ...prev,
                          capacidadeBtu: e.target.value,
                        }))
                      }
                      className="w-full rounded border border-slate-300 bg-white px-2.5 py-1.5 text-xs text-slate-900"
                    />
                    <input
                      type="text"
                      placeholder="Tensao (ex.: 220V)"
                      value={formulario.tensaoEletrica}
                      onChange={(e) =>
                        setFormulario((prev) => ({
                          ...prev,
                          tensaoEletrica: e.target.value,
                        }))
                      }
                      className="w-full rounded border border-slate-300 bg-white px-2.5 py-1.5 text-xs text-slate-900"
                    />
                  </div>
                  <div className="grid grid-cols-2 gap-2">
                    <input
                      type="text"
                      placeholder="Gas refrigerante (R-410A)"
                      value={formulario.tipoGasRefrigerante}
                      onChange={(e) =>
                        setFormulario((prev) => ({
                          ...prev,
                          tipoGasRefrigerante: e.target.value,
                        }))
                      }
                      className="w-full rounded border border-slate-300 bg-white px-2.5 py-1.5 text-xs text-slate-900"
                    />
                    <input
                      type="text"
                      placeholder="Pressao (ex.: 120 PSI)"
                      value={formulario.pressaoTrabalho}
                      onChange={(e) =>
                        setFormulario((prev) => ({
                          ...prev,
                          pressaoTrabalho: e.target.value,
                        }))
                      }
                      className="w-full rounded border border-slate-300 bg-white px-2.5 py-1.5 text-xs text-slate-900"
                    />
                  </div>
                  <input
                    type="text"
                    placeholder="Local de instalacao (ex.: Bloco B - Sala 204)"
                    value={formulario.localInstalacao}
                    onChange={(e) =>
                      setFormulario((prev) => ({
                        ...prev,
                        localInstalacao: e.target.value,
                      }))
                    }
                    className="w-full rounded border border-slate-300 bg-white px-2.5 py-1.5 text-xs text-slate-900"
                  />
                </div>
              )}

              {ehFichaDinamica && (
                <div className="space-y-2">
                  <p className="text-[11px] text-slate-600">
                    Attribute Pattern: adicione atributos dinamicos no formato
                    chave, valor e unidade.
                  </p>
                  {formulario.atributos.map((atributo, indice) => (
                    <div key={indice} className="grid grid-cols-7 gap-1.5">
                      <input
                        type="text"
                        placeholder="Chave"
                        value={atributo.chave}
                        onChange={(e) =>
                          atualizarAtributo(indice, "chave", e.target.value)
                        }
                        className="col-span-3 rounded border border-slate-300 bg-white px-2 py-1 text-xs text-slate-900"
                      />
                      <input
                        type="text"
                        placeholder="Valor"
                        value={atributo.valor}
                        onChange={(e) =>
                          atualizarAtributo(indice, "valor", e.target.value)
                        }
                        className="col-span-2 rounded border border-slate-300 bg-white px-2 py-1 text-xs text-slate-900"
                      />
                      <input
                        type="text"
                        placeholder="Un."
                        value={atributo.unidade ?? ""}
                        onChange={(e) =>
                          atualizarAtributo(indice, "unidade", e.target.value)
                        }
                        className="col-span-1 rounded border border-slate-300 bg-white px-1.5 py-1 text-xs text-slate-900"
                      />
                      <button
                        type="button"
                        onClick={() => removerAtributo(indice)}
                        className="col-span-1 rounded border border-rose-200 bg-rose-50 text-xs font-semibold text-rose-700 hover:bg-rose-100"
                        title="Remover atributo"
                      >
                        x
                      </button>
                    </div>
                  ))}
                  <button
                    type="button"
                    onClick={adicionarAtributo}
                    className="rounded border border-slate-300 bg-white px-2.5 py-1 text-xs font-medium text-slate-700 hover:bg-slate-100"
                  >
                    + Adicionar atributo
                  </button>
                </div>
              )}

              <input
                type="text"
                placeholder="Observacoes tecnicas gerais"
                value={formulario.observacoesTecnicas}
                onChange={(e) =>
                  setFormulario((prev) => ({
                    ...prev,
                    observacoesTecnicas: e.target.value,
                  }))
                }
                className="w-full rounded border border-slate-300 bg-white px-2.5 py-1.5 text-xs text-slate-900"
              />
            </div>

            <button
              type="submit"
              disabled={salvando}
              className="w-full rounded-md bg-sky-700 px-4 py-2.5 text-sm font-semibold text-white transition-colors hover:bg-sky-800 disabled:opacity-60"
            >
              {salvando
                ? "Salvando..."
                : idEdicao
                  ? "Atualizar Ativo"
                  : "Cadastrar Ativo"}
            </button>
          </form>
        </section>
      </div>
    </div>
  );
}
