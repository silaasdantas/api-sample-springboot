# Guia de testes

## Estrategia

Os testes devem validar contrato de evento, regras de transicao de status, idempotencia, comportamento com SQS FIFO, politica de retry/rejeicao e persistencia transacional no DynamoDB.

O projeto usa Maven como build tool. Como o codigo ainda nao existe, os comandos abaixo sao esperados futuramente apos bootstrap com Maven Wrapper.

Referencias:

- Requisitos tecnicos: `docs/technical-requirements.md`.
- Contrato de evento: `docs/event-contract.md`.
- Modelo DynamoDB: `docs/dynamodb-model.md`.

## Tipos de teste

- Unitarios: validar regras de transicao, validacao de contrato, tipos de credito e classificacao de erros.
- Integracao: validar consumer SQS FIFO, persistencia no DynamoDB e operacao transacional.
- Contrato: validar payload do evento, campos obrigatorios, status, tipos de credito e semantica.
- Resiliencia: validar retry, duplicidade, eventos fora de ordem e falhas entre DynamoDB e SQS.
- Auditoria: validar historico de processamento e historico append-only de status.
- Observabilidade: validar logs/metrica/correlation id quando houver suporte implementado.
- End-to-end: validar fluxo completo quando houver ambiente local ou controlado.

## Cenarios obrigatorios

- Evento valido com transicao permitida.
- Evento valido com transicao negada.
- Evento com payload invalido.
- Evento com campo obrigatorio ausente.
- Evento com `tipoCredito` invalido.
- Evento duplicado ja processado.
- Evento fora de ordem rejeitado.
- Tentativa de alterar operacao em estado final.
- Nenhum status diferente de `PENDENTE` existe sem passagem previa por `PENDENTE`.
- Evento `PENDENTE` cria `CURRENT`, insere `STATUS_HISTORY` inicial e registra `PROCESSING` como `PROCESSED`.
- Evento diferente de `PENDENTE` exige `CURRENT` existente, `statusAtual == statusAnteriorEsperado`, `ultimaSequenciaStatus < sequenciaStatus`, `passouPorPendente == true` e estado atual nao final.
- Falha retryable registra `FAILED_RETRYABLE` e nao remove mensagem da SQS.
- Falha non-retryable registra `REJECTED_*` ou `FAILED_NON_RETRYABLE` e remove mensagem apos registrar rejeicao.
- Sucesso no DynamoDB seguido de reentrega da mesma mensagem.
- Mensagem SQS nao confirmada antes da persistencia.
- Correlation id preservado nos logs e chamadas internas.
- Consulta de status atual por item `CURRENT`, sem varrer historico.
- Insercao append-only em `STATUS_HISTORY`.
- Registro de processamento com timestamps, tentativa, status, `expiresAt` e motivo de falha/rejeicao.
- Payload completo nao e persistido por padrao; `payloadHash` e preferido.
- SQS FIFO usa `MessageGroupId = idOperacao` e `MessageDeduplicationId = eventId`.
- `MessageDeduplicationId` nao substitui idempotencia persistida em `credit-operation-processing-${env}`.
- Nenhum GSI e criado no bootstrap inicial.

## Transicoes validas a testar

- `PENDENTE` -> `EM_ANALISE`
- `PENDENTE` -> `CANCELADA`
- `EM_ANALISE` -> `APROVADA`
- `EM_ANALISE` -> `REPROVADA`
- `EM_ANALISE` -> `CANCELADA`
- Estados finais `APROVADA`, `REPROVADA` e `CANCELADA` nao devem transicionar.

## Status de processamento a testar

- `RECEIVED`
- `PROCESSING`
- `PROCESSED`
- `REJECTED_OUT_OF_ORDER`
- `REJECTED_INVALID_CONTRACT`
- `REJECTED_INVALID_TRANSITION`
- `FAILED_RETRYABLE`
- `FAILED_NON_RETRYABLE`
- `SENT_TO_DLQ`

## Comandos

Comandos esperados futuramente:

```bash
./mvnw test
./mvnw clean verify
```

No Windows:

```cmd
mvnw.cmd test
mvnw.cmd clean verify
```

TODO: criar Maven Wrapper (`mvnw`/`mvnw.cmd`) durante o bootstrap do projeto.

## Como escolher a validacao

1. Comece pelo teste mais especifico da regra ou contrato alterado.
2. Rode testes de integracao quando houver SQS, DynamoDB ou operacao transacional envolvida.
3. Rode testes de contrato quando payload, versionamento ou semantica do evento mudar.
4. Rode testes de modelagem quando chaves, historicos, TTL ou condicoes transacionais mudarem.
5. Rode `./mvnw clean verify` quando a mudanca afetar fluxo de processamento.

## Registro ao finalizar

Informe:

- Comandos executados.
- Resultado.
- O que nao foi testado.
- Riscos restantes.
- Validacao manual recomendada, se aplicavel.

