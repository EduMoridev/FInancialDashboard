import { cleanup, fireEvent, render, screen, within } from "@testing-library/react";
import { afterEach, beforeEach, expect, it, vi } from "vitest";
import type { Account, Payment, Transaction } from "../transaction-labels";
import { describeStatus } from "../transaction-labels";
import { PayForm } from "./pay-form";
import { PaymentItem } from "./payment-item";

vi.mock("next/navigation", () => ({ useRouter: () => ({ refresh: vi.fn() }) }));

// Mock da API, instalado antes dos imports porque o openapi-fetch guarda o fetch ao criar o cliente.
const fetchMock = vi.hoisted(() => {
  const mock = vi.fn<typeof fetch>();
  vi.stubGlobal("fetch", mock);
  return mock;
});

const sent = (call: number) => fetchMock.mock.calls[call]![0] as Request;
const keyOf = (call: number) => sent(call).headers.get("Idempotency-Key");
const brl = (value: string) => ({ value, currency: "BRL" });
const value = (label: string) => (screen.getByLabelText(label) as HTMLInputElement).value;

const account = (id: string, more: Partial<Account> = {}): Account => ({
  id,
  name: `Conta ${id}`,
  type: "CHECKING",
  balance: brl("0.00"),
  openingBalance: brl("0.00"),
  openingDate: "2026-01-01",
  version: 0,
  archived: false,
  ...more,
});
const accounts = [account("a", { lastAdjustmentDate: "2026-12-20" }), account("b"), account("c", { archived: true })];
const transaction: Transaction = {
  id: "t1",
  type: "EXPENSE",
  title: "Aluguel",
  amount: brl("1000.00"),
  paidAmount: brl("400.00"),
  remainingAmount: brl("600.00"),
  transactionDate: "2026-12-03",
  defaultAccountId: "b",
  paymentStatus: "PARTIALLY_PAID",
  scheduleStatus: "OVERDUE",
  version: 1,
};
const payment: Payment = { id: "p1", accountId: "a", amount: brl("400.00"), paymentDate: "2026-12-10", reversed: false };

beforeEach(() => {
  document.cookie = "XSRF-TOKEN=token-ficticio";
  fetchMock.mockImplementation(async () => Response.json({}));
});

afterEach(() => {
  cleanup();
  vi.resetAllMocks();
});

it("diz quanto falta, e não confunde paga com cancelada", () => {
  expect(describeStatus(transaction)).toMatch(/^Atrasada · faltam R\$\s600,00$/);
  const closed = { ...transaction, scheduleStatus: "CLOSED" } as const;
  expect(describeStatus({ ...closed, paymentStatus: "SETTLED" })).toBe("Paga");
  expect(describeStatus({ ...closed, paymentStatus: "SETTLED", type: "INCOME" })).toBe("Recebida");
  expect(describeStatus({ ...closed, paymentStatus: "CANCELLED" })).toBe("Cancelada");
});

it("paga o que falta pela conta sugerida e recomeça com o novo restante", async () => {
  const form = (next: Partial<Transaction>) => (
    <PayForm transaction={{ ...transaction, ...next }} accounts={accounts} today="2027-01-01" />
  );
  const { rerender } = render(form({}));
  expect(value("Valor pago (R$)")).toBe("600.00");
  expect([...(screen.getByLabelText("Conta") as HTMLSelectElement).options].map((option) => option.text)).toEqual([
    "Escolha a conta",
    "Conta a",
    "Conta b",
  ]);

  fetchMock.mockRejectedValueOnce(new TypeError("rede"));
  fireEvent.change(screen.getByLabelText("Valor pago (R$)"), { target: { value: "250.5" } });
  fireEvent.click(screen.getByText("Registrar pagamento"));
  await screen.findByText(/Sem conexão/);
  fireEvent.click(screen.getByText("Registrar pagamento"));
  await screen.findByText("Pagamento registrado.");
  expect(await sent(1).json()).toEqual({ accountId: "b", amount: brl("250.5"), paymentDate: "2027-01-01" });
  expect(keyOf(1)).toBe(keyOf(0));

  rerender(form({ version: 2, remainingAmount: brl("349.50") }));
  expect(value("Valor pago (R$)")).toBe("349.50");
  fireEvent.click(screen.getByText("Registrar pagamento"));
  await vi.waitFor(() => expect(fetchMock).toHaveBeenCalledTimes(3));
  expect(keyOf(2)).not.toBe(keyOf(1));

  // O aviso de sucesso continua depois que nada mais falta.
  await screen.findByText("Pagamento registrado.");
  rerender(form({ version: 3, paymentStatus: "SETTLED" }));
  expect(screen.getByText("Nada falta pagar.")).toBeTruthy();
  expect(screen.getByText("Pagamento registrado.")).toBeTruthy();
});

it("corrige com a versão da transação e avisa do ajuste mesmo quando a data ou a conta muda", async () => {
  render(<PaymentItem payment={payment} transaction={transaction} accounts={accounts} today="2027-01-01" />);
  const form = within(screen.getByText("Salvar correção").closest("form")!);
  expect(form.getByText(/foi ajustado em 20\/12\/2026/)).toBeTruthy();
  fireEvent.change(form.getByLabelText("Pago em"), { target: { value: "2026-12-21" } });
  // O estorno continua na data e na conta antigas.
  expect(form.getAllByText(/Conta a foi ajustado em 20\/12\/2026/)).toHaveLength(1);
  fireEvent.change(form.getByLabelText("Conta"), { target: { value: "b" } });
  expect(form.getAllByText(/Conta a foi ajustado em 20\/12\/2026/)).toHaveLength(1);

  fireEvent.change(form.getByLabelText("Valor pago (R$)"), { target: { value: "80" } });
  fireEvent.click(form.getByText("Salvar correção"));
  await screen.findByText("Pagamento corrigido.");
  expect(sent(0).method).toBe("PATCH");
  expect(await sent(0).json()).toEqual({
    accountId: "b",
    amount: brl("80"),
    paymentDate: "2026-12-21",
    version: 1,
  });
});

it("estorna um recebimento dizendo de onde o dinheiro sai", async () => {
  const income = { ...transaction, type: "INCOME" } as const;
  render(<PaymentItem payment={payment} transaction={income} accounts={accounts} today="2027-01-01" />);
  expect(screen.getByText(/R\$\s400,00 saem de Conta a, na data de 10\/12\/2026/)).toBeTruthy();
  fireEvent.click(screen.getByText("Estornar recebimento"));
  await screen.findByText("Recebimento estornado.");
  expect(sent(0).url).toContain("/api/v1/payments/p1/reverse");
});

it("não oferece mudanças em pagamento estornado ou de conta arquivada", () => {
  const item = (next: Partial<Payment>) => (
    <PaymentItem payment={{ ...payment, ...next }} transaction={transaction} accounts={accounts} today="2027-01-01" />
  );
  const { rerender } = render(item({ reversed: true }));
  expect(screen.getByText(/Estornado/)).toBeTruthy();
  expect(screen.queryByText("Corrigir…")).toBeNull();
  rerender(item({ accountId: "c" }));
  expect(screen.getByText(/A conta foi arquivada/)).toBeTruthy();
  expect(screen.queryByText("Estornar…")).toBeNull();
});
