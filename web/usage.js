// Keep this public PostHog project token and event fields in sync with UsageDelivery.kt.
(() => {
  if (location.origin !== 'https://pipandmaple.com') return;
  const token = 'phc_AFbVaNT753YUMx68BQb4Lrwc3o67ddobXWYySgEQ6ehL';
  const page = document.currentScript.dataset.page;
  const pathname = page === 'home' ? '/' : `/${page}`;
  let visitor, session;
  try {
    visitor = localStorage.getItem('pm.visitor');
    if (!visitor) {
      visitor = crypto.randomUUID();
      localStorage.setItem('pm.visitor', visitor);
    }
    session = JSON.parse(sessionStorage.getItem('pm.session'));
  } catch {
    // When storage is blocked, don't fingerprint the browser to recover its ID.
    visitor ||= crypto.randomUUID();
  }

  function capture(event, feature) {
    const now = Date.now();
    if (!session || now < session.last || now - session.last >= 30 * 60_000 || now - session.start >= 86_400_000) {
      // PostHog session IDs are UUIDv7: 48 timestamp bits, version 7, random tail.
      const time = now.toString(16).padStart(12, '0');
      const id = `${time.slice(0, 8)}-${time.slice(8)}-7${crypto.randomUUID().slice(15)}`;
      session = { id, start: now, step: 0 };
    }
    session.last = now;
    session.step++;
    try { sessionStorage.setItem('pm.session', JSON.stringify(session)); } catch { /* In memory only. */ }
    fetch('https://us.i.posthog.com/i/v0/e/', {
      method: 'POST', keepalive: true, credentials: 'omit', referrerPolicy: 'no-referrer',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        api_key: token, event, distinct_id: visitor, timestamp: new Date(now).toISOString(),
        properties: {
          $current_url: location.origin + pathname, $pathname: pathname, $host: location.host,
          platform: 'web', page, feature, $session_id: session.id, step: session.step,
          $geoip_disable: true, $ip: '127.0.0.1',
        },
      }),
    }).catch(() => {}); // Downloads and navigation never depend on analytics.
  }

  capture('$pageview');
  window.addEventListener('pagehide', () => capture('$pageleave'));
  window.addEventListener('pageshow', event => {
    if (!event.persisted) return;
    // A page restored from the back-forward cache has a stale in-memory step.
    try { session = JSON.parse(sessionStorage.getItem('pm.session')); } catch { /* In memory only. */ }
    capture('$pageview');
  });
  for (const link of document.querySelectorAll('a[href$=".apk"]')) {
    link.addEventListener('click', () => capture('download_clicked', 'android'));
  }
  for (const button of document.querySelectorAll('.subjects button')) {
    button.addEventListener('click', () => capture('subject_viewed', button.getAttribute('aria-controls')));
  }
  for (const button of document.querySelectorAll('.languages button')) {
    button.addEventListener('click', () => {
      if (button.getAttribute('aria-pressed') === 'true') capture('audio_preview_selected', button.lang);
    });
  }
  for (const link of document.querySelectorAll('.tour, .examples article a')) {
    link.addEventListener('click', () => capture('tour_opened'));
  }
  document.querySelector('dialog')?.addEventListener('close', () => capture('tour_closed'));
  document.querySelector('#install')?.addEventListener('toggle', event => {
    if (event.target.open) capture('install_instructions_viewed');
  });
})();
