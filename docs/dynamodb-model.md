# Modelo DynamoDB

Este documento descreve a modelagem definida para persistencia de operacoes de credito e auditoria de processamento de eventos.

## Decisoes definitivas

O projeto deve usar duas tabelas DynamoDB separadas:

- `credit-operation-${env}`
- `credit-operation-processing-${env}`

`${env}` representa o ambiente, como `local`, `dev`, `hom`, `prod` ou equivalente.

Nao criar infraestrutura ainda. Este documento registra apenas o padrao de nome e a modelagem.

## Conceitos minimos

O modelo DynamoDB deve considerar tres conceitos:

1. Estado atual da operacao de credito.
2. Historico append-only de transicoes de status.
3. Historico/auditoria de processamento dos eventos.

## Tabela `credit-operation-${env}`

Responsavel por:

- Estado atual da operacao de credito.
- Historico append-only de transicoes de status.

### Item de estado atual

Chaves:

- `PK = OPERATION#<idOperacao>`
- `SK = CURRENT`

Campos propostos:

- `idOperacao`
- `idCliente`
- `idConta`
- `tipoCredito`
- `valorSolicitado.amount`
- `valorSolicitado.currency`
- `dataSolicitacao`
- `statusAtual`
- `ultimaSequenciaStatus`
- `ultimoEventId`
- `createdAt`
- `updatedAt`
- `passouPorPendente`

Consulta do ultimo status atual:

- Tabela: `credit-operation-${env}`
- `PK = OPERATION#<idOperacao>`
- `SK = CURRENT`

Nao deve ser necessario varrer todo o historico para descobrir o status atual.

### Item de historico de status

Chaves:

- `PK = OPERATION#<idOperacao>`
- `SK = STATUS_HISTORY#<sequenciaStatus>#<eventId>`

Campos propostos:

- `idOperacao`
- `eventId`
- `correlationId`
- `statusAnterior`
- `statusNovo`
- `sequenciaStatus`
- `occurredAt`
- `processedAt`
- `source`
- `reason`

Consulta do historico de status:

- Tabela: `credit-operation-${env}`
- `PK = OPERATION#<idOperacao>`
- `SK begins_with STATUS_HISTORY#`

O historico de status deve ser append-only.

## Tabela `credit-operation-processing-${env}`

Responsavel por:

- Historico tecnico/auditoria do processamento dos eventos.
- Idempotencia por `eventId`.

### Item de processamento

Chaves:

- `PK = EVENT#<eventId>`
- `SK = PROCESSING`

Campos propostos:

- `eventId`
- `correlationId`
- `idOperacao`
- `idCliente`
- `messageId`
- `statusProcessamento`
- `receivedAt`
- `processingStartedAt`
- `processingFinishedAt`
- `processingDurationMs`
- `attempt`
- `failureReason`
- `rejectionReason`
- `payloadHash`
- `source`
- `expiresAt`

Consulta do processamento de um evento:

- Tabela: `credit-operation-processing-${env}`
- `PK = EVENT#<eventId>`
- `SK = PROCESSING`

## Padroes de acesso obrigatorios

### 1. Processar evento recebido da SQS

Usa:

- `eventId`
- `idOperacao`
- `status`
- `statusAnteriorEsperado`
- `sequenciaStatus`

Objetivo:

- Validar idempotencia.
- Buscar estado atual.
- Validar transicao.
- Atualizar `CURRENT`.
- Inserir `STATUS_HISTORY`.
- Registrar `PROCESSING`.

### 2. Consultar ultimo status atual da operacao

Consulta:

- Tabela: `credit-operation-${env}`
- `PK = OPERATION#<idOperacao>`
- `SK = CURRENT`

Nao deve ser necessario varrer historico para descobrir o status atual.

### 3. Consultar historico de status da operacao

Consulta:

- Tabela: `credit-operation-${env}`
- `PK = OPERATION#<idOperacao>`
- `SK begins_with STATUS_HISTORY#`

### 4. Consultar historico de processamento por evento

Consulta:

- Tabela: `credit-operation-processing-${env}`
- `PK = EVENT#<eventId>`
- `SK = PROCESSING`

## GSI

Nao criar GSI no bootstrap inicial.

Proposta futura:

Se houver necessidade de consultar operacoes por cliente, considerar GSI em `credit-operation-${env}`:

- `GSI1PK = CUSTOMER#<idCliente>`
- `GSI1SK = UPDATED_AT#<updatedAt>#OPERATION#<idOperacao>`

TODO: validar padrao de acesso, custo, cardinalidade e necessidade real antes de criar qualquer GSI.

Indice sem padrao de acesso validado aumenta custo e complexidade.

## Status de processamento propostos

Status de processamento iniciais:

- `RECEIVED`
- `PROCESSING`
- `PROCESSED`
- `REJECTED_OUT_OF_ORDER`
- `REJECTED_INVALID_CONTRACT`
- `REJECTED_INVALID_TRANSITION`
- `FAILED_RETRYABLE`
- `FAILED_NON_RETRYABLE`
- `SENT_TO_DLQ`

## Idempotencia

A idempotencia sera feita por `eventId` na tabela `credit-operation-processing-${env}`.

Antes de processar um evento, a aplicacao deve garantir que nao exista item:

- `PK = EVENT#<eventId>`
- `SK = PROCESSING`

com status ja processado/rejeitado de forma final.

O `MessageDeduplicationId` da SQS FIFO deve ser `eventId`, mas isso nao substitui a idempotencia persistida no DynamoDB.

## Regras de dominio na persistencia

- Nenhum status diferente de `PENDENTE` pode existir no DynamoDB se a operacao nao tiver passado antes por `PENDENTE`.
- A ordem dos eventos e importante.
- Evento fora de ordem deve ser rejeitado.
- O status atual deve ser consultado pelo item `CURRENT`.
- Historico de status deve ser append-only.
- Historico de processamento deve ser auditavel.

## SQS FIFO

O projeto deve usar SQS FIFO como recomendacao arquitetural inicial.

- `MessageGroupId = idOperacao`
- `MessageDeduplicationId = eventId`

Fila principal: `sqs-monitoring-credit-operation.fifo`.

DLQ: `sqs-monitoring-credit-operation-dlq.fifo`.

Politica inicial de retry, DLQ e backoff: `docs/technical-requirements.md`.

## Condicoes transacionais

Documentar como regra para implementacao futura.

### Evento `PENDENTE`

Para evento com status `PENDENTE`, a transacao deve garantir:

1. `eventId` ainda nao foi processado.
2. Item `CURRENT` ainda nao existe para `idOperacao`.
3. Criar item `CURRENT` com `statusAtual = PENDENTE`.
4. Inserir item `STATUS_HISTORY` inicial.
5. Registrar item `PROCESSING` como `PROCESSED`.

### Evento diferente de `PENDENTE`

Para eventos com status diferente de `PENDENTE`, a transacao deve garantir:

1. `eventId` ainda nao foi processado.
2. Item `CURRENT` existe para `idOperacao`.
3. `statusAtual == statusAnteriorEsperado`.
4. `ultimaSequenciaStatus < sequenciaStatus`.
5. `statusAtual` nao e estado final.
6. `passouPorPendente == true`.
7. Atualizar item `CURRENT`.
8. Inserir item `STATUS_HISTORY`.
9. Registrar item `PROCESSING` como `PROCESSED`.

Observacao tecnica:

Na implementacao com DynamoDB `TransactWriteItems`, nao usar duas acoes transacionais no mesmo item. Se for necessario validar e atualizar o item `CURRENT`, as condicoes devem ficar na propria operacao de `Update`.

## Eventos fora de ordem

Evento fora de ordem deve ser rejeitado.

Criterios de evento fora de ordem:

- `statusAnteriorEsperado` nao corresponde ao `statusAtual` persistido.
- `sequenciaStatus` e menor ou igual a `ultimaSequenciaStatus`.
- O evento tenta aplicar status avancado sem existir `PENDENTE` anterior.
- O evento tenta alterar uma operacao em estado final.
- O evento ja foi processado anteriormente.

Resultado esperado:

- Nao atualizar `CURRENT`.
- Nao inserir `STATUS_HISTORY` de transicao valida.
- Registrar processamento como `REJECTED_OUT_OF_ORDER` ou status equivalente.
- Registrar log e metrica.
- Preservar `correlationId`.
- Seguir a politica inicial de non-retryable definida em `docs/technical-requirements.md`.

## TTL e retencao

### `credit-operation-${env}`

- Sem TTL por padrao.
- Deve manter estado atual e historico de status.

### `credit-operation-processing-${env}`

- Deve possuir atributo `expiresAt`.
- TTL deve ser usado para retencao do historico tecnico de processamento.

Valores iniciais sugeridos:

- `local`: 7 dias.
- `dev`: 30 dias.
- `hom`: 90 dias.
- `prod`: 365 dias, com TODO para validar auditoria/compliance.

## Tipos de atributos

### IDs

Campos:

- `eventId`
- `correlationId`
- `idOperacao`
- `idCliente`
- `idConta`

Java:

- Preferir UUID quando o formato for UUID.
- Usar String quando o identificador externo nao garantir formato UUID.
- Validar formato quando aplicavel.

DynamoDB:

- String.

### Texto e enums

Campos:

- `tipoCredito`
- `status`
- `statusAtual`
- `statusAnteriorEsperado`
- `statusProcessamento`
- `source`
- `reason`
- `failureReason`
- `rejectionReason`

Java:

- String ou enum de dominio, conforme o caso.

DynamoDB:

- String.

### Valores monetarios

Campo:

- `valorSolicitado.amount`

Java:

- BigDecimal.

DynamoDB:

- Number.

Campo:

- `valorSolicitado.currency`

Java:

- String.

DynamoDB:

- String.

Valor padrao esperado:

- `BRL`.

### Datas

Campos:

- `dataSolicitacao`
- `occurredAt`
- `receivedAt`
- `processingStartedAt`
- `processingFinishedAt`
- `processedAt`
- `createdAt`
- `updatedAt`

Java:

- LocalDate para `dataSolicitacao`.
- Instant para timestamps.

DynamoDB:

- String em formato ISO-8601.

### Sequencia e duracao

Campos:

- `sequenciaStatus`
- `ultimaSequenciaStatus`
- `attempt`
- `processingDurationMs`
- `expiresAt`

Java:

- Long ou Integer conforme o campo.

DynamoDB:

- Number.

Observacao:

- `expiresAt` deve ser epoch timestamp em segundos para TTL.

### Booleanos

Campo:

- `passouPorPendente`

Java:

- boolean/Boolean.

DynamoDB:

- Boolean.

## Payload completo

Decisao inicial:

Nao persistir payload completo por padrao.

Persistir:

- `payloadHash`
- Campos tecnicos essenciais.
- Dados necessarios para rastreabilidade.

Se payload completo for exigido no futuro, documentar:

- Justificativa.
- Mascaramento.
- TTL.
- Impacto de custo.
- Risco de dados sensiveis.

## Politica de DLQ/retry

Politica inicial definida em `docs/technical-requirements.md`.

## Decisoes pendentes

- TODO: definir estrategia exata para registrar rejeicoes fora da transacao de sucesso.
- TODO: validar TTL de `prod` com auditoria/compliance.
- TODO: validar necessidade futura de GSI por cliente.
