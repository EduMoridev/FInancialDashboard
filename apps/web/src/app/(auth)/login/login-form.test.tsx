import { cleanup, fireEvent, render, screen, waitFor } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { LoginForm } from "./login-form";

const replace = vi.hoisted(() => vi.fn());
vi.mock("next/navigation", () => ({ useRouter: () => ({ replace }) }));

// Mock da API, instalado antes dos imports porque o openapi-fetch guarda o fetch ao criar o cliente.
const fetchMock = vi.hoisted(() => {
  const mock = vi.fn<typeof fetch>();
  vi.stubGlobal("fetch", mock);
  return mock;
});

function answerLogin(response: () => Response) {
  fetchMock.mockImplementation(async (input) => {
    if (input === "/api/v1/auth/csrf") {
      document.cookie = "XSRF-TOKEN=token-ficticio";
      return new Response(null, { status: 204 });
    }
    return response();
  });
}

function submit() {
  render(<LoginForm />);
  fireEvent.change(screen.getByLabelText("E-mail"), { target: { value: "dono@exemplo.test" } });
  fireEvent.change(screen.getByLabelText("Senha"), { target: { value: "senha-ficticia" } });
  fireEvent.click(screen.getByRole("button", { name: "Entrar" }));
}

describe("LoginForm", () => {
  afterEach(() => {
    cleanup();
    vi.resetAllMocks();
    document.cookie = "XSRF-TOKEN=; max-age=0";
  });

  it("obtém o token CSRF, envia as credenciais e abre a página inicial", async () => {
    answerLogin(() => new Response(null, { status: 204 }));
    submit();

    await waitFor(() => expect(replace).toHaveBeenCalledWith("/"));
    const request = fetchMock.mock.calls.at(-1)?.[0] as Request;
    expect(request.headers.get("X-XSRF-TOKEN")).toBe("token-ficticio");
    expect(await request.json()).toEqual({ email: "dono@exemplo.test", password: "senha-ficticia" });
  });

  it.each([
    [401, {}, "E-mail ou senha inválidos."],
    [429, { "Retry-After": "840" }, "Muitas tentativas. Tente novamente em 14 min."],
    [500, {}, "Servidor indisponível."],
  ])("explica o erro %i e permite tentar de novo", async (status, headers, message) => {
    answerLogin(() => new Response("{}", { status, headers: { "Content-Type": "application/json", ...headers } }));
    submit();

    expect((await screen.findByRole("alert")).textContent).toContain(message);
    expect(screen.getByRole<HTMLButtonElement>("button", { name: "Entrar" }).disabled).toBe(false);
    expect(replace).not.toHaveBeenCalled();
  });

  it("explica a falta de conexão", async () => {
    fetchMock.mockRejectedValue(new TypeError("offline"));
    submit();

    expect((await screen.findByRole("alert")).textContent).toContain("Sem conexão");
  });
});
