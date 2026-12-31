import { headers } from "next/headers";
import { redirect } from "next/navigation";
import createClient from "openapi-fetch";
import { backendUrl } from "@/config/backend";
import type { paths } from "@/lib/api/schema";
import { LogoutButton } from "./logout-button";

// Layout neutro: identidade visual pendente (P-01).
export default async function HomePage() {
  const cookie = (await headers()).get("cookie") ?? "";
  const { data: user, response } = await createClient<paths>({ baseUrl: backendUrl }).GET("/api/v1/auth/me", {
    headers: { cookie },
    cache: "no-store",
  });
  if (response.status === 401) {
    redirect("/login");
  }
  if (!user) {
    throw new Error(`Falha ao carregar a sessão: HTTP ${response.status}`);
  }

  return (
    <>
      <header className="flex flex-wrap items-center justify-between gap-3 border-b border-neutral-200 px-6 py-4">
        <span className="font-semibold">Financial Dashboard</span>
        <div className="flex items-center gap-4 text-sm">
          <span>{user.email}</span>
          <LogoutButton />
        </div>
      </header>
      <main className="mx-auto w-full max-w-3xl p-6">
        <h1 className="text-2xl font-semibold tracking-tight">Início</h1>
        <p className="mt-2 text-neutral-600">Nenhum módulo financeiro disponível ainda.</p>
      </main>
    </>
  );
}
