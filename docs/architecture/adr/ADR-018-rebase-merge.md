# ADR-018 — Rebase and merge

**Status:** aprovado pelo proprietário em 2026-12-31. Substitui apenas "PR squash" do ADR-010; o restante continua válido.

## Contexto
O squash junta cada PR em um único commit e apaga da `main` as etapas do trabalho. O proprietário quer commits pequenos preservados no histórico.

## Alternativas consideradas
Manter squash; merge commit, que preserva os commits mas deixa o histórico não linear.

## Decisão
Integrar PRs com Rebase and merge. Cada commit é uma mudança lógica, segue Conventional Commits e compila sozinho.

## Consequências
Histórico linear e detalhado, útil para `git bisect` e para o CHANGELOG. Reverter uma entrega inteira exige reverter vários commits. Os hashes mudam ao entrar na `main`: excluir a branch após o merge.

## Revisão
Alterações materiais exigem novo ADR com justificativa, testes e aprovação do proprietário. Não reescrever histórico da decisão.
