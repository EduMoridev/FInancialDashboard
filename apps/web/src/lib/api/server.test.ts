import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { load, serverApi } from "./server";

vi.mock("next/headers", () => ({ headers: async () => new Headers({ cookie: "session=ficticia" }) }));
vi.mock("next/navigation", () => ({
  redirect: (path: string) => {
    throw new Error(`redirect:${path}`);
  },
}));

// Mock da API: nenhum backend real é chamado.
const fetchMock = vi.fn<typeof fetch>();
const loadUser = async () => load((await serverApi()).GET("/api/v1/auth/me"));

describe("load", () => {
  beforeEach(() => vi.stubGlobal("fetch", fetchMock));
  afterEach(() => vi.unstubAllGlobals());

  it("repassa o cookie da sessão e devolve os dados", async () => {
    fetchMock.mockResolvedValue(Response.json({ id: "1", email: "dono@exemplo.test" }));

    expect((await loadUser()).email).toBe("dono@exemplo.test");
    expect((fetchMock.mock.calls[0]?.[0] as Request).headers.get("cookie")).toBe("session=ficticia");
  });

  it("leva ao login quando não há sessão", async () => {
    fetchMock.mockResolvedValue(Response.json({}, { status: 401 }));
    await expect(loadUser()).rejects.toThrow("redirect:/login");
  });

  it("não trata falha do servidor como falta de sessão", async () => {
    fetchMock.mockResolvedValue(Response.json({}, { status: 503 }));
    await expect(loadUser()).rejects.toThrow("HTTP 503");
  });
});
