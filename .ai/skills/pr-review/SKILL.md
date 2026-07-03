# Skill: Revisao de PR

Use esta skill para revisar pull requests ou conjuntos de alteracoes locais.

## Objetivo

Encontrar riscos concretos de bug, regressao, seguranca, manutencao, performance, observabilidade e cobertura de testes.

## Entradas esperadas

- Diff ou lista de arquivos alterados.
- Contexto da tarefa ou issue, quando disponivel.
- Checklist `.ai/checklists/pr-review.md`.

## Procedimento

1. Entenda o objetivo da mudanca.
2. Leia o diff antes de abrir arquivos inteiros.
3. Abra apenas os arquivos necessarios para confirmar comportamento.
4. Compare a mudanca com contratos, testes e padroes existentes.
5. Priorize problemas por impacto.
6. Diferencie bug real de preferencia pessoal.
7. Sugira correcoes acionaveis.

## Saida recomendada

1. Resumo da avaliacao.
2. Pontos fortes, se forem tecnicamente relevantes.
3. Problemas ou riscos por prioridade.
4. Recomendacoes praticas.
5. Testes ou validacoes faltantes.

## Cuidados

- Nao aprove mudancas sem validacao proporcional ao risco.
- Nao invente comportamento esperado que nao esteja no codigo, testes ou documentacao.
- Peça contexto quando a ausencia de informacao puder mudar contrato, seguranca, dados ou arquitetura.

