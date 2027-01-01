# Estratégia de testes

TDD Red/Green/Refactor obrigatório para motores financeiros, pragmático para UI. BDD Given/When/Then em specs; sem Cucumber obrigatório. Backend JUnit, Mockito, AssertJ, Testcontainers PostgreSQL real (não H2), MockMvc, WireMock, ArchUnit, Modulith Test, JaCoCo. Frontend Vitest, RTL, MSW, Playwright, axe-core; Storybook posterior. Fixtures exclusivamente fictícias; relógio injetável para datas/recorrências; taxas e Gmail simulados; não depender de serviços reais no CI.

| Componente | Meta cobertura de linhas |
|---|---:|
| Ledger, parcelas, SAC/Price | 95% |
| FX e serviços financeiros críticos | 90% |
| Backend geral | 80% |
| Frontend lógica/hooks | 75% |
| Jornadas críticas | Todas em E2E |

Cobertura não substitui assertions de comportamento, branches, testes de concorrência e propriedades. Propriedades em JUnit puro com semente fixa (ADR-019): gerar 1..1.000.000 centavos e 1..120 parcelas, rejeitar contagem maior que unidades mínimas, somar exatamente; testar moedas 0/2/3 casas e taxas zero, datas 29/30/31, meses bissextos, reversões e concorrência.

## Quality gates

PR: lint/types, formatação, unitários, integração por domínio, contrato e build; segurança e E2E quando afetados. Mudança de contrato/financeira exige integração completa correspondente. Release: suíte inteira, scan de dependências/imagem/segredos, smoke, desempenho e restauração. Otimizar workflows por paths sem ignorar dependências. CodeQL quando disponível. Metas de desempenho em PRD, medir p95 com servidor aquecido, cold start separadamente; medir heap/native memory no limite do Render. Testes visuais após referência original. UI em 360,390,768,1366,1920,2560; teclado, foco, contraste, estados e acessibilidade.

## Segurança e falhas

Dois proprietários fictícios em testes; IDOR em todos recursos, CSRF, sessão expirada/revogada, allowlist/OAuth link, reset token replay, brute force, upload malformado/limites, idempotência com payload diferente, crash antes/depois commit, jobs repetidos/lease expirada, falha de FX/e-mail, logs sem dados, SW sem cache financeiro, restore isolado e export sem segredos. Testar proxy OAuth/cookies/redirects/timeouts na produção gratuita antes de liberar.

## Exemplo BDD

```gherkin
Scenario: Pagamento parcial de despesa
 Given uma despesa pendente de BRL 1000.00
 And uma conta com saldo de BRL 5000.00
 When registrar pagamento de BRL 400.00
 Then saldo da conta é BRL 4600.00
 And saldo devedor é BRL 600.00
 And paymentStatus é PARTIALLY_PAID
 And journal está balanceado
```

Critérios detalhados em ACCEPTANCE_CRITERIA.md; registrar execução real, ambiente e resultado por PR. Nenhum teste foi executado neste pacote documental.
