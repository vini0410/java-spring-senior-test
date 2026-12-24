# Estrutura e regras do projeto

**Atualizado:** 2026-12-24
**Uso:** ponto de entrada para pessoas e agentes que retomem o trabalho.

## 1. Objetivo do serviço

Serviço Java/Spring Boot para gerenciar colaboradores, departamentos e cargos,
publicar eventos assíncronos de mudanças e manter histórico auditável. As regras
de negócio devem permanecer independentes de Spring, JPA e do broker escolhido.

Leia este documento junto com `docs/prd.md`, `docs/spec.md` e `AI_USAGE.md`.
Decisões ainda abertas não devem ser tratadas como requisitos aprovados.

## 2. Estado atual do repositório

```text
.
├── .github/
│   ├── skills/               # revisão de documentação e testes de endpoints
│   └── workflows/            # validação Maven e relatório de cobertura
├── AGENTS.md
├── AI_USAGE.md
├── README.md
├── Dockerfile
├── .dockerignore
├── compose.db.yaml           # PostgreSQL para aplicação executada localmente
├── compose.yaml              # PostgreSQL, Kafka e aplicação em containers
├── actuator.http             # consulta de saúde
├── department.http           # requisições manuais de departamentos
├── employee.http             # requisições manuais de colaboradores
├── errors.http               # requisições manuais de erros HTTP
├── openapi.http              # documentação OpenAPI e Swagger UI
├── position.http             # requisições manuais de cargos
├── pom.xml
├── project_structure.md
├── docs/
│   ├── agent-kit/            # catálogo e cenários de avaliação de skills
│   ├── adr/                  # decisões arquiteturais confirmadas
│   ├── ai-sessions/          # evidências sanitizadas de sessões
│   ├── architecture.md      # diagrama do estado implementado
│   ├── prd.md                # requisitos e escopo de produto vigentes
│   └── spec.md               # desenho alvo e pendências
└── src/
    ├── main/
    │   ├── java/com/senior/
    │   │   ├── OrganizationApplication.java
    │   │   ├── application/department/interfaces/ # portas
    │   │   ├── application/department/impl/       # caso de uso
    │   │   ├── application/employee/interfaces/ # casos de uso e portas
    │   │   ├── application/employee/impl/       # serviços
    │   │   ├── application/position/interfaces/ # portas
    │   │   ├── application/position/impl/       # caso de uso
    │   │   ├── domain/department/     # modelo e invariantes
    │   │   ├── domain/employee/       # status e eventos
    │   │   ├── domain/position/       # modelo e invariantes
    │   │   ├── infrastructure/
    │   │   │   ├── configuration/DepartmentConfiguration.java
    │   │   │   ├── configuration/EmployeeConfiguration.java
    │   │   │   ├── configuration/PositionConfiguration.java
    │   │   │   ├── events/consumer/  # consumidor e histórico JPA
    │   │   │   ├── events/outbox/    # outbox e processamento local
    │   │   │   ├── events/kafka/     # adaptador de publicação e consumo Kafka
    │   │   │   ├── logging/          # eventos JSON e filtro de erros HTTP
    │   │   │   ├── web/              # respostas padronizadas de erro
    │   │   │   └── persistence/jpa/
    │   │   │       ├── entities/     # entidades JPA
    │   │   │       ├── repositories/ # contratos Spring Data
    │   │   │       └── stores/       # adaptadores das portas da aplicação
    │   │   └── interfaces/rest/v1/
    │   │       ├── OrganizationController.java
    │   │       └── OrganizationDtos.java       # DTOs HTTP de entrada e saída
    │   └── resources/
    │       ├── application.properties
    │       ├── application-local.properties
    │       ├── application-prod.properties
    │       ├── db/migration/       # scripts versionados Flyway
    │       └── logback-spring.xml    # saída JSON e proteção de logs de framework
    └── test/java/com/senior/       # domínio, aplicação e integração
```

O código atual é um baseline Spring Boot funcional, reorganizado em pacotes por
responsabilidade, com separação dos fluxos principais e infraestrutura de
eventos ainda a evoluir. O perfil local usa H2 com `create-drop`; o perfil de
produção configura PostgreSQL e `ddl-auto=validate`. `DELETE`
inativa o colaborador, e a criação e a inativação gravam eventos na outbox
transacional para publicação no Kafka e histórico no banco. Há migration inicial Flyway;
o H2 em memória padrão não mantém histórico após o encerramento.
O springdoc expõe OpenAPI e Swagger UI sem autenticação; o uso deve permanecer
em ambiente controlado. O Actuator expõe apenas saúde resumida por padrão.
Colaboradores usam os value objects `EmployeeName`, `Email`, `DepartmentId` e
`PositionId`; a validação de formato de e-mail permanece na interface HTTP.

O `Dockerfile` constrói o JAR com Java 17 e o executa em uma imagem JRE como
usuário não-root. `compose.db.yaml` oferece PostgreSQL para executar a aplicação
localmente; `compose.yaml` conecta os containers da aplicação, banco e Kafka. A
aplicação no Compose completo usa o perfil `prod`. Os Compose têm credenciais
padrão somente para desenvolvimento local e armazenam os dados em volume
nomeado. No perfil `prod`, Flyway aplica a migration inicial em banco vazio antes
de Hibernate validar o schema. Banco existente sem histórico Flyway exige plano
de transição; não há baseline automático.

## 3. Estrutura alvo do código

O pacote base é `com.senior`, usando `src/main/java/com/senior/*`. A migração
dos pacotes existentes foi solicitada e iniciada; a estrutura abaixo continua
sendo o alvo, não uma descrição de camadas já completamente implementadas.

Evoluir gradualmente para camadas explícitas, organizadas por contexto:

```text
src/main/java/com/senior/
├── domain/
│   ├── employee/
│   ├── department/
│   ├── position/
│   └── audit/
├── application/
│   ├── department/{interfaces,impl}/
│   ├── employee/{interfaces,impl}/
│   └── position/{interfaces,impl}/
├── infrastructure/
│   ├── persistence/jpa/
│   ├── persistence/migration/
│   ├── events/outbox/
│   ├── events/consumer/
│   └── configuration/
└── interfaces/
    └── rest/v1/
```

- `domain`: agregados, entidades, value objects, invariantes e eventos de
  domínio; não depende de frameworks.
- `application`: casos de uso e portas de entrada/saída; coordena transações sem
  conhecer detalhes de infraestrutura.
- `infrastructure`: adaptadores JPA, migrations, outbox, mensageria e
  configurações técnicas.
- `interfaces`: controllers, DTOs, validação de transporte e mapeamento HTTP.
- Entidades JPA não são contratos públicos da API.

No estado atual, as entidades anotadas com JPA estão em
`infrastructure/persistence/jpa/entities` e os repositórios Spring Data em
`infrastructure/persistence/jpa/repositories`, não no domínio. Os `stores` em
`infrastructure/persistence/jpa/stores` implementam as portas da aplicação
usando esses repositórios; suas transações permanecem nos adaptadores. Os fluxos de departamento,
cargo e colaborador usam casos de uso e portas independentes de frameworks,
implementadas por adaptadores JPA. Para colaboradores, a unidade de trabalho
mantém atualização e outbox na mesma transação e bloqueia a linha durante a
inativação. O controller retorna DTOs definidos em `OrganizationDtos.java`, sem
expor entidades JPA. O caminho Java `rest/v1` organiza o código; as rotas de
negócio estão disponíveis apenas sob `/api/v1`, sem aliases para os caminhos
anteriores, conforme o [ADR 0004](docs/adr/0004-versionamento-api.md).

Destino das migrations: `src/main/resources/db/migration/`. PostgreSQL é alvo
para persistência durável; H2 permanece para inicialização local. Flyway foi
escolhido no [ADR 0001](docs/adr/0001-migrations-flyway.md), e sua migration
inicial foi testada em PostgreSQL isolado; a transição de banco existente
está fora do escopo desta entrega.

## 4. Domínio e API requeridos

### Entidades

- `Employee`: `id`, `name`, `email`, `departmentId`, `positionId`, `createdAt`,
  `status`.
- `Department`: `id`, `name`, `costCenterCode`.
- `Position`: `id`, `title`, `level`.

### Rotas

Os caminhos abaixo reproduzem o enunciado. A implementação usa `/api/v1` como
base e não expõe os caminhos sem prefixo, como documentado no ADR 0004. A
interpretação do enunciado permanece sujeita à avaliação da entrega.

- `GET /employees`
- `POST /employees`
- `DELETE /employees/{id}`
- `GET /employees/search?department=RH`
- `POST /departments`
- `POST /positions`

### Regras de negócio e eventos

- Novos colaboradores começam em `ACTIVE`.
- Criação publica `EmployeeCreatedEvent`.
- Mudança de status publica `EmployeeStatusChangedEvent`, com status anterior e
  novo status.
- Consumidores devem gerar logs e atualizar um histórico durável, sem duplicar
  registros em caso de reentrega.
- A V1 usa outbox local na mesma transação da mudança e processamento
  assíncrono. Conforme o ADR 0003, o processamento publica no Kafka e o
  consumidor de histórico registra os eventos recebidos.
- As decisões de inativação e retenção da V1 estão no ADR 0002. A busca e a
  unicidade de e-mail mantêm o comportamento documentado no README; definir
  regras adicionais está fora do escopo desta entrega.

## 5. Documentação

- `docs/prd.md`: objetivo, usuários, capacidades, critérios de aceite e limites
  de produto.
- `docs/spec.md`: arquitetura, domínio, fluxo de eventos, persistência,
  verificações e decisões abertas.
- `docs/architecture.md`: diagrama e limites da arquitetura implementada.
- `docs/adr/`: decisões arquiteturais confirmadas; registrar alternativas,
  contexto e consequências. Não criar ADR para uma proposta ainda não aprovada.
- `AI_USAGE.md`: registro factual do uso de agentes, decisões, intervenções,
  prompts, verificações, limites e métricas conhecidas.
- `docs/agent-kit/`: catálogo e cenários de avaliação das skills.
  `docs/ai-sessions/` contém trechos sanitizados, inclusive um extrato
  selecionado dos eventos da sessão; não são sessões integrais.
- `README.md`: manter arquitetura, build, execução local/Docker, API, Swagger,
  banco padrão, eventos, skills e link para `AI_USAGE.md` atualizados.

Não duplicar em vários documentos a mesma decisão normativa: manter requisitos
no PRD, comportamento e critérios técnicos na spec, decisão aprovada no ADR e
histórico de trabalho em `AI_USAGE.md`.

## 6. Criação e evolução das skills

As skills ficam em:

```text
.github/skills/<skill-name>/SKILL.md
```

Criar uma skill quando houver um fluxo recorrente e delimitado que precise
preservar invariantes do projeto. Evitar skills tão pequenas que apenas
reexpressem uma regra, ou tão amplas que tentem substituir a especificação e a
revisão humana.

Existem as skills `revisao-documentacao` e `testes-endpoints`, descritas no
catálogo. Recortes adicionais propostos para avaliação, ainda não implementados:

1. `spec-and-adr`: transformar requisitos em PRD/spec/ADR coerentes.
2. `domain-modeling`: modelar invariantes, agregados e value objects sem
   dependências de framework.
3. `hexagonal-feature`: implementar casos de uso mantendo as fronteiras de
   camadas.
4. `persistence-migrations`: evoluir persistência e schema por migrations.
5. `async-outbox-audit`: publicar, consumir e auditar eventos com idempotência.
6. `verification`: escolher e executar verificações apropriadas e não depender
   apenas de testes produzidos pelo próprio agente.
7. `privacy-security`: proteger dados e aplicar limites de acesso e segurança.

Para cada skill, documentar no `SKILL.md`:

- problema que resolve e motivo do recorte;
- entradas, resultados, limites e passos de trabalho;
- invariantes obrigatórias e como se relaciona com as demais skills e ADRs;
- verificações que precisam passar;
- quando e como revisar a skill se o padrão do projeto mudar.

Manter em `docs/agent-kit/skills-catalog.md` um catálogo com skills existentes,
skills consideradas e não criadas e o motivo. Alterações de skill devem ser
revisadas e avaliadas localmente com cenários reproduzíveis, não no CI. Usar as
skills aplicáveis após mudanças reais e registrar versões, falhas e correções
em `AI_USAGE.md`; não alegar uso ou eficácia antes de haver evidência. Para
preservar a história, versionar cada alteração em Git e não reescrever commits
existentes.

## 7. Dados, permissões e limites para agentes

**Nunca enviar a modelos:** dados reais de colaboradores, e-mails pessoais,
credenciais, tokens, chaves, dumps de banco, logs de produção, dados bancários
ou informações internas restritas. Usar dados sintéticos em exemplos, testes e
sessões exportadas.

**Permissões propostas:** ler e alterar arquivos do repositório e executar
builds, testes e verificações locais. Sem acesso a produção, bancos reais,
segredos, serviços internos ou deploy. Operações destrutivas, publicação,
alterações de permissões e decisões de negócio exigem autorização explícita.
Esta regra descreve a política pretendida; não garante, por si só, bloqueio
técnico das ferramentas.

Agentes devem ler PRD, spec, ADRs pertinentes e esta página antes de alterar
arquitetura. Se uma decisão de produto estiver em aberto, não inventar o
comportamento; registrar a dúvida e avançar somente no trabalho independente
daquela decisão.

## 8. Evidências e verificações

- Preservar PRs e commits; não alterar histórico publicado.
- Guardar evidências e exportações de sessões em `docs/ai-sessions/` somente
  após remover dados sensíveis e conferir o conteúdo; indicar se são trechos.
- Registrar fatos, prompts e intervenções reais; quando custo ou duração forem
  desconhecidos, identificá-los como indisponíveis.
- Para mudanças no produto, executar verificações Maven adequadas, testes de
  domínio/aplicação/integração, análise estática e verificações de arquitetura.
- Para mudanças em skills, adicionar cenários de avaliação e registrar
  resultados; uma skill não substitui revisão, testes do produto ou aprovação de
  decisões.

## 9. Contexto de handoff

Antes de trabalhar, confirme branch, diretório e `git status`. Preserve alterações
locais existentes e limite o escopo do commit aos arquivos da tarefa. Leia
`docs/prd.md`, `docs/spec.md` e `AI_USAGE.md`. PRD e spec são documentos
vigentes; propostas e decisões em aberto continuam identificadas como tais.
`docs/adr/` registra decisões aprovadas, incluindo Flyway. O catálogo e os
cenários das skills estão em `docs/agent-kit/`; `docs/ai-sessions/` contém
evidência sanitizada.

Não caracterizar o serviço por contextos externos ao produto. A aplicação
simula uma configuração `prod` local, mas não será usada em produção real.
