import Link from "next/link";

export default function PaginaInicial() {
  return (
    <div className="mx-auto max-w-4xl space-y-6">
      <header className="rounded-lg border border-slate-200 bg-white p-6 shadow-xs">
        <span className="inline-block rounded-full bg-sky-100 px-3 py-1 text-xs font-semibold text-sky-800">
          Fatia 1 — Infraestrutura e Clientes
        </span>
        <h1 className="mt-3 text-2xl font-bold text-slate-900">
          Bem-vindo ao OrdemSync
        </h1>
        <p className="mt-2 text-sm leading-relaxed text-slate-600">
          Sistema de gestao e sincronizacao de ordens de servico para
          assistencia tecnica, integrando operacao desktop offline-first em
          SQLite, API REST sobre MongoDB e mensageria assincrona via Redis
          Pub/Sub.
        </p>

        <div className="mt-5 flex flex-wrap gap-3">
          <Link
            href="/clientes"
            className="rounded-md bg-sky-700 px-4 py-2 text-sm font-semibold text-white transition-colors hover:bg-sky-800"
          >
            Acessar Cadastro de Clientes
          </Link>
        </div>
      </header>

      <section className="grid grid-cols-1 gap-4 sm:grid-cols-3">
        <div className="rounded-lg border border-slate-200 bg-white p-5">
          <h2 className="text-sm font-semibold text-slate-900">
            Desktop Offline-First
          </h2>
          <p className="mt-1.5 text-xs leading-relaxed text-slate-600">
            Aplicacao JavaFX gravando em SQLite com registro automatico na fila
            transacional EventoOutbox.
          </p>
        </div>
        <div className="rounded-lg border border-slate-200 bg-white p-5">
          <h2 className="text-sm font-semibold text-slate-900">
            API REST + MongoDB ODM
          </h2>
          <p className="mt-1.5 text-xs leading-relaxed text-slate-600">
            Servicos REST em Spring Boot 4.2 com negociacao JSON/XML, validacao
            Jakarta e contrato OpenAPI 3.
          </p>
        </div>
        <div className="rounded-lg border border-slate-200 bg-white p-5">
          <h2 className="text-sm font-semibold text-slate-900">
            Sincronizacao Redis Pub/Sub
          </h2>
          <p className="mt-1.5 text-xs leading-relaxed text-slate-600">
            Integrador com modelo canonico, mapeamento de chaves SQL/Mongo e
            verificacao SHA-256 anti-loop.
          </p>
        </div>
      </section>
    </div>
  );
}
