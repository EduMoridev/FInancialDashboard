import type { Metadata } from "next";
import { AuthPage } from "../auth-page";
import { ForgotPasswordForm } from "./forgot-password-form";

export const metadata: Metadata = { title: "Recuperar senha · Financial Dashboard" };
export const dynamic = "force-dynamic";

export default function ForgotPasswordPage() {
  return (
    <AuthPage title="Recuperar senha">
      <ForgotPasswordForm />
    </AuthPage>
  );
}
