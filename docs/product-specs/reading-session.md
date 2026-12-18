---
id: reading-session
type: spec
status: active
scope: feature/reader
updated: 2026-12-18
---

# Sessão de leitura

Cobre o antigo §6.2 (Sessão de leitura), comum ao [leitor de mangá](manga-reader.md) (§4.5.1) e ao
[leitor de novel](novel-reader.md) (§4.5.2).

## Behavior

### Sessão de leitura (§6.2)

- Preserva as regras já entregues em `.agents/docs/done/SPEC_DONE.md` (D-60/D-64/D-65/D-69/D-70):
  progresso mesclado por máximo/lido OR, snapshot anterior contra escrita atrasada, posição novel
  pelo início da linha visível em UTF-16, prefetch de página/next chapter com origem isolada, cache
  por `(sourceId, chapterPath, origin)`, limites de páginas/texto e bytes, leitura offline
  preferindo download, artefato baixado quebrado sem fallback silencioso, pré-carregamento com
  política de geração/cancelamento e `ContentFitsViewport` para novel curto.
- Extensões:
  - modos de leitura do J2K: mangá paged/webtoon/vertical com direção e página dupla; novel
    contínuo/capítulo/paginado (`novel_reading_mode` 0/1/2; default por série -1); troca de modo
    preserva posição lógica (página/offset) e não grava lido indevidamente;
  - livro/quadrinho local: `LocalSource`/`LocalEpubBooks` decidem NOVEL vs MANGA por conteúdo do
    spine/metadados e `content_type_locked` preserva escolha manual; EPUB lê spine sob demanda e
    capítulos só quando alcançados; DRM/charset/ limites do branch novel e `EpubBook` existente;
  - progresso novel: posição é o offset de caractere em `last_page_read` (primeiro caractere
    visível, UTF-16 como o backend), `pages_left` guarda o percentual restante (1–100) e
    `NovelProgress` deriva o `%` exibido; restaurar por offset/bloco e âncora; marcar lido ao fim
    conforme modo e configurações; `skipRead`/`skipFiltered`/`skipDupe` no próximo capítulo;
  - as regras de incógnito e de leitura offline estão em Edge cases.

## Edge cases

### Incógnito e offline (§6.2)

- incógnito global (`incognito_mode`) ou por extensão (`incognito_extensions`): não grava histórico
  (`saveChapterHistory`), não marca capítulos duplicados como lidos e não atualiza atalhos/recents;
  exceção do J2K: com tracker vinculado à obra (`hasTrackers`), progresso e leitura ainda são
  gravados para sincronizar o tracker (`shouldTrack` e `saveChapterProgress`); ao sair da sessão não
  fica resíduo;
- leitura de capítulo baixado/EPUB local continua disponível offline e não faz prefetch de rede
  desnecessário.

Outros casos acima: artefato baixado quebrado não tem fallback silencioso; troca de modo não grava
lido indevidamente; snapshot anterior protege contra escrita atrasada.

## Acceptance criteria

O critério de saída da Fase C (leitores, EPUB local livro/quadrinho, offline) está em
[quality-and-closing.md](quality-and-closing.md) (§11).

## Differences from J2K

- Nenhuma além das registradas em `docs/references/j2k-divergences.md` (inclusive D-60, D-64, D-65,
  D-69 e D-70 citadas acima).
