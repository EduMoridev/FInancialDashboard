# Stack tecnológica aprovada

Versões principais são referências aprovadas; fixar versões exatas no lockfile/BOM após teste real. Este pacote não valida um build nem preços atuais dos provedores. Não atualizar indiscriminadamente.

| Camada | Seleção |
|---|---|
| Frontend | Next.js 16 App Router, React 19, TypeScript strict, Node.js 24 LTS, pnpm |
| UI | Tailwind CSS 4, shadcn/ui, Radix, Lucide React, next-themes, Sonner, cmdk |
| Dados/UI | TanStack Query 5, TanStack Table 8, Zustand 5, React Grid Layout |
| Formulários | React Hook Form, Zod 4 |
| Gráficos e utilitários | Recharts 3, date-fns 4, decimal.js |
| Contrato | OpenAPI, openapi-typescript, openapi-fetch |
| Backend | Eclipse Temurin Java 25 LTS, Spring Boot 4, Maven Wrapper, Spring MVC |
| Dados | Spring Data JPA, Hibernate, PostgreSQL 18, JDBC, HikariCP, Flyway |
| Segurança | Spring Security, OAuth2 Client/OIDC, Spring Session JDBC, Argon2id |
| Modularidade | Spring Modulith, Jakarta Bean Validation, Jackson, springdoc-openapi 3.x |
| Arquivos | Apache Commons CSV, Thymeleaf, OpenHTMLtoPDF (fork mantido; verificar compatibilidade/licença) |
| Jobs/integração | Spring Scheduler, Resilience4j quando compatível, Spring RestClient ou cliente HTTP equivalente |
| Observabilidade | Actuator, Micrometer, SLF4J, Logback |
| Câmbio | Frankfurter v2, GET https://api.frankfurter.dev/v2/rates?base=BRL; confirmar schema, moedas e limites |
| E-mail | Gmail pessoal condicionado à viabilidade (SMTP ou API HTTPS OAuth; Resend apenas teste/alternativa futura) |
| PWA | Manifest Next.js, Service Worker nativo, cache de estáticos, online obrigatório |
| Deploy | Vercel Hobby, Render Free Docker, Neon Free PostgreSQL, Cloudflare R2, GitHub Actions |
| Backup | pg_dump/pg_restore, age, SHA-256, S3-compatible R2 |
| Backend tests | JUnit Jupiter, Mockito, AssertJ, Testcontainers, MockMvc, WireMock, ArchUnit, Modulith Test, propriedades em JUnit puro (ADR-019), JaCoCo |
| Frontend tests | Vitest, React Testing Library, MSW, Playwright, axe-core; Storybook posterior |
| Qualidade | ESLint, Prettier, Spotless, SpotBugs, Checkstyle, Commitlint, Husky, lint-staged, Dependabot, CodeQL (se disponível), Trivy, Gitleaks |
| Ferramentas | Bruno, DBeaver, IntelliJ IDEA, VS Code, Docker Compose, Release Please |

## Justificativas

Java 25 LTS para longevidade; Spring MVC integra naturalmente JPA (sem WebFlux). PostgreSQL para ACID e constraints; não usar H2 em integração. Recharts integra React/shadcn sem complexidade de ECharts. TanStack Query + Zustand evitam Redux e estado duplicado. Contratos REST tipados em vez de GraphQL. Sessão JDBC revogável em vez de JWT em localStorage ou Auth.js/Firebase/Clerk/Supabase Auth. Sem Prisma: persistência é Java. CSV Strategy em vez de agregador pago. OpenHTMLtoPDF evita navegador no servidor, mas CSS limitado: templates dedicados. Sem Serwist inicialmente. Sem WebSockets, Open Finance, IA, Kafka, RabbitMQ, Kubernetes ou event sourcing completo.

## Validação obrigatória da Foundation

Verificar matriz Boot/Modulith/springdoc/Jackson/Resilience4j, dependências Argon2 e Flyway PostgreSQL, build Java 25, compatibilidade React 19/Tailwind/shadcn/grid, Node/pnpm, PostgreSQL do Neon, versão do driver e SSL, licenças, tamanho de imagem/memória. Se incompatível, registrar ADR de correção e pedir autorização para substituição relevante; não forçar versões. Não misturar versões de BOM. Referências oficiais: https://docs.spring.io/spring-boot/ ; https://docs.spring.io/spring-modulith/reference/ ; https://nextjs.org/docs ; https://springdoc.org/ ; https://frankfurter.dev/ ; https://render.com/docs ; https://neon.com/docs ; https://vercel.com/docs ; https://developers.cloudflare.com/r2/ .
