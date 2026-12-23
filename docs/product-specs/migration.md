---
id: migration
type: spec
status: active
scope: feature/migration
updated: 2026-12-18
---

# Migração e merge de fontes

Cobre o antigo §6.4 (Migração e merge de fontes). As ações de merge na tela de detalhes estão em
[manga-details.md](manga-details.md) (§4.4) e as rotas `MigrationRoute`, `BatchMigrationRoute` e
`MergeSearchRoute` em [navigation-shell.md](navigation-shell.md) (§2.1).

## Behavior

### Migração por obra e em lote (§6.4)

- **Migração por obra e em lote:** porta o fluxo J2K (`ui/migration/*`, `MigrationPlanner`,
  `MigrationRepository` atual): seleção de origem/destino, filtro de fontes
  (fixadas/habilitadas/idioma/tipo), busca de candidato remoto (online) e merge search, pré-migração
  com flags de dados (capítulos, histórico, tracking, metadados customizados, capa, downloads),
  plano com conflitos/não mapeados, confirmação, aplicação transacional, reassociação de downloads e
  relatório/undo quando J2K oferece. Migração em lote aceita N obras da biblioteca e mantém
  progresso/erro por obra.

- **Pré-migração (J2K `PreMigrationController`):** uma obra ou várias passam pela mesma etapa: dados
  a mover, "primeira fonte" ou "mais capítulos", parâmetro de busca extra (vale só para a migração
  atual) e a lista de fontes dos idiomas ativos com caixas de seleção. O menu seleciona todas, nenhuma,
  as ativadas ou as fixadas. "Pular esta etapa" inicia a busca direto; na migração de uma obra o botão
  "Fontes" reabre a etapa. Uma fonte salva que não está mais instalada é ignorada.
- **Busca automática:** pergunta às fontes marcadas na ordem, aceita o único resultado de uma fonte
  mesmo com outro título e deixa a fonte da própria obra de fora, exceto se for a única marcada.

### Merge de fontes (§6.4)

- **Merge de fontes (`MergedSource`):** portar `MergedSource` (`MERGED_SOURCE_ID = 6969L`) e
  `CustomMangaManager`/tabela `merged_member` do J2K:
  - uma obra mesclada é uma obra na biblioteca com `source_id = MERGED_SOURCE_ID` e membros
    (`merge_id`, `work_id`, prioridade, fonte de detalhes `is_info`, obter atualizações
    `get_chapter_updates`); membros continuam no banco como obras/membros ocultos conforme J2K;
  - detalhes/capa/metadados vêm do membro de detalhes; capítulos agregados dos membros com
    prioridade/ordem e deduplicação por número/scanlator conforme regras J2K; atualização busca
    somente membros `get_chapter_updates`;
  - ações na tela de detalhes: mesclar com outra fonte (`MergeSearchRoute`), mostrar fontes
    mescladas, reordenar "Checar antes/depois", escolher fonte de detalhes, alternar updates,
    remover fonte, desfazer merge (apaga o agregado e devolve o membro escolhido à biblioteca) com
    confirmações/textos J2K;
  - merge sobrevive a backup (`mergedMembers`, campo 810) e importação DB legada quando aplicável;
    exclusão de obra/membro limpa referências sem deixar órfãos.

As opções de migração em Configurações (`skip_pre_migration`, `migration_source_order`) estão em
[settings.md](settings.md) (§4.9) e a tabela `merged_member` em [database.md](database.md) (§9.1).

## Edge cases

### Regras (§6.4)

- **Regras:** mapeamento de capítulos por número normalizado, não sobrescrever dados existentes sem
  regra de conflito, tracking enriquecido D-67, capa/metadados customizados, reassociação de
  downloads D-63, fontes locais/plugins nos candidatos, migração de novel com conteúdo/tipos
  corretos. "Obra precisa ter sido vista para migrar" e demais mensagens do J2K são copiadas.

Outros casos acima: conflitos e capítulos não mapeados aparecem no plano antes da confirmação; erro
de uma obra na migração em lote fica registrado por obra; exclusão de obra/membro mesclado não deixa
órfãos.

## Acceptance criteria

O critério de saída da Fase D (migração por obra/lote e `MergedSource`) está em
[quality-and-closing.md](quality-and-closing.md) (§11).

## Differences from J2K

- Nenhuma além das registradas em `docs/references/j2k-divergences.md` (inclusive D-63 e D-67
  citadas acima).
