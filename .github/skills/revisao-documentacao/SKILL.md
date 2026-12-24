---
name: revisao-documentacao
description: Revise a coerência da documentação com arquivos criados, alterados, removidos ou renomeados no Git, incluindo contratos HTTP, configurações e testes. Use ao revisar documentação de mudanças locais ou quando solicitado a verificar se documentação e implementação estão alinhadas.
---

# Revisão de documentação das mudanças

## Por que esta skill existe

Mudanças em código, configuração, testes ou documentação podem deixar contratos
e instruções desatualizados. Este fluxo recorrente reúne a identificação das
mudanças e a comparação com as evidências; não substitui testes, revisão humana
ou decisões de produto. Um checklist apenas no README não acompanha, por si só,
os arquivos afetados; um script puramente textual não consegue interpretar
contratos, comportamento do Spring e distinção entre desenho alvo e estado real.

## Entradas, limites e resultado

- Entrada padrão: alterações locais staged, unstaged e arquivos não rastreados
  não ignorados, inclusive criações, exclusões, renomeações e conflitos.
- Uma comparação de commits ou branch é adicional e deve ser usada apenas quando
  solicitada ou informada; não presumir `main` nem fazer `fetch`.
- Resultado: relatório com escopo, evidências com caminhos e linhas, divergências,
  lacunas, verificações executadas, limitações e decisões pendentes. Se nada for
  relevante ou não houver alterações, declare isso sem afirmar revisão completa.
- Não altere arquivos, index, histórico ou documentação automaticamente. Se o
  pedido incluir correção, preserve alterações existentes e só então faça ajustes.
- Nunca exponha segredos, dados reais de colaboradores ou conteúdo sensível em
  relatórios, exemplos, comandos ou sessões. Em caso de dúvida sobre a segurança
  de um arquivo, não reproduza seu conteúdo e informe a limitação.

## Procedimento

1. Confirme raiz e branch com `git rev-parse --show-toplevel` e
   `git branch --show-current`. Identifique o estado com `git status --short`,
   `git diff --name-status --find-renames` e
   `git diff --cached --name-status --find-renames`; liste não rastreados com
   `git ls-files --others --exclude-standard`. Não se limite ao primeiro diff:
   um arquivo pode ter alterações staged e unstaged ao mesmo tempo. Conflitos ou
   alterações não legíveis impedem concluir a revisão; relate-os.
2. Leia os diffs staged e unstaged relevantes e o conteúdo atual de arquivos
   adicionados ou não rastreados. Para exclusões e renomeações, examine também
   a versão anterior e os dois caminhos quando existirem. Não leia somente os
   trechos de diff: encontre os contratos, configurações, testes e documentos
   relacionados, mesmo que não estejam alterados.
3. Determine o impacto: API, eventos, domínio, persistência, configuração,
   execução, build, testes ou documentação. Confira `README.md`, `docs/prd.md`,
   `docs/spec.md`, ADRs pertinentes, `project_structure.md` e `AI_USAGE.md`
   conforme a natureza da mudança. Um documento alterado também deve ser
   confrontado com o código relevante, inclusive se não houver código alterado.
4. Para API, compare rotas e métodos, parâmetros e cabeçalhos, campos e tipos dos
   bodies de entrada e saída, obrigatoriedade, validações, exemplos, status de
   sucesso e erro e formatos de erro. Siga controllers, DTOs, serviços,
   validações, exception handlers, configuração do framework e testes relevantes;
   não infira um status ou formato apenas de um teste ausente. Identifique lacunas
   e comportamento não comprovado como tal.
5. Confira efeitos em banco, configuração, variáveis de ambiente, instruções de
   execução, eventos e limitações operacionais quando afetados. Considere
   contratos removidos, inclusive referências quebradas por exclusão/renomeação.
   Compare Swagger/OpenAPI quando existir; enquanto ausente, registre a limitação
   se for relevante, sem afirmar que foi verificado.
6. Diferencie o comportamento existente de requisitos pretendidos e propostas.
   Não transforme decisões abertas da spec em comportamento aprovado, nem
   documente como funcional algo ainda não implementado. Não invente exemplos,
   métricas, versões, resultados de testes ou políticas.
7. Execute verificações existentes apropriadas quando necessário e viável; reporte
   comandos, resultados e bloqueios. Na dúvida sobre comportamento, escreva
   “não verificado”, em vez de declarar conformidade. A ausência de testes não é
   prova de que a documentação está errada.
8. Apresente primeiro divergências acionáveis com referência ao código e à
   documentação; depois lacunas/decisões abertas e verificações/limites. Distinga
   alterações staged, unstaged e não rastreadas, inclusive exclusões e renomeações.

## Relações e manutenção

Use PRD para requisitos, spec para desenho e pendências e ADRs para decisões
confirmadas; respeite `project_structure.md`. Consulte outras skills relevantes
quando existirem, sem presumir sua disponibilidade. Reavalie esta skill e seus
cenários em `docs/agent-kit/revisao-documentacao-avaliacao.md` quando mudarem
convenções de API, documentação, Git ou ferramentas; registre uso, falhas e
correções em `AI_USAGE.md`. Não alegue eficácia sem aplicação e avaliação reais.
