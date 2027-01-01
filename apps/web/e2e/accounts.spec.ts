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

test("ajusta, edita e arquiva uma conta", async ({ page }) => {
  await open(page, "Conta a encerrar", "Conta corrente", "100.00");
  await page.getByRole("link", { name: "Conta a encerrar" }).click();
  await expect(page.getByText("Só é possível arquivar uma conta com saldo zero.")).toBeVisible();

  // A API grava o ajuste, mas o navegador não recebe a resposta.
  await page.route("**/adjustments", async (route) => {
    await route.fetch();
    await route.abort();
  }, { times: 1 });
  await page.getByLabel("Saldo real (R$)").fill("0");
  await page.getByLabel("Motivo").fill("Conta encerrada no banco");
  await page.getByRole("button", { name: "Ajustar saldo" }).click();
  await expect(page.getByText("Sem conexão.")).toBeVisible();
  await page.getByRole("button", { name: "Ajustar saldo" }).click();
  await expect(page.getByText("Saldo ajustado.")).toBeVisible();
  await expect(page.getByText("R$ 0,00", { exact: true })).toBeVisible();

  await page.getByLabel("Nome").fill("Conta encerrada");
  await page.getByRole("button", { name: "Salvar" }).click();
  await expect(page.getByRole("heading", { name: "Conta encerrada" })).toBeVisible();

  await page.getByText("Arquivar…").click();
  await page.getByRole("button", { name: "Arquivar definitivamente" }).click();
  await expect(page.getByText("Conta arquivada. O histórico continua guardado")).toBeVisible();
  await expect(page.getByRole("button", { name: "Ajustar saldo" })).toBeHidden();

  await page.getByRole("link", { name: "Voltar para Contas" }).click();
  await expect(page.getByRole("list", { name: "Contas arquivadas" })).toContainText("Conta encerrada");
  await expect(accounts(page).filter({ hasText: "Conta encerrada" })).toHaveCount(0);
});

test("salvar em uma aba antiga não apaga a mudança da outra", async ({ page, context }) => {
  await open(page, "Conta em duas abas", "Poupança", "10");
  await page.getByRole("link", { name: "Conta em duas abas" }).click();
  await expect(page.getByLabel("Nome")).toHaveValue("Conta em duas abas");
  const other = await context.newPage();
  await other.goto(page.url());
  await other.getByLabel("Nome").fill("Nome da segunda aba");
  await other.getByRole("button", { name: "Salvar" }).click();
  await expect(other.getByText("Conta atualizada.")).toBeVisible();

  await page.getByLabel("Nome").fill("Nome da primeira aba");
  await page.getByRole("button", { name: "Salvar" }).click();
  await expect(page.getByText("Recarregue antes de salvar.")).toBeVisible();
  await page.reload();
  await expect(page.getByLabel("Nome")).toHaveValue("Nome da segunda aba");
});

test("a tela da conta é acessível e cabe em 360 px", async ({ page }) => {
  await page.setViewportSize({ width: 360, height: 740 });
  await page.getByRole("link", { name: "Investimento fictício com um nome bem comprido" }).click();
  await expect(page.getByText("R$ 9.999.999.999.999.999,99", { exact: true })).toBeVisible();

  expect((await new AxeBuilder({ page }).analyze()).violations).toEqual([]);
  expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(360);
  for (const control of await page.locator("main button, main summary, main input, main select").all()) {
    expect((await control.boundingBox())!.height).toBeGreaterThanOrEqual(44);
  }

  await page.goto("/accounts/endereco-invalido");
  await expect(page.getByRole("heading", { name: "Página não encontrada" })).toBeVisible();
});
