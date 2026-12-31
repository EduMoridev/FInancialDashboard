import { defineConfig, devices } from "@playwright/test";
import { owner } from "./e2e/fixtures";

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
      name: "api",
      command: "java -jar ../api/target/finance-api-0.1.0-SNAPSHOT.jar",
      url: "http://localhost:8080/actuator/health",
      env: {
        SPRING_PROFILES_ACTIVE: "local",
        SPRING_DATASOURCE_URL: "jdbc:postgresql://localhost:5434/finance",
        APP_ALLOWED_EMAIL: owner.email,
        APP_INITIAL_PASSWORD: owner.password,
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
