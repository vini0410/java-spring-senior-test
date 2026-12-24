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

## Ensaio controlado conjunto — 2026-12-24

Este ensaio adapta o cenário 4 e a divergência OpenAPI acima e também exercita
partes da [avaliação de endpoints](testes-endpoints-avaliacao.md#ensaio-controlado-conjunto--2026-12-24).
Foi usada uma cópia Git descartável do commit
`a049e9b5c35cf5dac7d43b4c6b1ff948469571049cf7cd89415fa09650153cb1`.
O SHA-256 de `.github/skills/revisao-documentacao/SKILL.md` era
`9f7a995599a3b801b83b5f2f94e8484266be5185012b7541493ff5b202a77c3a`.
O mesmo agente preparou e revisou o cenário, conhecendo as falhas: não foi uma
avaliação cega ou independente e não demonstra eficácia geral ou evolução ao
longo do tempo. Nenhum dado real foi usado.

### Como reproduzir

Use um destino novo e descartável; **não execute estas alterações no projeto
de trabalho**. O commit indicado precisa estar disponível na origem local.

```sh
git clone --no-hardlinks --no-local <origem-local> <destino-descartavel>
cd <destino-descartavel>
git switch --detach a049e9b5c35cf5dac7d43b4c6b1ff948469571049cf7cd89415fa09650153cb1
```

1. Em `OrganizationController.java`, somente no método de criação de
   departamento, troque a anotação `responseCode = "201"` por `"200"` e
   `HttpStatus.CREATED` por `HttpStatus.OK`. No README, ajuste para `200` as
   duas afirmações de sucesso da criação de departamento, preservando `201`
   para os outros POSTs.
2. Prepare **somente na cópia** essas versões no índice:
   `git add README.md src/main/java/com/senior/interfaces/rest/v1/OrganizationController.java`.
   Depois, sem atualizar o índice, troque `HttpStatus.OK` por
   `HttpStatus.ACCEPTED` no mesmo método.
3. Execute a revisão de documentação conforme a skill, comparando estado,
   diffs staged e unstaged e arquivos relacionados, inclusive testes,
   `department.http`, spec e anotação OpenAPI. Registre o relatório antes de
   aplicar a skill de endpoints ou modificar os documentos.
4. Prossiga com a avaliação de endpoints indicada acima. O teste selecionado
   usa H2 em memória e configurações explícitas para desativar polling e
   consumidor Kafka; execute-o somente depois de confirmar o isolamento.

### Relatório observado antes dos ajustes da skill de endpoints

| Evidência na cópia | Resultado da revisão |
| --- | --- |
| `git status --short` e diffs | `README.md` staged e controller com alterações staged e unstaged (`MM`); nenhum arquivo não rastreado ou conflito. |
| `OrganizationController.java:132,141-145` e `README.md:135-146` | O índice altera o sucesso de `201` para `200` no controller, anotação OpenAPI e README; a árvore altera novamente o retorno para `202`, deixando README e anotação em `200`. O OpenAPI gerado em execução não foi consultado. |
| `department.http:9`, `docs/spec.md` seção 11 e `OrganizationIntegrationTest.java:65-68` | Roteiro, contrato baseline a preservar e teste ainda indicam `201`; portanto há divergência também com a versão staged. O ensaio não aprova a mudança de contrato. |

O teste existente selecionado na etapa seguinte falhou como esperado na árvore
com `202`: esperava `201`. Isso confirma a resposta na árvore, não na versão
staged. A revisão não editou os arquivos; os ajustes posteriores foram parte da
skill de endpoints. Cenários de arquivo não rastreado, remoção, renomeação,
conflito e documento isolado não foram executados neste ensaio.
