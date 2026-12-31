# Catálogo de funcionalidades

| ID | Versão | Domínio | Escopo | Dependências | Aceitação resumida |
|---|---|---|---|---|---|
| F01 | 0.1 | Foundation | Monorepo, ambientes, Docker, CI, contrato e layout | — | Estrutura reproduzível; builds e health checks aprovados |
| F02 | 0.1 | Identidade | E-mail/senha, Google, allowlist, recuperação, sessões e bloqueio por inatividade | F01 | Cadastro público bloqueado; sessão revogável; propriedade validada |
| F03 | 0.2 | Money e Ledger | Money, moedas, plano de contas e partidas dobradas imutáveis | F01,F02 | Débito=crédito em BRL; operações atômicas e reversíveis |
| F04 | 0.2 | Contas | Corrente/poupança/investimento, abertura, saldo, conciliação e arquivo | F03 | Saldo derivado; negativos alertados; arquivo somente saldo zero |
| F05 | 0.2 | Categorias | Categorias e subcategorias personalizáveis | F02 | Hierarquia sem ciclos; classificação por proprietário |
| F06 | 0.2 | Transações | Receitas/despesas, dados completos, filtros, estados, pagamentos multi-conta | F03,F04,F05 | Pagamento parcial atualiza saldo e estado; datas independentes |
| F07 | 0.2 | Transferências | Entre contas próprias, inclusive moedas distintas, ajuste de saldo | F03,F04 | Uma operação atômica; sem receita/despesa convencional |
| F08 | 0.2 | Lixeira e auditoria | Editar/excluir/restaurar, compensações e trilha de alterações | F06,F07 | Saldo reconciliável após reversão; recuperação indefinida |
| F09 | 0.2 | Dashboard básico | Saldo, receitas/despesas de caixa e resultado | F04,F06,F07 | Agregados coerentes e filtráveis |
| F10 | 0.3 | Cartões | Cadastro, limite, ciclos versionados, compras internacionais | F03,F04,F05 | Limite considera total não quitado; ciclo determinístico |
| F11 | 0.3 | Parcelas | Compra à vista/parcelada, cronograma, visões de consumo e parcelas | F10 | Soma exata e distribuição de centavos |
| F12 | 0.3 | Faturas | Fechamento, pagamento parcial/integral, saldo rolado, juros, antecipação e estorno | F10,F11 | Sem passivo/despesa duplicados; juros distintos |
| F13 | 0.4 | Câmbio | Frankfurter diário, cache, histórico, taxa manual, fallback | F03,F04 | Cotação histórica estável e valor atual com data de referência |
| F14 | 0.4 | Importação | CSV seis bancos e genérico, prévia, revisão, duplicatas, categorização | F06,F07 | Confirmação atômica/idempotente; excluir CSV bruto |
| F15 | 0.5 | Orçamentos | Geral mensal, fixo/%; sobras, limiares, recálculo retroativo | F06,F11,F12 | Realizado e comprometido sem duplicar; alerta não bloqueia |
| F16 | 0.5 | Metas | Reservas virtuais/reais, aportes, retiradas e projeções | F04,F07 | Sem dupla reserva; saldo livre exclui reservas |
| F17 | 0.5 | Emergência | Meta especial com objetivo manual e justificativa de saque | F16 | Histórico de retirada preservado |
| F18 | 0.5 | Investimentos | Saldo manual, classes, rendimentos e valorização | F04,F07 | Valorização não vira receita de caixa; aporte é transferência |
| F19 | 0.5 | Recorrências | Frequências completas, âncora, previsão variável, edição futura | F06 | Ocorrências pendentes únicas; dia 31 preservado |
| F20 | 0.6 | Dívidas | Empréstimos, financiamentos, pessoais, cartão, cheque especial; abertura histórica | F03,F04,F06,F12 | Passivo único; principal separado de juros |
| F21 | 0.6 | Amortização | SAC, Price, manual; antecipação e cronogramas versionados | F20 | Saldo devedor correto; arredondamento final exato |
| F22 | 0.7 | Dashboard completo | Todos indicadores, filtros, widgets, privacidade, atalhos, comparações | F09,F12,F13,F15,F16,F18,F20 | Indicadores reconciliados, preferências persistidas |
| F23 | 0.7 | Calendário | Vencimentos, receitas, ciclos de cartão e parcelas de dívida | F12,F19,F20 | Eventos derivados sem duplicação |
| F24 | 0.7 | Previsão e simulação | 7/30 dias e custom; quatro cenários; salvar/converter compras | F12,F15,F16,F19,F20 | Sem mudar saldo real até conversão explícita |
| F25 | 0.7 | Relatórios PDF | Comparações mensais, anual, categorias, consumo/parcelas/caixa | F22 | PDF coerente com filtros e dados da API |
| F26 | 0.7 | Pesquisa e UX | Pesquisa global, tabelas avançadas, command palette, tema e idioma | F22 | Mobile e teclado acessíveis; operações em massa seguras |
| F27 | 0.8 | Notificações | Central, Gmail pessoal, horários de silêncio, alertas e resumo mensal | F15,F16,F19,F23 | Deduplicação e fallback interno; atraso explícito |
| F28 | 0.8 | Jobs | Agendamento persistente, disparos externos e recuperação | F13,F19,F27 | Reexecução segura, leases e retries |
| F29 | 0.8 | PWA | Manifest, instalação, online obrigatório, cache estático | F01,F02,F26 | Nenhum dado financeiro persistido no SW |
| F30 | 0.9 | Backup/exportação | pg_dump, age, R2, restore, ZIP JSON versionado | F03,F08 | Restore testado; exportação sem credenciais |
| F31 | 0.9 | Hardening | Testes de segurança, memória, performance, observabilidade e deploy | F01,F28,F29,F30 | Riscos impeditivos resolvidos; smoke e restauração aprovados |
| F32 | 1.0 | Release | Documentação, demonstração fictícia, auditoria Git e publicação | F01–F31 | Todos critérios v1 e revisão de privacidade aprovados |

Prioridade: F01–F08 e segurança/integridade são Must; demais funcionalidades aprovadas são entregas obrigatórias da v1, ainda que priorizadas como Should/Could nos marcos. Não tratar MoSCoW como autorização de remoção. Futuros: 2FA, ativos individuais, Open Finance, expansão multiusuário pública.
