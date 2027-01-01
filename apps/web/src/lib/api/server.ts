import { headers } from "next/headers";
import { notFound, redirect } from "next/navigation";
import createClient from "openapi-fetch";
import { backendUrl } from "@/config/backend";
import type { paths } from "./schema";

/** Cliente do servidor Next, com a sessão de quem fez a requisição. */
export async function serverApi() {
  const cookie = (await headers()).get("cookie") ?? "";
  return createClient<paths>({ baseUrl: backendUrl, headers: { cookie }, cache: "no-store" });
}

/** Devolve os dados; sem sessão, leva ao login; endereço sem dados, à página 404; outra falha, à tela de erro. */
export async function load<T>(request: Promise<{ data?: T; response: Response }>): Promise<T> {
  const { data, response } = await request;
  if (response.status === 401) {
    redirect("/login");
  }
  // 400: o endereço da página traz um id malformado.
  if (response.status === 404 || response.status === 400) {
    notFound();
  }
  if (data === undefined) {
    throw new Error(`A API respondeu HTTP ${response.status}`);
  }
  return data;
}
