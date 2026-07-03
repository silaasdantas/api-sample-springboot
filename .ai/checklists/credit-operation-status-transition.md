# Checklist de transicao de status de credito

Use este checklist sempre que uma mudanca envolver status de solicitacao de credito.

## Status validos

- [ ] `PENDENTE`
- [ ] `EM_ANALISE`
- [ ] `APROVADA`
- [ ] `REPROVADA`
- [ ] `CANCELADA`

## Transicoes validas

- [ ] `PENDENTE` -> `EM_ANALISE`
- [ ] `PENDENTE` -> `CANCELADA`
- [ ] `EM_ANALISE` -> `APROVADA`
- [ ] `EM_ANALISE` -> `REPROVADA`
- [ ] `EM_ANALISE` -> `CANCELADA`

Estados finais:

- [ ] `APROVADA`
- [ ] `REPROVADA`
- [ ] `CANCELADA`

## Validacoes obrigatorias

- [ ] A transicao foi validada antes de persistir.
- [ ] O status atual foi considerado.
- [ ] O status atual foi obtido do item `CURRENT`.
- [ ] Nenhum status diferente de `PENDENTE` existe sem passagem previa por `PENDENTE`.
- [ ] `passouPorPendente` foi considerado.
- [ ] Evento duplicado nao altera indevidamente o estado.
- [ ] Evento fora de ordem e rejeitado.
- [ ] `statusAnteriorEsperado` corresponde ao `statusAtual`.
- [ ] `sequenciaStatus` e maior que `ultimaSequenciaStatus`.
- [ ] Estados finais nao aceitam nova transicao.
- [ ] Erro de transicao invalida possui tratamento explicito.
- [ ] Transicao valida insere item append-only em `STATUS_HISTORY`.
- [ ] Transicao valida atualiza `ultimaSequenciaStatus` e `ultimoEventId`.
- [ ] Historico de processamento registra sucesso, rejeicao ou falha.
- [ ] Logs preservam `correlationId` sem expor dados sensiveis.
- [ ] Testes cobrem transicoes permitidas, negadas e fora de ordem.

TODO: definir comportamento esperado para evento duplicado com mesmo status final.

