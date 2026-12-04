import Link from "next/link";

export default function PaginaInicial() {
  return (
    <div className="mx-auto max-w-5xl space-y-6">
      <header className="rounded-lg border border-slate-200 bg-white p-6 shadow-xs">
        <span className="inline-block rounded-full bg-sky-100 px-3 py-1 text-xs font-semibold text-sky-800">
          OrdemSync — Plataforma Integrada ORM + ODM + Redis
        </span>
        <h1 className="mt-3 text-2xl font-bold text-slate-900">
          Gestao de Ordens de Servico Offline-First &amp; Portal Web
        </h1>
        <p className="mt-2 text-sm leading-relaxed text-slate-600">
          Plataforma hibrida para assistencia tecnica que integra operacao
          desktop local em SQLite (ORMLite + Outbox transacional), API REST
          documental em Spring Boot + MongoDB com Aggregation Pipelines,
          sincronizacao bidirecional via Redis Pub/Sub protegida por SHA-256 e
          portal mobile-first para aprovacao de orcamentos pelo cliente.
        </p>

        <div className="mt-5 flex flex-wrap gap-3">
          <Link
            href="/painel"
            className="rounded-md bg-sky-700 px-4 py-2 text-sm font-semibold text-white transition-colors hover:bg-sky-800"
          >
            Abrir Painel Kanban
          </Link>
          <Link
            href="/acompanhar"
            className="rounded-md bg-emerald-700 px-4 py-2 text-sm font-semibold text-white transition-colors hover:bg-emerald-800"
          >
            Portal do Cliente (/acompanhar)
          </Link>
          <Link
            href="/sincronizacao"
            className="rounded-md border border-slate-300 bg-white px-4 py-2 text-sm font-semibold text-slate-800 transition-colors hover:bg-slate-100"
          >
            Monitor de Sincronizacao
          </Link>
          <Link
            href="/catalogo"
            className="rounded-md border border-slate-300 bg-white px-4 py-2 text-sm font-semibold text-slate-800 transition-colors hover:bg-slate-100"
          >
            Catalogo N:M
          </Link>
          <Link
            href="/clientes"
            className="rounded-md border border-slate-300 bg-white px-4 py-2 text-sm font-semibold text-slate-800 transition-colors hover:bg-slate-100"
          >
            Clientes e Ativos
          </Link>
        </div>
      </header>

      <section className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <div className="rounded-lg border border-slate-200 bg-white p-5">
          <h2 className="text-sm font-semibold text-slate-900">
            Painel Kanban &amp; Metricas
          </h2>
          <p className="mt-1.5 text-xs leading-relaxed text-slate-600">
            Quadro interativo com maquina de estados, faturamento previsto e
            taxa de aprovacao calculados via Aggregation Pipeline no MongoDB.
          </p>
        </div>
        <div className="rounded-lg border border-slate-200 bg-white p-5">
          <h2 className="text-sm font-semibold text-slate-900">
            Aprovacao do Cliente
          </h2>
          <p className="mt-1.5 text-xs leading-relaxed text-slate-600">
            Portal publico mobile-first por protocolo com ficha tecnica, itens e
            revisoes em BRL, linha do tempo e decisao em um toque.
          </p>
        </div>
        <div className="rounded-lg border border-slate-200 bg-white p-5">
          <h2 className="text-sm font-semibold text-slate-900">
            Sync Bidirecional Redis
          </h2>
          <p className="mt-1.5 text-xs leading-relaxed text-slate-600">
            Canais ORM -&gt; ODM e ODM -&gt; ORM com correlacao MapeamentoId,
            anti-loop SHA-256 e telemetria de latencia em tempo real.
          </p>
        </div>
        <div className="rounded-lg border border-slate-200 bg-white p-5">
          <h2 className="text-sm font-semibold text-slate-900">
            ODM Polimorfico &amp; Revisoes
          </h2>
          <p className="mt-1.5 text-xs leading-relaxed text-slate-600">
            Fichas tecnicas @TypeAlias, Attribute Pattern, migracao v1 -&gt; v2
            na leitura e snapshots imutaveis de orcamento com exportacao
            JSON/XML.
          </p>
        </div>
      </section>
    </div>
  );
}
