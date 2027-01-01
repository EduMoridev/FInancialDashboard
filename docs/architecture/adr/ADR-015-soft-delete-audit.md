# ADR-015 — Lixeira e auditoria

**Status:** aprovado em planejamento; validação prática pendente quando aplicável.

## Contexto
Projeto pessoal, portfólio, custo reduzido e integridade financeira; requisitos no DECISION_REGISTER.

## Alternativas consideradas
Hard delete de ledger.

## Decisão
Soft delete indefinido, purge de recuperabilidade, compensações e trilha mínima.

## Consequências
Preserva histórico e permite recuperação; política temporal a detalhar.

## Revisão
Alterações materiais exigem novo ADR com justificativa, testes e aprovação do proprietário. Não reescrever histórico da decisão.
