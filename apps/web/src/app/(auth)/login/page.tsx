import type { Metadata } from "next";
import Link from "next/link";
import { Suspense } from "react";
import { secondaryButtonClass } from "@/components/ui/classes";
import { serverApi } from "@/lib/api/server";
import { AuthPage } from "../auth-page";
import { LoginForm } from "./login-form";

export const metadata: Metadata = { title: "Entrar · Financial Dashboard" };

// Sem cache (DESIGN_SYSTEM.md); como página estática, sairia com um ano de validade.
export const dynamic = "force-dynamic";

type Params = { google?: string; password?: string };

export default async function LoginPage({ searchParams }: { searchParams: Promise<Params> }) {
  const { google, password } = await searchParams;

  return (
    <AuthPage title="Entrar">
      {google === "failed" && (
        <p role="alert" className="text-sm text-red-700">
          Não foi possível entrar com o Google. Na primeira vez, entre com a senha e vincule a conta em Configurações.
        </p>
      )}
      {password === "changed" && (
        <p role="status" className="text-sm">
          Senha alterada. Entre com a nova senha.
        </p>
      )}
      <LoginForm />
      {/* À parte: se a API estiver iniciando, o formulário aparece sem esperar por ela. */}
      <Suspense>
        <OtherOptions />
      </Suspense>
    </AuthPage>
  );
}

async function OtherOptions() {
  const api = await serverApi();
  const [google, recovery] = await Promise.all([
    api.GET("/api/v1/auth/google").catch(() => undefined),
    api.GET("/api/v1/auth/forgot-password").catch(() => undefined),
  ]);
  return (
    <>
      {/* Link comum: o endereço é da API e precisa de navegação completa. */}
      {google?.data?.enabled && (
        <a href="/oauth2/authorization/google" className={`${secondaryButtonClass} text-center`}>
          Entrar com Google
        </a>
      )}
      {recovery?.data?.enabled && (
        <Link href="/forgot-password" className="text-center text-sm underline underline-offset-4">
          Esqueci minha senha
        </Link>
      )}
    </>
  );
}
