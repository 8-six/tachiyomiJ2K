---
id: tracking
type: spec
status: active
scope: feature/tracking
updated: 2026-12-18
---

# Trackers

Cobre o antigo §4.10 (Trackers, `:feature:tracking`) e o §5.4 (Trackers, integração externa). As
preferências de Tracking em Configurações estão em [settings.md](settings.md) (§4.9).

## Behavior

### Trackers (§4.10)

Referência: `master:data/track/*`, `master:ui/setting/track/*`, `master:ui/manga/track/*`,
`master:ui/setting/SettingsTrackingController.kt`,
`master:ui/setting/SettingsTrackerDetailsController.kt`, adaptações de novel da branch.

- **Serviços:** os nove trackers de serviço com `sync_id` fixo do J2K (`TrackManager`):
  MyAnimeList=1, AniList=2, Kitsu=3, Shikimori=4, Bangumi=5, MangaUpdates=7, Hikka=10, MangaBaka=11,
  ComicK=12. Serviços aprimorados (`EnhancedTrackService`) preservam Komga=6, Kavita=8 e Suwayomi=9
  quando a fonte correspondente está instalada, sem login próprio. Cada serviço mantém as chaves de
  preferência do J2K. Login: AniList, MAL, Shikimori, Bangumi, Hikka, ComicK e MangaBaka usam OAuth
  (WebView/browser pelo `TrackerLoginRoute`, validação de estado/redirect, token em preferências
  privadas); Kitsu e MangaUpdates usam diálogo de usuário/email + senha (`TrackLoginDialog`). Logout
  limpa o token; erro mostra mensagem e ação de tentar de novo.
- **Vinculação:** na tela de detalhes, botão/sheet de tracking lista serviços com estado (não
  logado, logado, vinculado), busca/vínculo de obra, status, score, datas, capítulo lido,
  privacidade e desvincular; conflitos e maior progresso como no J2K. Para novel, só serviços com
  `supportsNovels = true` aparecem: AniList (`format_in: [NOVEL]`), MyAnimeList
  (`light_novel`/novel), Kitsu (subtipo novel) e MangaUpdates (tipo novel); a busca usa
  `search(query, novel)`; os outros cinco ficam ocultos para novel.
- **Atualização pela folha:** ao abrir a folha, cada serviço vinculado é lido de novo quando há
  rede; o botão de atualizar do cabeçalho faz o mesmo e avisa quando não há rede. Ao voltar do
  navegador, só o serviço aberto é lido de novo. Uma edição feita durante a leitura espera por ela e
  parte do valor lido.
- **Editar rastreadores:** o lápis do cabeçalho lista todos os serviços vinculados e muda estado,
  capítulos (menos e mais, ou o número digitado) e avaliação de cada um. Toques seguidos em mais e
  menos enviam só o último valor.
- **Detalhes por serviço:** nos detalhes do rastreamento, limita quais detalhes cada serviço fornece
  (`tracker_metadata_fields_<id>`; vazio é todos).
- **Sincronização:** manual e automática após leitura/atualização de biblioteca;
  `pref_auto_update_manga_sync_key`, `pref_auto_sync_progress_from_trackers_key`,
  `track_marked_as_read`, `pref_tracking_for_online`; sync aprimorado/enhanced
  (`EnhancedTrackService`, `SmartCategorySync`), `TrackMetadataSync` (com filtro `supportsNovels` e
  `search(query, novel)`), atualização de status/score/datas, `DelayedTrackingUpdateJob`/backlog
  offline com retry, cancelamento e erro por serviço; recomendações/sugestões
  (`TrackRecommendations`) na tela de detalhes/seleção conforme J2K.

### Trackers: integração externa (§5.4)

| Serviço               | `sync_id` | Login                                                 | Observações de novel                  |
| --------------------- | --------- | ----------------------------------------------------- | ------------------------------------- |
| MyAnimeList           | 1         | OAuth (WebView/browser)                               | suporta novel (`light_novel`/`novel`) |
| AniList               | 2         | OAuth (WebView/browser)                               | suporta novel (`format_in: [NOVEL]`)  |
| Kitsu                 | 3         | diálogo usuário/email + senha                         | suporta novel (subtipo novel)         |
| Shikimori             | 4         | OAuth (WebView/browser)                               | oculto para novel                     |
| Bangumi               | 5         | OAuth (WebView/browser)                               | oculto para novel                     |
| MangaUpdates          | 7         | diálogo usuário + senha                               | suporta novel (tipo novel)            |
| Hikka                 | 10        | OAuth (WebView/browser)                               | oculto para novel                     |
| MangaBaka             | 11        | OAuth (WebView/browser)                               | oculto para novel                     |
| ComicK                | 12        | OAuth (WebView/browser)                               | oculto para novel                     |
| Komga/Kavita/Suwayomi | 6/8/9     | serviço aprimorado ligado à fonte (sem login próprio) | só quando a fonte está instalada      |

- Endpoints, payloads, mapeamentos de status/score/datas, User-Agents do fork, renovação de token e
  limites são portados dos arquivos `data/track/<serviço>/*` de `master`/`feat/novel-support`. Os
  testes de cada cliente estão em Acceptance criteria. Rede do tracker usa o `NetworkHelper` do app
  (DoH quando aplicável); `supportsNovels` e `search(query, novel)` seguem a branch novel.

## Edge cases

### Estados (§4.10)

- **Estados:** nenhum tracker logado, login pendente, erro de rede/serviço, vínculo existente,
  atualização em progresso; mensagens do J2K.

Outros casos acima: logout limpa o token; erro de login mostra mensagem e ação de tentar de novo;
backlog offline (`DelayedTrackingUpdateJob`) com retry, cancelamento e erro por serviço; serviços
sem `supportsNovels` ficam ocultos para novel; serviços aprimorados só aparecem com a fonte
instalada.

## Acceptance criteria

- Testes usam MockWebServer/fixtures e redirects falsos; nenhuma conta real (§4.10).
- Cada cliente tem testes MockWebServer com fixtures gravadas e teste de
  erro/401/timeout/cancelamento (§5.4).
- O critério de saída da Fase E (nove trackers + serviços aprimorados com fake servers e UI de
  tracking) está em [quality-and-closing.md](quality-and-closing.md) (§11).

## Differences from J2K

- Nenhuma além das registradas em `docs/references/j2k-divergences.md`.
