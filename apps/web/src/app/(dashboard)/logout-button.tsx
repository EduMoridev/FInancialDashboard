"use client";

import { useState } from "react";
import { secondaryButtonClass } from "@/components/ui/classes";
import { api } from "@/lib/api/client";

export function LogoutButton() {
  const [failed, setFailed] = useState(false);

  async function logout() {
    setFailed(false);
    try {
      const { response } = await api.POST("/api/v1/auth/logout");
      // 401: a sessão já tinha expirado. Recarregar descarta os dados em memória e leva ao login.
      if (response.ok || response.status === 401) {
        location.reload();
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
      <button type="button" onClick={logout} className={secondaryButtonClass}>
        Sair
      </button>
    </>
  );
}
