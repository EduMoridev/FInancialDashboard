import type { Metadata } from "next";
import Link from "next/link";
import { linkClass } from "@/components/ui/classes";
import { load, serverApi } from "@/lib/api/server";
import { formatDate, formatMoney, today } from "@/lib/format";
import { categoryTypes } from "../categories/category-types";
import { TransactionForm } from "./transaction-form";
import { categoryLabel, describeStatus } from "./transaction-labels";

export const metadata: Metadata = { title: "Transações · Financial Dashboard" };

export default async function TransactionsPage({ searchParams }: { searchParams: Promise<{ page?: string }> }) {
  const page = Math.max(1, Number((await searchParams).page) || 1);
  const api = await serverApi();
  const [{ items, totalElements, totalPages }, categories, accounts] = await Promise.all([
    load(api.GET("/api/v1/transactions", { params: { query: { page: page - 1 } } })),
    load(api.GET("/api/v1/categories")),
    load(api.GET("/api/v1/accounts")),
  ]);

  return (
    <>
      <h1 className="text-2xl font-semibold tracking-tight">Transações</h1>
      <TransactionForm today={today()} categories={categories} accounts={accounts} />
      {items.length === 0 ? (
        <p className="mt-8 text-muted">
          {totalElements === 0 ? (
            "Nenhuma transação cadastrada ainda."
          ) : (
            <Link href="/transactions" className={linkClass}>
              Nada nesta página. Ver a primeira
            </Link>
          )}
        </p>
      ) : (
        <ul aria-label="Suas transações" className="mt-8 divide-y divide-border border-y border-border">
          {items.map((transaction) => {
            const { id, title, type, amount, transactionDate, dueDate, categoryId, scheduleStatus } = transaction;
            return (
              <li
                key={id}
                className="relative flex flex-wrap items-center justify-between gap-x-6 gap-y-1 py-4 hover:bg-surface-2"
              >
                <div className="min-w-0">
                  {/* O link cobre a linha inteira, para o toque. */}
                  <Link
                    href={`/transactions/${id}`}
                    className="font-medium wrap-anywhere underline decoration-control underline-offset-4 after:absolute after:inset-0 focus-visible:outline-none focus-visible:after:outline-2 focus-visible:after:outline-accent"
                  >
                    {title}
                  </Link>
                  <p className="text-sm wrap-anywhere text-muted">
                    {[
                      categoryTypes[type],
                      formatDate(transactionDate),
                      dueDate && `vence em ${formatDate(dueDate)}`,
                      categoryLabel(categories, categoryId) ?? "Sem categoria",
                    ]
                      .filter(Boolean)
                      .join(" · ")}
                  </p>
                </div>
                <div className="ml-auto text-right">
                  <p className="font-display text-lg font-semibold tabular-nums wrap-anywhere">{formatMoney(amount)}</p>
                  <p className={`text-sm ${scheduleStatus === "OVERDUE" ? "text-danger" : "text-muted"}`}>
                    {describeStatus(transaction)}
                  </p>
                </div>
              </li>
            );
          })}
        </ul>
      )}
      {totalPages > 1 && (
        <nav aria-label="Páginas" className="mt-4 flex flex-wrap items-center gap-x-6 text-sm">
          {page > 1 && (
            <Link href={`/transactions?page=${Math.min(page - 1, totalPages)}`} className={linkClass}>
              Mais novas
            </Link>
          )}
          <span className="text-muted">
            Página {page} de {totalPages}
          </span>
          {page < totalPages && (
            <Link href={`/transactions?page=${page + 1}`} className={linkClass}>
              Mais antigas
            </Link>
          )}
        </nav>
      )}
    </>
  );
}
