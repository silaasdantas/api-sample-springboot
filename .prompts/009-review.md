Revise o bootstrap criado.

Não altere arquivos.

Verifique:

1. Se o projeto usa Maven e Java 25.
2. Se Spring Boot está na linha 4.1.x.
3. Se AWS SDK for Java 2.x foi configurado via BOM.
4. Se não foram usadas versões snapshot/milestone.
5. Se o package base é br.com.creditoperationprocessor.
6. Se a estrutura segue Vertical Slice Architecture sem overengineering.
7. Se existem duas tabelas DynamoDB locais.
8. Se a fila FIFO e DLQ foram configuradas no Docker/LocalStack.
9. Se o contrato do evento está alinhado com docs/event-contract.md.
10. Se as regras de transição de status foram implementadas.
11. Se a idempotência por eventId foi considerada.
12. Se eventos fora de ordem são rejeitados.
13. Se payload completo não é persistido.
14. Se os testes unitários cobrem as regras principais.
15. Se existe teste integrado com LocalStack/Testcontainers.
16. Se não há credenciais reais.

Ao final, dê um veredito:

- Aprovado
- Aprovado com ressalvas
- Requer ajustes

Liste os ajustes em ordem de prioridade.