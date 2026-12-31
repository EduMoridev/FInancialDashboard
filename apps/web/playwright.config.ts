import { defineConfig, devices } from "@playwright/test";
import { fakeGoogle, owner } from "./e2e/fixtures";

const provider = "SPRING_SECURITY_OAUTH2_CLIENT_PROVIDER_GOOGLE";
const googleClient = "cliente-ficticio";

export default defineConfig({
  testDir: "e2e",
  // Uma única conta e um único banco: os testes não podem rodar ao mesmo tempo.
  workers: 1,
  forbidOnly: !!process.env.CI,
  reporter: "list",
  use: {
    ...devices["Desktop Chrome"],
    channel: "chrome",
    baseURL: "http://localhost:3000",
    locale: "pt-BR",
    trace: "retain-on-failure",
  },
  // Recusa servidores já abertos: eles usam o banco de desenvolvimento.
  webServer: [
    {
      name: "google",
      command: "node e2e/fake-google.mjs",
      url: `${fakeGoogle}/jwks`,
      env: { APP_ALLOWED_EMAIL: owner.email, GOOGLE_CLIENT_ID: googleClient },
      reuseExistingServer: false,
    },
    {
      name: "api",
      command: "java -jar ../api/target/finance-api-0.1.0-SNAPSHOT.jar",
      url: "http://localhost:8080/actuator/health",
      env: {
        SPRING_PROFILES_ACTIVE: "local,google,gmail",
        SPRING_DATASOURCE_URL: "jdbc:postgresql://localhost:5434/finance",
        APP_ALLOWED_EMAIL: owner.email,
        APP_INITIAL_PASSWORD: owner.password,
        APP_PUBLIC_URL: "http://localhost:3000",
        GOOGLE_CLIENT_ID: googleClient,
        GOOGLE_CLIENT_SECRET: "segredo-ficticio",
        GMAIL_REFRESH_TOKEN: "renovacao-ficticia",
        APP_GMAIL_TOKENURI: `${fakeGoogle}/token`,
        APP_GMAIL_SENDURI: `${fakeGoogle}/send`,
        [`${provider}_AUTHORIZATIONURI`]: `${fakeGoogle}/authorize`,
        [`${provider}_TOKENURI`]: `${fakeGoogle}/token`,
        [`${provider}_JWKSETURI`]: `${fakeGoogle}/jwks`,
        [`${provider}_USERINFOURI`]: `${fakeGoogle}/userinfo`,
      },
      reuseExistingServer: false,
    },
    {
      name: "web",
      command: "pnpm start",
      url: "http://localhost:3000/login",
      reuseExistingServer: false,
    },
  ],
});
