# Skill: SQS FIFO + Transacao DynamoDB

Use esta skill quando a tarefa envolver consumo de evento SQS FIFO, idempotencia, transacao DynamoDB, rejeicao de evento fora de ordem ou auditoria de processamento.

## Contexto

O projeto usa:

- SQS FIFO como entrada de eventos.
- `MessageGroupId = idOperacao`.
- `MessageDeduplicationId = eventId`.
- Tabela `credit-operation-${env}` para `CURRENT` e `STATUS_HISTORY`.
- Tabela `credit-operation-processing-${env}` para auditoria e idempotencia por `eventId`.
- Fila principal `sqs-monitoring-credit-operation.fifo`.
- DLQ `sqs-monitoring-credit-operation-dlq.fifo`.

## Procedimento

1. Leia `docs/context-map.md`.
2. Leia `docs/dynamodb-model.md`.
3. Verifique `.ai/checklists/dynamodb-model.md`.
4. Verifique `.ai/checklists/event-contract.md`.
5. Verifique `docs/technical-requirements.md`.
6. Confirme se a tarefa envolve evento `PENDENTE` ou status diferente de `PENDENTE`.
7. Modele a validacao de idempotencia por `eventId` antes de qualquer alteracao de estado.
8. Para atualizar `CURRENT`, coloque condicoes na propria operacao de `Update` quando usar `TransactWriteItems`.
9. Nao use duas acoes transacionais no mesmo item.
10. Garanta que evento fora de ordem nao atualize `CURRENT` nem insira `STATUS_HISTORY` de transicao valida.
11. Garanta que o historico de processamento registre sucesso, rejeicao ou falha.

## Regras obrigatorias

- A mensagem SQS so deve ser removida apos sucesso da persistencia no DynamoDB.
- O `MessageDeduplicationId` nao substitui idempotencia persistida no DynamoDB.
- Historico de status deve ser append-only.
- Historico de processamento deve ser auditavel.
- Payload completo nao deve ser persistido por padrao.
- GSI nao deve ser criado no bootstrap inicial.
- Falhas retryable nao devem remover mensagem da SQS.
- Falhas non-retryable devem remover mensagem apos registrar rejeicao.

## Confirmacao obrigatoria

Peca confirmacao antes de:

- Alterar condicoes transacionais.
- Alterar nomes ou responsabilidades das tabelas.
- Criar GSI.
- Alterar TTL ou retencao.
- Alterar politica de DLQ/retry.
- Persistir payload completo.

## Saida recomendada

- Tipo de evento analisado.
- Condicoes transacionais envolvidas.
- Resultado esperado para sucesso, rejeicao e falha.
- Testes necessarios.
- Riscos restantes.
