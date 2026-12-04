import Link from "next/link";

export default function PaginaInicial() {
  return (
    <div className="mx-auto max-w-4xl space-y-6">
      <header className="rounded-lg border border-slate-200 bg-white p-6 shadow-xs">
        <span className="inline-block rounded-full bg-sky-100 px-3 py-1 text-xs font-semibold text-sky-800">
          Fatia 3 — Ordens de Servico, Laudo 1:1, Schema v2 e Painel Kanban
        </span>
        <h1 className="mt-3 text-2xl font-bold text-slate-900">
          Bem-vindo ao OrdemSync
        </h1>
        <p className="mt-2 text-sm leading-relaxed text-slate-600">
          Sistema de gestao e sincronizacao de ordens de servico para
          assistencia tecnica, integrando operacao desktop offline-first em
          SQLite com gravacao atomica na fila Outbox, API REST sobre MongoDB com
          Extended References, polimorfismo de fichas tecnicas, migracao
          automatica de schema (v1 para v2) e quadro Kanban interativo.
        </p>

        <div className="mt-5 flex flex-wrap gap-3">
          <Link
            href="/painel"
            className="rounded-md bg-sky-700 px-4 py-2 text-sm font-semibold text-white transition-colors hover:bg-sky-800"
          >
            Abrir Painel Kanban
          </Link>
          <Link
            href="/clientes"
            className="rounded-md border border-slate-300 bg-white px-4 py-2 text-sm font-semibold text-slate-800 transition-colors hover:bg-slate-100"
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
            OS & Laudo 1:1 Offline-First
          </h2>
          <p className="mt-1.5 text-xs leading-relaxed text-slate-600">
            Protocolo unico OS-2026-NNNN, maquina de estados estrita e gravacao
            atomica em SQLite + EventoOutbox no aplicativo desktop JavaFX.
          </p>
        </div>
        <div className="rounded-lg border border-slate-200 bg-white p-5">
          <h2 className="text-sm font-semibold text-slate-900">
            ODM Polimorfico & Migrador v1-&gt;v2
          </h2>
          <p className="mt-1.5 text-xs leading-relaxed text-slate-600">
            Extended References, fichas tecnicas @TypeAlias, laudo embutido,
            linhaDoTempo[] e MigradorSchemaOS convertendo documentos v1 na
            leitura.
          </p>
        </div>
        <div className="rounded-lg border border-slate-200 bg-white p-5">
          <h2 className="text-sm font-semibold text-slate-900">
            Outbox Poller & Kanban Web
          </h2>
          <p className="mt-1.5 text-xs leading-relaxed text-slate-600">
            MonitorOutboxService com retries, sincronizacao ORM-&gt;ODM no canal
            ordemsync:os:orm-para-odm e quadro Kanban com ficha dinamica.
          </p>
        </div>
      </section>
    </div>
  );
}
