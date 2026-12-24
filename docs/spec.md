# Especificação — Serviço de Estrutura Organizacional

**Status:** documento vigente, definido pela pessoa responsável em 2026-12-24.
**Data:** 2026-12-23

O escopo e os pontos de validação estão na seção 8; decisões confirmadas estão
em `docs/adr/`. O status do documento não aprova propostas ou decisões em aberto,
nem implica que todo o desenho alvo tenha sido implementado. As seções históricas
e os planos identificados como propostas mantêm esses contextos.

## 1. Organização arquitetural proposta

Adotar arquitetura hexagonal, com regras de domínio sem dependências de
framework. Separar camadas e organizar seus elementos por contexto de negócio:

```text
src/main/java/<package>/
  domain/
    employee/       # agregado, identidade, value objects, status e eventos
    department/     # agregado e value objects
    position/       # agregado e value objects
    audit/          # modelo de histórico, sem dependência de persistência
  application/
    employee/interfaces/  # casos de uso e portas
    employee/impl/        # orquestração dos casos de uso
    department/           # interfaces e implementações
    position/             # interfaces e implementações
  infrastructure/
    persistence/jpa/
    persistence/migration/
    events/outbox/
    events/consumer/
    configuration/
  interfaces/
    rest/v1/        # controllers, DTOs e mapeamento HTTP
```

O domínio define invariantes e contratos próprios. A camada de aplicação
coordena casos de uso e transações. Adaptadores REST e infraestrutura implementam
as portas, sem fazer entidades JPA atravessarem a API.
O [diagrama da arquitetura implementada](architecture.md) distingue esse
estado do desenho proposto nesta seção.

## 2. Modelo e invariantes iniciais

- `Employee` é o agregado que controla sua identidade, dados essenciais e
  transições de status. Não deve permitir mudança de status fora das operações
  de domínio correspondentes.
- `Department` e `Position` são referências organizacionais com identidade
  própria; não devem ser carregados como dependências obrigatórias de domínio
  dentro do agregado de colaborador.
- Value objects candidatos: `EmployeeId`, `EmployeeName`, `Email`,
  `DepartmentId`, `CostCenterCode`, `PositionId` e `PositionLevel`.
- Para colaboradores, `EmployeeName`, `Email`, `DepartmentId` e `PositionId`
  foram implementados sem alterar os contratos HTTP ou as validações anteriores.
  `Email` valida não-vazio e tamanho no domínio; o formato continua validado na
  interface HTTP. Os demais candidatos não foram implementados.
- Um colaborador criado inicia em `ACTIVE`.
- Os limites e a unicidade existentes estão no README; definir uma nova
  política de unicidade ou normalização de e-mail está fora desta entrega.

## 3. Casos de uso e interface HTTP

Casos de uso: criar colaborador, listar colaboradores, pesquisar por
departamento, inativar/remover colaborador, criar departamento e criar cargo.
Controllers validam o contrato de transporte e delegam à aplicação; não contêm
regras de negócio.

O contrato OpenAPI documenta as respostas e os erros principais. A busca atual
usa o nome exato de departamento, ignorando maiúsculas/minúsculas; não há
paginação. Definir outra semântica ou acrescentar paginação está fora desta
entrega, sem mudar o comportamento existente.

As rotas de negócio são expostas apenas com prefixo `/api/v1`; as rotas
anteriores sem prefixo não estão disponíveis. O contrato OpenAPI inclui as
rotas versionadas; as rotas de documentação e saúde permanecem sem esse
prefixo. A decisão está no
[ADR 0004](adr/0004-versionamento-api.md).

Os erros tratados pela aplicação retornam `status`, `error` e `message` em JSON.
As mensagens são genéricas e compartilhadas com os logs de erro, sem expor
detalhes da exceção. O README descreve os status principais. Erros após o
comprometimento da resposta ou fora do controle da aplicação não são garantidos
nesse formato. O springdoc expõe a descrição dos endpoints em `/v3/api-docs`
e a interface em `/swagger-ui/index.html`, incluindo schemas e respostas
principais. Ambos estão acessíveis sem autenticação, assim como a API.

## 4. Eventos e auditoria

Eventos de domínio obrigatórios:

- `EmployeeCreatedEvent`
- `EmployeeStatusChangedEvent`, com status anterior e novo status

Fluxo de confiabilidade proposto:

1. O caso de uso altera o agregado e grava um registro de outbox na mesma
   transação de banco.
2. Um publicador assíncrono entrega eventos pendentes ao adaptador de mensageria.
3. Consumidores geram logs estruturados e gravam o histórico de mudanças.
4. O consumidor deduplica por `eventId`, permitindo reentrega sem duplicar o
   histórico.

A tabela de outbox deve conter, no mínimo, identificador único do evento, tipo,
identificador do agregado, payload versionado, instante de ocorrência, estado de
entrega e dados de retry. A tabela de histórico deve guardar `eventId`,
identificador do colaborador, tipo, instante e os dados mínimos para entender a
mudança. Evitar copiar dados pessoais desnecessários para eventos, logs ou
histórico.

Na implementação atual, o processador usa uma porta de publicação e o adaptador
Kafka; o consumidor de histórico recebe do tópico, não diretamente da outbox.
O envio é pelo menos uma vez, com deduplicação por `eventId`. A política de
tentativas e retenção está no [ADR 0002](adr/0002-ciclo-vida-e-outbox.md);
Kafka, ordenação e limites estão no [ADR 0003](adr/0003-outbox-kafka.md).
Alertas e DLQ não estão implementados.

## 5. Persistência e operação

- JPA implementa os adaptadores de persistência: `persistence/jpa/entities`
  contém entidades, `repositories` contém contratos Spring Data e `stores`
  implementa as portas da aplicação.
- PostgreSQL é a opção alvo para uso persistente; H2 pode ser usado para
  desenvolvimento local.
- Durante a evolução dos fluxos, executar os testes de persistência com H2. Ao
  alcançar a V1, executar o perfil `prod` contra PostgreSQL local isolado, com
  dados sintéticos e configuração local, para verificar migrations e fluxos.
  Não conectar essa validação a produção ou a serviços externos.
- Flyway aplica a migration inicial versionada em
  `src/main/resources/db/migration`, como decidido no
  [ADR 0001](adr/0001-migrations-flyway.md). O perfil `prod` usa
  `ddl-auto=validate`, sem criação ou atualização de schema pelo Hibernate.
  O perfil `local` mantém H2 com `create-drop` e Flyway desativado.
- A migration inicial destina-se a schema vazio; não há baseline automático ou
  procedimento para transição de banco existente, que está fora desta entrega.
  A migration inicial e testes dos fluxos existentes passaram em PostgreSQL
  isolado.
- Fornecer Dockerfile e dois modos Docker Compose com PostgreSQL: banco isolado
  para aplicação local e banco, Kafka e aplicação em containers. Implementados,
  com sintaxe Compose validada por `docker compose config`. Build e execução
  do Compose completo foram validados com Podman rootless e API compatível com
  Docker, incluindo migration, fluxo HTTP e Kafka em recursos descartáveis; o
  daemon Docker padrão não foi validado.
- Os arquivos Compose usam valores padrão locais para conveniência; não são
  credenciais para ambientes compartilhados. Em `prod`, Flyway aplica a
  migration antes de Hibernate validar o schema.
- Manter Swagger/OpenAPI coerente com a API. Actuator expõe somente
  `/actuator/health`, sem detalhes de componentes e sem autenticação. Controle
  de acesso e alertas estão fora da entrega; não expor a aplicação fora de
  ambiente controlado nem usar credenciais de exemplo em ambientes reais.
- O logger atual registra entrada e saída de controllers e serviços/casos de uso
  Spring em eventos JSON separados, com mascaramento por nome de campos
  conhecidos e mensagens de erro genéricas por status. A implementação e
  seus limites de privacidade, proxies e logs de framework estão no README;
  ela não garante proteção de dados em todos os logs ou campos futuros.

## 6. Verificação

- Testes unitários para invariantes e transições de domínio, sem iniciar Spring.
- Testes de aplicação com portas substituídas por doubles, verificando
  transações e eventos.
- Durante o desenvolvimento, testes de integração com H2. Na validação da V1,
  testes de integração com PostgreSQL local (por exemplo, via Testcontainers),
  incluindo migrations, constraints e repositórios.
- Testes de eventos para publicação, consumo, reentrega e criação do histórico.
- Testcontainers exercita migration e fluxo de colaboradores/outbox em
  PostgreSQL e Kafka descartáveis; sem runtime compatível os testes são ignorados.
  JaCoCo gera relatório em `target/site/jacoco/`; CI verifica que os testes de
  PostgreSQL e Kafka não foram ignorados. O checkout configura `GIT_DEFAULT_HASH=sha256`
  para o formato de objetos deste repositório. A
  [execução do CI no PR 4](https://github.com/vini0410/java-spring-senior-test/actions/runs/51585002560)
  passou com Java 17 e confirmou os testes PostgreSQL da versão anterior ao
  Kafka. O [CI do PR 6](https://github.com/vini0410/java-spring-senior-test/actions/runs/51603788384)
  passou para o commit `26357ad`, incluindo a exigência dos testes PostgreSQL
  e Kafka; alterações posteriores exigem nova validação.
- Testes de API para validação de entrada, respostas e cenários de erro.
- Limiares automáticos de cobertura, regras de dependência entre camadas e
  análise estática são melhorias possíveis, não critérios definidos para esta
  entrega. O [catálogo do kit](agent-kit/skills-catalog.md) diferencia os
  guardrails existentes de propostas para evolução de contratos.
- Usar as skills aplicáveis localmente após alterações e avaliar cenários
  pertinentes quando as skills ou seus padrões mudarem, sem executá-las no CI.
  Essa verificação complementa os testes do produto; os limites da evidência
  existente estão no [catálogo do kit](agent-kit/skills-catalog.md).

## 7. Privacidade e permissões de agentes

Política proposta: agentes podem ler e alterar arquivos do repositório, executar
builds, testes e verificações locais. Não devem acessar produção, bancos reais,
segredos, serviços internos nem realizar deploy, publicação ou operações
destrutivas sem autorização explícita. Essa política documental não implica que
permissões técnicas já estejam bloqueadas.

Nunca fornecer a modelos dados reais de colaboradores, e-mails pessoais,
credenciais, tokens, chaves, dumps, logs de produção ou informações internas
restritas. Usar valores sintéticos em exemplos e evidências.

## 8. Escopo e pontos de validação

A pessoa responsável dispensou, para esta entrega, autenticação/autorização,
alertas, transição de bancos existentes, paginação e definições adicionais de
busca ou e-mail. Isso não altera as regras já implementadas nem torna a API
adequada para exposição externa ou dados reais.

Permanecem para validação da entrega: suficiência das evidências sanitizadas e
registro factual de uma instrução ou prompt falho e sua reescrita. A pessoa
responsável aprovou a publicação Kafka, uma das tecnologias citadas nos
requisitos; a revisão final cabe ao avaliador.
A execução do CI é uma verificação de diferencial, não uma exigência de
produção. O Compose atualizado foi validado localmente; o CI atualizado passou
no PR 6 para o commit identificado na seção 6.

### Retomar após a organização dos PRs

- **Kit de IA:** revisar as evidências sanitizadas e a suficiência do registro
  de instrução ou prompt falho e sua reescrita, somente com evidência real. Há
  um ensaio controlado parcial das duas skills em `docs/agent-kit/`, sem
  avaliação independente; qualidade ao longo do tempo continua sem comprovação.
- **Entrega e diferenciais:** concluir a revisão humana. O diagrama da
  arquitetura atual está em [architecture.md](architecture.md). A visibilidade
  do repositório foi confirmada como pública em 2026-12-24; confirme-a novamente
  no momento da entrega.

As decisões implementadas de inativação, retry e retenção estão no
[ADR 0002](adr/0002-ciclo-vida-e-outbox.md); a substituição do consumo direto
por Kafka está no [ADR 0003](adr/0003-outbox-kafka.md).

## 9. Estado do código observado em 2026-12-23

Esta seção é histórica; a integração Kafka posterior está na seção 4.

Os cadastros de departamento e cargo usam modelos e invariantes de domínio,
casos de uso e portas sem dependência de framework, além de adaptadores JPA
transacionais. O controller retorna DTOs, preservando os contratos
`POST /departments` e `POST /positions`; não foram adotadas regras novas de
unicidade ou normalização para esses cadastros. Colaboradores têm modelo de
domínio, casos de uso e portas independentes de framework; o adaptador JPA
implementa consultas e unidade de trabalho transacional. Os endpoints retornam
DTOs, não entidades JPA. A infraestrutura de eventos e outros detalhes do
desenho alvo não devem ser presumidos completos: a publicação externa não está
implementada.
`DELETE` inativa colaboradores e é idempotente; consultas filtram ativos.
Criação e inativação gravam eventos em outbox na mesma transação; o consumidor
local registra histórico com deduplicação por ID. O perfil de produção valida
o schema sem alterá-lo; a primeira migration e fluxos foram validados em
PostgreSQL isolado. Transição de banco existente e operação real estão fora do
escopo desta entrega.

## 10. Plano proposto de desenvolvimento incremental

Este plano é uma proposta para revisão, não aprova decisões de produto nem
altera o comportamento do baseline. Cada etapa entrega um fluxo vertical:
contrato, domínio, aplicação, persistência, interface, documentação e testes
necessários para executar e verificar o comportamento de ponta a ponta. Uma
etapa não depende de concluir todas as camadas de todos os domínios antes de
produzir um fluxo executável.

1. **Preparação:** confirmar escopo e decisões que bloqueiam o primeiro fluxo,
   registrar apenas decisões aprovadas em ADR e estabelecer o baseline dos testes
   e da inicialização. Foi escolhida a estratégia Flyway para o schema.
2. **Primeiro fluxo — proposta: cadastro de departamento:** modelar apenas os
   invariantes confirmados, criar caso de uso e portas, persistência e adaptação
   HTTP de `POST /departments`, sem mudar seu contrato inadvertidamente. Exercer
   o fluxo completo antes de iniciar outro domínio. O cadastro de departamento
   foi implementado nesse recorte e aguarda revisão humana.
3. **Cargo:** o ciclo de `POST /positions` foi implementado sem adicionar regras
   de negócio ainda não confirmadas e aguarda revisão humana.
4. **Colaborador:** criação e consultas preservam as referências existentes;
   inativação e filtros de ativos usam domínio, casos de uso e portas. A unidade
   de trabalho assegura a mesma transação para a mudança e o evento.
5. **Eventos e auditoria:** outbox, publicação Kafka, histórico e reentrega
   idempotente foram implementados e testados em ambientes isolados.
   Operação real e alertas estão fora do escopo.
6. **Integração e operação:** validar todos os fluxos juntos, migrations em banco
   real de teste, Docker Compose, OpenAPI, observabilidade e segurança conforme
   decisões aprovadas. Executar regressão ponta a ponta e revisão humana antes
   de considerar a versão final.

### Critério de conclusão de cada fluxo

- Revisar dependências e limites de camada; manter regras de domínio sem Spring
  ou JPA e expor contratos sem entidades JPA. Não afirmar arquitetura completa
  enquanto serviços ainda dependerem diretamente de infraestrutura.
- Testar regras de domínio e casos de uso isoladamente; testar API, validações,
  persistência e falhas por integração com H2 durante cada fluxo. H2 isoladamente
  não comprova compatibilidade com PostgreSQL: essa verificação integra a
  validação da V1 no perfil `prod`, apontado para banco local isolado.
- Iniciar a aplicação em ambiente local controlado, verificar readiness e
  exercitar o fluxo HTTP, inclusive erros relevantes. Executar `mvn verify` e as
  verificações de arquitetura e análise estática disponíveis; registrar comandos,
  resultados e tudo que não pôde ser executado.
- Revisar README, spec e demais documentos impactados com a skill de
  [revisão de documentação](../.github/skills/revisao-documentacao/SKILL.md);
  adicionar OpenAPI à comparação quando estiver implementado.
- Registrar evidências e lacunas em `AI_USAGE.md`; obter revisão humana. Nenhuma
  etapa autoriza merge automático do PR.

Os pontos de validação da seção 8 não devem ser tratados como concluídos sem
evidência. Melhorias fora do escopo não são requisitos aprovados.

## 11. Primeiro fluxo proposto: cadastrar departamento

**Objetivo:** percorrer um fluxo vertical executável de `POST /departments`,
da validação HTTP ao armazenamento e resposta, antes de aplicar o mesmo processo
aos demais contextos. O recorte foi implementado e aguarda revisão humana; o
plano não aprova decisões em aberto; migrations foram implementadas posteriormente.

### Contrato do baseline a preservar

- Entrada JSON com `name` e `costCenterCode`, ambos obrigatórios, não vazios
  após `String.trim()` e com no máximo 255 caracteres cada. O validador atual
  não considera todos os espaços Unicode equivalentes; os valores são preservados.
- Em caso de sucesso, resposta `201` com `id`, `name` e `costCenterCode`; a
  persistência gera o identificador. Entrada inválida retorna `400`.
- O baseline não define unicidade ou normalização desses campos. Não introduzir
  regras, formato de erro ou endpoints novos sem confirmação.

### Sequência de implementação proposta

1. **Baseline e contrato:** executar os testes existentes; registrar o contrato
   observado e resultados. Identificar decisões abertas que possam alterar
   validações ou comportamento; manter o restante do sistema funcional.
2. **Domínio:** criar modelo independente de frameworks para departamento e
   apenas invariantes confirmados, sem compartilhar entidade JPA com o domínio.
3. **Aplicação:** criar porta de entrada para cadastro, porta de saída de
   persistência e caso de uso. Isolar o domínio da transação e da tecnologia de
   banco; tratar falhas sem transportar exceções HTTP para o domínio.
4. **Adaptadores:** implementar persistência JPA e mapeamentos entre o modelo e
   a entidade de banco; adaptar o controller para usar o caso de uso e retornar
   DTOs. Preservar chamadas de colaboradores que dependem de departamento.
5. **Schema:** a migration Flyway inicial foi adicionada conforme o ADR 0001.
   A criação em banco vazio foi testada em H2 e PostgreSQL isolados; a transição
   de dados existentes está fora da entrega.
6. **Documentação e revisão:** atualizar contratos e instruções impactados,
   executar a revisão de documentação e registrar evidências no diário. Separar
   o que funciona do que ainda depende de decisão ou infraestrutura.

### Verificações e saída

- **Domínio:** testes sem Spring para invariantes confirmados e limites dos
  campos; não antecipar regras de unicidade ou normalização.
- **Aplicação:** testes com porta substituída para criação, persistência e
  propagação apropriada de falhas, sem depender de um banco real.
- **HTTP e integração:** verificar `201`, identificador e campos retornados;
  ausência, espaços em branco e limites de 255/256 caracteres; `400` sem
  gravação para entrada inválida. Exercitar JPA e garantir que os fluxos
  existentes de colaborador e cargo permaneçam funcionando.
- **Banco e operação:** usar H2 nesta etapa; verificar as migrations aplicáveis
  ao ambiente H2. Executar `mvn verify`,
  iniciar a aplicação localmente, verificar readiness e exercitar o endpoint.
  Registrar testes indisponíveis e seus motivos. A verificação em PostgreSQL
  isolado complementa H2, mas não substitui a validação do Compose completo.
- **Conclusão:** o fluxo só passa para revisão quando código, testes e
  documentação estiverem coerentes, sem alterar decisões pendentes. Não fazer
  merge nem novos commits sem autorização expressa.

Depois, aplicar a mesma sequência ao cadastro de cargo e ao colaborador,
integrando as referências existentes. As decisões de status e eventos estão no
ADR 0002; validar o sistema integrado conforme a seção 10.

### Validação do banco na V1

1. Com o Flyway implementado, executar o perfil
   `prod` com URLs e credenciais de teste para PostgreSQL local isolado, nunca
   dados ou serviços de produção.
2. Verificar a criação de um banco vazio por migrations e a aplicação de
   versões seguintes; conferir constraints, relações e fluxos da aplicação.
   A transição de um banco preexistente está fora da entrega.
3. Confirmar que o perfil `prod` não usa `ddl-auto=update` nem outra criação
   automática de schema. Registrar comandos, resultados e limitações antes de
   considerar a V1 validada.
