# Checklist de revisao de PR

## Contexto

- [ ] O objetivo da mudanca esta claro.
- [ ] O escopo do diff esta coerente com o objetivo.
- [ ] Nao ha refatoracao ampla misturada sem necessidade.
- [ ] A mudanca respeita `docs/context-map.md`, `docs/architecture.md` e, quando aplicavel, `docs/dynamodb-model.md`.
- [ ] O projeto continua usando Maven.

## Contratos

- [ ] Contratos de evento foram preservados ou a mudanca foi explicitada.
- [ ] Payload, versao e semantica do evento foram verificados.
- [ ] Compatibilidade foi considerada.
- [ ] Mudancas em contrato tiveram confirmacao explicita.

## Dominio de credito

- [ ] Status de solicitacao de credito usam valores conhecidos.
- [ ] Transicoes de status sao validadas antes de persistir.
- [ ] Nenhum status diferente de `PENDENTE` existe sem passagem previa por `PENDENTE`.
- [ ] Estados finais nao transicionam sem regra explicita.
- [ ] Eventos duplicados sao tratados de forma segura.
- [ ] Eventos fora de ordem sao rejeitados.

## SQS e DynamoDB

- [ ] SQS FIFO foi considerada quando houver consumo de evento.
- [ ] `MessageGroupId = idOperacao`.
- [ ] `MessageDeduplicationId = eventId`.
- [ ] Nao ha suposicao de transacao unica entre SQS e DynamoDB.
- [ ] A transacao ocorre no DynamoDB.
- [ ] A transacao pode envolver `credit-operation-${env}` e `credit-operation-processing-${env}`.
- [ ] Mensagem SQS so e confirmada/removida apos persistencia bem-sucedida.
- [ ] Falhas transitorias permitem retry.
- [ ] Falhas nao recuperaveis seguem politica de DLQ ou tratamento equivalente.
- [ ] Condicoes transacionais evitam sobrescrita indevida.

## Modelo DynamoDB

- [ ] A tabela `credit-operation-${env}` guarda `CURRENT` e `STATUS_HISTORY`.
- [ ] A tabela `credit-operation-processing-${env}` guarda auditoria por `EVENT#<eventId>`.
- [ ] Idempotencia por `eventId` esta persistida em `credit-operation-processing-${env}`.
- [ ] O item `CURRENT` permite consultar o status atual sem scan no historico.
- [ ] O historico de status e append-only.
- [ ] O historico de processamento e auditavel.
- [ ] O processamento registra tentativa, timestamps, status e motivo de falha/rejeicao.
- [ ] Payload completo nao e salvo por padrao; `payloadHash` e preferido.
- [ ] GSIs, TTL e retencao foram tratados como proposta/TODO quando ainda nao validados.
- [ ] Nenhum GSI foi criado no bootstrap inicial.

## Codigo

- [ ] A mudanca segue padroes existentes.
- [ ] Nomes refletem o dominio.
- [ ] Erros relevantes nao sao escondidos por fallback silencioso.
- [ ] Nao ha dependencia nova sem justificativa e confirmacao.
- [ ] Nao ha log de dado sensivel.
- [ ] Correlation id e preservado.

## Testes

- [ ] Ha teste especifico para o comportamento alterado.
- [ ] Cenarios de erro relevantes foram considerados.
- [ ] Regressoes provaveis foram cobertas.
- [ ] Idempotencia foi testada quando aplicavel.
- [ ] Transicoes permitidas e negadas foram testadas quando aplicavel.
- [ ] Historicos e consultas DynamoDB foram testados quando aplicavel.
- [ ] Comandos Maven de validacao foram executados ou a ausencia foi explicada.

## Operacao

- [ ] Logs ajudam diagnostico sem vazar dados sensiveis.
- [ ] Metricas ou tracing foram considerados quando aplicavel.
- [ ] Impactos em configuracao, infraestrutura ou custo foram avaliados.
