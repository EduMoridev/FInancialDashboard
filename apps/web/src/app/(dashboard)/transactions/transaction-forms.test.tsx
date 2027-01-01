import { cleanup, fireEvent, render, screen } from "@testing-library/react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import type { Category } from "../categories/category-types";
import { EditForm } from "./[id]/edit-form";
import { TransactionForm } from "./transaction-form";
import type { Account, Transaction } from "./transaction-labels";

vi.mock("next/navigation", () => ({ useRouter: () => ({ refresh: vi.fn() }) }));

// Mock da API, instalado antes dos imports porque o openapi-fetch guarda o fetch ao criar o cliente.
const fetchMock = vi.hoisted(() => {
  const mock = vi.fn<typeof fetch>();
  vi.stubGlobal("fetch", mock);
  return mock;
});

const sent = (call: number) => fetchMock.mock.calls[call]![0] as Request;
const keyOf = (call: number) => sent(call).headers.get("Idempotency-Key");
const change = (label: string | RegExp, value: string) =>
  fireEvent.change(screen.getByLabelText(label), { target: { value } });
const options = (label: string) =>
  [...(screen.getByLabelText(label) as HTMLSelectElement).options].map((option) => option.text);

const category = (id: string, name: string, more: Partial<Category> = {}): Category => ({
  id,
  name,
  type: "EXPENSE",
  version: 0,
  archived: false,
  ...more,
});
const categories = [
  category("market", "Mercado", { parentId: "food" }),
  category("food", "Alimentação"),
  category("old", "Antiga", { archived: true }),
  category("salary", "Salário", { type: "INCOME" }),
];
const account: Account = {
  id: "a1",
  name: "Conta fictícia",
  type: "CHECKING",
  balance: { value: "0.00", currency: "BRL" },
  openingBalance: { value: "0.00", currency: "BRL" },
  openingDate: "2026-01-01",
  version: 0,
  archived: false,
  lastAdjustmentDate: "2026-12-20",
};
const transaction: Transaction = {
  id: "t1",
  type: "EXPENSE",
  title: "Aluguel",
  amount: { value: "1000.00", currency: "BRL" },
  paidAmount: { value: "0.00", currency: "BRL" },
  remainingAmount: { value: "1000.00", currency: "BRL" },
  transactionDate: "2026-12-03",
  categoryId: "old",
  paymentStatus: "PENDING",
  scheduleStatus: "OPEN",
  version: 3,
};

beforeEach(() => {
  document.cookie = "XSRF-TOKEN=token-ficticio";
});

afterEach(() => {
  cleanup();
  vi.resetAllMocks();
});

describe("TransactionForm", () => {
  beforeEach(() => {
    render(<TransactionForm today="2027-01-01" categories={categories} accounts={[account]} />);
  });

  function submit() {
    change("Título", "Salário de janeiro");
    change("Valor (R$)", "5000.10");
    fireEvent.click(screen.getByText("Criar transação"));
  }

  it("envia o valor como texto, omite o que ficou vazio e limpa tudo depois do sucesso", async () => {
    fetchMock.mockImplementation(async () => new Response("{}", { status: 201 }));
    change("Tipo", "INCOME");
    change("Categoria", "salary");
    submit();

    await screen.findByText("Transação criada.");
    expect(await sent(0).json()).toEqual({
      type: "INCOME",
      title: "Salário de janeiro",
      amount: { value: "5000.10", currency: "BRL" },
      transactionDate: "2027-01-01",
      categoryId: "salary",
    });
    expect((screen.getByLabelText("Título") as HTMLInputElement).value).toBe("");
    expect((screen.getByLabelText("Tipo") as HTMLSelectElement).value).toBe("EXPENSE");

    submit();
    await screen.findByText("Transação criada.");
    expect(keyOf(0)).toBeTruthy();
    expect(keyOf(1)).not.toBe(keyOf(0));
  });

  it("repete a mesma chave e mantém os campos quando a resposta se perde", async () => {
    fetchMock.mockRejectedValueOnce(new TypeError("rede")).mockResolvedValueOnce(new Response("{}", { status: 201 }));
    submit();
    await screen.findByText(/Sem conexão/);
    expect((screen.getByLabelText("Título") as HTMLInputElement).value).toBe("Salário de janeiro");

    fireEvent.click(screen.getByText("Criar transação"));
    await screen.findByText("Transação criada.");
    expect(keyOf(1)).toBe(keyOf(0));
  });

  it("registra o que já foi pago, na data da transação, e avisa de um ajuste posterior", async () => {
    fetchMock.mockImplementation(async () => new Response("{}", { status: 201 }));
    change("Data", "2026-12-15");
    fireEvent.click(screen.getByLabelText("Já foi paga"));
    expect(screen.queryByText(/foi ajustado em/)).toBeNull();
    change("Conta que pagou", "a1");
    expect(screen.getByText(/o saldo de Conta fictícia foi ajustado em 20\/12\/2026/)).toBeTruthy();
    submit();

    await screen.findByText("Transação criada.");
    expect((await sent(0).json()).payment).toEqual({ accountId: "a1", paymentDate: "2026-12-15" });
    expect((screen.getByLabelText("Já foi paga") as HTMLInputElement).checked).toBe(false);
  });

  it("mostra só as categorias ativas do tipo escolhido", () => {
    expect(options("Categoria")).toEqual(["Sem categoria", "Alimentação", "Alimentação › Mercado"]);
    change("Categoria", "food");
    change("Tipo", "INCOME");
    expect(options("Categoria")).toEqual(["Sem categoria", "Salário"]);
    expect((screen.getByLabelText("Categoria") as HTMLSelectElement).value).toBe("");
  });
});

describe("EditForm", () => {
  it("mantém a categoria arquivada que já estava escolhida e envia a versão", async () => {
    fetchMock.mockImplementation(async () => Response.json({}));
    const form = (version: number) => (
      <EditForm transaction={{ ...transaction, version }} categories={categories} accounts={[]} />
    );
    const { rerender } = render(form(3));
    expect(options("Categoria")).toContain("Antiga (arquivada)");

    change("Título", "Aluguel de dezembro");
    fireEvent.click(screen.getByText("Salvar"));
    await screen.findByText("Transação atualizada.");
    expect(await sent(0).json()).toEqual({
      type: "EXPENSE",
      title: "Aluguel de dezembro",
      amount: { value: "1000.00", currency: "BRL" },
      transactionDate: "2026-12-03",
      categoryId: "old",
      version: 3,
    });

    // A página atualizada traz a versão nova e os campos dela.
    rerender(form(4));
    expect((screen.getByLabelText("Título") as HTMLInputElement).value).toBe("Aluguel");
    fireEvent.click(screen.getByText("Salvar"));
    await vi.waitFor(() => expect(fetchMock).toHaveBeenCalledTimes(2));
    expect((await sent(1).json()).version).toBe(4);
  });

  it("avisa que o pagamento único acompanha o valor", () => {
    const payment = { id: "p1", accountId: "a1", amount: transaction.amount, paymentDate: "2026-12-10", reversed: false };
    render(<EditForm transaction={transaction} paidAtOnce={payment} categories={categories} accounts={[account]} />);
    expect(screen.getByText(/pagamento de 10\/12\/2026 é corrigido junto/)).toBeTruthy();
    expect(screen.getByText(/foi ajustado em 20\/12\/2026/)).toBeTruthy();
  });
});
