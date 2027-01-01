# Critérios de aceitação

Todos são planejados; execução e evidência serão registradas no PR correspondente.

## Matriz financeira e de segurança

| ID | Given/When (cenário) | Then (resultado) |
|---|---|---|
| T-001 | Transferência BRL 500 sem tarifa | Patrimônio total igual; débito/crédito balanceados |
| T-002 | BRL 100 em 3 parcelas | 33,34 + 33,33 + 33,33; soma exata |
| T-003 | Pagamento parcial multi-conta | Saldos, restante e estados corretos |
| T-004 | Pagamento maior que devido | 422 e nenhum posting |
| T-005 | Reenvio idempotente | Um pagamento; payload diferente 409 |
| T-006 | Falha no meio da transferência | Rollback integral |
| T-007 | Excluir transação paga | Compensação, lixeira e auditoria |
| T-008 | Restaurar | Novo journal válido e efeitos restaurados |
| T-009 | Atualizar cotação | Histórico estável, saldo atual atualizado |
| T-010 | Pagar fatura | Consumo não duplicado; passivo reduzido |
| T-011 | Rollover | Mesmo passivo; juros separados |
| T-012 | Aporte acima saldo livre | Suspender e alertar |
| T-013 | Recorrência dia 31 | Fevereiro último dia, março 31 |
| T-014 | Job repetido | Ocorrência única |
| T-015 | CSV repetido | Candidatos detectados e revisão |
| T-016 | Renda zero | Indicador indisponível |
| T-017 | Arquivar conta com saldo | Rejeitar |
| T-018 | Acesso de outro usuário | Negar, sem vazamento |
| T-019 | Simulação | Nenhum saldo real alterado |
| T-020 | Sobra orçamento | Acumular somente positiva; teto configurável |
| T-021 | Reservas simultâneas | Sem dupla alocação |
| T-022 | Amortização antecipada | Cronograma futuro versionado, principal correto |
| T-023 | Compra internacional | Valor original e taxa/final preservados |
| T-024 | Valorização não realizada | Patrimônio muda, caixa não |
| T-025 | Suspensão de dias | Jobs recuperados sem duplicar |
| T-026 | Google não autorizado | Login negado |
| T-027 | Reset token expirado/reutilizado | Negar; sessão protegida |
| T-028 | Upload acima limite/malformado | Rejeitar sem gravar movimentos |
| T-029 | Restore isolado | Schema, saldos e journals reconciliados |
| T-030 | Logout e PWA | Cache privado removido e API bloqueada offline |
| T-031 | Saldo negativo e cheque especial | Passivo contado uma vez |
| T-032 | Silêncio e atraso de e-mail | Adiar/registrar; central sem duplicata |
| T-033 | Alterar orçamento passado | Confirmação e recálculo cadeia mensal |
| T-034 | Fechamento no limite do ciclo | Fatura determinística; regra versionada |
| T-035 | SAC/Price taxa zero | Divisão principal exata; última parcela ajustada |
| T-036 | Exportação completa | Manifest/checksums, sem credenciais |
| T-037 | Transferência entre moedas | Journal BRL equilibrado; montantes originais |
| T-038 | Duas liquidações concorrentes | Não exceder obrigação |
| T-039 | CSV anterior à abertura | Conciliação sem duplicar saldo |
| T-040 | Dashboard filtro por período/conta | Coerência com ledger e visão selecionada |

## Aceitação por feature

- **F01 — Foundation:** Estrutura reproduzível; builds e health checks aprovados. Cumprir Definition of Done e regras de negócio associadas.
- **F02 — Identidade:** Cadastro público bloqueado; sessão revogável; propriedade validada. Cumprir Definition of Done e regras de negócio associadas.
- **F03 — Money e Ledger:** Débito=crédito em BRL; operações atômicas e reversíveis. Cumprir Definition of Done e regras de negócio associadas.
- **F04 — Contas:** Saldo derivado; negativos alertados; arquivo somente saldo zero. Cumprir Definition of Done e regras de negócio associadas.
- **F05 — Categorias:** Hierarquia sem ciclos; classificação por proprietário. Cumprir Definition of Done e regras de negócio associadas.
- **F06 — Transações:** Pagamento parcial atualiza saldo e estado; datas independentes. Cumprir Definition of Done e regras de negócio associadas.
- **F07 — Transferências:** Uma operação atômica; sem receita/despesa convencional. Cumprir Definition of Done e regras de negócio associadas.
- **F08 — Lixeira e auditoria:** Saldo reconciliável após reversão; recuperação indefinida. Cumprir Definition of Done e regras de negócio associadas.
- **F09 — Dashboard básico:** Agregados coerentes e filtráveis. Cumprir Definition of Done e regras de negócio associadas.
- **F10 — Cartões:** Limite considera total não quitado; ciclo determinístico. Cumprir Definition of Done e regras de negócio associadas.
- **F11 — Parcelas:** Soma exata e distribuição de centavos. Cumprir Definition of Done e regras de negócio associadas.
- **F12 — Faturas:** Sem passivo/despesa duplicados; juros distintos. Cumprir Definition of Done e regras de negócio associadas.
- **F13 — Câmbio:** Cotação histórica estável e valor atual com data de referência. Cumprir Definition of Done e regras de negócio associadas.
- **F14 — Importação:** Confirmação atômica/idempotente; excluir CSV bruto. Cumprir Definition of Done e regras de negócio associadas.
- **F15 — Orçamentos:** Realizado e comprometido sem duplicar; alerta não bloqueia. Cumprir Definition of Done e regras de negócio associadas.
- **F16 — Metas:** Sem dupla reserva; saldo livre exclui reservas. Cumprir Definition of Done e regras de negócio associadas.
- **F17 — Emergência:** Histórico de retirada preservado. Cumprir Definition of Done e regras de negócio associadas.
- **F18 — Investimentos:** Valorização não vira receita de caixa; aporte é transferência. Cumprir Definition of Done e regras de negócio associadas.
- **F19 — Recorrências:** Ocorrências pendentes únicas; dia 31 preservado. Cumprir Definition of Done e regras de negócio associadas.
- **F20 — Dívidas:** Passivo único; principal separado de juros. Cumprir Definition of Done e regras de negócio associadas.
- **F21 — Amortização:** Saldo devedor correto; arredondamento final exato. Cumprir Definition of Done e regras de negócio associadas.
- **F22 — Dashboard completo:** Indicadores reconciliados, preferências persistidas. Cumprir Definition of Done e regras de negócio associadas.
- **F23 — Calendário:** Eventos derivados sem duplicação. Cumprir Definition of Done e regras de negócio associadas.
- **F24 — Previsão e simulação:** Sem mudar saldo real até conversão explícita. Cumprir Definition of Done e regras de negócio associadas.
- **F25 — Relatórios PDF:** PDF coerente com filtros e dados da API. Cumprir Definition of Done e regras de negócio associadas.
- **F26 — Pesquisa e UX:** Mobile e teclado acessíveis; operações em massa seguras. Cumprir Definition of Done e regras de negócio associadas.
- **F27 — Notificações:** Deduplicação e fallback interno; atraso explícito. Cumprir Definition of Done e regras de negócio associadas.
- **F28 — Jobs:** Reexecução segura, leases e retries. Cumprir Definition of Done e regras de negócio associadas.
- **F29 — PWA:** Nenhum dado financeiro persistido no SW. Cumprir Definition of Done e regras de negócio associadas.
- **F30 — Backup/exportação:** Restore testado; exportação sem credenciais. Cumprir Definition of Done e regras de negócio associadas.
- **F31 — Hardening:** Riscos impeditivos resolvidos; smoke e restauração aprovados. Cumprir Definition of Done e regras de negócio associadas.
- **F32 — Release:** Todos critérios v1 e revisão de privacidade aprovados. Cumprir Definition of Done e regras de negócio associadas.

## Gate V1.0

- [ ] Todas features F01–F32 aprovadas; cenários críticos E2E executados.
- [ ] Segurança, propriedade, CSRF, sessões, backups/restore, export e cache testados.
- [ ] Render, proxy, memória, jobs externos e Gmail validados ou limitação explicitamente aprovada.
- [ ] CSVs de seis instituições testados com exemplos anonimizados; interface alinhada ao protótipo.
- [ ] Histórico Git revisado, nenhuma credencial/dado real; licença e canal de segurança definidos.
- [ ] Release documentada, deploy autorizado, smoke tests verdes.
