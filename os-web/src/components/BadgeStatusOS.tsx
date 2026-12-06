import { StatusOrdemServico } from "@/lib/api";

interface ConfiguracaoBadgeStatus {
  rotulo: string;
  classes: string;
}

const CONFIGURACAO_STATUS: Record<StatusOrdemServico, ConfiguracaoBadgeStatus> = {
  ABERTA: {
    rotulo: "Aberta",
    classes: "bg-sky-100 text-sky-800 border-sky-200",
  },
  EM_DIAGNOSTICO: {
    rotulo: "Em Diagnostico",
    classes: "bg-violet-100 text-violet-800 border-violet-200",
  },
  AGUARDANDO_APROVACAO: {
    rotulo: "Aguardando Aprovacao",
    classes: "bg-amber-100 text-amber-800 border-amber-200",
  },
  EM_EXECUCAO: {
    rotulo: "Em Execucao",
    classes: "bg-cyan-100 text-cyan-800 border-cyan-200",
  },
  CONCLUIDA: {
    rotulo: "Concluida",
    classes: "bg-emerald-100 text-emerald-800 border-emerald-200",
  },
  CANCELADA: {
    rotulo: "Cancelada",
    classes: "bg-rose-100 text-rose-800 border-rose-200",
  },
};

/**
 * Retorna o rotulo legivel em portugues para um status de ordem de servico.
 */
export function obterRotuloStatusOS(status: StatusOrdemServico): string {
  return CONFIGURACAO_STATUS[status].rotulo;
}

/**
 * Retorna as classes Tailwind consistentes com a paleta oficial do OrdemSync para o status informado.
 */
export function obterClassesStatusOS(status: StatusOrdemServico): string {
  return CONFIGURACAO_STATUS[status].classes;
}

interface PropriedadesBadgeStatusOS {
  status: StatusOrdemServico;
  className?: string;
}

/**
 * Badge visual padronizado para exibicao do status de uma ordem de servico.
 */
export function BadgeStatusOS({
  status,
  className = "",
}: PropriedadesBadgeStatusOS) {
  const config = CONFIGURACAO_STATUS[status];
  return (
    <span
      data-status={status}
      className={`inline-flex items-center rounded-full border px-2.5 py-0.5 text-xs font-semibold ${config.classes} ${className}`.trim()}
    >
      {config.rotulo}
    </span>
  );
}
