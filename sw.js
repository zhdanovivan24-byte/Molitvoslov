// Офлайн-работа: страница и тексты сохраняются при первом открытии
const CACHE = "molitvoslov-v14";
const SHELL = ["./", "index.html", "prayers.js", "cu.js", "meta.js", "path.js", "widgets.js", "manifest.json", "icon-192.png"];
self.addEventListener("install", e => { e.waitUntil(caches.open(CACHE).then(c => c.addAll(SHELL))); self.skipWaiting(); });
self.addEventListener("activate", e => { e.waitUntil(caches.keys().then(ks => Promise.all(ks.filter(k => k !== CACHE).map(k => caches.delete(k))))); self.clients.claim(); });
self.addEventListener("fetch", e => {
  const u = new URL(e.request.url);
  if (e.request.method !== "GET") return;
  if (u.origin === location.origin && /\.json$/.test(u.pathname) && !/manifest/.test(u.pathname)) {
    e.respondWith(caches.open(CACHE).then(c => c.match(e.request).then(r => r || fetch(e.request).then(n => { if (n.ok) c.put(e.request, n.clone()); return n; }))));
    return;
  }
  e.respondWith(fetch(e.request).then(n => { if (n.ok && (u.origin === location.origin || /fonts\.(googleapis|gstatic)\.com$/.test(u.hostname))) caches.open(CACHE).then(c => c.put(e.request, n.clone())); return n; }).catch(() => caches.match(e.request)));
});
