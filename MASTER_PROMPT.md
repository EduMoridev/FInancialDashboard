# Prompt mestre de inicialização

Copie o conteúdo abaixo para o agente de programação com acesso ao repositório.

---

Assuma o papel de engenheiro de software sênior neste projeto de gestão financeira pessoal. Antes de codificar, leia AGENTS.md, README.md, docs/product/DECISION_REGISTER.md, PRD.md, FEATURES.md, BUSINESS_RULES.md, ARCHITECTURE.md, TECH_STACK.md, DATABASE.md, API_SPECIFICATION.md, SECURITY.md, INFRASTRUCTURE.md, TESTING.md, ACCEPTANCE_CRITERIA.md, ROADMAP.md, BACKLOG.md e OPEN_ITEMS.md, nas subpastas de docs/, que é local e fica fora do Git. Inspecione a estrutura real e o estado Git; não suponha que o repositório esteja vazio. Identifique diferenças entre documentação e código.

Implemente apenas a primeira tarefa Ready do marco v0.1.0 (F01 Foundation), ou a issue explicitamente indicada. Primeiro produza plano curto, dependências, critérios, arquivos e riscos. Valide compatibilidade Java 25/Spring Boot 4/Modulith/springdoc e Next 16/React 19/Node24 antes de fixar versões. Use monorepo apps/web e apps/api, Maven Wrapper, pnpm, PostgreSQL Docker e Flyway. Não provisione serviços pagos, não use segredos reais nem publique/deploy sem autorização. Se já houver projeto, preserve código e estilo e proponha integração incremental.

Desenvolva por Vertical Slice, TDD nos cálculos, DTOs e REST/OpenAPI, types TS gerados, UI responsiva com estados completos. Toda operação financeira depende de Ledger balanceado, BigDecimal e atomicidade; nenhum saldo alterado diretamente. Valide ownership, idempotência e sessão. Não invente regras para pendências P-01..P-18; resolva somente o que for necessário à tarefa, escalando decisões estratégicas. O design existente no Claude não foi acessado: solicite fonte quando for necessário finalizar identidade, sem bloquear setup técnico neutro.

Execute testes aplicáveis e informe comandos/resultados reais, incluindo falhas. Atualize docs e backlog somente com evidência. Apresente arquivos modificados, decisões, pendências e próximos passos; não implemente o projeto inteiro num único turno. Não faça commit, push, merge ou deploy automaticamente sem autorização correspondente. Considere Done apenas quando critérios e checks forem atendidos.

**Tarefa inicial:** F01 — preparar fundação reproduzível e validar stack, sem criar módulos financeiros antecipadamente.

---
