"use client";

import { FormEvent, useCallback, useEffect, useState } from "react";
import {
  CampoTemplate,
  criarTemplateCategoria,
  ErroApi,
  listarTemplatesCategoria,
  TemplateCategoria,
  TemplateCategoriaRequisicao,
} from "@/lib/api";

interface EstadoNovoTemplate {
  codigoCategoria: string;
  nomeExibicao: string;
  descricao: string;
  checklistTexto: string;
  camposTecnicos: CampoTemplate[];
}

const ESTADO_INICIAL: EstadoNovoTemplate = {
  codigoCategoria: "",
  nomeExibicao: "",
  descricao: "",
  checklistTexto: "",
  camposTecnicos: [
    { chave: "", rotulo: "", unidade: "", obrigatorio: false },
  ],
};

function normalizarCodigo(texto: string): string {
  return texto
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "")
    .toUpperCase()
    .replace(/[^A-Z0-9_]+/g, "_")
    .replace(/^_+|_+$/g, "");
}

export function GestaoTemplates() {
  const [templates, setTemplates] = useState<TemplateCategoria[]>([]);
  const [carregando, setCarregando] = useState(true);
  const [salvando, setSalvando] = useState(false);
  const [erroGeral, setErroGeral] = useState<string | null>(null);
  const [mensagemSucesso, setMensagemSucesso] = useState<string | null>(null);
  const [errosCampos, setErrosCampos] = useState<Record<string, string>>({});
  const [formulario, setFormulario] =
    useState<EstadoNovoTemplate>(ESTADO_INICIAL);

  const carregarTemplates = useCallback(async () => {
    setCarregando(true);
    setErroGeral(null);
    try {
      const lista = await listarTemplatesCategoria();
      setTemplates(lista);
    } catch (erro) {
      if (erro instanceof ErroApi) {
        setErroGeral(erro.message);
      } else {
        setErroGeral("Erro inesperado ao carregar templates de categoria.");
      }
    } finally {
      setCarregando(false);
    }
  }, []);

  useEffect(() => {
    let montado = true;

    listarTemplatesCategoria()
      .then((lista) => {
        if (montado) {
          setTemplates(lista);
        }
      })
      .catch((erro: unknown) => {
        if (!montado) {
          return;
        }
        if (erro instanceof ErroApi) {
          setErroGeral(erro.message);
        } else {
          setErroGeral("Erro inesperado ao carregar templates de categoria.");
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

  function atualizarCampoTemplate(
    indice: number,
    campo: keyof CampoTemplate,
    valor: string | boolean,
  ) {
    setFormulario((prev) => ({
      ...prev,
      camposTecnicos: prev.camposTecnicos.map((item, idx) =>
        idx === indice ? { ...item, [campo]: valor } : item,
      ),
    }));
  }

  function adicionarCampoTemplate() {
    setFormulario((prev) => ({
      ...prev,
      camposTecnicos: [
        ...prev.camposTecnicos,
        { chave: "", rotulo: "", unidade: "", obrigatorio: false },
      ],
    }));
  }

  function removerCampoTemplate(indice: number) {
    setFormulario((prev) => {
      const filtrados = prev.camposTecnicos.filter((_, idx) => idx !== indice);
      return {
        ...prev,
        camposTecnicos:
          filtrados.length > 0
            ? filtrados
            : [{ chave: "", rotulo: "", unidade: "", obrigatorio: false }],
      };
    });
  }

  async function aoSubmeter(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault();
    setSalvando(true);
    setErroGeral(null);
    setMensagemSucesso(null);
    setErrosCampos({});

    const itensChecklist = formulario.checklistTexto
      .split("\n")
      .map((linha) => linha.trim())
      .filter((linha) => linha.length > 0);

    const camposValidos = formulario.camposTecnicos
      .map((c) => ({
        chave: c.chave.trim(),
        rotulo: c.rotulo.trim(),
        unidade: (c.unidade ?? "").trim(),
        obrigatorio: c.obrigatorio,
      }))
      .filter((c) => c.chave.length > 0 && c.rotulo.length > 0);

    const payload: TemplateCategoriaRequisicao = {
      codigoCategoria: normalizarCodigo(formulario.codigoCategoria),
      nomeExibicao: formulario.nomeExibicao.trim(),
      descricao: formulario.descricao.trim(),
      checklistInspecao: itensChecklist,
      camposTecnicos: camposValidos,
    };

    try {
      const criado = await criarTemplateCategoria(payload);
      setMensagemSucesso(
        `Categoria customizada "${criado.nomeExibicao}" (${criado.codigoCategoria}) criada com sucesso.`,
      );
      setFormulario(ESTADO_INICIAL);
      await carregarTemplates();
    } catch (erro) {
      if (erro instanceof ErroApi) {
        setErroGeral(erro.message);
        setErrosCampos(erro.errosPorCampo);
      } else {
        setErroGeral("Nao foi possivel cadastrar a nova categoria.");
      }
    } finally {
      setSalvando(false);
    }
  }

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">
          Templates e Checklists por Setor
        </h1>
        <p className="mt-1 text-sm text-slate-600">
          Visualize os checklists padrao provisionados no MongoDB e crie novas
          categorias customizadas com atributos dinamicos.
        </p>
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
        <section className="space-y-4 lg:col-span-2">
          <div className="flex items-center justify-between">
            <h2 className="text-base font-semibold text-slate-900">
              Categorias Disponiveis
            </h2>
            <span className="font-mono text-xs text-slate-500">
              {templates.length} template(s)
            </span>
          </div>

          {carregando ? (
            <div className="rounded-lg border border-slate-200 bg-white p-8 text-center text-sm text-slate-500">
              Carregando templates do MongoDB...
            </div>
          ) : templates.length === 0 ? (
            <div className="rounded-lg border border-slate-200 bg-white p-8 text-center text-sm text-slate-500">
              Nenhum template cadastrado ainda.
            </div>
          ) : (
            <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
              {templates.map((template) => (
                <article
                  key={template.id}
                  className="flex flex-col justify-between rounded-lg border border-slate-200 bg-white p-5 shadow-xs"
                >
                  <div>
                    <div className="flex items-start justify-between gap-2">
                      <div>
                        <span className="font-mono text-xs font-semibold text-sky-700">
                          {template.codigoCategoria}
                        </span>
                        <h3 className="mt-0.5 text-base font-semibold text-slate-900">
                          {template.nomeExibicao}
                        </h3>
                      </div>
                      <span
                        className={`rounded-full px-2.5 py-0.5 text-[11px] font-semibold ${
                          template.padraoSistema
                            ? "bg-slate-100 text-slate-700"
                            : "bg-emerald-100 text-emerald-800"
                        }`}
                      >
                        {template.padraoSistema ? "Padrao" : "Customizado"}
                      </span>
                    </div>

                    {template.descricao && (
                      <p className="mt-2 text-xs leading-relaxed text-slate-600">
                        {template.descricao}
                      </p>
                    )}

                    <div className="mt-4">
                      <h4 className="text-xs font-semibold uppercase tracking-wider text-slate-500">
                        Checklist de Inspecao ({template.checklistInspecao.length})
                      </h4>
                      {template.checklistInspecao.length === 0 ? (
                        <p className="mt-1 text-xs text-slate-400">
                          Sem itens de checklist cadastrados.
                        </p>
                      ) : (
                        <ul className="mt-1.5 space-y-1 text-xs text-slate-700">
                          {template.checklistInspecao.map((item, idx) => (
                            <li key={idx} className="flex items-start gap-2">
                              <span className="mt-1 h-1.5 w-1.5 shrink-0 rounded-full bg-sky-600" />
                              <span>{item}</span>
                            </li>
                          ))}
                        </ul>
                      )}
                    </div>

                    <div className="mt-4">
                      <h4 className="text-xs font-semibold uppercase tracking-wider text-slate-500">
                        Campos Tecnicos ({template.camposTecnicos.length})
                      </h4>
                      {template.camposTecnicos.length === 0 ? (
                        <p className="mt-1 text-xs text-slate-400">
                          Sem campos tecnicos definidos.
                        </p>
                      ) : (
                        <div className="mt-1.5 flex flex-wrap gap-1.5">
                          {template.camposTecnicos.map((campo, idx) => (
                            <span
                              key={idx}
                              className="rounded border border-slate-200 bg-slate-50 px-2 py-0.5 text-[11px] text-slate-700"
                            >
                              <span className="font-medium">{campo.rotulo}</span>
                              {campo.unidade ? (
                                <span className="ml-1 font-mono text-slate-500">
                                  ({campo.unidade})
                                </span>
                              ) : null}
                              {campo.obrigatorio ? (
                                <span className="ml-1 text-rose-600">*</span>
                              ) : null}
                            </span>
                          ))}
                        </div>
                      )}
                    </div>
                  </div>
                </article>
              ))}
            </div>
          )}
        </section>

        <section className="rounded-lg border border-slate-200 bg-white p-5 shadow-xs h-fit">
          <h2 className="text-base font-semibold text-slate-900">
            Nova Categoria Customizada
          </h2>
          <p className="mt-1 text-xs text-slate-500">
            Crie setores sob demanda (ex.: ENERGIA_SOLAR, EQUIPAMENTO_MEDICO) sem
            alterar o banco relacional.
          </p>

          <form onSubmit={aoSubmeter} className="mt-4 space-y-3.5">
            <div>
              <label
                htmlFor="codigoCategoria"
                className="block text-xs font-semibold text-slate-700"
              >
                Codigo da categoria *
              </label>
              <input
                id="codigoCategoria"
                type="text"
                required
                value={formulario.codigoCategoria}
                onChange={(e) =>
                  setFormulario((prev) => ({
                    ...prev,
                    codigoCategoria: e.target.value.toUpperCase(),
                  }))
                }
                placeholder="Ex.: ENERGIA_SOLAR"
                className="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 font-mono text-sm text-slate-900 focus:border-sky-700 focus:outline-none"
              />
              {errosCampos.codigoCategoria && (
                <p className="mt-1 text-xs text-rose-700">
                  {errosCampos.codigoCategoria}
                </p>
              )}
            </div>

            <div>
              <label
                htmlFor="nomeExibicao"
                className="block text-xs font-semibold text-slate-700"
              >
                Nome de exibicao *
              </label>
              <input
                id="nomeExibicao"
                type="text"
                required
                value={formulario.nomeExibicao}
                onChange={(e) =>
                  setFormulario((prev) => ({
                    ...prev,
                    nomeExibicao: e.target.value,
                  }))
                }
                placeholder="Ex.: Sistemas Fotovoltaicos"
                className="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-sm text-slate-900 focus:border-sky-700 focus:outline-none"
              />
              {errosCampos.nomeExibicao && (
                <p className="mt-1 text-xs text-rose-700">
                  {errosCampos.nomeExibicao}
                </p>
              )}
            </div>

            <div>
              <label
                htmlFor="descricao"
                className="block text-xs font-semibold text-slate-700"
              >
                Descricao
              </label>
              <input
                id="descricao"
                type="text"
                value={formulario.descricao}
                onChange={(e) =>
                  setFormulario((prev) => ({
                    ...prev,
                    descricao: e.target.value,
                  }))
                }
                placeholder="Resumo do tipo de equipamento atendido"
                className="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-sm text-slate-900 focus:border-sky-700 focus:outline-none"
              />
            </div>

            <div>
              <label
                htmlFor="checklistTexto"
                className="block text-xs font-semibold text-slate-700"
              >
                Itens de checklist (um por linha)
              </label>
              <textarea
                id="checklistTexto"
                rows={4}
                value={formulario.checklistTexto}
                onChange={(e) =>
                  setFormulario((prev) => ({
                    ...prev,
                    checklistTexto: e.target.value,
                  }))
                }
                placeholder={
                  "Medir tensao de circuito aberto dos paineis\nVerificar string box e DPS\nInspecionar inversor e aterramento"
                }
                className="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-xs text-slate-900 focus:border-sky-700 focus:outline-none"
              />
            </div>

            <div className="rounded-md border border-slate-200 bg-slate-50 p-3 space-y-2">
              <div className="flex items-center justify-between">
                <span className="text-xs font-semibold text-slate-800">
                  Campos Tecnicos Sugeridos
                </span>
                <button
                  type="button"
                  onClick={adicionarCampoTemplate}
                  className="text-xs font-medium text-sky-700 hover:underline"
                >
                  + Campo
                </button>
              </div>

              {formulario.camposTecnicos.map((campo, indice) => (
                <div
                  key={indice}
                  className="space-y-1.5 rounded border border-slate-200 bg-white p-2"
                >
                  <div className="grid grid-cols-2 gap-1.5">
                    <input
                      type="text"
                      placeholder="Chave (ex.: potencia_kwp)"
                      value={campo.chave}
                      onChange={(e) =>
                        atualizarCampoTemplate(indice, "chave", e.target.value)
                      }
                      className="rounded border border-slate-300 px-2 py-1 font-mono text-xs text-slate-900"
                    />
                    <input
                      type="text"
                      placeholder="Rotulo (ex.: Potencia)"
                      value={campo.rotulo}
                      onChange={(e) =>
                        atualizarCampoTemplate(indice, "rotulo", e.target.value)
                      }
                      className="rounded border border-slate-300 px-2 py-1 text-xs text-slate-900"
                    />
                  </div>
                  <div className="flex items-center justify-between gap-2">
                    <input
                      type="text"
                      placeholder="Unidade (ex.: kWp)"
                      value={campo.unidade ?? ""}
                      onChange={(e) =>
                        atualizarCampoTemplate(
                          indice,
                          "unidade",
                          e.target.value,
                        )
                      }
                      className="w-28 rounded border border-slate-300 px-2 py-1 text-xs text-slate-900"
                    />
                    <label className="flex items-center gap-1.5 text-xs text-slate-700">
                      <input
                        type="checkbox"
                        checked={campo.obrigatorio}
                        onChange={(e) =>
                          atualizarCampoTemplate(
                            indice,
                            "obrigatorio",
                            e.target.checked,
                          )
                        }
                      />
                      Obrigatorio
                    </label>
                    <button
                      type="button"
                      onClick={() => removerCampoTemplate(indice)}
                      className="text-xs font-medium text-rose-700 hover:underline"
                    >
                      Remover
                    </button>
                  </div>
                </div>
              ))}
            </div>

            <button
              type="submit"
              disabled={salvando}
              className="w-full rounded-md bg-sky-700 px-4 py-2.5 text-sm font-semibold text-white transition-colors hover:bg-sky-800 disabled:opacity-60"
            >
              {salvando ? "Criando..." : "Criar Categoria Customizada"}
            </button>
          </form>
        </section>
      </div>
    </div>
  );
}
