import type { Metadata } from "next";
import Link from "next/link";
import { linkClass } from "@/components/ui/classes";
import { load, serverApi } from "@/lib/api/server";
import { formatDate, formatMoney, today } from "@/lib/format";
import { categoryTypes } from "../../categories/category-types";
import { categoryLabel, describeStatus, paymentMethods } from "../transaction-labels";
import { CancelTransaction } from "./cancel-transaction";
import { EditForm } from "./edit-form";
import { PayForm } from "./pay-form";
import { PaymentItem } from "./payment-item";

export const metadata: Metadata = { title: "Transação · Financial Dashboard" };

export default async function TransactionPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  const api = await serverApi();
  const [{ transaction, payments }, categories, accounts] = await Promise.all([
    load(api.GET("/api/v1/transactions/{id}", { params: { path: { id } } })),
    load(api.GET("/api/v1/categories")),
    load(api.GET("/api/v1/accounts")),
  ]);
  const { type, scheduleStatus, paymentMethod } = transaction;
  const cancelled = transaction.paymentStatus === "CANCELLED";
  const active = payments.filter((payment) => !payment.reversed);
  const paidAtOnce = transaction.paymentStatus === "SETTLED" && active.length === 1 ? active[0] : undefined;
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
          {describeStatus(transaction)}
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
      {(!cancelled || payments.length > 0) && (
        <section aria-labelledby="payments-title" className="mt-10">
          <h2 id="payments-title" className="text-lg font-semibold">
            {type === "INCOME" ? "Recebimentos" : "Pagamentos"}
          </h2>
          {payments.length > 0 && (
            <ul aria-labelledby="payments-title" className="mt-3 divide-y divide-border border-y border-border">
              {payments.map((payment) => (
                <PaymentItem
                  key={payment.id}
                  payment={payment}
                  transaction={transaction}
                  accounts={accounts}
                  today={today()}
                />
              ))}
            </ul>
          )}
          {!cancelled && <PayForm transaction={transaction} accounts={accounts} today={today()} />}
        </section>
      )}
      {cancelled ? (
        <p className="mt-8">Transação cancelada. Ela continua na lista, mas não aceita mudanças.</p>
      ) : (
        <>
          <section aria-labelledby="edit-title" className="mt-10">
            <h2 id="edit-title" className="text-lg font-semibold">
              Editar transação
            </h2>
            <EditForm
              transaction={transaction}
              paidAtOnce={paidAtOnce}
              categories={categories}
              accounts={accounts}
            />
          </section>
          <section aria-labelledby="cancel-title" className="mt-10">
            <h2 id="cancel-title" className="text-lg font-semibold">
              Cancelar transação
            </h2>
            {active.length === 0 ? (
              <CancelTransaction id={id} />
            ) : (
              <p className="mt-1 text-sm text-muted">
                Para cancelar, antes estorne {type === "INCOME" ? "os recebimentos" : "os pagamentos"}.
              </p>
            )}
          </section>
        </>
      )}
    </>
  );
}
