import Link from "next/link";
import type { ReactNode } from "react";
import { load, serverApi } from "@/lib/api/server";
import { IdleLock } from "./idle-lock";
import { LogoutButton } from "./logout-button";

// Layout neutro: identidade visual pendente (P-01).
export default async function DashboardLayout({ children }: { children: ReactNode }) {
  const api = await serverApi();
  const [user, settings] = await Promise.all([load(api.GET("/api/v1/auth/me")), load(api.GET("/api/v1/settings"))]);

  return (
    <>
      <IdleLock minutes={settings.idleMinutes} />
      <header className="flex flex-wrap items-center justify-between gap-3 border-b border-neutral-200 px-6 py-4">
        <Link href="/" className="font-semibold">
          Financial Dashboard
        </Link>
        <div className="flex flex-wrap items-center gap-4 text-sm">
          <span>{user.email}</span>
          <Link href="/accounts" className="underline underline-offset-4">
            Contas
          </Link>
          <Link href="/settings" className="underline underline-offset-4">
            Configurações
          </Link>
          <LogoutButton />
        </div>
      </header>
      <main className="mx-auto w-full max-w-3xl p-6">{children}</main>
    </>
  );
}
