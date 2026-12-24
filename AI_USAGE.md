# Diário de engenharia com agentes

**Período coberto:** início do trabalho remoto até 2026-12-24.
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
| Mapeamento de endpoints e roteiros | Agente, com `testes-endpoints`; revisão humana pendente | Relacionar regras, testes e arquivos HTTP; veja as seções 16–19 e 30 |

Os commits disponíveis para a etapa inicial são `79c0595` (aplicação e perfis),
`02a59b8` (testes de integração e documentação) e `5b3492d` (consistência de
timestamps). Não havia PR ou exportação de sessão preservada no diretório de
evidências naquela etapa; para registros posteriores, veja a seção 44.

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

O baseline foi produzido antes da criação de skills. `revisao-documentacao` foi
criada para confrontar mudanças e documentos; a revisão inicial foi manual
(seção 12). Não foi identificada uma falha comprovada da primeira versão seguida
de ajuste.

`testes-endpoints` surgiu para mapear e testar rotas (seção 16). Sua primeira
versão não previa manter `.http`; após o pedido humano, as instruções foram
ampliadas com roteiros e referências às respostas (seções 17–19). A mudança
ocorreu antes de `bc0af99`, que já contém a versão ampliada. A seção 44 aponta
os eventos históricos e distingue lacuna de escopo de falha de execução.
Os dois recortes e seus limites de avaliação estão no
[catálogo](docs/agent-kit/skills-catalog.md).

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
- Sessões exportadas na etapa inicial: nenhuma preservada; veja a seção 44
  para o extrato posterior.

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

## 14. Planejamento do primeiro fluxo — 2026-12-23

- A pessoa responsável autorizou o commit da documentação existente; o commit
  `6397bab` contém os documentos e a skill, sem incluir o arquivo de requisitos
  local. Nenhum merge foi feito.
- Foi detalhado em `docs/spec.md` um plano proposto para cadastro de departamento,
  incluindo contrato do baseline, etapas, testes, dependências e limites. Naquela
  etapa a escolha de migrations e as demais decisões estavam pendentes.
- O plano é uma alteração documental posterior ao commit. Nenhuma implementação
  de fluxo foi iniciada nem foram executados novos testes de aplicação nesta etapa.

## 15. Estratégia de banco e migrations — 2026-12-23

- A pessoa responsável definiu testes com H2 durante o desenvolvimento e, na V1,
  validação do perfil `prod` contra um PostgreSQL local, sem uso de produção
  real. O objetivo é ter migrations controladas em vez de `ddl-auto=update`
  em produção.
- O plano em `docs/spec.md` foi ajustado. A ferramenta de migrations estava em
  aberto naquela etapa; nenhuma configuração de banco foi alterada e a
  configuração atual de `prod` ainda usa `ddl-auto=update`.

## 16. Flyway e testes de endpoints — 2026-12-23

- A pessoa responsável escolheu Flyway para migrations futuras; a decisão e
  alternativas estão no `docs/adr/0001-migrations-flyway.md`. Dependências,
  scripts e alterações de configuração não foram implementados nesta etapa.
- Foi criada a skill `testes-endpoints` para mapear rotas, rastrear regras,
  verificar cenários e comparar comportamento anterior e novo em mudanças.
  Seus limites, alternativas e relação com a revisão documental constam do
  `SKILL.md` e do catálogo; cenários estão em
  `docs/agent-kit/testes-endpoints-avaliacao.md`.
- O baseline foi mapeado manualmente e executado com perfil `local`, datasource
  H2 em memória isolado e `mvn verify`: quatro testes passaram. Os seis endpoints
  têm cenários exercitados; isso não comprova todos os limites nem regras ainda
  não implementadas. A comparação de regra alterada e a invocação formal da
  skill ainda não foram avaliadas. PostgreSQL e migrations não foram testados.
- Uma verificação inicial de formato exigiu newline final de todos os documentos
  e falhou no README; foi confirmado que a ausência já existia no commit anterior.
  A verificação foi ajustada para não impor essa condição preexistente.

## 17. Requisições manuais de colaboradores — 2026-12-23

- Foi criado `employee.http` com os quatro endpoints existentes de colaboradores,
  cenários de erro e cadastros prévios de departamento e cargo. O README e o
  mapa do projeto foram atualizados. Naquela etapa, o arquivo orientava copiar
  os IDs retornados e alertava sobre a exclusão física em ambiente local isolado.
- Os dez blocos do arquivo foram executados por um script temporário contra o
  jar existente, em instância própria com porta aleatória e H2 em memória
  isolado. Os status esperados foram confirmados, assim como o status `ACTIVE`
  e a presença do colaborador na listagem e na busca. A instância foi encerrada.
- O script interpretou as requisições e substituiu os IDs; não foi testado um
  cliente `.http` específico. Não houve novo commit nem teste de PostgreSQL.

## 18. Referências às respostas no arquivo HTTP — 2026-12-23

- A pedido da pessoa responsável, os IDs em `employee.http` passaram a usar
  referências diretas às respostas dos cadastros nomeados, na sintaxe do REST
  Client do VS Code. O README foi atualizado para explicar a ordem de execução
  e o cuidado ao excluir dados. A documentação da extensão foi consultada para
  conferir a sintaxe; a extensão em si não foi executada nesta etapa.
- Um script temporário interpretou as referências e executou os dez blocos
  contra uma instância própria com H2 isolado; os status esperados passaram.
  A instância foi encerrada após a verificação.

## 19. Roteiros manuais na skill de endpoints — 2026-12-23

- A pedido da pessoa responsável, a skill `testes-endpoints` passou a orientar a
  criação e atualização dos arquivos `.http` do escopo, com pré-requisitos,
  referências às respostas, efeitos e resultados esperados. O catálogo e os
  cenários de avaliação foram atualizados.
- A manutenção é feita junto à verificação de endpoints porque executar a suíte
  isoladamente não atualiza roteiros manuais. A revisão documental continua
  separada, e os roteiros não substituem testes automatizados.
- Os novos cenários de avaliação da skill não foram executados nesta etapa; a
  alteração das instruções não comprova sua eficácia nem execução na extensão.
  `copilot skill list --json` identificou a skill atualizada como habilitada.

## 20. Revisão documental antes do commit — 2026-12-23

- A ferramenta de invocação não encontrou `revisao-documentacao` nesta sessão;
  seu procedimento foi aplicado manualmente às alterações locais. Foram
  confrontados contratos, configuração, testes, roteiros manuais e documentação.
- Foram esclarecidos o status dos ADRs na spec e o fato de o perfil `prod`
  atual não estar pronto para produção real. A revisão não comprova os cenários
  de avaliação das skills, migrations ou execução no REST Client.
- O relatório existente do Maven registra quatro testes aprovados em H2; não
  houve nova execução da suíte nesta etapa documental. Os links locais dos
  documentos revisados e `git diff --check` passaram.

## 21. Primeiro fluxo: cadastro de departamento — 2026-12-23

- A pedido da pessoa responsável, o primeiro fluxo do plano foi implementado:
  domínio e invariantes sem framework, porta de entrada, caso de uso, porta de
  persistência e adaptador JPA transacional. `POST /departments` mantém o DTO
  e as validações HTTP; os demais fluxos continuam no serviço existente.
- Foram adicionados testes de domínio, aplicação e integração, além de
  `department.http`. README, spec e mapa foram atualizados. Não foram
  implementadas migrations, unicidade ou normalização de departamento.
- O baseline anterior passou com quatro testes em H2 usando Java 27. Após as mudanças,
  `mvn verify` passou com 17 testes usando Java 21 e H2 em memória isolado,
  configurado explicitamente com perfil `local` e `create-drop`. Java 17 em
  execução não foi verificado. `jdeps` mostrou que as classes compiladas de
  domínio e aplicação do fluxo dependem apenas do domínio e da biblioteca Java.
- O endpoint anterior e o atual foram executados em instâncias próprias com H2
  isolado e comparados em dez cenários: sucesso, duplicação, espaços Unicode,
  limites, campos ausentes e em branco. Os resultados coincidiram nesses casos.
  Um script temporário também executou os quatro blocos de `department.http`
  e os dez de `employee.http`; todos os status esperados passaram. A substituição
  de referências foi simulada e a extensão REST Client não foi executada.
- Na primeira versão, o domínio usava `isBlank()`, mas o validador HTTP existente
  usa `trim()`, com comportamento diferente para alguns espaços Unicode. O
  domínio foi alinhado ao baseline e recebeu testes de regressão. O primeiro
  exemplo manual de 256 caracteres tinha apenas 248; foi corrigido e revalidado.
- As ferramentas de invocação não encontraram `testes-endpoints` nem
  `revisao-documentacao` nesta sessão. Seus procedimentos foram aplicados
  manualmente; isso não comprova a invocação formal nem os cenários de avaliação
  das skills. Swagger, PostgreSQL e migrations continuam não verificados.

## 22. Logs estruturados de chamadas — 2026-12-23

- A pessoa responsável solicitou eventos JSON separados de entrada e saída para
  controllers e casos de uso, com mascaramento de campos sensíveis conhecidos.
  Também escolheu registrar somente mensagens de erro explicitamente seguras.
- Foram adicionados Spring AOP, aspecto para controllers e serviços/casos de uso,
  filtro de respostas HTTP com erro e configuração Logback. A implementação
  mascara campos conhecidos em objetos aninhados, não registra headers de
  `ResponseEntity` e oculta mensagens desconhecidas. README, spec e mapa
  descrevem os limites de cobertura e privacidade.
- Uma execução HTTP isolada revelou que o Spring registrava um valor inválido
  fora do novo logger. As mensagens e stack traces dos loggers
  `DefaultHandlerExceptionResolver` e `SqlExceptionHelper` foram ocultados,
  preservando categoria e nível. Outras fontes de log e campos desconhecidos
  ainda podem expor dados; a proteção não é uma garantia global.
- `mvn verify` passou com 25 testes em Java 21 e H2 isolado. Uma instância própria
  confirmou eventos JSON e status 400, 404 e 409, sem os valores sintéticos
  sensíveis nos logs observados. A instância foi encerrada. A revisão documental
  foi aplicada manualmente; a invocação formal da skill segue indisponível nesta
  sessão. Java 17 e PostgreSQL não foram verificados.

## 23. Organização da aplicação e erros padronizados — 2026-12-23

- A pessoa responsável escolheu separar interfaces e implementações por domínio
  na camada de aplicação, mantendo o adaptador JPA em infraestrutura. As portas
  de departamento foram movidas para `interfaces/` e os serviços para `impl/`.
- A pessoa responsável também autorizou padronizar o corpo HTTP de erro. Os
  handlers retornam `status`, `error` e `message`; o logger usa as mesmas
  mensagens genéricas, sem registrar a mensagem original da exceção. O fallback
  cobre o caminho de erro do servidor. Erros fora do controle da aplicação ou
  após a resposta ser comprometida podem não seguir esse contrato.
- Foram atualizados README, spec, mapa e roteiros manuais; `errors.http` cobre
  erros comuns e acessa o fallback diretamente para observar `500`. O teste de
  exceção inesperada usa uma falha simulada, sem criar endpoint de falha.
- A primeira execução encontrou um teste inserido dentro de outro método e
  falhou na compilação; a posição foi corrigida. `mvn verify` passou com 31
  testes em Java 21 e H2, em cópia temporária da árvore para preservar o build
  existente. Uma instância própria validou 19 requisições dos três arquivos
  `.http`, os corpos e logs de 400, 404, 405, 406, 409, 415 e 500. A
  substituição de variáveis foi simulada; a extensão REST Client não foi testada.
- A revisão de documentação e os procedimentos de endpoints foram aplicados
  manualmente; a invocação formal das skills continua indisponível nesta sessão.
  Logs manuais, outros loggers e campos sensíveis não reconhecidos ainda exigem
  revisão. PostgreSQL e execução em Java 17 não foram verificados.

## 24. Fluxo de cargo e decisões de colaboradores — 2026-12-23

- O cadastro de cargo passou a usar modelo e validação de domínio, caso de uso
  e porta independentes de framework e adaptador JPA. O contrato HTTP e o
  comportamento anterior de validação, valores e duplicidade foram preservados.
- A pessoa responsável aprovou inativação lógica idempotente, consultas somente
  de ativos e outbox local com processamento assíncrono. Também definiu até
  três tentativas com intervalo de 30 segundos, recuperação manual no banco e
  retenção por tempo indeterminado. Essas decisões foram registradas no
  ADR 0002, mas ainda não estão implementadas.
- A primeira execução falhou na compilação porque o teste isolado do controller
  não fornecia a nova dependência; o teste foi atualizado. `mvn verify` passou
  depois com 41 testes em Java 21 e H2 isolado, em cópia temporária.
- Uma instância própria, com porta aleatória e H2 isolado, confirmou os quatro
  cenários de `position.http` via HTTP; o REST Client do VS Code não foi
  executado. Foram aplicados manualmente os procedimentos das skills de
  endpoints e revisão documental; a invocação formal não foi realizada.
  PostgreSQL, Java 17 e OpenAPI não foram verificados.

## 25. Inativação, outbox e histórico — 2026-12-23

- As decisões do ADR 0002 foram aplicadas: inativação idempotente, consultas
  apenas de ativos e gravação transacional dos eventos de criação e alteração
  de status. O e-mail continua único mesmo após a inativação.
- A outbox local reserva eventos com lock e token, processa o histórico e a
  conclusão na mesma transação e deduplica pelo ID do evento. Foram adotadas
  três tentativas, intervalo de 30 segundos, estado `FAILED` e recuperação
  manual documentada; eventos e histórico não têm limpeza automática.
- A primeira execução da suíte encontrou falha em um teste de expiração de
  reserva, causado pela precisão temporal do H2 na preparação do teste. O teste
  foi corrigido e `mvn verify` passou com 50 testes em Java 21 e H2 isolado.
  Uma execução posterior dos sete testes da outbox confirmou também o comando
  documentado de recuperação manual em H2.
- Uma instância própria, com porta aleatória e H2 em memória, confirmou criação,
  busca, inativação repetida, filtros, conflito de e-mail, `404` e processamento
  assíncrono de dois eventos. As referências de `employee.http` foram simuladas
  por script; a extensão REST Client não foi executada. A comparação documental
  e os procedimentos de endpoints foram aplicados manualmente; a invocação
  formal das skills não foi realizada.
- PostgreSQL, migrations, recuperação em PostgreSQL, Java 17 e OpenAPI não
  foram verificados. O serviço de colaboradores ainda depende de infraestrutura,
  e não há endpoint de consulta de histórico nem alertas automáticos. O H2 em
  memória não preserva os eventos após o encerramento.

## 26. Separação de colaboradores e schema em produção — 2026-12-23

- O serviço legado foi dividido em modelo de domínio, casos de uso de criação,
  consulta e inativação e portas de persistência e unidade de trabalho. O adaptador
  JPA mantém lock na inativação e grava colaborador e outbox na mesma transação.
  As validações HTTP, os DTOs, os status de erro e a política de eventos foram
  preservados; o formato de e-mail continua validado na interface HTTP.
- O perfil `prod` passou de `ddl-auto=update` para `validate`; o perfil local
  mantém `create-drop`. Flyway e scripts continuam pendentes, portanto um banco
  vazio no perfil de produção não inicia até existir schema compatível.
- A primeira execução encontrou duas asserções de teste que não consideravam a
  tradução de exceções do adaptador `@Repository`; foram corrigidas para conferir
  a causa. `mvn verify` passou com 59 testes em Java 21 e H2 isolado, incluindo
  rollback por falha da outbox e inativações simultâneas.
- Em instância própria, foram confirmados os contratos HTTP de criação, busca,
  inativação, erros e processamento de eventos. O perfil `prod` foi testado
  contra H2 vazio isolado e recusou a inicialização por ausência de schema;
  com schema preexistente e dados sintéticos em H2 de arquivo isolado, iniciou,
  preservou os dados e não emitiu DDL observável.
  PostgreSQL, Java 17 e execução dos roteiros na extensão REST Client não foram
  verificados. Os procedimentos de revisão documental e endpoints foram
  aplicados manualmente; a invocação formal das skills não foi realizada.

### Prompts e correção de roteiro registrados

Dois pedidos literais e as verificações disponíveis estão em
[`docs/ai-sessions/2026-12-23-endpoints.md`](docs/ai-sessions/2026-12-23-endpoints.md):
criação de `employee.http` e substituição dos IDs por referências às respostas.
Os dois produziram alterações e passaram pela simulação registrada nas seções
17 e 18; a extensão REST Client não foi executada. A segunda instrução corrigiu
o fluxo, mas não há evidência suficiente para chamá-la de reescrita integral de
um prompt falho. Esse requisito do diário continua pendente.

## 27. Organização da persistência JPA — 2026-12-23

- As entidades, interfaces de repositório Spring Data e adaptadores das portas
  da aplicação foram separados em `persistence/jpa/entities`, `repositories` e
  `stores`. Os imports foram ajustados; o construtor e a operação de atualização
  da entidade JPA de colaborador passaram a ser públicos para o adaptador em
  outro pacote. Não houve alteração intencional de rotas ou regras.
- `mvn verify` passou com 59 testes em Java 21 e H2 isolado. Em cópias
  temporárias, um build incremental a partir dos artefatos anteriores não
  conservou as classes principais nos pacotes antigos; o schema anterior e
  dados sintéticos foram validados com o perfil `prod` em H2 de arquivo isolado,
  incluindo consultas e inativação repetida.
- README, spec e mapa da estrutura foram atualizados. O procedimento da skill
  de revisão documental foi aplicado manualmente; sua invocação formal não foi
  realizada. PostgreSQL, migrations e Java 17 não foram verificados.

## 28. Dockerfile e modos Compose — 2026-12-23

- Foram adicionados um Dockerfile multi-stage com build Java 17 e runtime JRE
  não-root, um `.dockerignore` e dois arquivos Compose: `compose.db.yaml` para
  PostgreSQL isolado e `compose.yaml` para banco e aplicação no perfil `prod`.
- Os arquivos Compose definem volume persistente, porta configurável e
  verificação de saúde do PostgreSQL antes de iniciar a aplicação. As
  credenciais padrão são exclusivamente locais e substituíveis por variáveis de
  ambiente ou `.env` local, ignorado pelo Git.
- Por escolha da pessoa responsável, esta etapa não inclui Flyway. Como
  `ddl-auto=validate` não cria schema, ambos os modos dependem de schema
  provisionado previamente; o Compose completo não inicia com banco vazio.
- `docker --version` e `docker compose version` responderam, mas o daemon não
  estava acessível (`permission denied` no socket Docker). `docker compose -f
  compose.db.yaml config -q`, `docker compose config -q` e `mvn -B verify`
  passaram; a suíte executou 59 testes sem falhas. Build de imagem e execução
  dos containers não foram verificados. O Maven foi executado com Java 21;
  a imagem está configurada para Java 17.

## 29. Migration inicial com Flyway — 2026-12-23

- Adicionadas as dependências Flyway e a migration V1 para departamento, cargo,
  colaboradores, outbox e histórico, incluindo chaves e restrições dos modelos.
  Em `prod`, Flyway migra um schema vazio antes de Hibernate validar o schema;
  o perfil `local` continua com H2 `create-drop` e Flyway desativado.
- Não há baseline automático nem plano aprovado para bancos preexistentes.
  Um teste confirmou a recusa de schema não vazio sem histórico em H2 isolado;
  não foi executada nenhuma operação no banco iniciado pela pessoa responsável.
- `mvn -B verify` passou com 62 testes em Java 21. As primeiras execuções dos
  novos testes falharam por consulta ao nome de tabela Flyway sensível a caixa
  no H2 e depois por dependência da ordem dos testes; foram corrigidas para usar
  a API Flyway e identificar o registro inserido pelo próprio teste.
- Em PostgreSQL 17 temporário e isolado via Podman, Flyway criou o schema vazio,
  uma segunda inicialização não reaplicou a migration e 19 testes existentes de
  API, concorrência e outbox passaram com o perfil `prod` e Java 21. O container
  temporário foi encerrado; Docker Compose, Java 17, transição de dados existentes
  e operação de produção não foram validados nesta etapa.
- A skill `revisao-documentacao` foi invocada e aplicada às alterações locais
  de Docker e migrations, comparando configuração, schema e documentos. Foram
  corrigidas referências desatualizadas; OpenAPI continua indisponível e a
  revisão não substitui testes ou aprovação humana.

## 30. Swagger/OpenAPI — 2026-12-23

- Adicionado springdoc para Spring Boot 3.5, com documentação das seis rotas
  de negócio, schemas e respostas principais. A interface Swagger e os
  documentos JSON/YAML estão disponíveis sem autenticação; não se deve expor a
  aplicação fora de ambiente controlado.
- As skills `testes-endpoints` e `revisao-documentacao` foram invocadas. O
  roteiro `openapi.http` consulta os três endpoints de documentação sem escrita.
  Dois testes de integração com MockMvc e H2 isolado passaram. Os três URLs
  também retornaram `200` por HTTP em servidor próprio e H2 isolado, com os
  mesmos cabeçalhos do roteiro; a extensão REST Client não foi executada.
- Na primeira verificação dos schemas de sucesso, a mídia gerada não era
  `application/json`; foram declarados explicitamente os schemas JSON nas
  respostas e o teste passou. As skills não substituem revisão humana.

## 31. Saúde com Actuator — 2026-12-23

- Adicionado Spring Boot Actuator, expondo somente `/actuator/health` e sem
  detalhes dos componentes. Como não há autenticação, esse endpoint requer
  proteção antes de exposição fora de ambiente controlado. `actuator.http`
  fornece uma consulta manual sem escrita.
- Dois testes com MockMvc verificaram saúde e ausência de exposição de `env`.
  A consulta HTTP em instância própria e H2 isolado retornou `200` e `UP` com
  o cabeçalho do roteiro; a extensão REST Client não foi executada.

## 32. Testcontainers, cobertura e CI — 2026-12-23

- Adicionados testes de migration e fluxo de colaborador/outbox em PostgreSQL
  descartável via Testcontainers. Sem runtime Docker compatível, os dois testes
  são marcados como ignorados; o workflow exige que eles executem.
- JaCoCo gera relatórios em `target/site/jacoco/` durante `mvn verify`. O CI
  proposto usa Java 17, executa a suíte, confere os testes PostgreSQL e publica
  o relatório; sua execução no GitHub ainda não foi verificada.
- O runtime Podman foi disponibilizado por socket temporário separado. Os dois
  testes Testcontainers passaram com PostgreSQL isolado; em uma verificação
  sem runtime, ambos foram ignorados como esperado. Nenhum banco iniciado pela
  pessoa responsável foi utilizado.
- `mvn verify` com Java 21 passou com 68 testes, incluindo os dois PostgreSQL,
  sem ignorados. O relatório JaCoCo registrou 95,68% de linhas e 79,33% de
  branches; não há limiar automático configurado. O YAML do workflow foi
  analisado, mas `actionlint`, execução no GitHub e Java 17 não foram verificados.
- Há um trecho sanitizado de sessão em `docs/ai-sessions/`; ele não é uma
  exportação integral. A correção de roteiro registrada não comprova um prompt
  falho reescrito, requisito que permanece pendente.

## 33. Value objects de colaborador — 2026-12-23

- A pessoa responsável decidiu manter a outbox local aprovada no ADR 0002 e
  começar value objects pelo colaborador, sem acrescentar regras de negócio.
- `EmployeeName`, `Email`, `DepartmentId` e `PositionId` passaram a compor o
  modelo de colaborador. Mantêm as validações anteriores, incluindo texto sem
  normalização e IDs positivos; a validação de formato de e-mail segue no HTTP.
  A persistência e os DTOs convertem os valores nas fronteiras.
- `mvn verify` com Java 21, H2 isolado e PostgreSQL descartável via
  Testcontainers passou com 70 testes, sem ignorados. O relatório final JaCoCo
  registrou 95,81% de linhas e 80,31% de branches; o CI no GitHub e Java 17
  continuam não verificados.

## 34. Escopo da entrega — 2026-12-24

- A pessoa responsável esclareceu que a aplicação não será executada em
  produção real e dispensou, para a entrega, autenticação/autorização, alertas,
  migração de dados legados e definições adicionais de paginação, busca ou
  política de e-mail. As regras já implementadas não foram alteradas.
- PRD, spec, ADRs, README e mapa foram ajustados para distinguir os itens fora
  do escopo dos pontos de validação. Os avisos sobre ausência de autenticação,
  dados reais e bancos existentes continuam aplicáveis.
- Permanecem a validação do Compose com aplicação e banco e do CI, evidências
  sanitizadas e o prompt falho reescrito, além da incerteza sobre aceitação da
  outbox local frente às tecnologias citadas no enunciado. A skill
  `revisao-documentacao` foi invocada para conferir a coerência da atualização;
  o arquivo original de requisitos não estava disponível para nova consulta.
- Um subagente de busca localizou o consumo dos eventos: o processador chama
  diretamente o consumidor local, grava logs e não implementa publicação externa.
  Cenários reproduzíveis de avaliação das skills e um diagrama de arquitetura
  permanecem como diferenciais não comprovados ou não encontrados.
- A revisão considerou mudanças rastreadas não staged e arquivos não rastreados;
  não havia alterações staged nem conflitos. `git diff --check` passou; testes
  da aplicação não foram repetidos para esta atualização documental. A consulta
  de visibilidade do repositório com `gh` falhou por falta de autenticação.

## 35. Escopo da entrega e continuidade das pendências — 2026-12-24

- A pessoa responsável esclareceu que o escopo da entrega foi definido e os PRs
  organizados. Os pontos reunidos na seção 8 de `docs/spec.md` são a sequência
  de continuidade do trabalho, não uma pausa das pendências; devem ser tratados
  após a organização dos PRs, distinguindo requisitos, validações e diferenciais.
- A skill `revisao-documentacao` foi invocada para verificar o registro contra
  o README, a spec, o PRD, os ADRs e o histórico de verificações existente.
  Nenhum resultado de teste novo foi presumido.
- A skill `pr-stack` foi consultada para planejar a possível separação em PRs
  dependentes. A inspeção local encontrou alterações não commitadas e uma branch
  publicada; não foram alterados histórico, índice, branches ou PRs. O acesso ao
  GitHub via `gh` não estava autenticado, portanto o estado remoto não foi
  confirmado naquela sessão; a organização dos PRs foi esclarecida depois pela
  pessoa responsável.

## 36. Verificação antes dos commits — 2026-12-24

- A pedido da pessoa responsável, as alterações locais serão agrupadas em
  commits por assunto. A skill `revisao-documentacao` foi invocada para apoiar
  a conferência; a revisão não substitui aprovação humana.
- `mvn -B --no-transfer-progress -Dspring.profiles.active=local
  '-Dspring.datasource.url=jdbc:h2:mem:commit_validation;DB_CLOSE_DELAY=-1'
  -Dspring.datasource.username=sa -Dspring.datasource.password= verify` passou
  com Java 21: 70 testes, sendo dois de PostgreSQL ignorados por ausência de
  runtime Docker compatível nesta execução. O CI no GitHub não foi executado.

## 37. Reorganização das branches e PRs — 2026-12-24

- A pessoa responsável preservou o histórico em `history/commits`, aprovou o
  corte em `bc0af99` e autorizou o reset local, um stash temporário e a
  atualização da branch remota do PR 1 com `--force-with-lease`. A árvore
  original reconstruída foi comparada com a branch de histórico e o stash,
  sem diferenças antes deste registro.
- As etapas de cadastros, colaboradores/outbox e infraestrutura foram
  reconstruídas a partir dos commits originais; seus estados intermediários,
  ajustes e mensagens foram preservados. Os PRs 2 e 3 foram abertos em
  rascunho, com bases dependentes. Nenhum merge foi realizado.
- As skills `pr-stack` e `revisao-documentacao` foram invocadas para orientar a
  separação e a conferência documental. Não substituem a revisão humana.
- Em checkouts isolados, `mvn verify` com Java 21 e H2 em memória passou nas
  etapas de cadastros (41 testes) e colaboradores (59 testes). Na etapa final
  foram executados 70 testes, com dois de PostgreSQL ignorados por ausência de
  runtime Docker compatível. Nenhum banco iniciado pela pessoa responsável foi
  utilizado; CI no GitHub e Compose completo permanecem sem validação nesta
  sessão.

## 38. Checkout do CI e formato Git — 2026-12-24

- As execuções de push e PR falharam no `actions/checkout@v4`, antes dos testes.
  O runner inicializou um repositório SHA-1, enquanto este repositório usa
  objetos SHA-256; o fetch por nome também informou incompatibilidade entre
  os formatos.
- Em repositórios temporários isolados, o fetch dos mesmos commits falhou com
  SHA-1 e passou com SHA-256. `GIT_DEFAULT_HASH=sha256` também inicializou um
  repositório SHA-256 e permitiu buscar e fazer checkout dos commits de push e
  do merge do PR. A simulação usou Git local, não executou a action do GitHub.
- O workflow foi ajustado para definir essa variável apenas no checkout. A
  sintaxe YAML e o valor da variável foram conferidos com parser temporário;
  `actionlint` não estava disponível. A skill `revisao-documentacao` foi
  invocada; a execução ajustada do workflow no GitHub e seus testes ainda
  precisam ser validados.

## 39. Validação do Compose e do CI — 2026-12-24

- A pessoa responsável informou o merge e a atualização da `main`; foi criada
  a branch `feature/validacao-compose`. A
  [execução do CI no PR 4](https://github.com/vini0410/java-spring-senior-test/actions/runs/51585002560)
  passou, incluindo Java 17, `mvn verify`, conferência dos testes PostgreSQL e
  publicação do relatório JaCoCo. O repositório foi consultado e estava público.
- O socket Docker padrão recusou acesso. Uma API Podman rootless temporária
  respondeu ao cliente Docker; os dois arquivos Compose passaram em `config -q`.
  Com `compose.yaml`, projeto próprio, portas aleatórias em loopback e banco
  descartável, `docker compose up -d --build` construiu a imagem e iniciou o
  PostgreSQL 17 e a aplicação. O build registrou 70 testes, sem falhas, dos
  quais dois testes PostgreSQL foram ignorados: estes foram executados no CI
  acima, não nesse build. O daemon Docker padrão não foi validado.
- A aplicação respondeu `UP`. No banco descartável, Flyway registrou a V1 com
  sucesso; foram conferidas as tabelas e as constraints de colaboradores.
  Requisições com dados sintéticos criaram departamento, cargo e colaborador,
  verificaram listagem e busca e inativaram duas vezes com `204`. A consulta ao
  banco confirmou dois eventos processados, dois registros de histórico e
  status `INACTIVE`. Isso não comprova todos os cenários ou a aceitação da
  outbox frente às tecnologias do enunciado.
- Os containers, a rede, o volume e a imagem do projeto descartável foram
  removidos e a API temporária foi encerrada, sem usar o banco da pessoa
  responsável. O build criou o builder compartilhável `buildx_buildkit_default`;
  ele e seu cache foram preservados para não interromper outros possíveis usos.
- A skill `revisao-documentacao` foi invocada para conferir esta atualização
  contra o código, a configuração e os demais documentos; não substitui testes
  nem revisão humana. Nenhum subagente foi usado nesta validação.

## 40. Diagrama da arquitetura atual — 2026-12-24

- Foi acrescentado `docs/architecture.md`, com diagrama Mermaid do fluxo HTTP,
  persistência e processamento local da outbox. O texto diferencia a
  implementação do desenho alvo e não presume broker ou consumidores externos.
- Uma busca assistida por subagente localizou os componentes pertinentes;
  controller, adaptador JPA, agendador, processador, consumidor e perfis foram
  conferidos diretamente. O diagrama não substitui revisão humana ou testes.
- A skill `revisao-documentacao` foi aplicada às mudanças rastreadas não staged
  e ao diagrama não rastreado, sem alterações no índice; não foram identificadas
  divergências adicionais no escopo. `git diff --check` passou. A renderização
  Mermaid não foi verificada nesta sessão.

## 41. Evidência sanitizada da validação — 2026-12-24

- O trecho selecionado em
  [`docs/ai-sessions/2026-12-24-compose.md`](docs/ai-sessions/2026-12-24-compose.md)
  registra o pedido e os resultados observados sem portas ou caminhos locais.
  Não é exportação integral e não comprova um prompt falho reescrito.
- Naquela etapa, a revisão documental incluiu o novo arquivo e seus vínculos;
  avaliação controlada das skills, evidências adicionais e revisão humana
  ainda estavam pendentes.

## 42. Outbox com Kafka — 2026-12-24

- A pessoa responsável autorizou o commit da etapa anterior, criado como
  `d5832e8`, e aprovou a substituição do consumo direto por Kafka. O
  [ADR 0003](docs/adr/0003-outbox-kafka.md) registra a decisão e seus limites;
  o ADR 0002 mantém as demais decisões históricas.
- O processador da outbox passou a publicar por uma porta de aplicação e um
  adaptador Spring Kafka. A conclusão da outbox ocorre após confirmação do
  broker; o consumidor grava o histórico em transação separada e confirma o
  offset depois. A chave é o ID do colaborador, e o contrato versionado não
  contém nome ou e-mail. A entrega admite duplicação e não garante ordenação.
- A primeira execução dos testes da outbox encontrou diferenças de precisão
  temporal entre o valor sintético e o banco H2; a preparação dos testes foi
  ajustada para microssegundos. Uma tentativa inicial de simular falha com
  spy do repositório não recuperou o consumo; foi substituída por uma
  constraint temporária no PostgreSQL descartável para provocar falha real.
- `mvn -B --no-transfer-progress verify` com Java 21 e Testcontainers via
  Podman passou com 75 testes, sem ignorados. Os testes incluíram PostgreSQL,
  Kafka, falha e reentrega do consumidor e deduplicação. O build da imagem com
  Java 17 também passou com 75 testes, dos quais três foram ignorados por não
  haver runtime de containers dentro do build. O CI atualizado, incluindo a
  exigência do teste Kafka, ainda não foi executado no GitHub.
- O Compose completo foi construído e exercitado com Podman rootless, portas,
  tópico, grupo e volumes próprios: saúde, criação, inativação, dois eventos
  publicados e dois registros de histórico foram confirmados. Uma aplicação
  temporária no host, com H2 descartável e grupo separado, consumiu os eventos
  pelo listener exposto do Kafka.
- Em outro ensaio isolado, Kafka ficou indisponível e a publicação permaneceu
  pendente. O broker retornou após o limite de três tentativas e o evento ficou
  `FAILED`; com a aplicação interrompida, a recuperação manual documentada foi
  aplicada somente ao banco descartável e a publicação e o histórico foram
  confirmados. Isso não comprova recuperação automática depois do limite.
- Containers, redes, volumes e imagens dos projetos de teste foram removidos e
  o socket temporário foi encerrado; o builder compartilhável anterior foi
  preservado. Uma busca assistida por subagente ajudou a localizar a
  implementação existente. A skill `revisao-documentacao` foi aplicada aos
  arquivos rastreados não staged e aos novos arquivos não rastreados; o índice
  estava vazio. Links locais, sintaxe YAML e Compose e `git diff --check` foram
  conferidos. A skill não substitui a revisão humana. Nenhum commit foi criado
  para a refatoração.

## 43. Avaliação controlada parcial das skills — 2026-12-24

- Após autorização, a integração Kafka foi commitada como `a049e9b`. Para o
  próximo passo, o agente preparou uma cópia Git descartável desse commit,
  com alteração sintética staged e outra unstaged no mesmo controller. A
  árvore e o índice reais não foram usados para criar o cenário.
- O agente aplicou `revisao-documentacao` e depois `testes-endpoints`. A
  primeira identificou a diferença entre índice, árvore, README, anotação
  OpenAPI, roteiro manual, spec e teste existente. A segunda atualizou somente
  o roteiro e o README da cópia e preservou os blocos de erro; deixou relatadas
  as divergências em código e spec, sem aprovar a mudança de contrato.
- O teste MockMvc selecionado foi executado na cópia, com H2 em memória e
  polling/consumidor Kafka desativados: uma falha esperada, pois esperava `201`
  e recebeu `202`. O índice não foi executado; o REST Client e o OpenAPI gerado
  não foram verificados. Comandos, versões, relatório e limites estão nos
  arquivos de avaliação em `docs/agent-kit/`.
- O próprio agente criou o cenário e conhecia os resultados esperados; não houve
  avaliação cega, independente ou de qualidade ao longo do tempo. Não houve
  subagente. Naquela etapa, os demais cenários continuavam pendentes, e os trechos
  existentes não comprovavam um prompt falho reescrito.
- A skill `revisao-documentacao` também foi aplicada a estas atualizações
  documentais; a revisão não substitui testes ou revisão humana.

## 44. Auditoria do kit de skills — 2026-12-24

- A pedido da pessoa responsável, o agente confrontou o enunciado, as skills,
  o diário, os commits e os eventos disponíveis da sessão. O catálogo foi
  ampliado com recortes, relação com ADRs, instruções de uso, permissões,
  privacidade, salvaguardas, evidências e limites. Nenhuma skill foi criada
  ou alterada.
- Os eventos locais mostram que a primeira instrução de `testes-endpoints` não
  incluía manutenção de `.http`; após o pedido humano, ela foi ampliada. O
  primeiro roteiro também exigia cópia de IDs antes do ajuste para referências.
  Isso demonstra uma lacuna de escopo e sua correção, não uma falha observada
  de execução da skill original. A primeira versão não estava em commit
  separado; `bc0af99` já contém a versão ampliada.
- Foi gerado um extrato selecionado e sanitizado em
  [`docs/ai-sessions/2026-12-23-skills-extrato.jsonl`](docs/ai-sessions/2026-12-23-skills-extrato.jsonl),
  com mensagens reais e trechos literais dos patches, sem outros metadados.
  Não é sessão integral. O enunciado pede sessões exportadas sanitizadas, mas
  não exige exportação integral; a suficiência do extrato cabe à revisão humana.
- Não foi localizada evidência equivalente de falha da primeira versão de
  `revisao-documentacao`. A suficiência da lacuna de escopo de endpoints como
  exemplo de instrução falha e reescrita também requer revisão humana; não se
  deve apresentá-la como falha de execução comprovada.
- O agente realizou a análise diretamente, sem subagente nesta etapa. A skill
  `revisao-documentacao` foi aplicada à atualização, sem substituir testes ou
  revisão humana.
- Os 12 registros do extrato foram comparados aos eventos locais; destinos de
  links, commits, merge do PR e snapshots das skills foram conferidos.
  `git diff --check` passou. A suíte da aplicação não foi repetida para esta
  alteração documental.

## 45. Evolução das skills e guardrails — 2026-12-24

- A pedido da pessoa responsável, foram documentados caminhos possíveis para
  evolução de cada skill e guardrails de contratos HTTP, eventos, persistência,
  CI e revisão. O catálogo distingue controles existentes de propostas ainda
  não implementadas, sem aprovar novas políticas ou criar novas skills.
- O agente conferiu o workflow e testes existentes para não apresentar
  cobertura completa, proteção de branch ou compatibilidade automática como
  fatos. A skill `revisao-documentacao` foi aplicada; não houve subagente.
- Os destinos locais dos links e `git diff --check` passaram. A suíte da
  aplicação não foi repetida, pois a mudança é documental.

## 46. Versionamento da API — 2026-12-24

- Após autorização, a auditoria das skills foi commitada como `b35eb7d`.
  Inicialmente, a pessoa responsável escolheu o prefixo `/api/v1` com
  preservação das rotas existentes sem prefixo. Essa decisão foi revista na
  etapa seguinte, registrada no ADR 0004 e na seção 47.
- Na primeira versão, o mesmo controller expunha as duas formas das seis
  operações de negócio. Foram atualizados o OpenAPI, os roteiros `.http` e a
  documentação; os endpoints de documentação e saúde continuaram sem o prefixo.
- Em uma cópia isolada, os três testes novos falharam na versão anterior pela
  ausência das rotas e do contrato versionados. Com a alteração,
  `OrganizationIntegrationTest` e `OpenApiIntegrationTest` passaram: 16 testes,
  sem falhas ou ignorados, usando H2 em memória e polling e consumidor Kafka
  desativados.
- Uma aplicação própria com H2 descartável recebeu 30 requisições dos cinco
  roteiros `.http`; os status e as mensagens esperadas dos cenários de erro
  foram confirmados, assim como a equivalência das listagens versionada e
  legada. Um script simulou as variáveis e referências dos roteiros; a
  extensão REST Client não foi executada. A suíte completa não foi repetida.
- As skills `testes-endpoints` e `revisao-documentacao` foram aplicadas; elas
  não substituem a revisão humana. A evolução da API continua sem novo commit.

## 47. Remoção dos aliases sem versão — 2026-12-24

- Após esclarecimento, a pessoa responsável decidiu manter apenas as rotas
  de negócio sob `/api/v1`. Os caminhos antigos foram removidos; clientes
  anteriores precisam acrescentar o prefixo. O ADR 0004 registra a decisão e
  a interpretação do enunciado, que permanece sujeita à avaliação da entrega.
- Os testes e roteiros foram adaptados. Em cópia isolada da versão com aliases,
  os dois testes de regressão falharam como esperado: a rota antiga retornou
  `200` em vez de `404` e ainda constava no OpenAPI. Com a alteração, passaram
  26 testes de API, erros, OpenAPI e logs em H2 descartável. O teste de
  remoção foi ampliado e passou novamente, verificando que um `DELETE` antigo
  não altera colaborador existente nem gera evento.
- Os testes alterados de PostgreSQL e Kafka também passaram em containers
  descartáveis: três testes, sem falhas ou ignorados. A primeira tentativa de
  criar um socket Podman em caminho longo falhou; um caminho curto exclusivo
  funcionou. Os três containers criados pela execução foram removidos pelo
  Testcontainers; outros containers foram preservados.
- Os cinco roteiros `.http` foram exercitados contra aplicação própria em H2:
  30 requisições com os status esperados e mensagens de erro documentadas.
  As referências foram simuladas por script, não pela extensão REST Client.
  A aplicação e o socket temporários foram encerrados. A suíte completa não
  foi repetida.
- O agente trabalhou diretamente, sem subagente, e aplicou `testes-endpoints`
  e `revisao-documentacao`. As skills não substituem revisão humana.

## 48. Evidências das skills e testes de baixa cobertura — 2026-12-24

- A pessoa responsável informou ter revisado a escolha do caminho base
  `/api/v1`. O agente confrontou os itens do kit no enunciado com o catálogo,
  o diário e as evidências disponíveis. Os tópicos solicitados estão
  documentados, mas a falha seguida de ajuste da primeira versão de
  `revisao-documentacao` não foi comprovada; a lacuna e ajuste de
  `testes-endpoints` não comprovam execução falha. A suficiência dessas
  evidências e do prompt falho permanece para revisão humana.
- O [CI do PR 6](https://github.com/vini0410/java-spring-senior-test/actions/runs/51603788384)
  passou para `26357ad`. O relatório JaCoCo dessa execução, em Java 17, foi
  usado como referência para selecionar oito classes com linhas ou branches
  pouco exercitados. Uma busca assistida ajudou a localizar fontes e testes.
- Foram adicionados testes de rejeição de eventos incompletos e inválidos sem
  gravar histórico, preservação da interrupção no publicador, referências
  obrigatórias de colaborador, fallback HTTP, resposta comprometida,
  sanitização de erro e logs sem rota. Nenhuma regra da aplicação foi alterada.
  Os 21 testes das cinco classes selecionadas passaram em cópia descartável.
- Para comparar cobertura consolidada, uma única execução foi feita na cópia:
  `mvn -B --no-transfer-progress '-Dspring.datasource.url=jdbc:h2:mem:coverage_review;DB_CLOSE_DELAY=-1' -Dspring.profiles.active=local verify`.
  Foram usados Java 21, H2 em memória e PostgreSQL/Kafka descartáveis via
  Testcontainers, com socket Podman próprio, `TESTCONTAINERS_RYUK_DISABLED=true`
  e `TESTCONTAINERS_HOST_OVERRIDE=127.0.0.1`: 85 testes, sem falhas ou
  ignorados. A cobertura de linhas foi de 475/500 no CI para 481/500
  localmente; branches, de 173/219 para 196/219. Os ambientes usam versões
  Java distintas, e cobertura não demonstra correção ou qualidade por si só.
  O CI anterior não inclui os novos testes.

| Classe | Linhas CI → local | Branches CI → local |
| --- | --- | --- |
| `ApiExceptionHandler` | 10/11 → 11/11 | 3/6 → 4/6 |
| `FallbackErrorController` | 5/5 → 5/5 | 3/6 → 6/6 |
| `KafkaEmployeeEventConsumer` | 14/14 → 14/14 | 1/2 → 2/2 |
| `EmployeeEventMessage` | 10/11 → 11/11 | 13/22 → 22/22 |
| `Employee` de domínio | 7/7 → 7/7 | 9/14 → 14/14 |
| `ApiErrors` | 24/30 → 25/30 | 17/25 → 20/25 |
| `HttpErrorLoggingFilter` | 8/8 → 8/8 | 3/4 → 4/4 |
| `KafkaEmployeeEventPublisher` | 11/14 → 14/14 | não se aplica |

- Os containers criados pelo Testcontainers foram removidos; serviços e
  containers preexistentes foram preservados. Os testes de contexto servlet
  usam mocks e não foram executados pelo REST Client. As skills
  `testes-endpoints` e `revisao-documentacao` foram aplicadas; não substituem
  revisão humana. Nenhum commit foi criado para esta etapa.

## 49. Conferência do enunciado — 2026-12-24

- Após autorização, a etapa anterior foi commitada como `19f18bb`. A pessoa
  responsável solicitou uma conferência do enunciado; o agente comparou seus
  itens com código, testes, documentação, histórico e o CI, sem subagente e
  sem alterar a aplicação. A skill `revisao-documentacao` foi aplicada ao
  registro; a análise não substitui a avaliação humana.
- Campos das três entidades, seis operações, eventos Kafka, logs, histórico,
  JPA e migration foram localizados. As rotas existem somente sob `/api/v1`,
  decisão revisada pela pessoa responsável no ADR 0004; o enunciado lista os
  caminhos sem prefixo e sua aceitação permanece sujeita ao avaliador.
- Há invariantes e value objects no domínio, uma operação de inativação em
  `Employee`, portas e separação de camadas; não foram encontrados serviços
  próprios no pacote de domínio. O enunciado menciona serviços de domínio e
  agregados: sua aderência arquitetural merece revisão, sem presumir que criar
  classes artificiais resolva uma necessidade de negócio.
- O `compose.yaml` fornece PostgreSQL e é descoberto pelo Docker Compose, mas
  o nome literal `docker-compose.yml` do enunciado não existe. O README mostra
  build via Compose e execução/testes Maven, mas não detalha `mvn package` ou
  `docker build`/`docker run` isolados. A aplicação no host foi validada com
  Kafka em container; o fluxo completo sem nenhum container não foi comprovado.
- PRD, spec, ADRs, README, skills, salvaguardas e evidências estão presentes.
  Ainda não há evidência comprovada de prompt falho reescrito ou de falha e
  ajuste da primeira versão de `revisao-documentacao`; o ensaio das skills é
  parcial. O diário informa que tempo, proporção de código e custo não foram
  mensurados, em vez de fornecer estimativas não fundamentadas.
- O relatório do CI para `26357ad` registra domínio com 50/50 linhas e 39/46
  branches e aplicação com 37/37 linhas e 2/2 branches. A etapa anterior
  registrou 85 testes passando localmente em `19f18bb`; não foram reexecutados
  nesta conferência. O PR 6 ainda apontava para `26357ad`, portanto o commit
  posterior não estava validado no GitHub. O repositório foi confirmado
  público; envio do link e revisão de entrega permanecem humanos.

## 50. Status documental e proposta de avaliação de skills — 2026-12-24

- A pessoa responsável pediu que PRD, spec e documentos relacionados deixassem
  de ser rascunhos. O agente marcou PRD e spec como documentos vigentes e
  atualizou as referências no README e em `project_structure.md`. Os ADRs já
  tinham status de decisões aceitas; propostas, histórico, escopo excluído e
  decisões ainda abertas preservam sua identificação.
- A pedido da pessoa responsável, o agente também descreveu no catálogo uma
  proposta de avaliação periódica com cenários sintéticos, avaliação separada,
  registro sanitizado e comparação entre execuções. Frequência, critérios e
  automação permanecem por decidir. Nenhuma avaliação periódica foi executada
  ou comprovada nesta etapa.
- A skill `revisao-documentacao` foi aplicada à alteração documental. Não foram
  alterados código, contratos, índice ou histórico; não houve subagente, commit
  ou merge. Como a alteração é documental, a suíte de testes não foi executada.

## 51. Decisão sobre avaliação local das skills — 2026-12-24

- A pessoa responsável aprovou a ideia de avaliação e definiu que as skills
  aplicáveis sejam executadas localmente após alterações, não no CI. Quando uma
  skill ou seus padrões mudarem, devem ser avaliados localmente os cenários
  pertinentes; a seleção acompanha o escopo, sem repetir toda a suíte a cada
  microalteração.
- O agente atualizou catálogo, spec e estrutura para registrar a decisão. A
  verificação das skills ainda não tem rotina comprovada ao longo do tempo, e
  uma avaliação independente continua desejável quando viável.
- A skill `revisao-documentacao` foi aplicada às mudanças documentais; a suíte
  de testes da aplicação não foi reexecutada nesta etapa.

## 52. Reorganização do README — 2026-12-24

- Após o commit documental autorizado `303dc39`, a pessoa responsável pediu a
  reorganização do README conforme os itens do enunciado. O agente reorganizou
  arquitetura, pré-requisitos, build, testes, execução local, Docker e Compose,
  e reuniu as seis rotas com exemplos de chamadas. Os requisitos-alvo e as
  limitações continuam distintos do comportamento implementado.
- Foram documentados `mvn package` e uma alternativa de `docker build` e
  `docker run` com H2 e Kafka no Compose. O comando de container isolado não foi
  executado nesta etapa; a validação anterior do Compose completo com Podman
  permanece descrita separadamente. A estimativa de tempo e proporção de código
  continua ausente por falta de dados, sem afetar a transcrição do requisito.
- A skill `revisao-documentacao` foi aplicada, sem subagente. Nenhum código,
  contrato ou configuração foi alterado; por ser uma mudança documental, a
  suíte de testes da aplicação não foi reexecutada.
- `git diff --check` e a verificação de sintaxe dos blocos shell com `bash -n`
  passaram. `docker compose -p organization-demo config` confirmou os serviços
  e a rede do exemplo sem iniciar containers; isso não comprova a execução do
  `docker run`.

## 53. Extração dos DTOs HTTP — 2026-12-24

- A pedido da pessoa responsável, o agente moveu os seis records de entrada e
  saída de `OrganizationController` para `OrganizationDtos.java`, no mesmo
  pacote. Campos, anotações de validação, mapeamento e operações HTTP foram
  preservados. Os demais records da aplicação já estavam em arquivos próprios;
  não foram encontradas outras declarações equivalentes dentro de controllers.
- README e `project_structure.md` descrevem a localização dos DTOs. Os roteiros
  `employee.http`, `department.http` e `position.http` receberam informações
  sobre validações existentes, sem mudar as requisições. Foram aplicadas as
  skills `testes-endpoints` e `revisao-documentacao`; os roteiros não foram
  executados no REST Client e não houve subagente.
- Com Java 21, perfil `local`, H2 em memória, Flyway e polling/consumidor Kafka
  desativados, `mvn test` com os seletores
  `OrganizationIntegrationTest,OpenApiIntegrationTest` executou 15 testes, sem
  falhas ou ignorados. O OpenAPI foi verificado pelas asserções existentes.
  `InvocationLoggingIntegrationTest` executou mais 7 testes, sem falhas ou
  ignorados, verificando também a serialização e o mascaramento dos DTOs nos
  logs. Os bancos de teste foram locais e independentes; não foram reexecutados
  testes com PostgreSQL ou Kafka.
