# Checklist de contrato de evento

Use este checklist para eventos de operacoes de credito consumidos via SQS FIFO.

Contrato de referencia: `docs/event-contract.md`.

## Identificacao

- [ ] `schemaVersion` foi informado.
- [ ] `eventId` foi informado e possui formato valido quando UUID.
- [ ] `correlationId` foi informado e preservado.
- [ ] `idOperacao` foi informado.
- [ ] `idCliente` foi informado.
- [ ] `idConta` foi informado.
- [ ] `source` foi informado.

## Payload obrigatorio

- [ ] `tipoCredito` esta presente e possui valor valido.
- [ ] `valorSolicitado.amount` esta presente e representa valor monetario valido.
- [ ] `valorSolicitado.currency` esta presente; padrao esperado `BRL`.
- [ ] `dataSolicitacao` esta presente em formato de data.
- [ ] `status` esta presente e possui valor valido.
- [ ] `sequenciaStatus` esta presente.
- [ ] `occurredAt` esta presente em formato timestamp.
- [ ] `statusAnteriorEsperado` esta presente quando `status != PENDENTE`.

## Valores validos

Status:

- [ ] `PENDENTE`
- [ ] `EM_ANALISE`
- [ ] `APROVADA`
- [ ] `REPROVADA`
- [ ] `CANCELADA`

Tipos de credito:

- [ ] `IMOBILIARIO`
- [ ] `CARTAO`
- [ ] `CREDITO_CONTA`
- [ ] `VEICULO`
- [ ] `CONSIGNADO`
- [ ] `PESSOAL`
- [ ] `OUTROS`

## Processamento

- [ ] Idempotencia persistida por `eventId` foi considerada.
- [ ] `MessageDeduplicationId = eventId`.
- [ ] `MessageGroupId = idOperacao`.
- [ ] Eventos fora de ordem sao rejeitados.
- [ ] Falhas retryable nao removem mensagem da SQS.
- [ ] Falhas non-retryable removem mensagem apos registrar rejeicao.
- [ ] Historico de processamento registra recebimento, inicio, fim, status, tentativa e motivo de falha/rejeicao.
- [ ] Payload completo nao e persistido por padrao; `payloadHash` e preferido.

## Dominio

- [ ] Transicao de status e valida.
- [ ] Estados finais nao sao alterados.
- [ ] Evento invalido nao sobrescreve estado existente.
- [ ] Ultimo status atual e consultavel pelo item `CURRENT`, sem scan no historico.
- [ ] Nenhum status diferente de `PENDENTE` existe sem passagem previa por `PENDENTE`.

