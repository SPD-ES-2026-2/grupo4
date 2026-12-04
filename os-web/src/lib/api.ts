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

export interface AtributoDinamico {
  chave: string;
  valor: string;
  unidade?: string;
}

export interface FichaEletronico {
  tipoFicha: "ELETRONICO";
  numeroSerie?: string;
  processador?: string;
  memoriaRam?: string;
  armazenamento?: string;
  sistemaOperacional?: string;
  voltagem?: string;
  acessoriosEntregues?: string;
  observacoesTecnicas?: string;
}

export interface FichaVeiculo {
  tipoFicha: "VEICULO";
  placa?: string;
  chassi?: string;
  anoFabricacao?: number | null;
  quilometragem?: number | null;
  combustivel?: string;
  cor?: string;
  observacoesTecnicas?: string;
}

export interface FichaPredialClimatizacao {
  tipoFicha: "PREDIAL_CLIMATIZACAO";
  capacidadeBtu?: number | null;
  tensaoEletrica?: string;
  tipoGasRefrigerante?: string;
  localInstalacao?: string;
  ambiente?: string;
  pressaoTrabalho?: string;
  observacoesTecnicas?: string;
}

export interface FichaServicoGeral {
  tipoFicha: "SERVICO_GERAL";
  atributos: AtributoDinamico[];
  observacoesTecnicas?: string;
}

export type FichaTecnica =
  | FichaEletronico
  | FichaVeiculo
  | FichaPredialClimatizacao
  | FichaServicoGeral;

export interface Ativo {
  id: string;
  idSql: number | null;
  clienteId: string;
  clienteIdSql: number | null;
  categoria: string;
  identificadorUnico: string;
  marca: string;
  modelo: string;
  descricaoResumida: string;
  fichaTecnica: FichaTecnica | null;
  criadoEm: string;
  atualizadoEm: string;
}

export interface AtivoRequisicao {
  idSql?: number | null;
  clienteId: string;
  clienteIdSql?: number | null;
  categoria: string;
  identificadorUnico: string;
  marca: string;
  modelo: string;
  descricaoResumida?: string;
  fichaTecnica?: FichaTecnica | null;
}

export interface Tecnico {
  id: string;
  idSql: number | null;
  nome: string;
  especialidade: string;
  registroProfissional: string;
  ativo: boolean;
  criadoEm: string;
  atualizadoEm: string;
}

export interface TecnicoRequisicao {
  idSql?: number | null;
  nome: string;
  especialidade: string;
  registroProfissional: string;
  ativo?: boolean;
}

export interface CampoTemplate {
  chave: string;
  rotulo: string;
  unidade?: string;
  obrigatorio: boolean;
}

export interface TemplateCategoria {
  id: string;
  codigoCategoria: string;
  nomeExibicao: string;
  descricao: string;
  padraoSistema: boolean;
  checklistInspecao: string[];
  camposTecnicos: CampoTemplate[];
  criadoEm: string;
  atualizadoEm: string;
}

export interface TemplateCategoriaRequisicao {
  codigoCategoria: string;
  nomeExibicao: string;
  descricao?: string;
  checklistInspecao: string[];
  camposTecnicos: CampoTemplate[];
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

/**
 * Lista ativos cadastrados na os-api com filtros opcionais por cliente, categoria e termo textual.
 */
export async function listarAtivos(filtros?: {
  clienteId?: string;
  categoria?: string;
  termo?: string;
}): Promise<Ativo[]> {
  const params = new URLSearchParams();
  if (filtros?.clienteId?.trim()) {
    params.set("clienteId", filtros.clienteId.trim());
  }
  if (filtros?.categoria?.trim()) {
    params.set("categoria", filtros.categoria.trim());
  }
  if (filtros?.termo?.trim()) {
    params.set("termo", filtros.termo.trim());
  }
  const query = params.toString() ? `?${params.toString()}` : "";
  return requisitar<Ativo[]>(`/api/v1/ativos${query}`);
}

/**
 * Cadastra um novo ativo com ficha tecnica polimorfica na os-api.
 */
export async function criarAtivo(dados: AtivoRequisicao): Promise<Ativo> {
  return requisitar<Ativo>("/api/v1/ativos", {
    method: "POST",
    body: JSON.stringify(dados),
  });
}

/**
 * Atualiza um ativo existente na os-api.
 */
export async function atualizarAtivo(
  id: string,
  dados: AtivoRequisicao,
): Promise<Ativo> {
  return requisitar<Ativo>(`/api/v1/ativos/${encodeURIComponent(id)}`, {
    method: "PUT",
    body: JSON.stringify(dados),
  });
}

/**
 * Remove um ativo pelo identificador na os-api.
 */
export async function removerAtivo(id: string): Promise<void> {
  return requisitar<void>(`/api/v1/ativos/${encodeURIComponent(id)}`, {
    method: "DELETE",
  });
}

/**
 * Lista tecnicos cadastrados na os-api com filtros opcionais.
 */
export async function listarTecnicos(filtros?: {
  nome?: string;
  apenasAtivos?: boolean;
}): Promise<Tecnico[]> {
  const params = new URLSearchParams();
  if (filtros?.nome?.trim()) {
    params.set("nome", filtros.nome.trim());
  }
  if (filtros?.apenasAtivos !== undefined) {
    params.set("apenasAtivos", String(filtros.apenasAtivos));
  }
  const query = params.toString() ? `?${params.toString()}` : "";
  return requisitar<Tecnico[]>(`/api/v1/tecnicos${query}`);
}

/**
 * Cadastra um novo tecnico na os-api.
 */
export async function criarTecnico(dados: TecnicoRequisicao): Promise<Tecnico> {
  return requisitar<Tecnico>("/api/v1/tecnicos", {
    method: "POST",
    body: JSON.stringify(dados),
  });
}

/**
 * Lista todos os templates de categoria (checklists e campos tecnicos por setor).
 */
export async function listarTemplatesCategoria(): Promise<TemplateCategoria[]> {
  return requisitar<TemplateCategoria[]>("/api/v1/templates-categoria");
}

/**
 * Cadastra um novo template de categoria customizado na os-api.
 */
export async function criarTemplateCategoria(
  dados: TemplateCategoriaRequisicao,
): Promise<TemplateCategoria> {
  return requisitar<TemplateCategoria>("/api/v1/templates-categoria", {
    method: "POST",
    body: JSON.stringify(dados),
  });
}
