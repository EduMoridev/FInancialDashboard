# ADR-013 — Backup independente

**Status:** aprovado em planejamento; validação prática pendente quando aplicável.

## Contexto
Projeto pessoal, portfólio, custo reduzido e integridade financeira; requisitos no DECISION_REGISTER.

## Alternativas consideradas
Somente snapshot provedor.

## Decisão
pg_dump + age + R2 + SHA-256, retenção 7/4/12, export JSON.

## Consequências
Restore verificável; chave segura e quota a validar.

## Revisão
Alterações materiais exigem novo ADR com justificativa, testes e aprovação do proprietário. Não reescrever histórico da decisão.
