import { cleanup, fireEvent, render, screen, waitFor } from "@testing-library/react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { GoogleAccount } from "./google-account";

const login = vi.hoisted(() => vi.fn());
vi.mock("@/lib/api/login", () => ({ login }));

const location = { href: "" };

function submit() {
  fireEvent.change(screen.getByLabelText("Sua senha"), { target: { value: "senha-ficticia" } });
  fireEvent.click(screen.getByRole("button", { name: "Vincular conta Google" }));
}

describe("GoogleAccount", () => {
  beforeEach(() => {
    location.href = "";
    vi.stubGlobal("location", location);
  });
  afterEach(() => {
    cleanup();
    vi.unstubAllGlobals();
    vi.resetAllMocks();
  });

  it("confirma a senha antes de ir ao Google", async () => {
    login.mockResolvedValue(undefined);
    render(<GoogleAccount email="dono@exemplo.test" linked={false} failed={false} />);
    submit();

    await waitFor(() => expect(location.href).toBe("/oauth2/authorization/google"));
    expect(login).toHaveBeenCalledWith("dono@exemplo.test", "senha-ficticia");
  });

  it("não vai ao Google com a senha errada", async () => {
    login.mockResolvedValue("E-mail ou senha inválidos.");
    render(<GoogleAccount email="dono@exemplo.test" linked={false} failed={false} />);
    submit();

    expect((await screen.findByRole("alert")).textContent).toBe("E-mail ou senha inválidos.");
    expect(location.href).toBe("");
  });

  it("explica por que o vínculo foi recusado", () => {
    render(<GoogleAccount email="dono@exemplo.test" linked={false} failed />);
    expect(screen.getByRole("alert").textContent).toContain("Use a conta Google de dono@exemplo.test");
  });
});
