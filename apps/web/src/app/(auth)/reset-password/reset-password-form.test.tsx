import { cleanup, fireEvent, render, screen, waitFor } from "@testing-library/react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { ResetPasswordForm } from "./reset-password-form";

const replace = vi.hoisted(() => vi.fn());
vi.mock("next/navigation", () => ({ useRouter: () => ({ replace }) }));

// Mock da API, instalado antes dos imports porque o openapi-fetch guarda o fetch ao criar o cliente.
const fetchMock = vi.hoisted(() => {
  const mock = vi.fn<typeof fetch>();
  vi.stubGlobal("fetch", mock);
  return mock;
});

describe("ResetPasswordForm", () => {
  beforeEach(() => {
    document.cookie = "XSRF-TOKEN=token-ficticio";
    location.hash = "#token-do-link";
    render(<ResetPasswordForm />);
  });
  afterEach(() => {
    cleanup();
    vi.resetAllMocks();
  });

  function submit() {
    fireEvent.change(screen.getByLabelText(/Nova senha/), { target: { value: "nova-senha-ficticia" } });
    fireEvent.click(screen.getByRole("button", { name: "Salvar senha" }));
  }

  it("envia o token do link e volta ao login", async () => {
    fetchMock.mockResolvedValue(new Response(null, { status: 204 }));
    submit();

    await waitFor(() => expect(replace).toHaveBeenCalledWith("/login?password=changed"));
    const request = fetchMock.mock.calls[0]?.[0] as Request;
    expect(await request.json()).toEqual({ token: "token-do-link", password: "nova-senha-ficticia" });
  });

  it("oferece outro link quando este não vale mais", async () => {
    fetchMock.mockResolvedValue(Response.json({ code: "INVALID_RESET_TOKEN" }, { status: 400 }));
    submit();

    expect((await screen.findByRole("alert")).textContent).toContain("não vale mais");
    expect(screen.getByRole("link", { name: "Pedir outro link" }).getAttribute("href")).toBe("/forgot-password");
  });

  it("mantém o formulário quando o servidor falha", async () => {
    fetchMock.mockResolvedValue(Response.json({}, { status: 500 }));
    submit();

    expect((await screen.findByRole("alert")).textContent).toContain("Servidor indisponível");
    expect(screen.getByRole("button", { name: "Salvar senha" })).toBeTruthy();
  });
});
