Este repositório é um projeto template em branco para uma aplicação Java/Spring Boot orientada a eventos.

Antes de criar código, atualize apenas os arquivos de documentação/configuração de IA para refletir o escopo técnico abaixo.

Não crie código de aplicação ainda.
Não crie pom.xml ainda.
Não adicione dependências ainda.
Não configure Docker ainda.
Não crie classes Java ainda.
Não altere nada fora de AGENTS.md, CLAUDE.md, docs/ e .ai/.

Escopo técnico:

O projeto deve ser uma aplicação Java/Spring Boot com Java 25.

Fluxo principal:

1. Consumir mensagens de uma fila SQS.
2. Validar contrato da mensagem.
3. Aplicar regras de negócio.
4. Inserir/atualizar dados no DynamoDB usando operação transacional.
5. Confirmar/remover a mensagem somente após persistência bem-sucedida.

Requisitos obrigatórios:

- Java 25
- Spring Boot
- Maven
- Docker
- Docker Compose
- SQS
- DynamoDB
- LocalStack para execução local
- Testes unitários
- Testes integrados
- Arquitetura preferencial: Vertical Slice
- Profiles para local, dev e hom
- Configuração AWS por environment variables, profiles ou IAM role

Ao final, responda com:
1. Arquivos criados
2. Arquivos alterados
3. Decisões registradas
4. TODOs pendentes
5. Próximo passo recomendado