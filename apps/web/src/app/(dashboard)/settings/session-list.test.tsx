import { cleanup, fireEvent, render, screen, waitFor } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { SessionList } from "./session-list";

const refresh = vi.hoisted(() => vi.fn());
vi.mock("next/navigation", () => ({ useRouter: () => ({ refresh }) }));

// Mock da API, instalado antes dos imports porque o openapi-fetch guarda o fetch ao criar o cliente.
const fetchMock = vi.hoisted(() => {
  const mock = vi.fn<typeof fetch>();
  vi.stubGlobal("fetch", mock);
  return mock;
});

const session = { createdAt: "2026-12-31T12:00:00Z", lastAccessedAt: "2026-12-31T15:30:00Z", userAgent: "Chrome Windows" };
const sessions = [
  { ...session, id: "atual", current: true },
  { ...session, id: "outra", current: false },
];
const calls = () => fetchMock.mock.calls.map(([request]) => `${(request as Request).method} ${new URL((request as Request).url).pathname}`);

describe("SessionList", () => {
  afterEach(() => {
    cleanup();
    vi.resetAllMocks();
  });

  function open() {
    document.cookie = "XSRF-TOKEN=token-ficticio";
    render(<SessionList email="dono@exemplo.test" sessions={sessions} />);
  }

  it("só permite encerrar as outras sessões e mostra o horário de Brasília", async () => {
    fetchMock.mockResolvedValue(new Response(null, { status: 204 }));
    open();
    expect(screen.getAllByText(/12:30/)).toHaveLength(2);

    fireEvent.click(screen.getByRole("button", { name: "Encerrar" }));

    await waitFor(() => expect(refresh).toHaveBeenCalled());
    expect(calls()).toEqual(["DELETE /api/v1/auth/sessions/outra"]);
  });

  it("pede a senha quando o login não é recente e então encerra", async () => {
    fetchMock
      .mockResolvedValueOnce(Response.json({ code: "REAUTHENTICATION_REQUIRED" }, { status: 403 }))
      .mockResolvedValue(new Response(null, { status: 204 }));
    open();
    fireEvent.click(screen.getByRole("button", { name: "Encerrar" }));

    fireEvent.change(await screen.findByLabelText("Confirme sua senha para encerrar"), { target: { value: "senha-ficticia" } });
    fireEvent.click(screen.getByRole("button", { name: "Confirmar" }));

    await waitFor(() => expect(refresh).toHaveBeenCalled());
    expect(calls()).toEqual([
      "DELETE /api/v1/auth/sessions/outra",
      "POST /api/v1/auth/login",
      "DELETE /api/v1/auth/sessions/outra",
    ]);
  });

  it("avisa quando não consegue encerrar", async () => {
    fetchMock.mockResolvedValue(Response.json({}, { status: 500 }));
    open();
    fireEvent.click(screen.getByRole("button", { name: "Encerrar" }));

    expect((await screen.findByRole("alert")).textContent).toContain("Servidor indisponível");
    expect(refresh).not.toHaveBeenCalled();
  });
});
