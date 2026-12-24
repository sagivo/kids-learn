// Keep the Git-connected Pages deployment as the single source for the site.
const origin = 'little-grove-6rq.pages.dev';

export default {
  async fetch(request) {
    const url = new URL(request.url);
    if (url.hostname !== 'pipandmaple.com' || url.protocol !== 'https:') {
      url.hostname = 'pipandmaple.com';
      url.protocol = 'https:';
      return Response.redirect(url, 308);
    }
    if (!['GET', 'HEAD'].includes(request.method)) {
      return new Response(null, { status: 405, headers: { Allow: 'GET, HEAD' } });
    }
    url.hostname = origin;
    const response = await fetch(url, { method: request.method, headers: request.headers, redirect: 'manual' });
    const location = response.headers.get('Location');
    if (location && response.status >= 300 && response.status < 400) {
      const target = new URL(location, url);
      if (target.hostname === origin) {
        target.hostname = 'pipandmaple.com';
        return Response.redirect(target, response.status);
      }
    }
    return response;
  },
};
