import type { Metadata } from "next";
import Link from "next/link";
import { linkClass } from "@/components/ui/classes";
import { load, serverApi } from "@/lib/api/server";
import { formatDate, formatMoney } from "@/lib/format";
import { accountTypes } from "../account-types";
import { Balance } from "../balance";
import { AdjustForm } from "./adjust-form";
import { ArchiveAccount } from "./archive-account";
import { EditForm } from "./edit-form";

export const metadata: Metadata = { title: "Conta · Financial Dashboard" };

export default async function AccountPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  const api = await serverApi();
  const account = await load(api.GET("/api/v1/accounts/{id}", { params: { path: { id } } }));

  return (
    <>
      <Link href="/accounts" className={linkClass}>
        Voltar para Contas
      </Link>
      <h1 className="mt-2 text-2xl font-semibold tracking-tight wrap-anywhere">{account.name}</h1>
      <p className="mt-1 text-sm text-muted">
        {accountTypes[account.type]} · saldo inicial de {formatMoney(account.openingBalance)} em{" "}
        {formatDate(account.openingDate)}
      </p>
      <div className="mt-6">
        <p className="text-sm text-muted">Saldo atual</p>
        <Balance money={account.balance} className="text-3xl" />
      </div>
      {account.archived ? (
        <p className="mt-8">Conta arquivada. O histórico continua guardado, mas ela não aceita mudanças.</p>
      ) : (
        <>
          <section aria-labelledby="adjust-title" className="mt-10">
            <h2 id="adjust-title" className="text-lg font-semibold">
              Ajustar saldo
            </h2>
            <AdjustForm id={id} />
          </section>
          <section aria-labelledby="edit-title" className="mt-10">
            <h2 id="edit-title" className="text-lg font-semibold">
              Editar conta
            </h2>
            <EditForm account={account} />
          </section>
          <section aria-labelledby="archive-title" className="mt-10">
            <h2 id="archive-title" className="text-lg font-semibold">
              Arquivar conta
            </h2>
            {account.balance.value === "0.00" ? (
              <ArchiveAccount id={id} />
            ) : (
              <p className="mt-1 text-sm text-muted">Só é possível arquivar uma conta com saldo zero.</p>
            )}
          </section>
        </>
      )}
    </>
  );
}
