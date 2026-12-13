// Web APIs the LNReader plugins expect and QuickJS does not have. The host (`__host`) is defined by the app:
// eu.kanade.tachiyomi.novel.runtime.NovelJsHost.
import { Buffer } from 'buffer';
import { URL, URLSearchParams } from 'whatwg-url-without-unicode';

const g = globalThis;
const host = g.__host;

g.Buffer = Buffer;
g.URL = URL;
g.URLSearchParams = URLSearchParams;

const B64 = 'ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/';

export function bytesToBase64(bytes) {
  let out = '';
  let i = 0;
  for (; i + 2 < bytes.length; i += 3) {
    const n = (bytes[i] << 16) | (bytes[i + 1] << 8) | bytes[i + 2];
    out += B64[(n >> 18) & 63] + B64[(n >> 12) & 63] + B64[(n >> 6) & 63] + B64[n & 63];
  }
  const rest = bytes.length - i;
  if (rest === 1) {
    const n = bytes[i] << 16;
    out += B64[(n >> 18) & 63] + B64[(n >> 12) & 63] + '==';
  } else if (rest === 2) {
    const n = (bytes[i] << 16) | (bytes[i + 1] << 8);
    out += B64[(n >> 18) & 63] + B64[(n >> 12) & 63] + B64[(n >> 6) & 63] + '=';
  }
  return out;
}

export function base64ToBytes(text) {
  const clean = String(text).replace(/[\s=]/g, '').replace(/-/g, '+').replace(/_/g, '/');
  const out = new Uint8Array(Math.floor((clean.length * 3) / 4));
  let bits = 0;
  let value = 0;
  let o = 0;
  for (let i = 0; i < clean.length; i++) {
    const c = B64.indexOf(clean[i]);
    if (c < 0) throw new DOMException('The string to be decoded is not correctly encoded.', 'InvalidCharacterError');
    value = (value << 6) | c;
    bits += 6;
    if (bits >= 8) {
      bits -= 8;
      out[o++] = (value >> bits) & 255;
    }
  }
  return out.subarray(0, o);
}

class DOMException extends Error {
  constructor(message, name) {
    super(message);
    this.name = name || 'Error';
  }
}
g.DOMException = DOMException;

g.btoa = text => {
  const s = String(text);
  const bytes = new Uint8Array(s.length);
  for (let i = 0; i < s.length; i++) {
    const c = s.charCodeAt(i);
    if (c > 255) throw new DOMException('The string contains characters outside of the Latin1 range.', 'InvalidCharacterError');
    bytes[i] = c;
  }
  return bytesToBase64(bytes);
};
g.atob = text => {
  const bytes = base64ToBytes(text);
  let s = '';
  for (let i = 0; i < bytes.length; i += 8192) s += String.fromCharCode.apply(null, bytes.subarray(i, i + 8192));
  return s;
};

export function toBytes(input) {
  if (input == null) return new Uint8Array(0);
  if (input instanceof Uint8Array) return input;
  if (input instanceof ArrayBuffer) return new Uint8Array(input);
  if (ArrayBuffer.isView(input)) return new Uint8Array(input.buffer, input.byteOffset, input.byteLength);
  throw new TypeError('Expected an ArrayBuffer or a typed array');
}

export function utf8Encode(text) {
  const s = String(text);
  const out = [];
  for (let i = 0; i < s.length; i++) {
    let c = s.charCodeAt(i);
    if (c >= 0xd800 && c < 0xdc00 && i + 1 < s.length) {
      const d = s.charCodeAt(i + 1);
      if (d >= 0xdc00 && d < 0xe000) {
        c = 0x10000 + ((c - 0xd800) << 10) + (d - 0xdc00);
        i++;
      } else c = 0xfffd;
    } else if (c >= 0xd800 && c < 0xe000) c = 0xfffd;
    if (c < 0x80) out.push(c);
    else if (c < 0x800) out.push(0xc0 | (c >> 6), 0x80 | (c & 63));
    else if (c < 0x10000) out.push(0xe0 | (c >> 12), 0x80 | ((c >> 6) & 63), 0x80 | (c & 63));
    else out.push(0xf0 | (c >> 18), 0x80 | ((c >> 12) & 63), 0x80 | ((c >> 6) & 63), 0x80 | (c & 63));
  }
  return new Uint8Array(out);
}

/** Decodes with the app (Java charsets), which knows every label a site may send: utf-8, gbk, shift_jis... */
export function decodeBytes(bytes, label) {
  return host.decode(toBytes(bytes), label || 'utf-8');
}

class TextEncoder {
  get encoding() {
    return 'utf-8';
  }
  encode(text = '') {
    return utf8Encode(text);
  }
  encodeInto(text, dest) {
    const bytes = utf8Encode(text);
    const n = Math.min(bytes.length, dest.length);
    dest.set(bytes.subarray(0, n));
    return { read: String(text).length, written: n };
  }
}

class TextDecoder {
  constructor(label = 'utf-8', options = {}) {
    this.encoding = String(label).trim().toLowerCase();
    this.fatal = !!options.fatal;
    this.ignoreBOM = !!options.ignoreBOM;
  }
  decode(input) {
    if (input == null) return '';
    let text = decodeBytes(input, this.encoding);
    if (!this.ignoreBOM && text.charCodeAt(0) === 0xfeff) text = text.slice(1);
    return text;
  }
}
g.TextEncoder = TextEncoder;
g.TextDecoder = TextDecoder;

// Timers wait on the host, so a delay really waits (a plugin pacing its requests keeps its pace)
let nextTimer = 1;
const timers = new Map();
function schedule(fn, ms, args, repeat) {
  const id = nextTimer++;
  const delay = Math.max(0, Number(ms) || 0);
  timers.set(id, true);
  const run = () => {
    host.sleep(delay, id).then(
      fired => {
        if (!fired || !timers.has(id)) return;
        if (!repeat) timers.delete(id);
        try {
          typeof fn === 'function' ? fn(...args) : (0, eval)(String(fn));
        } finally {
          if (repeat && timers.has(id)) run();
        }
      },
      () => timers.delete(id),
    );
  };
  run();
  return id;
}
function cancel(id) {
  if (timers.delete(id)) host.cancelSleep(id);
}
g.setTimeout = (fn, ms, ...args) => schedule(fn, ms, args, false);
g.setInterval = (fn, ms, ...args) => schedule(fn, ms, args, true);
g.clearTimeout = cancel;
g.clearInterval = cancel;
g.queueMicrotask = fn => Promise.resolve().then(fn);

const consoleOf = level => (...args) =>
  host.log(level, args.map(a => (typeof a === 'string' ? a : a instanceof Error ? a.stack || String(a) : safeJson(a))).join(' '));
function safeJson(value) {
  try {
    return JSON.stringify(value);
  } catch (e) {
    return String(value);
  }
}
g.console = { log: consoleOf('d'), debug: consoleOf('d'), info: consoleOf('i'), warn: consoleOf('w'), error: consoleOf('e') };

g.crypto = g.crypto || {};
g.crypto.getRandomValues = array => {
  const bytes = host.randomBytes(array.byteLength);
  new Uint8Array(array.buffer, array.byteOffset, array.byteLength).set(bytes);
  return array;
};

class Headers {
  constructor(init) {
    this._map = new Map();
    if (init instanceof Headers) init.forEach((v, k) => this.append(k, v));
    else if (Array.isArray(init)) init.forEach(([k, v]) => this.append(k, v));
    else if (init) Object.keys(init).forEach(k => init[k] != null && this.append(k, init[k]));
  }
  append(name, value) {
    const key = String(name).toLowerCase();
    const prev = this._map.get(key);
    this._map.set(key, prev === undefined ? String(value) : prev + ', ' + value);
  }
  set(name, value) {
    this._map.set(String(name).toLowerCase(), String(value));
  }
  get(name) {
    const v = this._map.get(String(name).toLowerCase());
    return v === undefined ? null : v;
  }
  has(name) {
    return this._map.has(String(name).toLowerCase());
  }
  delete(name) {
    this._map.delete(String(name).toLowerCase());
  }
  forEach(fn, thisArg) {
    for (const [k, v] of this._map) fn.call(thisArg, v, k, this);
  }
  keys() {
    return this._map.keys();
  }
  values() {
    return this._map.values();
  }
  entries() {
    return this._map.entries();
  }
  [Symbol.iterator]() {
    return this._map.entries();
  }
}
g.Headers = Headers;

class Blob {
  constructor(parts = [], options = {}) {
    const chunks = parts.map(p => (p instanceof Blob ? p._bytes : typeof p === 'string' ? utf8Encode(p) : toBytes(p)));
    const size = chunks.reduce((n, c) => n + c.length, 0);
    this._bytes = new Uint8Array(size);
    let o = 0;
    chunks.forEach(c => {
      this._bytes.set(c, o);
      o += c.length;
    });
    this.type = options.type ? String(options.type).toLowerCase() : '';
  }
  get size() {
    return this._bytes.length;
  }
  arrayBuffer() {
    return Promise.resolve(this._bytes.slice().buffer);
  }
  bytes() {
    return Promise.resolve(this._bytes.slice());
  }
  text() {
    return Promise.resolve(decodeBytes(this._bytes, 'utf-8'));
  }
  slice(start, end, type) {
    return new Blob([this._bytes.slice(start, end)], { type });
  }
}
class File extends Blob {
  constructor(parts, name, options = {}) {
    super(parts, options);
    this.name = String(name);
    this.lastModified = options.lastModified || Date.now();
  }
}
g.Blob = Blob;
g.File = File;

class FileReader {
  constructor() {
    this.result = null;
    this.readyState = 0;
  }
  _done(result) {
    this.result = result;
    this.readyState = 2;
    Promise.resolve().then(() => {
      if (this.onload) this.onload({ target: this });
      if (this.onloadend) this.onloadend({ target: this });
    });
  }
  readAsText(blob, encoding) {
    this._done(decodeBytes(blob._bytes, encoding || 'utf-8'));
  }
  readAsDataURL(blob) {
    this._done('data:' + (blob.type || 'application/octet-stream') + ';base64,' + bytesToBase64(blob._bytes));
  }
  readAsArrayBuffer(blob) {
    this._done(blob._bytes.slice().buffer);
  }
  abort() {}
}
g.FileReader = FileReader;

class FormData {
  constructor() {
    this._entries = [];
  }
  append(name, value, filename) {
    this._entries.push([String(name), value instanceof Blob ? value : String(value), filename]);
  }
  set(name, value, filename) {
    this.delete(name);
    this.append(name, value, filename);
  }
  get(name) {
    const e = this._entries.find(x => x[0] === String(name));
    return e ? e[1] : null;
  }
  getAll(name) {
    return this._entries.filter(x => x[0] === String(name)).map(x => x[1]);
  }
  has(name) {
    return this._entries.some(x => x[0] === String(name));
  }
  delete(name) {
    this._entries = this._entries.filter(x => x[0] !== String(name));
  }
  forEach(fn, thisArg) {
    this._entries.forEach(([k, v]) => fn.call(thisArg, v, k, this));
  }
  entries() {
    return this._entries.map(([k, v]) => [k, v])[Symbol.iterator]();
  }
  keys() {
    return this._entries.map(([k]) => k)[Symbol.iterator]();
  }
  values() {
    return this._entries.map(([, v]) => v)[Symbol.iterator]();
  }
  [Symbol.iterator]() {
    return this.entries();
  }
}
g.FormData = FormData;

class AbortSignal {
  constructor() {
    this.aborted = false;
    this.reason = undefined;
    this.onabort = null;
    this._listeners = [];
  }
  addEventListener(type, fn) {
    if (type === 'abort') this._listeners.push(fn);
  }
  removeEventListener(type, fn) {
    this._listeners = this._listeners.filter(l => l !== fn);
  }
  throwIfAborted() {
    if (this.aborted) throw this.reason;
  }
  _abort(reason) {
    if (this.aborted) return;
    this.aborted = true;
    this.reason = reason === undefined ? new DOMException('This operation was aborted', 'AbortError') : reason;
    const event = { type: 'abort', target: this };
    if (this.onabort) this.onabort(event);
    this._listeners.forEach(l => l(event));
  }
  static timeout(ms) {
    const c = new AbortController();
    setTimeout(() => c.abort(new DOMException('The operation timed out.', 'TimeoutError')), ms);
    return c.signal;
  }
}
class AbortController {
  constructor() {
    this.signal = new AbortSignal();
  }
  abort(reason) {
    this.signal._abort(reason);
  }
}
g.AbortSignal = AbortSignal;
g.AbortController = AbortController;

class Response {
  constructor(body, init = {}, meta = {}) {
    this._bytes = body == null ? new Uint8Array(0) : typeof body === 'string' ? utf8Encode(body) : toBytes(body);
    this.status = init.status === undefined ? 200 : init.status;
    this.statusText = init.statusText || '';
    this.headers = new Headers(init.headers);
    this.url = meta.url || '';
    this.redirected = !!meta.redirected;
    this.type = 'basic';
    this.bodyUsed = false;
  }
  get ok() {
    return this.status >= 200 && this.status < 300;
  }
  _charset() {
    const m = /charset=["']?([^;"'\s]+)/i.exec(this.headers.get('content-type') || '');
    return m ? m[1] : 'utf-8';
  }
  _use() {
    this.bodyUsed = true;
    return this._bytes;
  }
  text() {
    return Promise.resolve(decodeBytes(this._use(), this._charset()));
  }
  json() {
    return this.text().then(JSON.parse);
  }
  arrayBuffer() {
    return Promise.resolve(this._use().slice().buffer);
  }
  bytes() {
    return Promise.resolve(this._use().slice());
  }
  blob() {
    return Promise.resolve(new Blob([this._use()], { type: this.headers.get('content-type') || '' }));
  }
  clone() {
    const r = new Response(this._bytes, { status: this.status, statusText: this.statusText, headers: this.headers });
    r.url = this.url;
    r.redirected = this.redirected;
    return r;
  }
}
g.Response = Response;

function bodyOf(body, headers) {
  if (body == null) return null;
  if (typeof body === 'string') return utf8Encode(body);
  if (body instanceof URLSearchParams) {
    if (!headers.has('content-type')) headers.set('content-type', 'application/x-www-form-urlencoded;charset=UTF-8');
    return utf8Encode(body.toString());
  }
  if (body instanceof FormData) {
    const boundary = '----LNReaderFormBoundary' + Math.random().toString(36).slice(2);
    const parts = [];
    body._entries.forEach(([name, value, filename]) => {
      let head = '--' + boundary + '\r\nContent-Disposition: form-data; name="' + name.replace(/"/g, '%22') + '"';
      if (value instanceof Blob) {
        head += '; filename="' + (filename || value.name || 'blob') + '"\r\nContent-Type: ' + (value.type || 'application/octet-stream');
        parts.push(head + '\r\n\r\n', value._bytes, '\r\n');
      } else parts.push(head + '\r\n\r\n' + value + '\r\n');
    });
    parts.push('--' + boundary + '--\r\n');
    headers.set('content-type', 'multipart/form-data; boundary=' + boundary);
    return new Blob(parts)._bytes;
  }
  if (body instanceof Blob) {
    if (body.type && !headers.has('content-type')) headers.set('content-type', body.type);
    return body._bytes;
  }
  return toBytes(body);
}

g.fetch = function fetch(input, init = {}) {
  const url = typeof input === 'string' ? input : input instanceof URL ? input.href : input.url;
  const headers = new Headers(init.headers);
  const method = String(init.method || 'GET').toUpperCase();
  let body;
  try {
    body = bodyOf(init.body, headers);
  } catch (e) {
    return Promise.reject(e);
  }
  const signal = init.signal;
  if (signal && signal.aborted) return Promise.reject(signal.reason);
  const pairs = [];
  headers.forEach((v, k) => pairs.push([k, v]));
  const request = host
    .fetch(String(url), method, JSON.stringify(pairs), body, init.redirect === 'manual')
    .then(result => {
      const meta = JSON.parse(result.meta);
      return new Response(result.body, { status: meta.status, statusText: meta.statusText, headers: meta.headers }, meta);
    }, error => {
      throw new TypeError('Network request failed: ' + (error && error.message ? error.message : error));
    });
  if (!signal) return request;
  return new Promise((resolve, reject) => {
    signal.addEventListener('abort', () => reject(signal.reason));
    request.then(resolve, reject);
  });
};