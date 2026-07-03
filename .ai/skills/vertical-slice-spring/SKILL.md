# Skill: Vertical Slice Spring

Use esta skill para implementar uma funcionalidade pequena de ponta a ponta neste projeto Java/Spring Boot.

## Contexto do projeto

Aplicacao Java 25/Spring Boot 4.1.x, Maven, orientada a eventos, para processar eventos de solicitacao de credito vindos de SQS FIFO e persistir resultado no DynamoDB com operacao transacional.

Decisoes definitivas:

- Build tool: Maven.
- Nome da aplicacao: `credit-operation-processor`.
- Package base Java: `br.com.silas.creditoperationprocessor`.
- AWS SDK for Java 2.x via Maven BOM.
- Tabelas DynamoDB: `credit-operation-${env}` e `credit-operation-processing-${env}`.
- Fila principal: `sqs-monitoring-credit-operation.fifo`.
- DLQ: `sqs-monitoring-credit-operation-dlq.fifo`.

Ainda nao ha codigo de aplicacao, Maven Wrapper ou `pom.xml`.

## Objetivo

Guiar uma mudanca incremental que atravesse entrada por evento, regra de dominio, persistencia, auditoria e testes sem criar acoplamento desnecessario.

## Procedimento

1. Leia `docs/context-map.md`.
2. Confirme o caso de uso e o contrato esperado.
3. Verifique `.ai/checklists/event-contract.md`.
4. Verifique `.ai/checklists/credit-operation-status-transition.md` quando a mudanca envolver status.
5. Verifique `docs/dynamodb-model.md` e `.ai/checklists/dynamodb-model.md` quando a mudanca envolver persistencia.
6. Verifique `docs/technical-requirements.md` quando a mudanca envolver build, AWS SDK, SQS, retry ou DLQ.
7. Identifique consumer, handler, dominio, persistencia, auditoria e testes existentes.
8. Siga o padrao real do projeto antes de criar nova abstracao.
9. Implemente a menor fatia funcional verificavel.
10. Adicione ou ajuste testes proporcionais ao risco.
11. Rode validacoes Maven documentadas em `docs/testing-guide.md`.

## Regras de dominio

Transicoes validas:

- `PENDENTE` -> `EM_ANALISE`
- `PENDENTE` -> `CANCELADA`
- `EM_ANALISE` -> `APROVADA`
- `EM_ANALISE` -> `REPROVADA`
- `EM_ANALISE` -> `CANCELADA`
- `APROVADA`, `REPROVADA` e `CANCELADA` como estados finais propostos.

Regras obrigatorias:

- Nenhum status diferente de `PENDENTE` pode existir no DynamoDB se a operacao nao tiver passado antes por `PENDENTE`.
- Evento fora de ordem deve ser rejeitado.

## Persistencia e auditoria

Antes de implementar persistencia, confirme:

- Consulta de status atual por item `CURRENT`.
- Insercao append-only em `STATUS_HISTORY`.
- Registro de processamento por `EVENT#<eventId>` e `PROCESSING`.
- Uso de `payloadHash` em vez de payload completo por padrao.
- Condicoes transacionais para idempotencia, ordem e consistencia.
- Ausencia de GSI no bootstrap inicial.
- TTL por `expiresAt` em `credit-operation-processing-${env}`.

## SQS FIFO

Recomendacao arquitetural inicial:

- `MessageGroupId = idOperacao`.
- `MessageDeduplicationId = eventId`.

## Retry e DLQ

- Retryable: registrar `FAILED_RETRYABLE` e nao remover a mensagem.
- Non-retryable: registrar `REJECTED_*` ou `FAILED_NON_RETRYABLE` e remover apos registrar rejeicao.
- Configuracao inicial: `visibilityTimeout = 60 segundos`, `maxReceiveCount = 5`, `messageRetentionPeriod = 4 dias`.

## Confirmacao obrigatoria

Antes de seguir, peca confirmacao se a mudanca exigir:

- Novo contrato ou alteracao de payload de evento.
- Mudanca de transicao de status.
- Definicao de idempotencia.
- Alteracao de estrategia SQS, retry ou DLQ.
- Alteracao de modelo, chave, condicao, GSI, TTL, retencao ou transacao DynamoDB.
- Nova dependencia.
- Mudanca de autenticacao, autorizacao, infraestrutura ou arquitetura.

## Saida recomendada

- Arquivos alterados.
- Decisoes tomadas.
- Testes executados.
- Riscos restantes.
