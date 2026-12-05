"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";

interface ItemMenu {
  rotulo: string;
  href: string;
  habilitado: boolean;
  etiqueta?: string;
}

const ITENS_MENU: ItemMenu[] = [
  { rotulo: "Inicio", href: "/", habilitado: true },
  { rotulo: "Painel Kanban", href: "/painel", habilitado: true },
  { rotulo: "Acompanhar OS", href: "/acompanhar", habilitado: true },
  { rotulo: "Sincronizacao", href: "/sincronizacao", habilitado: true },
  { rotulo: "Catalogo", href: "/catalogo", habilitado: true },
  { rotulo: "Clientes", href: "/clientes", habilitado: true },
  { rotulo: "Ativos", href: "/ativos", habilitado: true },
  { rotulo: "Templates", href: "/templates", habilitado: true },
];

export function BarraLateral() {
  const caminhoAtual = usePathname();

  return (
    <aside className="w-full bg-slate-900 text-slate-100 md:w-64 md:min-h-screen md:flex md:flex-col md:justify-between shrink-0">
      <div className="p-5">
        <div className="border-b border-slate-800 pb-4">
          <Link href="/" className="block">
            <span className="text-xl font-bold tracking-tight text-white">
              OrdemSync
            </span>
            <p className="mt-0.5 text-xs text-slate-400">
              Portal de Gestao de Ordens de Servico
            </p>
          </Link>
        </div>

        <nav
          aria-label="Navegacao principal"
          className="mt-5 flex flex-row gap-2 overflow-x-auto md:flex-col"
        >
          {ITENS_MENU.map((item) => {
            const ativo =
              item.href === "/"
                ? caminhoAtual === "/"
                : caminhoAtual.startsWith(item.href);

            if (!item.habilitado) {
              return (
                <div
                  key={item.href}
                  className="flex items-center justify-between rounded-md px-3 py-2 text-sm text-slate-500 whitespace-nowrap"
                >
                  <span>{item.rotulo}</span>
                  {item.etiqueta && (
                    <span className="ml-2 rounded bg-slate-800 px-1.5 py-0.5 text-[10px] uppercase tracking-wider text-slate-400">
                      {item.etiqueta}
                    </span>
                  )}
                </div>
              );
            }

            return (
              <Link
                key={item.href}
                href={item.href}
                className={`rounded-md px-3 py-2 text-sm font-medium transition-colors whitespace-nowrap ${
                  ativo
                    ? "bg-sky-700 text-white"
                    : "text-slate-300 hover:bg-slate-800 hover:text-white"
                }`}
              >
                {item.rotulo}
              </Link>
            );
          })}
        </nav>
      </div>

      <div className="hidden border-t border-slate-800 p-4 md:block">
        <div className="rounded-md bg-slate-800/80 px-3 py-2.5 text-xs text-slate-300">
          <p className="font-semibold text-slate-100">
            Integracao MongoDB + Redis
          </p>
          <p className="mt-0.5 font-mono text-[11px] text-sky-400">
            API REST v1
          </p>
        </div>
      </div>
    </aside>
  );
}
