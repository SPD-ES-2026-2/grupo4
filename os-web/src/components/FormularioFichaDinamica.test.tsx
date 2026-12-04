import { cleanup, fireEvent, render, screen } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import {
  criarFichaInicialPorCategoria,
  FormularioFichaDinamica,
} from "./FormularioFichaDinamica";
import { FichaServicoGeral, TemplateCategoria } from "@/lib/api";

describe("FormularioFichaDinamica.tsx", () => {
  afterEach(() => {
    cleanup();
  });

  it("deve renderizar campos especificos de ELETRONICO e propagar alteracoes", () => {
    const onChange = vi.fn();
    const ficha = criarFichaInicialPorCategoria("ELETRONICO");

    render(
      <FormularioFichaDinamica
        categoria="ELETRONICO"
        template={null}
        valor={ficha}
        onChange={onChange}
      />,
    );

    expect(screen.getByText("ELETRONICO")).toBeTruthy();
    const campoProcessador = screen.getByPlaceholderText(
      /Intel Core i7-1365U/i,
    );
    fireEvent.change(campoProcessador, { target: { value: "AMD Ryzen 7" } });

    expect(onChange).toHaveBeenCalledWith(
      expect.objectContaining({
        tipoFicha: "ELETRONICO",
        processador: "AMD Ryzen 7",
      }),
    );
  });

  it("deve renderizar campos especificos de VEICULO e PREDIAL_CLIMATIZACAO", () => {
    const onChange = vi.fn();

    render(
      <FormularioFichaDinamica
        categoria="VEICULO"
        template={null}
        valor={criarFichaInicialPorCategoria("VEICULO")}
        onChange={onChange}
      />,
    );
    expect(screen.getByPlaceholderText(/ABC1D23/i)).toBeTruthy();

    cleanup();
    render(
      <FormularioFichaDinamica
        categoria="PREDIAL_CLIMATIZACAO"
        template={null}
        valor={criarFichaInicialPorCategoria("PREDIAL_CLIMATIZACAO")}
        onChange={onChange}
      />,
    );
    expect(screen.getByPlaceholderText(/R-410A/i)).toBeTruthy();
  });

  it("deve permitir adicionar e preencher atributos dinamicos (Attribute Pattern) em SERVICO_GERAL", () => {
    const onChange = vi.fn();
    const templateSolar: TemplateCategoria = {
      id: "tpl-solar",
      codigoCategoria: "ENERGIA_SOLAR",
      nomeExibicao: "Sistemas Fotovoltaicos",
      descricao: "Checklist solar",
      padraoSistema: false,
      checklistInspecao: ["Verificar string box"],
      camposTecnicos: [
        {
          chave: "potencia",
          rotulo: "Potencia Nominal",
          unidade: "kWp",
          obrigatorio: true,
        },
      ],
      criadoEm: "2026-12-03T10:00:00Z",
      atualizadoEm: "2026-12-03T10:00:00Z",
    };

    const fichaInicial = criarFichaInicialPorCategoria(
      "ENERGIA_SOLAR",
      templateSolar,
    ) as FichaServicoGeral;
    expect(fichaInicial.tipoFicha).toBe("SERVICO_GERAL");
    expect(fichaInicial.atributos).toHaveLength(1);
    expect(fichaInicial.atributos[0].chave).toBe("potencia");

    render(
      <FormularioFichaDinamica
        categoria="ENERGIA_SOLAR"
        template={templateSolar}
        valor={fichaInicial}
        onChange={onChange}
      />,
    );

    expect(screen.getByText("Verificar string box")).toBeTruthy();
    fireEvent.click(screen.getByText("+ Adicionar atributo"));

    expect(onChange).toHaveBeenCalledWith(
      expect.objectContaining({
        tipoFicha: "SERVICO_GERAL",
        atributos: [
          { chave: "potencia", valor: "", unidade: "kWp" },
          { chave: "", valor: "", unidade: "" },
        ],
      }),
    );
  });
});
