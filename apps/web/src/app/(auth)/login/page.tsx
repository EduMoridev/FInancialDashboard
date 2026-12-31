import type { Metadata } from "next";
import { LoginForm } from "./login-form";

export const metadata: Metadata = { title: "Entrar · Financial Dashboard" };

// Sem cache (DESIGN_SYSTEM.md); como página estática, sairia com um ano de validade.
export const dynamic = "force-dynamic";

// Tela neutra: identidade visual pendente (P-01).
export default function LoginPage() {
  return (
    <main className="mx-auto flex min-h-dvh w-full max-w-sm flex-col justify-center gap-6 p-6">
      <h1 className="text-2xl font-semibold tracking-tight">Entrar</h1>
      <LoginForm />
    </main>
  );
}
