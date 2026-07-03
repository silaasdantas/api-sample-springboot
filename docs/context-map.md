# Mapa de contexto

Este arquivo deve ser o primeiro ponto de leitura para agentes de IA.

## Objetivo do projeto

Aplicacao Java/Spring Boot para processar eventos de operacoes de credito.

O fluxo alvo e consumir mensagens de uma fila SQS FIFO, validar o contrato do evento, identificar a solicitacao de credito, aplicar regras de transicao de status e persistir o resultado no DynamoDB usando operacao transacional.

## Stack principal

- Linguagem: Java 25.
- Framework: Spring Boot 4.1.x.
- Build tool: Maven.
- Nome da aplicacao: `credit-operation-processor`.
- Package base Java: `br.com.creditoperationprocessor`.
- AWS SDK: AWS SDK for Java 2.x via Maven BOM.
- Entrada principal: consumidor de fila SQS FIFO.
- Persistencia alvo: DynamoDB com operacao transacional.

Referencias:

- Requisitos tecnicos: `docs/technical-requirements.md`.
- Contrato de evento: `docs/event-contract.md`.
- Modelagem DynamoDB: `docs/dynamodb-model.md`.

## Dominio

Dominio: operacoes de credito.

Status validos:

- `PENDENTE`
- `EM_ANALISE`
- `APROVADA`
- `REPROVADA`
- `CANCELADA`

Transicoes validas:

- `PENDENTE` -> `EM_ANALISE`
- `PENDENTE` -> `CANCELADA`
- `EM_ANALISE` -> `APROVADA`
- `EM_ANALISE` -> `REPROVADA`
- `EM_ANALISE` -> `CANCELADA`

Estados finais:

- `APROVADA`
- `REPROVADA`
- `CANCELADA`

Regras obrigatorias:

- Nenhum status diferente de `PENDENTE` pode existir no DynamoDB se a operacao nao tiver passado antes por `PENDENTE`.
- A ordem dos eventos e importante.
- Evento fora de ordem deve ser rejeitado.
- Evento nao pode alterar operacao em estado final.

## Estrutura relevante

Estrutura Java esperada:

- `src/main/java/br/com/creditoperationprocessor/CreditOperationProcessorApplication.java`
- `src/main/java/br/com/creditoperationprocessor/shared/`
- `src/main/java/br/com/creditoperationprocessor/features/`
- `src/test/java/br/com/creditoperationprocessor/`

A pasta `silas` nao deve existir na estrutura Java.

Estrutura de documentacao e agentes:

- `AGENTS.md`: instrucoes principais para agentes.
- `CLAUDE.md`: instrucoes especificas para Claude Code.
- `docs/`: contexto tecnico estavel.
- `.ai/checklists/`: checklists de revisao e contrato.
- `.ai/skills/`: procedimentos reutilizaveis.
- `.ai/agents/`: papeis especializados.

## Pontos de entrada

Ponto de entrada esperado:

- Consumer de SQS FIFO para eventos de solicitacao de credito.

Fila principal:

- `sqs-monitoring-credit-operation.fifo`

DLQ:

- `sqs-monitoring-credit-operation-dlq.fifo`

Configuracao logica:

- `MessageGroupId = idOperacao`
- `MessageDeduplicationId = eventId`

Componentes de codigo podem evoluir conforme a implementacao, preservando o package base oficial.

## Persistencia

Persistencia alvo:

- DynamoDB.
- Mudanca de status deve ser persistida com operacao transacional no DynamoDB.
- O projeto deve usar duas tabelas DynamoDB separadas: `credit-operation-${env}` e `credit-operation-processing-${env}`.

Responsabilidades:

- `credit-operation-${env}`: estado atual da operacao de credito e historico append-only das transicoes de status.
- `credit-operation-processing-${env}`: historico tecnico/auditoria do processamento dos eventos e idempotencia por `eventId`.

Pontos obrigatorios:

- Nao existe transacao unica entre SQS e DynamoDB.
- A mensagem SQS so deve ser confirmada/removida apos sucesso da persistencia.
- O processamento deve ser idempotente por `eventId` persistido no DynamoDB.
- `MessageDeduplicationId = eventId` nao substitui idempotencia persistida.
- O status atual deve ser obtido pelo item `CURRENT`, sem varrer historico.
- Historico de status deve ser append-only.
- Historico de processamento deve ser auditavel.
- Nao criar GSI no bootstrap inicial.

## Configuracoes

Configuracoes esperadas:

- Ambiente `${env}`.
- Regiao AWS.
- Fila SQS FIFO principal.
- DLQ.
- Tabelas DynamoDB.
- Visibility timeout.
- Max receive count.
- Message retention period.
- Propagacao de correlation id.

## Testes

Validacoes esperadas:

- Contrato do evento.
- Transicoes de status permitidas e negadas.
- Regra obrigatoria de passagem previa por `PENDENTE`.
- Rejeicao de evento fora de ordem.
- Idempotencia por `eventId`.
- Falhas transitorias com retry.
- Falhas non-retryable com rejeicao registrada.
- Persistencia transacional no DynamoDB.
- Historico append-only de transicoes de status.
- Historico/auditoria de processamento de eventos.
- Confirmacao da mensagem SQS somente apos persistencia bem-sucedida.

## Comandos comuns

Maven e o build tool definido para o projeto.

Comandos esperados futuramente:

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

TODO: criar Maven Wrapper (`mvnw`/`mvnw.cmd`) durante o bootstrap do projeto.

## Arquivos que exigem cuidado

- Contrato de evento: `docs/event-contract.md`.
- Requisitos tecnicos: `docs/technical-requirements.md`.
- Modelo DynamoDB: `docs/dynamodb-model.md`.
- Politicas de retry e erro: `docs/technical-requirements.md`.
- Observabilidade: `docs/observability.md`.

## Regras de contexto para agentes

- Leia este arquivo antes de explorar o repositorio.
- Nao invente endpoints REST, infraestrutura adicional, dependencias ou configuracoes de producao.
- Abra somente os arquivos necessarios para a tarefa.
- Registre lacunas como `TODO: preencher`.
- Peca confirmacao antes de alterar contrato de evento, estrategia de idempotencia, transicoes de status, modelagem DynamoDB, infraestrutura, dependencias ou arquitetura.
