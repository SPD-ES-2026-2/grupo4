const URL_BASE_API =
  process.env.NEXT_PUBLIC_API_URL || "http://localhost:8080";

export interface Cliente {
  id: string;
  idSql: number | null;
  nome: string;
  documento: string;
  telefone: string;
  email: string;
  endereco: string;
  criadoEm: string;
  atualizadoEm: string;
}

export interface ClienteRequisicao {
  idSql?: number | null;
  nome: string;
  documento: string;
  telefone?: string;
  email?: string;
  endereco?: string;
}

export interface ProblemaApi {
  title?: string;
  detail?: string;
  status?: number;
  erros?: Record<string, string>;
}

export class ErroApi extends Error {
  public readonly status: number;
  public readonly errosPorCampo: Record<string, string>;

  constructor(
    mensagem: string,
    status: number,
    errosPorCampo: Record<string, string> = {},
  ) {
    super(mensagem);
    this.name = "ErroApi";
    this.status = status;
    this.errosPorCampo = errosPorCampo;
  }
}

/**
 * Formata valores numericos para moeda brasileira (BRL).
 */
export function formatarMoedaBrl(valor: number): string {
  return new Intl.NumberFormat("pt-BR", {
    style: "currency",
    currency: "BRL",
  }).format(valor);
}

/**
 * Retorna a URL base configurada para comunicacao com a os-api.
 */
export function obterUrlBaseApi(): string {
  return URL_BASE_API;
}

async function requisitar<T>(
  caminho: string,
  opcoes: RequestInit = {},
): Promise<T> {
  const cabecalhos = new Headers(opcoes.headers);
  cabecalhos.set("Accept", "application/json");
  if (opcoes.body && !cabecalhos.has("Content-Type")) {
    cabecalhos.set("Content-Type", "application/json");
  }

  let resposta: Response;
  try {
    resposta = await fetch(`${URL_BASE_API}${caminho}`, {
      ...opcoes,
      headers: cabecalhos,
    });
  } catch {
    throw new ErroApi(
      "Nao foi possivel conectar a os-api. Verifique se o backend esta em execucao em " +
        URL_BASE_API +
        ".",
      0,
    );
  }

  if (!resposta.ok) {
    let problema: ProblemaApi | null = null;
    try {
      problema = (await resposta.json()) as ProblemaApi;
    } catch {
      problema = null;
    }
    const mensagem =
      problema?.detail ||
      problema?.title ||
      `Erro HTTP ${resposta.status} ao comunicar com a API.`;
    throw new ErroApi(mensagem, resposta.status, problema?.erros ?? {});
  }

  if (resposta.status === 204) {
    return undefined as T;
  }

  return (await resposta.json()) as T;
}

/**
 * Lista clientes cadastrados na os-api, com filtro opcional por nome.
 */
export async function listarClientes(filtroNome?: string): Promise<Cliente[]> {
  const termo = filtroNome?.trim();
  const query = termo ? `?nome=${encodeURIComponent(termo)}` : "";
  return requisitar<Cliente[]>(`/api/v1/clientes${query}`);
}

/**
 * Consulta um cliente especifico pelo ID do MongoDB.
 */
export async function buscarClientePorId(id: string): Promise<Cliente> {
  return requisitar<Cliente>(`/api/v1/clientes/${encodeURIComponent(id)}`);
}

/**
 * Cadastra um novo cliente na os-api.
 */
export async function criarCliente(dados: ClienteRequisicao): Promise<Cliente> {
  return requisitar<Cliente>("/api/v1/clientes", {
    method: "POST",
    body: JSON.stringify(dados),
  });
}

/**
 * Atualiza um cliente existente na os-api.
 */
export async function atualizarCliente(
  id: string,
  dados: ClienteRequisicao,
): Promise<Cliente> {
  return requisitar<Cliente>(`/api/v1/clientes/${encodeURIComponent(id)}`, {
    method: "PUT",
    body: JSON.stringify(dados),
  });
}

/**
 * Remove um cliente pelo identificador na os-api.
 */
export async function removerCliente(id: string): Promise<void> {
  return requisitar<void>(`/api/v1/clientes/${encodeURIComponent(id)}`, {
    method: "DELETE",
  });
}
