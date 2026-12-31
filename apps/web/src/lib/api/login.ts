import { api } from "./client";

export const serverUnavailable = "Servidor indisponível. Ele pode estar iniciando; tente novamente em instantes.";
export const offline = "Sem conexão. Verifique a internet e tente novamente.";

export function tooManyAttempts(response: Response) {
  const minutes = Math.ceil(Number(response.headers.get("Retry-After")) / 60);
  return `Muitas tentativas. Tente novamente em ${minutes} min.`;
}

/** Cria uma sessão nova. Devolve a mensagem de erro ou undefined em caso de sucesso. */
export async function login(email: string, password: string): Promise<string | undefined> {
  try {
    const { response } = await api.POST("/api/v1/auth/login", { body: { email, password } });
    if (response.ok) {
      return undefined;
    }
    if (response.status === 401) {
      return "E-mail ou senha inválidos.";
    }
    if (response.status === 429) {
      return tooManyAttempts(response);
    }
    return serverUnavailable;
  } catch {
    return offline;
  }
}
