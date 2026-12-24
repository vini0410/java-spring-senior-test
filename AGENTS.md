# Instruções para agentes

## Requisitos

- Leia os requisitos-alvo na seção "Requisitos do projeto" do `README.md`, junto
  com `project_structure.md`, `docs/prd.md`, `docs/spec.md` e os ADRs pertinentes.
  Diferencie requisitos-alvo, comportamento implementado e decisões pendentes;
  não trate decisões em aberto como aprovadas nem invente requisitos.

## Documentação e revisão

- Toda alteração deve ser documentada: atualize a documentação afetada ou
  registre a alteração na documentação apropriada. Mantenha requisitos, desenho
  alvo, comportamento implementado e decisões pendentes distintos.
- Use a skill `revisao-documentacao` como verificação adicional da coerência
  entre mudanças e documentação; ela não substitui a atualização documental,
  testes ou revisão humana.
- Registre o uso de agentes e as verificações pertinentes em `AI_USAGE.md` sem
  inventar resultados. Não exponha dados reais de colaboradores ou segredos.

## Git e autorização

- Não crie commits nem faça merge de pull requests sem autorização expressa da
  pessoa responsável para a operação. Conclusão dos testes ou pedido de
  implementação não constitui autorização.
- Preserve alterações e changelists existentes. Antes de qualquer commit
  autorizado, confira o conteúdo staged, inclusive arquivos já no índice. Não
  altere o índice de outra pessoa sem autorização.

Estas instruções são regras de processo para agentes; não substituem controles
automáticos nem proteção de branches.
