import type { Metadata } from "next";
import { Suspense } from "react";
import { Geist, Geist_Mono } from "next/font/google";
import { BarraLateral } from "@/components/BarraLateral";
import "./globals.css";

const geistSans = Geist({
  variable: "--font-geist-sans",
  subsets: ["latin"],
});

const geistMono = Geist_Mono({
  variable: "--font-geist-mono",
  subsets: ["latin"],
});

export const metadata: Metadata = {
  title: "OrdemSync — Gestao de Ordens de Servico",
  description:
    "Portal web para gestao de clientes, equipamentos e ordens de servico integrado ao OrdemSync.",
};

export default function RootLayout({ children }: LayoutProps<"/">) {
  return (
    <html
      lang="pt-BR"
      className={`${geistSans.variable} ${geistMono.variable} h-full antialiased`}
    >
      <body className="min-h-full bg-slate-50 font-sans text-slate-900">
        <div className="flex min-h-screen flex-col md:flex-row">
          <Suspense
            fallback={
              <aside className="w-full bg-slate-900 text-slate-100 md:w-64 md:min-h-screen shrink-0" />
            }
          >
            <BarraLateral />
          </Suspense>
          <main className="flex-1 p-5 sm:p-8">{children}</main>
        </div>
      </body>
    </html>
  );
}
