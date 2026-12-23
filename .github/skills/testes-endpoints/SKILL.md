---
name: testes-endpoints
description: Mapeie endpoints Spring, valide regras com testes isolados e mantenha arquivos HTTP manuais, comparando regras alteradas com a versão anterior quando aplicável.
---

# Mapeamento e testes de endpoints

## Objetivo e recorte

Mapear rotas, verificar o comportamento observável das regras atuais e alteradas
e criar ou atualizar arquivos `.http` para execução manual. As expectativas devem
ter evidências. Manter esses arquivos junto dos testes de endpoints evita que
roteiros manuais fiquem obsoletos; somente um inventário ou a suíte existente não
os mantém atualizados. A skill cobre API e regras ligadas a endpoints;
`revisao-documentacao` verifica coerência documental. Mantê-las separadas evita
confundir testes aprovados com documentação correta. Nenhuma delas substitui
testes de domínio, segurança ou revisão humana.

## Entradas, segurança e saída

- Considere o pedido, PRD, spec, ADRs pertinentes, código, testes e mudanças Git.
  Compare commits/branch somente quando solicitados ou informados, sem presumir
  branch-base nem executar `fetch`.
- Use somente dados sintéticos e ambiente de teste isolado. Antes de executar
  testes que escrevem ou apagam dados, confirme que o datasource é descartável e
  local; não use serviços de produção, credenciais reais ou o servidor de outra
  pessoa. Se o isolamento não puder ser verificado, não execute e relate o bloqueio.
- Executar esta skill inclui criar ou atualizar os arquivos `.http` pertinentes
  ao escopo e a documentação afetada. Preserve modificações existentes; não
  substitua nem remova cenários manuais sem avaliar seu propósito. Se houver
  conflito com alterações existentes ou dúvida sobre uma regra, relate em vez
  de sobrescrever ou inventar comportamento.
- Não altere código de aplicação ou testes automatizados apenas para inspecionar;
  adicione ou ajuste testes automatizados somente quando a tarefa autorizar.
  Não altere índice ou histórico nem invente regras ou resultados.
- Entregue matriz de método/rota, regra e origem, cenários, teste/comando e
  resultado; inclua arquivos `.http` criados ou atualizados, como executá-los,
  lacunas, decisões pendentes e o que não foi executado.

## Procedimento

1. Confirme raiz e estado Git. Examine staged e unstaged separadamente com
   `git diff --cached` e `git diff`, e liste não rastreados com
   `git ls-files --others --exclude-standard`. Para comparação solicitada use a
   referência fornecida; se ela não existir ou a alteração já tiver sido
   commitada sem referência anterior conhecida, informe a limitação. Considere
   arquivos adicionados, removidos, renomeados e conflitos.
2. Descubra rotas no código, incluindo caminhos combinados de classe e método,
   métodos HTTP, parâmetros, headers e perfis/condições relevantes. Siga DTOs,
   validações, casos de uso, persistência e tratamento de erros. Consulte os
   mapeamentos em execução quando disponíveis e seguros; diferencie rotas
   identificadas estaticamente de rotas confirmadas em execução.
3. Para cada rota, identifique comportamento atual, fonte da regra e testes
   correspondentes. Diferencie requisitos aprovados, decisões pendentes e
   comportamento legado; divergência não autoriza escolher regra de produto.
4. Se houver alterações, compare a versão anterior com staged e/ou working tree,
   conforme o escopo, também nas dependências das rotas. Identifique adições,
   remoções, mudanças de entrada, saída, efeitos, erros e limites; não suponha
   que só mudanças no controller afetam endpoints.
5. Planeje cenários com sucesso, validações e fronteiras, erros, efeitos
   persistidos e ausência de efeitos em falhas, conforme a regra. Para regra
   modificada, inclua casos que distingam comportamento antigo e novo e
   regressões afetadas. Um teste que apenas passa nas duas versões não comprova
   a mudança.
6. Crie ou atualize os arquivos `.http` por domínio para as rotas do escopo,
   incluindo sucessos e erros representativos comprovados, parâmetros, headers,
   bodies e status esperados. Reaproveite arquivos existentes, como
   `employee.http`, preservando cenários úteis e adaptando referências obsoletas.
   Para rotas removidas ou substituídas, retire ou ajuste os cenários afetados
   somente após confirmar a mudança e preservar alterações locais; reporte casos
   que não puderem ser resolvidos com segurança. Não apresente regra pendente
   como comportamento implementado.
7. Prepare o fluxo manual para o REST Client do VS Code: use dados sintéticos,
   URL local configurável, nomes únicos com `# @name` e referências diretas
   `{{nome.response.body.$.campo}}` para IDs retornados por requisições anteriores,
   sem exigir cópia manual quando a resposta fornecer o valor. Inclua os
   pré-requisitos e a ordem de execução, verificação do sucesso antes dos
   blocos dependentes e resultados esperados. Avise sobre efeitos de escrita e
   exclusão; antes de qualquer exclusão oriente conferir o ID resolvido e não
   executar se a criação correspondente não tiver sido bem-sucedida.
8. Execute os testes existentes apropriados em ambiente isolado e registre
   comandos e resultados. Se autorizado e necessário, acrescente testes focados
   e demonstre que detectam a regressão em ambiente descartável, sem alterar a
   árvore ou índice da pessoa. Valide os fluxos `.http` quando possível nas
   mesmas condições seguras; diferencie execução no REST Client de simulação
   das referências por script e informe o que não foi validado. Não fabrique
   falhas ou alegue cobertura sem evidência.
9. Reporte por rota: regra e fonte, cenários comprovados, divergências e lacunas,
   mudanças sem comparação verificável, ambiente, testes executados e bloqueios.
   Um endpoint mapeado ou teste existente não prova todas as suas regras; um
   arquivo `.http` não substitui testes automatizados.
10. Quando a tarefa alterar documentação ou código, aplique também
   `revisao-documentacao`; registre evidências e limites em `AI_USAGE.md`.

## Manutenção

Reavalie a skill quando mudarem roteamento, testes, persistência ou convenções de
API. Execute os cenários em `docs/agent-kit/testes-endpoints-avaliacao.md`,
registre versão e resultados, e preserve falhas e correções reais no diário.
Não declare eficácia antes de uma avaliação reproduzível.
