# Diário de engenharia com agentes

**Período coberto:** início do trabalho remoto até 2026-12-23.
**Estado:** registro em evolução; veja a seção 12 para a primeira skill.
**Privacidade:** os exemplos e registros não devem conter dados reais de
colaboradores, segredos ou informações internas restritas.

## 1. Setup

- Ferramenta: GitHub Copilot CLI. A execução estava em modo Auto; o modelo
  específico não foi identificado no histórico disponível.
- Ferramentas de engenharia observadas: Git, Java 17, Maven 3.10.2, `curl`,
  H2, PostgreSQL JDBC, integração HTTP local e CodeQL.
- A etapa inicial ocorreu em uma sessão remota com acesso à Web; após a
  transferência, o repositório local foi inspecionado antes de continuar.
- No início não havia skills, contexto persistente do projeto nem automações
  específicas. Houve uma consulta exploratória somente de leitura sobre a
  estrutura inicial.
- Política de permissões proposta neste diário: leitura/escrita restrita ao
  repositório e verificações locais; sem acesso a produção, dados reais,
  credenciais, deploy ou operações destrutivas sem autorização. Essa política
  ainda não foi tecnicamente imposta por configuração.

### Linha do tempo

1. Na etapa remota, foi criado o baseline da aplicação e registrado nos commits
   listados abaixo.
2. Após o handoff, a pessoa perguntou quais ações estavam concluídas e se havia
   alguma em andamento. Foram consultados os processos de shell e agentes; não
   havia trabalho em segundo plano ativo.
3. O arquivo de requisitos foi lido. A pessoa definiu que o projeto e seus
   artefatos devem ser tratados como um serviço destinado a produção.
4. O repositório local foi inspecionado antes de continuar. Foram descritos o
   desenho de documentação, arquitetura, auditoria e skills; nenhuma skill foi
   criada nessa etapa.
5. Foram criados os rascunhos do PRD e da spec, o diretório de ADRs e este
   diário. As decisões sem confirmação permanecem identificadas como pendentes.
6. A pedido da pessoa responsável, `project_structure.md` consolida o mapa
   atual/alvo do repositório, regras, limites dos agentes e o processo proposto
   para criação/evolução de skills, servindo também como guia de handoff.

## 2. Divisão do trabalho

| Parte | Skill / agente livre / eu / ambos | Por quê |
|---|---|---|
| Inspeção inicial da estrutura | Agente exploratório, somente leitura | Identificar arquivos, build, endpoints e testes sem editar |
| Bootstrap, entidades, endpoints e eventos | Agente livre, com revisão e decisões humanas | Não havia skills de projeto no início; registrar como baseline |
| Testes, documentação inicial e verificações | Agente livre e revisão humana | Validar comportamento em Maven e por chamadas HTTP |
| Leitura das regras fornecidas e desenho de `/docs` | Agente livre e pessoa responsável | Converter requisitos em PRD/spec e identificar decisões em aberto |
| Criação deste diário | Ambos | Preservar o fluxo observado e separar fatos de propostas |
| Revisão de documentação | Agente seguindo manualmente a skill `revisao-documentacao` | Comparar mudanças Git e contratos; manter revisão humana |

Os commits disponíveis para a etapa inicial são `79c0595` (aplicação e perfis),
`02a59b8` (testes de integração e documentação) e `5b3492d` (consistência de
timestamps). Não há PR ou exportação de sessão preservada no diretório de
evidências neste momento.

## 3. Decisões

| # | Decisão | O que o agente sugeriu | O que foi decidido | Por quê | Referência |
|---|---|---|---|---|---|
| 1 | Stack inicial | Java 17, Spring Boot, Maven, JPA | Criar aplicação Spring Boot com execução local H2 e perfil PostgreSQL | Permitir execução local e persistência configurável | `pom.xml`; `79c0595` |
| 2 | Versão JDBC | Dependência gerenciada inicialmente | Fixar PostgreSQL JDBC em `42.7.12` após alerta para `42.7.11` | Usar versão sem o alerta reportado | `pom.xml`; histórico da sessão |
| 3 | Eventos iniciais | Spring Events com `@Async` | Adotar como baseline, reconhecendo a falta de durabilidade | Requisito assíncrono inicial; outbox ainda não implementada | `EmployeeEventListener.java`; `79c0595` |
| 4 | Persistência do baseline | `ddl-auto=update` no perfil de produção | Mantido apenas no baseline; migrations são requisito do desenho alvo | A configuração atual não satisfaz evolução controlada de schema | `application-prod.properties`; `docs/spec.md` |
| 5 | Limite de timestamps | Persistir e serializar o instante criado | Truncar para microssegundos e testar igualdade após leitura | A precisão serializada pelo banco diferia da resposta de criação | `Employee.java`; `OrganizationIntegrationTest.java`; `5b3492d` |
| 6 | Estrutura alvo | Separar camadas e responsabilidades | Registrar arquitetura hexagonal como proposta, não como implementação existente | O baseline inicial estava em pacote plano; a migração posterior é incremental | `docs/spec.md` |
| 7 | Ciclo de vida | Usar `DELETE` como exclusão física no baseline | Não consolidar esse comportamento como alvo; deixar remoção/inativação em aberto | O requisito de evento de mudança de status exige preservar histórico | `OrganizationService.java`; `docs/spec.md` |

## 4. Intervenções

1. **Bootstrap sem Spring Initializr**
   - O agente tentou consultar `start.spring.io`.
   - A resolução DNS falhou; Maven Central continuou acessível.
   - A geração foi feita com o arquétipo Maven disponível e dependências Spring
     Boot adicionadas no projeto.
   - Para evitar bloqueio semelhante, verificar uma alternativa de bootstrap
     antes de interromper o trabalho.

2. **Alerta de versão do PostgreSQL JDBC**
   - O agente inicialmente consultou a versão gerenciada `42.7.11`.
   - A verificação de dependências reportou um alerta nessa versão.
   - A propriedade foi fixada em `42.7.12`, para a qual a consulta não reportou
     vulnerabilidade.
   - Manter verificações de dependência no processo de atualização da stack.

3. **Precisão de `createdAt`**
   - A primeira resposta HTTP e a leitura posterior do registro serializavam
     precisões diferentes.
   - Uma chamada manual à API revelou a divergência.
   - O instante foi truncado para microssegundos e foi adicionada uma asserção
     de igualdade no teste de integração.
   - Repetir verificações de ida e volta entre API e banco para campos de tempo.

4. **Verificação HTTP interrompida**
   - Uma tentativa de chamar a aplicação iniciada em outra execução terminou
     com reset de conexão.
   - O estado do processo e a porta foram conferidos; a aplicação havia
     iniciado, mas a chamada não foi validada.
   - A aplicação foi iniciada, aguardada e exercitada na mesma execução de
     shell; criação, busca, listagem, exclusão e log assíncrono responderam.
   - Em verificações manuais futuras, aguardar readiness e testar no mesmo
     contexto controlado.

5. **Transferência entre workspaces**
   - O histórico citava um caminho remoto que não deveria ser presumido como
     existente após a transferência.
   - A instrução de handoff e o estado local foram conferidos antes de editar.
   - O trabalho foi continuado no repositório local identificado, sem assumir
     que caminhos do workspace remoto estavam disponíveis.
   - Revalidar diretório, branch e estado do Git após cada handoff.

6. **Enquadramento da documentação**
   - Antes da criação dos artefatos, foi explicitado que a documentação deve
     descrever um serviço destinado a produção.
   - O escopo e as decisões dos novos documentos foram redigidos nesse
     enquadramento, sem reproduzir contexto externo ao produto.
   - Manter documentos e decisões centrados no serviço, requisitos operacionais
     e necessidades dos usuários.

## 5. Evolução das skills

O baseline foi produzido antes da criação de skills. Posteriormente foi criada
`revisao-documentacao`, descrita na seção 12; os demais recortes seguem em
avaliação. Ainda não há versões inicial e final da skill a comparar. Não declarar
eficácia antes de avaliá-la em mudanças reais e verificáveis.

## 6. Prompts e skills da etapa inicial

Ainda não houve prompts de skills. Dois pedidos humanos que orientaram esta
etapa foram:

1. **“Leia o arquivo e vou explicar oq quero”** — levou à leitura dos requisitos
   antes de planejar a documentação.
2. **“OK, primeiro, vamos desenhar toda a estrutura organizacional e de auditoria,
   como a estrutura /docs, o AI_USAGE e as skills”** — levou à proposta de
   diretórios, camadas e catálogo de skills.

Não há um prompt falho registrado nessa etapa. O requisito de registrar um caso
falho e sua reescrita permanece pendente; não inventar um exemplo.

## 7. Verificação

- `mvn -B -q -Dtest=OrganizationIntegrationTest test`: 3 testes, sem falhas.
- `mvn -B -q verify`: concluído com sucesso.
- CodeQL: nenhum alerta reportado.
- Verificação manual HTTP confirmou criação de departamento/cargo/colaborador,
  pesquisa, listagem, exclusão e log do evento assíncrono.
- Um teste de rollback confirmou que o listener transacional não recebe o evento
  quando a transação é revertida.
- O PostgreSQL não estava ativo no ambiente local; não foi afirmada validação
  de conexão real com PostgreSQL.

## 8. O que eu não deleguei, e por quê

As decisões de produto e as semânticas ainda abertas (em especial remoção versus
inativação) permaneceram com a pessoa responsável. A consulta exploratória foi
delegada como leitura somente; não houve delegação de implementação a vários
agentes nem revisão independente do próprio trabalho. A arquitetura alvo,
migrations, outbox, política de acesso e retenção precisam de decisão humana
antes de virarem comportamento.

## 9. Números

- Tempo total: não mensurável pelo histórico transferido.
- Percentual de código escrito por agentes: não estimado; os commits citados
  registram mudanças, mas não fornecem uma medição confiável de autoria por
  ferramenta.
- Tokens/custo em USD: indisponíveis no histórico.
- Sessões exportadas: nenhuma preservada até agora.

## 10. O que eu faria diferente

- Escrever PRD, spec e decisões arquiteturais antes do primeiro código.
- Definir o ciclo de vida do colaborador antes de implementar `DELETE`.
- Adicionar migrations e registrar o plano de entrega assíncrona antes de
  configurar persistência em produção.
- Criar as skills junto com critérios de verificação e testar cada uma em uma
  mudança real.
- Exportar sessões sanitizadas e registrar métricas e prompts desde o início.

## 11. Reorganização incremental — 2026-12-23

- **Pedido:** reorganizar as classes “para o diretório correto onde o projeto
  vai ficar”, preencher a documentação necessária e criar skills quando necessário. A pessoa
  responsável reservou a revisão do PR para si e pediu que não fosse feito merge.
- **Atuação:** dois agentes exploratórios, somente leitura, examinaram a
  arquitetura, a documentação e as verificações; o agente principal realizou a
  mudança e executou as verificações. Não houve delegação de implementação.
- **Mudança:** o código e o teste de integração passaram a `com.senior`.
  Entidades e repositórios JPA ficaram em infraestrutura; o evento, em domínio;
  o serviço, em aplicação; o controller, em interfaces. Os cadastros passaram a
  devolver representações, não entidades JPA. O pacote `rest/v1` não altera URLs.
  Referência: commit `d8257ed`.
- **Limite:** a mudança não implementa portas nem desacopla o serviço de JPA,
  Spring Events ou exceções HTTP. Não altera as políticas de negócio ainda
  pendentes, nem implementa migrations, histórico, outbox ou evento de status.
  Nenhum ADR foi criado: não houve escolha nova de ferramenta ou aprovação de
  uma das decisões arquiteturais pendentes.
- **Skills:** nenhuma skill de projeto foi criada ou usada naquela etapa. A
  reorganização realizada é uma migração pontual e ainda não há um fluxo
  recorrente estabilizado nem cenários de avaliação independentes que justifiquem
  uma skill. Em vez de codificar instruções prematuramente, foram mantidos o
  mapa de responsabilidades e os limites em `project_structure.md` e na spec;
  os recortes propostos serão reavaliados quando houver recorrência e evidência.
  Portanto, não há eficácia ou versão de skill a declarar.
- **Verificação:** `mvn -B -q clean -Dtest=OrganizationIntegrationTest test` e,
  após acrescentar asserções dos contratos de departamento e cargo,
  `mvn -B -q -Dtest=OrganizationIntegrationTest test` passaram. O
  `mvn -B -q clean verify` passou com quatro testes. O jar foi iniciado com H2,
  e chamadas HTTP verificaram cadastros, busca, exclusão e log assíncrono.
  O PostgreSQL real não foi verificado nesta etapa.
- **Limites das evidências:** tempo, custo e tokens desta etapa não foram
  medidos; não há exportação sanitizada de sessão. Os testes e a verificação
  manual não substituem a revisão humana nem provam a arquitetura alvo.

## 12. Plano por domínio e primeira skill — 2026-12-23

- **Pedido humano:** planejar a evolução por domínio, validando dependências,
  execução e testes antes de integrar os fluxos; criar uma skill que identifique
  mudanças Git e confira a coerência da documentação, inclusive contratos HTTP.
- **Proposta:** plano incremental na seção 10 de `docs/spec.md`, começando por
  departamento como sugestão sujeita a revisão. As decisões abertas da spec
  continuam pendentes; não foi feito merge do PR.
- **Skill:** `revisao-documentacao`, primeira versão em
  `.github/skills/revisao-documentacao/SKILL.md`. Ela foi criada para uma
  revisão recorrente guiada pelas mudanças Git; compara fontes e documentação
  sem se apoiar apenas em correspondência textual. Motivos, alternativas,
  limites, verificações e manutenção constam da própria skill e do catálogo em
  `docs/agent-kit/skills-catalog.md`.
- **Avaliação:** cenários reproduzíveis estão em
  `docs/agent-kit/revisao-documentacao-avaliacao.md`. A criação da skill não
  prova que foi invocada nem que detecta todas as divergências. Os comandos Git
  de descoberta foram testados em repositório temporário sintético com mudanças
  staged e unstaged no mesmo arquivo, exclusão, renomeação e arquivo não
  rastreado; passaram nesses casos. Avaliação semântica por uma execução real
  permanece pendente.
- **Revisão posterior:** as instruções foram aplicadas manualmente às mudanças
  locais e à documentação existente; a skill não foi invocada pela ferramenta
  nesta sessão. `copilot skill list --json` identificou-a como habilitada.
  A revisão apontou texto histórico ambíguo, lacunas de contrato no README e
  arquivos ausentes do mapa. `mvn -B -q -Dtest=OrganizationIntegrationTest test`
  passou com quatro testes usando Java 21 e H2; PostgreSQL e Swagger não foram
  verificados. Essa revisão não substitui os cenários de avaliação pendentes.
- **Métricas:** duração, tokens e custo indisponíveis; nenhum dado real de
  colaboradores ou sessão exportada foi usado como exemplo.

## 13. Regras de processo para agentes — 2026-12-23

- A pedido da pessoa responsável, `AGENTS.md` registra a obrigação de seguir os
  requisitos locais, documentar cada alteração e usar a revisão de documentação
  como verificação adicional.
- O arquivo também proíbe commits e merges sem autorização expressa. As alterações
  e o índice existentes foram preservados.
- As regras são instruções, não salvaguardas técnicas: hooks, CI e proteção de
  branch não foram implementados nesta etapa.
