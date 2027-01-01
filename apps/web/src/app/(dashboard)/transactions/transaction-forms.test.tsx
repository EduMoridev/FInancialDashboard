import { cleanup, fireEvent, render, screen } from "@testing-library/react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import type { Category } from "../categories/category-types";
import { EditForm } from "./[id]/edit-form";
import { TransactionForm } from "./transaction-form";
import type { Transaction } from "./transaction-labels";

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
    render(<TransactionForm today="2027-01-01" categories={categories} accounts={[]} />);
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
    fetchMock.mockImplementation(async () => Response.json({ ...transaction, version: 4 }));
    render(<EditForm transaction={transaction} categories={categories} accounts={[]} />);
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

    fireEvent.click(screen.getByText("Salvar"));
    await vi.waitFor(() => expect(fetchMock).toHaveBeenCalledTimes(2));
    expect((await sent(1).json()).version).toBe(4);
  });
});
