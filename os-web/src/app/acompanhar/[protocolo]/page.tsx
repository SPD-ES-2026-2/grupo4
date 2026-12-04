import { Suspense } from "react";
import { PortalAcompanhamentoCliente } from "@/components/PortalAcompanhamentoCliente";

interface PropsPaginaProtocolo {
  params: Promise<{ protocolo: string }>;
}

async function ConteudoProtocolo({ params }: PropsPaginaProtocolo) {
  const { protocolo } = await params;
  const codigoDecodificado = decodeURIComponent(protocolo);
  return <PortalAcompanhamentoCliente protocoloInicial={codigoDecodificado} />;
}

export default function PaginaProtocoloCliente({
  params,
}: PropsPaginaProtocolo) {
  return (
    <Suspense
      fallback={
        <div className="mx-auto max-w-3xl rounded-xl border border-slate-200 bg-white p-6 text-center text-sm text-slate-600 shadow-xs">
          Carregando ordem de servico...
        </div>
      }
    >
      <ConteudoProtocolo params={params} />
    </Suspense>
  );
}
