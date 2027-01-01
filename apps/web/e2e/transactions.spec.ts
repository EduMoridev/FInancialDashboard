import AxeBuilder from "@axe-core/playwright";
import { expect, test, type Page } from "@playwright/test";
import { login, owner, sql } from "./fixtures";

test.beforeEach(async ({ page }) => {
  sql("DELETE FROM spring_session; DELETE FROM login_attempts; DELETE FROM user_settings");
  sql("DELETE FROM transactions; DELETE FROM categories");
  await login(page);
  await expect(page.getByRole("heading", { name: "Início" })).toBeVisible();
});

const list = (page: Page) => page.getByRole("list", { name: "Suas transações" }).getByRole("listitem");

async function create(page: Page, title: string, amount: string, more: (form: Page) => Promise<unknown> = async () => {}) {
  await page.goto("/transactions");
  await page.getByText("Nova transação", { exact: true }).click();
  await page.getByLabel("Título").fill(title);
  await page.getByLabel("Valor (R$)").fill(amount);
  await more(page);
  await page.getByRole("button", { name: "Criar transação" }).click();
  await expect(page.getByText("Transação criada.")).toBeVisible();
}

test("registra, edita e cancela sem mudar o saldo", async ({ page }) => {
  sql(`INSERT INTO categories (id, user_id, name, type)
       SELECT gen_random_uuid(), id, 'Moradia', 'EXPENSE' FROM users WHERE email = '${owner.email}'`);
  const entries = sql("SELECT count(*) FROM journal_entries");
  await page.goto("/transactions");
  await expect(page.getByText("Nenhuma transação cadastrada ainda.")).toBeVisible();

  await create(page, "Aluguel fictício", "1234.5", async () => {
    await page.getByLabel("Data", { exact: true }).fill("2026-12-03");
    await page.getByLabel("Vencimento (opcional)").fill("2026-12-10");
    await page.getByLabel("Categoria").selectOption("Moradia");
    await page.getByLabel("Forma de pagamento").selectOption("Boleto");
  });
  await expect(list(page)).toHaveCount(1);
  await expect(list(page)).toContainText("Despesa · 03/12/2026 · vence em 10/12/2026 · Moradia");
  await expect(list(page)).toContainText("R$ 1.234,50");
  await expect(list(page)).toContainText("Atrasada");

  await page.getByRole("link", { name: "Aluguel fictício" }).click();
  await expect(page.getByRole("definition").filter({ hasText: "Boleto" })).toBeVisible();
  await page.getByText("Editar…").click();
  await page.getByLabel("Valor (R$)").fill("1300");
  await page.getByLabel("Vencimento (opcional)").fill("");
  await page.getByRole("button", { name: "Salvar" }).click();
  await expect(page.getByText("Transação atualizada.")).toBeVisible();
  await expect(page.getByText("R$ 1.300,00")).toBeVisible();
  await expect(page.getByText("Pendente")).toBeVisible();

  await page.getByText("Cancelar…").click();
  await page.getByRole("button", { name: "Cancelar definitivamente" }).click();
  await expect(page.getByText("Transação cancelada. Ela continua na lista")).toBeVisible();
  await expect(page.getByText("Editar…")).toBeHidden();
  await page.getByRole("link", { name: "Voltar para Transações" }).click();
  await expect(list(page)).toContainText("Cancelada");
  expect(sql("SELECT count(*) FROM journal_entries")).toBe(entries);
});

test("repetir depois de perder a resposta não cria outra transação", async ({ page }) => {
  await page.goto("/transactions");
  // O pedido chega à API, mas a resposta se perde.
  await page.route("**/api/v1/transactions", async (route) => {
    await route.fetch();
    await route.abort();
  }, { times: 1 });
  await page.getByText("Nova transação", { exact: true }).click();
  await page.getByLabel("Título").fill("Enviada duas vezes");
  await page.getByLabel("Valor (R$)").fill("10");
  await page.getByRole("button", { name: "Criar transação" }).click();
  await expect(page.getByText(/Sem conexão/)).toBeVisible();

  await page.getByRole("button", { name: "Criar transação" }).click();
  await expect(page.getByText("Transação criada.")).toBeVisible();
  await expect(list(page)).toHaveCount(1);
});

test("divide a lista em páginas", async ({ page }) => {
  sql(`INSERT INTO transactions (id, user_id, type, title, amount, currency_code, transaction_date)
       SELECT gen_random_uuid(), id, 'EXPENSE', 'Transação ' || n, n, 'BRL', DATE '2026-01-01' + n
       FROM users, generate_series(1, 26) n WHERE email = '${owner.email}'`);
  await page.goto("/transactions");
  await expect(list(page)).toHaveCount(25);
  await expect(list(page).first()).toContainText("Transação 26");

  await page.getByRole("link", { name: "Mais antigas" }).click();
  await expect(page.getByText("Página 2 de 2")).toBeVisible();
  await expect(list(page)).toHaveCount(1);
  await expect(list(page)).toContainText("R$ 1,00");

  await page.goto("/transactions?page=9");
  await page.getByRole("link", { name: "Nada nesta página. Ver a primeira" }).click();
  await expect(list(page)).toHaveCount(25);
});

test("as telas são acessíveis e cabem em 360 px", async ({ page }) => {
  await page.setViewportSize({ width: 360, height: 740 });
  const title = "Transação fictícia com um título bem comprido e umapalavramuitolongasemnenhumespacoparaquebrar";
  await create(page, title, "9999999999999999.99");

  async function check() {
    expect((await new AxeBuilder({ page }).analyze()).violations).toEqual([]);
    expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(360);
    const controls = "button, summary, main input, main select, main textarea, header a";
    for (const control of await page.locator(controls).all()) {
      if (await control.isVisible()) {
        expect((await control.boundingBox())!.height).toBeGreaterThanOrEqual(44);
      }
    }
  }
  await check();
  await page.getByRole("link", { name: title }).click();
  await page.getByText("Editar…").click();
  await page.getByText("Cancelar…").click();
  await check();
});
