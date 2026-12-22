// Adapted from LNReader src/plugins/helpers/pluginError.ts (MIT, Copyright (c) 2021 Rajarshee Chatterjee)
export const PluginError = {
  Captcha: 'Captcha error, please open in webview',
  Cloudflare: 'Cloudflare is blocking requests. Try again later.',
  RateLimited: 'Too many requests (429). Please try again later.',
  NotFound: 'Content not found (404), it may have been removed from this source.',
  NovelNotFound: 'Novel not found (404), it may have been removed from this source.',
  ChapterNotFound: 'Chapter not found (404), it may have been removed from this source.',
  AuthRequired: 'Authentication required. Please log in via WebView.',
  EmptyContent: 'No readable content was found.',
  InvalidResponse: 'Invalid response from source.',
  NetworkError: 'Could not reach site, please try to open in webview.',
};

const CODES = Object.keys(PluginError).map(k => PluginError[k]);

const STATUS_TO_CODE = {
  401: PluginError.AuthRequired,
  403: PluginError.Cloudflare,
  404: PluginError.NotFound,
  429: PluginError.RateLimited,
  503: PluginError.Cloudflare,
};

const CHALLENGE_TITLES = [
  'bot verification',
  'you are being redirected...',
  'un instant...',
  'one moment...',
  'just a moment...',
  'redirecting...',
  'attention required! | cloudflare',
];

function hostnameBase(url) {
  const match = url.match(/^https?:\/\/([^/?#]+)/i);
  const host = (match ? match[1] : '').toLowerCase().replace(/^www\./, '');
  if (!host) return '';
  const parts = host.split('.');
  if (parts.length > 1) parts.pop();
  return parts.join('.');
}

export function createPluginError(code, options) {
  const error = new Error((options && options.message) || code);
  error.name = 'PluginError';
  error.code = code;
  if (options && options.status !== undefined) error.status = options.status;
  if (options && options.url) error.url = options.url;
  return error;
}

export function httpError(status, message, url) {
  const code = STATUS_TO_CODE[status] || PluginError.NetworkError;
  const fallback =
    code === PluginError.NetworkError && status ? 'Could not reach site (' + status + '), please try to open in webview.' : code;
  return createPluginError(code, { status, message: message || fallback, url });
}

export function checkResponse(response, options) {
  if (response.ok || (options && options.search && response.status === 404)) return response;
  if (response.status === 404 && options && options.notFoundCode) {
    throw createPluginError(options.notFoundCode, { status: response.status, message: options.message, url: response.url || undefined });
  }
  throw httpError(response.status, options && options.message, response.url || undefined);
}

export function isChallengeHtml(html, requestUrl, responseUrl) {
  if (requestUrl && responseUrl) {
    const a = hostnameBase(requestUrl);
    const b = hostnameBase(responseUrl);
    if (a && b && a !== b) return true;
  }
  const m = html.match(/<title[^>]*>([^<]*)<\/title>/i);
  const title = m ? m[1].trim().toLowerCase() : '';
  if (!title) return false;
  return CHALLENGE_TITLES.indexOf(title) !== -1 || /\bcloudflare\b/i.test(title);
}

export function assertNoChallenge(html, requestUrl, responseUrl, message) {
  if (isChallengeHtml(html, requestUrl, responseUrl)) {
    throw createPluginError(PluginError.Captcha, { status: 403, message, url: responseUrl || requestUrl });
  }
}

export function isPluginError(error) {
  return error instanceof Error && typeof error.code === 'string' && CODES.indexOf(error.code) !== -1;
}