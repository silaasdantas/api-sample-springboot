Crie uma skill para orientar organização de projetos Spring Boot com Vertical Slice Architecture.

Crie o arquivo:

.ai/skills/spring-vertical-slice-structure/SKILL.md

A skill deve usar como package base oficial:

br.com.creditoperationprocessor

A skill deve orientar a organização de features neste padrão:

features/<dominio>/<caso-de-uso>/
  application/
    port/
  contract/
  domain/
  infrastructure/
    dynamodb/
  messaging/
    sqs/

Regras importantes:

- Não mover regras específicas de feature para shared.
- shared deve conter apenas configuração, exceções, observabilidade e utilitários realmente reutilizáveis.
- Repository interface usada pelo use case deve ficar em application/port.
- Implementações concretas de DynamoDB devem ficar em infrastructure/dynamodb.
- Consumers e pollers SQS devem ficar em messaging/sqs.
- Contratos de entrada e validação de payload devem ficar em contract.
- Regras de negócio e value objects devem ficar em domain.
- Reorganização estrutural não deve alterar comportamento.
- Sempre mover testes correspondentes.
- Sempre rodar mvnw.cmd test depois.

Atualize AGENTS.md apenas com uma linha curta mencionando essa skill para reorganização de packages ou criação de novas features.

Não altere código Java.

Ao final, responda com:
- Arquivos criados
- Arquivos alterados
- Conteúdo resumido da skill