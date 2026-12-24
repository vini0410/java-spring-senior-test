# PRD — Serviço de Estrutura Organizacional

**Status:** documento vigente, definido pela pessoa responsável em 2026-12-24.
**Data:** 2026-12-23

O status do documento não transforma itens fora de escopo ou decisões em aberto
em requisitos aprovados. Alterações futuras devem preservar essa distinção.

## 1. Contexto e objetivo

O serviço fornece ao time de Gente & Gestão uma API para administrar colaboradores
e a estrutura organizacional, com histórico auditável e publicação assíncrona de
eventos. Deve permitir integrações futuras sem acoplar as regras de negócio a um
banco de dados, framework ou broker específico.

## 2. Usuários e sistemas envolvidos

- Sistemas internos autorizados que consultam ou atualizam dados organizacionais.
- Processos e consumidores internos que recebem mudanças de colaboradores.
- Operadores responsáveis por executar e observar o serviço.

Autenticação, autorização e identidade do ator ainda precisam ser especificadas
antes de expor a API fora de um ambiente controlado; sua implementação está
fora do escopo desta entrega, que não será executada em produção real.

## 3. Escopo funcional

### Entidades

- **Colaborador:** identificador, nome, e-mail, departamento, cargo, data de
  criação e status.
- **Departamento:** identificador, nome e código do centro de custo.
- **Cargo:** identificador, título e nível.

### Capacidades

1. Criar e listar colaboradores.
2. Pesquisar colaboradores pelo departamento.
3. Inativar logicamente um colaborador, preservando seu registro e histórico.
4. Cadastrar departamentos e cargos.
5. Publicar `EmployeeCreatedEvent` ao criar um colaborador e
   `EmployeeStatusChangedEvent` ao alterar seu status.
6. Processar eventos para produzir logs operacionais e um histórico durável de
   mudanças do colaborador.

### API requerida

| Método | Rota | Resultado esperado |
| --- | --- | --- |
| `GET` | `/employees` | Lista colaboradores ativos |
| `POST` | `/employees` | Cria colaborador |
| `DELETE` | `/employees/{id}` | Inativação lógica idempotente |
| `GET` | `/employees/search?department=RH` | Pesquisa ativos por departamento |
| `POST` | `/departments` | Cria departamento |
| `POST` | `/positions` | Cria cargo |

Os caminhos acima reproduzem o enunciado. Por decisão da pessoa responsável,
a implementação os expõe apenas sob a base `/api/v1`, conforme o
[ADR 0004](adr/0004-versionamento-api.md); a interpretação do enunciado está
sujeita à avaliação da entrega.

## 4. Requisitos de qualidade

- Regras de negócio independentes de Spring e persistência.
- Persistência JPA com PostgreSQL como configuração apropriada para produção;
  H2 pode facilitar execução local.
- Evolução de esquema por migrations versionadas.
- Eventos processados assincronamente, com histórico consultável e tolerância a
  reentrega.
- Testes unitários de domínio e aplicação, integração com banco e verificação de
  publicação/consumo de eventos. Cobertura sugerida: pelo menos 80%.
- Execução local e por Docker Compose, incluindo PostgreSQL.
- Documentação da API, incluindo Swagger/OpenAPI, e instruções de operação.
- Minimização e proteção de dados pessoais em logs, exemplos, documentação e
  contexto fornecido a agentes.

## 5. Critérios de aceite

- Requisições inválidas são rejeitadas com resposta apropriada e não alteram
  dados.
- Referências inexistentes não criam colaboradores órfãos.
- A busca filtra colaboradores pelo departamento com a semântica documentada.
- Criação e alteração de status produzem eventos após a confirmação da mudança.
- O histórico permite identificar o evento sem duplicá-lo em caso de reentrega.
- Migrations criam e atualizam as estruturas necessárias sem depender de
  `ddl-auto=update` em produção.
- O serviço pode ser iniciado conforme as instruções documentadas.

## 6. Fora do escopo desta entrega

- Autenticação, autorização, identidade do ator e alertas operacionais da outbox.
  A aplicação não deve ser exposta fora de ambiente controlado.
- Transição de bancos legados, paginação e novas regras de busca ou de
  unicidade/normalização de e-mail. O comportamento existente permanece descrito
  no README, sem se tornar uma decisão definitiva de produto.
- Política legal de retenção e anonimização e regras de alteração/exclusão de
  departamento e cargo. A retenção por tempo indeterminado na V1 permanece
  conforme o [ADR 0002](adr/0002-ciclo-vida-e-outbox.md).
