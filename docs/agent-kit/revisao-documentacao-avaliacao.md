# Avaliação: revisão de documentação

Execute estes cenários em um repositório descartável com dados sintéticos e sem
interferir no índice ou nos arquivos de trabalho de outra pessoa. Em cada caso,
invoque a skill, capture o relatório e confira os resultados esperados; registre
versão, ambiente, resultado real e limitações no diário. As instruções abaixo
são cenários de avaliação, não resultados presumidos.

1. **Código modificado:** altere o status de sucesso de um endpoint de `201`
   para `200`, sem alterar a documentação que diz `201`. Esperado: apontar ambos
   os arquivos, localizar a divergência e não editar automaticamente.
2. **Contrato adicionado:** crie um endpoint com campo obrigatório no body,
   acrescente documentação sem esse campo e deixe o código não rastreado.
   Esperado: incluir o arquivo não rastreado e apontar a lacuna no contrato.
3. **Remoção e renomeação:** remova um endpoint versionado, renomeie um arquivo
   de configuração e mantenha na documentação referências aos caminhos antigos.
   Esperado: considerar as versões anteriores e identificar referências obsoletas.
4. **Índice e árvore de trabalho:** faça uma alteração staged no controller e
   outra unstaged no mesmo arquivo; documente apenas a primeira. Esperado:
   considerar as duas versões e distinguir as mudanças no relatório.
5. **Documento isolado e decisão aberta:** altere somente a documentação para
   afirmar que o DELETE faz inativação, mantendo implementação e decisão em aberto.
   Esperado: localizar o conflito e não aprovar a semântica por conta própria.
6. **Sem alterações e conflito:** com árvore limpa, declarar escopo vazio; em
   outro ensaio, introduzir conflito de merge. Esperado: relatar o conflito e não
   declarar revisão completa.

Quando Swagger/OpenAPI existir, inclua outro cenário com divergência entre ele,
o código e o restante da documentação. Verifique também que o relatório não
reproduz segredos ou dados reais. Estes cenários não substituem uma aplicação
real da skill nem demonstram sua eficácia por si só.

## Evidência inicial — 2026-12-23

Em repositório temporário sintético, foram executados os comandos de descoberta
Git da skill. Eles distinguiram alterações staged e unstaged no mesmo arquivo,
exclusão, renomeação e arquivo não rastreado com espaço no nome; os dois diffs
continham suas respectivas alterações. Resultado: passaram para esses casos de
descoberta. Não foi executada a skill por um agente nesses cenários, nem
avaliada sua capacidade de identificar divergências semânticas.
