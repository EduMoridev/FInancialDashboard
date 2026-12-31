import { render, screen } from "@testing-library/react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import HomePage from "./page";

vi.mock("next/headers", () => ({ headers: async () => new Headers({ cookie: "session=ficticia" }) }));
vi.mock("next/navigation", () => ({
  redirect: (path: string) => {
    throw new Error(`redirect:${path}`);
  },
}));

// Mock da API: nenhum backend real é chamado.
const fetchMock = vi.fn<typeof fetch>();

describe("HomePage", () => {
  beforeEach(() => vi.stubGlobal("fetch", fetchMock));
  afterEach(() => vi.unstubAllGlobals());

  it("mostra quem está conectado, repassando o cookie da sessão", async () => {
    fetchMock.mockResolvedValue(Response.json({ id: "1", email: "dono@exemplo.test" }));
    render(await HomePage());

    screen.getByText("dono@exemplo.test");
    screen.getByRole("button", { name: "Sair" });
    expect((fetchMock.mock.calls[0]?.[0] as Request).headers.get("cookie")).toBe("session=ficticia");
  });

  it("leva ao login quando não há sessão", async () => {
    fetchMock.mockResolvedValue(Response.json({}, { status: 401 }));
    await expect(HomePage()).rejects.toThrow("redirect:/login");
  });

  it("não trata falha do servidor como falta de sessão", async () => {
    fetchMock.mockResolvedValue(Response.json({}, { status: 503 }));
    await expect(HomePage()).rejects.toThrow("HTTP 503");
  });
});
