# Requisitos tecnicos

Este documento concentra decisoes tecnicas fechadas para orientar o bootstrap e futuras implementacoes.

## Plataforma

- Java: 25.
- Spring Boot: linha 4.1.x.
- Build tool: Maven.
- Nome da aplicacao: `credit-operation-processor`.
- Package base Java: `br.com.creditoperationprocessor`.

Estrutura Java esperada:

- `src/main/java/br/com/creditoperationprocessor/CreditOperationProcessorApplication.java`
- `src/main/java/br/com/creditoperationprocessor/shared/`
- `src/main/java/br/com/creditoperationprocessor/features/`
- `src/test/java/br/com/creditoperationprocessor/`

A pasta `silas` nao deve existir na estrutura Java.

Durante o bootstrap, usar a versao patch estavel mais recente da linha Spring Boot 4.1.x disponivel.

## Build Maven

Comandos esperados:

```bash
./mvnw test
./mvnw clean verify
./mvnw spring-boot:run
```

No Windows:

```cmd
mvnw.cmd test
mvnw.cmd clean verify
mvnw.cmd spring-boot:run
```

TODO: criar Maven Wrapper (`mvnw`/`mvnw.cmd`) durante o bootstrap.

## AWS SDK

Usar AWS SDK for Java 2.x via Maven BOM.

AWS SDK for Java 2.x e a linha atual/GA para Java neste projeto. A versao exata do BOM deve ser definida no `pom.xml` durante o bootstrap com a versao estavel mais recente disponivel.

Servicos AWS previstos:

- SQS.
- DynamoDB.

## SQS FIFO

Fila principal:

- `sqs-monitoring-credit-operation.fifo`

DLQ:

- `sqs-monitoring-credit-operation-dlq.fifo`

Configuracao logica:

- `MessageGroupId = idOperacao`
- `MessageDeduplicationId = eventId`

## Retry, DLQ e backoff

### Erros retryable

Considerar retryable:

- Erro temporario de rede.
- Timeout.
- Throttling AWS.
- Erro 5xx de dependencia.
- Indisponibilidade temporaria do DynamoDB/SQS/LocalStack.
- Falha transitoria de infraestrutura.

Comportamento:

1. Registrar processamento como `FAILED_RETRYABLE`.
2. Nao remover a mensagem da SQS.
3. Permitir retry pela propria SQS apos visibility timeout.
4. Apos `maxReceiveCount`, mensagem deve ir para DLQ.

Configuracao inicial:

- `visibilityTimeout = 60 segundos`
- `maxReceiveCount = 5`
- `messageRetentionPeriod = 4 dias`

### Erros non-retryable

Considerar non-retryable:

- Contrato invalido.
- Campo obrigatorio ausente.
- Status invalido.
- `tipoCredito` invalido.
- Evento fora de ordem.
- Transicao invalida.
- Tentativa de alterar estado final.
- Evento duplicado ja processado.

Comportamento:

1. Registrar processamento como status `REJECTED_*` ou `FAILED_NON_RETRYABLE`.
2. Registrar motivo da rejeicao/falha.
3. Preservar `correlationId`.
4. Nao atualizar `CURRENT`.
5. Nao inserir `STATUS_HISTORY` de transicao valida.
6. Remover mensagem da fila principal apos registrar a rejeicao.

TODO: decidir se eventos non-retryable tambem devem ser publicados manualmente na DLQ ou em fila de rejeitados para investigacao operacional.

## Alarmes e metricas

Obrigatorio para dev/hom/prod:

- Mensagens visiveis na DLQ maior que zero.
- Idade da mensagem mais antiga na fila principal.
- Aumento de `FAILED_RETRYABLE`.
- Aumento de `FAILED_NON_RETRYABLE`.
- Aumento de `REJECTED_OUT_OF_ORDER`.
- Aumento de rejeicoes por contrato invalido.
- Aumento de `ConditionalCheckFailed` no DynamoDB.
- Latencia media/p95 de processamento.
- Quantidade de eventos processados com sucesso.

No ambiente local, alarmes podem ficar apenas documentados.

## Dados sensiveis e payload

- Nao persistir payload completo por padrao.
- Persistir `payloadHash`, campos tecnicos essenciais e dados necessarios para rastreabilidade.
- Se payload completo for exigido no futuro, documentar justificativa, mascaramento, TTL, custo e risco de dados sensiveis.

## GSI

- Nao criar GSI no bootstrap inicial.
- GSI por cliente fica como proposta futura, condicionada a padrao de acesso validado.
