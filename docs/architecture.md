# Arquitetura

## Visao geral

Aplicacao Java/Spring Boot, orientada a eventos, para processamento de eventos de operacoes de credito.

Fluxo alvo:

1. Consumir mensagem de uma fila SQS FIFO.
2. Validar contrato da mensagem.
3. Identificar a solicitacao de credito.
4. Aplicar regras de negocio relacionadas a transicao de status.
5. Persistir a mudanca no DynamoDB usando operacao transacional.
6. Confirmar/remover a mensagem do SQS somente apos sucesso da persistencia.
7. Registrar logs, metricas e correlation id.

## Build

O projeto deve usar Maven.

Nome da aplicacao:

- `credit-operation-processor`

Package base Java:

- `br.com.creditoperationprocessor`

Spring Boot:

- Linha 4.1.x compativel com Java 25.
- Durante o bootstrap, usar a versao patch estavel mais recente da linha 4.1.x.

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

## Limite transacional

Nao existe transacao unica entre SQS e DynamoDB.

A decisao arquitetural esperada e:

- A transacao ocorre no DynamoDB.
- A transacao pode envolver as duas tabelas DynamoDB.
- A mensagem do SQS so deve ser removida/confirmada depois que a persistencia transacional for concluida com sucesso.
- Em caso de falha antes da confirmacao, a mensagem pode ser entregue novamente.
- O consumidor deve ser idempotente.

TODO: definir estrategia concreta de ack/delete conforme biblioteca de SQS escolhida.

## Componentes esperados

Os nomes abaixo sao conceituais e nao representam classes ja existentes.

- Consumer SQS FIFO: recebe mensagens e preserva correlation id.
- Validador de contrato: valida estrutura e semantica minima do evento.
- Handler de processamento: coordena validacao, regra de negocio e persistencia.
- Motor de transicao de status: valida mudancas permitidas e ordem de eventos.
- Repositorio DynamoDB: executa operacao transacional.
- Auditoria de processamento: registra recebimento, inicio, fim, tentativa, resultado e falhas.
- Tratador de erro: diferencia falhas transitorias e nao recuperaveis.
- Observabilidade: logs estruturados, metricas e tracing/correlation id.

Package base definido: `br.com.creditoperationprocessor`.

Estrutura Java esperada:

- `src/main/java/br/com/creditoperationprocessor/CreditOperationProcessorApplication.java`
- `src/main/java/br/com/creditoperationprocessor/shared/`
- `src/main/java/br/com/creditoperationprocessor/features/`
- `src/test/java/br/com/creditoperationprocessor/`

TODO: definir nomes reais de classes quando o codigo for criado.

## Dominio

Status conhecidos:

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

Regra obrigatoria:

- Nenhum status diferente de `PENDENTE` pode existir no DynamoDB se a operacao nao tiver passado antes por `PENDENTE`.
- A ordem dos eventos e importante.
- Evento fora de ordem deve ser rejeitado.

## Contrato de evento

Contrato inicial do projeto: `docs/event-contract.md`.

## Persistencia DynamoDB

A persistencia deve usar operacao transacional no DynamoDB.

Detalhes de modelagem ficam em `docs/dynamodb-model.md`.

Tabelas definidas:

- `credit-operation-${env}`: estado atual da operacao de credito e historico append-only de transicoes de status.
- `credit-operation-processing-${env}`: historico tecnico/auditoria do processamento dos eventos e idempotencia por `eventId`.

Pontos importantes:

- O ultimo status deve ser obtido pelo item `PK = OPERATION#<idOperacao>` e `SK = CURRENT`.
- Nao deve ser necessario varrer todo o historico para descobrir o status atual.
- O historico de status deve ser consultado por `PK = OPERATION#<idOperacao>` com `SK begins_with STATUS_HISTORY#`.
- O processamento de um evento deve ser consultado por `PK = EVENT#<eventId>` e `SK = PROCESSING`.
- Nao criar GSI no bootstrap inicial.
- GSI por cliente permanece proposta futura ate validacao de padrao de acesso, custo e cardinalidade.
- Evitar guardar payload completo por padrao; preferir `payloadHash` e campos tecnicos essenciais.
- `credit-operation-processing-${env}` deve possuir `expiresAt` para TTL do historico tecnico.

## SQS FIFO, retry e DLQ

O projeto deve usar SQS FIFO.

Fila principal:

- `sqs-monitoring-credit-operation.fifo`

DLQ:

- `sqs-monitoring-credit-operation-dlq.fifo`

- `MessageGroupId = idOperacao`
- `MessageDeduplicationId = eventId`

Eventos duplicados e reentregas sao esperados e devem ser seguros.

Eventos fora de ordem devem ser rejeitados.

Politica inicial de retry, DLQ e backoff: `docs/technical-requirements.md`.

## Decisoes conhecidas

- Java 25 e Spring Boot serao usados.
- Spring Boot sera usado na linha 4.1.x.
- Maven sera usado como build tool.
- AWS SDK for Java 2.x sera usado via Maven BOM.
- A aplicacao sera orientada a eventos.
- Entrada principal sera SQS FIFO.
- Fila principal sera `sqs-monitoring-credit-operation.fifo`.
- DLQ sera `sqs-monitoring-credit-operation-dlq.fifo`.
- Persistencia alvo sera DynamoDB.
- Os nomes por ambiente serao `credit-operation-${env}` e `credit-operation-processing-${env}`.
- Persistencia de mudanca de status deve ser transacional no DynamoDB.
- Confirmacao/remocao da mensagem SQS so deve ocorrer apos persistencia bem-sucedida.
- Historico de status deve ser append-only.
- Historico de processamento deve ser auditavel.
- Idempotencia sera feita por `eventId` em `credit-operation-processing-${env}`.

Registre decisoes arquiteturais formais em `docs/adr/`.

## Riscos e pontos de atencao

- Duplicidade de mensagens do SQS.
- Eventos fora de ordem.
- Falha entre persistencia no DynamoDB e confirmacao/remocao da mensagem no SQS.
- Sobrescrita indevida de status sem validar transicao.
- Crescimento de historicos e custo de armazenamento/leitura no DynamoDB.
- GSI criado sem padrao de acesso validado.
- Registro de payload completo sem mascaramento, TTL ou justificativa.
- Bootstrap deve escolher a versao patch estavel mais recente do Spring Boot 4.1.x.
- Vazamento de dados sensiveis em logs.
- Perda de correlation id entre etapas.
- TTL de producao para historico de processamento e 365 dias, com validacao posterior de auditoria/compliance.
