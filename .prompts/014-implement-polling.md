Aprovado, mas implemente com escopo controlado.

Antes de alterar arquivos, rode a suíte atual para baseline:

mvnw.cmd test

Depois implemente em passos pequenos.

Objetivo principal:
Endurecer o polling real da SQS e a política de delete/ack, retryable/non-retryable, idempotência e logs.

Regras obrigatórias:

1. Mensagem só deve ser deletada da SQS após:
   - processamento bem-sucedido;
   - duplicidade/idempotência final reconhecida;
   - rejeição final controlada registrada.

2. Mensagem NÃO deve ser deletada quando:
   - erro for retryable;
   - falha for transitória;
   - DynamoDB/SQS/infra estiver temporariamente indisponível.

3. Eventos non-retryable devem:
   - registrar PROCESSING com status final apropriado;
   - preservar correlationId;
   - não atualizar CURRENT;
   - não inserir STATUS_HISTORY válido;
   - deletar mensagem da fila principal após o registro da rejeição.

4. Eventos fora de ordem devem:
   - registrar REJECTED_OUT_OF_ORDER;
   - não alterar CURRENT;
   - não criar STATUS_HISTORY válido;
   - deletar mensagem após registrar a rejeição.

5. Eventos duplicados/idempotentes devem:
   - ser identificados por eventId;
   - se já estiverem em status final, não reprocessar;
   - deletar mensagem com segurança.

Regra crítica sobre FAILED_RETRYABLE:

FAILED_RETRYABLE não pode bloquear retry futuro.

A idempotência não deve considerar apenas a existência do item PROCESSING.
Ela deve considerar o status de processamento.

Status finais que bloqueiam reprocessamento:

- PROCESSED
- REJECTED_OUT_OF_ORDER
- REJECTED_INVALID_CONTRACT
- REJECTED_INVALID_TRANSITION
- FAILED_NON_RETRYABLE
- SENT_TO_DLQ

Status não final:

- FAILED_RETRYABLE

ConditionalCheckFailedException:

Não trate genericamente como retryable.

Classifique conforme contexto:
- eventId já processado com status final → duplicado/idempotente
- statusAnteriorEsperado divergente → REJECTED_OUT_OF_ORDER
- operação em estado final → REJECTED_INVALID_TRANSITION
- caso incerto → comportamento conservador e documentar risco

CorrelationId:

Preservar:
- correlationId
- eventId
- idOperacao
- messageId

Não logar payload completo.

Não fazer agora:
- não publicar manualmente non-retryable na DLQ
- não criar fila de rejeitados
- não criar GSI
- não criar endpoint REST
- não alterar contrato do evento sem necessidade
- não persistir payload completo

Ao final, execute:

mvnw.cmd test
docker compose config
mvnw.cmd clean verify, se possível

Resposta final:

1. Plano executado
2. Arquivos criados
3. Arquivos alterados
4. Decisões tomadas
5. Como ficou a regra de delete/ack
6. Como ficou a idempotência com FAILED_RETRYABLE
7. Como ficou o tratamento de ConditionalCheckFailedException
8. Comandos executados e resultado
9. O que não foi possível validar
10. Riscos restantes
11. Próximo passo recomendado