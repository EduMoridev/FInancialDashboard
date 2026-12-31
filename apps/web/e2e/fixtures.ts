import { execFileSync } from "node:child_process";
import type { Page } from "@playwright/test";

// Conta fictícia, criada pela API no banco descartável.
export const owner = { email: "dono@exemplo.test", password: "senha-ficticia-e2e" };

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
