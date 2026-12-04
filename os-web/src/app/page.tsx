import Link from "next/link";

export default function PaginaInicial() {
  return (
    <div className="mx-auto max-w-4xl space-y-6">
      <header className="rounded-lg border border-slate-200 bg-white p-6 shadow-xs">
        <span className="inline-block rounded-full bg-sky-100 px-3 py-1 text-xs font-semibold text-sky-800">
          Fatia 2 — Ativos 1:N, Polimorfismo ODM e Templates
        </span>
        <h1 className="mt-3 text-2xl font-bold text-slate-900">
          Bem-vindo ao OrdemSync
        </h1>
        <p className="mt-2 text-sm leading-relaxed text-slate-600">
          Sistema de gestao e sincronizacao de ordens de servico para
          assistencia tecnica, integrando operacao desktop offline-first em
          SQLite, API REST sobre MongoDB com fichas tecnicas polimorficas e
          mensageria assincrona via Redis Pub/Sub com bloqueio anti-loop
          SHA-256.
        </p>

        <div className="mt-5 flex flex-wrap gap-3">
          <Link
            href="/clientes"
            className="rounded-md bg-sky-700 px-4 py-2 text-sm font-semibold text-white transition-colors hover:bg-sky-800"
          >
            Cadastro de Clientes
          </Link>
          <Link
            href="/ativos"
            className="rounded-md border border-slate-300 bg-white px-4 py-2 text-sm font-semibold text-slate-800 transition-colors hover:bg-slate-100"
          >
            Gerenciar Ativos
          </Link>
          <Link
            href="/templates"
            className="rounded-md border border-slate-300 bg-white px-4 py-2 text-sm font-semibold text-slate-800 transition-colors hover:bg-slate-100"
          >
            Templates e Checklists
          </Link>
        </div>
      </header>

      <section className="grid grid-cols-1 gap-4 sm:grid-cols-3">
        <div className="rounded-lg border border-slate-200 bg-white p-5">
          <h2 className="text-sm font-semibold text-slate-900">
            Desktop Offline-First
          </h2>
          <p className="mt-1.5 text-xs leading-relaxed text-slate-600">
            Aplicacao JavaFX com cadastro de Clientes, Ativos 1:N e Tecnicos no
            SQLite e registro automatico na fila EventoOutbox.
          </p>
        </div>
        <div className="rounded-lg border border-slate-200 bg-white p-5">
          <h2 className="text-sm font-semibold text-slate-900">
            ODM Polimorfico + Templates
          </h2>
          <p className="mt-1.5 text-xs leading-relaxed text-slate-600">
            Fichas tecnicas com @TypeAlias (Eletronico, Veiculo, Predial e
            Attribute Pattern) e categorias customizadas em MongoDB.
          </p>
        </div>
        <div className="rounded-lg border border-slate-200 bg-white p-5">
          <h2 className="text-sm font-semibold text-slate-900">
            Sincronizacao Anti-Loop
          </h2>
          <p className="mt-1.5 text-xs leading-relaxed text-slate-600">
            Integrador Redis Pub/Sub com modelos canonicos, correlacao de IDs e
            AntiLoopHashService SHA-256 bloqueando ecos.
          </p>
        </div>
      </section>
    </div>
  );
}
