# Observabilidade

## Objetivo

Documentar padroes de logs, metricas, tracing e diagnostico para o processamento de eventos de operacoes de credito.

## Correlation id

Todas as etapas devem preservar `correlationId`:

- Recebimento da mensagem SQS FIFO.
- Validacao do contrato.
- Aplicacao das regras de transicao.
- Persistencia transacional no DynamoDB.
- Registro do historico de processamento em `credit-operation-processing-${env}`.
- Tratamento de erro, retry ou envio para DLQ.

## Logs

Logs devem ser estruturados o suficiente para diagnostico e nao devem expor dados sensiveis.

Campos recomendados:

- `correlationId`
- `eventId`
- `idOperacao`
- `messageId`
- `statusAtual`
- `statusAnteriorEsperado`
- `status`
- `statusProcessamento`
- `attempt`
- resultado do processamento
- tipo de erro, quando houver

## Metricas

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

Metricas adicionais recomendadas:

- Eventos duplicados.
- Envios para DLQ.
- Latencia da operacao transacional no DynamoDB.
- Itens expirados por TTL no historico tecnico, se a ferramenta expuser essa metrica.

No ambiente local, alarmes podem ficar apenas documentados.

## Tracing

TODO: definir ferramenta de tracing e padrao de propagacao.

Quando houver tracing, o fluxo deve permitir correlacionar:

- Consumer SQS FIFO.
- Validacao do evento.
- Regra de negocio.
- Transacao DynamoDB.
- Registro de historico de processamento.
- Confirmacao/remocao da mensagem SQS.

## Diagnostico

Procedimentos a documentar:

- Como investigar eventos invalidos.
- Como investigar duplicidade.
- Como investigar eventos fora de ordem rejeitados.
- Como investigar falhas transitorias no DynamoDB.
- Como investigar mensagens enviadas para DLQ.
- Como consultar o historico de processamento por `eventId`.
- Como consultar o historico de status por `idOperacao`.
- Como investigar rejeicoes por idempotencia ou evento fora de ordem.
- Como correlacionar logs usando `correlationId`.

TODO: preencher com ferramentas reais, dashboards, queries e runbooks.

## Cuidados

- Nao registrar secrets, tokens, senhas ou dados pessoais sensiveis.
- Logs devem ajudar diagnostico sem mascarar falhas importantes.
- Falhas relevantes nao devem ser escondidas por fallback silencioso.
- Eventos invalidos devem ter tratamento explicito.
- Eventos fora de ordem devem ser rejeitados.
- Falhas transitorias devem permitir retry.
- Falhas nao recuperaveis devem seguir politica definida de rejeicao/DLQ.
- Evitar persistir payload completo por padrao.
- Se payload completo for necessario, documentar mascaramento, TTL, custo e justificativa.

