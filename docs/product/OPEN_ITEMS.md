# Pendências e riscos de implementação

As decisões anteriores estão consolidadas, mas não equivalem a software pronto. Nenhum serviço provisionado, build, teste, preço ou compatibilidade real foi validado nesta entrega. Não interpretar hipóteses abaixo como nova preferência do proprietário.

| ID | Pendência | Gate / tratamento |
|---|---|---|
| P-01 | Protótipo lido em 2026-12-31: paleta escura, fontes e a tela Visão geral registradas no DESIGN_SYSTEM; faltam tema claro, demais telas e nome definitivo | aplicar o tema escuro em entrega própria; aprovar tema claro com o proprietário |
| P-02 | Compatibilidade versões exatas, BOM, dependências/licenças | spike Foundation e lockfiles |
| P-03 | CSV de seis bancos: layouts reais, encoding, sinais e IDs | amostras anonimizadas antes de declarar suporte |
| P-04 | Política FX: custo histórico, ganho realizado, taxa manual e arredondamento | exemplos e testes antes de transferências multimoeda; validar escala da API |
| P-05 | Datas contábeis de correções retroativas, exclusão e restauração de agregados pagos | definir efeito histórico vs data de correção, manter auditoria e recálculo |
| P-06 | Dia exato de fechamento, fuso e feriados, antecipações reais de banco | regras determinísticas/fixtures por instituição; permitir conciliação |
| P-07 | Atribuição por categoria de caixa em faturas parcialmente pagas | não confundir pagamento da fatura com quitação de compra; definir rateio ou categoria não alocada |
| P-08 | Consumo elegível e fechamento de renda percentual no orçamento | fixtures de parcelas, pagamentos e sobras; recálculo determinístico |
| P-09 | Despesas comuns que invadem reservas virtuais | alerta e fluxo de conciliação; decidir bloqueio/liberação antes de metas |
| P-10 | Fórmulas de cenários otimista/pessimista e gastos variáveis, projeção de metas | documentar premissas e evitar dupla contagem; não vender como probabilidade |
| P-11 | Gmail pessoal sem domínio: SMTP descartado, porque o Render gratuito bloqueia as portas; Gmail API implementada para a recuperação de senha (F02), falta validar com credenciais reais | spike seguro; fallback interno, comunicar limitações; nenhuma senha real no repo |
| P-12 | Render memória/cold start/proxy, Vercel limits, Neon versão/quota e OAuth callback | medir deployment real; mudança paga exige autorização |
| P-13 | Jobs externos e horários reais, quotas e autenticação | testar atraso/retries/idempotência, sem pings artificiais |
| P-14 | R2 ativação/custos, criptografia, chave privada e restore mensal | testar antes de inserir dados reais; decidir fluxo seguro de chave |
| P-15 | Proteções GitHub/CodeQL (repo público) e franquias de CI | verificar plano; fallback convenção e scanners |
| P-16 | Licença, nome definitivo, canal de segurança, condições de publicação | repo aberto em 2026-12-31 por decisão do proprietário; licença e canal de segurança seguem pendentes; sem inferir licença |
| P-17 | Quinzenal 14 dias vs 15 dias, TTL de upload abandonado e retenção mínima de auditoria | decidir com exemplos quando implementar; não alterar requisito de lixeira indefinida |
| P-18 | Exportação estruturada completa: schema e compatibilidade futura | documentar e validar com fixtures; importador de restore de usuário não aprovado |

## Reconciliação de decisões

Decisões mais recentes prevalecem: orçamento geral substitui seleção inicial por categoria; Gmail pessoal substitui Resend produção; Render gratuito substitui proposta paga; subdomínios gratuitos; 2FA futuro; PWA online; investimentos patrimoniais manuais; lixeira indefinida e CSV bruto descartado. Regime de caixa do dashboard convive com reconhecimento contábil do passivo e relatórios de consumo/parcelas; não são somados. Limites, parâmetros e fórmulas complementares propostos são baseline técnica a validar. Backlog completo não significa todas as features implementadas.
