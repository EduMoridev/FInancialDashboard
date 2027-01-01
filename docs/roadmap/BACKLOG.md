# Backlog detalhado

Status inicial: planejado (nenhuma issue criada). IDs estáveis; milestones SemVer; prioridade conforme dependência e risco. Cada feature gera uma issue de história e subtarefas abaixo, podendo subdividir em slices menores. DoR/DoD em CONTRIBUTING.md.

## F01 — Foundation

**Marco:** v0.1.0 · **Dependências:** — · **Prioridade:** Must Have

**História:** Como proprietário, quero utilizar foundation para atender ao escopo: Monorepo, ambientes, Docker, CI, contrato e layout.

**Especificação:** Validar dependências e versões; setup CI por paths, compose PostgreSQL, layout neutro até protótipo.

**Tarefas**
- [x] F01-01: Detalhar regras, casos extremos, critérios BDD e contrato; resolver pendências relevantes.
- [x] F01-02: Implementar migração/modelo e constraints se aplicável; teste de domínio primeiro para cálculos.
- [x] F01-03: Implementar caso de uso, segurança, persistência e endpoint/contrato quando aplicável.
- [x] F01-04: Implementar interface/integrar tipos e estados quando aplicável; preservar protótipo.
- [x] F01-05: Testar integração, concorrência e E2E conforme risco; atualizar docs e abrir PR.

**Aceitação:** Estrutura reproduzível; builds e health checks aprovados. Evidência de teste e DoD obrigatórios.

**Concluída em 2026-12-31** (commit 43e7273). Evidência: [api-ci](https://github.com/EduMoridev/FInancialDashboard/actions/runs/53034182441) e [web-ci](https://github.com/EduMoridev/FInancialDashboard/actions/runs/53034182451) verdes; `/actuator/health` UP contra PostgreSQL 18. Adiados com aprovação do proprietário: contrato OpenAPI (entra na primeira fatia de F02) e layout além da página neutra (P-01).

## F02 — Identidade

**Marco:** v0.1.0 · **Dependências:** F01 · **Prioridade:** Must Have

**História:** Como proprietário, quero utilizar identidade para atender ao escopo: E-mail/senha, Google, allowlist, recuperação, sessões e bloqueio por inatividade.

**Especificação:** Bootstrap allowlist, hash Argon2, OAuth state/nonce, CSRF, reset e sessões; testar proxy.

**Tarefas**
- [x] F02-01: Detalhar regras, casos extremos, critérios BDD e contrato; resolver pendências relevantes. Ver [especificação](../features/F02-identity.md).
- [x] F02-02: Implementar migração/modelo e constraints se aplicável; teste de domínio primeiro para cálculos.
- [x] F02-03: Implementar caso de uso, segurança, persistência e endpoint/contrato quando aplicável.
- [x] F02-04: Implementar interface/integrar tipos e estados quando aplicável; preservar protótipo.
- [x] F02-05: Testar integração, concorrência e E2E conforme risco; atualizar docs e abrir PR.

**Aceitação:** Cadastro público bloqueado; sessão revogável; propriedade validada. Evidência de teste e DoD obrigatórios.

**Concluída em 2026-12-31** (commit 8809f40), validada pelo proprietário na aplicação local. Evidência: [api-ci](https://github.com/EduMoridev/FInancialDashboard/actions/runs/53057121273), [web-ci](https://github.com/EduMoridev/FInancialDashboard/actions/runs/53057121339) e [e2e](https://github.com/EduMoridev/FInancialDashboard/actions/runs/53057121331) verdes. Adiado com aprovação do proprietário, para antes do primeiro deploy: validar login com Google e envio pelo Gmail com credenciais reais (P-11).

## F03 — Money e Ledger

**Marco:** v0.2.0 · **Dependências:** F01,F02 · **Prioridade:** Must Have

**História:** Como proprietário, quero utilizar money e ledger para atender ao escopo: Money, moedas, plano de contas e partidas dobradas imutáveis.

**Especificação:** Money, posting/journal, plano de contas, ownership, locks, idempotência e testes de propriedades.

**Tarefas**
- [x] F03-01: Detalhar regras, casos extremos, critérios BDD e contrato; resolver pendências relevantes. Ver [especificação](../features/F03-ledger.md).
- [x] F03-02: Implementar migração/modelo e constraints se aplicável; teste de domínio primeiro para cálculos.
- [x] F03-03: Implementar caso de uso, segurança, persistência e endpoint/contrato quando aplicável.
- [x] F03-04: Implementar interface/integrar tipos e estados quando aplicável; preservar protótipo.
- [x] F03-05: Testar integração, concorrência e E2E conforme risco; atualizar docs e abrir PR.

**Aceitação:** Débito=crédito em BRL; operações atômicas e reversíveis. Evidência de teste e DoD obrigatórios.

**Concluída em 2026-12-31** (commit 2346467). Evidência: [api-ci](https://github.com/EduMoridev/FInancialDashboard/actions/runs/53060918729) e [e2e](https://github.com/EduMoridev/FInancialDashboard/actions/runs/53060918746) verdes; 25 testes unitários e 65 de integração. Sem tela nem endpoint: o ledger é interno. Adiados com aprovação do proprietário: catálogo de moedas (F13) e contas contábeis padrão (F04).

## F04 — Contas

**Marco:** v0.2.0 · **Dependências:** F03 · **Prioridade:** Must Have

**História:** Como proprietário, quero utilizar contas para atender ao escopo: Corrente/poupança/investimento, abertura, saldo, conciliação e arquivo.

**Especificação:** Abertura datada, saldo derivado, ajuste, archive saldo zero; tela contas.

**Tarefas**
- [x] F04-01: Detalhar regras, casos extremos, critérios BDD e contrato; resolver pendências relevantes. Ver [especificação](../features/F04-accounts.md).
- [x] F04-02: Implementar migração/modelo e constraints se aplicável; teste de domínio primeiro para cálculos.
- [x] F04-03: Implementar caso de uso, segurança, persistência e endpoint/contrato quando aplicável.
- [x] F04-04: Implementar interface/integrar tipos e estados quando aplicável; preservar protótipo.
- [x] F04-05: Testar integração, concorrência e E2E conforme risco; atualizar docs e abrir PR.

**Aceitação:** Saldo derivado; negativos alertados; arquivo somente saldo zero. Evidência de teste e DoD obrigatórios.

**Concluída em 2027-01-01** (PR #12, commit 2984c85). Evidência: [api-ci](https://github.com/EduMoridev/FInancialDashboard/actions/runs/53209146858), [web-ci](https://github.com/EduMoridev/FInancialDashboard/actions/runs/53209146935) e [e2e](https://github.com/EduMoridev/FInancialDashboard/actions/runs/53209146856) verdes; 25 testes unitários, 98 de integração, 38 do frontend e 13 cenários no navegador. Instituição, cor e ícone da conta ficaram para depois e ainda aguardam confirmação do proprietário.

## F05 — Categorias

**Marco:** v0.2.0 · **Dependências:** F02 · **Prioridade:** Must Have

**História:** Como proprietário, quero utilizar categorias para atender ao escopo: Categorias e subcategorias personalizáveis.

**Especificação:** CRUD árvore, ciclo proibido, arquivo e seletor reutilizável.

**Tarefas**
- [x] F05-01: Detalhar regras, casos extremos, critérios BDD e contrato; resolver pendências relevantes. Ver [especificação](../features/F05-categories.md).
- [x] F05-02: Implementar migração/modelo e constraints se aplicável; teste de domínio primeiro para cálculos.
- [x] F05-03: Implementar caso de uso, segurança, persistência e endpoint/contrato quando aplicável.
- [x] F05-04: Implementar interface/integrar tipos e estados quando aplicável; preservar protótipo.
- [x] F05-05: Testar integração, concorrência e E2E conforme risco; atualizar docs e abrir PR.

**Aceitação:** Hierarquia sem ciclos; classificação por proprietário. Evidência de teste e DoD obrigatórios.

**Concluída em 2027-01-01** (PR #13, commit 49e6f59). Evidência: [api-ci](https://github.com/EduMoridev/FInancialDashboard/actions/runs/53211351983), [web-ci](https://github.com/EduMoridev/FInancialDashboard/actions/runs/53211351542) e [e2e](https://github.com/EduMoridev/FInancialDashboard/actions/runs/53211351604) verdes; 25 testes unitários, 114 de integração, 42 do frontend e 16 cenários no navegador. Cor e ícone ficaram para depois, e o seletor de categoria dos lançamentos nasce na F06.

## F06 — Transações

**Marco:** v0.2.0 · **Dependências:** F03,F04,F05 · **Prioridade:** Must Have

**História:** Como proprietário, quero utilizar transações para atender ao escopo: Receitas/despesas, dados completos, filtros, estados, pagamentos multi-conta.

**Especificação:** DTO completo, datas, pagamentos independentes, filtros, estados e edição segura.

**Tarefas**
- [ ] F06-01: Detalhar regras, casos extremos, critérios BDD e contrato; resolver pendências relevantes. Ver [especificação](../features/F06-transactions.md), com escolhas a confirmar.
- [ ] F06-02: Implementar migração/modelo e constraints se aplicável; teste de domínio primeiro para cálculos.
- [ ] F06-03: Implementar caso de uso, segurança, persistência e endpoint/contrato quando aplicável.
- [ ] F06-04: Implementar interface/integrar tipos e estados quando aplicável; preservar protótipo.
- [ ] F06-05: Testar integração, concorrência e E2E conforme risco; atualizar docs e abrir PR.

**Aceitação:** Pagamento parcial atualiza saldo e estado; datas independentes. Evidência de teste e DoD obrigatórios.

## F07 — Transferências

**Marco:** v0.2.0 · **Dependências:** F03,F04 · **Prioridade:** Must Have

**História:** Como proprietário, quero utilizar transferências para atender ao escopo: Entre contas próprias, inclusive moedas distintas, ajuste de saldo.

**Especificação:** Origem/destino, duas moedas, taxa/tarifa, prévia e rollback.

**Tarefas**
- [ ] F07-01: Detalhar regras, casos extremos, critérios BDD e contrato; resolver pendências relevantes.
- [ ] F07-02: Implementar migração/modelo e constraints se aplicável; teste de domínio primeiro para cálculos.
- [ ] F07-03: Implementar caso de uso, segurança, persistência e endpoint/contrato quando aplicável.
- [ ] F07-04: Implementar interface/integrar tipos e estados quando aplicável; preservar protótipo.
- [ ] F07-05: Testar integração, concorrência e E2E conforme risco; atualizar docs e abrir PR.

**Aceitação:** Uma operação atômica; sem receita/despesa convencional. Evidência de teste e DoD obrigatórios.

## F08 — Lixeira e auditoria

**Marco:** v0.2.0 · **Dependências:** F06,F07 · **Prioridade:** Must Have

**História:** Como proprietário, quero utilizar lixeira e auditoria para atender ao escopo: Editar/excluir/restaurar, compensações e trilha de alterações.

**Especificação:** Compensação/repostagem, lixeira, purge sem apagar ledger, auditoria sanitizada.

**Tarefas**
- [ ] F08-01: Detalhar regras, casos extremos, critérios BDD e contrato; resolver pendências relevantes.
- [ ] F08-02: Implementar migração/modelo e constraints se aplicável; teste de domínio primeiro para cálculos.
- [ ] F08-03: Implementar caso de uso, segurança, persistência e endpoint/contrato quando aplicável.
- [ ] F08-04: Implementar interface/integrar tipos e estados quando aplicável; preservar protótipo.
- [ ] F08-05: Testar integração, concorrência e E2E conforme risco; atualizar docs e abrir PR.

**Aceitação:** Saldo reconciliável após reversão; recuperação indefinida. Evidência de teste e DoD obrigatórios.

## F09 — Dashboard básico

**Marco:** v0.2.0 · **Dependências:** F04,F06,F07 · **Prioridade:** Should Have (obrigatório até v1)

**História:** Como proprietário, quero utilizar dashboard básico para atender ao escopo: Saldo, receitas/despesas de caixa e resultado.

**Especificação:** Agregações caixa, filtros e reconciliação.

**Tarefas**
- [ ] F09-01: Detalhar regras, casos extremos, critérios BDD e contrato; resolver pendências relevantes.
- [ ] F09-02: Implementar migração/modelo e constraints se aplicável; teste de domínio primeiro para cálculos.
- [ ] F09-03: Implementar caso de uso, segurança, persistência e endpoint/contrato quando aplicável.
- [ ] F09-04: Implementar interface/integrar tipos e estados quando aplicável; preservar protótipo.
- [ ] F09-05: Testar integração, concorrência e E2E conforme risco; atualizar docs e abrir PR.

**Aceitação:** Agregados coerentes e filtráveis. Evidência de teste e DoD obrigatórios.

## F10 — Cartões

**Marco:** v0.3.0 · **Dependências:** F03,F04,F05 · **Prioridade:** Should Have (obrigatório até v1)

**História:** Como proprietário, quero utilizar cartões para atender ao escopo: Cadastro, limite, ciclos versionados, compras internacionais.

**Especificação:** BillingRule versionada, compra internacional, confirmação de limite.

**Tarefas**
- [ ] F10-01: Detalhar regras, casos extremos, critérios BDD e contrato; resolver pendências relevantes.
- [ ] F10-02: Implementar migração/modelo e constraints se aplicável; teste de domínio primeiro para cálculos.
- [ ] F10-03: Implementar caso de uso, segurança, persistência e endpoint/contrato quando aplicável.
- [ ] F10-04: Implementar interface/integrar tipos e estados quando aplicável; preservar protótipo.
- [ ] F10-05: Testar integração, concorrência e E2E conforme risco; atualizar docs e abrir PR.

**Aceitação:** Limite considera total não quitado; ciclo determinístico. Evidência de teste e DoD obrigatórios.

## F11 — Parcelas

**Marco:** v0.3.0 · **Dependências:** F10 · **Prioridade:** Should Have (obrigatório até v1)

**História:** Como proprietário, quero utilizar parcelas para atender ao escopo: Compra à vista/parcelada, cronograma, visões de consumo e parcelas.

**Especificação:** Distribuição exata, ciclo, calendário de parcelas e antecipação.

**Tarefas**
- [ ] F11-01: Detalhar regras, casos extremos, critérios BDD e contrato; resolver pendências relevantes.
- [ ] F11-02: Implementar migração/modelo e constraints se aplicável; teste de domínio primeiro para cálculos.
- [ ] F11-03: Implementar caso de uso, segurança, persistência e endpoint/contrato quando aplicável.
- [ ] F11-04: Implementar interface/integrar tipos e estados quando aplicável; preservar protótipo.
- [ ] F11-05: Testar integração, concorrência e E2E conforme risco; atualizar docs e abrir PR.

**Aceitação:** Soma exata e distribuição de centavos. Evidência de teste e DoD obrigatórios.

## F12 — Faturas

**Marco:** v0.3.0 · **Dependências:** F10,F11 · **Prioridade:** Should Have (obrigatório até v1)

**História:** Como proprietário, quero utilizar faturas para atender ao escopo: Fechamento, pagamento parcial/integral, saldo rolado, juros, antecipação e estorno.

**Especificação:** Ciclo/fatura, rollover sem duplicar, juros, pagamento parcial, refund e limite.

**Tarefas**
- [ ] F12-01: Detalhar regras, casos extremos, critérios BDD e contrato; resolver pendências relevantes.
- [ ] F12-02: Implementar migração/modelo e constraints se aplicável; teste de domínio primeiro para cálculos.
- [ ] F12-03: Implementar caso de uso, segurança, persistência e endpoint/contrato quando aplicável.
- [ ] F12-04: Implementar interface/integrar tipos e estados quando aplicável; preservar protótipo.
- [ ] F12-05: Testar integração, concorrência e E2E conforme risco; atualizar docs e abrir PR.

**Aceitação:** Sem passivo/despesa duplicados; juros distintos. Evidência de teste e DoD obrigatórios.

## F13 — Câmbio

**Marco:** v0.4.0 · **Dependências:** F03,F04 · **Prioridade:** Should Have (obrigatório até v1)

**História:** Como proprietário, quero utilizar câmbio para atender ao escopo: Frankfurter diário, cache, histórico, taxa manual, fallback.

**Especificação:** Adapter Frankfurter, snapshots, fallback datado, taxa manual, job diário.

**Tarefas**
- [ ] F13-01: Detalhar regras, casos extremos, critérios BDD e contrato; resolver pendências relevantes.
- [ ] F13-02: Implementar migração/modelo e constraints se aplicável; teste de domínio primeiro para cálculos.
- [ ] F13-03: Implementar caso de uso, segurança, persistência e endpoint/contrato quando aplicável.
- [ ] F13-04: Implementar interface/integrar tipos e estados quando aplicável; preservar protótipo.
- [ ] F13-05: Testar integração, concorrência e E2E conforme risco; atualizar docs e abrir PR.

**Aceitação:** Cotação histórica estável e valor atual com data de referência. Evidência de teste e DoD obrigatórios.

## F14 — Importação

**Marco:** v0.4.0 · **Dependências:** F06,F07 · **Prioridade:** Should Have (obrigatório até v1)

**História:** Como proprietário, quero utilizar importação para atender ao escopo: CSV seis bancos e genérico, prévia, revisão, duplicatas, categorização.

**Especificação:** Seis adapters + mapping genérico, fixtures anonimizadas, fingerprint/revisão, delete original.

**Tarefas**
- [ ] F14-01: Detalhar regras, casos extremos, critérios BDD e contrato; resolver pendências relevantes.
- [ ] F14-02: Implementar migração/modelo e constraints se aplicável; teste de domínio primeiro para cálculos.
- [ ] F14-03: Implementar caso de uso, segurança, persistência e endpoint/contrato quando aplicável.
- [ ] F14-04: Implementar interface/integrar tipos e estados quando aplicável; preservar protótipo.
- [ ] F14-05: Testar integração, concorrência e E2E conforme risco; atualizar docs e abrir PR.

**Aceitação:** Confirmação atômica/idempotente; excluir CSV bruto. Evidência de teste e DoD obrigatórios.

## F15 — Orçamentos

**Marco:** v0.5.0 · **Dependências:** F06,F11,F12 · **Prioridade:** Should Have (obrigatório até v1)

**História:** Como proprietário, quero utilizar orçamentos para atender ao escopo: Geral mensal, fixo/%; sobras, limiares, recálculo retroativo.

**Especificação:** Regra fixa/% e renda, períodos e carry, threshold, recálculo retroativo.

**Tarefas**
- [ ] F15-01: Detalhar regras, casos extremos, critérios BDD e contrato; resolver pendências relevantes.
- [ ] F15-02: Implementar migração/modelo e constraints se aplicável; teste de domínio primeiro para cálculos.
- [ ] F15-03: Implementar caso de uso, segurança, persistência e endpoint/contrato quando aplicável.
- [ ] F15-04: Implementar interface/integrar tipos e estados quando aplicável; preservar protótipo.
- [ ] F15-05: Testar integração, concorrência e E2E conforme risco; atualizar docs e abrir PR.

**Aceitação:** Realizado e comprometido sem duplicar; alerta não bloqueia. Evidência de teste e DoD obrigatórios.

## F16 — Metas

**Marco:** v0.5.0 · **Dependências:** F04,F07 · **Prioridade:** Should Have (obrigatório até v1)

**História:** Como proprietário, quero utilizar metas para atender ao escopo: Reservas virtuais/reais, aportes, retiradas e projeções.

**Especificação:** Alocação concorrente por conta, transferência dedicada, previsão e retirada.

**Tarefas**
- [ ] F16-01: Detalhar regras, casos extremos, critérios BDD e contrato; resolver pendências relevantes.
- [ ] F16-02: Implementar migração/modelo e constraints se aplicável; teste de domínio primeiro para cálculos.
- [ ] F16-03: Implementar caso de uso, segurança, persistência e endpoint/contrato quando aplicável.
- [ ] F16-04: Implementar interface/integrar tipos e estados quando aplicável; preservar protótipo.
- [ ] F16-05: Testar integração, concorrência e E2E conforme risco; atualizar docs e abrir PR.

**Aceitação:** Sem dupla reserva; saldo livre exclui reservas. Evidência de teste e DoD obrigatórios.

## F17 — Emergência

**Marco:** v0.5.0 · **Dependências:** F16 · **Prioridade:** Should Have (obrigatório até v1)

**História:** Como proprietário, quero utilizar emergência para atender ao escopo: Meta especial com objetivo manual e justificativa de saque.

**Especificação:** GoalType emergência, objetivo fixo, justificativa e histórico.

**Tarefas**
- [ ] F17-01: Detalhar regras, casos extremos, critérios BDD e contrato; resolver pendências relevantes.
- [ ] F17-02: Implementar migração/modelo e constraints se aplicável; teste de domínio primeiro para cálculos.
- [ ] F17-03: Implementar caso de uso, segurança, persistência e endpoint/contrato quando aplicável.
- [ ] F17-04: Implementar interface/integrar tipos e estados quando aplicável; preservar protótipo.
- [ ] F17-05: Testar integração, concorrência e E2E conforme risco; atualizar docs e abrir PR.

**Aceitação:** Histórico de retirada preservado. Evidência de teste e DoD obrigatórios.

## F18 — Investimentos

**Marco:** v0.5.0 · **Dependências:** F04,F07 · **Prioridade:** Should Have (obrigatório até v1)

**História:** Como proprietário, quero utilizar investimentos para atender ao escopo: Saldo manual, classes, rendimentos e valorização.

**Especificação:** Avaliações manuais e classes, principal/ganho separado.

**Tarefas**
- [ ] F18-01: Detalhar regras, casos extremos, critérios BDD e contrato; resolver pendências relevantes.
- [ ] F18-02: Implementar migração/modelo e constraints se aplicável; teste de domínio primeiro para cálculos.
- [ ] F18-03: Implementar caso de uso, segurança, persistência e endpoint/contrato quando aplicável.
- [ ] F18-04: Implementar interface/integrar tipos e estados quando aplicável; preservar protótipo.
- [ ] F18-05: Testar integração, concorrência e E2E conforme risco; atualizar docs e abrir PR.

**Aceitação:** Valorização não vira receita de caixa; aporte é transferência. Evidência de teste e DoD obrigatórios.

## F19 — Recorrências

**Marco:** v0.5.0 · **Dependências:** F06 · **Prioridade:** Should Have (obrigatório até v1)

**História:** Como proprietário, quero utilizar recorrências para atender ao escopo: Frequências completas, âncora, previsão variável, edição futura.

**Especificação:** Âncora e frequência, exceções, geração única, valor variável e edição futura.

**Tarefas**
- [ ] F19-01: Detalhar regras, casos extremos, critérios BDD e contrato; resolver pendências relevantes.
- [ ] F19-02: Implementar migração/modelo e constraints se aplicável; teste de domínio primeiro para cálculos.
- [ ] F19-03: Implementar caso de uso, segurança, persistência e endpoint/contrato quando aplicável.
- [ ] F19-04: Implementar interface/integrar tipos e estados quando aplicável; preservar protótipo.
- [ ] F19-05: Testar integração, concorrência e E2E conforme risco; atualizar docs e abrir PR.

**Aceitação:** Ocorrências pendentes únicas; dia 31 preservado. Evidência de teste e DoD obrigatórios.

## F20 — Dívidas

**Marco:** v0.6.0 · **Dependências:** F03,F04,F06,F12 · **Prioridade:** Should Have (obrigatório até v1)

**História:** Como proprietário, quero utilizar dívidas para atender ao escopo: Empréstimos, financiamentos, pessoais, cartão, cheque especial; abertura histórica.

**Especificação:** Contrato preexistente, passivo referenciado, principal/juros, calendário.

**Tarefas**
- [ ] F20-01: Detalhar regras, casos extremos, critérios BDD e contrato; resolver pendências relevantes.
- [ ] F20-02: Implementar migração/modelo e constraints se aplicável; teste de domínio primeiro para cálculos.
- [ ] F20-03: Implementar caso de uso, segurança, persistência e endpoint/contrato quando aplicável.
- [ ] F20-04: Implementar interface/integrar tipos e estados quando aplicável; preservar protótipo.
- [ ] F20-05: Testar integração, concorrência e E2E conforme risco; atualizar docs e abrir PR.

**Aceitação:** Passivo único; principal separado de juros. Evidência de teste e DoD obrigatórios.

## F21 — Amortização

**Marco:** v0.6.0 · **Dependências:** F20 · **Prioridade:** Should Have (obrigatório até v1)

**História:** Como proprietário, quero utilizar amortização para atender ao escopo: SAC, Price, manual; antecipação e cronogramas versionados.

**Especificação:** SAC/Price/manual TDD, taxa zero, revisão após antecipação.

**Tarefas**
- [ ] F21-01: Detalhar regras, casos extremos, critérios BDD e contrato; resolver pendências relevantes.
- [ ] F21-02: Implementar migração/modelo e constraints se aplicável; teste de domínio primeiro para cálculos.
- [ ] F21-03: Implementar caso de uso, segurança, persistência e endpoint/contrato quando aplicável.
- [ ] F21-04: Implementar interface/integrar tipos e estados quando aplicável; preservar protótipo.
- [ ] F21-05: Testar integração, concorrência e E2E conforme risco; atualizar docs e abrir PR.

**Aceitação:** Saldo devedor correto; arredondamento final exato. Evidência de teste e DoD obrigatórios.

## F22 — Dashboard completo

**Marco:** v0.7.0 · **Dependências:** F09,F12,F13,F15,F16,F18,F20 · **Prioridade:** Should Have (obrigatório até v1)

**História:** Como proprietário, quero utilizar dashboard completo para atender ao escopo: Todos indicadores, filtros, widgets, privacidade, atalhos, comparações.

**Especificação:** 12 indicadores, widgets, filtros, modo privacidade e comparações.

**Tarefas**
- [ ] F22-01: Detalhar regras, casos extremos, critérios BDD e contrato; resolver pendências relevantes.
- [ ] F22-02: Implementar migração/modelo e constraints se aplicável; teste de domínio primeiro para cálculos.
- [ ] F22-03: Implementar caso de uso, segurança, persistência e endpoint/contrato quando aplicável.
- [ ] F22-04: Implementar interface/integrar tipos e estados quando aplicável; preservar protótipo.
- [ ] F22-05: Testar integração, concorrência e E2E conforme risco; atualizar docs e abrir PR.

**Aceitação:** Indicadores reconciliados, preferências persistidas. Evidência de teste e DoD obrigatórios.

## F23 — Calendário

**Marco:** v0.7.0 · **Dependências:** F12,F19,F20 · **Prioridade:** Should Have (obrigatório até v1)

**História:** Como proprietário, quero utilizar calendário para atender ao escopo: Vencimentos, receitas, ciclos de cartão e parcelas de dívida.

**Especificação:** Eventos derivados, intervalos e links para origem.

**Tarefas**
- [ ] F23-01: Detalhar regras, casos extremos, critérios BDD e contrato; resolver pendências relevantes.
- [ ] F23-02: Implementar migração/modelo e constraints se aplicável; teste de domínio primeiro para cálculos.
- [ ] F23-03: Implementar caso de uso, segurança, persistência e endpoint/contrato quando aplicável.
- [ ] F23-04: Implementar interface/integrar tipos e estados quando aplicável; preservar protótipo.
- [ ] F23-05: Testar integração, concorrência e E2E conforme risco; atualizar docs e abrir PR.

**Aceitação:** Eventos derivados sem duplicação. Evidência de teste e DoD obrigatórios.

## F24 — Previsão e simulação

**Marco:** v0.7.0 · **Dependências:** F12,F15,F16,F19,F20 · **Prioridade:** Should Have (obrigatório até v1)

**História:** Como proprietário, quero utilizar previsão e simulação para atender ao escopo: 7/30 dias e custom; quatro cenários; salvar/converter compras.

**Especificação:** 4 cenários, média histórica, evitar duplicação, simulação conversível.

**Tarefas**
- [ ] F24-01: Detalhar regras, casos extremos, critérios BDD e contrato; resolver pendências relevantes.
- [ ] F24-02: Implementar migração/modelo e constraints se aplicável; teste de domínio primeiro para cálculos.
- [ ] F24-03: Implementar caso de uso, segurança, persistência e endpoint/contrato quando aplicável.
- [ ] F24-04: Implementar interface/integrar tipos e estados quando aplicável; preservar protótipo.
- [ ] F24-05: Testar integração, concorrência e E2E conforme risco; atualizar docs e abrir PR.

**Aceitação:** Sem mudar saldo real até conversão explícita. Evidência de teste e DoD obrigatórios.

## F25 — Relatórios PDF

**Marco:** v0.7.0 · **Dependências:** F22 · **Prioridade:** Should Have (obrigatório até v1)

**História:** Como proprietário, quero utilizar relatórios pdf para atender ao escopo: Comparações mensais, anual, categorias, consumo/parcelas/caixa.

**Especificação:** Consultas comparativas, Thymeleaf/OpenHTMLtoPDF e template dedicado.

**Tarefas**
- [ ] F25-01: Detalhar regras, casos extremos, critérios BDD e contrato; resolver pendências relevantes.
- [ ] F25-02: Implementar migração/modelo e constraints se aplicável; teste de domínio primeiro para cálculos.
- [ ] F25-03: Implementar caso de uso, segurança, persistência e endpoint/contrato quando aplicável.
- [ ] F25-04: Implementar interface/integrar tipos e estados quando aplicável; preservar protótipo.
- [ ] F25-05: Testar integração, concorrência e E2E conforme risco; atualizar docs e abrir PR.

**Aceitação:** PDF coerente com filtros e dados da API. Evidência de teste e DoD obrigatórios.

## F26 — Pesquisa e UX

**Marco:** v0.7.0 · **Dependências:** F22 · **Prioridade:** Should Have (obrigatório até v1)

**História:** Como proprietário, quero utilizar pesquisa e ux para atender ao escopo: Pesquisa global, tabelas avançadas, command palette, tema e idioma.

**Especificação:** Busca autorizada, teclado, tabela avançada, operações em massa, tema/mobile.

**Tarefas**
- [ ] F26-01: Detalhar regras, casos extremos, critérios BDD e contrato; resolver pendências relevantes.
- [ ] F26-02: Implementar migração/modelo e constraints se aplicável; teste de domínio primeiro para cálculos.
- [ ] F26-03: Implementar caso de uso, segurança, persistência e endpoint/contrato quando aplicável.
- [ ] F26-04: Implementar interface/integrar tipos e estados quando aplicável; preservar protótipo.
- [ ] F26-05: Testar integração, concorrência e E2E conforme risco; atualizar docs e abrir PR.

**Aceitação:** Mobile e teclado acessíveis; operações em massa seguras. Evidência de teste e DoD obrigatórios.

## F27 — Notificações

**Marco:** v0.8.0 · **Dependências:** F15,F16,F19,F23 · **Prioridade:** Should Have (obrigatório até v1)

**História:** Como proprietário, quero utilizar notificações para atender ao escopo: Central, Gmail pessoal, horários de silêncio, alertas e resumo mensal.

**Especificação:** Gmail viabilidade, central, thresholds, silêncio, resumo e fallback.

**Tarefas**
- [ ] F27-01: Detalhar regras, casos extremos, critérios BDD e contrato; resolver pendências relevantes.
- [ ] F27-02: Implementar migração/modelo e constraints se aplicável; teste de domínio primeiro para cálculos.
- [ ] F27-03: Implementar caso de uso, segurança, persistência e endpoint/contrato quando aplicável.
- [ ] F27-04: Implementar interface/integrar tipos e estados quando aplicável; preservar protótipo.
- [ ] F27-05: Testar integração, concorrência e E2E conforme risco; atualizar docs e abrir PR.

**Aceitação:** Deduplicação e fallback interno; atraso explícito. Evidência de teste e DoD obrigatórios.

## F28 — Jobs

**Marco:** v0.8.0 · **Dependências:** F13,F19,F27 · **Prioridade:** Should Have (obrigatório até v1)

**História:** Como proprietário, quero utilizar jobs para atender ao escopo: Agendamento persistente, disparos externos e recuperação.

**Especificação:** Job persistente, trigger autenticado, lease/retry e recuperação.

**Tarefas**
- [ ] F28-01: Detalhar regras, casos extremos, critérios BDD e contrato; resolver pendências relevantes.
- [ ] F28-02: Implementar migração/modelo e constraints se aplicável; teste de domínio primeiro para cálculos.
- [ ] F28-03: Implementar caso de uso, segurança, persistência e endpoint/contrato quando aplicável.
- [ ] F28-04: Implementar interface/integrar tipos e estados quando aplicável; preservar protótipo.
- [ ] F28-05: Testar integração, concorrência e E2E conforme risco; atualizar docs e abrir PR.

**Aceitação:** Reexecução segura, leases e retries. Evidência de teste e DoD obrigatórios.

## F29 — PWA

**Marco:** v0.8.0 · **Dependências:** F01,F02,F26 · **Prioridade:** Should Have (obrigatório até v1)

**História:** Como proprietário, quero utilizar pwa para atender ao escopo: Manifest, instalação, online obrigatório, cache estático.

**Especificação:** Manifest, SW estático, página offline, instalação e logout.

**Tarefas**
- [ ] F29-01: Detalhar regras, casos extremos, critérios BDD e contrato; resolver pendências relevantes.
- [ ] F29-02: Implementar migração/modelo e constraints se aplicável; teste de domínio primeiro para cálculos.
- [ ] F29-03: Implementar caso de uso, segurança, persistência e endpoint/contrato quando aplicável.
- [ ] F29-04: Implementar interface/integrar tipos e estados quando aplicável; preservar protótipo.
- [ ] F29-05: Testar integração, concorrência e E2E conforme risco; atualizar docs e abrir PR.

**Aceitação:** Nenhum dado financeiro persistido no SW. Evidência de teste e DoD obrigatórios.

## F30 — Backup/exportação

**Marco:** v0.9.0 · **Dependências:** F03,F08 · **Prioridade:** Must Have

**História:** Como proprietário, quero utilizar backup/exportação para atender ao escopo: pg_dump, age, R2, restore, ZIP JSON versionado.

**Especificação:** Dump age/R2, retenção, restore mensal, export estruturado.

**Tarefas**
- [ ] F30-01: Detalhar regras, casos extremos, critérios BDD e contrato; resolver pendências relevantes.
- [ ] F30-02: Implementar migração/modelo e constraints se aplicável; teste de domínio primeiro para cálculos.
- [ ] F30-03: Implementar caso de uso, segurança, persistência e endpoint/contrato quando aplicável.
- [ ] F30-04: Implementar interface/integrar tipos e estados quando aplicável; preservar protótipo.
- [ ] F30-05: Testar integração, concorrência e E2E conforme risco; atualizar docs e abrir PR.

**Aceitação:** Restore testado; exportação sem credenciais. Evidência de teste e DoD obrigatórios.

## F31 — Hardening

**Marco:** v0.9.0 · **Dependências:** F01,F28,F29,F30 · **Prioridade:** Must Have

**História:** Como proprietário, quero utilizar hardening para atender ao escopo: Testes de segurança, memória, performance, observabilidade e deploy.

**Especificação:** Medir p95/heap, segurança, incident runbooks, smoke, CI e quotas.

**Tarefas**
- [ ] F31-01: Detalhar regras, casos extremos, critérios BDD e contrato; resolver pendências relevantes.
- [ ] F31-02: Implementar migração/modelo e constraints se aplicável; teste de domínio primeiro para cálculos.
- [ ] F31-03: Implementar caso de uso, segurança, persistência e endpoint/contrato quando aplicável.
- [ ] F31-04: Implementar interface/integrar tipos e estados quando aplicável; preservar protótipo.
- [ ] F31-05: Testar integração, concorrência e E2E conforme risco; atualizar docs e abrir PR.

**Aceitação:** Riscos impeditivos resolvidos; smoke e restauração aprovados. Evidência de teste e DoD obrigatórios.

## F32 — Release

**Marco:** v1.0.0 · **Dependências:** F01–F31 · **Prioridade:** Must Have

**História:** Como proprietário, quero utilizar release para atender ao escopo: Documentação, demonstração fictícia, auditoria Git e publicação.

**Especificação:** Revisar histórico Git e licença, demo fictícia, release e deploy autorizado.

**Tarefas**
- [ ] F32-01: Detalhar regras, casos extremos, critérios BDD e contrato; resolver pendências relevantes.
- [ ] F32-02: Implementar migração/modelo e constraints se aplicável; teste de domínio primeiro para cálculos.
- [ ] F32-03: Implementar caso de uso, segurança, persistência e endpoint/contrato quando aplicável.
- [ ] F32-04: Implementar interface/integrar tipos e estados quando aplicável; preservar protótipo.
- [ ] F32-05: Testar integração, concorrência e E2E conforme risco; atualizar docs e abrir PR.

**Aceitação:** Todos critérios v1 e revisão de privacidade aprovados. Evidência de teste e DoD obrigatórios.
