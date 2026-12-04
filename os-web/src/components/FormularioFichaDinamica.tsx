"use client";

import {
  AtributoDinamico,
  FichaEletronico,
  FichaPredialClimatizacao,
  FichaServicoGeral,
  FichaTecnica,
  FichaVeiculo,
  TemplateCategoria,
} from "@/lib/api";

interface PropriedadesFormularioFichaDinamica {
  categoria: string;
  template: TemplateCategoria | null;
  valor: FichaTecnica;
  onChange: (novaFicha: FichaTecnica) => void;
  somenteLeitura?: boolean;
}

/**
 * Cria uma ficha tecnica inicial coerente com o codigo de categoria/template selecionado.
 */
export function criarFichaInicialPorCategoria(
  categoria: string,
  template?: TemplateCategoria | null,
): FichaTecnica {
  const codigo = categoria.trim().toUpperCase();
  if (codigo === "ELETRONICO") {
    return {
      tipoFicha: "ELETRONICO",
      numeroSerie: "",
      processador: "",
      memoriaRam: "",
      armazenamento: "",
      sistemaOperacional: "",
      voltagem: "",
      acessoriosEntregues: "",
      observacoesTecnicas: "",
    };
  }
  if (codigo === "VEICULO") {
    return {
      tipoFicha: "VEICULO",
      placa: "",
      chassi: "",
      anoFabricacao: null,
      quilometragem: null,
      combustivel: "",
      cor: "",
      observacoesTecnicas: "",
    };
  }
  if (codigo === "PREDIAL_CLIMATIZACAO") {
    return {
      tipoFicha: "PREDIAL_CLIMATIZACAO",
      capacidadeBtu: null,
      tensaoEletrica: "",
      tipoGasRefrigerante: "",
      localInstalacao: "",
      ambiente: "",
      pressaoTrabalho: "",
      observacoesTecnicas: "",
    };
  }
  const atributosIniciais: AtributoDinamico[] =
    template && template.camposTecnicos.length > 0
      ? template.camposTecnicos.map((campo) => ({
          chave: campo.chave,
          valor: "",
          unidade: campo.unidade ?? "",
        }))
      : [{ chave: "", valor: "", unidade: "" }];

  return {
    tipoFicha: "SERVICO_GERAL",
    atributos: atributosIniciais,
    observacoesTecnicas: "",
  };
}

function parseNumeroOpcional(texto: string): number | null {
  const limpo = texto.trim();
  if (!limpo) {
    return null;
  }
  const parsed = Number.parseInt(limpo, 10);
  return Number.isNaN(parsed) ? null : parsed;
}

/**
 * Formulario dinamico que adapta os campos tecnicos conforme o TemplateCategoriaDocumento selecionado
 * e permite gerenciar pares chave/valor/unidade dinamicos no modo SERVICO_GERAL (Attribute Pattern).
 */
export function FormularioFichaDinamica({
  categoria,
  template,
  valor,
  onChange,
  somenteLeitura = false,
}: PropriedadesFormularioFichaDinamica) {
  const codigoCategoria = categoria.trim().toUpperCase();
  const mapaCampos = new Map(
    (template?.camposTecnicos ?? []).map((campo) => [campo.chave, campo]),
  );

  const obterRotulo = (chave: string, padrao: string): string => {
    const campo = mapaCampos.get(chave);
    if (!campo) {
      return padrao;
    }
    const unidade = campo.unidade ? ` (${campo.unidade})` : "";
    const obrigatorio = campo.obrigatorio ? " *" : "";
    return `${campo.rotulo}${unidade}${obrigatorio}`;
  };

  const renderizarEletronico = (ficha: FichaEletronico) => (
    <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
      <div>
        <label className="block text-xs font-semibold text-slate-700">
          {obterRotulo("numeroSerie", "Numero de Serie")}
        </label>
        <input
          type="text"
          disabled={somenteLeitura}
          value={ficha.numeroSerie ?? ""}
          onChange={(e) =>
            onChange({ ...ficha, numeroSerie: e.target.value })
          }
          placeholder="Ex.: SN-DELL-2026"
          className="mt-1 w-full rounded-md border border-slate-300 bg-white px-3 py-1.5 text-sm text-slate-900 focus:border-sky-700 focus:outline-none disabled:bg-slate-100"
        />
      </div>
      <div>
        <label className="block text-xs font-semibold text-slate-700">
          {obterRotulo("processador", "Processador")}
        </label>
        <input
          type="text"
          disabled={somenteLeitura}
          value={ficha.processador ?? ""}
          onChange={(e) =>
            onChange({ ...ficha, processador: e.target.value })
          }
          placeholder="Ex.: Intel Core i7-1365U"
          className="mt-1 w-full rounded-md border border-slate-300 bg-white px-3 py-1.5 text-sm text-slate-900 focus:border-sky-700 focus:outline-none disabled:bg-slate-100"
        />
      </div>
      <div>
        <label className="block text-xs font-semibold text-slate-700">
          {obterRotulo("memoriaRam", "Memoria RAM")}
        </label>
        <input
          type="text"
          disabled={somenteLeitura}
          value={ficha.memoriaRam ?? ""}
          onChange={(e) =>
            onChange({ ...ficha, memoriaRam: e.target.value })
          }
          placeholder="Ex.: 16 GB DDR5"
          className="mt-1 w-full rounded-md border border-slate-300 bg-white px-3 py-1.5 text-sm text-slate-900 focus:border-sky-700 focus:outline-none disabled:bg-slate-100"
        />
      </div>
      <div>
        <label className="block text-xs font-semibold text-slate-700">
          {obterRotulo("armazenamento", "Armazenamento")}
        </label>
        <input
          type="text"
          disabled={somenteLeitura}
          value={ficha.armazenamento ?? ""}
          onChange={(e) =>
            onChange({ ...ficha, armazenamento: e.target.value })
          }
          placeholder="Ex.: 512 GB NVMe"
          className="mt-1 w-full rounded-md border border-slate-300 bg-white px-3 py-1.5 text-sm text-slate-900 focus:border-sky-700 focus:outline-none disabled:bg-slate-100"
        />
      </div>
      <div>
        <label className="block text-xs font-semibold text-slate-700">
          {obterRotulo("sistemaOperacional", "Sistema Operacional")}
        </label>
        <input
          type="text"
          disabled={somenteLeitura}
          value={ficha.sistemaOperacional ?? ""}
          onChange={(e) =>
            onChange({ ...ficha, sistemaOperacional: e.target.value })
          }
          placeholder="Ex.: Ubuntu 24.04 / Windows 11"
          className="mt-1 w-full rounded-md border border-slate-300 bg-white px-3 py-1.5 text-sm text-slate-900 focus:border-sky-700 focus:outline-none disabled:bg-slate-100"
        />
      </div>
      <div>
        <label className="block text-xs font-semibold text-slate-700">
          {obterRotulo("voltagem", "Voltagem")}
        </label>
        <input
          type="text"
          disabled={somenteLeitura}
          value={ficha.voltagem ?? ""}
          onChange={(e) => onChange({ ...ficha, voltagem: e.target.value })}
          placeholder="Ex.: Bivolt / 19V"
          className="mt-1 w-full rounded-md border border-slate-300 bg-white px-3 py-1.5 text-sm text-slate-900 focus:border-sky-700 focus:outline-none disabled:bg-slate-100"
        />
      </div>
      <div className="sm:col-span-2">
        <label className="block text-xs font-semibold text-slate-700">
          Acessorios Entregues
        </label>
        <input
          type="text"
          disabled={somenteLeitura}
          value={ficha.acessoriosEntregues ?? ""}
          onChange={(e) =>
            onChange({ ...ficha, acessoriosEntregues: e.target.value })
          }
          placeholder="Ex.: Carregador USB-C, capa protetora"
          className="mt-1 w-full rounded-md border border-slate-300 bg-white px-3 py-1.5 text-sm text-slate-900 focus:border-sky-700 focus:outline-none disabled:bg-slate-100"
        />
      </div>
    </div>
  );

  const renderizarVeiculo = (ficha: FichaVeiculo) => (
    <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
      <div>
        <label className="block text-xs font-semibold text-slate-700">
          {obterRotulo("placa", "Placa")}
        </label>
        <input
          type="text"
          disabled={somenteLeitura}
          value={ficha.placa ?? ""}
          onChange={(e) => onChange({ ...ficha, placa: e.target.value })}
          placeholder="Ex.: ABC1D23"
          className="mt-1 w-full rounded-md border border-slate-300 bg-white px-3 py-1.5 text-sm font-mono text-slate-900 focus:border-sky-700 focus:outline-none disabled:bg-slate-100"
        />
      </div>
      <div>
        <label className="block text-xs font-semibold text-slate-700">
          {obterRotulo("chassi", "Chassi (VIN)")}
        </label>
        <input
          type="text"
          disabled={somenteLeitura}
          value={ficha.chassi ?? ""}
          onChange={(e) => onChange({ ...ficha, chassi: e.target.value })}
          placeholder="Ex.: 9BRBL3HE8P0123456"
          className="mt-1 w-full rounded-md border border-slate-300 bg-white px-3 py-1.5 text-sm font-mono text-slate-900 focus:border-sky-700 focus:outline-none disabled:bg-slate-100"
        />
      </div>
      <div>
        <label className="block text-xs font-semibold text-slate-700">
          {obterRotulo("anoFabricacao", "Ano de Fabricacao")}
        </label>
        <input
          type="number"
          disabled={somenteLeitura}
          value={ficha.anoFabricacao ?? ""}
          onChange={(e) =>
            onChange({
              ...ficha,
              anoFabricacao: parseNumeroOpcional(e.target.value),
            })
          }
          placeholder="2024"
          className="mt-1 w-full rounded-md border border-slate-300 bg-white px-3 py-1.5 text-sm text-slate-900 focus:border-sky-700 focus:outline-none disabled:bg-slate-100"
        />
      </div>
      <div>
        <label className="block text-xs font-semibold text-slate-700">
          {obterRotulo("quilometragem", "Quilometragem (km)")}
        </label>
        <input
          type="number"
          disabled={somenteLeitura}
          value={ficha.quilometragem ?? ""}
          onChange={(e) =>
            onChange({
              ...ficha,
              quilometragem: parseNumeroOpcional(e.target.value),
            })
          }
          placeholder="34500"
          className="mt-1 w-full rounded-md border border-slate-300 bg-white px-3 py-1.5 text-sm font-mono text-slate-900 focus:border-sky-700 focus:outline-none disabled:bg-slate-100"
        />
      </div>
      <div>
        <label className="block text-xs font-semibold text-slate-700">
          {obterRotulo("combustivel", "Combustivel")}
        </label>
        <input
          type="text"
          disabled={somenteLeitura}
          value={ficha.combustivel ?? ""}
          onChange={(e) => onChange({ ...ficha, combustivel: e.target.value })}
          placeholder="Ex.: Flex, Diesel, Eletrico"
          className="mt-1 w-full rounded-md border border-slate-300 bg-white px-3 py-1.5 text-sm text-slate-900 focus:border-sky-700 focus:outline-none disabled:bg-slate-100"
        />
      </div>
      <div>
        <label className="block text-xs font-semibold text-slate-700">
          {obterRotulo("cor", "Cor")}
        </label>
        <input
          type="text"
          disabled={somenteLeitura}
          value={ficha.cor ?? ""}
          onChange={(e) => onChange({ ...ficha, cor: e.target.value })}
          placeholder="Ex.: Prata"
          className="mt-1 w-full rounded-md border border-slate-300 bg-white px-3 py-1.5 text-sm text-slate-900 focus:border-sky-700 focus:outline-none disabled:bg-slate-100"
        />
      </div>
    </div>
  );

  const renderizarPredial = (ficha: FichaPredialClimatizacao) => (
    <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
      <div>
        <label className="block text-xs font-semibold text-slate-700">
          {obterRotulo("capacidadeBtu", "Capacidade Termica (BTU/h)")}
        </label>
        <input
          type="number"
          disabled={somenteLeitura}
          value={ficha.capacidadeBtu ?? ""}
          onChange={(e) =>
            onChange({
              ...ficha,
              capacidadeBtu: parseNumeroOpcional(e.target.value),
            })
          }
          placeholder="24000"
          className="mt-1 w-full rounded-md border border-slate-300 bg-white px-3 py-1.5 text-sm font-mono text-slate-900 focus:border-sky-700 focus:outline-none disabled:bg-slate-100"
        />
      </div>
      <div>
        <label className="block text-xs font-semibold text-slate-700">
          {obterRotulo("tensaoEletrica", "Tensao Eletrica")}
        </label>
        <input
          type="text"
          disabled={somenteLeitura}
          value={ficha.tensaoEletrica ?? ""}
          onChange={(e) =>
            onChange({ ...ficha, tensaoEletrica: e.target.value })
          }
          placeholder="Ex.: 220V Monofasico"
          className="mt-1 w-full rounded-md border border-slate-300 bg-white px-3 py-1.5 text-sm text-slate-900 focus:border-sky-700 focus:outline-none disabled:bg-slate-100"
        />
      </div>
      <div>
        <label className="block text-xs font-semibold text-slate-700">
          {obterRotulo("tipoGasRefrigerante", "Gas Refrigerante")}
        </label>
        <input
          type="text"
          disabled={somenteLeitura}
          value={ficha.tipoGasRefrigerante ?? ""}
          onChange={(e) =>
            onChange({ ...ficha, tipoGasRefrigerante: e.target.value })
          }
          placeholder="Ex.: R-410A / R-32"
          className="mt-1 w-full rounded-md border border-slate-300 bg-white px-3 py-1.5 text-sm text-slate-900 focus:border-sky-700 focus:outline-none disabled:bg-slate-100"
        />
      </div>
      <div>
        <label className="block text-xs font-semibold text-slate-700">
          {obterRotulo("localInstalacao", "Local de Instalacao")}
        </label>
        <input
          type="text"
          disabled={somenteLeitura}
          value={ficha.localInstalacao ?? ""}
          onChange={(e) =>
            onChange({ ...ficha, localInstalacao: e.target.value })
          }
          placeholder="Ex.: Bloco B - 2o andar"
          className="mt-1 w-full rounded-md border border-slate-300 bg-white px-3 py-1.5 text-sm text-slate-900 focus:border-sky-700 focus:outline-none disabled:bg-slate-100"
        />
      </div>
      <div>
        <label className="block text-xs font-semibold text-slate-700">
          {obterRotulo("ambiente", "Ambiente Atendido")}
        </label>
        <input
          type="text"
          disabled={somenteLeitura}
          value={ficha.ambiente ?? ""}
          onChange={(e) => onChange({ ...ficha, ambiente: e.target.value })}
          placeholder="Ex.: Laboratorio de Redes"
          className="mt-1 w-full rounded-md border border-slate-300 bg-white px-3 py-1.5 text-sm text-slate-900 focus:border-sky-700 focus:outline-none disabled:bg-slate-100"
        />
      </div>
      <div>
        <label className="block text-xs font-semibold text-slate-700">
          {obterRotulo("pressaoTrabalho", "Pressao de Trabalho")}
        </label>
        <input
          type="text"
          disabled={somenteLeitura}
          value={ficha.pressaoTrabalho ?? ""}
          onChange={(e) =>
            onChange({ ...ficha, pressaoTrabalho: e.target.value })
          }
          placeholder="Ex.: 125 PSI"
          className="mt-1 w-full rounded-md border border-slate-300 bg-white px-3 py-1.5 text-sm text-slate-900 focus:border-sky-700 focus:outline-none disabled:bg-slate-100"
        />
      </div>
    </div>
  );

  const renderizarServicoGeral = (ficha: FichaServicoGeral) => {
    const atributos = ficha.atributos ?? [];

    const atualizarAtributo = (
      indice: number,
      campo: keyof AtributoDinamico,
      novoValor: string,
    ) => {
      const proximos = atributos.map((item, idx) =>
        idx === indice ? { ...item, [campo]: novoValor } : item,
      );
      onChange({ ...ficha, atributos: proximos });
    };

    const adicionarAtributo = (chave = "", unidade = "") => {
      onChange({
        ...ficha,
        atributos: [...atributos, { chave, valor: "", unidade }],
      });
    };

    const removerAtributo = (indice: number) => {
      const filtrados = atributos.filter((_, idx) => idx !== indice);
      onChange({
        ...ficha,
        atributos:
          filtrados.length > 0
            ? filtrados
            : [{ chave: "", valor: "", unidade: "" }],
      });
    };

    return (
      <div className="space-y-3">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <p className="text-xs font-semibold text-slate-700">
            Atributos Dinamicos (Attribute Pattern — chave / valor / unidade)
          </p>
          {!somenteLeitura && (
            <button
              type="button"
              onClick={() => adicionarAtributo()}
              className="rounded-md border border-sky-700 px-2.5 py-1 text-xs font-semibold text-sky-700 transition-colors hover:bg-sky-50"
            >
              + Adicionar atributo
            </button>
          )}
        </div>

        {!somenteLeitura && template && template.camposTecnicos.length > 0 && (
          <div className="flex flex-wrap items-center gap-1.5">
            <span className="text-[11px] text-slate-500">
              Sugestoes do template:
            </span>
            {template.camposTecnicos.map((sugestao) => (
              <button
                key={sugestao.chave}
                type="button"
                onClick={() =>
                  adicionarAtributo(sugestao.chave, sugestao.unidade ?? "")
                }
                className="rounded-full bg-slate-100 px-2 py-0.5 text-[11px] font-medium text-slate-700 hover:bg-slate-200"
              >
                + {sugestao.rotulo}
                {sugestao.unidade ? ` (${sugestao.unidade})` : ""}
              </button>
            ))}
          </div>
        )}

        <div className="space-y-2">
          {atributos.map((attr, idx) => (
            <div
              key={idx}
              className="grid grid-cols-1 gap-2 rounded-md border border-slate-200 bg-slate-50 p-2 sm:grid-cols-12"
            >
              <input
                type="text"
                disabled={somenteLeitura}
                value={attr.chave}
                onChange={(e) => atualizarAtributo(idx, "chave", e.target.value)}
                placeholder="Chave (ex.: potencia)"
                aria-label={`Chave do atributo ${idx + 1}`}
                className="sm:col-span-4 rounded-md border border-slate-300 bg-white px-2.5 py-1.5 text-xs font-mono text-slate-900 focus:border-sky-700 focus:outline-none disabled:bg-slate-100"
              />
              <input
                type="text"
                disabled={somenteLeitura}
                value={attr.valor}
                onChange={(e) => atualizarAtributo(idx, "valor", e.target.value)}
                placeholder="Valor (ex.: 3000)"
                aria-label={`Valor do atributo ${idx + 1}`}
                className="sm:col-span-4 rounded-md border border-slate-300 bg-white px-2.5 py-1.5 text-xs text-slate-900 focus:border-sky-700 focus:outline-none disabled:bg-slate-100"
              />
              <input
                type="text"
                disabled={somenteLeitura}
                value={attr.unidade ?? ""}
                onChange={(e) =>
                  atualizarAtributo(idx, "unidade", e.target.value)
                }
                placeholder="Unidade (ex.: W)"
                aria-label={`Unidade do atributo ${idx + 1}`}
                className="sm:col-span-3 rounded-md border border-slate-300 bg-white px-2.5 py-1.5 text-xs text-slate-900 focus:border-sky-700 focus:outline-none disabled:bg-slate-100"
              />
              {!somenteLeitura && (
                <button
                  type="button"
                  onClick={() => removerAtributo(idx)}
                  className="sm:col-span-1 rounded-md border border-rose-200 bg-white px-2 py-1 text-xs font-semibold text-rose-700 hover:bg-rose-50"
                  title="Remover atributo"
                >
                  X
                </button>
              )}
            </div>
          ))}
        </div>
      </div>
    );
  };

  return (
    <div className="space-y-4 rounded-lg border border-slate-200 bg-white p-4">
      <div className="flex flex-wrap items-center justify-between gap-2 border-b border-slate-100 pb-2">
        <div>
          <h4 className="text-sm font-semibold text-slate-900">
            Ficha Tecnica Dinamica —{" "}
            {template?.nomeExibicao ?? codigoCategoria}
          </h4>
          <p className="text-xs text-slate-500">
            Discriminador ODM:{" "}
            <span className="font-mono text-sky-700">{valor.tipoFicha}</span>
          </p>
        </div>
      </div>

      {template && template.checklistInspecao.length > 0 && (
        <div className="rounded-md bg-slate-50 p-3">
          <p className="text-xs font-semibold text-slate-700">
            Checklist de Inspecao ({template.codigoCategoria})
          </p>
          <ul className="mt-1.5 list-disc space-y-1 pl-4 text-xs text-slate-600">
            {template.checklistInspecao.map((item, idx) => (
              <li key={idx}>{item}</li>
            ))}
          </ul>
        </div>
      )}

      {valor.tipoFicha === "ELETRONICO" && renderizarEletronico(valor)}
      {valor.tipoFicha === "VEICULO" && renderizarVeiculo(valor)}
      {valor.tipoFicha === "PREDIAL_CLIMATIZACAO" && renderizarPredial(valor)}
      {valor.tipoFicha === "SERVICO_GERAL" && renderizarServicoGeral(valor)}

      <div>
        <label className="block text-xs font-semibold text-slate-700">
          Observacoes Tecnicas da Ficha
        </label>
        <textarea
          rows={2}
          disabled={somenteLeitura}
          value={valor.observacoesTecnicas ?? ""}
          onChange={(e) =>
            onChange({ ...valor, observacoesTecnicas: e.target.value })
          }
          placeholder="Condicoes fisicas, leituras de bancada ou observacoes especificas..."
          className="mt-1 w-full rounded-md border border-slate-300 bg-white px-3 py-1.5 text-sm text-slate-900 focus:border-sky-700 focus:outline-none disabled:bg-slate-100"
        />
      </div>
    </div>
  );
}
