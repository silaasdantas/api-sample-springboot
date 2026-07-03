Revise a implementação do polling real da SQS.

Não altere arquivos.

Verifique:

1. A mensagem só é deletada depois do processamento bem-sucedido ou rejeição final controlada.
2. Erros retryable não deletam a mensagem.
3. Erros non-retryable registram rejeição antes do delete.
4. Evento fora de ordem não altera CURRENT nem cria STATUS_HISTORY válido.
5. Evento duplicado é tratado de forma idempotente.
6. FAILED_RETRYABLE não bloqueia retry futuro.
7. Logs preservam correlationId, eventId, idOperacao e messageId.
8. Payload completo não é logado nem persistido.
9. O polling pode ser desativado por configuração.
10. Profiles local/dev/hom não usam credenciais reais.
11. Testes unitários cobrem sucesso, rejeição, duplicidade e retry.
12. Teste integrado valida SQS + DynamoDB + LocalStack.
13. Não foram criados endpoints REST, GSI, Terraform ou complexidade desnecessária.

Ao final, dê um veredito:

- Aprovado
- Aprovado com ressalvas
- Requer ajustes

Liste os ajustes em ordem de prioridade.