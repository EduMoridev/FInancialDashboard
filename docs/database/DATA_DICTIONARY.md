# Dicionário de dados

Modelo lógico proposto, campos comuns e convenções em [DATABASE.md](DATABASE.md). `?` indica nullable. Os tipos abreviados seguem PostgreSQL; validar FKs, escalas e invariantes por migração.

## `users` — identity

| Campo | Tipo / definição |
|---|---|
| `name` | varchar(120) |
| `email` | varchar(255) |
| `password_hash` | varchar(255)? |
| `status` | varchar(30) |
| `email_verified_at` | timestamptz? |

**Restrições:** email normalizado único; senha nullable para Google; status ativo/ bloqueado.

## `user_settings` — identity

| Campo | Tipo / definição |
|---|---|
| `locale` | varchar(10) |
| `timezone` | varchar(50) |
| `theme` | varchar(20) |
| `base_currency` | char(3) |
| `idle_minutes` | int |
| `home_route` | varchar(100) |

**Restrições:** PK(user_id); idle_minutes entre 5 e 240; BRL padrão; timezone America/Sao_Paulo. Implementado: `idle_minutes`; os demais entram com a feature que os usar.

## `auth_identities` — identity

| Campo | Tipo / definição |
|---|---|
| `provider` | varchar(30) |
| `subject` | varchar(255) |
| `verified_email` | varchar(255)? |

**Restrições:** UNIQUE(provider,subject); UNIQUE(user_id,provider); vinculação segura; `verified_email` obrigatório no Google.

## `password_reset_tokens` — identity

| Campo | Tipo / definição |
|---|---|
| `token_hash` | varchar(255) |
| `expires_at` | timestamptz |

**Restrições:** PK(user_id), um por usuário; hash único; uso único garantido por exclusão ao usar, sem `used_at`.

## `login_attempts` — identity

| Campo | Tipo / definição |
|---|---|
| `email` | text |
| `origin` | text |
| `attempts` | int |
| `window_start` | timestamptz |

**Restrições:** PK(email,origin); limite de login persistido; linhas com mais de 15 minutos são apagadas.

## `spring_session / spring_session_attributes` — identity

| Campo | Tipo / definição |
|---|---|
| `schema` | oficial Spring Session JDBC |

**Restrições:** migração compatível, expiração e revogação.

## `currencies` — exchange

| Campo | Tipo / definição |
|---|---|
| `code` | char(3) |
| `name` | varchar(120) |
| `minor_units` | int |
| `enabled` | boolean |

**Restrições:** PK code; catálogo global; escala validada.

## `exchange_rates` — exchange

| Campo | Tipo / definição |
|---|---|
| `base_code` | char(3) |
| `quote_code` | char(3) |
| `effective_date` | date |
| `rate` | numeric(30,15) |
| `provider` | varchar(80) |
| `fetched_at` | timestamptz |

**Restrições:** UNIQUE(base_code,quote_code,effective_date,provider); rate > 0.

## `exchange_rate_snapshots` — exchange

| Campo | Tipo / definição |
|---|---|
| `base_code` | char(3) |
| `quote_code` | char(3) |
| `effective_date` | date |
| `rate` | numeric(30,15) |
| `provider` | varchar(80) |
| `manual` | boolean |

**Restrições:** imutável; rate > 0; referência de operação.

## `fx_adjustments` — exchange

| Campo | Tipo / definição |
|---|---|
| `journal_entry_id` | uuid |
| `snapshot_id` | uuid |
| `reason` | text |

**Restrições:** FK journal/snapshot; natureza realizada ou avaliação.

## `financial_institutions` — account

| Campo | Tipo / definição |
|---|---|
| `name` | varchar(120) |
| `code` | varchar(50) |
| `active` | boolean |

**Restrições:** catálogo global; code único.

## `ledger_accounts` — ledger

| Campo | Tipo / definição |
|---|---|
| `code` | varchar(80) |
| `name` | varchar(150) |
| `type` | varchar(30) |
| `currency_code` | char(3) |
| `active` | boolean |

**Restrições:** moeda única por conta; UNIQUE(user_id,code); ASSET/LIABILITY/EQUITY/INCOME/EXPENSE.

## `journal_entries` — ledger

| Campo | Tipo / definição |
|---|---|
| `business_date` | date |
| `source_type` | varchar(40) |
| `source_id` | uuid |
| `correlation_id` | uuid |
| `reversal_of` | uuid? |
| `memo` | text? |
| `posted_at` | timestamptz |

**Restrições:** referência original; imutável; publicação balanceada; idempotência por operação; origem não é única (editar estorna e relança).

## `ledger_postings` — ledger

| Campo | Tipo / definição |
|---|---|
| `journal_entry_id` | uuid |
| `ledger_account_id` | uuid |
| `side` | varchar(6) |
| `amount` | numeric(24,8) |
| `currency_code` | char(3) |
| `amount_brl` | numeric(24,8) |
| `fx_snapshot_id` | uuid? |

**Restrições:** FKs por proprietário; side DEBIT/CREDIT; montantes positivos; soma balanceada.

## `accounts` — account

| Campo | Tipo / definição |
|---|---|
| `ledger_account_id` | uuid |
| `institution_id` | uuid? |
| `name` | varchar(100) |
| `type` | varchar(30) |
| `currency_code` | char(3) |
| `opening_balance` | numeric(24,8) |
| `opening_date` | date |
| `color` | varchar(20)? |
| `icon` | varchar(50)? |
| `status` | varchar(30) |
| `archived_at` | timestamptz? |

**Restrições:** UNIQUE(ledger_account_id); abertura já no ledger; arquivo saldo zero.

## `categories` — category

| Campo | Tipo / definição |
|---|---|
| `parent_id` | uuid? |
| `name` | varchar(100) |
| `type` | varchar(30) |
| `color` | varchar(20)? |
| `icon` | varchar(50)? |
| `archived_at` | timestamptz? |

**Restrições:** árvore acíclica; mesmo proprietário; nome único no mesmo nível/tipo.

## `transactions` — transaction

| Campo | Tipo / definição |
|---|---|
| `category_id` | uuid? |
| `default_account_id` | uuid? |
| `title` | varchar(150) |
| `description` | text? |
| `counterparty` | varchar(150)? |
| `type` | varchar(30) |
| `amount` | numeric(24,8) |
| `currency_code` | char(3) |
| `fx_snapshot_id` | uuid? |
| `transaction_date` | date |
| `due_date` | date? |
| `payment_method` | varchar(30)? |
| `source` | varchar(30) |
| `recurrence_id` | uuid? |
| `parent_transaction_id` | uuid? |
| `cancelled_at` | timestamptz? |
| `deleted_at` | timestamptz? |

**Restrições:** amount > 0; estados derivados; categoria e conta próprias.

## `payments` — transaction

| Campo | Tipo / definição |
|---|---|
| `transaction_id` | uuid |
| `account_id` | uuid |
| `journal_entry_id` | uuid |
| `amount` | numeric(24,8) |
| `currency_code` | char(3) |
| `settled_amount` | numeric(24,8) |
| `fx_snapshot_id` | uuid? |
| `payment_date` | date |
| `reversed_at` | timestamptz? |

**Restrições:** montante pago na moeda da conta e liquidado na moeda da obrigação; FK journal única; <= saldo restante.

## `transfers` — transfer

| Campo | Tipo / definição |
|---|---|
| `source_account_id` | uuid |
| `target_account_id` | uuid |
| `source_amount` | numeric(24,8) |
| `target_amount` | numeric(24,8) |
| `fx_snapshot_id` | uuid? |
| `journal_entry_id` | uuid |
| `transfer_date` | date |
| `fee_amount` | numeric(24,8)? |
| `deleted_at` | timestamptz? |

**Restrições:** origem != destino; journal único; ambas moedas via contas.

## `credit_cards` — creditcard

| Campo | Tipo / definição |
|---|---|
| `institution_id` | uuid? |
| `ledger_account_id` | uuid |
| `payment_account_id` | uuid |
| `name` | varchar(100) |
| `credit_limit` | numeric(24,8) |
| `currency_code` | char(3) |
| `status` | varchar(30) |

**Restrições:** limite >= 0; passivo único; conta pagadora própria.

## `card_billing_rules` — creditcard

| Campo | Tipo / definição |
|---|---|
| `credit_card_id` | uuid |
| `closing_day` | int |
| `due_day` | int |
| `effective_from` | date |
| `business_day_rule` | varchar(30) |

**Restrições:** dias 1–31; UNIQUE(card,effective_from).

## `card_purchases` — creditcard

| Campo | Tipo / definição |
|---|---|
| `credit_card_id` | uuid |
| `category_id` | uuid? |
| `title` | varchar(150) |
| `description` | text? |
| `counterparty` | varchar(150)? |
| `purchase_date` | date |
| `original_amount` | numeric(24,8) |
| `original_currency` | char(3) |
| `billed_amount` | numeric(24,8) |
| `fx_snapshot_id` | uuid? |
| `installment_count` | int |
| `journal_entry_id` | uuid |
| `deleted_at` | timestamptz? |

**Restrições:** total positivo; moeda faturada do cartão; soma parcelas exata.

## `credit_card_invoices` — creditcard

| Campo | Tipo / definição |
|---|---|
| `credit_card_id` | uuid |
| `billing_rule_id` | uuid |
| `cycle_start` | date |
| `cycle_end` | date |
| `closing_date` | date |
| `due_date` | date |
| `closed_at` | timestamptz? |

**Restrições:** UNIQUE(card,cycle_start); ciclo sem sobreposição; saldo derivado.

## `installments` — creditcard

| Campo | Tipo / definição |
|---|---|
| `purchase_id` | uuid |
| `invoice_id` | uuid |
| `sequence` | int |
| `amount` | numeric(24,8) |
| `due_date` | date |

**Restrições:** UNIQUE(purchase,sequence); positivo.

## `invoice_payments` — creditcard

| Campo | Tipo / definição |
|---|---|
| `invoice_id` | uuid |
| `account_id` | uuid |
| `journal_entry_id` | uuid |
| `amount` | numeric(24,8) |
| `settled_amount` | numeric(24,8) |
| `fx_snapshot_id` | uuid? |
| `payment_date` | date |
| `reversed_at` | timestamptz? |

**Restrições:** journal único; não ultrapassar obrigação salvo crédito explícito.

## `invoice_adjustments` — creditcard

| Campo | Tipo / definição |
|---|---|
| `invoice_id` | uuid |
| `source_invoice_id` | uuid? |
| `adjustment_type` | varchar(30) |
| `amount` | numeric(24,8) |
| `journal_entry_id` | uuid? |
| `effective_date` | date |

**Restrições:** rollover idempotente e vinculado a origem; juros têm journal.

## `card_refunds` — creditcard

| Campo | Tipo / definição |
|---|---|
| `purchase_id` | uuid |
| `invoice_id` | uuid? |
| `account_id` | uuid? |
| `amount` | numeric(24,8) |
| `journal_entry_id` | uuid |
| `refund_date` | date |

**Restrições:** compensatório; evitar estorno excessivo.

## `budget_rules` — budget

| Campo | Tipo / definição |
|---|---|
| `method` | varchar(20) |
| `base_amount` | numeric(24,8)? |
| `income_percentage` | numeric(12,6)? |
| `income_basis` | varchar(30) |
| `manual_income` | numeric(24,8)? |
| `carry_cap` | numeric(24,8)? |
| `effective_from` | date |

**Restrições:** vigência; fixo ou percentual; não sobrepor regra geral.

## `budget_periods` — budget

| Campo | Tipo / definição |
|---|---|
| `budget_rule_id` | uuid |
| `month` | date |
| `base_limit` | numeric(24,8) |
| `carry_in` | numeric(24,8) |
| `calculated_at` | timestamptz |

**Restrições:** UNIQUE(user_id,month); mês no dia 1; derivado/recalculável.

## `budget_thresholds` — budget

| Campo | Tipo / definição |
|---|---|
| `budget_rule_id` | uuid |
| `percentage` | numeric(12,6) |

**Restrições:** único por regra/percentual; positivo.

## `budget_adjustments` — budget

| Campo | Tipo / definição |
|---|---|
| `budget_period_id` | uuid |
| `amount` | numeric(24,8) |
| `reason` | text |

**Restrições:** auditar ajuste; recálculo posterior.

## `budget_alerts` — budget

| Campo | Tipo / definição |
|---|---|
| `budget_period_id` | uuid |
| `threshold_id` | uuid |
| `triggered_at` | timestamptz |

**Restrições:** deduplicação por período/limiar.

## `goals` — goal

| Campo | Tipo / definição |
|---|---|
| `name` | varchar(120) |
| `type` | varchar(30) |
| `status` | varchar(30) |
| `target_amount` | numeric(24,8) |
| `currency_code` | char(3) |
| `target_date` | date? |
| `planned_monthly_amount` | numeric(24,8) |

**Restrições:** objetivo > 0; aporte >= 0.

## `goal_allocations` — goal

| Campo | Tipo / definição |
|---|---|
| `goal_id` | uuid |
| `account_id` | uuid |
| `reserved_amount` | numeric(24,8) |

**Restrições:** UNIQUE(goal,account); >=0; conciliar com movements; locks.

## `goal_movements` — goal

| Campo | Tipo / definição |
|---|---|
| `goal_id` | uuid |
| `account_id` | uuid |
| `transfer_id` | uuid? |
| `type` | varchar(30) |
| `amount` | numeric(24,8) |
| `movement_date` | date |
| `justification` | text? |

**Restrições:** aporte/retirada/liberação; emergência exige justificativa.

## `goal_contribution_plans` — goal

| Campo | Tipo / definição |
|---|---|
| `goal_id` | uuid |
| `account_id` | uuid |
| `amount` | numeric(24,8) |
| `anchor_day` | int |
| `next_date` | date |
| `enabled` | boolean |

**Restrições:** uma regra por meta inicialmente; fonte explícita.

## `debts` — debt

| Campo | Tipo / definição |
|---|---|
| `ledger_account_id` | uuid? |
| `credit_card_id` | uuid? |
| `account_id` | uuid? |
| `creditor` | varchar(150) |
| `type` | varchar(30) |
| `principal` | numeric(24,8) |
| `currency_code` | char(3) |
| `rate` | numeric(30,15)? |
| `amortization_type` | varchar(20) |
| `start_date` | date |
| `status` | varchar(30) |

**Restrições:** referência a passivo existente quando cartão/cheque especial; não duplicar.

## `debt_schedules` — debt

| Campo | Tipo / definição |
|---|---|
| `debt_id` | uuid |
| `revision` | int |
| `effective_from` | date |
| `reason` | text? |

**Restrições:** UNIQUE(debt,revision); histórico.

## `debt_installments` — debt

| Campo | Tipo / definição |
|---|---|
| `schedule_id` | uuid |
| `sequence` | int |
| `due_date` | date |
| `principal` | numeric(24,8) |
| `interest` | numeric(24,8) |
| `fees` | numeric(24,8) |

**Restrições:** UNIQUE(schedule,sequence); valores >=0.

## `debt_payments` — debt

| Campo | Tipo / definição |
|---|---|
| `installment_id` | uuid |
| `account_id` | uuid |
| `journal_entry_id` | uuid |
| `payment_date` | date |
| `principal` | numeric(24,8) |
| `interest` | numeric(24,8) |
| `fees` | numeric(24,8) |

**Restrições:** composição explícita; journal único.

## `debt_amortizations` — debt

| Campo | Tipo / definição |
|---|---|
| `debt_id` | uuid |
| `account_id` | uuid |
| `journal_entry_id` | uuid |
| `amount` | numeric(24,8) |
| `method` | varchar(30) |
| `new_schedule_id` | uuid |
| `payment_date` | date |

**Restrições:** versão futura; sem duplicar pagamentos.

## `investment_allocations` — investment

| Campo | Tipo / definição |
|---|---|
| `account_id` | uuid |
| `asset_class` | varchar(30) |
| `amount` | numeric(24,8) |
| `valuation_date` | date |

**Restrições:** classes aprovadas; conciliar total com valuation.

## `investment_valuations` — investment

| Campo | Tipo / definição |
|---|---|
| `account_id` | uuid |
| `valuation_date` | date |
| `market_value` | numeric(24,8) |
| `journal_entry_id` | uuid? |

**Restrições:** histórico; diferença patrimonial não realizada.

## `investment_returns` — investment

| Campo | Tipo / definição |
|---|---|
| `account_id` | uuid |
| `transaction_id` | uuid? |
| `journal_entry_id` | uuid |
| `amount` | numeric(24,8) |
| `realized_date` | date |

**Restrições:** conciliar com ganho já reconhecido.

## `recurrence_rules` — recurrence

| Campo | Tipo / definição |
|---|---|
| `template` | jsonb |
| `frequency` | varchar(30) |
| `interval_count` | int |
| `interval_unit` | varchar(20) |
| `anchor_day` | int? |
| `start_date` | date |
| `end_date` | date? |
| `generation_lead_days` | int |
| `enabled` | boolean |

**Restrições:** template validado; interval_count>0; âncora 1–31.

## `recurrence_occurrences` — recurrence

| Campo | Tipo / definição |
|---|---|
| `rule_id` | uuid |
| `logical_date` | date |
| `transaction_id` | uuid? |
| `status` | varchar(30) |

**Restrições:** UNIQUE(rule,logical_date); transaction única.

## `recurrence_exceptions` — recurrence

| Campo | Tipo / definição |
|---|---|
| `rule_id` | uuid |
| `logical_date` | date |
| `override_data` | jsonb |
| `skipped` | boolean |

**Restrições:** UNIQUE(rule,logical_date).

## `import_profiles` — importing

| Campo | Tipo / definição |
|---|---|
| `institution_id` | uuid? |
| `format_version` | varchar(50) |
| `mapping` | jsonb |
| `parser_key` | varchar(60) |

**Restrições:** versão e mapeamento validados.

## `import_batches` — importing

| Campo | Tipo / definição |
|---|---|
| `account_id` | uuid |
| `profile_id` | uuid |
| `content_hash` | varchar(64) |
| `status` | varchar(30) |
| `confirmed_at` | timestamptz? |

**Restrições:** confirmação idempotente; sem CSV bruto após confirmar.

## `import_items` — importing

| Campo | Tipo / definição |
|---|---|
| `batch_id` | uuid |
| `row_number` | int |
| `external_id` | varchar(255)? |
| `fingerprint` | varchar(64) |
| `normalized_data` | jsonb |
| `resolution` | varchar(30) |
| `transaction_id` | uuid? |

**Restrições:** UNIQUE(batch,row_number); revisão obrigatória em candidatos.

## `import_matches` — importing

| Campo | Tipo / definição |
|---|---|
| `item_id` | uuid |
| `candidate_type` | varchar(30) |
| `candidate_id` | uuid |
| `score` | numeric(8,5)? |
| `decision` | varchar(30) |

**Restrições:** validar propriedade do candidato.

## `categorization_rules` — importing

| Campo | Tipo / definição |
|---|---|
| `category_id` | uuid |
| `pattern` | varchar(255) |
| `match_type` | varchar(30) |
| `priority` | int |
| `enabled` | boolean |

**Restrições:** ordem determinística; não executar regex insegura.

## `forecast_scenarios` — forecast

| Campo | Tipo / definição |
|---|---|
| `name` | varchar(100) |
| `scenario_type` | varchar(30) |
| `assumptions` | jsonb |
| `horizon_days` | int |

**Restrições:** 1–365; sem escrita no ledger.

## `simulations` — forecast

| Campo | Tipo / definição |
|---|---|
| `scenario_id` | uuid? |
| `name` | varchar(100) |
| `status` | varchar(30) |
| `converted_at` | timestamptz? |

**Restrições:** conversão explícita idempotente.

## `simulation_items` — forecast

| Campo | Tipo / definição |
|---|---|
| `simulation_id` | uuid |
| `event_date` | date |
| `amount` | numeric(24,8) |
| `currency_code` | char(3) |
| `payload` | jsonb |

**Restrições:** eventos hipotéticos.

## `dashboard_preferences` — dashboard

| Campo | Tipo / definição |
|---|---|
| `layout` | jsonb |
| `filters` | jsonb |
| `hidden_widgets` | jsonb |
| `privacy_mode` | boolean |

**Restrições:** UNIQUE(user_id); schema versionado.

## `net_worth_snapshots` — reporting

| Campo | Tipo / definição |
|---|---|
| `snapshot_date` | date |
| `assets_brl` | numeric(24,8) |
| `liabilities_brl` | numeric(24,8) |
| `fx_reference` | jsonb |

**Restrições:** UNIQUE(user_id,snapshot_date); recalcular se histórico mudar.

## `notifications` — notification

| Campo | Tipo / definição |
|---|---|
| `event_key` | varchar(255) |
| `type` | varchar(40) |
| `title` | varchar(150) |
| `message` | text |
| `read_at` | timestamptz? |
| `archived_at` | timestamptz? |
| `deleted_at` | timestamptz? |

**Restrições:** UNIQUE(user_id,event_key); sem segredo.

## `notification_preferences` — notification

| Campo | Tipo / definição |
|---|---|
| `channels` | jsonb |
| `thresholds` | jsonb |
| `lead_days` | jsonb |
| `quiet_start` | time? |
| `quiet_end` | time? |
| `summary_time` | time |

**Restrições:** UNIQUE(user_id); validar 7/3/1/0 e horários.

## `notification_deliveries` — notification

| Campo | Tipo / definição |
|---|---|
| `notification_id` | uuid |
| `channel` | varchar(30) |
| `status` | varchar(30) |
| `attempts` | int |
| `next_attempt_at` | timestamptz? |
| `sent_at` | timestamptz? |

**Restrições:** UNIQUE(notification,channel); retries limitados.

## `scheduled_jobs` — scheduling

| Campo | Tipo / definição |
|---|---|
| `job_type` | varchar(60) |
| `scheduled_at` | timestamptz |
| `started_at` | timestamptz? |
| `completed_at` | timestamptz? |
| `status` | varchar(30) |
| `attempts` | int |
| `next_attempt_at` | timestamptz? |
| `lease_until` | timestamptz? |
| `idempotency_key` | varchar(255) |
| `last_error` | text? |

**Restrições:** UNIQUE(idempotency_key); claims atômicos e lease.

## `idempotency_records` — shared

| Campo | Tipo / definição |
|---|---|
| `operation` | varchar(80) |
| `idempotency_key` | varchar(255) |
| `request_hash` | varchar(64) |
| `response_ref` | uuid? |

**Restrições:** UNIQUE(user_id,operation,idempotency_key); payload divergente 409; gravado na transação da operação, sem estado intermediário.

## `event_publications / outbox` — shared

| Campo | Tipo / definição |
|---|---|
| `event_id` | uuid |
| `event_type` | varchar(100) |
| `payload` | jsonb |
| `created_at` | timestamptz |
| `published_at` | timestamptz? |
| `attempts` | int |

**Restrições:** usar schema oficial Modulith ou outbox equivalente, não ambos redundantes.

## `audit_logs` — audit

| Campo | Tipo / definição |
|---|---|
| `entity_type` | varchar(60) |
| `entity_id` | uuid |
| `action` | varchar(40) |
| `previous_data` | jsonb? |
| `new_data` | jsonb? |
| `correlation_id` | uuid |
| `created_at` | timestamptz |

**Restrições:** append-only; sanitização; trilha mínima após purge.

## `rate_limit_counters` — security

| Campo | Tipo / definição |
|---|---|
| `key_hash` | varchar(64) |
| `window_start` | timestamptz |
| `count` | int |
| `expires_at` | timestamptz |

**Restrições:** chave única por janela; expiração; não guardar credenciais.
