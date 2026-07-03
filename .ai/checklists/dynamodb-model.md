# Checklist de modelo DynamoDB

Use este checklist para revisar modelagem, persistencia transacional e auditoria de processamento.

## Decisoes definitivas

- [ ] O projeto usa a tabela `credit-operation-${env}`.
- [ ] O projeto usa a tabela `credit-operation-processing-${env}`.
- [ ] As duas tabelas sao separadas.
- [ ] A tabela `credit-operation-${env}` concentra estado atual e historico append-only de status.
- [ ] A tabela `credit-operation-processing-${env}` concentra historico tecnico/auditoria e idempotencia por `eventId`.
- [ ] Nenhum GSI e criado no bootstrap inicial.

## Estado atual

- [ ] O item `CURRENT` permite consultar o ultimo status por `PK = OPERATION#<idOperacao>` e `SK = CURRENT`.
- [ ] O item possui `statusAtual`.
- [ ] O item possui `ultimaSequenciaStatus`.
- [ ] O item possui `ultimoEventId`.
- [ ] O item possui `passouPorPendente`.
- [ ] Atualizacoes usam condicoes para evitar sobrescrita indevida.
- [ ] Nenhum status diferente de `PENDENTE` existe sem passagem previa por `PENDENTE`.

## Historico de status

- [ ] O historico usa chave com `STATUS_HISTORY#`.
- [ ] A consulta por operacao usa `SK begins_with STATUS_HISTORY#`.
- [ ] O historico e append-only.
- [ ] Cada transicao registra `eventId` e `correlationId`.
- [ ] Cada transicao registra status anterior, status novo e sequencia.

## Historico de processamento

- [ ] O processamento do evento pode ser consultado por `PK = EVENT#<eventId>` e `SK = PROCESSING`.
- [ ] O registro possui timestamps de recebimento, inicio e fim.
- [ ] O registro possui status de processamento.
- [ ] O registro possui tentativa/retry.
- [ ] O registro possui motivo de rejeicao ou falha quando aplicavel.
- [ ] O registro possui `payloadHash` em vez de payload completo por padrao.
- [ ] O registro possui `expiresAt`.
- [ ] `expiresAt` e epoch timestamp em segundos.
- [ ] Se payload completo for necessario, ha justificativa, mascaramento e TTL.

## Idempotencia

- [ ] Idempotencia e validada por `eventId` em `credit-operation-processing-${env}`.
- [ ] Antes de processar, a aplicacao verifica se `PK = EVENT#<eventId>` e `SK = PROCESSING` ja possui status final.
- [ ] `MessageDeduplicationId = eventId` nao substitui idempotencia persistida.

## Transacao

- [ ] Evento `PENDENTE` exige `eventId` nao processado.
- [ ] Evento `PENDENTE` exige `CURRENT` inexistente.
- [ ] Evento `PENDENTE` cria `CURRENT`, insere `STATUS_HISTORY` inicial e registra `PROCESSING` como `PROCESSED`.
- [ ] Evento diferente de `PENDENTE` exige `eventId` nao processado.
- [ ] Evento diferente de `PENDENTE` exige `CURRENT` existente.
- [ ] Evento diferente de `PENDENTE` exige `statusAtual == statusAnteriorEsperado`.
- [ ] Evento diferente de `PENDENTE` exige `ultimaSequenciaStatus < sequenciaStatus`.
- [ ] Evento diferente de `PENDENTE` exige `statusAtual` nao final.
- [ ] Evento diferente de `PENDENTE` exige `passouPorPendente == true`.
- [ ] A transacao atualiza `CURRENT`.
- [ ] A transacao insere `STATUS_HISTORY`.
- [ ] A transacao registra ou atualiza processamento como `PROCESSED`.
- [ ] Nao ha duas acoes transacionais no mesmo item.
- [ ] Condicoes do item `CURRENT` ficam na propria operacao de `Update`.
- [ ] A mensagem SQS so e removida apos sucesso da persistencia.

## Evento fora de ordem

- [ ] `statusAnteriorEsperado` divergente de `statusAtual` rejeita o evento.
- [ ] `sequenciaStatus <= ultimaSequenciaStatus` rejeita o evento.
- [ ] Status avancado sem `PENDENTE` anterior rejeita o evento.
- [ ] Tentativa de alterar estado final rejeita o evento.
- [ ] Evento ja processado anteriormente nao altera estado.
- [ ] Rejeicao nao atualiza `CURRENT`.
- [ ] Rejeicao nao insere `STATUS_HISTORY` de transicao valida.
- [ ] Rejeicao registra processamento como `REJECTED_OUT_OF_ORDER` ou equivalente.

## TTL e indices

- [ ] `credit-operation-${env}` nao usa TTL por padrao.
- [ ] `credit-operation-processing-${env}` usa TTL por `expiresAt`.
- [ ] Retencao inicial local/dev/hom foi considerada.
- [ ] Retencao inicial de prod e 365 dias, com validacao posterior de auditoria/compliance.
- [ ] GSI por cliente permanece proposta futura/TODO.

## Tipos de atributos

- [ ] IDs UUID usam UUID em Java quando o formato for garantido.
- [ ] Identificadores externos sem garantia de UUID usam String em Java.
- [ ] IDs sao String no DynamoDB.
- [ ] Valores monetarios usam BigDecimal em Java e Number no DynamoDB.
- [ ] `valorSolicitado.currency` usa String e padrao esperado `BRL`.
- [ ] `dataSolicitacao` usa LocalDate em Java e String ISO-8601 no DynamoDB.
- [ ] Timestamps usam Instant em Java e String ISO-8601 no DynamoDB.
- [ ] Sequencias, duracoes e `expiresAt` usam Number no DynamoDB.
- [ ] `passouPorPendente` usa Boolean no DynamoDB.
