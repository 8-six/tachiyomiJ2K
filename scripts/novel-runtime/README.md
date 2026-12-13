# Novel plugin runtime

The JavaScript side of the runtime that runs LNReader plugins in the app. `npm ci && npm run build` bundles
`src/` and its locked dependencies into `app/src/main/assets/novel/runtime.js`. Commit the rebuilt file; CI
rebuilds it and fails when it differs.

- `src/polyfills.js`: the web APIs plugins use (URL, TextEncoder/TextDecoder, atob/btoa, Buffer, Headers, Blob,
  FileReader, FormData, AbortController, fetch, timers, console, crypto.getRandomValues) on top of `__host`,
  which the app defines (`eu.kanade.tachiyomi.novel.runtime.NovelJsHost`).
- `src/index.js`: the modules plugins `require` (cheerio, htmlparser2, dayjs, urlencode and the `@libs/*`
  helpers) and `__lnr`, which loads a plugin and calls its methods.

The `@libs/*` helpers and `src/pluginError.js` follow LNReader (https://github.com/LNReader/lnreader), MIT License,
Copyright (c) 2021 Rajarshee Chatterjee. The plugins in `app/src/test/resources/novel/plugins` come from
https://github.com/LNReader/lnreader-plugins (MIT License, same copyright); each `source.txt` names the file.
