import { execFileSync } from "node:child_process";
import type { Page } from "@playwright/test";

// Conta fictícia, criada pela API no banco descartável.
export const owner = { email: "dono@exemplo.test", password: "senha-ficticia-e2e" };

// Outro site (127.0.0.1, não localhost), para o retorno do login passar pelas regras de cookie entre sites.
export const fakeGoogle = "http://127.0.0.1:9100";

export async function lastEmail(): Promise<string> {
  return (await (await fetch(`${fakeGoogle}/last-email`)).json()).text;
}

export function sql(statement: string) {
  execFileSync("docker", [
    ...["compose", "-f", "e2e/compose.yml", "exec", "-T", "postgres"],
    ...["psql", "-U", "finance_dev", "-d", "finance", "-v", "ON_ERROR_STOP=1", "-c", statement],
  ]);
}

export async function login(page: Page, password = owner.password) {
  await page.goto("/login");
  await page.getByLabel("E-mail").fill(owner.email);
  await page.getByLabel("Senha").fill(password);
  await page.getByRole("button", { name: "Entrar" }).click();
}
