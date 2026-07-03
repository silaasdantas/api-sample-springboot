Leia os arquivos de instrução e contexto do projeto:

- AGENTS.md
- docs/context-map.md
- docs/technical-requirements.md
- docs/event-contract.md
- docs/dynamodb-model.md
- docs/testing-guide.md
- docs/observability.md
- .ai/skills/spring-vertical-slice-structure/SKILL.md, se existir

Depois revise a estrutura atual do código.

Não altere arquivos ainda.

Objetivo:
Preparar a implementação do polling real da SQS para a fila FIFO sqs-monitoring-credit-operation.fifo.

Verifique:

1. Se o package base está correto.
2. Se a estrutura da feature está organizada corretamente.
3. Se já existe algum poller/consumer criado.
4. Se o use case atual já processa eventos corretamente.
5. Se o repository atual já persiste CURRENT, STATUS_HISTORY e PROCESSING.
6. Se a idempotência por eventId já existe.
7. Se existe delete seguro da mensagem SQS.
8. Se erros retryable e non-retryable já estão classificados.
9. Se os testes atuais cobrem o fluxo SQS + DynamoDB.

Ao final, responda com:

- Estado atual da implementação
- O que já existe
- O que falta para o polling real
- Arquivos que pretende alterar
- Arquivos que pretende criar
- Riscos
- Plano de implementação em passos pequenos

Não implemente ainda.