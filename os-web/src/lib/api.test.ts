import { afterEach, describe, expect, it, vi } from "vitest";
import {
  atualizarFichaTecnicaOS,
  atualizarStatusOS,
  buscarOrdemServicoPorProtocolo,
  criarAtivo,
  criarCliente,
  criarOrdemServico,
  criarTemplateCategoria,
  ErroApi,
  formatarMoedaBrl,
  listarAtivos,
  listarClientes,
  listarOrdensServico,
  listarTemplatesCategoria,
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

  it("deve listar e cadastrar ativos com ficha tecnica polimorfica via /api/v1/ativos", async () => {
    const mockFetch = vi
      .spyOn(globalThis, "fetch")
      .mockResolvedValueOnce(
        new Response(
          JSON.stringify([
            {
              id: "ativo-1",
              idSql: null,
              clienteId: "mongo-1",
              clienteIdSql: null,
              categoria: "ELETRONICO",
              identificadorUnico: "SN-DELL-01",
              marca: "Dell",
              modelo: "Latitude 5440",
              descricaoResumida: "Notebook",
              fichaTecnica: {
                tipoFicha: "ELETRONICO",
                processador: "Core i7",
                memoriaRam: "16 GB",
              },
              criadoEm: "2026-12-03T12:00:00Z",
              atualizadoEm: "2026-12-03T12:00:00Z",
            },
          ]),
          { status: 200, headers: { "Content-Type": "application/json" } },
        ),
      )
      .mockResolvedValueOnce(
        new Response(
          JSON.stringify({
            id: "ativo-2",
            idSql: null,
            clienteId: "mongo-1",
            clienteIdSql: null,
            categoria: "SERVICO_GERAL",
            identificadorUnico: "INV-01",
            marca: "WEG",
            modelo: "SIW300",
            descricaoResumida: "Inversor solar",
            fichaTecnica: {
              tipoFicha: "SERVICO_GERAL",
              atributos: [{ chave: "potencia", valor: "5", unidade: "kWp" }],
            },
            criadoEm: "2026-12-03T12:00:00Z",
            atualizadoEm: "2026-12-03T12:00:00Z",
          }),
          { status: 201, headers: { "Content-Type": "application/json" } },
        ),
      );

    const ativos = await listarAtivos({ categoria: "ELETRONICO" });
    expect(ativos).toHaveLength(1);
    expect(ativos[0].fichaTecnica?.tipoFicha).toBe("ELETRONICO");
    expect(mockFetch).toHaveBeenNthCalledWith(
      1,
      expect.stringContaining("/api/v1/ativos?categoria=ELETRONICO"),
      expect.any(Object),
    );

    const criado = await criarAtivo({
      clienteId: "mongo-1",
      categoria: "SERVICO_GERAL",
      identificadorUnico: "INV-01",
      marca: "WEG",
      modelo: "SIW300",
      fichaTecnica: {
        tipoFicha: "SERVICO_GERAL",
        atributos: [{ chave: "potencia", valor: "5", unidade: "kWp" }],
      },
    });
    expect(criado.id).toBe("ativo-2");
  });

  it("deve consultar e criar templates de categoria via /api/v1/templates-categoria", async () => {
    vi.spyOn(globalThis, "fetch")
      .mockResolvedValueOnce(
        new Response(
          JSON.stringify([
            {
              id: "tpl-1",
              codigoCategoria: "VEICULO",
              nomeExibicao: "Veiculos e Frotas",
              descricao: "Checklist automotivo",
              padraoSistema: true,
              checklistInspecao: ["Registrar hodometro"],
              camposTecnicos: [
                { chave: "placa", rotulo: "Placa", unidade: "", obrigatorio: true },
              ],
              criadoEm: "2026-12-03T12:00:00Z",
              atualizadoEm: "2026-12-03T12:00:00Z",
            },
          ]),
          { status: 200, headers: { "Content-Type": "application/json" } },
        ),
      )
      .mockResolvedValueOnce(
        new Response(
          JSON.stringify({
            id: "tpl-2",
            codigoCategoria: "ENERGIA_SOLAR",
            nomeExibicao: "Sistemas Fotovoltaicos",
            descricao: "Usinas solares",
            padraoSistema: false,
            checklistInspecao: ["Testar string box"],
            camposTecnicos: [],
            criadoEm: "2026-12-03T12:00:00Z",
            atualizadoEm: "2026-12-03T12:00:00Z",
          }),
          { status: 201, headers: { "Content-Type": "application/json" } },
        ),
      );

    const lista = await listarTemplatesCategoria();
    expect(lista).toHaveLength(1);
    expect(lista[0].codigoCategoria).toBe("VEICULO");

    const novo = await criarTemplateCategoria({
      codigoCategoria: "ENERGIA_SOLAR",
      nomeExibicao: "Sistemas Fotovoltaicos",
      descricao: "Usinas solares",
      checklistInspecao: ["Testar string box"],
      camposTecnicos: [],
    });
    expect(novo.padraoSistema).toBe(false);
    expect(novo.codigoCategoria).toBe("ENERGIA_SOLAR");
  });

  it("deve consultar, criar, atualizar ficha tecnica e transicionar status de OS em /api/v1/ordens-servico", async () => {
    const osBase = {
      id: "os-1",
      idSql: null,
      protocolo: "OS-2026-0001",
      status: "ABERTA",
      prioridade: "ALTA",
      categoria: "SERVICO_GERAL",
      titulo: "Calibracao de inversor",
      problemaRelatado: "Leitura oscilando",
      observacoes: "",
      valorEstimado: 450,
      cliente: { id: "cli-1", nome: "Mariana Souza", documento: "123.456.789-00" },
      ativo: { id: "atv-1", categoria: "SERVICO_GERAL", marca: "WEG", modelo: "SIW300" },
      tecnico: null,
      fichaTecnica: {
        tipoFicha: "SERVICO_GERAL",
        atributos: [{ chave: "potencia", valor: "5.5", unidade: "kWp" }],
      },
      laudoTecnico: null,
      linhaDoTempo: [],
      versaoSchema: 2,
      abertaEm: "2026-12-03T12:00:00Z",
      atualizadaEm: "2026-12-03T12:00:00Z",
      concluidaEm: null,
    };

    const mockFetch = vi
      .spyOn(globalThis, "fetch")
      .mockResolvedValueOnce(
        new Response(JSON.stringify([osBase]), {
          status: 200,
          headers: { "Content-Type": "application/json" },
        }),
      )
      .mockResolvedValueOnce(
        new Response(JSON.stringify(osBase), {
          status: 200,
          headers: { "Content-Type": "application/json" },
        }),
      )
      .mockResolvedValueOnce(
        new Response(JSON.stringify(osBase), {
          status: 201,
          headers: { "Content-Type": "application/json" },
        }),
      )
      .mockResolvedValueOnce(
        new Response(JSON.stringify(osBase), {
          status: 200,
          headers: { "Content-Type": "application/json" },
        }),
      )
      .mockResolvedValueOnce(
        new Response(
          JSON.stringify({ ...osBase, status: "EM_DIAGNOSTICO" }),
          {
            status: 200,
            headers: { "Content-Type": "application/json" },
          },
        ),
      );

    const lista = await listarOrdensServico({
      categoria: "SERVICO_GERAL",
      protocolo: "OS-2026",
    });
    expect(lista).toHaveLength(1);
    expect(lista[0].versaoSchema).toBe(2);
    expect(mockFetch).toHaveBeenNthCalledWith(
      1,
      expect.stringContaining(
        "/api/v1/ordens-servico?categoria=SERVICO_GERAL&protocolo=OS-2026",
      ),
      expect.any(Object),
    );

    const porProto = await buscarOrdemServicoPorProtocolo("OS-2026-0001");
    expect(porProto.protocolo).toBe("OS-2026-0001");

    const criada = await criarOrdemServico({
      clienteId: "cli-1",
      ativoId: "atv-1",
      titulo: "Calibracao de inversor",
      problemaRelatado: "Leitura oscilando",
    });
    expect(criada.id).toBe("os-1");

    await atualizarFichaTecnicaOS("os-1", {
      categoria: "SERVICO_GERAL",
      fichaTecnica: {
        tipoFicha: "SERVICO_GERAL",
        atributos: [{ chave: "potencia", valor: "5.5", unidade: "kWp" }],
      },
    });

    const movida = await atualizarStatusOS("os-1", {
      status: "EM_DIAGNOSTICO",
      observacao: "Iniciado",
    });
    expect(movida.status).toBe("EM_DIAGNOSTICO");
  });
});
