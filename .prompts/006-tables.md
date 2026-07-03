Atualize a documentação/configuração de IA do projeto para refletir a decisão de modelagem do DynamoDB e histórico de processamento.

Não crie código.
Não crie infraestrutura.
Não altere nada fora de AGENTS.md, CLAUDE.md, docs/ e .ai/.

Decisão:

O projeto usará duas tabelas DynamoDB:

1. credit-operation-${env}
2. credit-operation-processing-${env}

Tabela credit-operation-${env}:

Responsável por:
- estado atual da operação
- histórico append-only de transições de status

Estado atual:

PK = OPERATION#<idOperacao>
SK = CURRENT

Histórico:

PK = OPERATION#<idOperacao>
SK = STATUS_HISTORY#<sequenciaStatus>#<eventId>

Tabela credit-operation-processing-${env}:

Responsável por:
- histórico técnico/auditoria
- idempotência por eventId

Item:

PK = EVENT#<eventId>
SK = PROCESSING

Padrões de acesso obrigatórios:

1. Processar evento recebido da SQS.
2. Consultar último status atual da operação.
3. Consultar histórico de status da operação.
4. Consultar histórico de processamento por eventId.

Não criar GSI no bootstrap inicial.

GSI por cliente fica como proposta futura.

Ao final, responda com:
1. Arquivos alterados
2. Decisões registradas
3. TODOs pendentes
4. Riscos arquiteturais restantes
5. Próximo passo recomendado