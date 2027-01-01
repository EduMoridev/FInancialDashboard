# Registro de decisões aprovadas

Fonte: respostas do proprietário e decisões de engenharia aprovadas nas etapas 01–08. As decisões delegadas são identificadas na etapa 04. Este registro preserva o escopo; detalhes derivados e ressalvas estão nos documentos especializados.

## Etapa 01 — Produto

| Nº | Decisão |
|---|---|
| 1 | Exclusivamente pessoal |
| 2 | Projeto pessoal, escalabilidade posterior |
| 3 | Web + PWA instalável |
| 4 | Cadastro manual + importação de extratos |
| 5 | Usuário único |
| 6 | Múltiplas moedas com conversão automática |
| 7 | Dashboard, receitas/despesas, contas/carteiras, cartões/faturas, parcelamentos, recorrências, orçamentos mensais (refinado para limite geral na etapa 03), metas, reserva de emergência, dívidas/empréstimos, calendário, projeções, relatórios/comparativos, notificações/alertas |
| 8 | Escalabilidade futura, sem complexidade comercial inicial |

## Etapa 02 — Núcleo financeiro

| Nº | Decisão |
|---|---|
| 1 | Contas: corrente, poupança e investimentos |
| 2 | Saldo inicial informado manualmente |
| 3 | Saldo negativo permitido com alerta |
| 4 | Transferência vinculada, sem receita/despesa |
| 5 | Arquivamento preserva histórico |
| 6 | Transação: título, descrição, valor, moeda, data da transação, vencimento, categoria/subcategoria, conta/cartão, forma de pagamento, estabelecimento/destinatário |
| 7 | Estados: pendente, agendada, parcialmente paga, atrasada (ampliados na etapa 03) |
| 8 | Regime de caixa: data do pagamento |
| 9 | Categorias totalmente personalizáveis |
| 10 | Edição e exclusão livres na interface (exclusão lógica aprovada depois) |
| 11 | Cartão: nome, instituição, limite total, fechamento, vencimento e conta pagadora |
| 12 | Parcelamentos: visão integral e por parcela |
| 13 | Limite: descontar todas as compras não quitadas |
| 14 | Operações: pagamento integral/parcial e antecipação de parcelas |
| 15 | Fatura determinada automaticamente pela data e fechamento |
| 16 | Moeda principal BRL |
| 17 | Todas as moedas disponíveis na API |
| 18 | Cotação histórica nas transações e atual nos saldos |
| 19 | Atualização diária |
| 20 | Taxa bancária manual permitida |
| 21 | Importação CSV |
| 22 | Itaú, Nubank, Bradesco, Santander, Mercado Pago, Banco do Brasil |
| 23 | Prévia e confirmação |
| 24 | Alertar possíveis duplicatas e revisar manualmente |
| 25 | Categorização automática por regras e padrões de descrição |

## Etapa 03 — Planejamento

| Nº | Decisão |
|---|---|
| 26 | Efetivada e controle temporal independente |
| 27 | Pagamentos individuais, inclusive contas diferentes |
| 28 | Soft delete com lixeira recuperável |
| 29 | Conciliação manual ou lançamento de ajuste |
| 30 | Juros/multas como despesas adicionais vinculadas |
| 31 | Saldo de fatura parcial transferido à próxima, juros manuais |
| 32 | Conta só arquivada com saldo zerado |
| 33 | Estornos/reembolsos por lançamento compensatório |
| 34 | Orçamento geral mensal |
| 35 | Limite fixo ou percentual |
| 36 | Acumular orçamento não utilizado |
| 37 | Alertar sem impedir gastos |
| 38 | Limiares personalizados |
| 39 | Parcelas comprometem orçamento de cada mês |
| 40 | Meta: nome, objetivo, prazo, aporte mensal planejado |
| 41 | Reserva virtual ou conta dedicada |
| 42 | Aportes manuais e recorrentes |
| 43 | Reservas fora do saldo livre, permanecem no patrimônio |
| 44 | Reserva de emergência: objetivo fixo manual |
| 45 | Projeção de conclusão por aportes planejados e realizados |
| 46 | Dívidas: empréstimos bancários, financiamentos, pessoais, cartão, cheque especial |
| 47 | Juros calculados ou valores manuais |
| 48 | SAC, Price e parcelas fixas manuais |
| 49 | Investimentos: saldo patrimonial da conta |
| 50 | Classes: renda fixa, Tesouro Direto, fundos imobiliários |
| 51 | Aportes como transferência patrimonial |
| 52 | Valorização no patrimônio, receita somente quando realizada |
| 53 | Recorrências: diária, semanal, quinzenal, mensal, bimestral, trimestral, semestral, anual, intervalos personalizados |
| 54 | Dia 31 ajustado ao último dia do mês sem perder âncora |
| 55 | Gerar ocorrências pendentes para confirmação manual |
| 56 | Valor variável estimado pelo último valor, editável |
| 57 | Alterações afetam somente ocorrências futuras |
| 58 | Calendário: despesas, receitas previstas, fechamento/vencimento de faturas, parcelas de dívidas |
| 59 | Projeções de 7 e 30 dias e período personalizado |
| 60 | Projeções: receitas confirmadas/estimadas, recorrências, parcelas, faturas, empréstimos, aportes e média histórica de gastos variáveis |
| 61 | Simulação de compras e parcelamentos |
| 62 | Dashboard: patrimônio líquido, saldo livre/total, receitas/despesas, resultado mensal, taxa de poupança, comprometimento de renda, limite disponível, evolução patrimonial, dívidas, projeção de saldo, progresso das metas |
| 63 | Relatórios: mês anterior, mesmo mês do ano anterior, evolução anual, despesas por categoria |
| 64 | Exportação PDF |
| 65 | Notificações internas e e-mail |
| 66 | Alertas: vencimento próximo, atraso, fechamento/vencimento de fatura, saldo negativo, limite próximo do máximo, meta atingida |
| 67 | Antecedências: 7, 3, 1 dia e no próprio dia |
| 68 | Resumo mensal |
| 69 | Horários de silêncio |

## Etapa 04 — Decisões delegadas e aprovadas

| Nº | Decisão |
|---|---|
| 70 | Renda base configurável: prevista, recebida ou manual |
| 71 | Somente sobras positivas acumuladas |
| 72 | Limite de acumulação configurável, padrão ilimitado |
| 73 | Despesas realizadas e comprometidas separadamente |
| 74 | Alterações retroativas com confirmação e recálculo |
| 75 | Saldo negativo sem duplicação como dívida |
| 76 | Comprometimento de renda: todas as despesas e somente obrigações fixas/dívidas |
| 77 | Meta pode encerrar ou continuar acima do objetivo |
| 78 | Retiradas com confirmação e histórico |
| 79 | Aporte automático sem saldo: suspender e alertar |
| 80 | Reserva por conta específica, múltiplas contas por meta |
| 81 | Atualização patrimonial manual, classes opcionais |
| 82 | Rendimentos realizados manuais com conciliação |
| 83 | Retirada da reserva de emergência exige justificativa |
| 84 | Dívidas preexistentes: saldo/parcelas restantes ou reconstrução histórica |
| 85 | Amortização: reduzir prazo, parcelas ou informar novo cronograma |
| 86 | Pagamento parcial controlado no nível da fatura |
| 87 | Compra acima do limite mediante confirmação |
| 88 | Mudança das datas do cartão afeta ciclos futuros por padrão |
| 89 | Compra internacional: moeda original e confirmação do valor final |
| 90 | Ajuste de vencimento por dia útil configurável por obrigação |
| 91 | Cenários otimista, esperado, pessimista e somente confirmado |
| 92 | Histórico padrão de 3 meses, configurável |
| 93 | Atrasadas previstas para hoje, com reagendamento |
| 94 | Simulações salvas e conversíveis em transação |
| 95 | Antecedência de recorrência configurável, padrão 7 dias |
| 96 | Resumo no primeiro dia do mês seguinte, horário configurável |
| 97 | Alertas de orçamento por e-mail e central interna |
| 98 | PT-BR, preparado para internacionalização |
| 99 | Sidebar recolhível desktop, adaptada mobile |
| 100 | Modal/drawer rápido, página para operações complexas |
| 101 | Dashboard: widgets personalizáveis, reordenação drag-and-drop, ocultação, filtros período/conta, privacidade, atalhos, comparações |
| 102 | Página inicial dashboard, configurável |
| 103 | Dark, Light e preferência do sistema |
| 104 | Pesquisa global |
| 105 | Histórico: tabela, agrupamento por data, filtros, ordenação, paginação, edição/exclusão em massa, seleção de colunas |
| 106 | PWA online, conexão obrigatória (decisão estratégica) |
| 107 | Bloqueio por inatividade configurável |
| 108 | Mobile completo, operações adaptadas |
| 109 | Notificações arquiváveis e excluíveis manualmente |
| 110 | Atalhos de teclado e command palette |

**Detalhe da decisão 74, em 2027-01-01:** a correção de um pagamento antigo entra na data original, e não no dia em que foi corrigida. Um mês passado pode mudar; o ledger guarda o lançamento antigo, o estorno e o dia da correção.

## Etapa 04 — Estratégia adicional

- PWA online; hospedagem prioritariamente gratuita, aceitando pequenos custos se necessários (refinada para Render gratuito na etapa 06).
- E-mail/senha + Google; projeto profissional de portfólio, equilíbrio aprendizado/qualidade.
- Investimentos patrimoniais manuais agora, carteira detalhada no futuro.
- Vertical Slice completo.
- Referência visual existente: https://claude.ai/artifact/SYFUp1AK3JNmWDMWKfYJox#page-dcb81aee8d83; não acessível durante planejamento, não substituir por design arbitrário.

## Etapa 05 — Dados

PostgreSQL, UUID, 3NF como referência, NUMERIC/BigDecimal, Ledger de partidas dobradas imutável, correções compensatórias, optimistic locking e locks transacionais quando necessários, soft delete, auditoria, idempotência, histórico de câmbio, cronogramas versionados. Dados vinculados a proprietário. CSV original excluído após confirmação; registros normalizados preservados. Lixeira recuperável indefinidamente até exclusão manual; preservar efeitos compensatórios e auditoria mínima. Backups automáticos + exportação estruturada.

## Etapa 06 — Tecnologias e distribuição

Stack detalhada em TECH_STACK.md. Next.js 16, React 19, Java 25, Spring Boot 4, PostgreSQL 18, monorepo, OpenAPI, Spring Security + sessão JDBC, Frankfurter, importadores CSV, PDF Java. Render gratuito inclusive produção, aceitando atrasos; Vercel Hobby, Neon Free. Repositório público desde o desenvolvimento (decisão do proprietário em 2026-12-31; substitui "privado durante desenvolvimento, público após estabilização"). Subdomínios gratuitos, sem domínio próprio.

## Etapa 07 — Segurança e infraestrutura

Gmail pessoal, condicionado à viabilidade técnica; Gmail via HTTPS é alternativa a validar se SMTP não funcionar. Jobs externos agendados para rotinas necessárias + recuperação automática; sem pings artificiais. 2FA adiado. Cloudflare R2 privado, backups criptografados age; GitHub Actions, retenção 7 diários/4 semanais/12 mensais. Sem cache persistente de dados financeiros. Cadastro público desabilitado, allowlist, sessão HttpOnly/Secure/SameSite, CSRF, Argon2id, controle de proprietário, secrets fora do Git. Detalhes em SECURITY.md e INFRASTRUCTURE.md.

## Etapa 08 — Processo

Kanban WIP 2; Vertical Slice; DDD/Clean Architecture pragmáticos; TDD seletivo obrigatório para cálculos; BDD Given/When/Then; trunk-based com branches curtas e PR com Rebase and merge (decisão do proprietário em 2026-12-31, ADR-018; substitui squash); Conventional Commits em inglês; SemVer e Release Please; GitHub Issues/Projects; OpenAPI; CI; ADRs; agentes subordinados à documentação; releases v0.1 a v1.0 conforme ROADMAP.md. Interface/documentação funcional PT-BR, código em inglês.
