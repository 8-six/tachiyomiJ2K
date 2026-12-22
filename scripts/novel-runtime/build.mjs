// Bundles src/ into app/src/main/assets/novel/runtime.js. Run `npm ci && npm run build` in this directory.
import { build } from 'esbuild';
import { createHash } from 'node:crypto';
import { readFileSync, writeFileSync } from 'node:fs';

const out = new URL('../../app/src/main/assets/novel/runtime.js', import.meta.url).pathname;

await build({
  entryPoints: [new URL('./src/index.js', import.meta.url).pathname],
  bundle: true,
  format: 'iife',
  target: 'es2022',
  platform: 'neutral',
  mainFields: ['module', 'main'],
  // whatwg-url uses punycode.ucs2, which only the CommonJS build exports
  alias: { punycode: 'punycode/punycode.js' },
  minify: true,
  legalComments: 'eof',
  outfile: out,
  logLevel: 'info',
});

const hash = createHash('sha256').update(readFileSync(out)).digest('hex');
writeFileSync(new URL('./runtime.sha256', import.meta.url).pathname, hash + '\n');
console.log('runtime.js sha256 ' + hash);