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

test('web journeys keep the browser ID across navigations, idle time and tabs', () => {
  const localStorage = storage();
  const requests = [];
  let now = Date.now();
  function visit(page, sessionStorage) {
    const listeners = {};
    const target = { addEventListener: (event, callback) => { listeners[event] = callback; } };
    vm.runInNewContext(code, {
      location: new URL('https://pipandmaple.com/?q=private#private'),
      localStorage, sessionStorage, crypto: webcrypto, window: target,
      Date: class extends Date { static now() { return now; } },
      fetch: async (url, options) => requests.push({ url, ...options }),
      document: {
        currentScript: { dataset: { page } },
        querySelector: () => null,
        querySelectorAll: selector => selector.includes('.apk') ? [target] : [],
      },
    });
    return listeners;
  }
  const tab = storage();
  const home = visit('home', tab);
  home.click();
  home.pagehide();
  visit('privacy', tab).pagehide();
  home.pageshow({ persisted: true });
  now += 30 * 60_000;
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
