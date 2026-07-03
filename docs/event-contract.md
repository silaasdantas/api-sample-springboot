# Contrato de evento

Este documento registra o contrato inicial do evento de operacao de credito consumido pela aplicacao.

## Contrato inicial

```json
{
  "schemaVersion": "1.0",
  "eventId": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
  "correlationId": "8bc3f1a0-1e2b-4b8e-8e21-2b7a9a2a0001",
  "idOperacao": "f47ac10b-58cc-4372-a567-0e02b2c3d479",
  "idCliente": "cliente-123",
  "idConta": "conta-456",
  "tipoCredito": "IMOBILIARIO",
  "valorSolicitado": {
    "amount": "350000.00",
    "currency": "BRL"
  },
  "dataSolicitacao": "2026-07-03",
  "statusAnteriorEsperado": "PENDENTE",
  "status": "EM_ANALISE",
  "sequenciaStatus": 2,
  "occurredAt": "2026-07-03T10:30:00Z",
  "source": "credit-origin-system",
  "reason": "Solicitacao enviada para analise",
  "metadata": {}
}
```

## Campos obrigatorios

- `schemaVersion`
- `eventId`
- `correlationId`
- `idOperacao`
- `idCliente`
- `idConta`
- `tipoCredito`
- `valorSolicitado.amount`
- `valorSolicitado.currency`
- `dataSolicitacao`
- `status`
- `sequenciaStatus`
- `occurredAt`
- `source`

Campo recomendado e obrigatorio para status diferente de `PENDENTE`:

- `statusAnteriorEsperado`

Para evento `PENDENTE`, `statusAnteriorEsperado` pode ser `null` ou ausente.

## Status validos

- `PENDENTE`
- `EM_ANALISE`
- `APROVADA`
- `REPROVADA`
- `CANCELADA`

## Transicoes validas

- `PENDENTE` -> `EM_ANALISE`
- `PENDENTE` -> `CANCELADA`
- `EM_ANALISE` -> `APROVADA`
- `EM_ANALISE` -> `REPROVADA`
- `EM_ANALISE` -> `CANCELADA`

Estados finais:

- `APROVADA`
- `REPROVADA`
- `CANCELADA`

## Tipos de credito validos

- `IMOBILIARIO`
- `CARTAO`
- `CREDITO_CONTA`
- `VEICULO`
- `CONSIGNADO`
- `PESSOAL`
- `OUTROS`

## Regras de processamento

- Nenhum status diferente de `PENDENTE` pode existir se a operacao nao passou antes por `PENDENTE`.
- Evento fora de ordem deve ser rejeitado.
- Evento nao pode alterar operacao em estado final.
- Historico de status deve ser append-only.
- Status atual deve ficar no item `CURRENT`.
- `MessageGroupId = idOperacao`.
- `MessageDeduplicationId = eventId`.

## Tipos por campo

- IDs UUID: preferir UUID em Java quando o formato for UUID; DynamoDB String.
- Identificadores externos sem garantia de UUID: Java String; DynamoDB String.
- Textos/enums: Java String ou enum de dominio; DynamoDB String.
- `valorSolicitado.amount`: Java BigDecimal; DynamoDB Number.
- `valorSolicitado.currency`: Java String; DynamoDB String; valor padrao esperado `BRL`.
- `dataSolicitacao`: Java LocalDate; DynamoDB String ISO-8601.
- Timestamps: Java Instant; DynamoDB String ISO-8601.
- Sequencias e duracoes: Java Long ou Integer conforme o campo; DynamoDB Number.
- `expiresAt`: epoch timestamp em segundos para TTL.
- `passouPorPendente`: Java boolean/Boolean; DynamoDB Boolean.

