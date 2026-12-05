import { Suspense } from "react";
import { PortalAcompanhamentoCliente } from "@/components/PortalAcompanhamentoCliente";

type PropsPaginaProtocolo = {
  params: Promise<{ protocolo: string }>;
};

/**
 * Le o parametro dinamico da rota dentro de um limite Suspense, exigencia do
 * Partial Prerendering do Next.js 16.5 para acessos dinamicos a `params`.
 */
async function ConteudoProtocolo({ params }: PropsPaginaProtocolo) {
  const { protocolo } = await params;
  const codigo = decodeURIComponent(protocolo).trim().toUpperCase();
  return <PortalAcompanhamentoCliente protocoloInicial={codigo} />;
}

export default function PaginaAcompanharProtocolo({
  params,
}: PropsPaginaProtocolo) {
  return (
    <Suspense
      fallback={
        <p className="mx-auto max-w-xl py-10 text-center text-sm text-slate-600">
          Carregando protocolo...
        </p>
      }
    >
      <ConteudoProtocolo params={params} />
    </Suspense>
  );
}
