import type { Metadata } from "next";
import Link from "next/link";
import { linkClass } from "@/components/ui/classes";
import { load, serverApi } from "@/lib/api/server";
import { formatDate, formatMoney } from "@/lib/format";
import { categoryTypes } from "../../categories/category-types";
import { categoryLabel, paymentMethods, statusLabels } from "../transaction-labels";
import { CancelTransaction } from "./cancel-transaction";
import { EditForm } from "./edit-form";

export const metadata: Metadata = { title: "Transação · Financial Dashboard" };

export default async function TransactionPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  const api = await serverApi();
  const [{ transaction }, categories, accounts] = await Promise.all([
    load(api.GET("/api/v1/transactions/{id}", { params: { path: { id } } })),
    load(api.GET("/api/v1/categories")),
    load(api.GET("/api/v1/accounts")),
  ]);
  const { type, scheduleStatus, paymentMethod } = transaction;
  const details = [
    ["Data", formatDate(transaction.transactionDate)],
    ["Vencimento", transaction.dueDate && formatDate(transaction.dueDate)],
    ["Categoria", categoryLabel(categories, transaction.categoryId) ?? "Sem categoria"],
    ["Conta sugerida", accounts.find((account) => account.id === transaction.defaultAccountId)?.name],
    [type === "INCOME" ? "De quem" : "Para quem", transaction.counterparty],
    ["Forma de pagamento", paymentMethod && paymentMethods[paymentMethod]],
    ["Descrição", transaction.description],
  ].filter(([, value]) => value);

  return (
    <>
      <Link href="/transactions" className={linkClass}>
        Voltar para Transações
      </Link>
      <h1 className="mt-2 text-2xl font-semibold tracking-tight wrap-anywhere">{transaction.title}</h1>
      <div className="mt-6">
        <p className="text-sm text-muted">{categoryTypes[type]}</p>
        <p className="font-display text-3xl font-semibold tabular-nums wrap-anywhere">
          {formatMoney(transaction.amount)}
        </p>
        <p className={`text-sm ${scheduleStatus === "OVERDUE" ? "text-danger" : "text-muted"}`}>
          {statusLabels[scheduleStatus]}
        </p>
      </div>
      <dl className="mt-6 grid gap-4 sm:grid-cols-2">
        {details.map(([label, value]) => (
          <div key={label} className="min-w-0">
            <dt className="text-sm text-muted">{label}</dt>
            <dd className="wrap-anywhere whitespace-pre-line">{value}</dd>
          </div>
        ))}
      </dl>
      {transaction.paymentStatus === "CANCELLED" ? (
        <p className="mt-8">Transação cancelada. Ela continua na lista, mas não aceita mudanças.</p>
      ) : (
        <>
          <section aria-labelledby="edit-title" className="mt-10">
            <h2 id="edit-title" className="text-lg font-semibold">
              Editar transação
            </h2>
            <EditForm transaction={transaction} categories={categories} accounts={accounts} />
          </section>
          <section aria-labelledby="cancel-title" className="mt-10">
            <h2 id="cancel-title" className="text-lg font-semibold">
              Cancelar transação
            </h2>
            <CancelTransaction id={id} />
          </section>
        </>
      )}
    </>
  );
}
