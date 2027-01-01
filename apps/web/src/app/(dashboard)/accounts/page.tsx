import type { Metadata } from "next";
import Link from "next/link";
import type { components } from "@/lib/api/schema";
import { load, serverApi } from "@/lib/api/server";
import { formatDate, today } from "@/lib/format";
import { AccountForm } from "./account-form";
import { accountTypes } from "./account-types";
import { Balance } from "./balance";

export const metadata: Metadata = { title: "Contas · Financial Dashboard" };

export default async function AccountsPage() {
  const api = await serverApi();
  const accounts = await load(api.GET("/api/v1/accounts"));
  const active = accounts.filter((account) => !account.archived);
  const archived = accounts.filter((account) => account.archived);

  return (
    <>
      <h1 className="text-2xl font-semibold tracking-tight">Contas</h1>
      <AccountForm today={today()} />
      {active.length === 0 ? (
        <p className="mt-8 text-muted">
          {accounts.length === 0 ? "Nenhuma conta cadastrada ainda." : "Nenhuma conta ativa."}
        </p>
      ) : (
        <AccountList label="Suas contas" accounts={active} />
      )}
      {archived.length > 0 && (
        <section aria-labelledby="archived-title" className="mt-10">
          <h2 id="archived-title" className="text-lg font-semibold">
            Arquivadas
          </h2>
          <AccountList label="Contas arquivadas" accounts={archived} />
        </section>
      )}
    </>
  );
}

function AccountList({ label, accounts }: { label: string; accounts: components["schemas"]["AccountResponse"][] }) {
  return (
    <ul aria-label={label} className="mt-8 divide-y divide-border border-y border-border">
      {accounts.map((account) => (
        <li
          key={account.id}
          className="relative flex flex-wrap items-center justify-between gap-x-6 gap-y-1 py-4 hover:bg-surface-2"
        >
          <div className="min-w-0">
            {/* O link cobre a linha inteira, para o toque. */}
            <Link
              href={`/accounts/${account.id}`}
              className="font-medium wrap-anywhere underline decoration-control underline-offset-4 after:absolute after:inset-0 focus-visible:outline-none focus-visible:after:outline-2 focus-visible:after:outline-accent"
            >
              {account.name}
            </Link>
            <p className="text-sm text-muted">
              {accountTypes[account.type]} · saldo inicial em {formatDate(account.openingDate)}
            </p>
          </div>
          <div className="ml-auto text-right">
            <Balance money={account.balance} className="text-lg" />
          </div>
        </li>
      ))}
    </ul>
  );
}
