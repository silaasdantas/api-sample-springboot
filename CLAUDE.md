# Instrucoes para Claude Code

Este repositorio usa `AGENTS.md` como fonte principal de instrucoes para agentes de IA.

Leia primeiro:

1. `AGENTS.md`
2. `docs/context-map.md`
3. `docs/technical-requirements.md`, se a tarefa envolver bootstrap, build, SQS, AWS SDK, retry ou DLQ
4. `docs/event-contract.md`, se a tarefa envolver contrato de evento
5. `docs/architecture.md`, se a tarefa envolver fluxo SQS, DynamoDB, idempotencia ou status de credito
6. `docs/dynamodb-model.md`, se a tarefa envolver persistencia, historico, transacao ou auditoria
7. `.ai/README.md`, quando precisar de skills, agentes ou checklists

## Economia de contexto

- Comece pelo mapa de contexto antes de abrir muitos arquivos.
- Leia somente os arquivos necessarios para a tarefa atual.
- Evite recarregar arquivos grandes quando um resumo confiavel em `docs/` for suficiente.
- Quando encontrar informacao faltante, prefira registrar `TODO: preencher` em documentacao apropriada em vez de inferir detalhes especificos.

## Contexto critico

O projeto e uma aplicacao Java 25/Spring Boot orientada a eventos para operacoes de credito.

Decisoes definitivas:

- Build tool: Maven.
- Spring Boot: linha 4.1.x.
- Nome da aplicacao: `credit-operation-processor`.
- Package Java: `br.com.creditoperationprocessor`.
- Estrutura Java principal: `src/main/java/br/com/creditoperationprocessor/`.
- Estrutura Java de testes: `src/test/java/br/com/creditoperationprocessor/`.
- AWS SDK for Java 2.x via Maven BOM.
- Tabelas DynamoDB: `credit-operation-${env}` e `credit-operation-processing-${env}`.
- Fila principal: `sqs-monitoring-credit-operation.fifo`.
- DLQ: `sqs-monitoring-credit-operation-dlq.fifo`.

Pontos que nao devem ser inferidos:

- GSIs definitivos.
- Endpoints REST.
- Infraestrutura adicional.
- Configuracoes especificas de producao nao documentadas.

## Confirmacoes obrigatorias

Siga as confirmacoes obrigatorias descritas em `AGENTS.md` antes de alterar contratos publicos, schemas de evento, transicoes de status, infraestrutura, dependencias, secrets, migrations, modelo DynamoDB ou arquitetura.
