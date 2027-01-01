import AxeBuilder from "@axe-core/playwright";
import { expect, test, type Page } from "@playwright/test";
import { lastEmail, login, owner, sql } from "./fixtures";

// A recuperação troca a senha; no fim ela volta, porque os outros arquivos entram com a original.
let password: string;
test.beforeAll(() => {
  password = sql("SELECT password_hash FROM users");
});
test.afterAll(() => {
  sql(`UPDATE users SET password_hash = '${password}'`);
});

test.beforeEach(() => {
  sql("DELETE FROM spring_session; DELETE FROM login_attempts; DELETE FROM user_settings; DELETE FROM auth_identities");
});

const home = (page: Page) => page.getByRole("heading", { name: "Início" });
const openSessions = (page: Page) => page.getByRole("listitem");

test("entra, sai e não volta às páginas internas", async ({ page }) => {
  await page.goto("/settings");
  await expect(page).toHaveURL("/login");

  await login(page, "senha-errada-qualquer");
  await expect(page.getByText("E-mail ou senha inválidos.")).toBeVisible();

  await login(page);
  await expect(home(page)).toBeVisible();
  await expect(page.getByText(owner.email)).toBeVisible();

  await page.getByRole("button", { name: "Sair" }).click();
  await expect(page).toHaveURL("/login");
  await page.goto("/");
  await expect(page).toHaveURL("/login");
});

test("encerra a sessão de outro navegador", async ({ page, browser }) => {
  const lost = await browser.newPage();
  await login(lost);
  await expect(home(lost)).toBeVisible();

  await login(page);
  await expect(home(page)).toBeVisible();
  await page.goto("/settings");
  await expect(openSessions(page)).toHaveCount(2);
  await page.getByRole("button", { name: "Encerrar" }).click();
  await expect(openSessions(page)).toHaveCount(1);

  await lost.reload();
  await expect(lost).toHaveURL("/login");
  await lost.close();
});

test("pede a senha para encerrar quando o login não é recente", async ({ page, browser }) => {
  const lost = await browser.newPage();
  await login(lost);
  await expect(home(lost)).toBeVisible();
  await login(page);
  await expect(home(page)).toBeVisible();
  sql("UPDATE spring_session SET creation_time = creation_time - 11 * 60000");

  await page.goto("/settings");
  await page.getByRole("button", { name: "Encerrar" }).click();
  await page.getByLabel("Confirme sua senha para encerrar").fill(owner.password);
  await page.getByRole("button", { name: "Confirmar" }).click();

  await expect(openSessions(page)).toHaveCount(1);
  await expect(openSessions(page)).toContainText("esta sessão");
  await lost.close();
});

test("tira a página da tela quando o tempo sem uso termina", async ({ page }) => {
  await page.clock.install();
  await login(page);
  await expect(home(page)).toBeVisible();
  await page.goto("/settings");
  await page.getByLabel("Minutos sem uso (5 a 240)").fill("5");
  await page.getByRole("button", { name: "Salvar" }).click();
  await expect(page.getByText("Salvo.")).toBeVisible();

  // Avança o relógio do navegador e o último acesso registrado no servidor.
  sql("UPDATE spring_session SET last_access_time = last_access_time - 360000, expiry_time = expiry_time - 360000");
  await page.clock.fastForward("06:00");

  await expect(page).toHaveURL("/login");
});

test("só entra com o Google depois de vincular a conta", async ({ page }) => {
  await page.goto("/login");
  await page.getByRole("link", { name: "Entrar com Google" }).click();
  await expect(page.getByText("Não foi possível entrar com o Google.")).toBeVisible();

  await login(page);
  await expect(home(page)).toBeVisible();
  await page.goto("/settings");
  await page.getByLabel("Sua senha").fill(owner.password);
  await page.getByRole("button", { name: "Vincular conta Google" }).click();
  await expect(page.getByText("Conta vinculada: você pode entrar com o Google.")).toBeVisible();

  await page.getByRole("button", { name: "Sair" }).click();
  await expect(page).toHaveURL("/login");
  await page.getByRole("link", { name: "Entrar com Google" }).click();
  await expect(home(page)).toBeVisible();
});

test("as telas são acessíveis e cabem em 360 px", async ({ page }) => {
  await page.setViewportSize({ width: 360, height: 740 });
  const check = async () => {
    expect((await new AxeBuilder({ page }).analyze()).violations).toEqual([]);
    expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(360);
  };

  for (const path of ["/login", "/forgot-password", "/reset-password"]) {
    await page.goto(path);
    await expect(page.getByRole("heading", { level: 1 })).toBeVisible();
    await check();
  }
  await login(page);
  await expect(home(page)).toBeVisible();
  await check();
  for (const link of await page.getByRole("banner").getByRole("link").all()) {
    expect((await link.boundingBox())!.height).toBeGreaterThanOrEqual(44);
  }
  await page.goto("/settings");
  await expect(page.getByRole("heading", { name: "Configurações" })).toBeVisible();
  await check();
});

test("recupera a senha pelo link do e-mail", async ({ page }) => {
  await page.goto("/login");
  await page.getByRole("link", { name: "Esqueci minha senha" }).click();
  // O login também tem um campo "E-mail": sem esperar, o teste poderia preencher a tela antiga.
  await expect(page.getByRole("heading", { name: "Recuperar senha" })).toBeVisible();
  await page.getByLabel("E-mail").fill(owner.email);
  await page.getByRole("button", { name: "Enviar link" }).click();
  await expect(page.getByRole("status")).toContainText("você receberá um link");

  await expect.poll(lastEmail).toContain("/reset-password#");
  const link = (await lastEmail()).match(/http\S+/)![0];
  await page.goto(link);
  await page.getByLabel("Nova senha").fill("senha-trocada-e2e");
  await page.getByRole("button", { name: "Salvar senha" }).click();
  await expect(page.getByText("Senha alterada.")).toBeVisible();

  await login(page);
  await expect(page.getByText("E-mail ou senha inválidos.")).toBeVisible();
  await login(page, "senha-trocada-e2e");
  await expect(home(page)).toBeVisible();

  await page.goto(link);
  await page.getByLabel("Nova senha").fill("senha-de-replay-e2e");
  await page.getByRole("button", { name: "Salvar senha" }).click();
  await expect(page.getByText("Este link não vale mais")).toBeVisible();
});
