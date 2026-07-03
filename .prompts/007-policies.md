Atualize a documentação/configuração de IA do projeto para fechar os TODOs pendentes antes do bootstrap Spring Boot.

Não crie código.
Não crie pom.xml.
Não adicione dependências.
Não configure Docker.
Não altere nada fora de AGENTS.md, CLAUDE.md, docs/ e .ai/.

Decisões:

Spring Boot:
- usar última versão estável da linha 4.1.x

AWS SDK:
- AWS SDK for Java 2.x via Maven BOM

Package Java:
br.com.creditoperationprocessor

Nome da aplicação:
credit-operation-processor

SQS:
- fila principal: sqs-monitoring-credit-operation.fifo
- DLQ: sqs-monitoring-credit-operation-dlq.fifo
- MessageGroupId = idOperacao
- MessageDeduplicationId = eventId

Tipos DynamoDB:
- IDs: String
- valores monetários: Number, representado no Java como BigDecimal
- datas/timestamps: String ISO-8601
- expiresAt: Number epoch seconds
- enums/textos: String
- booleanos: Boolean

TTL:
- credit-operation-${env}: sem TTL
- credit-operation-processing-${env}: com expiresAt
- local: 7 dias
- dev: 30 dias
- hom: 90 dias
- prod: 365 dias com TODO de auditoria/compliance

Retryable:
- timeout
- throttling
- falha temporária de rede
- erro 5xx
- indisponibilidade temporária AWS/LocalStack

Non-retryable:
- contrato inválido
- campo obrigatório ausente
- status inválido
- tipoCredito inválido
- evento fora de ordem
- transição inválida
- tentativa de alterar estado final
- evento duplicado já processado

Configuração inicial:
- visibilityTimeout = 60 segundos
- maxReceiveCount = 5
- messageRetentionPeriod = 4 dias

Ao final, responda com:
1. Arquivos alterados
2. Decisões registradas
3. TODOs restantes
4. Riscos restantes
5. Se estamos prontos para criar o bootstrap