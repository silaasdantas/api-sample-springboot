# Como configurei o Codex para construir um projeto Spring Boot com SQS e DynamoDB

## 1. O problema
Usar IA para codar sem contexto gera decisões ruins, suposições e retrabalho.

## 2. A solução
Criar um ambiente orientado por AGENTS.md, docs, skills, checklists e prompts por etapa.

## 3. Estrutura do repositório
Mostrar AGENTS.md, docs/, .ai/skills/, .ai/checklists/.

## 4. Como documentei o domínio
Operações de crédito, status, regras de transição e contrato do evento.

## 5. Como defini arquitetura
Java 25, Spring Boot, Maven, SQS FIFO, DynamoDB, LocalStack e Testcontainers.

## 6. Como usei prompts em etapas
- criar base de IA
- definir domínio
- definir contrato
- definir DynamoDB
- bootstrap Spring Boot
- reorganizar packages
- implementar polling SQS

## 7. Cuidados importantes
- não misturar refatoração com feature
- abrir nova sessão quando o contexto estiver pesado
- sempre pedir plano antes de implementar
- sempre rodar testes
- nunca deletar mensagem SQS antes da persistência

## 8. Resultado
Projeto com polling SQS resiliente, idempotência, histórico, testes e documentação viva.

## 9. Aprendizados
A IA funciona melhor quando o processo de engenharia é explícito.


## 10. Estratégia de commits usada

A ideia foi separar commits por tipo de mudança:

git commit -m "chore(ai): add agent instructions and AI workspace"
git commit -m "docs: define credit operation domain and event contract"
git commit -m "docs: define DynamoDB model and processing policy"
git commit -m "feat: bootstrap credit operation processor"
git commit -m "docs: align Java package base"
git commit -m "chore: organize project structure"
git commit -m "feat: add resilient SQS polling and processing flow"

A regra foi:

Não misturar documentação, refatoração estrutural e mudança comportamental no mesmo commit.


## 21. Regras práticas que aprendemos no fluxo
### 21.1. Sempre começar com modo somente leitura

Antes de qualquer implementação grande:

Não altere arquivos ainda.
Leia os documentos.
Revise o código.
Me diga o plano.

Isso reduziu risco de o Codex sair alterando sem entender contexto.

### 21.2. Abrir nova sessão quando o contexto estiver pesado

Quando o /status mostrou muito contexto usado, a decisão foi abrir nova sessão.

A regra prática:

Se a tarefa nova é grande e a sessão já tem muito contexto, abra uma nova sessão.

A nova sessão lê os arquivos do projeto:

AGENTS.md
docs/*
.ai/skills/*

E não precisa carregar toda a conversa anterior.

### 21.3. Usar skills para processos repetíveis

Criamos a ideia de skill para:

- revisão de PR
- vertical slice Spring
- SQS + DynamoDB transaction
- fluxo de status de operação de crédito
- organização de packages Spring Vertical Slice

Uma skill deve existir quando:

- o processo é repetido;
- a regra é longa demais para o AGENTS.md;
- existe checklist específico;
- há risco de o agente esquecer decisões.


### 21.4. AGENTS.md deve ser enxuto

O AGENTS.md não deve virar uma documentação gigante.

Ele deve conter:

- comportamento esperado
- prioridades
- onde buscar contexto
- comandos principais
- regras de segurança
- quando perguntar antes de agir

Detalhes longos devem ficar em:

docs/
.ai/skills/
.ai/checklists/
21.5. Não assumir informação crítica

Sempre que faltou algo, a decisão foi transformar em TODO ou pergunta.

Exemplos:

- nome físico de tabela
- estratégia de retry
- política de DLQ
- payload completo
- GSI
- TTL de produção