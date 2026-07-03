Vamos iniciar o bootstrap do projeto Spring Boot com Maven.

Antes de alterar arquivos, leia:

- AGENTS.md
- docs/context-map.md
- docs/technical-requirements.md
- docs/event-contract.md
- docs/dynamodb-model.md
- docs/testing-guide.md
- docs/observability.md

Depois apresente um plano curto e execute o bootstrap.

Objetivo:

Criar a base inicial de uma aplicação Java/Spring Boot para processar eventos de operações de crédito.

Decisões técnicas:

- Nome da aplicação: credit-operation-processor
- Package base: br.com.creditoperationprocessor
- Java: 25
- Spring Boot: linha 4.1.x
- Build tool: Maven
- AWS SDK: AWS SDK for Java 2.x via Maven BOM
- SQS FIFO
- DynamoDB
- Docker Compose + LocalStack
- JUnit 5, Mockito, AssertJ
- Testcontainers + LocalStack
- Spring Boot Actuator

Criar:

- pom.xml
- Maven Wrapper
- docker-compose.yml
- localstack/init-aws.sh
- src/main/java/...
- src/test/java/...
- application.yml
- application-local.yml
- application-dev.yml
- application-hom.yml

Criar testes unitários para:
- transição válida
- transição inválida
- status final não pode mudar
- status diferente de PENDENTE sem PENDENTE anterior
- evento fora de ordem
- contrato inválido

Criar teste integrado com LocalStack para:
- subir LocalStack
- criar fila e tabelas
- enviar evento PENDENTE
- processar evento
- persistir CURRENT
- persistir STATUS_HISTORY
- persistir PROCESSING
- validar idempotência

Ao final, execute:

mvnw.cmd test
docker compose config

Responda com:

1. Plano executado
2. Arquivos criados
3. Arquivos alterados
4. Dependências adicionadas
5. Comandos executados e resultado
6. O que não foi possível validar
7. Riscos restantes
8. Próximo passo recomendado