import { cleanup, fireEvent, render, screen } from "@testing-library/react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { AccountForm } from "./account-form";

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
const problem = (status: number, body: object) =>
  new Response(JSON.stringify(body), { status, headers: { "Content-Type": "application/problem+json" } });

describe("AccountForm", () => {
  beforeEach(() => {
    document.cookie = "XSRF-TOKEN=token-ficticio";
    render(<AccountForm today="2026-12-31" />);
  });

  afterEach(() => {
    cleanup();
    vi.resetAllMocks();
  });

  function submit(name = "Conta de teste") {
    fireEvent.change(screen.getByLabelText("Nome"), { target: { value: name } });
    fireEvent.change(screen.getByLabelText(/Saldo inicial/), { target: { value: "-150.10" } });
    fireEvent.click(screen.getByText("Criar conta"));
  }

  it("envia o valor como texto e troca a chave depois do sucesso", async () => {
    fetchMock.mockImplementation(async () => new Response("{}", { status: 201 }));
    submit();

    await screen.findByText("Conta criada.");
    expect(await sent(0).json()).toEqual({
      name: "Conta de teste",
      type: "CHECKING",
      currency: "BRL",
      openingBalance: "-150.10",
      openingDate: "2026-12-31",
    });
    expect(refresh).toHaveBeenCalledOnce();

    submit("Outra conta");
    await screen.findByText("Conta criada.");
    expect(keyOf(0)).toBeTruthy();
    expect(keyOf(1)).not.toBe(keyOf(0));
  });

  it("repete a mesma chave e mantém os campos quando a resposta se perde", async () => {
    fetchMock.mockRejectedValueOnce(new TypeError("rede")).mockResolvedValueOnce(new Response("{}", { status: 201 }));
    submit();
    await screen.findByText(/Sem conexão/);

    fireEvent.click(screen.getByText("Criar conta"));
    await screen.findByText("Conta criada.");

    expect(keyOf(1)).toBe(keyOf(0));
    expect((await sent(1).json()).name).toBe("Conta de teste");
  });

  it("avisa que o envio anterior foi salvo quando a chave já tem outro conteúdo", async () => {
    fetchMock.mockResolvedValue(problem(409, { code: "IDEMPOTENCY_KEY_REUSED" }));
    submit();

    await screen.findByText(/já tinha sido salvo/);
    expect(refresh).toHaveBeenCalledOnce();
  });

  it("mostra a regra recusada sem perder o que foi digitado", async () => {
    fetchMock.mockResolvedValue(problem(422, { detail: "A data de abertura deve estar entre 1900 e hoje." }));
    submit();

    expect((await screen.findByRole("alert")).textContent).toBe("A data de abertura deve estar entre 1900 e hoje.");
    expect(screen.getByLabelText<HTMLInputElement>("Nome").value).toBe("Conta de teste");
    expect(refresh).not.toHaveBeenCalled();
  });
});
