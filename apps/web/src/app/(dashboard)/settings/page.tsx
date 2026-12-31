import type { Metadata } from "next";
import { load, serverApi } from "@/lib/api/server";
import { GoogleAccount } from "./google-account";
import { IdleForm } from "./idle-form";
import { SessionList } from "./session-list";

export const metadata: Metadata = { title: "Configurações · Financial Dashboard" };

export default async function SettingsPage({ searchParams }: { searchParams: Promise<{ google?: string }> }) {
  const api = await serverApi();
  const [user, settings, sessions, google, { google: googleResult }] = await Promise.all([
    load(api.GET("/api/v1/auth/me")),
    load(api.GET("/api/v1/settings")),
    load(api.GET("/api/v1/auth/sessions")),
    load(api.GET("/api/v1/auth/google")),
    searchParams,
  ]);

  return (
    <>
      <h1 className="text-2xl font-semibold tracking-tight">Configurações</h1>
      <section aria-labelledby="idle-title" className="mt-8">
        <h2 id="idle-title" className="text-lg font-semibold">
          Bloqueio por inatividade
        </h2>
        <IdleForm minutes={settings.idleMinutes} />
      </section>
      {google.enabled && (
        <section aria-labelledby="google-title" className="mt-10">
          <h2 id="google-title" className="text-lg font-semibold">
            Conta Google
          </h2>
          <GoogleAccount email={user.email} linked={google.linked} failed={googleResult === "failed"} />
        </section>
      )}
      <section aria-labelledby="sessions-title" className="mt-10">
        <h2 id="sessions-title" className="text-lg font-semibold">
          Sessões abertas
        </h2>
        <p className="mt-1 text-sm text-neutral-600">Toda sessão termina 24 horas depois do login.</p>
        <SessionList email={user.email} sessions={sessions} />
      </section>
    </>
  );
}
