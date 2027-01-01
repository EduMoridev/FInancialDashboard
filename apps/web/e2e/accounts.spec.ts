import AxeBuilder from "@axe-core/playwright";
import { expect, test, type Page } from "@playwright/test";
import { login, sql } from "./fixtures";

// O ledger não pode ser limpo: os testes rodam nesta ordem sobre o mesmo banco, que começa vazio.
test.beforeEach(async ({ page }) => {
  sql("DELETE FROM spring_session; DELETE FROM login_attempts; DELETE FROM user_settings; DELETE FROM auth_identities");
  await login(page);
  await expect(page.getByRole("heading", { name: "Início" })).toBeVisible();
  await page.goto("/accounts");
});

const accounts = (page: Page) => page.getByRole("list", { name: "Suas contas" }).getByRole("listitem");

async function open(page: Page, name: string, type: string, balance: string) {
  await page.getByText("Nova conta", { exact: true }).click();
  await page.getByLabel("Nome").fill(name);
  await page.getByLabel("Tipo").selectOption(type);
  await page.getByLabel("Saldo inicial (R$)").fill(balance);
  await page.getByRole("button", { name: "Criar conta" }).click();
  await expect(page.getByText("Conta criada.")).toBeVisible();
}

test("abre contas e mostra o saldo de cada uma", async ({ page }) => {
  await expect(page.getByText("Nenhuma conta cadastrada ainda.")).toBeVisible();

  await open(page, "Reserva fictícia", "Poupança", "5000.00");
  await expect(accounts(page)).toHaveCount(1);
  await expect(accounts(page)).toContainText("R$ 5.000,00");
  await expect(page.getByText("Saldo negativo")).toBeHidden();

  await page.reload();
  await open(page, "Cheque especial fictício", "Conta corrente", "-150.10");
  await expect(accounts(page)).toHaveCount(2);
  const negative = accounts(page).filter({ hasText: "Cheque especial fictício" });
  await expect(negative).toContainText("-R$ 150,10");
  await expect(negative).toContainText("Saldo negativo");
});

test("repetir depois de perder a resposta não abre outra conta", async ({ page }) => {
  // A API grava a conta, mas o navegador não recebe a resposta.
  await page.route("**/api/v1/accounts", async (route) => {
    await route.fetch();
    await route.abort();
  }, { times: 1 });
  await page.getByText("Nova conta", { exact: true }).click();
  await page.getByLabel("Nome").fill("Conta repetida");
  await page.getByLabel("Saldo inicial (R$)").fill("10");
  await page.getByRole("button", { name: "Criar conta" }).click();
  await expect(page.getByText("Sem conexão.")).toBeVisible();

  await page.getByRole("button", { name: "Criar conta" }).click();
  await expect(page.getByText("Conta criada.")).toBeVisible();
  await expect(accounts(page).filter({ hasText: "Conta repetida" })).toHaveCount(1);
});

test("a tela é acessível e cabe em 360 px", async ({ page }) => {
  await page.setViewportSize({ width: 360, height: 740 });
  await open(page, "Investimento fictício com um nome bem comprido para a tela", "Investimento", "9999999999999999.99");
  await expect(accounts(page).filter({ hasText: "R$ 9.999.999.999.999.999,99" })).toBeVisible();

  expect((await new AxeBuilder({ page }).analyze()).violations).toEqual([]);
  expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(360);
});
