// Run with node --test tools/test_usage.mjs. No requests go to the live project.
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import test from 'node:test';
import vm from 'node:vm';
import { webcrypto } from 'node:crypto';

const code = readFileSync(new URL('../web/usage.js', import.meta.url), 'utf8');
function storage() {
  const values = new Map();
  return { getItem: key => values.get(key) ?? null, setItem: (key, value) => values.set(key, value) };
}

function browser(crypto = webcrypto) {
  const localStorage = storage();
  const requests = [];
  let now = Date.now();
  function visit(page, sessionStorage) {
    const listeners = {};
    const target = { addEventListener: (event, callback) => { listeners[event] = callback; } };
    vm.runInNewContext(code, {
      location: new URL('https://pipandmaple.com/?q=private#private'),
      localStorage, sessionStorage, crypto, window: target,
      Date: class extends Date { static now() { return now; } },
      fetch: async (url, options) => requests.push({ url, ...options }),
      document: {
        currentScript: { dataset: { page } },
        querySelector: selector => selector === 'dialog' ? target : null,
        querySelectorAll: selector => selector.includes('.apk') ? [target] : [],
      },
    });
    return listeners;
  }
  return { visit, requests, advance(ms) { now += ms; } };
}

test('web journeys keep the browser ID across navigations, idle time and tabs', () => {
  const { visit, requests, advance } = browser();
  const tab = storage();
  const home = visit('home', tab);
  home.click();
  home.pagehide();
  visit('privacy', tab).pagehide();
  home.pageshow({ persisted: true });
  advance(30 * 60_000);
  home.click();
  visit('home', storage());
  const events = requests.map(request => {
    assert.equal(request.url, 'https://us.i.posthog.com/i/v0/e/');
    assert.equal(request.credentials, 'omit');
    assert.equal(request.referrerPolicy, 'no-referrer');
    assert(!request.body.includes('private'));
    return JSON.parse(request.body);
  });
  assert.deepEqual(events.map(e => e.event), [
    '$pageview', 'download_clicked', '$pageleave', '$pageview', '$pageleave', '$pageview', 'download_clicked', '$pageview',
  ]);
  assert.deepEqual(events.map(e => e.properties.step), [1, 2, 3, 4, 5, 6, 1, 1]);
  assert.equal(new Set(events.map(e => e.distinct_id)).size, 1);
  assert.equal(new Set(events.map(e => e.properties.$session_id)).size, 3);
  assert(events.every(e => e.properties.$session_id[14] === '7'));
});

test('idle exits do not start sessions; restoring the tab does', () => {
  const { visit, requests, advance } = browser();
  const home = visit('home', storage());
  advance(30 * 60_000);
  home.pagehide();
  assert.equal(requests.length, 1);
  home.pageshow({ persisted: true });
  const events = requests.map(r => JSON.parse(r.body));
  assert.deepEqual(events.map(e => e.event), ['$pageview', '$pageview']);
  assert.notEqual(events[0].properties.$session_id, events[1].properties.$session_id);
});

test('without randomUUID, secure bytes still give a stable browser ID and valid visit IDs', () => {
  const { visit, requests } = browser({ getRandomValues: bytes => webcrypto.getRandomValues(bytes) });
  const tab = storage();
  visit('home', tab);
  visit('terms', tab);
  const [a, b] = requests.map(r => JSON.parse(r.body));
  assert.match(a.distinct_id, /^[\da-f]{8}-[\da-f]{4}-4[\da-f]{3}-[89ab][\da-f]{3}-[\da-f]{12}$/);
  assert.equal(a.distinct_id, b.distinct_id);
  assert.equal(a.properties.$session_id[14], '7');
  assert.equal(a.properties.$session_id, b.properties.$session_id);
});

test('a tour is counted on dialog open, not on a link click', () => {
  const { visit, requests } = browser();
  const home = visit('home', storage());
  home['tour-opened']();
  home.close();
  assert.deepEqual(requests.map(r => JSON.parse(r.body).event), ['$pageview', 'tour_opened', 'tour_closed']);
});
