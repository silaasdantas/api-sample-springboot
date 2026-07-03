# Instrucoes para agentes de IA

Este arquivo define regras especificas deste repositorio para agentes como Codex, Claude Code e ferramentas similares.

## Primeiro arquivo a ler

Antes de explorar o repositorio inteiro, leia:

1. `docs/context-map.md`
2. `docs/architecture.md`, se a tarefa envolver desenho tecnico ou fluxo da aplicacao
3. `docs/technical-requirements.md`, se a tarefa envolver bootstrap, build, dependencias, SQS ou runtime
4. `docs/event-contract.md`, se a tarefa envolver payload, validacao ou contrato de evento
5. `docs/dynamodb-model.md`, se a tarefa envolver persistencia, historico, auditoria, transacao ou idempotencia
6. `docs/testing-guide.md`, se a tarefa envolver teste, validacao ou regressao
7. `.ai/README.md`, se a tarefa envolver uso de skills, agentes ou checklists

O objetivo e economizar contexto e evitar leitura desnecessaria de arquivos.

## Escopo conhecido

O projeto e uma aplicacao Java/Spring Boot com Java 25, Maven, orientada a eventos, para processamento de operacoes de credito.

Fluxo alvo:

- Consumir mensagens de uma fila SQS FIFO.
- Validar contrato da mensagem.
- Identificar a solicitacao de credito.
- Aplicar regras de transicao de status.
- Persistir resultado no DynamoDB usando operacao transacional.
- Confirmar/remover a mensagem do SQS somente apos sucesso da persistencia.
- Preservar correlation id em todo o fluxo.

Decisoes definitivas:

- Build tool: Maven.
- Spring Boot: linha 4.1.x.
- Nome da aplicacao: `credit-operation-processor`.
- Package Java: `br.com.creditoperationprocessor`.
- Estrutura Java principal: `src/main/java/br/com/creditoperationprocessor/`.
- Estrutura Java de testes: `src/test/java/br/com/creditoperationprocessor/`.
- Tabelas DynamoDB: `credit-operation-${env}` e `credit-operation-processing-${env}`.
- Fila SQS FIFO: `sqs-monitoring-credit-operation.fifo`.
- DLQ: `sqs-monitoring-credit-operation-dlq.fifo`.

Detalhes de modelagem DynamoDB devem ficar em `docs/dynamodb-model.md`.

Ainda nao ha codigo de aplicacao, Maven Wrapper ou `pom.xml` neste repositorio.

## Regras obrigatorias

- Nao invente dependencias, endpoints REST, infraestrutura adicional ou detalhes de producao.
- Quando faltar informacao real, marque como `TODO: preencher` ou pergunte antes de agir, conforme o risco.
- Nenhum status diferente de `PENDENTE` pode existir no DynamoDB se a operacao nao tiver passado antes por `PENDENTE`.
- Evento fora de ordem deve ser rejeitado.
- Idempotencia deve ser persistida por `eventId` em `credit-operation-processing-${env}`.
- Nao criar GSI no bootstrap inicial.
- A aplicacao nao deve sobrescrever status sem validar transicao.
- O consumidor deve ser idempotente, pois SQS pode entregar mensagens duplicadas.
- Falhas transitorias devem permitir retry.
- Falhas nao recuperaveis devem seguir politica definida de DLQ ou tratamento equivalente.
- Nao exponha, gere ou registre secrets, tokens, senhas, chaves privadas ou dados sensiveis.
- Nao execute comandos destrutivos sem confirmacao explicita.

## Confirmacao obrigatoria antes de alterar

Peca confirmacao explicita do usuario antes de qualquer mudanca que envolva:

- Contrato publico de API.
- Schema, formato, versao ou semantica de evento.
- Transicoes de status de operacao de credito.
- Estrategia de idempotencia.
- Modelagem DynamoDB, historicos, chaves, GSIs, TTL ou retencao.
- Politica de retry, DLQ, visibilidade ou concorrencia de SQS.
- Modelo, chaves, condicoes ou transacoes no DynamoDB.
- Infraestrutura, Docker, CI/CD, cloud, filas, topicos, buckets ou permissoes.
- Dependencias novas ou atualizacao de versoes.
- Secrets, credenciais ou configuracoes sensiveis.
- Migrations, banco de dados ou dados persistidos.
- Arquitetura de dificil reversao.
- Comportamento com impacto potencial em producao.

## Processo recomendado

1. Leia `docs/context-map.md`.
2. Inspecione apenas os arquivos necessarios para a tarefa.
3. Identifique padroes existentes antes de propor alteracao.
4. Declare hipoteses quando a informacao nao for critica.
5. Pergunte quando a informacao ausente puder mudar contrato, seguranca, dados, custo ou arquitetura.
6. Implemente de forma incremental.
7. Rode validacoes proporcionais ao risco.
8. Ao finalizar, informe arquivos alterados, comandos executados, resultado dos testes e riscos restantes.

## Documentacao sob demanda

Use a pasta `docs/` para contexto estavel do projeto e `.ai/` para procedimentos operacionais de agentes.

- Atualize `docs/context-map.md` quando a estrutura relevante mudar.
- Registre decisoes arquiteturais em `docs/adr/`.
- Use `.ai/checklists/` para revisoes repetiveis.
- Use `.ai/skills/` para procedimentos reutilizaveis.
- Use `.ai/skills/spring-vertical-slice-structure/SKILL.md` para reorganizacao de packages ou criacao de novas features em Vertical Slice Architecture.
- Use `.ai/agents/` para papeis especializados.
