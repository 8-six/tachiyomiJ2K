# Sessão de leitura

Cobre o antigo §6.2 (Sessão de leitura), comum ao [leitor de mangá](manga-reader.md) e ao
[leitor de novel](novel-reader.md).

## Behavior

### Sessão de leitura

## Edge cases

### Incógnito e offline

- incógnito global (`incognito_mode`) ou por extensão (`incognito_extensions`): não grava histórico
  (`saveChapterHistory`), não marca capítulos duplicados como lidos e não atualiza atalhos/recents;
  exceção do J2K: com tracker vinculado à obra (`hasTrackers`), progresso e leitura ainda são
  gravados para sincronizar o tracker (`shouldTrack` e `saveChapterProgress`); ao sair da sessão não
  fica resíduo;
- leitura de capítulo baixado/EPUB local continua disponível offline e não faz prefetch de rede
  desnecessário.

Outros casos acima: artefato baixado quebrado não tem fallback silencioso; troca de modo não grava
lido indevidamente; snapshot anterior protege contra escrita atrasada.
