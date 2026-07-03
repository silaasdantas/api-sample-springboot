Atualize a documentação/configuração de IA do projeto para refletir as novas decisões de domínio e contrato.

Não crie código.
Não crie pom.xml.
Não configure Docker.
Não altere nada fora de AGENTS.md, CLAUDE.md, docs/ e .ai/.

A ordem dos eventos é importante.

Portanto, documente como recomendação arquitetural inicial o uso de SQS FIFO.

Configuração lógica:

- MessageGroupId = idOperacao
- MessageDeduplicationId = eventId

Contrato inicial do evento:

{
  "schemaVersion": "1.0",
  "eventId": "uuid-do-evento",
  "correlationId": "uuid-de-rastreio",
  "idOperacao": "op-123456",
  "idCliente": "cliente-123",
  "idConta": "conta-456",
  "tipoCredito": "IMOBILIARIO",
  "valorSolicitado": {
    "amount": "350000.00",
    "currency": "BRL"
  },
  "dataSolicitacao": "2026-07-03",
  "statusAnteriorEsperado": "PENDENTE",
  "status": "EM_ANALISE",
  "sequenciaStatus": 2,
  "occurredAt": "2026-07-03T10:30:00Z",
  "source": "credit-origin-system",
  "reason": "Solicitação enviada para análise",
  "metadata": {}
}

Tipos de crédito propostos:

- IMOBILIARIO
- CARTAO
- CREDITO_CONTA
- VEICULO
- CONSIGNADO
- PESSOAL
- OUTROS

Evento fora de ordem deve ser rejeitado.

Ao final, responda com:
1. Arquivos criados
2. Arquivos alterados
3. Decisões registradas
4. TODOs pendentes
5. Riscos arquiteturais
6. Próximo passo recomendado