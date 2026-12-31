"use client";

import { useState } from "react";
import { api } from "@/lib/api/client";

export function LogoutButton() {
  const [failed, setFailed] = useState(false);

  async function logout() {
    setFailed(false);
    try {
      const { response } = await api.POST("/api/v1/auth/logout");
      // 401: a sessão já tinha expirado. O carregamento completo descarta dados em memória.
      if (response.ok || response.status === 401) {
        window.location.assign("/login");
        return;
      }
    } catch {
      // Sem conexão: cai no aviso abaixo.
    }
    setFailed(true);
  }

  return (
    <>
      {failed && <span role="alert">Não foi possível sair. Tente novamente.</span>}
      <button type="button" onClick={logout} className="rounded-md border border-neutral-500 px-3 py-1.5 font-medium">
        Sair
      </button>
    </>
  );
}
