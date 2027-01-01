import { cleanup, fireEvent, render, screen } from "@testing-library/react";
import { afterEach, beforeEach, expect, it, vi } from "vitest";
import { CategoryForm } from "./category-form";
import { CategoryItem } from "./category-item";

const refresh = vi.hoisted(() => vi.fn());
vi.mock("next/navigation", () => ({ useRouter: () => ({ refresh }) }));

// Mock da API, instalado antes dos imports porque o openapi-fetch guarda o fetch ao criar o cliente.
const fetchMock = vi.hoisted(() => {
  const mock = vi.fn<typeof fetch>();
  vi.stubGlobal("fetch", mock);
  return mock;
});

const sent = async (call: number) => (fetchMock.mock.calls[call]![0] as Request).json();
const json = (status: number, body: object) =>
  new Response(JSON.stringify(body), { status, headers: { "Content-Type": "application/json" } });
const category = (id: string, name: string, type: "EXPENSE" | "INCOME" = "EXPENSE") => ({
  id,
  name,
  type,
  version: 3,
  archived: false,
});
const food = category("1", "Alimentação");
const salary = category("2", "Salário", "INCOME");

beforeEach(() => {
  document.cookie = "XSRF-TOKEN=token-ficticio";
});

afterEach(() => {
  cleanup();
  vi.resetAllMocks();
});

it("oferece só categorias do tipo escolhido e limpa a escolha quando o tipo muda", async () => {
  fetchMock.mockImplementation(async () => json(201, food));
  render(<CategoryForm parents={[food, salary]} />);
  const parent = () => screen.getByLabelText<HTMLSelectElement>("Dentro de");
  const options = () => [...parent().options].map((option) => option.value);

  expect(options()).toEqual(["", "1"]);
  fireEvent.change(parent(), { target: { value: "1" } });
  fireEvent.change(screen.getByLabelText("Tipo"), { target: { value: "INCOME" } });
  expect(options()).toEqual(["", "2"]);
  expect(parent().value).toBe("");

  fireEvent.change(parent(), { target: { value: "2" } });
  fireEvent.change(screen.getByLabelText("Nome"), { target: { value: "Bônus" } });
  fireEvent.click(screen.getByText("Criar categoria"));
  await screen.findByText("Categoria criada.");

  expect(await sent(0)).toEqual({ name: "Bônus", type: "INCOME", parentId: "2" });
  // Pronto para a próxima do mesmo grupo.
  expect(screen.getByLabelText<HTMLInputElement>("Nome").value).toBe("");
  expect(parent().value).toBe("2");
});

it("mostra a recusa sem perder o nome digitado", async () => {
  fetchMock.mockResolvedValue(json(409, { detail: "Já existe uma categoria ativa com este nome." }));
  render(<CategoryForm parents={[]} />);
  fireEvent.change(screen.getByLabelText("Nome"), { target: { value: "Lazer" } });
  fireEvent.click(screen.getByText("Criar categoria"));

  expect((await screen.findByRole("alert")).textContent).toContain("Já existe");
  expect(await sent(0)).toEqual({ name: "Lazer", type: "EXPENSE" });
  expect(screen.getByLabelText<HTMLInputElement>("Nome").value).toBe("Lazer");
});

it("a edição envia a versão que acompanha os campos", async () => {
  fetchMock.mockResolvedValueOnce(json(200, { ...food, version: 4 })).mockResolvedValueOnce(json(200, food));
  const market = { ...category("3", "Mercado"), parentId: "1" };
  render(<CategoryItem category={market} parent={food} parents={[food]} subcategories="none" />);
  const save = () => fireEvent.click(screen.getByText("Salvar"));

  save();
  await screen.findByText("Categoria atualizada.");
  fireEvent.change(screen.getByLabelText("Dentro de"), { target: { value: "" } });
  save();
  await vi.waitFor(() => expect(refresh).toHaveBeenCalledTimes(2));

  expect(await sent(0)).toEqual({ name: "Mercado", parentId: "1", version: 3 });
  expect(await sent(1)).toEqual({ name: "Mercado", version: 4 });
});

it("com subcategorias ativas, não oferece mover nem arquivar", () => {
  render(<CategoryItem category={food} parents={[]} subcategories="active" />);

  expect(screen.queryByLabelText("Dentro de")).toBeNull();
  expect(screen.queryByText("Arquivar…")).toBeNull();
});
