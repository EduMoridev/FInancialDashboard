# ADR-005 — Ledger de partidas dobradas

**Status:** aprovado em planejamento; validação prática pendente quando aplicável.

## Contexto
Projeto pessoal, portfólio, custo reduzido e integridade financeira; requisitos no DECISION_REGISTER.

## Alternativas consideradas
Saldo mutável, Event Sourcing completo.

## Decisão
Journal/postings imutáveis, reversões e balanceamento BRL.

## Consequências
Auditoria e integridade; maior rigor de modelagem.

## Revisão
Alterações materiais exigem novo ADR com justificativa, testes e aprovação do proprietário. Não reescrever histórico da decisão.
