# Regras de negócio e invariantes

## Convenções

BRL é moeda funcional. `Money` usa BigDecimal, código ISO e escala da moeda. Valores positivos com natureza explícita; débitos/créditos independentes. NUMERIC(24,8) para dinheiro e NUMERIC(30,15) para taxas são propostas de armazenamento, validar escala de moedas reais. Arredondamento explícito por operação, HALF_EVEN como padrão técnico proposto; parcelamento por unidades mínimas inteiras, distribuindo resto nas primeiras parcelas. Ex.: 100/3 → 33,34 + 33,33 + 33,33. Proibir parcelas de zero. Java nunca usa float/double para dinheiro; JSON decimal em string; decimal.js no cliente.

## Ledger e contas

| ID | Invariante |
|---|---|
| FIN-001 | Cada journal postado contém pelo menos dois postings e débitos=créditos em BRL; não permitir posting vazio ou desequilibrado. |
| FIN-002 | Pagamento não excede obrigação restante salvo caso de crédito explícito; locks/versão para concorrência. |
| FIN-003 | Transferência e seus postings persistem atomicamente. |
| FIN-004 | Origem e destino distintos, pertencentes ao mesmo usuário. |
| FIN-005 | Transferência interna não é receita/despesa; tarifas e diferenças cambiais realizadas são componentes separados. |
| FIN-006 | Soma das parcelas igual ao total contratado na unidade mínima. |
| FIN-007 | Pagamento de fatura não duplica consumo ou obrigação. |
| FIN-008 | Sem float/double financeiro. |
| FIN-009 | Propriedade consistente em toda operação. |
| FIN-010 | Arquivar somente conta com saldo zero, sem novas movimentações; validar também reservas e vínculos ativos antes do arquivo. |
| FIN-011 | Não reservar o mesmo dinheiro duas vezes; bloqueio concorrente por conta. |
| FIN-012 | Compensações referenciam lançamento original; ledger imutável. |
| FIN-013 | Ocorrência recorrente única por regra/data lógica. |
| FIN-014 | Repetição de chave idempotente e payload igual devolve resultado anterior; payload diferente gera conflito. |
| FIN-015 | Projeções e simulações jamais alteram saldos reais. |
| FIN-016 | Taxa histórica preservada; atualização cambial atual não reescreve histórico. |
| FIN-017 | Mesmo passivo não contado duas vezes (cartão, dívida e cheque especial). |
| FIN-018 | Exclusão/restauração recompõem efeitos patrimoniais sem apagar journal. |

Plano de contas interno: ASSET (bancos, investimentos, recebíveis), LIABILITY (cartões, empréstimos, obrigações), EQUITY (abertura/ajustes/resultados), INCOME e EXPENSE (categorias, juros, tarifas). Conta financeira mapeia conta contábil. Abertura: débito ativo e crédito patrimônio para saldo positivo; negativo inverte. Abertura tem data; extrato anterior não deve ser somado novamente sem conciliação. Saldo atual deriva de postings válidos, nunca de escrita direta em `balance`. Ajuste manual identificado e auditado não é receita/despesa convencional. Saldo negativo permitido, alerta, contado uma única vez. Transferência mesma moeda: débito destino/crédito origem. Multimoeda: persistir ambos montantes, taxa e valor contábil BRL; diferenças de conversão devem ser conciliadas em contas apropriadas, não artificialmente descartadas. Política de custo histórico/FX realizado detalhada no item pendente P-04.

## Transações e caixa

Transação contém título, descrição, contraparte, valor/moeda, datas de ocorrência/vencimento, categoria/subcategoria, conta/cartão, método e origem. Pagamentos separados registram data efetiva, conta e montante liquidado; suportam contas diferentes. Pendências não afetam caixa. PaymentStatus = PENDING, PARTIALLY_PAID, SETTLED, CANCELLED; ScheduleStatus = SCHEDULED, OPEN, OVERDUE, CLOSED, derivado de datas e saldo. Uma parcial pode estar atrasada. Cancelamento não apaga pagamentos: exige compensar quando necessário. Receita recebida: débito banco/crédito receita; despesa paga: débito despesa/crédito banco. Juros/multas em transação vinculada. Categorias personalizadas, subcategorias sem ciclos; arquivar preservando histórico. Edição financeira efetivada reverte e relança atomicamente; exclusão lógica reverte efeitos de pagamentos, transferência inteira ou agregado correspondente. Operações dependentes (fatura paga, parcela, reserva) exigem validação de conjunto e confirmação; não remover componente isolado. Restaurar cria novos postings se válido; exclusão manual definitiva remove recuperabilidade, não elimina trilha financeira mínima. Ajustes retroativos recalculam relatórios e orçamento a partir da data efetiva; datas de correção contábil devem ser explicitadas. Ao corrigir um pagamento, o estorno usa a data do lançamento que ele desfaz e o novo lançamento usa a data correta do pagamento; `posted_at` guarda quando a correção foi feita (decisão do proprietário em 2027-01-01). Exclusão e restauração continuam em aberto (P-05).

## Crédito

Cartão: instituição, nome, limite, moeda, conta pagadora, regras de ciclo versionadas. Fechamento/vencimento definidos por regra e data de compra; mudanças afetam ciclos futuros. Dias inexistentes usam último dia do mês; ajuste por feriado/final de semana configurável por obrigação (calendário de feriados a validar). Compras no dia de fechamento exigem convenção determinística: proposta de incluir no ciclo que fecha naquele dia, salvo correção explícita de dados bancários; validar P-06. Compra compromete limite integral imediatamente; saldo disponível = limite − obrigações comprometidas não quitadas; exceder exige confirmação. Compra: débito despesa/ativo conforme natureza, crédito passivo cartão. Fatura agrega parcelas; ciclo e pagamento são dimensões separadas. Pagamento: débito passivo cartão/crédito banco. Parcial no nível da fatura; rolar saldo à próxima como realocação da mesma obrigação, sem novo passivo. Juros/multas manuais como despesa adicional; antecipação de parcelas move vencimentos/obrigações e registra pagamento quando efetivo, sem repetir compra. Estorno é compensatório vinculado, pode gerar crédito no cartão ou devolução em conta. Compras internacionais conservam valor original e confirmam valor final cobrado; diferenças tratadas explicitamente. Faturas históricas preservadas.

Três perspectivas: consumo pelo valor integral na compra; compromissos por parcela/vencimento; caixa na data de pagamento da fatura. Para relatórios de caixa por categoria em pagamentos parciais, política de atribuição precisa ser definida sem fingir quitação individual (P-07); pode apresentar categoria fatura não alocada até conciliação. Não somar as três visões. Orçamento compromete parcelas do mês, não compra integral e pagamento novamente.

## Câmbio

Cada conta tem moeda. Snapshot registra origem/destino, data efetiva, fornecedor, taxa e override manual. Atualização diária; para dia sem cotação usar última anterior conhecida, com data explícita. Não inventar taxa; sem histórico disponível exigir valor manual ou manter operação pendente. Dashboard atual converte saldos à taxa atual; relatórios de transações usam taxa histórica, pagamentos preservam taxa efetiva. FX realizado separado de reavaliação não realizada.

## Importação

CSV dos seis bancos aprovados, parser Strategy por perfil/versionamento e genérico com mapeamento. Normalizar separador, encoding, datas, sinais, moeda, contraparte. Prévia sem efeito financeiro; identificar ID externo/hash e candidatos por conta/data/valor/descrição. Duplicata provável exige revisão, não descartar automaticamente transações iguais legítimas. Conciliação pode vincular pagamento/transferência existente. Regras de descrição por proprietário, prioridade determinística e revisão manual. Confirmar conjunto aprovado atomicamente e idempotentemente; apagar arquivo original após confirmação; expirar uploads abandonados (prazo a definir). Nunca registrar conteúdo bruto nos logs. Lixeira não deve permitir reimportação silenciosa de item excluído.

## Orçamento

Um orçamento geral mensal, fixo ou percentual da renda prevista/recebida/manual. Período mensal local. Limite efetivo = base + sobra acumulada limitada pelo teto configurável (padrão ilimitado). Sobra seguinte = max(0, limite efetivo − consumo elegível), sem transferir déficit. Mostrar realizado e comprometido separadamente, sem contar a mesma obrigação duas vezes; parcelas no mês de referência. Limiar percentual configurável; alerta por e-mail e central, sem bloqueio. Alteração retroativa exige confirmação e recálculo dos períodos seguintes. Política de fechamento de renda variável e consumo elegível precisa de exemplos aprovados (P-08).

## Metas e reserva

Meta possui nome, objetivo, prazo, aporte mensal planejado; STANDARD/EMERGENCY_FUND, estados ACTIVE/PAUSED/ACHIEVED/COMPLETED/ARCHIVED. Aporte virtual reserva saldo por conta, sem journal; real transferência para conta dedicada usa Ledger e alocação. Pode dividir entre contas. Retirada com confirmação e histórico; emergência exige justificativa e objetivo fixo manual. Ao atingir meta, usuário escolhe encerrar ou continuar. Aporte automático sem saldo livre: suspender e alertar; não negativar por reserva. Projeção considera aportes planejados/realizados, explicita hipótese e não promete data quando aporte insuficiente. Conta dedicada e reserva virtual não podem ser abatidas duas vezes. Se despesa comum reduzir saldo abaixo da reserva, sinalizar inconsistência e exigir conciliação; regra de bloqueio/liberação é P-09.

## Dívidas e investimentos

Empréstimos bancários, financiamento, pessoais, cartão, cheque especial; cadastrar passivo preexistente pelo saldo/parcelas restantes ou histórico. Principal recebido: débito banco/crédito passivo, não receita. Amortização: débito passivo/crédito banco, não despesa de consumo; juros e taxas são despesas. Caixa mostra desembolso integral, com composição. Cartão e saldo negativo já contabilizados são referências do módulo, não novos passivos. SAC: amortização P/n; juros saldo anterior × taxa periódica; Price: prestação P*i/(1−(1+i)^−n), se i=0 usar P/n. Manual: validar cronograma e totais. Calcular com precisão alta, arredondar na moeda e ajustar última parcela; validar periodicidade/taxas, encargos informados e não supor CET. Amortização antecipada reduz prazo/prestação ou aceita cronograma do banco, versionando futuro. Investimentos: conta patrimonial, classes renda fixa/Tesouro Direto/FII, avaliações manuais e rendimentos realizados conciliados. Aporte/resgate principal como transferência; ganho realizado identificado, não duplicar ganho já reconhecido em valorização. Não controlar ativos individuais agora.

## Recorrências e calendário

Diária, semanal, quinzenal (intervalo de 14 dias como proposta técnica, esclarecer se desejado 15 dias), mensal, bimestral, trimestral, semestral, anual e intervalo customizado. Âncora de dia original (31→28/29→31). Ocorrência única; gerar pendente 7 dias antes por padrão, configurável. Estimativa variável pelo último valor, editável. Mudança da regra afeta apenas futuras não efetivadas; exceção para ocorrência individual preservada. Calendário: vencimentos de despesas, receitas previstas, fechamento/vencimento de cartão e parcelas de dívida. Datas de negócio no fuso America/Sao_Paulo; timestamps UTC.

## Indicadores e projeções

Patrimônio bruto = ativos positivos; líquido = ativos menos passivos (saldo bancário negativo pode ser líquido negativo ou passivo, nunca ambos). Saldo bancário total = corrente+poupança, investimentos separados; saldo livre = saldo bancário menos reservas indisponíveis que nele estejam incluídas. Resultado mensal = receitas de caixa − despesas de caixa, excluindo transferências e principal de dívida das receitas/despesas de consumo; disponibilizar fluxo de caixa completo separado. Taxa de poupança = resultado/receitas×100; comprometimento = despesas totais/renda e obrigações fixas/dívidas/renda; renda zero → indisponível. Limite cartão = limite − comprometido; progresso meta = reservado/objetivo; evolução patrimonial com snapshots e taxa datada. Filtros por conta/período e comparações. Projeção 7/30 dias/custom até 365, cenários confirmado, esperado, otimista, pessimista. Entradas/saídas previstas: receitas confirmadas/estimadas, recorrências, parcelas e faturas (deduplicar), dívidas, aportes e média variável de 3 meses configurável. Atrasos previstos para hoje ou reagendados. Reservas virtuais reduzem saldo livre, não saldo bancário; transferências internas não reduzem agregado. Simulações salvas e conversíveis explicitamente, com validação normal e chave idempotente. Cenários não probabilísticos; hipóteses de variação explícitas (P-10). Relatórios mês anterior, ano anterior, anual, categoria; exportar PDF sob demanda.

## Notificações

Central e Gmail pessoal se viável. Alertas de vencimento/atraso, fechamento/vencimento de fatura, saldo negativo, limite próximo, orçamento, meta atingida e aporte insuficiente. Antecedências 7/3/1/0 dias, limiares configuráveis; resumo mensal no primeiro dia do próximo mês, horário configurável. Horários de silêncio adiam envio sem perder eventos; central mantém histórico arquivável/excluível. Deduplicar por evento/canal/limiar/data. Jobs persistentes, disparo externo de trabalho real, recuperação de atraso; entrega pontual não garantida no Render gratuito. Nunca incluir informação financeira sensível desnecessária no e-mail.
