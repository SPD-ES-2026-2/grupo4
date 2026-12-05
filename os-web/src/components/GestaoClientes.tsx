"use client";

import { FormEvent, useCallback, useEffect, useState } from "react";
import {
  atualizarCliente,
  Cliente,
  ClienteRequisicao,
  criarCliente,
  ErroApi,
  listarClientes,
  removerCliente,
} from "@/lib/api";

interface EstadoFormulario {
  nome: string;
  documento: string;
  telefone: string;
  email: string;
  endereco: string;
}

const FORMULARIO_INICIAL: EstadoFormulario = {
  nome: "",
  documento: "",
  telefone: "",
  email: "",
  endereco: "",
};

export function GestaoClientes() {
  const [clientes, setClientes] = useState<Cliente[]>([]);
  const [busca, setBusca] = useState("");
  const [carregando, setCarregando] = useState(true);
  const [salvando, setSalvando] = useState(false);
  const [erroGeral, setErroGeral] = useState<string | null>(null);
  const [mensagemSucesso, setMensagemSucesso] = useState<string | null>(null);
  const [errosCampos, setErrosCampos] = useState<Record<string, string>>({});
  const [idEdicao, setIdEdicao] = useState<string | null>(null);
  const [formulario, setFormulario] =
    useState<EstadoFormulario>(FORMULARIO_INICIAL);

  const carregarClientes = useCallback(async (termo?: string) => {
    setCarregando(true);
    setErroGeral(null);
    try {
      const lista = await listarClientes(termo);
      setClientes(lista);
    } catch (erro) {
      if (erro instanceof ErroApi) {
        setErroGeral(erro.message);
      } else {
        setErroGeral("Erro inesperado ao carregar a lista de clientes.");
      }
    } finally {
      setCarregando(false);
    }
  }, []);

  useEffect(() => {
    let ativo = true;

    listarClientes()
      .then((lista) => {
        if (ativo) {
          setClientes(lista);
        }
      })
      .catch((erro: unknown) => {
        if (!ativo) {
          return;
        }
        if (erro instanceof ErroApi) {
          setErroGeral(erro.message);
        } else {
          setErroGeral("Erro inesperado ao carregar a lista de clientes.");
        }
      })
      .finally(() => {
        if (ativo) {
          setCarregando(false);
        }
      });

    return () => {
      ativo = false;
    };
  }, []);

  function limparFormulario() {
    setIdEdicao(null);
    setFormulario(FORMULARIO_INICIAL);
    setErrosCampos({});
  }

  function selecionarParaEdicao(cliente: Cliente) {
    setIdEdicao(cliente.id);
    setFormulario({
      nome: cliente.nome,
      documento: cliente.documento,
      telefone: cliente.telefone ?? "",
      email: cliente.email ?? "",
      endereco: cliente.endereco ?? "",
    });
    setErrosCampos({});
    setErroGeral(null);
    setMensagemSucesso(null);
  }

  async function aoPesquisar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault();
    await carregarClientes(busca);
  }

  async function aoSubmeter(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault();
    setSalvando(true);
    setErroGeral(null);
    setMensagemSucesso(null);
    setErrosCampos({});

    const payload: ClienteRequisicao = {
      nome: formulario.nome.trim(),
      documento: formulario.documento.trim(),
      telefone: formulario.telefone.trim(),
      email: formulario.email.trim(),
      endereco: formulario.endereco.trim(),
    };

    try {
      if (idEdicao) {
        await atualizarCliente(idEdicao, payload);
        setMensagemSucesso("Cliente atualizado com sucesso.");
      } else {
        await criarCliente(payload);
        setMensagemSucesso("Cliente cadastrado com sucesso.");
      }
      limparFormulario();
      await carregarClientes(busca);
    } catch (erro) {
      if (erro instanceof ErroApi) {
        setErroGeral(erro.message);
        setErrosCampos(erro.errosPorCampo);
      } else {
        setErroGeral("Nao foi possivel salvar os dados do cliente.");
      }
    } finally {
      setSalvando(false);
    }
  }

  async function aoRemover(cliente: Cliente) {
    setErroGeral(null);
    setMensagemSucesso(null);
    try {
      await removerCliente(cliente.id);
      if (idEdicao === cliente.id) {
        limparFormulario();
      }
      setMensagemSucesso(`Cliente "${cliente.nome}" removido com sucesso.`);
      await carregarClientes(busca);
    } catch (erro) {
      if (erro instanceof ErroApi) {
        setErroGeral(erro.message);
      } else {
        setErroGeral("Erro ao remover o cliente selecionado.");
      }
    }
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-end sm:justify-between">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Clientes</h1>
          <p className="mt-1 text-sm text-slate-600">
            Listagem e manutencao de clientes persistidos no MongoDB via os-api.
          </p>
        </div>

        <form onSubmit={aoPesquisar} className="flex gap-2">
          <input
            type="search"
            value={busca}
            onChange={(e) => setBusca(e.target.value)}
            placeholder="Buscar por nome..."
            className="w-full rounded-md border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 placeholder:text-slate-400 focus:border-sky-700 focus:outline-none sm:w-64"
          />
          <button
            type="submit"
            className="rounded-md bg-slate-800 px-4 py-2 text-sm font-medium text-white transition-colors hover:bg-slate-700"
          >
            Buscar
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
              Clientes Cadastrados
            </h2>
            <span className="font-mono text-xs text-slate-500">
              {clientes.length} registro(s)
            </span>
          </div>

          {carregando ? (
            <p className="py-8 text-center text-sm text-slate-500">
              Carregando clientes...
            </p>
          ) : clientes.length === 0 ? (
            <p className="py-8 text-center text-sm text-slate-500">
              Nenhum cliente encontrado. Utilize o formulario ao lado para
              cadastrar.
            </p>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full border-collapse text-left text-sm">
                <thead>
                  <tr className="border-b border-slate-200 text-xs uppercase tracking-wider text-slate-500">
                    <th className="py-2.5 pr-3">Nome</th>
                    <th className="py-2.5 pr-3">CPF / CNPJ</th>
                    <th className="py-2.5 pr-3">Contato</th>
                    <th className="py-2.5 text-right">Acoes</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {clientes.map((cliente) => (
                    <tr key={cliente.id} className="hover:bg-slate-50">
                      <td className="py-3 pr-3 font-medium text-slate-900">
                        <div>{cliente.nome}</div>
                        {cliente.endereco && (
                          <div className="text-xs font-normal text-slate-500">
                            {cliente.endereco}
                          </div>
                        )}
                      </td>
                      <td className="py-3 pr-3 font-mono text-xs text-slate-700">
                        {cliente.documento}
                      </td>
                      <td className="py-3 pr-3 text-xs text-slate-600">
                        <div>{cliente.telefone || "-"}</div>
                        <div>{cliente.email || "-"}</div>
                      </td>
                      <td className="py-3 text-right whitespace-nowrap">
                        <button
                          type="button"
                          onClick={() => selecionarParaEdicao(cliente)}
                          className="mr-2 rounded border border-slate-300 px-2.5 py-1 text-xs font-medium text-slate-700 hover:bg-slate-100"
                        >
                          Editar
                        </button>
                        <button
                          type="button"
                          onClick={() => void aoRemover(cliente)}
                          className="rounded border border-rose-200 bg-rose-50 px-2.5 py-1 text-xs font-medium text-rose-700 hover:bg-rose-100"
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
          <div className="mb-4 flex items-center justify-between">
            <h2 className="text-base font-semibold text-slate-900">
              {idEdicao ? "Editar Cliente" : "Novo Cliente"}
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
                htmlFor="nome"
                className="block text-xs font-semibold text-slate-700"
              >
                Nome completo *
              </label>
              <input
                id="nome"
                type="text"
                required
                value={formulario.nome}
                onChange={(e) =>
                  setFormulario((prev) => ({ ...prev, nome: e.target.value }))
                }
                placeholder="Ex.: Mariana Souza"
                className="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-sm text-slate-900 focus:border-sky-700 focus:outline-none"
              />
              {errosCampos.nome && (
                <p className="mt-1 text-xs text-rose-700">{errosCampos.nome}</p>
              )}
            </div>

            <div>
              <label
                htmlFor="documento"
                className="block text-xs font-semibold text-slate-700"
              >
                CPF / CNPJ *
              </label>
              <input
                id="documento"
                type="text"
                required
                value={formulario.documento}
                onChange={(e) =>
                  setFormulario((prev) => ({
                    ...prev,
                    documento: e.target.value,
                  }))
                }
                placeholder="Ex.: 123.456.789-00"
                className="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 font-mono text-sm text-slate-900 focus:border-sky-700 focus:outline-none"
              />
              {errosCampos.documento && (
                <p className="mt-1 text-xs text-rose-700">
                  {errosCampos.documento}
                </p>
              )}
            </div>

            <div>
              <label
                htmlFor="telefone"
                className="block text-xs font-semibold text-slate-700"
              >
                Telefone
              </label>
              <input
                id="telefone"
                type="text"
                value={formulario.telefone}
                onChange={(e) =>
                  setFormulario((prev) => ({
                    ...prev,
                    telefone: e.target.value,
                  }))
                }
                placeholder="(62) 99999-0000"
                className="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-sm text-slate-900 focus:border-sky-700 focus:outline-none"
              />
            </div>

            <div>
              <label
                htmlFor="email"
                className="block text-xs font-semibold text-slate-700"
              >
                E-mail
              </label>
              <input
                id="email"
                type="email"
                value={formulario.email}
                onChange={(e) =>
                  setFormulario((prev) => ({ ...prev, email: e.target.value }))
                }
                placeholder="cliente@exemplo.com"
                className="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-sm text-slate-900 focus:border-sky-700 focus:outline-none"
              />
              {errosCampos.email && (
                <p className="mt-1 text-xs text-rose-700">
                  {errosCampos.email}
                </p>
              )}
            </div>

            <div>
              <label
                htmlFor="endereco"
                className="block text-xs font-semibold text-slate-700"
              >
                Endereco
              </label>
              <input
                id="endereco"
                type="text"
                value={formulario.endereco}
                onChange={(e) =>
                  setFormulario((prev) => ({
                    ...prev,
                    endereco: e.target.value,
                  }))
                }
                placeholder="Rua, numero, bairro, cidade"
                className="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-sm text-slate-900 focus:border-sky-700 focus:outline-none"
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
                  ? "Atualizar Cliente"
                  : "Cadastrar Cliente"}
            </button>
          </form>
        </section>
      </div>
    </div>
  );
}
