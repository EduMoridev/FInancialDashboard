import { cleanup, fireEvent, render, screen } from "@testing-library/react";
import { afterEach, beforeEach, expect, it, vi } from "vitest";
import { AdjustForm } from "./adjust-form";
import { EditForm } from "./edit-form";

const refresh = vi.hoisted(() => vi.fn());
vi.mock("next/navigation", () => ({ useRouter: () => ({ refresh }) }));

// Mock da API, instalado antes dos imports porque o openapi-fetch guarda o fetch ao criar o cliente.
const fetchMock = vi.hoisted(() => {
  const mock = vi.fn<typeof fetch>();
  vi.stubGlobal("fetch", mock);
  return mock;
});

const sent = (call: number) => fetchMock.mock.calls[call]![0] as Request;
const keyOf = (call: number) => sent(call).headers.get("Idempotency-Key");
const json = (status: number, body: object) =>
  new Response(JSON.stringify(body), { status, headers: { "Content-Type": "application/json" } });
const account = {
  id: "1",
  name: "Conta de teste",
  type: "CHECKING" as const,
  balance: { value: "0.00", currency: "BRL" },
  openingBalance: { value: "0.00", currency: "BRL" },
  openingDate: "2026-12-31",
  version: 3,
  archived: false,
};

beforeEach(() => {
  document.cookie = "XSRF-TOKEN=token-ficticio";
});

afterEach(() => {
  cleanup();
  vi.resetAllMocks();
});

it("o ajuste repete a chave quando a resposta se perde e a troca depois do sucesso", async () => {
  fetchMock.mockRejectedValueOnce(new TypeError("rede")).mockImplementation(async () => json(200, account));
  render(<AdjustForm id="1" />);
  const submit = () => {
    fireEvent.change(screen.getByLabelText("Saldo real (R$)"), { target: { value: "130.50" } });
    fireEvent.change(screen.getByLabelText("Motivo"), { target: { value: "Conferido com o extrato" } });
    fireEvent.click(screen.getByRole("button"));
  };

  submit();
  await screen.findByText(/Sem conexão/);
  fireEvent.click(screen.getByRole("button"));
  await screen.findByText("Saldo ajustado.");
  submit();
  await vi.waitFor(() => expect(refresh).toHaveBeenCalledTimes(2));

  expect(await sent(1).json()).toEqual({ balance: "130.50", reason: "Conferido com o extrato" });
  expect(keyOf(0)).toBeTruthy();
  expect(keyOf(1)).toBe(keyOf(0));
  expect(keyOf(2)).not.toBe(keyOf(0));
});

it("a edição usa a versão que acompanha os campos, e não a da página atualizada", async () => {
  fetchMock
    .mockResolvedValueOnce(json(409, { detail: "A conta mudou." }))
    .mockResolvedValueOnce(json(200, { ...account, version: 4 }))
    .mockResolvedValueOnce(json(200, { ...account, version: 5 }));
  const { rerender } = render(<EditForm account={account} />);
  const save = () => fireEvent.click(screen.getByText("Salvar"));

  save();
  expect((await screen.findByRole("alert")).textContent).toBe("A conta mudou.");
  rerender(<EditForm account={{ ...account, name: "Nome de outra aba", version: 9 }} />);
  save();
  await screen.findByText("Conta atualizada.");
  save();
  await vi.waitFor(() => expect(refresh).toHaveBeenCalledTimes(3));

  const versions = await Promise.all([0, 1, 2].map(async (call) => (await sent(call).json()).version));
  expect(versions).toEqual([3, 3, 4]);
});
