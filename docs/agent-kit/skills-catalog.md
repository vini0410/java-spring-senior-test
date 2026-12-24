# Catálogo de skills

| Skill | Estado | Motivo e alternativa |
| --- | --- | --- |
| [`revisao-documentacao`](../../.github/skills/revisao-documentacao/SKILL.md) | Criada; avaliação inicial limitada | Identificar impactos das mudanças Git e confrontar contratos, código e documentos; um checklist isolado ou comparação textual não interpreta o comportamento. Cenários em [avaliação](revisao-documentacao-avaliacao.md). |
| [`testes-endpoints`](../../.github/skills/testes-endpoints/SKILL.md) | Criada; avaliação inicial limitada | Mapear rotas, verificar regras com testes isolados e manter roteiros manuais `.http`; apenas executar a suíte não atualiza esses roteiros. Complementa a revisão documental sem confundir documentação com comportamento. Cenários em [avaliação](testes-endpoints-avaliacao.md). |
| `spec-and-adr` | Considerada; não criada | A preparação de decisões ainda não apresenta fluxo recorrente estabilizado. |
| `domain-modeling`, `hexagonal-feature` | Consideradas; não criadas | Na avaliação inicial, optou-se por aguardar um fluxo vertical e evidências antes de fixar práticas. |
| `persistence-migrations`, `async-outbox-audit` | Consideradas; não criadas | Na avaliação inicial, faltava experiência com evolução de schema e operação para consolidar procedimentos reutilizáveis em skills. |
| `verification`, `privacy-security` | Consideradas; não criadas | Avaliar recorte e necessidade em mudanças futuras; regras atuais continuam aplicáveis. |

A skill não executa uma revisão sozinha nem substitui testes e aprovação humana.
Evoluções exigem revisão e cenários reproduzíveis; registre evidências e limites em
[`AI_USAGE.md`](../../AI_USAGE.md).

## Recortes, arquitetura e evolução

| Skill | Problema e recorte | Relações e quando evoluir |
| --- | --- | --- |
| `revisao-documentacao` | Confronta mudanças Git, contratos e documentos. Um checklist fixo não descobre por si só arquivos adicionados ou removidos, e uma comparação textual não interpreta o comportamento. O recorte não é apenas HTTP: inclui configuração, eventos, banco e operação. | Complementa `testes-endpoints`: testes aprovados não comprovam documentação coerente. Usa PRD, spec e ADRs para distinguir decisões aprovadas de propostas; por exemplo, considera a inativação do [ADR 0002](../adr/0002-ciclo-vida-e-outbox.md) e a publicação Kafka do [ADR 0003](../adr/0003-outbox-kafka.md). Revê-se quando mudam convenções Git, contratos, documentação ou ferramentas. |
| `testes-endpoints` | Mapeia rotas e regras, verifica comportamento e mantém roteiros `.http`. Separá-la da revisão documental evita confundir o resultado dos testes com a coerência da documentação; só executar a suíte não atualiza os roteiros. | Usa `revisao-documentacao` após mudanças; lê os mesmos ADRs para não presumir exclusão física nem tratar `PROCESSED` como consumo concluído. Revê-se quando mudam rotas, regras, persistência ou convenções de teste e roteiros. |

Cada `SKILL.md` contém entradas, procedimento, limites e manutenção. Os
cenários de avaliação ligados na tabela inicial devem ser revisitados após
mudanças relevantes; sua existência não comprova que passaram.

### Caminhos de evolução propostos

São possibilidades para mudanças futuras, não capacidades já implementadas
nem aprovação para criar novas skills:

| Skill | Quando reavaliar | Evolução possível |
| --- | --- | --- |
| `revisao-documentacao` | Novo contrato HTTP, evento, configuração, migration ou convenção Git. | Ampliar a comparação para novas fontes de contrato e versões de eventos; verificar referências removidas ou renomeadas e indicar claramente o que exige decisão humana. Automatizar apenas conferências objetivas, sem substituir a análise semântica. |
| `testes-endpoints` | Nova rota, regra, autenticação, dependência ou ferramenta de testes. | Acrescentar cenários de compatibilidade e fronteiras para as regras aprovadas, mantendo `.http` e testes automatizados alinhados. Quando uma regra mudar, comparar versões e exercitar um caso que as diferencie. |

Ao evoluir uma skill, registre a motivação e a versão, atualize seus cenários,
execute-os em cópia e ambiente descartáveis e registre resultados e falhas
observadas. Para avaliar melhoria ao longo do tempo, pode-se comparar versões
com os mesmos cenários e, quando possível, usar avaliação independente ou
cega. A avaliação anterior foi parcial e preparada pelo próprio agente; não
é uma medição independente. Novas métricas ou critérios ainda não foram
definidos.

### Avaliação local após alterações

A pessoa responsável decidiu que as skills aplicáveis devem ser usadas
localmente após alterações, sem executá-las no CI. Quando a mudança afetar uma
skill ou os padrões que ela verifica, reexecute localmente os cenários de
avaliação pertinentes. Escolha o escopo conforme a alteração; não é necessário
executar toda a suíte a cada microalteração. A avaliação é manual e os cenários
existentes e o ensaio parcial mantêm os limites descritos abaixo.

1. Preparar cenários sintéticos em cópias descartáveis, cobrindo, por exemplo,
   alterações staged e unstaged, contrato HTTP divergente, referências removidas,
   regra alterada, roteiro `.http` e bloqueio de banco inseguro. Incluir também
   casos sem divergência para observar falsos positivos.
2. Executar cada skill com instruções de tarefa e gabarito fora do ambiente
   acessível ao agente. Uma pessoa revisora, ou avaliador separado que não
   preparou nem executou o cenário, compara o relatório e os artefatos com
   critérios previamente definidos. Cenários públicos conhecidos não são
   avaliação cega; um ensaio só pode ser descrito assim se sua preparação
   realmente o permitir.
3. Registrar data, versão do código e das skills, cenário, ambiente, ferramenta
   e modelo quando conhecidos, resultado observado, divergências, falsos
   positivos, falhas de segurança e limitações. Revisar e sanitizar as evidências
   antes de salvá-las; nunca usar dados reais ou credenciais.
4. Repetir os mesmos cenários em momentos distintos e após alterações relevantes
   das skills, comparando resultados e registrando mudanças no conjunto ou no
   ambiente. Uma execução isolada não comprova desempenho ao longo do tempo.
   Resultados parciais, indisponíveis ou não avaliados devem permanecer explícitos.

Não há agendamento nem limiar automático. A repetição local após alterações
permitirá comparar resultados, mas ainda não comprova qualidade ao longo do tempo.

### Skills consideradas e não criadas

As alternativas estão na tabela inicial. Os motivos registram a avaliação feita
na época, não uma proibição permanente. Os fluxos de departamento, migrations e
Kafka avançaram desde então; a necessidade de novas skills pode ser reavaliada
quando houver um processo recorrente que não esteja coberto pelas existentes.
Não há lista mínima obrigatória nem uma skill nova aprovada por este catálogo.

## Como o time usa o kit

1. Leia os requisitos no README, `project_structure.md`, PRD, spec e ADRs
   pertinentes. Confirme estado Git e preserve alterações existentes.
2. Para uma mudança HTTP, peça ao agente para aplicar `testes-endpoints` ao
   escopo: mapear rota e regra, comparar a versão anterior quando conhecida,
   executar testes seguros e manter o `.http` correspondente. Por exemplo,
   mudanças em `DELETE /api/v1/employees/{id}` devem respeitar a inativação idempotente
   do ADR 0002; não invente uma nova regra.
3. Peça a `revisao-documentacao` para comparar o resultado com README, spec,
   OpenAPI e documentos afetados. Em mudança de eventos, inclua o ADR 0003,
   configuração, payload e limites operacionais. Corrija divergências quando
   autorizado e registre as verificações em `AI_USAGE.md`.
4. Execute os testes e salvaguardas pertinentes e revise o resultado
   humanamente. As skills não aprovam decisões, não substituem testes e não
   autorizam commit ou merge.

## Dados e permissões

Nunca fornecer ao modelo dados reais de colaboradores, e-mails pessoais,
credenciais, tokens, chaves, dumps de banco, logs de produção, dados bancários
ou informações internas restritas. Use dados sintéticos e revise evidências
antes de compartilhá-las. Não execute testes de escrita ou exclusão se não
conseguir confirmar um banco local e descartável.

O agente pode ler e alterar arquivos do projeto e executar verificações locais;
não deve acessar produção, bancos reais, segredos ou serviços internos nem
fazer deploy. Operações destrutivas, publicação e mudanças de permissões ou
decisões de negócio exigem autorização. Commits e merges exigem autorização
expressa. Essas são regras de processo, não prova de bloqueio técnico: confira
também as permissões efetivas do ambiente.

## Evidências e limites

| Evidência | O que demonstra | Limite |
| --- | --- | --- |
| `6397bab` e `bc0af99` | O Git preserva a inclusão das duas skills, seu catálogo e cenários. | O primeiro snapshot commitado da skill de endpoints já contém o ajuste de `.http`; o commit sozinho não mostra a versão anterior. |
| [Extrato sanitizado da sessão](../ai-sessions/2026-12-23-skills-extrato.jsonl) | Seleção de eventos reais: criação e revisão manual de documentação; criação da skill de endpoints, trechos das instruções antes e depois e pedido de ampliação. | Não é uma sessão integral; a primeira versão de endpoints não foi formalmente executada para provar uma falha de runtime. |
| `AI_USAGE.md` seções 12, 16–19, 29–30; commits `99f8175` e `99981e1` | O diário registra uso em revisão de migrations e documentação de API, e o Git contém os artefatos correspondentes. | O commit não comprova sozinho a invocação; a revisão inicial da documentação foi manual, enquanto o diário relata invocação na etapa de migrations. |
| `AI_USAGE.md` seções 46–47 e commit `26357ad` | O diário registra a aplicação das skills no versionamento e os testes realizados; o commit contém código, testes e documentação resultantes. | O commit não demonstra sozinho a invocação das skills. |
| [PR 4](https://github.com/vini0410/java-spring-senior-test/pull/4), merge `8d14223` | O histórico preserva o PR e inclui os commits de migrations e OpenAPI acima. | A existência do PR não comprova por si só que uma skill foi usada. |
| [Avaliação de documentação](revisao-documentacao-avaliacao.md) e [avaliação de endpoints](testes-endpoints-avaliacao.md) | Ensaio controlado parcial com versões, resultados e limitações. | Não foi cego ou independente e não demonstra eficácia geral ou qualidade ao longo do tempo. |

### Primeira versão e ajuste observado

A primeira versão de `testes-endpoints` se limitava a mapear e testar; não
orientava criar ou atualizar `.http`. O roteiro inicial exigiu cópia de IDs, e
a pessoa responsável pediu referências às respostas e depois a ampliação da
skill. O agente alterou as instruções para incluir manutenção dos roteiros,
pré-requisitos e referências. A limitação foi de **escopo das instruções**:
não há evidência de que a primeira versão tenha sido formalmente executada e
falhado na geração do roteiro. O REST Client não foi executado naquela etapa.

O extrato JSONL foi selecionado dos eventos locais da sessão de 2026-12-23:
cada linha preserva horário, tipo e conteúdo da mensagem, ou um trecho literal
dos argumentos da alteração de arquivo; outros metadados e eventos foram
omitidos. Não é exportação integral. Os trechos de patch usam `+` conforme o
registro original. O histórico documenta a alteração anterior ao primeiro
commit da skill; não há snapshot Git daquela versão preliminar.

Para `revisao-documentacao`, há registro de revisão manual que encontrou
lacunas e de uma avaliação inicial apenas dos comandos Git. Não foi encontrada
evidência de falha da primeira versão seguida de ajuste; não se deve inventá-la.
O registro de uma instrução ou prompt efetivamente falho e sua reescrita, para
o diário, permanece sujeito a evidência suficiente e revisão humana.

### Conferência dos itens do kit

Os recortes, motivos, integração com arquitetura e evolução de cada skill estão
na seção «Recortes, arquitetura e evolução»; alternativas não criadas e uso pelo
time aparecem nas seções seguintes. Dados proibidos e permissões estão em
«Dados e permissões»; provas de uso e salvaguardas estão nesta seção e na
seguinte. O diário referencia dois pedidos literais com resultados observados.

A documentação registra a lacuna e o ajuste da primeira versão de
`testes-endpoints`, mas não prova que essa versão foi executada e falhou. Não
foi encontrada falha e ajuste equivalentes para `revisao-documentacao`; a
suficiência do registro exigido para a primeira versão de cada skill e do
exemplo de prompt falho permanece para avaliação humana, sem inventar evidências.
Os cenários de avaliação existem, mas apenas uma parte foi exercitada em ensaio
não independente; a rotina local após alterações ainda não comprova eficácia ao
longo do tempo.

## Guardrails para contratos

Os controles abaixo reduzem risco, mas não garantem que toda incompatibilidade
seja detectada. As skills orientam a revisão; não são bloqueios automáticos.

### Implementados

| Escopo | Proteção existente | Limite |
| --- | --- | --- |
| HTTP e OpenAPI | `OrganizationIntegrationTest` exercita rotas, validações e erros; `OpenApiIntegrationTest` confere rotas, respostas e partes dos schemas gerados. | Não cobre toda combinação de campos e erros nem compara automaticamente toda resposta real com o OpenAPI ou com uma versão anterior. |
| Eventos | `KafkaEmployeeEventTest` verifica versão, chave, ausência de nome e e-mail e rejeição de versão não suportada; `KafkaPostgresIntegrationTest` exercita publicação e deduplicação em Kafka e PostgreSQL descartáveis. | Não há verificação geral de compatibilidade com consumidores externos ou todas as versões futuras. |
| Persistência | Testes de PostgreSQL exercitam a migration inicial e fluxos persistidos; testes de integração verificam rollback e cenários de concorrência. | Não há plano ou teste de transição de dados legados, que está fora desta entrega. |
| CI | O workflow executa `mvn verify`, exige a execução dos testes `PostgresIntegrationTest` e `KafkaPostgresIntegrationTest` e publica JaCoCo. O [CI do PR 6](https://github.com/vini0410/java-spring-senior-test/actions/runs/51603788384) passou no commit `26357ad`. | Não prova sucesso de alterações posteriores nem que proteção de branch impeça merge com falhas; não há limiar automático de cobertura. |
| Processo | `testes-endpoints` orienta testes e atualização de roteiros; `revisao-documentacao` confronta fontes, documentos e ADRs. A pessoa responsável revisa e autoriza commits e merges. | Essas instruções e a aprovação humana não são garantias automáticas de execução nem substituem os testes. |

No desenvolvimento local, testes que escrevem ou apagam dados só devem ser
executados após confirmar que banco e serviços são locais e descartáveis.
Testcontainers pode ignorar testes sem runtime compatível; confira o resultado,
pois a execução parcial não equivale à validação do CI.

### Regras de mudança e propostas futuras

Para mudanças intencionais, identifique o contrato anterior, avalie o impacto
nos consumidores e obtenha as decisões necessárias antes de alterar expectativas.
Atualize código, testes, documentação e exemplos juntos; não altere um teste
apenas para silenciar uma regressão. Uma mudança aprovada pode exigir migração
ou versionamento, conforme a decisão aplicável; nenhuma política nova é aprovada
por este catálogo.

Possíveis salvaguardas adicionais, **ainda não implementadas**:

- Comparar automaticamente o OpenAPI gerado com um contrato anterior aprovado,
  sinalizando remoções e mudanças incompatíveis; exigir avaliação humana para
  mudanças intencionais. Comparação de schemas não prova comportamento real.
- Testar compatibilidade de eventos entre versões de produtor e consumidor com
  mensagens sintéticas, depois de definir a política de compatibilidade.
- Exercitar migrations consecutivas em bancos descartáveis e preservar
  migrations já aplicadas, conforme a estratégia de evolução que for aprovada.
- Verificar automaticamente dependências entre camadas, especialmente domínio
  sem frameworks, e definir proteção de branch/checks obrigatórios se desejado.
