// LNReader plugin host runtime. Plugin libraries follow LNReader (MIT, Copyright (c) 2021 Rajarshee Chatterjee):
// https://github.com/LNReader/lnreader/tree/master/src/plugins
import { bytesToBase64, decodeBytes } from './polyfills.js';
import { load } from 'cheerio';
import { Parser } from 'htmlparser2';
import dayjs from 'dayjs';
import { gcm } from '@noble/ciphers/aes.js';
import { utf8ToBytes, bytesToUtf8 } from '@noble/ciphers/utils.js';
import { parse as parseProto } from 'protobufjs';
import * as pluginError from './pluginError.js';

const host = globalThis.__host;

const NovelStatus = {
  Unknown: 'Unknown',
  Ongoing: 'Ongoing',
  Completed: 'Completed',
  Licensed: 'Licensed',
  PublishingFinished: 'Publishing Finished',
  Cancelled: 'Cancelled',
  OnHiatus: 'On Hiatus',
  STUB: 'STUB',
  Inactive: 'Inactive',
};

const FilterTypes = {
  TextInput: 'Text',
  Picker: 'Picker',
  CheckboxGroup: 'Checkbox',
  Switch: 'Switch',
  ExcludableCheckboxGroup: 'XCheckbox',
  MultiText: 'MultiText',
};

const defaultCover =
  'https://github.com/lnreader/lnreader-plugins/blob/master/public/static/coverNotAvailable.webp?raw=true';

const isUrlAbsolute = url => {
  if (url) {
    if (url.indexOf('//') === 0) return true;
    if (url.indexOf('://') === -1) return false;
    if (url.indexOf('.') === -1) return false;
    if (url.indexOf('/') === -1) return false;
    if (url.indexOf(':') > url.indexOf('/')) return false;
    if (url.indexOf('://') < url.indexOf('.')) return true;
  }
  return false;
};

// The app's network stack sets the User-Agent (the one in Settings) and handles compression and cookies
const DEFAULT_HEADERS = {
  Connection: 'keep-alive',
  Accept: '*/*',
  'Accept-Language': '*',
  'Sec-Fetch-Mode': 'cors',
  'Cache-Control': 'max-age=0',
};

function makeInit(init) {
  if (init && init.headers) {
    if (!(init.headers instanceof Headers)) init.headers = Object.assign({}, DEFAULT_HEADERS, init.headers);
    return init;
  }
  return Object.assign({}, init, { headers: Object.assign({}, DEFAULT_HEADERS) });
}

const fetchApi = (url, init) => fetch(url, makeInit(init));

async function fetchText(url, init, encoding) {
  try {
    const res = await fetch(url, makeInit(init));
    if (!res.ok) return '';
    return decodeBytes(await res.bytes(), encoding || res._charset());
  } catch (e) {
    return '';
  }
}

async function fetchFile(url, init) {
  try {
    const res = await fetch(url, makeInit(init));
    if (!res.ok) return '';
    return bytesToBase64(await res.bytes());
  } catch (e) {
    return '';
  }
}

async function fetchProto(protoInit, url, init) {
  const root = parseProto(protoInit.proto).root;
  const RequestMessage = root.lookupType(protoInit.requestType);
  if (RequestMessage.verify(protoInit.requestData)) throw new Error('Invalid Proto');
  const encoded = RequestMessage.encode(protoInit.requestData).finish();
  // gRPC-web frame: flag byte, then the message length as 4 big-endian bytes
  const body = new Uint8Array(5 + encoded.length);
  const n = encoded.length;
  body.set([0, (n >>> 24) & 255, (n >>> 16) & 255, (n >>> 8) & 255, n & 255], 0);
  body.set(encoded, 5);
  const res = await fetch(url, Object.assign({ method: 'POST' }, makeInit(init), { body }));
  const payload = await res.bytes();
  const length = ((payload[1] << 24) | (payload[2] << 16) | (payload[3] << 8) | payload[4]) >>> 0;
  return root.lookupType(protoInit.responseType).decode(payload.slice(5, 5 + length));
}

async function fetchViaWebview(url, options) {
  try {
    const result = JSON.parse(await host.webviewFetch(String(url), JSON.stringify(options || {})));
    return { ok: !!(result.ok && result.html), html: result.html || '' };
  } catch (e) {
    return { ok: false, html: '' };
  }
}

/** `@libs/storage`: persistent per plugin. Items are stored like LNReader's: {created, value, expires}. */
const storage = {
  set(key, value, expires) {
    const item = { created: new Date(), value, expires: expires instanceof Date ? expires.getTime() : expires };
    host.storageSet(String(key), JSON.stringify(item), typeof item.expires === 'number' ? item.expires : 0);
  },
  get(key, raw) {
    const stored = host.storageGet(String(key));
    if (stored == null) return undefined;
    const item = JSON.parse(stored);
    if (item.expires) {
      if (Date.now() > item.expires) {
        this.delete(key);
        return undefined;
      }
      if (raw) item.expires = new Date(item.expires).getTime();
    }
    return raw ? item : item.value;
  },
  delete(key) {
    host.storageDelete(String(key));
  },
  clearAll() {
    this.getAllKeys().forEach(k => this.delete(k));
  },
  getAllKeys() {
    return JSON.parse(host.storageKeys());
  },
};

const webStorage = kind => ({
  get() {
    const data = host.webStorage(kind);
    return data ? JSON.parse(data) : undefined;
  },
});

const urlencode = {
  encode: (text, charset) => host.urlEncode(String(text), charset || 'utf-8'),
  decode: (text, charset) => host.urlDecode(String(text), charset || 'utf-8'),
};

const packages = {
  htmlparser2: { Parser },
  cheerio: { load },
  dayjs,
  urlencode,
  '@libs/novelStatus': { NovelStatus },
  '@libs/pluginError': pluginError,
  '@libs/fetch': { fetchApi, fetchText, fetchFile, fetchProto, fetchViaWebview },
  '@libs/isAbsoluteUrl': { isUrlAbsolute },
  '@libs/filterInputs': { FilterTypes },
  '@libs/defaultCover': { defaultCover },
  '@libs/aes': { gcm },
  '@libs/utils': { utf8ToBytes, bytesToUtf8 },
  '@libs/storage': { storage, localStorage: webStorage('local'), sessionStorage: webStorage('session') },
};

// Unknown modules give undefined, as in LNReader: plugins require type-only modules such as domhandler
const require = name => packages[name];

const METHODS = ['popularNovels', 'searchNovels', 'parseNovel', 'parsePage', 'parseChapter', 'resolveUrl', 'getFilterSuggestions'];

const lnr = {
  plugin: undefined,
  /** Runs the plugin's CommonJS body. The app compiles `__lnr.load(function (require, module, exports) {...})`. */
  load(factory) {
    const module = { exports: {} };
    factory(require, module, module.exports);
    const plugin = module.exports.default;
    if (!plugin || typeof plugin !== 'object' || !plugin.id) throw new Error('The plugin has no default export');
    lnr.plugin = plugin;
  },
  meta() {
    const p = lnr.plugin;
    return JSON.stringify({
      id: p.id,
      name: p.name,
      site: p.site,
      version: p.version,
      icon: p.icon,
      filters: p.filters || null,
      pluginSettings: p.pluginSettings || null,
      imageRequestInit: p.imageRequestInit || null,
      webStorageUtilized: !!p.webStorageUtilized,
      methods: METHODS.filter(m => typeof p[m] === 'function'),
    });
  },
  /** The filters with their default values, as LNReader passes them before the user changes any. */
  defaultFilters() {
    const filters = lnr.plugin.filters || {};
    const values = {};
    Object.keys(filters).forEach(k => {
      values[k] = { type: filters[k].type, value: filters[k].value };
    });
    return values;
  },
  /**
   * Calls a plugin method with JSON arguments. Returns {"ok":true,"value":...} or {"ok":false,"error":{...}} as JSON,
   * so the app gets the plugin error code (Cloudflare, NotFound...) and not only a message.
   */
  async call(method, argsJson) {
    const p = lnr.plugin;
    try {
      if (METHODS.indexOf(method) < 0 || typeof p[method] !== 'function') throw new Error('No such plugin method: ' + method);
      const args = JSON.parse(argsJson);
      if (method === 'popularNovels') {
        const options = args[1] || (args[1] = {});
        if (!options.filters) options.filters = lnr.defaultFilters();
      }
      const value = await p[method].apply(p, args);
      return JSON.stringify({ ok: true, value: value === undefined ? null : value });
    } catch (e) {
      const error = e instanceof Error ? e : new Error(String(e));
      return JSON.stringify({
        ok: false,
        error: { message: error.message, name: error.name, code: error.code, status: error.status, url: error.url, stack: error.stack },
      });
    }
  },
  setting(key) {
    return JSON.stringify(storage.get(key) === undefined ? null : storage.get(key));
  },
};
globalThis.__lnr = lnr;