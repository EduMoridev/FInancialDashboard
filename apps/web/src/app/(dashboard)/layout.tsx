import Link from "next/link";
import type { ReactNode } from "react";
import { linkClass, panelClass } from "@/components/ui/classes";
import { load, serverApi } from "@/lib/api/server";
import { IdleLock } from "./idle-lock";
import { LogoutButton } from "./logout-button";

export default async function DashboardLayout({ children }: { children: ReactNode }) {
  const api = await serverApi();
  const [user, settings] = await Promise.all([load(api.GET("/api/v1/auth/me")), load(api.GET("/api/v1/settings"))]);

  return (
    <>
      <IdleLock minutes={settings.idleMinutes} />
      <div className="mx-auto flex w-full max-w-4xl flex-col gap-3 p-3 sm:gap-4 sm:p-7">
        <header className={`${panelClass} flex flex-wrap items-center justify-between gap-x-6 sm:py-3`}>
          <Link href="/" className="inline-flex min-h-11 items-center font-display font-semibold">
            Financial Dashboard
          </Link>
          <div className="flex flex-wrap items-center gap-x-4 text-sm">
            <span className="text-muted">{user.email}</span>
            <nav aria-label="Principal" className="flex flex-wrap gap-x-4">
              <Link href="/transactions" className={linkClass}>
                Transações
              </Link>
              <Link href="/accounts" className={linkClass}>
                Contas
              </Link>
              <Link href="/categories" className={linkClass}>
                Categorias
              </Link>
              <Link href="/settings" className={linkClass}>
                Configurações
              </Link>
            </nav>
            <LogoutButton />
          </div>
        </header>
        <main className={panelClass}>{children}</main>
      </div>
    </>
  );
}
