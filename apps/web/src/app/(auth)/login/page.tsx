import type { Metadata } from "next";
import { Suspense } from "react";
import { secondaryButtonClass } from "@/components/ui/classes";
import { serverApi } from "@/lib/api/server";
import { LoginForm } from "./login-form";

export const metadata: Metadata = { title: "Entrar · Financial Dashboard" };

// Sem cache (DESIGN_SYSTEM.md); como página estática, sairia com um ano de validade.
export const dynamic = "force-dynamic";

// Tela neutra: identidade visual pendente (P-01).
export default async function LoginPage({ searchParams }: { searchParams: Promise<{ google?: string }> }) {
  const { google } = await searchParams;

  return (
    <main className="mx-auto flex min-h-dvh w-full max-w-sm flex-col justify-center gap-6 p-6">
      <h1 className="text-2xl font-semibold tracking-tight">Entrar</h1>
      {google === "failed" && (
        <p role="alert" className="text-sm text-red-700">
          Não foi possível entrar com o Google. Na primeira vez, entre com a senha e vincule a conta em Configurações.
        </p>
      )}
      <LoginForm />
      {/* À parte: se a API estiver iniciando, o formulário aparece sem esperar por ela. */}
      <Suspense>
        <GoogleButton />
      </Suspense>
    </main>
  );
}

async function GoogleButton() {
  const api = await serverApi();
  const status = await api.GET("/api/v1/auth/google").catch(() => undefined);
  // Link comum: o endereço é da API e precisa de navegação completa.
  return status?.data?.enabled ? (
    <a href="/oauth2/authorization/google" className={`${secondaryButtonClass} text-center`}>
      Entrar com Google
    </a>
  ) : null;
}
