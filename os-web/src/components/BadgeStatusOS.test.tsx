import { cleanup, render, screen } from "@testing-library/react";
import { afterEach, describe, expect, it } from "vitest";
import { BadgeStatusOS, obterRotuloStatusOS } from "./BadgeStatusOS";
import { StatusOrdemServico } from "@/lib/api";

describe("BadgeStatusOS.tsx", () => {
  afterEach(() => {
    cleanup();
  });

  const cenarios: Array<{
    status: StatusOrdemServico;
    rotulo: string;
    classeEsperada: string;
  }> = [
    { status: "ABERTA", rotulo: "Aberta", classeEsperada: "bg-sky-100" },
    {
      status: "EM_DIAGNOSTICO",
      rotulo: "Em Diagnostico",
      classeEsperada: "bg-violet-100",
    },
    {
      status: "AGUARDANDO_APROVACAO",
      rotulo: "Aguardando Aprovacao",
      classeEsperada: "bg-amber-100",
    },
    {
      status: "EM_EXECUCAO",
      rotulo: "Em Execucao",
      classeEsperada: "bg-cyan-100",
    },
    {
      status: "CONCLUIDA",
      rotulo: "Concluida",
      classeEsperada: "bg-emerald-100",
    },
    { status: "CANCELADA", rotulo: "Cancelada", classeEsperada: "bg-rose-100" },
  ];

  it("deve renderizar rotulo em pt-BR e cor oficial para cada um dos 6 status da OS", () => {
    for (const cenario of cenarios) {
      cleanup();
      render(<BadgeStatusOS status={cenario.status} />);
      const elemento = screen.getByText(cenario.rotulo);
      expect(elemento).toBeTruthy();
      expect(elemento.className).toContain(cenario.classeEsperada);
      expect(obterRotuloStatusOS(cenario.status)).toBe(cenario.rotulo);
    }
  });
});
