# Fluxos e estados de interface

| Jornada | Caminho principal | Alternativas e falhas |
|---|---|---|
| Login | login → e-mail/senha ou Google → sessão → dashboard | credencial inválida, conta fora da allowlist, cold start, recuperação, sessão expirada |
| Conta | contas → nova → instituição/tipo/moeda/saldo/data → confirmar | saldo negativo alerta; arquivo somente saldo zero e vínculos resolvidos; conciliação por ajuste ou revisão |
| Transação | cadastro rápido → tipo/valor/moeda/data/vencimento/categoria/conta/contraparte → pendente ou pagamento explícito | editar, pagar parte por várias contas, atrasada, cancelar, excluir/restaurar com confirmação |
| Transferência | origem/destino → valores/taxa/tarifa → revisão → confirmar | mesma conta inválida, cotação ausente, saldo negativo com alerta; rollback integral |
| Crédito | cartão → compra → parcelas → prévia ciclo/limite → confirmar | compra acima limite exige confirmação; internacional confirma valor final; estorno/antecipação |
| Fatura | cartão → fatura → fechamento → pagar total/parcial → rollover e juros manuais | falha de pagamento não altera limite; histórico imutável |
| CSV | instituição/conta → upload → prévia → revisar duplicatas/categorias → confirmar → resultado | parser incompatível, mapping genérico, cancelamento, reenvio idempotente, descarte CSV bruto |
| Orçamento | configurar fixo/% e renda base → período → consumo/comprometido → alertas | alterar retroativo com prévia recálculo; sobra positiva acumulada |
| Meta | nome/objetivo/prazo/aporte → reserva por conta → progresso → retirar/encerrar | saldo insuficiente suspende aporte; emergência pede justificativa |
| Investimento | conta → avaliação manual/classes → aporte/resgate/rendimento | conciliação e histórico, sem cotações de ativos |
| Dívida | credor/tipo → saldo existente ou contrato → SAC/Price/manual → prévia → confirmar | pagamento, amortização e cronograma revisado; vínculo cartão/cheque evita dupla dívida |
| Recorrência | frequência/âncora/valor/antecedência → ocorrências futuras → confirmar pagamento | edição futura apenas, valor variável editável; pausa e exceções |
| Calendário | intervalo → eventos → detalhe original | data útil configurada; não editar saldo pelo calendário |
| Projeção | horizonte/cenário → saldo esperado → simular compra → salvar → converter explicitamente | sem escrita real até confirmação; hipóteses visíveis |
| Relatório | período/comparação → visão caixa/consumo/parcelas → PDF | renda zero indisponível; exportar com filtros e data de geração |
| Notificação | central → detalhe → ler/arquivar/excluir | e-mail atrasado, silêncio, falha de entrega e fallback interno |
| Configuração | tema/idioma futuro/widgets/alertas → salvar; sessões e exportação | reautenticação para dados completos; limpar cache ao logout |

```mermaid
flowchart TD
 A[Nova transação] --> B{Pagamento agora?}
 B -->|Não| C[Pendente / agendada]
 B -->|Sim| D[Validar conta e valor]
 C --> D
 D --> E{Validação OK?}
 E -->|Não| F[Erro acessível]
 E -->|Sim| G[Gravar pagamento e journal atomicamente]
 G --> H{Saldo restante?}
 H -->|Sim| I[Parcialmente paga]
 H -->|Não| J[Efetivada]
 G --> K[Atualizar consultas e emitir eventos após commit]
```

Cada formulário mostra erros de campo e regra do backend; confirmação sensível deve explicar impactos, não apenas pedir sim/não. Operações em massa retornam resultado por item ou operação atômica claramente declarada. Nenhuma tela utiliza dados fictícios como se fossem reais.
