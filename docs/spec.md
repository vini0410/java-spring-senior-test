# Especificação — Serviço de Estrutura Organizacional

**Status:** rascunho; decisões pendentes estão na seção 8 e decisões confirmadas
estão registradas em `docs/adr/`.
**Data:** 2026-12-23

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
    port/in/        # casos de uso expostos às interfaces
    port/out/       # persistência, publicação e consulta de histórico
    employee/       # orquestração dos casos de uso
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

## 2. Modelo e invariantes iniciais

- `Employee` é o agregado que controla sua identidade, dados essenciais e
  transições de status. Não deve permitir mudança de status fora das operações
  de domínio correspondentes.
- `Department` e `Position` são referências organizacionais com identidade
  própria; não devem ser carregados como dependências obrigatórias de domínio
  dentro do agregado de colaborador.
- Value objects candidatos: `EmployeeId`, `EmployeeName`, `Email`,
  `DepartmentId`, `CostCenterCode`, `PositionId` e `PositionLevel`.
- Um colaborador criado inicia em `ACTIVE`.
- A política de unicidade/normalização do e-mail e os limites dos campos devem
  ser definidos na especificação final.

## 3. Casos de uso e interface HTTP

Casos de uso: criar colaborador, listar colaboradores, pesquisar por
departamento, inativar/remover colaborador, criar departamento e criar cargo.
Controllers validam o contrato de transporte e delegam à aplicação; não contêm
regras de negócio.

Respostas, códigos HTTP, paginação, ordenação, formato de erros e semântica da
pesquisa devem ser documentados no contrato OpenAPI. A implementação atual faz
busca por nome exato de departamento, ignorando maiúsculas/minúsculas; confirmar
se essa é a semântica esperada antes de estabilizar o contrato.

Os erros tratados pela aplicação retornam `status`, `error` e `message` em JSON.
As mensagens são genéricas e compartilhadas com os logs de erro, sem expor
detalhes da exceção. O README descreve os status principais. Erros após o
comprometimento da resposta ou fora do controle da aplicação não são garantidos
nesse formato. OpenAPI ainda não está implementado.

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

O mecanismo de mensageria permanece substituível por uma porta de saída. A
escolha entre Spring Events, Kafka ou RabbitMQ, e o comportamento operacional de
retry/alerta, depende de decisão registrada em ADR.

## 5. Persistência e operação

- JPA implementa os adaptadores de persistência.
- PostgreSQL é a opção alvo para uso persistente; H2 pode ser usado para
  desenvolvimento local.
- Durante a evolução dos fluxos, executar os testes de persistência com H2. Ao
  alcançar a V1, executar o perfil `prod` contra PostgreSQL local isolado, com
  dados sintéticos e configuração local, para verificar migrations e fluxos.
  Não conectar essa validação a produção ou a serviços externos.
- Usar Flyway com scripts versionados em `src/main/resources/db/migration`, como
  decidido no [ADR 0001](adr/0001-migrations-flyway.md); implementação pendente.
- Desabilitar evolução automática de schema em produção; aplicar migrations
  controladas. O Hibernate poderá validar o schema, sem modificá-lo. A
  configuração atual com `ddl-auto=update` é provisória e ainda precisa mudar.
- Fornecer Dockerfile e Docker Compose com PostgreSQL; documentar execução local
  com e sem containers.
- Documentar Swagger/OpenAPI, configuração segura de segredos e observabilidade.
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
- Testes de API para validação de entrada, respostas e cenários de erro.
- Automatizar cobertura mínima, regras de dependência entre camadas e análise
  estática no CI.
- Manter uma verificação de skills com mudanças de exemplo e critérios
  verificáveis, além dos testes do produto.

## 7. Privacidade e permissões de agentes

Política proposta: agentes podem ler e alterar arquivos do repositório, executar
builds, testes e verificações locais. Não devem acessar produção, bancos reais,
segredos, serviços internos nem realizar deploy, publicação ou operações
destrutivas sem autorização explícita. Essa política documental não implica que
permissões técnicas já estejam bloqueadas.

Nunca fornecer a modelos dados reais de colaboradores, e-mails pessoais,
credenciais, tokens, chaves, dumps, logs de produção ou informações internas
restritas. Usar valores sintéticos em exemplos e evidências.

## 8. Decisões em aberto

1. `DELETE /employees/{id}`: remoção física ou inativação lógica? Recomendação
   inicial: inativar e preservar o histórico, mas o comportamento precisa de
   confirmação.
2. Quais transições de status são permitidas e haverá endpoint explícito para
   inativação?
3. Qual semântica e paginação são esperadas para a pesquisa por departamento?
4. Qual política de unicidade e normalização de e-mail será adotada?
5. Qual broker, estratégia de retry, retenção e observabilidade serão usados?
6. Quais mecanismos de autenticação/autorização, identidade do ator e política
   de retenção do histórico serão adotados? A ferramenta de migration escolhida
   é Flyway; os detalhes operacionais permanecem pendentes.

## 9. Estado do código observado em 2026-12-23

Os cadastros de departamento e cargo usam modelos e invariantes de domínio,
casos de uso e portas sem dependência de framework, além de adaptadores JPA
transacionais. O controller retorna DTOs, preservando os contratos
`POST /departments` e `POST /positions`; não foram adotadas regras novas de
unicidade ou normalização para esses cadastros. As rotas de colaboradores usam
`OrganizationService`, que depende diretamente de JPA, Spring Events e exceções
HTTP. A arquitetura hexagonal do sistema ainda está incompleta. Os cadastros
REST retornam representações, não as entidades JPA.
O colaborador tem apenas o status `ACTIVE`, `DELETE` faz exclusão física, o
listener Spring apenas registra o evento de criação, não há tabela de histórico
nem outbox, e o perfil de produção configura `ddl-auto=update`. Esses pontos são
diferenças entre o baseline e o desenho alvo; não são decisões arquiteturais
finalizadas.

## 10. Plano proposto de desenvolvimento incremental

Este plano é uma proposta para revisão, não aprova decisões de produto nem
altera o comportamento do baseline. Cada etapa entrega um fluxo vertical:
contrato, domínio, aplicação, persistência, interface, documentação e testes
necessários para executar e verificar o comportamento de ponta a ponta. Uma
etapa não depende de concluir todas as camadas de todos os domínios antes de
produzir um fluxo executável.

1. **Preparação:** confirmar escopo e decisões que bloqueiam o primeiro fluxo,
   registrar apenas decisões aprovadas em ADR e estabelecer o baseline dos testes
   e da inicialização. Planejar as migrations Flyway antes de substituir a
   criação automática do schema.
2. **Primeiro fluxo — proposta: cadastro de departamento:** modelar apenas os
   invariantes confirmados, criar caso de uso e portas, persistência e adaptação
   HTTP de `POST /departments`, sem mudar seu contrato inadvertidamente. Exercer
   o fluxo completo antes de iniciar outro domínio. O cadastro de departamento
   foi implementado nesse recorte e aguarda revisão humana.
3. **Cargo:** o ciclo de `POST /positions` foi implementado sem adicionar regras
   de negócio ainda não confirmadas e aguarda revisão humana.
4. **Colaborador:** integrar as referências a departamento e cargo; evoluir
   criação, listagem e busca. Confirmar política de e-mail e pesquisa antes de
   alterar suas semânticas. Definir o ciclo de vida antes de mudar `DELETE` ou
   criar transições de status.
5. **Eventos e auditoria:** após decisões sobre entrega, persistência, retenção e
   broker, implementar a solução aprovada, incluindo criação e mudança de status,
   consumo, histórico, reentrega e idempotência. A outbox é candidata, não uma
   decisão tomada; Spring Events atual não oferece entrega durável.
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

As decisões abertas da seção 8 devem ser resolvidas antes das partes que dependem
delas, não por suposições do agente. Cobertura sugerida, segurança operacional,
política de versionamento da API e infraestrutura de testes precisam ser avaliadas
antes de serem tratadas como garantias.

## 11. Primeiro fluxo proposto: cadastrar departamento

**Objetivo:** percorrer um fluxo vertical executável de `POST /departments`,
da validação HTTP ao armazenamento e resposta, antes de aplicar o mesmo processo
aos demais contextos. O recorte foi implementado e aguarda revisão humana; o
plano não aprova decisões em aberto nem implementa migrations.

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
5. **Schema:** implementar migrations Flyway futuramente conforme o ADR 0001.
   Planejar tanto o banco novo quanto a transição de dados existentes antes de substituir
   `ddl-auto=update`. Testes locais com H2 podem avançar independentemente, mas
   não comprovam a migração de PostgreSQL.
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
- **Banco e operação:** usar H2 nesta etapa; depois de implementado Flyway,
  verificar as migrations aplicáveis ao ambiente H2. Executar `mvn verify`,
  iniciar a aplicação localmente, verificar readiness e exercitar o endpoint.
  Registrar testes indisponíveis e seus motivos. A validação PostgreSQL fica
  para a V1 e não é comprovada pelo H2.
- **Conclusão:** o fluxo só passa para revisão quando código, testes e
  documentação estiverem coerentes, sem alterar decisões pendentes. Não fazer
  merge nem novos commits sem autorização expressa.

Depois, aplicar a mesma sequência ao cadastro de cargo e ao colaborador,
integrando as referências existentes. Evoluir status, eventos e auditoria somente
após as decisões listadas na seção 8; por fim, validar o sistema integrado e os
requisitos operacionais descritos na seção 10.

### Validação do banco na V1

1. Com o Flyway implementado, executar o perfil
   `prod` com URLs e credenciais de teste para PostgreSQL local isolado, nunca
   dados ou serviços de produção.
2. Verificar a criação de um banco vazio por migrations e a aplicação de
   versões seguintes; conferir constraints, relações e fluxos da aplicação.
   Planejar e testar separadamente a transição de um banco preexistente.
3. Confirmar que o perfil `prod` não usa `ddl-auto=update` nem outra criação
   automática de schema. Registrar comandos, resultados e limitações antes de
   considerar a V1 validada.
