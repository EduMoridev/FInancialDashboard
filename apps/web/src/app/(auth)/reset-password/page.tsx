import type { Metadata } from "next";
import { AuthPage } from "../auth-page";
import { ResetPasswordForm } from "./reset-password-form";

export const metadata: Metadata = { title: "Nova senha · Financial Dashboard" };
export const dynamic = "force-dynamic";

export default function ResetPasswordPage() {
  return (
    <AuthPage title="Nova senha">
      <ResetPasswordForm />
    </AuthPage>
  );
}
