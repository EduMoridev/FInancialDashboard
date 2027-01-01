# ADR-014 — E-mail e agendamentos

**Status:** aprovado em planejamento; validação prática pendente quando aplicável.

## Contexto
Projeto pessoal, portfólio, custo reduzido e integridade financeira; requisitos no DECISION_REGISTER.

## Alternativas consideradas
Resend produção sem domínio, ping contínuo.

## Decisão
Gmail pessoal condicionado, central fallback, jobs externos reais e recuperação.

## Consequências
SMTP/API e entrega precisam de spike; 2FA adiado.

## Revisão
Alterações materiais exigem novo ADR com justificativa, testes e aprovação do proprietário. Não reescrever histórico da decisão.
