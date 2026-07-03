Use a skill .ai/skills/spring-vertical-slice-structure/SKILL.md para reorganizar a feature processcreditoperationevent.

Objetivo:
Reorganizar apenas packages e pastas, sem alterar comportamento.

Package base oficial:
br.com.creditoperationprocessor

Estrutura final desejada:

features/creditoperation/processcreditoperationevent/
  application/
    ProcessCreditOperationEventCommand.java
    ProcessCreditOperationEventUseCase.java
    CreditOperationEventMapper.java
    port/
      CreditOperationRepository.java

  contract/
    CreditOperationEvent.java
    CreditOperationEventValidator.java

  domain/
    CreditOperationState.java
    CreditOperationStatus.java
    CreditOperationStatusHistory.java
    CreditOperationStatusTransitionPolicy.java
    CreditType.java
    MoneyValue.java
    ProcessingStatus.java

  infrastructure/
    dynamodb/
      DynamoDbCreditOperationRepository.java
      CreditOperationProcessingRecord.java

  messaging/
    sqs/
      ProcessCreditOperationEventConsumer.java
      SqsCreditOperationEventPoller.java

Também mova os testes correspondentes.

Para testes auxiliares:
- CreditOperationTestData.java pode ficar em testsupport.
- O teste integrado pode ficar em integration.

Regras:
- Não alterar regra de negócio.
- Não alterar contrato do evento.
- Não alterar pom.xml.
- Não alterar Docker Compose.
- Não alterar application.yml.
- Não criar novas abstrações além dos packages.
- Ajustar apenas package statements e imports necessários.
- Se alguma classe package-private precisar ser usada entre subpacotes, torne public apenas se necessário e explique.

Ao final, execute:

mvnw.cmd test

Depois responda com:
1. Arquivos movidos
2. Arquivos alterados
3. Packages criados
4. Testes executados e resultado
5. Classe que precisou mudar visibilidade
6. Riscos restantes