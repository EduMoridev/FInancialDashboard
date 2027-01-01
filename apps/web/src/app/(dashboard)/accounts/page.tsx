import type { Metadata } from "next";
import { load, serverApi } from "@/lib/api/server";
import { formatDate, formatMoney, today } from "@/lib/format";
import { AccountForm } from "./account-form";
import { accountTypes } from "./account-types";

export const metadata: Metadata = { title: "Contas · Financial Dashboard" };

export default async function AccountsPage() {
  const api = await serverApi();
  const accounts = await load(api.GET("/api/v1/accounts"));

  return (
    <>
      <h1 className="text-2xl font-semibold tracking-tight">Contas</h1>
      <AccountForm today={today()} />
      {accounts.length === 0 ? (
        <p className="mt-8 text-neutral-600">Nenhuma conta cadastrada ainda.</p>
      ) : (
        <ul aria-label="Suas contas" className="mt-8 divide-y divide-neutral-200 border-y border-neutral-200">
          {accounts.map((account) => {
            const negative = account.balance.value.startsWith("-");
            return (
              <li key={account.id} className="flex flex-wrap items-center justify-between gap-x-6 gap-y-1 py-4">
                <div className="min-w-0">
                  <p className="font-medium wrap-anywhere">{account.name}</p>
                  <p className="text-sm text-neutral-600">
                    {accountTypes[account.type]} · saldo inicial em {formatDate(account.openingDate)}
                  </p>
                </div>
                <div className="ml-auto text-right">
                  <p className={`text-lg font-semibold tabular-nums ${negative ? "text-red-700" : ""}`}>
                    {formatMoney(account.balance)}
                  </p>
                  {negative && <p className="text-sm text-red-700">Saldo negativo</p>}
                </div>
              </li>
            );
          })}
        </ul>
      )}
    </>
  );
}
