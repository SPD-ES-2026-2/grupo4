import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { HistoricoRevisoes } from "./HistoricoRevisoes";
import { RevisaoOrcamento } from "@/lib/api";

describe("HistoricoRevisoes.tsx", () => {
  it("deve exibir evolucao de revisoes v1 -> v2 formatada em BRL com itens snapshot", () => {
    const revisoes: RevisaoOrcamento[] = [
      {
        versao: 1,
        registradaEm: "2026-12-03T10:00:00Z",
        autor: "PortalWeb",
        motivo: "ABERTURA",
        statusNoMomento: "ABERTA",
        valorEstimado: 200,
        valorTotalPecas: 200,
        valorTotalServicos: 0,
        valorTotalGeral: 200,
        itensSnapshot: [
          {
            codigo: "PEC-01",
            nome: "Bateria 6 Celulas",
            tipo: "PECA",
            quantidade: 1,
            valorUnitario: 200,
            desconto: 0,
            subtotal: 200,
          },
        ],
      },
      {
        versao: 2,
        registradaEm: "2026-12-03T11:30:00Z",
        autor: "Tecnico",
        motivo: "ATUALIZACAO_ITENS",
        statusNoMomento: "AGUARDANDO_APROVACAO",
        valorEstimado: 200,
        valorTotalPecas: 200,
        valorTotalServicos: 150,
        valorTotalGeral: 350,
        itensSnapshot: [
          {
            codigo: "PEC-01",
            nome: "Bateria 6 Celulas",
            tipo: "PECA",
            quantidade: 1,
            valorUnitario: 200,
            desconto: 0,
            subtotal: 200,
          },
          {
            codigo: "SRV-01",
            nome: "Mao de obra tecnica",
            tipo: "SERVICO",
            quantidade: 1.5,
            valorUnitario: 100,
            desconto: 0,
            subtotal: 150,
          },
        ],
      },
    ];

    render(<HistoricoRevisoes revisoes={revisoes} />);

    expect(screen.getAllByText("v1").length).toBeGreaterThanOrEqual(1);
    expect(screen.getAllByText("v2").length).toBeGreaterThanOrEqual(1);
    expect(screen.getByText(/v1 -> v2/i)).toBeTruthy();
    expect(screen.getAllByText(/350,00/).length).toBeGreaterThanOrEqual(1);
    expect(screen.getByText("Mao de obra tecnica")).toBeTruthy();
  });

  it("deve exibir estado vazio quando nao houver revisoes registradas", () => {
    render(<HistoricoRevisoes revisoes={[]} />);
    expect(
      screen.getByText(/Nenhuma revisao de orcamento registrada/i),
    ).toBeTruthy();
  });
});
