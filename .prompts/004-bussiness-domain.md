Atualize a documentação/configuração de IA do projeto para refletir o domínio de negócio definido abaixo.

Não crie código de aplicação ainda.
Não crie pom.xml ainda.
Não adicione dependências.
Não configure Docker ainda.
Não crie classes Java ainda.
Não altere nada fora de AGENTS.md, CLAUDE.md, docs/ e .ai/.

Domínio:

O projeto é sobre operações de crédito.

A aplicação processa eventos relacionados a uma solicitação/operação de crédito.

Status possíveis:

- PENDENTE
- EM_ANALISE
- APROVADA
- REPROVADA
- CANCELADA

Fluxo principal:

1. Consumir mensagem de uma fila SQS.
2. Validar contrato da mensagem.
3. Identificar a operação de crédito.
4. Aplicar regras de negócio relacionadas à transição de status.
5. Persistir a mudança no DynamoDB usando operação transacional.
6. Confirmar/remover a mensagem do SQS somente após sucesso da persistência.
7. Registrar logs, métricas e correlationId.

Regras de negócio:

- Nenhum status diferente de PENDENTE pode existir se a operação não passou antes por PENDENTE.
- Evento fora de ordem deve ser rejeitado.
- Histórico de status deve ser append-only.

Ao final, responda com:
1. Arquivos criados
2. Arquivos alterados
3. Principais decisões registradas
4. TODOs pendentes
5. Próximo passo recomendado