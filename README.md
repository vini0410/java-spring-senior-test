# Serviço de estrutura organizacional

API Java 17/Spring Boot para administrar colaboradores, departamentos e cargos,
publicar eventos via Kafka e manter um histórico de alterações.

**Banco padrão:** o perfil `local` usa H2 em memória; seus dados são perdidos
ao encerrar a aplicação. O perfil `prod` usa PostgreSQL e Flyway para validar
localmente a persistência durável. A aplicação e o broker não possuem
autenticação e devem permanecer em ambiente controlado.

## Arquitetura

A aplicação segue uma organização hexagonal em `com.senior`:

- `domain`: modelos, invariantes, value objects e eventos, sem Spring ou JPA.
- `application`: casos de uso e portas, independentes da infraestrutura.
- `infrastructure`: adaptadores JPA, outbox, Kafka e configuração.
- `interfaces`: controller REST e DTOs para `/api/v1`.

Os DTOs de entrada e saída estão em `interfaces/rest/v1/OrganizationDtos.java`,
separados do controller.

Criação e inativação gravam colaborador e evento na mesma transação; um
processador publica na mensageria e um consumidor registra o histórico. O modelo
de colaborador usa os value objects `EmployeeName`, `Email`, `DepartmentId` e
`PositionId`. A validação de formato de e-mail permanece na interface HTTP.
Partes do desenho alvo ainda precisam evoluir.

Consulte o [diagrama implementado](docs/architecture.md), a
[estrutura do projeto](project_structure.md), o [PRD](docs/prd.md), a
[especificação](docs/spec.md) e os [ADRs](docs/adr/). O
[catálogo de skills](docs/agent-kit/skills-catalog.md) descreve o kit de agentes;
o [AI_USAGE.md](AI_USAGE.md) registra decisões, verificações e limites.

## Pré-requisitos

- Java 17 e Maven para executar ou construir a aplicação no host.
- Kafka acessível para publicar e consumir eventos; os exemplos abaixo usam
  Docker Compose para iniciá-lo.
- Docker com Compose para os exemplos com containers. PostgreSQL é necessário
  somente para o perfil `prod`.
- Um runtime compatível com Docker para os testes de integração com
  Testcontainers. Use apenas bancos e serviços locais descartáveis.

Confira as portas e os recursos existentes antes de iniciar os exemplos; não
reutilize serviços ou volumes de outra pessoa.

## Build e testes

```sh
mvn package  # compila, testa e gera o JAR em target/
mvn test     # executa os testes
mvn verify   # executa verificações e gera o relatório JaCoCo
```

O relatório de cobertura fica em `target/site/jacoco/index.html`. Testcontainers
cria PostgreSQL e Kafka descartáveis; sem um runtime compatível, esses testes são
ignorados e isso aparece no resultado do Maven. O CI exige que os testes de
PostgreSQL e Kafka sejam executados, sem ignorá-los; não há limiar automático de
cobertura. Nunca configure testes para um banco real.

O checkout do CI configura `GIT_DEFAULT_HASH=sha256`, pois o repositório usa
objetos Git SHA-256. O [CI do PR 6](https://github.com/vini0410/java-spring-senior-test/actions/runs/51603788384)
passou para o commit `26357ad`; alterações posteriores exigem nova validação.

## Execução local e com containers

Os exemplos são alternativas; não os execute simultaneamente usando as mesmas
portas. Aguarde o Kafka e, quando aplicável, o PostgreSQL ficarem prontos antes
de iniciar a aplicação.

### Aplicação no host com H2

```sh
docker compose up -d kafka
```

Após o Kafka estar pronto, execute:

```sh
SPRING_PROFILES_ACTIVE=local mvn spring-boot:run
```

O perfil `local` é o padrão. Também é possível usar outro broker configurando
`KAFKA_BOOTSTRAP_SERVERS`; o fluxo completo sem containers não foi comprovado.

### Aplicação, PostgreSQL e Kafka com Docker Compose

```sh
docker compose up --build
```

O arquivo `compose.yaml` inicia os três serviços com o perfil `prod`.

### Imagem Docker com H2

Este exemplo inicia apenas o Kafka via Compose e executa a aplicação em um
container separado, usando H2. Escolha um nome de projeto Compose que não esteja
em uso; `organization-demo` é o nome usado nas duas chamadas abaixo.

```sh
docker compose -p organization-demo up -d kafka
docker build -t organization-service:local .
```

Após o Kafka estar pronto, execute:

```sh
docker run --rm --network organization-demo_default -p 8080:8080 \
  -e KAFKA_BOOTSTRAP_SERVERS=kafka:9092 organization-service:local
```

O `Dockerfile` executa `mvn package` durante o build; confira se os testes de
integração foram executados ou ignorados no ambiente de build. O comando
`docker run` isolado acima não foi validado nesta etapa.

### Aplicação no host com PostgreSQL em container

```sh
export POSTGRES_DB="${POSTGRES_DB:-organization}"
export POSTGRES_USER="${POSTGRES_USER:-organization}"
export POSTGRES_PASSWORD="${POSTGRES_PASSWORD:-organization_local_only}"
docker compose -f compose.db.yaml up -d
docker compose up -d kafka
export SPRING_PROFILES_ACTIVE=prod
export DATABASE_URL="jdbc:postgresql://localhost:${POSTGRES_PORT:-5432}/${POSTGRES_DB}"
export DATABASE_USERNAME="${POSTGRES_USER}"
export SPRING_DATASOURCE_PASSWORD="${POSTGRES_PASSWORD}"
```

O arquivo `compose.db.yaml` inicia somente o banco. Após PostgreSQL e Kafka
estarem prontos, execute:

```sh
mvn spring-boot:run
```

### Configuração e persistência

Ambos os arquivos aceitam `POSTGRES_DB`, `POSTGRES_USER`,
`POSTGRES_PASSWORD` e `POSTGRES_PORT`; o Compose completo também aceita
`APP_PORT`, `KAFKA_PORT`, `KAFKA_EMPLOYEE_TOPIC` e `KAFKA_CONSUMER_GROUP`.
Para aplicação no host com porta Kafka personalizada, exporte `KAFKA_PORT` antes
de iniciar o Kafka e execute
`export KAFKA_BOOTSTRAP_SERVERS="localhost:${KAFKA_PORT}"` antes da aplicação.
O Compose conecta a aplicação containerizada a `kafka:9092`. O tópico padrão
é `employee-events-v1` e o grupo padrão é `employee-history-v1`. O Kafka local
cria tópicos automaticamente; em outro broker o tópico deve existir ou a
criação automática deve estar habilitada.
Os valores padrão são apenas para desenvolvimento local e não devem
ser usados em ambientes compartilhados ou de produção. A senha pode ser
definida no ambiente ou em um arquivo `.env` local, ignorado pelo Git.
Para a aplicação executada diretamente no host, exporte também as mesmas
variáveis no shell; o arquivo `.env` é lido pelo Compose, mas não pelo Maven.

Ao iniciar a aplicação com `prod`, Flyway aplica `V1__initial_schema.sql` em
um schema vazio antes da validação pelo Hibernate. O usuário do banco precisa
ter permissão de criar e alterar objetos no schema. O Compose aguarda a saúde do
PostgreSQL e do Kafka, mas não garante por si só que as migrations ou a aplicação
iniciem. Os dados ficam nos volumes `postgres-data` e `kafka-data`.
Kafka usa um único broker sem autenticação; mantenha-o em ambiente controlado.

O build do Dockerfile e o Compose completo foram validados com Podman rootless
e uma API compatível com Docker, em projeto e banco descartáveis. A migration,
um fluxo HTTP e o processamento pelo Kafka foram conferidos; veja os limites
e resultados em [AI_USAGE.md](AI_USAGE.md). O daemon Docker padrão não foi
validado nessa execução.

**Banco existente:** não há baseline automático nem migração de dados legados.
Não aponte esta versão para um schema não vazio sem histórico Flyway: a
inicialização será recusada. Planeje e valide separadamente a transição, com
backup, antes de alterar dados existentes. A migration inicial e fluxos foram
testados em PostgreSQL 17 isolado; a transição de dados existentes está fora do
escopo desta entrega.

Para PostgreSQL, crie o banco e inicie com o perfil `prod`:

```sh
export SPRING_PROFILES_ACTIVE=prod
export DATABASE_URL=jdbc:postgresql://localhost:5432/organization
export DATABASE_USERNAME=organization
export SPRING_DATASOURCE_PASSWORD='<senha>'
mvn spring-boot:run
```

O perfil `prod` usa `ddl-auto=validate`: Hibernate não cria nem altera tabelas;
Flyway gerencia o schema. Ele simula uma configuração mais controlada, mas a
aplicação não será usada em produção real e não deve ser exposta fora de um
ambiente controlado. O perfil `local` continua usando H2 em memória com
`create-drop`, com Flyway desativado.

## Saúde da aplicação

`GET /actuator/health` apresenta apenas o estado geral, por exemplo
`{"status":"UP"}`. É o único endpoint Actuator exposto por padrão; detalhes dos
componentes não são exibidos. O endpoint não possui autenticação e deve ser
protegido antes de expor a aplicação fora de ambiente controlado. `UP` não
comprova que um evento tenha sido publicado ou consumido. O arquivo
[`actuator.http`](actuator.http) permite consultá-lo.

## API

Com a aplicação em execução, acesse [Swagger UI](http://localhost:8080/swagger-ui/index.html)
ou o contrato [OpenAPI em JSON](http://localhost:8080/v3/api-docs)
([YAML](http://localhost:8080/v3/api-docs.yaml)). Os endpoints de documentação
e a API não possuem autenticação; use somente em ambiente controlado. O botão
“Try it out” pode criar ou alterar dados.

As rotas de negócio usam o prefixo `/api/v1`; as antigas rotas sem prefixo,
como `/employees`, não estão disponíveis. Clientes anteriores devem acrescentar
o prefixo. O OpenAPI documenta as rotas versionadas; `/v3/api-docs`,
`/swagger-ui/index.html` e `/actuator/health` não recebem esse prefixo. A
decisão e seus limites estão no [ADR 0004](docs/adr/0004-versionamento-api.md).

Todas as requisições POST usam JSON e retornam `201` com o objeto criado:

| Método e rota | Corpo |
| --- | --- |
| `POST /api/v1/departments` | `{"name":"RH","costCenterCode":"100"}` |
| `POST /api/v1/positions` | `{"title":"Analista","level":"Sênior"}` |
| `POST /api/v1/employees` | `{"name":"Ana","email":"ana@example.com","departmentId":1,"positionId":1}` |
| `GET /api/v1/employees` | — |
| `GET /api/v1/employees/search?department=RH` | — |
| `DELETE /api/v1/employees/{id}` | — |

Exemplos com dados sintéticos; o primeiro cria um departamento:

```sh
curl -X POST http://localhost:8080/api/v1/departments \
  -H 'Content-Type: application/json' \
  -d '{"name":"RH","costCenterCode":"100"}'
curl http://localhost:8080/api/v1/employees
```

No cadastro de departamento, `name` e `costCenterCode` são obrigatórios, não
podem estar vazios após `String.trim()` e têm limite de 255 caracteres cada.
Os valores não são normalizados antes de salvar. O retorno `201` contém `id`,
`name` e `costCenterCode`; entrada inválida retorna `400`.

No cadastro de cargo, `title` e `level` têm as mesmas regras de obrigatoriedade,
`trim()` e limite de 255 caracteres. Os valores são preservados, sem restrição
de duplicidade; o retorno `201` contém `id`, `title` e `level`.

`GET /api/v1/employees` lista colaboradores ativos e
`GET /api/v1/employees/search?department=RH`
filtra pelo nome exato do departamento, sem distinguir maiúsculas de minúsculas.
O colaborador criado recebe `createdAt` e status `ACTIVE`.
`DELETE /api/v1/employees/{id}`
inativa o colaborador e retorna `204`; repetições também retornam `204` sem
gerar outro evento. Um ID inexistente retorna `404`. Inativos deixam de aparecer
nas duas consultas, mas permanecem no banco e seu e-mail continua reservado.
Dados inválidos retornam `400`, referências inexistentes retornam `404` e
e-mail duplicado retorna `409`.

Erros tratados pela aplicação retornam JSON com `status`, `error` e `message`,
sem detalhes da exceção. Por exemplo:

```json
{"status":404,"error":"Not Found","message":"Recurso não encontrado."}
```

As mensagens padrão incluem `400`: "Requisição inválida.", `404`: "Recurso não
encontrado.", `409`: "Conflito com os dados existentes." e `500`: "Erro interno
do servidor.". Outros status têm mensagens genéricas apropriadas. O corpo de
erro mudou em relação ao baseline anterior. A repetição da inativação mudou de
`404` para `204`, conforme a decisão de idempotência.

O arquivo [`employee.http`](employee.http) contém requisições manuais para os
endpoints de colaboradores e os cadastros necessários. No REST Client do VS Code,
execute os blocos em ordem: os IDs vêm das respostas dos cadastros anteriores.
Use um ambiente local isolado e confirme o ID antes de inativar. As requisições
criam e inativam dados.
[`department.http`](department.http) contém cenários manuais de sucesso e
validação do cadastro de departamento; os sucessos também criam dados.
[`position.http`](position.http) exercita o cadastro de cargo e suas validações;
o cenário de sucesso cria dados.
[`errors.http`](errors.http) exercita respostas de erro sem criar ou excluir dados;
o cenário `500` consulta o fallback diretamente, sem simular uma falha interna.
Os testes automatizados verificam limites do status de erro em contexto servlet
simulado e o tratamento de resposta já comprometida; esses cenários não são
reproduzidos pelo roteiro manual.
[`openapi.http`](openapi.http) consulta os documentos OpenAPI e a página Swagger
UI sem alterar dados.

## Eventos e histórico

Criação e inativação gravam `EmployeeCreatedEvent` ou
`EmployeeStatusChangedEvent` na outbox na mesma transação do colaborador. Após
o commit, o agendador publica os eventos no Kafka por uma porta de aplicação e
marca `PROCESSED` após a confirmação do broker. Um consumidor Kafka grava
`employee_history` e confirma o offset após a transação do banco; o identificador
do evento impede duplicação do histórico na reentrega. A mensagem JSON contém
`version`, `eventId`, `type`, `employeeId`, `occurredAt`, `previousStatus` e
`newStatus`, sem nome ou e-mail. O histórico pode ser consultado no banco;
ainda não há endpoint para consulta.

O processador usa locks e uma reserva de 30 segundos, recuperável após
interrupção. Falhas são retentadas após 30 segundos, até três tentativas; depois
o evento fica `FAILED`. Uma interrupção após reservar também conta como tentativa.
Eventos processados e histórico não têm limpeza automática no banco. `PROCESSED`
confirma envio ao Kafka, não consumo pelo histórico ou por outros grupos.
A entrega é pelo menos uma vez; consumidores devem deduplicar por `eventId`.
A chave é o ID do colaborador, mas concorrência e retry na outbox podem alterar
a ordem de publicação. Falhas no consumidor são retentadas sem limite: mensagem
inválida ou erro persistente bloqueia a partição; não há DLQ nem alertas.
Consulte `outbox_events`, o histórico e os logs operacionais.
O H2 em memória perde dados ao parar; se os offsets do grupo Kafka forem mantidos,
reiniciar com H2 vazio não reconstrói automaticamente o histórico. Para replay
controlado, é necessário planejar outro grupo ou os offsets e conferir a
retenção do tópico. Eventos já marcados `PROCESSED` pela versão anterior não
são publicados retroativamente no Kafka; não altere registros existentes sem
um plano de replay. Veja o [ADR 0003](docs/adr/0003-outbox-kafka.md).

Para recuperar um evento `FAILED`, em ambiente autorizado e após investigar a
causa, confirme o banco e o ID do evento, interrompa os processadores e faça
backup antes de executar a alteração controlada. O seguinte comando foi testado
com H2 e PostgreSQL isolados:

```sql
UPDATE outbox_events
SET state = 'PENDING', attempts = 0, next_attempt_at = CURRENT_TIMESTAMP, lease_token = NULL
WHERE event_id = '<id-do-evento>' AND state = 'FAILED';
```

Confirme que somente a linha esperada foi alterada e retome o processador. A
aplicação não oferece autenticação, endpoint administrativo ou operação de
recuperação automatizada.

## Logs de chamadas

Controllers REST e métodos públicos de beans de aplicação com nomes terminados em
`Service` ou `UseCase` geram eventos JSON separados de entrada e saída, com
`invocationId` para correlacioná-los. Exceções interceptadas geram evento
próprio; respostas HTTP com status de erro ao fim da cadeia de filtros também
registram o status, inclusive validações anteriores ao controller. Os logs
manuais existentes continuam independentes.

Exemplo de evento de entrada (valores sintéticos):

```json
{"timestamp":"2026-01-01T00:00:00Z","event":"input","layer":"usecase","class":"com.senior.application.department.impl.CreateDepartmentService","method":"create","invocationId":"exemplo","data":{"name":"[REDACTED]","costCenterCode":"100"}}
```

O logger mascara campos sensíveis conhecidos, como nomes, e-mails, `id`,
`employeeId`, senhas e tokens, inclusive em objetos e listas aninhados. Outros
identificadores, como `departmentId`, não são mascarados. Headers de
`ResponseEntity` não são registrados. Os eventos de erro usam as mesmas
mensagens genéricas do contrato HTTP, não a mensagem original da exceção.
Por segurança, as mensagens e stack traces de `DefaultHandlerExceptionResolver`
e `SqlExceptionHelper` também são ocultados, preservando categoria e nível.

O mascaramento depende dos nomes de campos conhecidos: dados sensíveis em campos
desconhecidos ou strings livres, outros loggers e logs manuais podem não ser
protegidos. Revise os campos ao adicionar DTOs e antes de usar dados reais. O
aspecto depende de proxies Spring; chamadas internas na mesma classe e métodos
privados não são interceptados. Validações anteriores ao controller registram o
status HTTP, não o corpo. A serialização e os eventos podem aumentar o custo de
execução e o volume de logs.

## Requisitos do projeto

Esta seção registra o escopo e os critérios do desafio. São requisitos-alvo,
não uma afirmação de que todos já estão implementados. O estado atual e as
decisões pendentes estão descritos nas seções anteriores, em
[`project_structure.md`](project_structure.md), no
[`PRD`](docs/prd.md) e na [`especificação`](docs/spec.md).
PRD e especificação são documentos vigentes; isso não aprova propostas
identificadas como tais nem comprova que todo o desenho alvo foi implementado.

### Objetivo e engenharia com agentes

O serviço deve gerenciar colaboradores e estrutura organizacional e permitir
integrações assíncronas futuras com baixo acoplamento. A entrega avalia tanto o
software quanto o kit de engenharia com agentes. Espera-se uma solução completa
em Java com Spring Boot, aplicando DDD, Clean/Hexagonal Architecture, SOLID,
testes automatizados, práticas modernas de engenharia e entrega contínua. O
trabalho deve seguir a especificação, codificar padrões reutilizáveis em skills,
aplicar verificações sistêmicas e manter domínio humano sobre o código entregue.
Saídas de agentes devem ser verificadas; aceitar código sem revisão não atende
ao requisito de qualidade. As ferramentas ficam a critério da equipe; a escolha
da ferramenta não é avaliada por si só.

Os artefatos obrigatórios de produto e arquitetura são `docs/prd.md`,
`docs/spec.md` e `docs/adr/`. O kit de skills deve:

- incluir as skills necessárias, documentando para cada uma o problema que
  resolve, o recorte escolhido, as relações com outras skills e decisões de
  arquitetura e como evoluí-la;
- documentar skills consideradas e não criadas, com os motivos, e explicar como
  o time pode usar o kit para evoluir o sistema;
- definir os dados que nunca podem ser fornecidos a modelos e as permissões dos
  agentes no projeto;
- incluir salvaguardas automáticas apropriadas, explicando a escolha, pois skills
  não garantem que erros sejam detectados;
- ser usadas para construir partes relevantes do próprio sistema;
- guardar evidências sanitizadas, como PRs, commits e sessões exportadas em
  `docs/ai-sessions/`, sem dados sensíveis, incluindo o que falhou na primeira
  versão e como as skills foram ajustadas.

No contexto do banco, não fornecer a modelos dados reais de colaboradores,
e-mails pessoais, credenciais, tokens, chaves, dumps de banco, logs de produção,
dados bancários ou informações internas restritas. Usar dados sintéticos em
exemplos e evidências. Agentes podem ler e alterar arquivos do repositório e
executar builds, testes e verificações locais; não devem acessar produção,
bancos reais, segredos ou serviços internos, nem fazer deploy. Operações
destrutivas, publicação, alteração de permissões e decisões de negócio exigem
autorização explícita.

O diário de engenharia com agentes em `AI_USAGE.md` deve registrar fatos, sem
inventar resultados, usando as seções e campos abaixo:

1. Setup: ferramentas, modelos e configuração do agente, com os motivos.
2. Divisão do trabalho, em tabela com parte, skill/agente livre/pessoa/ambos e
   motivo; incluir o início antes das skills e quando cada uma foi criada.
3. Decisões, em tabela com número, decisão, sugestão do agente, decisão humana,
   motivo e referência.
4. Pelo menos cinco intervenções: ação do agente, detecção, correção e prevenção
   de recorrência.
5. Evolução de cada skill e os motivos das mudanças.
6. Dois prompts ou instruções de skill que funcionaram na íntegra e um que falhou
   e foi reescrito, com os motivos.
7. Como a correção é verificada além dos testes produzidos pelo agente.
8. O que não foi delegado e por quê.
9. Tempo total aproximado, proporção estimada de código escrito por agentes e
   custo, se conhecido.
10. O que seria feito de forma diferente.

### Requisitos funcionais e técnicos

As entidades requeridas são:

- **Employee:** `id`, `name`, `email`, `departmentId`, `positionId`, `createdAt`
  e `status`.
- **Department:** `id`, `name` e `costCenterCode`.
- **Position:** `id`, `title` e `level` (por exemplo, Junior, Pleno ou Sênior).

A API deve oferecer `GET /employees`, `POST /employees`,
`DELETE /employees/{id}`, `GET /employees/search?department=RH`,
`POST /departments` e `POST /positions`.
Esses caminhos reproduzem o enunciado. Por decisão da pessoa responsável,
a implementação usa `/api/v1` como base e não expõe os caminhos sem prefixo.
Essa interpretação do enunciado ainda depende da avaliação da entrega.

Ao criar um colaborador, publicar `EmployeeCreatedEvent`; ao inativá-lo,
publicar `EmployeeStatusChangedEvent`. Consumidores internos devem gerar logs
customizados e atualizar um histórico de mudanças, evitando duplicação em caso
de reentrega. A implementação pode usar Spring Events com `@Async`, Spring Cloud
Stream, Apache Kafka (preferido) ou RabbitMQ.

A arquitetura deve aplicar DDD, Clean ou Hexagonal Architecture e separar
`domain`, `application`, `infrastructure` e `interfaces`. As regras de domínio
não devem depender de frameworks. A persistência deve usar JPA; PostgreSQL é a
opção preferida para uso real e H2 é aceitável para testes e desenvolvimento
local. Migrations são obrigatórias, com scripts versionados em
`src/main/resources/db/migration/`; o projeto escolheu Flyway.

São obrigatórios testes unitários de domínio e aplicação com alta cobertura,
testes de integração com banco, e testes de publicação e consumo de eventos.
Testcontainers é recomendado; 80% é a cobertura mínima sugerida no desafio.
A aplicação deve estar pronta para Docker, com `Dockerfile` funcional e
`docker-compose.yml` com PostgreSQL, e poder ser executada localmente com ou sem
containers.

### Conteúdo requerido nesta documentação

O README deve explicar a arquitetura adotada, instruir build, testes e execução
local e via Docker Compose, trazer exemplos de chamadas da API e link para
Swagger, descrever os eventos assíncronos, indicar o banco padrão (H2 ou
PostgreSQL), apontar a documentação do kit de skills e incluir link para
`AI_USAGE.md`. O Dockerfile, os dois modos de Compose, a primeira migration e
Swagger/OpenAPI foram adicionados.

### Diferenciais e entrega

São diferenciais avaliados: Outbox Pattern, Spring Actuator e logs estruturados,
mensageria desacoplada por interfaces, versionamento da API, integração contínua,
diagrama de arquitetura e uma verificação da qualidade das skills ao longo do
tempo.

A entrega final deve manter o histórico de commits e PRs em um repositório Git
público e fornecer o link desse repositório à equipe avaliadora.