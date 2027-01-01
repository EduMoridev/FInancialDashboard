import AxeBuilder from "@axe-core/playwright";
import { expect, test, type Page } from "@playwright/test";
import { login, owner, sql } from "./fixtures";

test.beforeEach(async ({ page }) => {
  sql("DELETE FROM spring_session; DELETE FROM login_attempts; DELETE FROM user_settings");
  sql("DELETE FROM payments; DELETE FROM transactions; DELETE FROM categories");
  await login(page);
  await expect(page.getByRole("heading", { name: "Início" })).toBeVisible();
});

/** O ledger não pode ser limpo, então cada cenário abre a própria conta. */
async function openAccount(page: Page, name: string, balance: string) {
  await page.goto("/accounts");
  await page.getByText("Nova conta", { exact: true }).click();
  await page.getByLabel("Nome").fill(name);
  await page.getByLabel("Saldo inicial (R$)").fill(balance);
  await page.getByLabel("Data desse saldo").fill("2026-01-01");
  await page.getByRole("button", { name: "Criar conta" }).click();
  await expect(page.getByText("Conta criada.")).toBeVisible();
}

async function expectBalance(page: Page, name: string, balance: string) {
  await page.goto("/accounts");
  const account = page.getByRole("list", { name: "Suas contas" }).getByRole("listitem").filter({ hasText: name });
  await expect(account).toContainText(balance);
}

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

test("paga em partes, corrige e estorna, e o saldo acompanha", async ({ page }) => {
  await openAccount(page, "Conta dos pagamentos", "1000");
  await openAccount(page, "Segunda conta", "500");
  await create(page, "Curso fictício", "300");
  await page.getByRole("link", { name: "Curso fictício" }).click();

  const pay = page.locator("form").filter({ hasText: "Registrar pagamento" });
  await page.getByText("Pagar", { exact: true }).click();
  await pay.getByLabel("Conta").selectOption("Conta dos pagamentos");
  await pay.getByLabel("Valor pago (R$)").fill("100");
  await pay.getByLabel("Pago em").fill("2026-12-10");
  await pay.getByRole("button").click();
  await expect(page.getByText("Pagamento registrado.")).toBeVisible();
  await expect(page.getByText("Pendente · faltam R$ 200,00")).toBeVisible();

  await expect(pay.getByLabel("Valor pago (R$)")).toHaveValue("200.00");
  await pay.getByLabel("Conta").selectOption("Segunda conta");
  await pay.getByRole("button").click();
  await expect(page.getByText("Nada falta pagar.")).toBeVisible();
  const payments = page.getByRole("list", { name: "Pagamentos" }).getByRole("listitem");
  await expect(payments).toHaveCount(2);
  await expect(page.getByText("Para cancelar, antes estorne os pagamentos.")).toBeVisible();

  // Sem recarregar: editar logo depois de pagar não acusa mudança de outra aba.
  await page.getByText("Editar…").click();
  await page.getByLabel("Valor (R$)").fill("310");
  await page.getByRole("button", { name: "Salvar", exact: true }).click();
  await expect(page.getByText("Transação atualizada.")).toBeVisible();
  await expect(page.getByText("Pendente · faltam R$ 10,00")).toBeVisible();

  // Com o ponto, para não achar o nome nas listas de contas dos formulários.
  const first = payments.filter({ hasText: "· Conta dos pagamentos" });
  await first.getByText("Corrigir…").click();
  await first.getByLabel("Valor pago (R$)").fill("80");
  await first.getByRole("button", { name: "Salvar correção" }).click();
  await expect(first.getByText("Pagamento corrigido.")).toBeVisible();
  await expect(first).toContainText("R$ 80,00");
  await expect(first).toContainText("10/12/2026");

  const second = payments.filter({ hasText: "· Segunda conta" });
  await second.getByText("Estornar…").click();
  await expect(second.getByText(/R\$\s200,00 voltam para Segunda conta/)).toBeVisible();
  await second.getByRole("button", { name: "Estornar pagamento" }).click();
  await expect(page.getByText("Pagamento estornado.")).toBeVisible();
  await expect(page.getByText("Pendente · faltam R$ 230,00")).toBeVisible();

  await expectBalance(page, "Conta dos pagamentos", "R$ 920,00");
  await expectBalance(page, "Segunda conta", "R$ 500,00");
});

test("registra o que já foi recebido e corrige o valor junto com o recebimento", async ({ page }) => {
  await openAccount(page, "Conta do salário", "100");
  await create(page, "Salário fictício", "5000", async () => {
    await page.getByLabel("Tipo").selectOption("Receita");
    await page.getByLabel("Data", { exact: true }).fill("2026-12-05");
    await page.getByLabel("Já foi recebida").check();
    await page.getByLabel("Conta que recebeu").selectOption("Conta do salário");
    await expect(page.getByLabel("Recebida em")).toHaveValue("2026-12-05");
  });
  await expect(list(page)).toContainText("Recebida");
  await expectBalance(page, "Conta do salário", "R$ 5.100,00");

  await page.goto("/transactions");
  await page.getByRole("link", { name: "Salário fictício" }).click();
  await page.getByText("Editar…").click();
  await expect(page.getByText(/recebimento de 05\/12\/2026 é corrigido junto/)).toBeVisible();
  await page.getByLabel("Valor (R$)").fill("4800");
  await page.getByRole("button", { name: "Salvar", exact: true }).click();
  await expect(page.getByText("Transação atualizada.")).toBeVisible();
  await expect(page.getByRole("list", { name: "Recebimentos" })).toContainText("R$ 4.800,00");
  await expectBalance(page, "Conta do salário", "R$ 4.900,00");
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
  const account = "Conta fictícia de nome bem comprido e outrapalavramuitolongasemnenhumespacoparaquebrar";
  await openAccount(page, account, "0");
  await create(page, title, "999999999999.99");

  async function check() {
    expect((await new AxeBuilder({ page }).analyze()).violations).toEqual([]);
    expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(360);
    const controls = "button, summary, main input:not([type=checkbox]), main label:has([type=checkbox]), main select, main textarea, header a";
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
  await page.getByText("Pagar", { exact: true }).click();
  const pay = page.locator("form").filter({ hasText: "Registrar pagamento" });
  await pay.getByLabel("Conta").selectOption(account);
  await pay.getByRole("button").click();
  await expect(page.getByText("Nada falta pagar.")).toBeVisible();
  await page.getByText("Corrigir…").click();
  await page.getByText("Estornar…").click();
  await check();
});
