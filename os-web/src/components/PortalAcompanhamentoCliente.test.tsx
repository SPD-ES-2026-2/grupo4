import {
  cleanup,
  fireEvent,
  render,
  screen,
  waitFor,
} from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { PortalAcompanhamentoCliente } from "./PortalAcompanhamentoCliente";
import { OrdemServico } from "@/lib/api";

function criarOrdemAguardando(): OrdemServico {
  return {
    id: "os-portal-1",
    idSql: 7,
    protocolo: "OS-2026-0007",
    status: "AGUARDANDO_APROVACAO",
    prioridade: "ALTA",
    categoria: "ELETRONICO",
    titulo: "Troca de tela e limpeza termica",
    problemaRelatado: "Display com linhas verticais",
    observacoes: "",
    valorEstimado: 650,
    valorTotalPecas: 500,
    valorTotalServicos: 200,
    valorTotalGeral: 700,
    cliente: {
      id: "cli-7",
      nome: "Helena Martins",
      documento: "555.666.777-88",
      telefone: "(62) 99888-7766",
    },
    ativo: {
      id: "atv-7",
      categoria: "ELETRONICO",
      identificadorUnico: "SN-DELL-77",
      marca: "Dell",
      modelo: "XPS 13",
    },
    tecnico: {
      id: "tec-1",
      nome: "Andre Souza",
      especialidade: "Eletronica",
    },
    fichaTecnica: {
      tipoFicha: "ELETRONICO",
      processador: "Intel Core i7",
      memoriaRam: "16 GB",
    },
    laudoTecnico: null,
    aprovacaoCliente: null,
    itens: [
      {
        codigo: "PEC-TELA",
        nome: "Tela IPS 13.3 FHD",
        tipo: "PECA",
        quantidade: 1,
        valorUnitario: 500,
        desconto: 0,
        subtotal: 500,
      },
      {
        codigo: "SRV-MDO",
        nome: "Substituicao e calibracao",
        tipo: "SERVICO",
        quantidade: 2,
        valorUnitario: 100,
        desconto: 0,
        subtotal: 200,
      },
    ],
    historicoRevisoes: [
      {
        versao: 1,
        registradaEm: "2026-12-03T12:00:00Z",
        autor: "Tecnico",
        motivo: "Orcamento inicial",
        statusNoMomento: "AGUARDANDO_APROVACAO",
        valorEstimado: 650,
        valorTotalPecas: 500,
        valorTotalServicos: 200,
        valorTotalGeral: 700,
        itensSnapshot: [],
      },
    ],
    linhaDoTempo: [
      {
        instante: "2026-12-03T11:00:00Z",
        tipo: "ABERTURA",
        statusAnterior: null,
        statusNovo: "ABERTA",
        descricao: "Ordem aberta no balcao.",
        autor: "SincronizadorDesktop",
      },
    ],
    versaoSchema: 2,
    abertaEm: "2026-12-03T11:00:00Z",
    atualizadaEm: "2026-12-03T12:00:00Z",
    concluidaEm: null,
  };
}

describe("PortalAcompanhamentoCliente.tsx (fluxo de aprovacao do cliente)", () => {
  afterEach(() => {
    cleanup();
    vi.restoreAllMocks();
  });

  it("deve exibir dados em BRL, ficha tecnica e aprovar orcamento transitando para EM_EXECUCAO", async () => {
    const osInicial = criarOrdemAguardando();
    const osAprovada: OrdemServico = {
      ...osInicial,
      status: "EM_EXECUCAO",
      aprovacaoCliente: {
        aprovado: true,
        comentario: "Pode iniciar imediatamente.",
        nomeCliente: "Helena Martins",
        versaoOrcamento: 1,
        decididoEm: "2026-12-03T14:00:00Z",
      },
      linhaDoTempo: [
        ...osInicial.linhaDoTempo,
        {
          instante: "2026-12-03T14:00:00Z",
          tipo: "APROVACAO_CLIENTE",
          statusAnterior: "AGUARDANDO_APROVACAO",
          statusNovo: "EM_EXECUCAO",
          descricao: "Cliente aprovou o orcamento (v1).",
          autor: "Helena Martins",
        },
      ],
    };

    const mockFetch = vi
      .spyOn(globalThis, "fetch")
      .mockResolvedValueOnce(
        new Response(JSON.stringify(osInicial), {
          status: 200,
          headers: { "Content-Type": "application/json" },
        }),
      )
      .mockResolvedValueOnce(
        new Response(JSON.stringify(osAprovada), {
          status: 200,
          headers: { "Content-Type": "application/json" },
        }),
      );

    render(<PortalAcompanhamentoCliente protocoloInicial="OS-2026-0007" />);

    await waitFor(() => {
      expect(screen.getByText("Troca de tela e limpeza termica")).toBeTruthy();
    });

    expect(
      screen.getAllByText("Aguardando Aprovacao").length,
    ).toBeGreaterThanOrEqual(1);
    expect(screen.getAllByText(/700,00/).length).toBeGreaterThanOrEqual(1);
    expect(screen.getByText("Intel Core i7")).toBeTruthy();
    expect(screen.getByText("Tela IPS 13.3 FHD")).toBeTruthy();

    fireEvent.change(
      screen.getByLabelText(/Comentario ou observacao para a oficina/i),
      { target: { value: "Pode iniciar imediatamente." } },
    );
    fireEvent.click(screen.getByRole("button", { name: "Aprovar Orcamento" }));

    await waitFor(() => {
      expect(screen.getByText("Em Execucao")).toBeTruthy();
    });

    expect(screen.getByText(/Orcamento aprovado com sucesso/i)).toBeTruthy();
    expect(mockFetch).toHaveBeenNthCalledWith(
      2,
      expect.stringContaining(
        "/api/v1/ordens-servico/os-portal-1/aprovacao-cliente",
      ),
      expect.objectContaining({
        method: "PATCH",
        body: JSON.stringify({
          aprovado: true,
          comentario: "Pode iniciar imediatamente.",
          nomeCliente: "Helena Martins",
        }),
      }),
    );
  });

  it("deve permitir solicitar revisao transitando para EM_DIAGNOSTICO", async () => {
    const osInicial = criarOrdemAguardando();
    const osRevisao: OrdemServico = {
      ...osInicial,
      status: "EM_DIAGNOSTICO",
      aprovacaoCliente: {
        aprovado: false,
        comentario: "Avaliar desconto na mao de obra.",
        nomeCliente: "Helena Martins",
        versaoOrcamento: 1,
        decididoEm: "2026-12-03T14:15:00Z",
      },
    };

    const mockFetch = vi
      .spyOn(globalThis, "fetch")
      .mockResolvedValueOnce(
        new Response(JSON.stringify(osInicial), {
          status: 200,
          headers: { "Content-Type": "application/json" },
        }),
      )
      .mockResolvedValueOnce(
        new Response(JSON.stringify(osRevisao), {
          status: 200,
          headers: { "Content-Type": "application/json" },
        }),
      );

    render(<PortalAcompanhamentoCliente protocoloInicial="OS-2026-0007" />);

    await waitFor(() => {
      expect(
        screen.getByRole("button", { name: "Solicitar Revisao" }),
      ).toBeTruthy();
    });

    fireEvent.change(
      screen.getByLabelText(/Comentario ou observacao para a oficina/i),
      { target: { value: "Avaliar desconto na mao de obra." } },
    );
    fireEvent.click(screen.getByRole("button", { name: "Solicitar Revisao" }));

    await waitFor(() => {
      expect(screen.getByText("Em Diagnostico")).toBeTruthy();
    });

    expect(
      screen.getByText(/Solicitacao de revisao enviada com sucesso/i),
    ).toBeTruthy();
    expect(mockFetch).toHaveBeenNthCalledWith(
      2,
      expect.stringContaining(
        "/api/v1/ordens-servico/os-portal-1/aprovacao-cliente",
      ),
      expect.objectContaining({
        method: "PATCH",
        body: JSON.stringify({
          aprovado: false,
          comentario: "Avaliar desconto na mao de obra.",
          nomeCliente: "Helena Martins",
        }),
      }),
    );
  });
});
