# Especificação — Serviço de Estrutura Organizacional

**Status:** rascunho; decisões listadas abaixo ainda não são ADRs.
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
- Usar Flyway ou Liquibase com scripts versionados em
  `src/main/resources/db/migration`; a ferramenta precisa ser escolhida em ADR.
- Desabilitar evolução automática de schema em produção; aplicar migrations
  controladas.
- Fornecer Dockerfile e Docker Compose com PostgreSQL; documentar execução local
  com e sem containers.
- Documentar Swagger/OpenAPI, configuração segura de segredos e observabilidade.

## 6. Verificação

- Testes unitários para invariantes e transições de domínio, sem iniciar Spring.
- Testes de aplicação com portas substituídas por doubles, verificando
  transações e eventos.
- Testes de integração com PostgreSQL via Testcontainers, incluindo migrations,
  constraints e repositórios.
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
6. Qual mecanismo de migration, autenticação/autorização, identidade do ator e
   política de retenção do histórico serão adotados?

## 9. Estado do código observado em 2026-12-23

O baseline tem uma aplicação Spring Boot funcional organizada sob `com.senior`.
As entidades e os repositórios JPA ficam em infraestrutura, o evento em domínio,
o serviço em aplicação e o controller em interfaces; isso ainda não constitui
uma arquitetura hexagonal completa. O serviço usa diretamente repositórios e
entidades JPA, Spring Events e exceções HTTP, e ainda faltam portas e adaptadores.
Os cadastros REST retornam representações, não as entidades JPA.
O colaborador tem apenas o status `ACTIVE`, `DELETE` faz exclusão física, o
listener Spring apenas registra o evento de criação, não há tabela de histórico
nem outbox, e o perfil de produção configura `ddl-auto=update`. Esses pontos são
diferenças entre o baseline e o desenho alvo; não são decisões arquiteturais
finalizadas.
