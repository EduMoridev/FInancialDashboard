import AxeBuilder from "@axe-core/playwright";
import { expect, test, type Page } from "@playwright/test";
import { login, sql } from "./fixtures";

test.beforeEach(async ({ page }) => {
  sql("DELETE FROM spring_session; DELETE FROM login_attempts; DELETE FROM user_settings; DELETE FROM categories");
  await login(page);
  await expect(page.getByRole("heading", { name: "Início" })).toBeVisible();
  await page.goto("/categories");
  await page.getByText("Nova categoria", { exact: true }).click();
});

const creation = (page: Page) => page.locator("form").filter({ hasText: "Criar categoria" });
const list = (page: Page, name: string) => page.getByRole("list", { name });
// O nome da principal também aparece nas subcategorias, para leitores de tela.
const row = (page: Page, name: string) => page.locator("summary", { hasText: new RegExp(`^${name}`) });

async function create(page: Page, name: string) {
  await creation(page).getByLabel("Nome", { exact: true }).fill(name);
  await creation(page).getByRole("button").click();
  await expect(page.getByText("Categoria criada.")).toBeVisible();
  await expect(creation(page).getByLabel("Nome", { exact: true })).toHaveValue("");
}

test("cria, move, renomeia e arquiva categorias", async ({ page }) => {
  await create(page, "Alimentação");
  await creation(page).getByLabel("Dentro de").selectOption("Alimentação");
  await create(page, "Mercado");
  await create(page, "Restaurante");
  await expect(list(page, "Despesas").getByRole("listitem")).toHaveText([/Alimentação/, /Mercado/, /Restaurante/]);

  // Com subcategorias, a principal não pode ser arquivada.
  await row(page, "Alimentação").click();
  await expect(page.getByText("Para arquivar, antes arquive ou mova as subcategorias.")).toBeVisible();

  await row(page, "Mercado").click();
  const edit = page.getByRole("form", { name: "Editar Mercado" });
  await edit.getByLabel("Nome").fill("Supermercado");
  await edit.getByLabel("Dentro de").selectOption("");
  await edit.getByRole("button", { name: "Salvar" }).click();
  await expect(page.getByText("Categoria atualizada.")).toBeVisible();
  await expect(list(page, "Despesas").getByRole("listitem")).toHaveText([/Alimentação/, /Restaurante/, /Supermercado/]);

  const moved = page.getByRole("listitem").filter({ has: row(page, "Supermercado") });
  await moved.getByText("Arquivar…").click();
  await moved.getByRole("button", { name: "Arquivar definitivamente" }).click();
  await expect(list(page, "Arquivadas")).toContainText("Supermercado (despesa)");
  await expect(list(page, "Despesas")).not.toContainText("Supermercado");
});

test("recusa nome repetido e mantém o que foi digitado", async ({ page }) => {
  await create(page, "Lazer");
  await creation(page).getByLabel("Nome", { exact: true }).fill("lazer");
  await creation(page).getByRole("button").click();

  await expect(page.getByText("Já existe uma categoria ativa com este nome no mesmo lugar.")).toBeVisible();
  await expect(creation(page).getByLabel("Nome", { exact: true })).toHaveValue("lazer");
  await expect(list(page, "Despesas").getByRole("listitem")).toHaveCount(1);
});

test("a tela é acessível e cabe em 360 px", async ({ page }) => {
  await page.setViewportSize({ width: 360, height: 740 });
  const name = "Categoria fictícia com um nome bem comprido e umapalavramuitolongasemnenhumespacoparaquebrar";
  await create(page, name);
  await creation(page).getByLabel("Dentro de").selectOption(name);
  await create(page, "Subcategoria");
  await row(page, "Subcategoria").click();
  await page.getByText("Arquivar…").click();

  expect((await new AxeBuilder({ page }).analyze()).violations).toEqual([]);
  expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(360);
  for (const control of await page.locator("button, summary, main input, main select, header a").all()) {
    if (await control.isVisible()) {
      expect((await control.boundingBox())!.height).toBeGreaterThanOrEqual(44);
    }
  }
});
