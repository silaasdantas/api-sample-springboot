---
name: spring-vertical-slice-structure
description: Orienta organizacao de projetos Spring Boot usando Vertical Slice Architecture neste repositorio. Use ao reorganizar packages, criar novas features, revisar separacao entre application, domain, contract, infrastructure e messaging, ou evitar vazamento indevido de regras de feature para shared.
---

# Spring Vertical Slice Structure

Use esta skill para organizar features Spring Boot neste projeto sem alterar comportamento.

## Package Base

O package base oficial e:

```text
br.com.creditoperationprocessor
```

Nao use `br.com.silas.creditoperationprocessor`.

## Estrutura Padrao

Organize cada feature por dominio e caso de uso:

```text
features/<dominio>/<caso-de-uso>/
  application/
    port/
  contract/
  domain/
  infrastructure/
    dynamodb/
  messaging/
    sqs/
```

Exemplo conceitual:

```text
features/creditoperation/processcreditoperationevent/
  application/
    port/
  contract/
  domain/
  infrastructure/
    dynamodb/
  messaging/
    sqs/
```

## Responsabilidades

- `application/`: casos de uso, comandos, orquestracao da feature e fluxo de aplicacao.
- `application/port/`: interfaces exigidas pelo caso de uso, incluindo repository ports.
- `contract/`: contratos de entrada, DTOs de payload e validacao de payload.
- `domain/`: regras de negocio, policies, entidades/records de dominio, enums e value objects.
- `infrastructure/dynamodb/`: implementacoes concretas de persistencia DynamoDB, mapeamento para itens DynamoDB e detalhes do AWS SDK.
- `messaging/sqs/`: consumers, pollers, handlers de mensagem SQS e logica de ack/delete da fila.

## Regras Obrigatorias

- Nao mover regras especificas de uma feature para `shared`.
- Manter `shared` restrito a configuracao, excecoes, observabilidade e utilitarios realmente reutilizaveis.
- Colocar a interface de repository usada pelo use case em `application/port`.
- Colocar implementacoes concretas de DynamoDB em `infrastructure/dynamodb`.
- Colocar consumers e pollers SQS em `messaging/sqs`.
- Colocar contratos de entrada e validacao de payload em `contract`.
- Colocar regras de negocio e value objects em `domain`.
- Fazer reorganizacao estrutural sem alterar comportamento.
- Mover os testes correspondentes junto com as classes reorganizadas.
- Rodar `mvnw.cmd test` depois de qualquer reorganizacao.

## Procedimento Para Reorganizacao

1. Ler `docs/context-map.md`, `docs/architecture.md` e os arquivos da feature.
2. Mapear classes atuais por responsabilidade antes de mover.
3. Planejar os novos packages mantendo o mesmo package base.
4. Mover uma camada pequena por vez.
5. Atualizar `package` e `import` sem mudar logica.
6. Mover os testes correspondentes para packages equivalentes.
7. Rodar:

```cmd
mvnw.cmd test
```

8. Se falhar, corrigir apenas problemas causados pela reorganizacao estrutural.

## Criterios De Revisao

- Nenhuma regra de negocio foi alterada.
- Nenhum contrato de evento foi alterado.
- Nenhuma configuracao de SQS, DynamoDB ou Spring foi alterada sem necessidade explicita.
- Use cases dependem de ports, nao de implementacoes concretas.
- Implementacoes concretas dependem da infraestrutura, nao o dominio.
- Testes continuam expressando o mesmo comportamento.
