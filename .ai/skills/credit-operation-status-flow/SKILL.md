# Skill: Fluxo de status de operacao de credito

Use esta skill para analisar ou implementar regras de transicao de status de solicitacao de credito.

## Objetivo

Garantir que mudancas de status sejam explicitas, testaveis, idempotentes, ordenadas e persistidas de forma segura.

## Contexto

Status conhecidos:

- `PENDENTE`
- `EM_ANALISE`
- `APROVADA`
- `REPROVADA`
- `CANCELADA`

Transicoes validas:

- `PENDENTE` -> `EM_ANALISE`
- `PENDENTE` -> `CANCELADA`
- `EM_ANALISE` -> `APROVADA`
- `EM_ANALISE` -> `REPROVADA`
- `EM_ANALISE` -> `CANCELADA`

Estados finais:

- `APROVADA`
- `REPROVADA`
- `CANCELADA`

Regras obrigatorias:

- Nenhum status diferente de `PENDENTE` pode existir no DynamoDB se a operacao nao tiver passado antes por `PENDENTE`.
- A ordem dos eventos e importante.
- Evento fora de ordem deve ser rejeitado.
- Idempotencia deve ser persistida por `eventId` em `credit-operation-processing-${env}`.

## Procedimento

1. Leia `docs/context-map.md`.
2. Leia `docs/dynamodb-model.md`.
3. Verifique `.ai/checklists/credit-operation-status-transition.md`.
4. Confirme se a transicao esta na lista de transicoes validas.
5. Garanta que a regra nao sobrescreve status sem verificar estado atual.
6. Considere evento duplicado e rejeicao de evento fora de ordem.
7. Garanta que evento `PENDENTE` crie `CURRENT`, registre `STATUS_HISTORY` inicial e marque `PROCESSING` como `PROCESSED`.
8. Garanta que evento diferente de `PENDENTE` valide `statusAtual`, `statusAnteriorEsperado`, `sequenciaStatus`, estado final e `passouPorPendente`.
9. Garanta que transicao valida atualize `CURRENT` e registre `STATUS_HISTORY` append-only.
10. Garanta que rejeicao nao atualize `CURRENT` nem insira `STATUS_HISTORY` de transicao valida.
11. Defina testes para transicoes permitidas, negadas, duplicadas e fora de ordem.

## Confirmacao obrigatoria

Peca confirmacao antes de:

- Alterar lista de status.
- Alterar uma transicao valida.
- Alterar estado final.
- Definir comportamento para duplicidade ou criterio de evento fora de ordem.
- Alterar persistencia transacional relacionada ao status.
- Alterar modelo DynamoDB, chaves, historicos, GSIs ou retencao.

## Saida recomendada

- Regra analisada.
- Decisao tomada.
- Testes necessarios.
- Riscos restantes.
