import { afterEach, describe, expect, it, vi } from "vitest";
import {
  criarCliente,
  ErroApi,
  formatarMoedaBrl,
  listarClientes,
} from "./api";

describe("Cliente HTTP de os-web (api.ts)", () => {
  afterEach(() => {
    vi.restoreAllMocks();
  });

  it("deve formatar valores monetarios em BRL corretamente", () => {
    const formatado = formatarMoedaBrl(1250.5);
    expect(formatado).toContain("1.250,50");
    expect(formatado).toContain("R$");
  });

  it("deve listar clientes consultando o endpoint /api/v1/clientes com filtro opcional", async () => {
    const mockFetch = vi.spyOn(globalThis, "fetch").mockResolvedValueOnce(
      new Response(
        JSON.stringify([
          {
            id: "mongo-1",
            idSql: 1,
            nome: "Mariana Souza",
            documento: "123.456.789-00",
            telefone: "(62) 99999-1111",
            email: "mariana@exemplo.com",
            endereco: "Setor Oeste",
            criadoEm: "2026-12-03T12:00:00Z",
            atualizadoEm: "2026-12-03T12:00:00Z",
          },
        ]),
        { status: 200, headers: { "Content-Type": "application/json" } },
      ),
    );

    const clientes = await listarClientes("Mariana");
    expect(clientes).toHaveLength(1);
    expect(clientes[0].nome).toBe("Mariana Souza");
    expect(mockFetch).toHaveBeenCalledWith(
      expect.stringContaining("/api/v1/clientes?nome=Mariana"),
      expect.any(Object),
    );
  });

  it("deve propagar ProblemDetail estruturado em ErroApi ao receber HTTP 400", async () => {
    vi.spyOn(globalThis, "fetch").mockResolvedValueOnce(
      new Response(
        JSON.stringify({
          title: "Dados de entrada invalidos",
          detail: "Um ou mais campos da requisicao sao invalidos.",
          status: 400,
          erros: { documento: "O documento (CPF/CNPJ) e obrigatorio." },
        }),
        { status: 400, headers: { "Content-Type": "application/problem+json" } },
      ),
    );

    await expect(
      criarCliente({ nome: "Teste", documento: "" }),
    ).rejects.toThrowError(ErroApi);
  });
});
