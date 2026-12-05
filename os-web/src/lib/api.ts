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

export type StatusOrdemServico =
  | "ABERTA"
  | "EM_DIAGNOSTICO"
  | "AGUARDANDO_APROVACAO"
  | "EM_EXECUCAO"
  | "CONCLUIDA"
  | "CANCELADA";

export type PrioridadeOS = "BAIXA" | "NORMAL" | "ALTA" | "URGENTE";

export type TipoCatalogoItem = "PECA" | "SERVICO";

export interface CatalogoItem {
  id: string;
  idSql: number | null;
  codigo: string;
  nome: string;
  tipo: TipoCatalogoItem;
  unidadeMedida: string;
  valorUnitarioPadrao: number;
  estoqueAtual: number;
  criadoEm: string;
  atualizadoEm: string;
}

export interface CatalogoItemRequisicao {
  idSql?: number | null;
  codigo: string;
  nome: string;
  tipo: TipoCatalogoItem;
  unidadeMedida: string;
  valorUnitarioPadrao: number;
  estoqueAtual: number;
}

export interface ItemOrdemEmbutido {
  catalogoItemId?: string | null;
  catalogoItemIdSql?: number | null;
  codigo?: string | null;
  nome: string;
  tipo: TipoCatalogoItem;
  unidadeMedida?: string | null;
  quantidade: number;
  valorUnitario: number;
  desconto: number;
  subtotal?: number;
}

export interface RevisaoOrcamento {
  versao: number;
  registradaEm: string;
  autor: string;
  motivo: string;
  statusNoMomento: StatusOrdemServico;
  valorEstimado: number;
  valorTotalPecas: number;
  valorTotalServicos: number;
  valorTotalGeral: number;
  itensSnapshot: ItemOrdemEmbutido[];
}

export interface AtualizarItensOSRequisicao {
  itens: ItemOrdemEmbutido[];
  motivo?: string;
  autor?: string;
}

export interface ClienteResumo {
  id?: string | null;
  idSql?: number | null;
  nome: string;
  documento?: string | null;
  telefone?: string | null;
}

export interface AtivoResumo {
  id?: string | null;
  idSql?: number | null;
  categoria?: string | null;
  identificadorUnico?: string | null;
  marca?: string | null;
  modelo?: string | null;
}

export interface TecnicoResumo {
  id?: string | null;
  idSql?: number | null;
  nome?: string | null;
  especialidade?: string | null;
  registroProfissional?: string | null;
}

export interface LaudoTecnicoEmbutido {
  diagnostico: string;
  causaRaiz: string;
  solucao: string;
  garantiaDias: number;
  observacoes?: string;
  emitidoEm?: string | null;
  atualizadoEm?: string | null;
}

export interface EventoLinhaTempo {
  instante: string;
  tipo: string;
  statusAnterior?: string | null;
  statusNovo?: string | null;
  descricao: string;
  autor?: string | null;
}

export interface AprovacaoCliente {
  aprovado: boolean;
  comentario?: string | null;
  nomeCliente?: string | null;
  versaoOrcamento?: number | null;
  decididoEm: string;
}

export interface AprovacaoClienteRequisicao {
  aprovado: boolean;
  comentario?: string;
  nomeCliente?: string;
}

export interface MetricasOrdens {
  totalOrdens: number;
  totaisPorStatus: Record<string, number>;
  faturamentoPrevisto: number;
  faturamentoConcluido: number;
  totalAvaliacoesCliente: number;
  totalAprovadasCliente: number;
  totalRevisoesSolicitadas: number;
  taxaAprovacao: number;
}

export interface RegistroSincronizacao {
  id: string;
  entidade: string;
  direcao: string;
  idSql: number | null;
  idMongo: string | null;
  operacao: string;
  status: string;
  hashConteudo: string;
  latenciaMs: number;
  canalRedis: string;
  detalhes: string;
  registradoEm: string;
}

export interface OrdemServico {
  id: string;
  idSql: number | null;
  protocolo: string;
  status: StatusOrdemServico;
  prioridade: PrioridadeOS;
  categoria: string;
  titulo: string;
  problemaRelatado: string;
  observacoes: string;
  valorEstimado: number;
  valorTotalPecas: number;
  valorTotalServicos: number;
  valorTotalGeral: number;
  cliente: ClienteResumo | null;
  ativo: AtivoResumo | null;
  tecnico: TecnicoResumo | null;
  fichaTecnica: FichaTecnica | null;
  laudoTecnico: LaudoTecnicoEmbutido | null;
  aprovacaoCliente?: AprovacaoCliente | null;
  itens: ItemOrdemEmbutido[];
  historicoRevisoes: RevisaoOrcamento[];
  linhaDoTempo: EventoLinhaTempo[];
  versaoSchema: number;
  abertaEm: string;
  atualizadaEm: string;
  concluidaEm: string | null;
}

export interface OrdemServicoRequisicao {
  idSql?: number | null;
  protocolo?: string;
  clienteId?: string;
  ativoId?: string;
  tecnicoId?: string;
  cliente?: ClienteResumo | null;
  ativo?: AtivoResumo | null;
  tecnico?: TecnicoResumo | null;
  categoria?: string;
  status?: StatusOrdemServico;
  prioridade?: PrioridadeOS;
  titulo: string;
  problemaRelatado: string;
  observacoes?: string;
  valorEstimado?: number;
  fichaTecnica?: FichaTecnica | null;
  laudoTecnico?: LaudoTecnicoEmbutido | null;
  itens?: ItemOrdemEmbutido[];
}

export interface AtualizarFichaTecnicaRequisicao {
  fichaTecnica: FichaTecnica;
  categoria?: string;
  autor?: string;
}

export interface AtualizarStatusOSRequisicao {
  status: StatusOrdemServico;
  observacao?: string;
  autor?: string;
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

/**
 * Lista ordens de servico cadastradas na os-api com filtros opcionais por status, categoria e protocolo.
 */
export async function listarOrdensServico(filtros?: {
  status?: StatusOrdemServico;
  categoria?: string;
  protocolo?: string;
}): Promise<OrdemServico[]> {
  const params = new URLSearchParams();
  if (filtros?.status) {
    params.set("status", filtros.status);
  }
  if (filtros?.categoria?.trim()) {
    params.set("categoria", filtros.categoria.trim());
  }
  if (filtros?.protocolo?.trim()) {
    params.set("protocolo", filtros.protocolo.trim());
  }
  const query = params.toString() ? `?${params.toString()}` : "";
  return requisitar<OrdemServico[]>(`/api/v1/ordens-servico${query}`);
}

/**
 * Consulta uma ordem de servico especifica pelo ID no MongoDB.
 */
export async function buscarOrdemServicoPorId(
  id: string,
): Promise<OrdemServico> {
  return requisitar<OrdemServico>(
    `/api/v1/ordens-servico/${encodeURIComponent(id)}`,
  );
}

/**
 * Consulta uma ordem de servico pelo seu protocolo unico (ex.: OS-2026-0001).
 */
export async function buscarOrdemServicoPorProtocolo(
  codigo: string,
): Promise<OrdemServico> {
  return requisitar<OrdemServico>(
    `/api/v1/ordens-servico/protocolo/${encodeURIComponent(codigo.trim())}`,
  );
}

/**
 * Abre uma nova ordem de servico na os-api.
 */
export async function criarOrdemServico(
  dados: OrdemServicoRequisicao,
): Promise<OrdemServico> {
  return requisitar<OrdemServico>("/api/v1/ordens-servico", {
    method: "POST",
    body: JSON.stringify(dados),
  });
}

/**
 * Atualiza integralmente uma ordem de servico existente (incluindo laudo tecnico 1:1).
 */
export async function atualizarOrdemServico(
  id: string,
  dados: OrdemServicoRequisicao,
): Promise<OrdemServico> {
  return requisitar<OrdemServico>(
    `/api/v1/ordens-servico/${encodeURIComponent(id)}`,
    {
      method: "PUT",
      body: JSON.stringify(dados),
    },
  );
}

/**
 * Atualiza parcialmente a ficha tecnica polimorfica de uma ordem de servico.
 */
export async function atualizarFichaTecnicaOS(
  id: string,
  dados: AtualizarFichaTecnicaRequisicao,
): Promise<OrdemServico> {
  return requisitar<OrdemServico>(
    `/api/v1/ordens-servico/${encodeURIComponent(id)}/ficha-tecnica`,
    {
      method: "PATCH",
      body: JSON.stringify(dados),
    },
  );
}

/**
 * Transiciona o status de uma ordem de servico respeitando a maquina de estados na API.
 */
export async function atualizarStatusOS(
  id: string,
  dados: AtualizarStatusOSRequisicao,
): Promise<OrdemServico> {
  return requisitar<OrdemServico>(
    `/api/v1/ordens-servico/${encodeURIComponent(id)}/status`,
    {
      method: "PATCH",
      body: JSON.stringify(dados),
    },
  );
}

/**
 * Remove uma ordem de servico pelo identificador no MongoDB.
 */
export async function removerOrdemServico(id: string): Promise<void> {
  return requisitar<void>(`/api/v1/ordens-servico/${encodeURIComponent(id)}`, {
    method: "DELETE",
  });
}

/**
 * Atualiza a lista de itens N:M (pecas e servicos) de uma OS, recalculando os totais
 * pre-computados e gravando um novo snapshot imutavel em historicoRevisoes[].
 */
export async function atualizarItensOS(
  id: string,
  dados: AtualizarItensOSRequisicao,
): Promise<OrdemServico> {
  return requisitar<OrdemServico>(
    `/api/v1/ordens-servico/${encodeURIComponent(id)}/itens`,
    {
      method: "PUT",
      body: JSON.stringify(dados),
    },
  );
}

/**
 * Lista o historico imutavel de revisoes de orcamento (v1, v2, v3...) de uma ordem de servico.
 */
export async function listarRevisoesOS(id: string): Promise<RevisaoOrcamento[]> {
  return requisitar<RevisaoOrcamento[]>(
    `/api/v1/ordens-servico/${encodeURIComponent(id)}/revisoes`,
  );
}

/**
 * Lista pecas e servicos cadastrados no catalogo da os-api com filtros opcionais.
 */
export async function listarCatalogo(filtros?: {
  tipo?: TipoCatalogoItem;
  termo?: string;
}): Promise<CatalogoItem[]> {
  const params = new URLSearchParams();
  if (filtros?.tipo) {
    params.set("tipo", filtros.tipo);
  }
  if (filtros?.termo?.trim()) {
    params.set("termo", filtros.termo.trim());
  }
  const query = params.toString() ? `?${params.toString()}` : "";
  return requisitar<CatalogoItem[]>(`/api/v1/catalogo${query}`);
}

/**
 * Cadastra uma nova peca ou servico no catalogo.
 */
export async function criarItemCatalogo(
  dados: CatalogoItemRequisicao,
): Promise<CatalogoItem> {
  return requisitar<CatalogoItem>("/api/v1/catalogo", {
    method: "POST",
    body: JSON.stringify(dados),
  });
}

/**
 * Atualiza um item existente no catalogo.
 */
export async function atualizarItemCatalogo(
  id: string,
  dados: CatalogoItemRequisicao,
): Promise<CatalogoItem> {
  return requisitar<CatalogoItem>(`/api/v1/catalogo/${encodeURIComponent(id)}`, {
    method: "PUT",
    body: JSON.stringify(dados),
  });
}

/**
 * Remove um item do catalogo pelo identificador no MongoDB.
 */
export async function removerItemCatalogo(id: string): Promise<void> {
  return requisitar<void>(`/api/v1/catalogo/${encodeURIComponent(id)}`, {
    method: "DELETE",
  });
}

/**
 * Registra a decisao formal do cliente (aprovacao ou pedido de revisao) em uma ordem de servico.
 */
export async function registrarAprovacaoClienteOS(
  id: string,
  dados: AprovacaoClienteRequisicao,
): Promise<OrdemServico> {
  return requisitar<OrdemServico>(
    `/api/v1/ordens-servico/${encodeURIComponent(id)}/aprovacao-cliente`,
    {
      method: "PATCH",
      body: JSON.stringify(dados),
    },
  );
}

/**
 * Consulta metricas agregadas das ordens de servico calculadas via Aggregation Pipeline no MongoDB.
 */
export async function obterMetricasOrdens(): Promise<MetricasOrdens> {
  return requisitar<MetricasOrdens>("/api/v1/ordens-servico/metricas");
}

/**
 * Lista os registros recentes de telemetria de sincronizacao bidirecional ORM <-> ODM.
 */
export async function listarRegistrosSincronizacao(filtros?: {
  direcao?: string;
  entidade?: string;
}): Promise<RegistroSincronizacao[]> {
  const params = new URLSearchParams();
  if (filtros?.direcao?.trim()) {
    params.set("direcao", filtros.direcao.trim());
  }
  if (filtros?.entidade?.trim()) {
    params.set("entidade", filtros.entidade.trim());
  }
  const query = params.toString() ? `?${params.toString()}` : "";
  return requisitar<RegistroSincronizacao[]>(`/api/v1/sincronizacoes${query}`);
}
