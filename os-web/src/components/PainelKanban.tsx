"use client";

import Link from "next/link";
import { FormEvent, useCallback, useEffect, useMemo, useState } from "react";
import {
  Ativo,
  atualizarFichaTecnicaOS,
  atualizarItensOS,
  atualizarOrdemServico,
  atualizarStatusOS,
  CatalogoItem,
  Cliente,
  criarOrdemServico,
  ErroApi,
  FichaTecnica,
  formatarMoedaBrl,
  ItemOrdemEmbutido,
  LaudoTecnicoEmbutido,
  listarAtivos,
  listarCatalogo,
  listarClientes,
  listarOrdensServico,
  listarRevisoesOS,
  listarTecnicos,
  listarTemplatesCategoria,
  MetricasOrdens,
  obterMetricasOrdens,
  OrdemServico,
  PrioridadeOS,
  RevisaoOrcamento,
  StatusOrdemServico,
  Tecnico,
  TemplateCategoria,
} from "@/lib/api";
import {
  criarFichaInicialPorCategoria,
  FormularioFichaDinamica,
} from "@/components/FormularioFichaDinamica";
import { HistoricoRevisoes } from "@/components/HistoricoRevisoes";

interface DefinicaoColunaKanban {
  status: StatusOrdemServico;
  rotulo: string;
  badgeClass: string;
  headerClass: string;
}

const COLUNAS_KANBAN: DefinicaoColunaKanban[] = [
  {
    status: "ABERTA",
    rotulo: "Aberta",
    badgeClass: "bg-sky-100 text-sky-800 border-sky-200",
    headerClass: "border-t-4 border-t-sky-600",
  },
  {
    status: "EM_DIAGNOSTICO",
    rotulo: "Em Diagnostico",
    badgeClass: "bg-violet-100 text-violet-800 border-violet-200",
    headerClass: "border-t-4 border-t-violet-600",
  },
  {
    status: "AGUARDANDO_APROVACAO",
    rotulo: "Aguardando Aprovacao",
    badgeClass: "bg-amber-100 text-amber-800 border-amber-200",
    headerClass: "border-t-4 border-t-amber-500",
  },
  {
    status: "EM_EXECUCAO",
    rotulo: "Em Execucao",
    badgeClass: "bg-cyan-100 text-cyan-800 border-cyan-200",
    headerClass: "border-t-4 border-t-cyan-600",
  },
  {
    status: "CONCLUIDA",
    rotulo: "Concluida",
    badgeClass: "bg-emerald-100 text-emerald-800 border-emerald-200",
    headerClass: "border-t-4 border-t-emerald-600",
  },
  {
    status: "CANCELADA",
    rotulo: "Cancelada",
    badgeClass: "bg-rose-100 text-rose-800 border-rose-200",
    headerClass: "border-t-4 border-t-rose-600",
  },
];

const TRANSICOES_VALIDAS: Record<StatusOrdemServico, StatusOrdemServico[]> = {
  ABERTA: ["EM_DIAGNOSTICO", "CANCELADA"],
  EM_DIAGNOSTICO: ["AGUARDANDO_APROVACAO", "EM_EXECUCAO", "CANCELADA"],
  AGUARDANDO_APROVACAO: ["EM_EXECUCAO", "EM_DIAGNOSTICO", "CANCELADA"],
  EM_EXECUCAO: ["CONCLUIDA", "AGUARDANDO_APROVACAO", "CANCELADA"],
  CONCLUIDA: [],
  CANCELADA: [],
};

const ROTULOS_STATUS: Record<StatusOrdemServico, string> = {
  ABERTA: "Aberta",
  EM_DIAGNOSTICO: "Em Diagnostico",
  AGUARDANDO_APROVACAO: "Aguardando Aprovacao",
  EM_EXECUCAO: "Em Execucao",
  CONCLUIDA: "Concluida",
  CANCELADA: "Cancelada",
};

const BADGE_PRIORIDADE: Record<PrioridadeOS, string> = {
  BAIXA: "bg-slate-100 text-slate-700",
  NORMAL: "bg-sky-50 text-sky-700",
  ALTA: "bg-amber-100 text-amber-800",
  URGENTE: "bg-rose-100 text-rose-800",
};

type AbaDetalhes =
  | "resumo"
  | "orcamento"
  | "revisoes"
  | "ficha"
  | "laudo"
  | "linhaTempo";

function sanitizarFichaAntesEnvio(ficha: FichaTecnica): FichaTecnica {
  if (ficha.tipoFicha === "SERVICO_GERAL") {
    return {
      ...ficha,
      atributos: ficha.atributos.filter(
        (item) => item.chave.trim().length > 0 && item.valor.trim().length > 0,
      ),
    };
  }
  return ficha;
}

function formatarDataHoraBr(iso?: string | null): string {
  if (!iso) {
    return "-";
  }
  const data = new Date(iso);
  if (Number.isNaN(data.getTime())) {
    return iso;
  }
  return new Intl.DateTimeFormat("pt-BR", {
    dateStyle: "short",
    timeStyle: "short",
  }).format(data);
}

export function PainelKanban() {
  const [ordens, setOrdens] = useState<OrdemServico[]>([]);
  const [clientes, setClientes] = useState<Cliente[]>([]);
  const [ativos, setAtivos] = useState<Ativo[]>([]);
  const [tecnicos, setTecnicos] = useState<Tecnico[]>([]);
  const [templates, setTemplates] = useState<TemplateCategoria[]>([]);
  const [catalogo, setCatalogo] = useState<CatalogoItem[]>([]);
  const [metricasApi, setMetricasApi] = useState<MetricasOrdens | null>(null);

  const [filtroCategoria, setFiltroCategoria] = useState("");
  const [filtroProtocolo, setFiltroProtocolo] = useState("");
  const [carregando, setCarregando] = useState(true);
  const [mensagemErro, setMensagemErro] = useState<string | null>(null);
  const [mensagemSucesso, setMensagemSucesso] = useState<string | null>(null);

  // Drag & Drop
  const [ordemArrastadaId, setOrdemArrastadaId] = useState<string | null>(null);
  const [colunaAlvoDrop, setColunaAlvoDrop] =
    useState<StatusOrdemServico | null>(null);

  // Modal Nova OS
  const [modalNovaAberto, setModalNovaAberto] = useState(false);
  const [novoClienteId, setNovoClienteId] = useState("");
  const [novoAtivoId, setNovoAtivoId] = useState("");
  const [novoTecnicoId, setNovoTecnicoId] = useState("");
  const [novaCategoria, setNovaCategoria] = useState("ELETRONICO");
  const [novaPrioridade, setNovaPrioridade] = useState<PrioridadeOS>("NORMAL");
  const [novoTitulo, setNovoTitulo] = useState("");
  const [novoProblema, setNovoProblema] = useState("");
  const [novoValorEstimado, setNovoValorEstimado] = useState("0");
  const [novasObservacoes, setNovasObservacoes] = useState("");
  const [novaFicha, setNovaFicha] = useState<FichaTecnica>(() =>
    criarFichaInicialPorCategoria("ELETRONICO"),
  );
  const [salvandoNova, setSalvandoNova] = useState(false);

  // Modal Detalhes OS
  const [ordemDetalhes, setOrdemDetalhes] = useState<OrdemServico | null>(null);
  const [abaAtiva, setAbaAtiva] = useState<AbaDetalhes>("resumo");
  const [observacaoStatus, setObservacaoStatus] = useState("");
  const [fichaEdicao, setFichaEdicao] = useState<FichaTecnica>(() =>
    criarFichaInicialPorCategoria("SERVICO_GERAL"),
  );
  const [categoriaFichaEdicao, setCategoriaFichaEdicao] =
    useState("SERVICO_GERAL");
  const [laudoDiagnostico, setLaudoDiagnostico] = useState("");
  const [laudoCausaRaiz, setLaudoCausaRaiz] = useState("");
  const [laudoSolucao, setLaudoSolucao] = useState("");
  const [laudoGarantiaDias, setLaudoGarantiaDias] = useState("90");
  const [laudoObservacoes, setLaudoObservacoes] = useState("");
  const [itensEdicao, setItensEdicao] = useState<ItemOrdemEmbutido[]>([]);
  const [catalogoSelecionadoId, setCatalogoSelecionadoId] = useState("");
  const [itemQtd, setItemQtd] = useState("1");
  const [itemValorUnitario, setItemValorUnitario] = useState("0.00");
  const [itemDesconto, setItemDesconto] = useState("0.00");
  const [motivoRevisao, setMotivoRevisao] = useState("");
  const [revisoesDetalhes, setRevisoesDetalhes] = useState<RevisaoOrcamento[]>(
    [],
  );
  const [carregandoRevisoes, setCarregandoRevisoes] = useState(false);
  const [processandoModal, setProcessandoModal] = useState(false);

  const carregarDados = useCallback(async () => {
    setCarregando(true);
    setMensagemErro(null);
    try {
      const [
        listaOrdens,
        listaClientes,
        listaAtivos,
        listaTecnicos,
        listaTemplates,
        listaCatalogo,
        metricas,
      ] = await Promise.all([
        listarOrdensServico({
          categoria: filtroCategoria || undefined,
          protocolo: filtroProtocolo || undefined,
        }),
        listarClientes(),
        listarAtivos(),
        listarTecnicos({ apenasAtivos: true }),
        listarTemplatesCategoria(),
        listarCatalogo(),
        obterMetricasOrdens().catch(() => null),
      ]);
      setOrdens(listaOrdens);
      setClientes(listaClientes);
      setAtivos(listaAtivos);
      setTecnicos(listaTecnicos);
      setTemplates(listaTemplates);
      setCatalogo(listaCatalogo);
      setMetricasApi(metricas);
    } catch (erro) {
      setMensagemErro(
        erro instanceof ErroApi
          ? erro.message
          : "Falha ao carregar dados do painel Kanban.",
      );
    } finally {
      setCarregando(false);
    }
  }, [filtroCategoria, filtroProtocolo]);

  useEffect(() => {
    let ativo = true;

    Promise.all([
      listarOrdensServico({
        categoria: filtroCategoria || undefined,
        protocolo: filtroProtocolo || undefined,
      }),
      listarClientes(),
      listarAtivos(),
      listarTecnicos({ apenasAtivos: true }),
      listarTemplatesCategoria(),
      listarCatalogo(),
      obterMetricasOrdens().catch(() => null),
    ])
      .then(
        ([
          listaOrdens,
          listaClientes,
          listaAtivos,
          listaTecnicos,
          listaTemplates,
          listaCatalogo,
          metricas,
        ]) => {
          if (!ativo) {
            return;
          }
          setOrdens(listaOrdens);
          setClientes(listaClientes);
          setAtivos(listaAtivos);
          setTecnicos(listaTecnicos);
          setTemplates(listaTemplates);
          setCatalogo(listaCatalogo);
          setMetricasApi(metricas);
          setMensagemErro(null);
        },
      )
      .catch((erro: unknown) => {
        if (!ativo) {
          return;
        }
        setMensagemErro(
          erro instanceof ErroApi
            ? erro.message
            : "Falha ao carregar dados do painel Kanban.",
        );
      })
      .finally(() => {
        if (ativo) {
          setCarregando(false);
        }
      });

    return () => {
      ativo = false;
    };
  }, [filtroCategoria, filtroProtocolo]);

  const mapaTemplates = useMemo(() => {
    const mapa = new Map<string, TemplateCategoria>();
    for (const tpl of templates) {
      mapa.set(tpl.codigoCategoria.toUpperCase(), tpl);
    }
    return mapa;
  }, [templates]);

  const ativosDoClienteSelecionado = useMemo(() => {
    if (!novoClienteId) {
      return [];
    }
    return ativos.filter((ativo) => ativo.clienteId === novoClienteId);
  }, [ativos, novoClienteId]);

  const ordensPorStatus = useMemo(() => {
    const agrupado: Record<StatusOrdemServico, OrdemServico[]> = {
      ABERTA: [],
      EM_DIAGNOSTICO: [],
      AGUARDANDO_APROVACAO: [],
      EM_EXECUCAO: [],
      CONCLUIDA: [],
      CANCELADA: [],
    };
    for (const os of ordens) {
      agrupado[os.status]?.push(os);
    }
    return agrupado;
  }, [ordens]);

  const resumoMetricas = useMemo(() => {
    const emAndamento = ordens.filter(
      (o) =>
        o.status === "ABERTA" ||
        o.status === "EM_DIAGNOSTICO" ||
        o.status === "EM_EXECUCAO",
    ).length;
    const aguardando = ordensPorStatus.AGUARDANDO_APROVACAO.length;
    const concluidas = ordensPorStatus.CONCLUIDA.length;
    const valorTotal = ordens.reduce((acc, item) => {
      const totalComputado = Number(item.valorTotalGeral) || 0;
      const valor =
        totalComputado > 0 ? totalComputado : Number(item.valorEstimado) || 0;
      return acc + valor;
    }, 0);
    return {
      total: ordens.length,
      emAndamento,
      aguardando,
      concluidas,
      valorTotal,
    };
  }, [ordens, ordensPorStatus]);

  const abrirModalNovaOs = () => {
    setMensagemErro(null);
    setMensagemSucesso(null);
    setNovoClienteId(clientes[0]?.id ?? "");
    const primeiroClienteId = clientes[0]?.id ?? "";
    const primeiroAtivo = ativos.find((a) => a.clienteId === primeiroClienteId);
    setNovoAtivoId(primeiroAtivo?.id ?? "");
    const catInicial = primeiroAtivo?.categoria || "ELETRONICO";
    setNovaCategoria(catInicial);
    setNovaFicha(
      primeiroAtivo?.fichaTecnica ??
        criarFichaInicialPorCategoria(
          catInicial,
          mapaTemplates.get(catInicial.toUpperCase()) ?? null,
        ),
    );
    setNovoTecnicoId("");
    setNovaPrioridade("NORMAL");
    setNovoTitulo("");
    setNovoProblema("");
    setNovoValorEstimado("0");
    setNovasObservacoes("");
    setModalNovaAberto(true);
  };

  const aoTrocarClienteNovaOs = (clienteId: string) => {
    setNovoClienteId(clienteId);
    const ativosCliente = ativos.filter((a) => a.clienteId === clienteId);
    const primeiro = ativosCliente[0];
    setNovoAtivoId(primeiro?.id ?? "");
    if (primeiro) {
      const cat = primeiro.categoria || "SERVICO_GERAL";
      setNovaCategoria(cat);
      setNovaFicha(
        primeiro.fichaTecnica ??
          criarFichaInicialPorCategoria(
            cat,
            mapaTemplates.get(cat.toUpperCase()) ?? null,
          ),
      );
    }
  };

  const aoTrocarAtivoNovaOs = (ativoId: string) => {
    setNovoAtivoId(ativoId);
    const ativoEncontrado = ativos.find((a) => a.id === ativoId);
    if (ativoEncontrado) {
      const cat = ativoEncontrado.categoria || "SERVICO_GERAL";
      setNovaCategoria(cat);
      setNovaFicha(
        ativoEncontrado.fichaTecnica ??
          criarFichaInicialPorCategoria(
            cat,
            mapaTemplates.get(cat.toUpperCase()) ?? null,
          ),
      );
    }
  };

  const aoTrocarCategoriaNovaOs = (codigoCategoria: string) => {
    setNovaCategoria(codigoCategoria);
    const template = mapaTemplates.get(codigoCategoria.toUpperCase()) ?? null;
    setNovaFicha(criarFichaInicialPorCategoria(codigoCategoria, template));
  };

  const submeterNovaOs = async (evento: FormEvent) => {
    evento.preventDefault();
    setSalvandoNova(true);
    setMensagemErro(null);
    try {
      const valorNumerico = Number.parseFloat(
        novoValorEstimado.replace(",", "."),
      );
      const criada = await criarOrdemServico({
        clienteId: novoClienteId,
        ativoId: novoAtivoId,
        tecnicoId: novoTecnicoId || undefined,
        categoria: novaCategoria,
        prioridade: novaPrioridade,
        titulo: novoTitulo.trim(),
        problemaRelatado: novoProblema.trim(),
        observacoes: novasObservacoes.trim(),
        valorEstimado: Number.isNaN(valorNumerico) ? 0 : valorNumerico,
        fichaTecnica: sanitizarFichaAntesEnvio(novaFicha),
      });
      setOrdens((anterior) => [criada, ...anterior]);
      setModalNovaAberto(false);
      setMensagemSucesso(
        `Ordem ${criada.protocolo} criada com sucesso no MongoDB (v${criada.versaoSchema}).`,
      );
    } catch (erro) {
      setMensagemErro(
        erro instanceof ErroApi
          ? erro.message
          : "Nao foi possivel criar a ordem de servico.",
      );
    } finally {
      setSalvandoNova(false);
    }
  };

  const abrirDetalhesOs = (os: OrdemServico) => {
    setOrdemDetalhes(os);
    setAbaAtiva("resumo");
    setObservacaoStatus("");
    const cat = os.categoria || os.ativo?.categoria || "SERVICO_GERAL";
    setCategoriaFichaEdicao(cat);
    const tpl = mapaTemplates.get(cat.toUpperCase()) ?? null;
    setFichaEdicao(os.fichaTecnica ?? criarFichaInicialPorCategoria(cat, tpl));

    setLaudoDiagnostico(os.laudoTecnico?.diagnostico ?? "");
    setLaudoCausaRaiz(os.laudoTecnico?.causaRaiz ?? "");
    setLaudoSolucao(os.laudoTecnico?.solucao ?? "");
    setLaudoGarantiaDias(String(os.laudoTecnico?.garantiaDias ?? 90));
    setLaudoObservacoes(os.laudoTecnico?.observacoes ?? "");

    setItensEdicao(os.itens ? os.itens.map((it) => ({ ...it })) : []);
    setCatalogoSelecionadoId(catalogo[0]?.id ?? "");
    setItemQtd("1");
    setItemValorUnitario(
      catalogo[0] ? String(catalogo[0].valorUnitarioPadrao) : "0.00",
    );
    setItemDesconto("0.00");
    setMotivoRevisao("");
    setRevisoesDetalhes(os.historicoRevisoes ?? []);
  };

  const totaisOrcamentoEdicao = useMemo(() => {
    let pecas = 0;
    let servicos = 0;
    for (const item of itensEdicao) {
      const bruto = (Number(item.quantidade) || 0) * (Number(item.valorUnitario) || 0);
      const sub = Math.max(0, bruto - (Number(item.desconto) || 0));
      if (item.tipo === "SERVICO") {
        servicos += sub;
      } else {
        pecas += sub;
      }
    }
    return { pecas, servicos, geral: pecas + servicos };
  }, [itensEdicao]);

  const aoTrocarItemCatalogo = (idCatalogo: string) => {
    setCatalogoSelecionadoId(idCatalogo);
    const encontrado = catalogo.find((c) => c.id === idCatalogo);
    if (encontrado) {
      setItemValorUnitario(String(encontrado.valorUnitarioPadrao));
    }
  };

  const adicionarItemNaListaEdicao = () => {
    const selecionado = catalogo.find((c) => c.id === catalogoSelecionadoId);
    if (!selecionado) {
      setMensagemErro("Selecione uma peca ou servico do catalogo.");
      return;
    }
    const qtd = Number.parseFloat(itemQtd.replace(",", "."));
    const unit = Number.parseFloat(itemValorUnitario.replace(",", "."));
    const desc = Number.parseFloat(itemDesconto.replace(",", "."));
    if (Number.isNaN(qtd) || qtd <= 0) {
      setMensagemErro("Informe uma quantidade maior que zero.");
      return;
    }
    if (Number.isNaN(unit) || unit < 0) {
      setMensagemErro("Informe um valor unitario valido.");
      return;
    }
    if (Number.isNaN(desc) || desc < 0) {
      setMensagemErro("Informe um desconto valido (>= 0).");
      return;
    }
    const subtotal = Math.max(0, Number((qtd * unit - desc).toFixed(2)));
    const novo: ItemOrdemEmbutido = {
      catalogoItemId: selecionado.id,
      catalogoItemIdSql: selecionado.idSql,
      codigo: selecionado.codigo,
      nome: selecionado.nome,
      tipo: selecionado.tipo,
      unidadeMedida: selecionado.unidadeMedida,
      quantidade: qtd,
      valorUnitario: unit,
      desconto: desc,
      subtotal,
    };
    setItensEdicao((anterior) => [...anterior, novo]);
    setItemQtd("1");
    setItemDesconto("0.00");
    setMensagemErro(null);
  };

  const removerItemDaListaEdicao = (indice: number) => {
    setItensEdicao((anterior) => anterior.filter((_, idx) => idx !== indice));
  };

  const salvarOrcamentoDetalhes = async () => {
    if (!ordemDetalhes) {
      return;
    }
    setProcessandoModal(true);
    setMensagemErro(null);
    setMensagemSucesso(null);
    try {
      const atualizada = await atualizarItensOS(ordemDetalhes.id, {
        itens: itensEdicao,
        motivo: motivoRevisao.trim() || "ATUALIZACAO_ITENS",
        autor: "PainelKanban",
      });
      setOrdens((lista) =>
        lista.map((item) => (item.id === atualizada.id ? atualizada : item)),
      );
      setOrdemDetalhes(atualizada);
      setItensEdicao(atualizada.itens ?? []);
      setRevisoesDetalhes(atualizada.historicoRevisoes ?? []);
      setMotivoRevisao("");
      const versaoAtual = atualizada.historicoRevisoes?.length ?? 1;
      setMensagemSucesso(
        `Orcamento da OS ${atualizada.protocolo} salvo (revisao v${versaoAtual}) com total de ${formatarMoedaBrl(Number(atualizada.valorTotalGeral) || 0)}.`,
      );
    } catch (erro) {
      setMensagemErro(
        erro instanceof ErroApi
          ? erro.message
          : "Nao foi possivel salvar os itens do orcamento.",
      );
    } finally {
      setProcessandoModal(false);
    }
  };

  const abrirAbaDetalhes = async (aba: AbaDetalhes) => {
    setAbaAtiva(aba);
    if (aba === "revisoes" && ordemDetalhes) {
      setCarregandoRevisoes(true);
      try {
        const lista = await listarRevisoesOS(ordemDetalhes.id);
        setRevisoesDetalhes(lista);
      } catch {
        setRevisoesDetalhes(ordemDetalhes.historicoRevisoes ?? []);
      } finally {
        setCarregandoRevisoes(false);
      }
    }
  };

  const executarTransicaoStatus = async (
    os: OrdemServico,
    novoStatus: StatusOrdemServico,
    observacao?: string,
  ) => {
    setMensagemErro(null);
    setMensagemSucesso(null);
    setProcessandoModal(true);
    try {
      const atualizada = await atualizarStatusOS(os.id, {
        status: novoStatus,
        observacao: observacao?.trim() || undefined,
        autor: "PainelKanban",
      });
      setOrdens((lista) =>
        lista.map((item) => (item.id === atualizada.id ? atualizada : item)),
      );
      if (ordemDetalhes?.id === atualizada.id) {
        setOrdemDetalhes(atualizada);
        setRevisoesDetalhes(atualizada.historicoRevisoes ?? []);
        setObservacaoStatus("");
      }
      setMensagemSucesso(
        `${atualizada.protocolo} movida para ${ROTULOS_STATUS[atualizada.status]}.`,
      );
    } catch (erro) {
      setMensagemErro(
        erro instanceof ErroApi
          ? erro.message
          : "Transicao de status nao permitida.",
      );
    } finally {
      setProcessandoModal(false);
    }
  };

  const salvarFichaTecnicaDetalhes = async () => {
    if (!ordemDetalhes) {
      return;
    }
    setProcessandoModal(true);
    setMensagemErro(null);
    try {
      const atualizada = await atualizarFichaTecnicaOS(ordemDetalhes.id, {
        fichaTecnica: sanitizarFichaAntesEnvio(fichaEdicao),
        categoria: categoriaFichaEdicao,
        autor: "PainelKanban",
      });
      setOrdens((lista) =>
        lista.map((item) => (item.id === atualizada.id ? atualizada : item)),
      );
      setOrdemDetalhes(atualizada);
      setMensagemSucesso(
        `Ficha tecnica da OS ${atualizada.protocolo} atualizada com sucesso.`,
      );
    } catch (erro) {
      setMensagemErro(
        erro instanceof ErroApi
          ? erro.message
          : "Nao foi possivel atualizar a ficha tecnica.",
      );
    } finally {
      setProcessandoModal(false);
    }
  };

  const salvarLaudoDetalhes = async (evento: FormEvent) => {
    evento.preventDefault();
    if (!ordemDetalhes) {
      return;
    }
    setProcessandoModal(true);
    setMensagemErro(null);
    try {
      const garantia = Number.parseInt(laudoGarantiaDias, 10);
      const laudo: LaudoTecnicoEmbutido = {
        diagnostico: laudoDiagnostico.trim(),
        causaRaiz: laudoCausaRaiz.trim(),
        solucao: laudoSolucao.trim(),
        garantiaDias: Number.isNaN(garantia) ? 90 : garantia,
        observacoes: laudoObservacoes.trim(),
      };
      const atualizada = await atualizarOrdemServico(ordemDetalhes.id, {
        protocolo: ordemDetalhes.protocolo,
        clienteId: ordemDetalhes.cliente?.id ?? undefined,
        ativoId: ordemDetalhes.ativo?.id ?? undefined,
        tecnicoId: ordemDetalhes.tecnico?.id ?? undefined,
        cliente: ordemDetalhes.cliente,
        ativo: ordemDetalhes.ativo,
        tecnico: ordemDetalhes.tecnico,
        categoria: ordemDetalhes.categoria,
        status: ordemDetalhes.status,
        prioridade: ordemDetalhes.prioridade,
        titulo: ordemDetalhes.titulo,
        problemaRelatado: ordemDetalhes.problemaRelatado,
        observacoes: ordemDetalhes.observacoes,
        valorEstimado: ordemDetalhes.valorEstimado,
        fichaTecnica: ordemDetalhes.fichaTecnica,
        laudoTecnico: laudo,
      });
      setOrdens((lista) =>
        lista.map((item) => (item.id === atualizada.id ? atualizada : item)),
      );
      setOrdemDetalhes(atualizada);
      setMensagemSucesso(
        `Laudo tecnico 1:1 da OS ${atualizada.protocolo} salvo com sucesso.`,
      );
    } catch (erro) {
      setMensagemErro(
        erro instanceof ErroApi
          ? erro.message
          : "Nao foi possivel salvar o laudo tecnico.",
      );
    } finally {
      setProcessandoModal(false);
    }
  };

  const aoSoltarNaColuna = async (statusDestino: StatusOrdemServico) => {
    setColunaAlvoDrop(null);
    if (!ordemArrastadaId) {
      return;
    }
    const ordem = ordens.find((o) => o.id === ordemArrastadaId);
    setOrdemArrastadaId(null);
    if (!ordem || ordem.status === statusDestino) {
      return;
    }
    if (!TRANSICOES_VALIDAS[ordem.status].includes(statusDestino)) {
      setMensagemErro(
        `Transicao bloqueada pela maquina de estados: ${ROTULOS_STATUS[ordem.status]} -> ${ROTULOS_STATUS[statusDestino]}.`,
      );
      return;
    }
    await executarTransicaoStatus(ordem, statusDestino);
  };

  return (
    <div className="space-y-5">
      <header className="flex flex-col gap-4 rounded-lg border border-slate-200 bg-white p-5 shadow-xs lg:flex-row lg:items-center lg:justify-between">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">
            Painel Kanban — Ordens de Servico
          </h1>
          <p className="mt-1 text-sm text-slate-600">
            Acompanhamento interativo agrupado por status com ficha tecnica
            polimorfica, laudo 1:1 e maquina de estados validada.
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2.5">
          <input
            type="text"
            value={filtroProtocolo}
            onChange={(e) => setFiltroProtocolo(e.target.value)}
            placeholder="Filtrar protocolo ou titulo..."
            className="w-52 rounded-md border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 focus:border-sky-700 focus:outline-none"
          />
          <select
            value={filtroCategoria}
            onChange={(e) => setFiltroCategoria(e.target.value)}
            aria-label="Filtrar por categoria"
            className="rounded-md border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 focus:border-sky-700 focus:outline-none"
          >
            <option value="">Todas as categorias</option>
            {templates.map((tpl) => (
              <option key={tpl.codigoCategoria} value={tpl.codigoCategoria}>
                {tpl.nomeExibicao}
              </option>
            ))}
          </select>
          <button
            type="button"
            onClick={() => void carregarDados()}
            className="rounded-md border border-slate-300 bg-white px-3.5 py-2 text-sm font-medium text-slate-700 hover:bg-slate-100"
          >
            Atualizar
          </button>
          <button
            type="button"
            onClick={abrirModalNovaOs}
            className="rounded-md bg-sky-700 px-4 py-2 text-sm font-semibold text-white transition-colors hover:bg-sky-800"
          >
            + Nova OS
          </button>
        </div>
      </header>

      <section
        aria-label="Metricas agregadas das ordens de servico"
        className="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-4"
      >
        <div className="rounded-lg border border-slate-200 bg-white p-4">
          <p className="text-xs font-medium text-slate-500">
            Total de OS (MongoDB)
          </p>
          <p className="mt-1 font-mono text-2xl font-bold text-slate-900">
            {metricasApi ? metricasApi.totalOrdens : resumoMetricas.total}
          </p>
          <p className="mt-1 text-[11px] text-slate-500">
            Aguardando aprovacao:{" "}
            <span className="font-mono font-semibold text-amber-700">
              {metricasApi
                ? (metricasApi.totaisPorStatus.AGUARDANDO_APROVACAO ?? 0)
                : resumoMetricas.aguardando}
            </span>{" "}
            | Em execucao:{" "}
            <span className="font-mono font-semibold text-cyan-700">
              {metricasApi
                ? (metricasApi.totaisPorStatus.EM_EXECUCAO ?? 0)
                : ordensPorStatus.EM_EXECUCAO.length}
            </span>
          </p>
        </div>

        <div className="rounded-lg border border-slate-200 bg-white p-4">
          <p className="text-xs font-medium text-slate-500">
            Faturamento Previsto
          </p>
          <p className="mt-1 font-mono text-xl font-bold text-sky-700">
            {formatarMoedaBrl(
              metricasApi
                ? metricasApi.faturamentoPrevisto
                : resumoMetricas.valorTotal,
            )}
          </p>
          <p className="mt-1 text-[11px] text-slate-500">
            Pipeline de agregacao (exclui canceladas)
          </p>
        </div>

        <div className="rounded-lg border border-slate-200 bg-white p-4">
          <p className="text-xs font-medium text-slate-500">
            Faturamento Concluido
          </p>
          <p className="mt-1 font-mono text-xl font-bold text-emerald-700">
            {formatarMoedaBrl(metricasApi ? metricasApi.faturamentoConcluido : 0)}
          </p>
          <p className="mt-1 text-[11px] text-slate-500">
            Ordens concluidas:{" "}
            <span className="font-mono font-semibold text-emerald-700">
              {metricasApi
                ? (metricasApi.totaisPorStatus.CONCLUIDA ?? 0)
                : resumoMetricas.concluidas}
            </span>
          </p>
        </div>

        <div className="rounded-lg border border-slate-200 bg-white p-4">
          <p className="text-xs font-medium text-slate-500">
            Taxa de Aprovacao do Cliente
          </p>
          <p className="mt-1 font-mono text-2xl font-bold text-violet-700">
            {metricasApi
              ? `${metricasApi.taxaAprovacao.toFixed(1).replace(".", ",")}%`
              : "0,0%"}
          </p>
          <p className="mt-1 text-[11px] text-slate-500">
            {metricasApi
              ? `${metricasApi.totalAprovadasCliente} aprovadas de ${metricasApi.totalAvaliacoesCliente} avaliacoes`
              : "Aguardando decisoes no portal"}
          </p>
        </div>
      </section>

      {mensagemErro && (
        <div
          role="alert"
          className="rounded-md border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-800"
        >
          {mensagemErro}
        </div>
      )}

      {mensagemSucesso && (
        <div
          role="status"
          className="rounded-md border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-800"
        >
          {mensagemSucesso}
        </div>
      )}

      {carregando ? (
        <div className="rounded-lg border border-slate-200 bg-white p-10 text-center text-sm text-slate-500">
          Carregando quadro Kanban de ordens de servico...
        </div>
      ) : (
        <div className="grid grid-cols-1 gap-4 md:grid-cols-2 xl:grid-cols-3 2xl:grid-cols-6">
          {COLUNAS_KANBAN.map((coluna) => {
            const listaColuna = ordensPorStatus[coluna.status];
            const destaqueDrop = colunaAlvoDrop === coluna.status;

            return (
              <section
                key={coluna.status}
                onDragOver={(e) => {
                  e.preventDefault();
                  setColunaAlvoDrop(coluna.status);
                }}
                onDragLeave={() => setColunaAlvoDrop(null)}
                onDrop={() => void aoSoltarNaColuna(coluna.status)}
                className={`flex min-h-[420px] flex-col rounded-lg border bg-slate-100/70 p-3 transition-colors ${
                  coluna.headerClass
                } ${
                  destaqueDrop
                    ? "border-sky-500 bg-sky-50/70"
                    : "border-slate-200"
                }`}
              >
                <div className="mb-3 flex items-center justify-between gap-2">
                  <span
                    className={`rounded-full border px-2.5 py-0.5 text-xs font-semibold ${coluna.badgeClass}`}
                  >
                    {coluna.rotulo}
                  </span>
                  <span className="rounded-full bg-white px-2 py-0.5 font-mono text-xs font-semibold text-slate-600">
                    {listaColuna.length}
                  </span>
                </div>

                <div className="flex flex-1 flex-col gap-2.5">
                  {listaColuna.length === 0 ? (
                    <p className="rounded-md border border-dashed border-slate-300 p-4 text-center text-xs text-slate-400">
                      Nenhuma OS nesta coluna
                    </p>
                  ) : (
                    listaColuna.map((os) => {
                      const proximos = TRANSICOES_VALIDAS[os.status];
                      return (
                        <article
                          key={os.id}
                          draggable={proximos.length > 0}
                          onDragStart={() => setOrdemArrastadaId(os.id)}
                          onDragEnd={() => {
                            setOrdemArrastadaId(null);
                            setColunaAlvoDrop(null);
                          }}
                          onClick={() => abrirDetalhesOs(os)}
                          className="cursor-pointer rounded-lg border border-slate-200 bg-white p-3 shadow-xs transition-all hover:border-sky-400 hover:shadow-sm"
                        >
                          <div className="flex items-center justify-between gap-2">
                            <span className="font-mono text-xs font-bold text-sky-800">
                              {os.protocolo}
                            </span>
                            <span
                              className={`rounded px-1.5 py-0.5 text-[10px] font-semibold ${BADGE_PRIORIDADE[os.prioridade]}`}
                            >
                              {os.prioridade}
                            </span>
                          </div>

                          <h3 className="mt-1.5 line-clamp-2 text-sm font-semibold text-slate-900">
                            {os.titulo}
                          </h3>

                          <p className="mt-1 text-xs text-slate-600">
                            {os.cliente?.nome ?? "Cliente nao informado"}
                          </p>
                          <p className="text-xs text-slate-500">
                            {os.ativo
                              ? `${os.ativo.marca ?? ""} ${os.ativo.modelo ?? ""}`.trim()
                              : "Ativo nao informado"}
                          </p>

                          <div className="mt-2.5 flex flex-wrap items-center justify-between gap-1.5 border-t border-slate-100 pt-2">
                            <span className="rounded bg-slate-100 px-1.5 py-0.5 font-mono text-[10px] text-slate-700">
                              {os.categoria}
                            </span>
                            <span className="font-mono text-xs font-semibold text-slate-800">
                              {formatarMoedaBrl(
                                (Number(os.valorTotalGeral) || 0) > 0
                                  ? Number(os.valorTotalGeral)
                                  : Number(os.valorEstimado) || 0,
                              )}
                            </span>
                          </div>

                          <div className="mt-2 flex items-center justify-between text-[11px] text-slate-400">
                            <span>
                              {os.itens?.length ?? 0} item(ns) •{" "}
                              {os.laudoTecnico ? "Laudo OK" : "Sem laudo"}
                            </span>
                            <span className="font-mono">
                              rev v{os.historicoRevisoes?.length || 1}
                            </span>
                          </div>
                        </article>
                      );
                    })
                  )}
                </div>
              </section>
            );
          })}
        </div>
      )}

      {modalNovaAberto && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/60 p-4"
          role="dialog"
          aria-modal="true"
          aria-label="Abrir nova ordem de servico"
        >
          <div className="max-h-[92vh] w-full max-w-3xl overflow-y-auto rounded-xl bg-slate-50 p-6 shadow-xl">
            <div className="flex items-center justify-between border-b border-slate-200 pb-3">
              <div>
                <h2 className="text-lg font-bold text-slate-900">
                  Nova Ordem de Servico
                </h2>
                <p className="text-xs text-slate-500">
                  Selecione o template de categoria para adaptar a ficha tecnica
                  polimorfica.
                </p>
              </div>
              <button
                type="button"
                onClick={() => setModalNovaAberto(false)}
                className="rounded-md px-2.5 py-1 text-sm font-semibold text-slate-500 hover:bg-slate-200"
              >
                Fechar
              </button>
            </div>

            <form onSubmit={submeterNovaOs} className="mt-4 space-y-4">
              <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                <div>
                  <label className="block text-xs font-semibold text-slate-700">
                    Cliente *
                  </label>
                  <select
                    required
                    value={novoClienteId}
                    onChange={(e) => aoTrocarClienteNovaOs(e.target.value)}
                    className="mt-1 w-full rounded-md border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 focus:border-sky-700 focus:outline-none"
                  >
                    <option value="">Selecione um cliente...</option>
                    {clientes.map((cli) => (
                      <option key={cli.id} value={cli.id}>
                        {cli.nome} ({cli.documento})
                      </option>
                    ))}
                  </select>
                </div>

                <div>
                  <label className="block text-xs font-semibold text-slate-700">
                    Ativo do Cliente *
                  </label>
                  <select
                    required
                    value={novoAtivoId}
                    onChange={(e) => aoTrocarAtivoNovaOs(e.target.value)}
                    className="mt-1 w-full rounded-md border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 focus:border-sky-700 focus:outline-none"
                  >
                    <option value="">Selecione um ativo...</option>
                    {ativosDoClienteSelecionado.map((atv) => (
                      <option key={atv.id} value={atv.id}>
                        {atv.marca} {atv.modelo} [{atv.identificadorUnico}]
                      </option>
                    ))}
                  </select>
                </div>

                <div>
                  <label className="block text-xs font-semibold text-slate-700">
                    Template de Categoria (Ficha Tecnica) *
                  </label>
                  <select
                    value={novaCategoria}
                    onChange={(e) => aoTrocarCategoriaNovaOs(e.target.value)}
                    className="mt-1 w-full rounded-md border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 focus:border-sky-700 focus:outline-none"
                  >
                    {templates.length > 0 ? (
                      templates.map((tpl) => (
                        <option
                          key={tpl.codigoCategoria}
                          value={tpl.codigoCategoria}
                        >
                          {tpl.nomeExibicao} ({tpl.codigoCategoria})
                        </option>
                      ))
                    ) : (
                      <>
                        <option value="ELETRONICO">Eletronicos</option>
                        <option value="VEICULO">Veiculos</option>
                        <option value="PREDIAL_CLIMATIZACAO">
                          Predial e Climatizacao
                        </option>
                        <option value="SERVICO_GERAL">Servico Geral</option>
                      </>
                    )}
                  </select>
                </div>

                <div>
                  <label className="block text-xs font-semibold text-slate-700">
                    Tecnico Responsavel
                  </label>
                  <select
                    value={novoTecnicoId}
                    onChange={(e) => setNovoTecnicoId(e.target.value)}
                    className="mt-1 w-full rounded-md border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 focus:border-sky-700 focus:outline-none"
                  >
                    <option value="">Nao atribuido</option>
                    {tecnicos.map((tec) => (
                      <option key={tec.id} value={tec.id}>
                        {tec.nome} ({tec.especialidade})
                      </option>
                    ))}
                  </select>
                </div>

                <div>
                  <label className="block text-xs font-semibold text-slate-700">
                    Prioridade *
                  </label>
                  <select
                    value={novaPrioridade}
                    onChange={(e) =>
                      setNovaPrioridade(e.target.value as PrioridadeOS)
                    }
                    className="mt-1 w-full rounded-md border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 focus:border-sky-700 focus:outline-none"
                  >
                    <option value="BAIXA">Baixa</option>
                    <option value="NORMAL">Normal</option>
                    <option value="ALTA">Alta</option>
                    <option value="URGENTE">Urgente</option>
                  </select>
                </div>

                <div>
                  <label className="block text-xs font-semibold text-slate-700">
                    Valor Estimado (R$)
                  </label>
                  <input
                    type="number"
                    min="0"
                    step="0.01"
                    value={novoValorEstimado}
                    onChange={(e) => setNovoValorEstimado(e.target.value)}
                    className="mt-1 w-full rounded-md border border-slate-300 bg-white px-3 py-2 font-mono text-sm text-slate-900 focus:border-sky-700 focus:outline-none"
                  />
                </div>
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-700">
                  Titulo da OS *
                </label>
                <input
                  type="text"
                  required
                  value={novoTitulo}
                  onChange={(e) => setNovoTitulo(e.target.value)}
                  placeholder="Ex.: Revisao de fonte chaveada e limpeza interna"
                  className="mt-1 w-full rounded-md border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 focus:border-sky-700 focus:outline-none"
                />
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-700">
                  Problema Relatado *
                </label>
                <textarea
                  required
                  rows={3}
                  value={novoProblema}
                  onChange={(e) => setNovoProblema(e.target.value)}
                  placeholder="Descreva os sintomas relatados pelo solicitante..."
                  className="mt-1 w-full rounded-md border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 focus:border-sky-700 focus:outline-none"
                />
              </div>

              <FormularioFichaDinamica
                categoria={novaCategoria}
                template={
                  mapaTemplates.get(novaCategoria.toUpperCase()) ?? null
                }
                valor={novaFicha}
                onChange={setNovaFicha}
              />

              <div>
                <label className="block text-xs font-semibold text-slate-700">
                  Observacoes Gerais
                </label>
                <input
                  type="text"
                  value={novasObservacoes}
                  onChange={(e) => setNovasObservacoes(e.target.value)}
                  placeholder="Anotacoes adicionais da recepcao"
                  className="mt-1 w-full rounded-md border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 focus:border-sky-700 focus:outline-none"
                />
              </div>

              <div className="flex justify-end gap-2.5 border-t border-slate-200 pt-4">
                <button
                  type="button"
                  onClick={() => setModalNovaAberto(false)}
                  className="rounded-md border border-slate-300 bg-white px-4 py-2 text-sm font-medium text-slate-700 hover:bg-slate-100"
                >
                  Cancelar
                </button>
                <button
                  type="submit"
                  disabled={salvandoNova}
                  className="rounded-md bg-sky-700 px-5 py-2 text-sm font-semibold text-white hover:bg-sky-800 disabled:opacity-60"
                >
                  {salvandoNova ? "Salvando..." : "Abrir Ordem de Servico"}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {ordemDetalhes && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/60 p-4"
          role="dialog"
          aria-modal="true"
          aria-label={`Detalhes da ordem ${ordemDetalhes.protocolo}`}
        >
          <div className="max-h-[92vh] w-full max-w-4xl overflow-y-auto rounded-xl bg-slate-50 p-6 shadow-xl">
            <div className="flex flex-wrap items-start justify-between gap-3 border-b border-slate-200 pb-3">
              <div>
                <div className="flex flex-wrap items-center gap-2">
                  <span className="font-mono text-base font-bold text-sky-800">
                    {ordemDetalhes.protocolo}
                  </span>
                  <span
                    className={`rounded-full border px-2.5 py-0.5 text-xs font-semibold ${
                      COLUNAS_KANBAN.find(
                        (c) => c.status === ordemDetalhes.status,
                      )?.badgeClass ?? ""
                    }`}
                  >
                    {ROTULOS_STATUS[ordemDetalhes.status]}
                  </span>
                  <span
                    className={`rounded px-2 py-0.5 text-xs font-semibold ${BADGE_PRIORIDADE[ordemDetalhes.prioridade]}`}
                  >
                    {ordemDetalhes.prioridade}
                  </span>
                  <span className="rounded bg-slate-200 px-2 py-0.5 font-mono text-[11px] text-slate-700">
                    v{ordemDetalhes.versaoSchema}
                  </span>
                </div>
                <h2 className="mt-1 text-lg font-bold text-slate-900">
                  {ordemDetalhes.titulo}
                </h2>
              </div>

              <div className="flex items-center gap-2">
                <Link
                  href={`/acompanhar/${encodeURIComponent(ordemDetalhes.protocolo)}`}
                  className="rounded-md border border-sky-700 bg-white px-3 py-1.5 text-xs font-semibold text-sky-700 hover:bg-sky-50"
                >
                  Portal do Cliente
                </Link>
                <button
                  type="button"
                  onClick={() => setOrdemDetalhes(null)}
                  className="rounded-md px-3 py-1.5 text-sm font-semibold text-slate-600 hover:bg-slate-200"
                >
                  Fechar
                </button>
              </div>
            </div>

            <div className="mt-4 flex flex-wrap gap-2 border-b border-slate-200 pb-3">
              {(
                [
                  ["resumo", "Resumo e Status"],
                  ["orcamento", `Itens e Orcamento (${itensEdicao.length})`],
                  [
                    "revisoes",
                    `Revisoes (${revisoesDetalhes.length || ordemDetalhes.historicoRevisoes?.length || 0})`,
                  ],
                  ["ficha", "Ficha Tecnica Polimorfica"],
                  ["laudo", "Laudo Tecnico (1:1)"],
                  [
                    "linhaTempo",
                    `Linha do Tempo (${ordemDetalhes.linhaDoTempo.length})`,
                  ],
                ] as Array<[AbaDetalhes, string]>
              ).map(([aba, rotulo]) => (
                <button
                  key={aba}
                  type="button"
                  onClick={() => void abrirAbaDetalhes(aba)}
                  className={`rounded-md px-3.5 py-1.5 text-xs font-semibold transition-colors ${
                    abaAtiva === aba
                      ? "bg-sky-700 text-white"
                      : "bg-white text-slate-700 hover:bg-slate-200"
                  }`}
                >
                  {rotulo}
                </button>
              ))}
            </div>

            {abaAtiva === "resumo" && (
              <div className="mt-4 space-y-4">
                <div className="grid grid-cols-1 gap-3 md:grid-cols-3">
                  <div className="rounded-lg border border-slate-200 bg-white p-3.5">
                    <p className="text-[11px] font-semibold uppercase text-slate-400">
                      Cliente (Extended Reference)
                    </p>
                    <p className="mt-1 text-sm font-semibold text-slate-900">
                      {ordemDetalhes.cliente?.nome ?? "-"}
                    </p>
                    <p className="font-mono text-xs text-slate-500">
                      {ordemDetalhes.cliente?.documento ?? "-"}
                    </p>
                    <p className="text-xs text-slate-500">
                      {ordemDetalhes.cliente?.telefone ?? "-"}
                    </p>
                  </div>

                  <div className="rounded-lg border border-slate-200 bg-white p-3.5">
                    <p className="text-[11px] font-semibold uppercase text-slate-400">
                      Ativo (Extended Reference)
                    </p>
                    <p className="mt-1 text-sm font-semibold text-slate-900">
                      {ordemDetalhes.ativo
                        ? `${ordemDetalhes.ativo.marca ?? ""} ${ordemDetalhes.ativo.modelo ?? ""}`.trim()
                        : "-"}
                    </p>
                    <p className="font-mono text-xs text-slate-500">
                      {ordemDetalhes.ativo?.identificadorUnico ?? "-"}
                    </p>
                    <p className="text-xs text-sky-700">
                      {ordemDetalhes.categoria}
                    </p>
                  </div>

                  <div className="rounded-lg border border-slate-200 bg-white p-3.5">
                    <p className="text-[11px] font-semibold uppercase text-slate-400">
                      Tecnico & Estimativa
                    </p>
                    <p className="mt-1 text-sm font-semibold text-slate-900">
                      {ordemDetalhes.tecnico?.nome ?? "Nao atribuido"}
                    </p>
                    <p className="text-xs text-slate-500">
                      {ordemDetalhes.tecnico?.especialidade ?? "-"}
                    </p>
                    <p className="mt-1 font-mono text-sm font-bold text-emerald-700">
                      {formatarMoedaBrl(
                        Number(ordemDetalhes.valorEstimado) || 0,
                      )}
                    </p>
                  </div>
                </div>

                <div className="rounded-lg border border-slate-200 bg-white p-4">
                  <p className="text-xs font-semibold text-slate-700">
                    Problema Relatado
                  </p>
                  <p className="mt-1 whitespace-pre-wrap text-sm text-slate-800">
                    {ordemDetalhes.problemaRelatado}
                  </p>
                  {ordemDetalhes.observacoes && (
                    <p className="mt-2 text-xs text-slate-500">
                      Observacoes: {ordemDetalhes.observacoes}
                    </p>
                  )}
                </div>

                <div className="rounded-lg border border-slate-200 bg-white p-4">
                  <p className="text-xs font-semibold text-slate-700">
                    Transicao de Status (Maquina de Estados)
                  </p>
                  {TRANSICOES_VALIDAS[ordemDetalhes.status].length === 0 ? (
                    <p className="mt-2 text-xs text-slate-500">
                      Esta ordem esta em estado terminal (
                      {ROTULOS_STATUS[ordemDetalhes.status]}) e nao permite
                      novas transicoes.
                    </p>
                  ) : (
                    <div className="mt-2 space-y-3">
                      <input
                        type="text"
                        value={observacaoStatus}
                        onChange={(e) => setObservacaoStatus(e.target.value)}
                        placeholder="Observacao opcional para a linha do tempo..."
                        className="w-full rounded-md border border-slate-300 bg-white px-3 py-1.5 text-sm text-slate-900 focus:border-sky-700 focus:outline-none"
                      />
                      <div className="flex flex-wrap gap-2">
                        {TRANSICOES_VALIDAS[ordemDetalhes.status].map(
                          (destino) => (
                            <button
                              key={destino}
                              type="button"
                              disabled={processandoModal}
                              onClick={() =>
                                void executarTransicaoStatus(
                                  ordemDetalhes,
                                  destino,
                                  observacaoStatus,
                                )
                              }
                              className={`rounded-md px-3.5 py-1.5 text-xs font-semibold transition-colors disabled:opacity-60 ${
                                destino === "CANCELADA"
                                  ? "bg-rose-600 text-white hover:bg-rose-700"
                                  : "bg-sky-700 text-white hover:bg-sky-800"
                              }`}
                            >
                              Avancar para {ROTULOS_STATUS[destino]}
                            </button>
                          ),
                        )}
                      </div>
                    </div>
                  )}
                </div>
              </div>
            )}

            {abaAtiva === "orcamento" && (
              <div className="mt-4 space-y-4">
                <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
                  <div className="rounded-lg border border-slate-200 bg-white p-3.5">
                    <p className="text-[11px] font-semibold uppercase text-slate-400">
                      Total Pecas
                    </p>
                    <p className="mt-1 font-mono text-base font-bold text-slate-900">
                      {formatarMoedaBrl(totaisOrcamentoEdicao.pecas)}
                    </p>
                  </div>
                  <div className="rounded-lg border border-slate-200 bg-white p-3.5">
                    <p className="text-[11px] font-semibold uppercase text-slate-400">
                      Total Servicos
                    </p>
                    <p className="mt-1 font-mono text-base font-bold text-slate-900">
                      {formatarMoedaBrl(totaisOrcamentoEdicao.servicos)}
                    </p>
                  </div>
                  <div className="rounded-lg border border-sky-200 bg-sky-50 p-3.5">
                    <p className="text-[11px] font-semibold uppercase text-sky-700">
                      Total Geral da OS
                    </p>
                    <p className="mt-1 font-mono text-base font-bold text-sky-900">
                      {formatarMoedaBrl(totaisOrcamentoEdicao.geral)}
                    </p>
                  </div>
                </div>

                <div className="rounded-lg border border-slate-200 bg-white p-4 space-y-3">
                  <p className="text-xs font-semibold text-slate-700">
                    Adicionar Peca ou Servico do Catalogo (N:M)
                  </p>
                  <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-6">
                    <div className="sm:col-span-3">
                      <label className="block text-[11px] font-semibold text-slate-600">
                        Item do Catalogo
                      </label>
                      <select
                        value={catalogoSelecionadoId}
                        onChange={(e) => aoTrocarItemCatalogo(e.target.value)}
                        className="mt-1 w-full rounded-md border border-slate-300 bg-white px-2.5 py-2 text-xs text-slate-900 focus:border-sky-700 focus:outline-none"
                      >
                        <option value="">Selecione um item...</option>
                        {catalogo.map((item) => (
                          <option key={item.id} value={item.id}>
                            {item.codigo} - {item.nome} ({item.tipo} |{" "}
                            {formatarMoedaBrl(item.valorUnitarioPadrao)})
                          </option>
                        ))}
                      </select>
                    </div>
                    <div>
                      <label className="block text-[11px] font-semibold text-slate-600">
                        Qtd
                      </label>
                      <input
                        type="number"
                        min="0.01"
                        step="0.01"
                        value={itemQtd}
                        onChange={(e) => setItemQtd(e.target.value)}
                        className="mt-1 w-full rounded-md border border-slate-300 bg-white px-2.5 py-2 font-mono text-xs text-slate-900 focus:border-sky-700 focus:outline-none"
                      />
                    </div>
                    <div>
                      <label className="block text-[11px] font-semibold text-slate-600">
                        Unit. (R$)
                      </label>
                      <input
                        type="number"
                        min="0"
                        step="0.01"
                        value={itemValorUnitario}
                        onChange={(e) => setItemValorUnitario(e.target.value)}
                        className="mt-1 w-full rounded-md border border-slate-300 bg-white px-2.5 py-2 font-mono text-xs text-slate-900 focus:border-sky-700 focus:outline-none"
                      />
                    </div>
                    <div>
                      <label className="block text-[11px] font-semibold text-slate-600">
                        Desc. (R$)
                      </label>
                      <input
                        type="number"
                        min="0"
                        step="0.01"
                        value={itemDesconto}
                        onChange={(e) => setItemDesconto(e.target.value)}
                        className="mt-1 w-full rounded-md border border-slate-300 bg-white px-2.5 py-2 font-mono text-xs text-slate-900 focus:border-sky-700 focus:outline-none"
                      />
                    </div>
                  </div>
                  <div className="flex justify-end">
                    <button
                      type="button"
                      onClick={adicionarItemNaListaEdicao}
                      className="rounded-md bg-slate-800 px-3.5 py-1.5 text-xs font-semibold text-white hover:bg-slate-900"
                    >
                      + Incluir Item no Orcamento
                    </button>
                  </div>
                </div>

                <div className="rounded-lg border border-slate-200 bg-white p-4">
                  <p className="text-xs font-semibold text-slate-700">
                    Itens Vinculados a OS
                  </p>
                  {itensEdicao.length === 0 ? (
                    <p className="mt-3 rounded border border-dashed border-slate-300 p-4 text-center text-xs text-slate-500">
                      Nenhum item adicionado a este orcamento.
                    </p>
                  ) : (
                    <div className="mt-3 overflow-x-auto">
                      <table className="w-full text-left text-xs">
                        <thead>
                          <tr className="border-b border-slate-200 text-slate-500">
                            <th className="py-1.5 pr-2">Codigo</th>
                            <th className="py-1.5 pr-2">Item</th>
                            <th className="py-1.5 pr-2">Tipo</th>
                            <th className="py-1.5 pr-2 text-right">Qtd</th>
                            <th className="py-1.5 pr-2 text-right">Unitario</th>
                            <th className="py-1.5 pr-2 text-right">Desconto</th>
                            <th className="py-1.5 pr-2 text-right">Subtotal</th>
                            <th className="py-1.5 text-right">Acao</th>
                          </tr>
                        </thead>
                        <tbody className="divide-y divide-slate-100">
                          {itensEdicao.map((it, idx) => {
                            const sub = Math.max(
                              0,
                              (Number(it.quantidade) || 0) *
                                (Number(it.valorUnitario) || 0) -
                                (Number(it.desconto) || 0),
                            );
                            return (
                              <tr key={`${it.codigo ?? it.nome}-${idx}`}>
                                <td className="py-2 pr-2 font-mono text-sky-800">
                                  {it.codigo || "-"}
                                </td>
                                <td className="py-2 pr-2 font-medium text-slate-800">
                                  {it.nome}
                                </td>
                                <td className="py-2 pr-2 text-slate-600">
                                  {it.tipo === "PECA" ? "Peca" : "Servico"}
                                </td>
                                <td className="py-2 pr-2 text-right font-mono">
                                  {it.quantidade}
                                </td>
                                <td className="py-2 pr-2 text-right font-mono">
                                  {formatarMoedaBrl(Number(it.valorUnitario) || 0)}
                                </td>
                                <td className="py-2 pr-2 text-right font-mono">
                                  {formatarMoedaBrl(Number(it.desconto) || 0)}
                                </td>
                                <td className="py-2 pr-2 text-right font-mono font-semibold text-slate-900">
                                  {formatarMoedaBrl(sub)}
                                </td>
                                <td className="py-2 text-right">
                                  <button
                                    type="button"
                                    onClick={() => removerItemDaListaEdicao(idx)}
                                    className="rounded px-2 py-0.5 font-semibold text-rose-700 hover:bg-rose-50"
                                  >
                                    Remover
                                  </button>
                                </td>
                              </tr>
                            );
                          })}
                        </tbody>
                      </table>
                    </div>
                  )}
                </div>

                <div className="flex flex-col gap-2.5 sm:flex-row sm:items-center sm:justify-between">
                  <input
                    type="text"
                    value={motivoRevisao}
                    onChange={(e) => setMotivoRevisao(e.target.value)}
                    placeholder="Motivo da revisao (ex.: Inclusao de peca adicional)..."
                    className="flex-1 rounded-md border border-slate-300 bg-white px-3 py-2 text-xs text-slate-900 focus:border-sky-700 focus:outline-none"
                  />
                  <button
                    type="button"
                    disabled={processandoModal}
                    onClick={() => void salvarOrcamentoDetalhes()}
                    className="rounded-md bg-sky-700 px-4 py-2 text-sm font-semibold text-white hover:bg-sky-800 disabled:opacity-60"
                  >
                    {processandoModal
                      ? "Salvando..."
                      : "Salvar Orcamento (Gerar Revisao)"}
                  </button>
                </div>
              </div>
            )}

            {abaAtiva === "revisoes" && (
              <div className="mt-4">
                <HistoricoRevisoes
                  revisoes={revisoesDetalhes}
                  carregando={carregandoRevisoes}
                />
              </div>
            )}

            {abaAtiva === "ficha" && (
              <div className="mt-4 space-y-4">
                <div className="flex flex-wrap items-center gap-3">
                  <label className="text-xs font-semibold text-slate-700">
                    Template de Categoria:
                  </label>
                  <select
                    value={categoriaFichaEdicao}
                    onChange={(e) => {
                      const novaCat = e.target.value;
                      setCategoriaFichaEdicao(novaCat);
                      const tpl =
                        mapaTemplates.get(novaCat.toUpperCase()) ?? null;
                      setFichaEdicao(
                        criarFichaInicialPorCategoria(novaCat, tpl),
                      );
                    }}
                    className="rounded-md border border-slate-300 bg-white px-3 py-1.5 text-sm text-slate-900 focus:border-sky-700 focus:outline-none"
                  >
                    {templates.map((tpl) => (
                      <option
                        key={tpl.codigoCategoria}
                        value={tpl.codigoCategoria}
                      >
                        {tpl.nomeExibicao} ({tpl.codigoCategoria})
                      </option>
                    ))}
                  </select>
                </div>

                <FormularioFichaDinamica
                  categoria={categoriaFichaEdicao}
                  template={
                    mapaTemplates.get(categoriaFichaEdicao.toUpperCase()) ??
                    null
                  }
                  valor={fichaEdicao}
                  onChange={setFichaEdicao}
                />

                <div className="flex justify-end">
                  <button
                    type="button"
                    disabled={processandoModal}
                    onClick={() => void salvarFichaTecnicaDetalhes()}
                    className="rounded-md bg-sky-700 px-4 py-2 text-sm font-semibold text-white hover:bg-sky-800 disabled:opacity-60"
                  >
                    {processandoModal
                      ? "Salvando..."
                      : "Salvar Ficha Tecnica (PATCH)"}
                  </button>
                </div>
              </div>
            )}

            {abaAtiva === "laudo" && (
              <form onSubmit={salvarLaudoDetalhes} className="mt-4 space-y-3">
                <div className="rounded-lg border border-slate-200 bg-white p-4 space-y-3">
                  <div>
                    <label className="block text-xs font-semibold text-slate-700">
                      Diagnostico Tecnico *
                    </label>
                    <textarea
                      required
                      rows={3}
                      value={laudoDiagnostico}
                      onChange={(e) => setLaudoDiagnostico(e.target.value)}
                      placeholder="Avaliacao tecnica detalhada..."
                      className="mt-1 w-full rounded-md border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 focus:border-sky-700 focus:outline-none"
                    />
                  </div>
                  <div>
                    <label className="block text-xs font-semibold text-slate-700">
                      Causa Raiz *
                    </label>
                    <textarea
                      required
                      rows={2}
                      value={laudoCausaRaiz}
                      onChange={(e) => setLaudoCausaRaiz(e.target.value)}
                      placeholder="Origem tecnica identificada..."
                      className="mt-1 w-full rounded-md border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 focus:border-sky-700 focus:outline-none"
                    />
                  </div>
                  <div>
                    <label className="block text-xs font-semibold text-slate-700">
                      Solucao Aplicada *
                    </label>
                    <textarea
                      required
                      rows={3}
                      value={laudoSolucao}
                      onChange={(e) => setLaudoSolucao(e.target.value)}
                      placeholder="Intervencao executada e testes de bancada..."
                      className="mt-1 w-full rounded-md border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 focus:border-sky-700 focus:outline-none"
                    />
                  </div>
                  <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                    <div>
                      <label className="block text-xs font-semibold text-slate-700">
                        Garantia (dias) *
                      </label>
                      <input
                        type="number"
                        min="0"
                        required
                        value={laudoGarantiaDias}
                        onChange={(e) => setLaudoGarantiaDias(e.target.value)}
                        className="mt-1 w-full rounded-md border border-slate-300 bg-white px-3 py-2 font-mono text-sm text-slate-900 focus:border-sky-700 focus:outline-none"
                      />
                    </div>
                    <div>
                      <label className="block text-xs font-semibold text-slate-700">
                        Observacoes do Laudo
                      </label>
                      <input
                        type="text"
                        value={laudoObservacoes}
                        onChange={(e) => setLaudoObservacoes(e.target.value)}
                        placeholder="Recomendacoes ao cliente"
                        className="mt-1 w-full rounded-md border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 focus:border-sky-700 focus:outline-none"
                      />
                    </div>
                  </div>
                </div>

                <div className="flex justify-end">
                  <button
                    type="submit"
                    disabled={processandoModal}
                    className="rounded-md bg-sky-700 px-4 py-2 text-sm font-semibold text-white hover:bg-sky-800 disabled:opacity-60"
                  >
                    {processandoModal
                      ? "Salvando..."
                      : "Salvar Laudo Tecnico 1:1"}
                  </button>
                </div>
              </form>
            )}

            {abaAtiva === "linhaTempo" && (
              <div className="mt-4 space-y-2.5">
                {ordemDetalhes.linhaDoTempo.length === 0 ? (
                  <p className="rounded-md bg-white p-4 text-xs text-slate-500">
                    Nenhum evento registrado na linha do tempo.
                  </p>
                ) : (
                  ordemDetalhes.linhaDoTempo.map((evento, idx) => (
                    <div
                      key={`${evento.instante}-${idx}`}
                      className="rounded-lg border border-slate-200 bg-white p-3.5"
                    >
                      <div className="flex flex-wrap items-center justify-between gap-2">
                        <span className="rounded bg-slate-100 px-2 py-0.5 font-mono text-[11px] font-semibold text-slate-700">
                          {evento.tipo}
                        </span>
                        <span className="font-mono text-xs text-slate-500">
                          {formatarDataHoraBr(evento.instante)}
                        </span>
                      </div>
                      <p className="mt-1.5 text-sm text-slate-800">
                        {evento.descricao}
                      </p>
                      <p className="mt-1 text-xs text-slate-500">
                        Autor: {evento.autor ?? "Sistema"}
                        {evento.statusAnterior && evento.statusNovo
                          ? ` • ${evento.statusAnterior} -> ${evento.statusNovo}`
                          : ""}
                      </p>
                    </div>
                  ))
                )}
              </div>
            )}
          </div>
        </div>
      )}
    </div>
  );
}
