// Офлайн-работа: страница и тексты сохраняются при первом открытии.
// Библия хранится в отдельном кэше со своей версией: обновление страницы его не стирает,
// старый набор удаляет сама страница только после полной загрузки нового.
const CACHE = "molitvoslov-v25";
const BIBLE_CACHE = "molitvoslov-bible-2";
const BIBLE = /\/(nt|ot|nc)\.json$/;
const SHELL = ["./", "index.html", "prayers.js", "cu.js", "meta.js", "path.js", "widgets.js", "packs.js", "manifest.json", "icon-192.png", "fonts/fonts.css"];
// Небольшие тексты разделов сохраняются заранее, чтобы без интернета открывался любой раздел, а не только уже открытый
const DATA = ["rules", "akathists", "lessons", "sprosit", "temy", "icons", "memo-nikolski", "saints2027", "readings2027", "kalendar-2026-12"].map(n => "data/" + n + ".json");
// Пакеты молитв (data/pack-*.json) хранятся в своём кэше: сначала сохранённое, без него сеть
const PACK_CACHE = "molitvoslov-packs-1", PACK = /\/data\/pack-[\w-]+\.json$/;
self.addEventListener("install", e => { e.waitUntil(caches.open(CACHE).then(c => c.addAll(SHELL).then(() => c.addAll(DATA).catch(() => {})))); self.skipWaiting(); });
// При первом переходе на отдельный кэш переносим уже скачанные части Библии из старого кэша страницы
async function moveBible(ks){ const b = await caches.open(BIBLE_CACHE);
  for (const k of ks) { if (k === CACHE || k.startsWith("molitvoslov-bible-")) continue; const c = await caches.open(k);
    for (const r of await c.keys()) if (BIBLE.test(new URL(r.url).pathname) && !(await b.match(r, { ignoreSearch: true }))) { const v = await c.match(r); if (v) await b.put(r, v); } } }
self.addEventListener("activate", e => { e.waitUntil(caches.keys().then(async ks => { try { await moveBible(ks); } catch (x) {} return Promise.all(ks.filter(k => k !== CACHE && !k.startsWith("molitvoslov-bible-") && !k.startsWith("molitvoslov-packs-")).map(k => caches.delete(k))); })); self.clients.claim(); });
self.addEventListener("fetch", e => {
  const u = new URL(e.request.url);
  if (e.request.method !== "GET") return;
  if (u.origin === location.origin && BIBLE.test(u.pathname)) {
    // текущий набор Библии, иначе сеть (и сохранить), без сети — любой прежний набор
    e.respondWith(caches.open(BIBLE_CACHE).then(c => c.match(e.request, { ignoreSearch: true }).then(r => r || fetch(e.request).then(n => { if (n.ok) c.put(e.request, n.clone()); return n; }).catch(() => caches.match(e.request, { ignoreSearch: true })))));
    return;
  }
  if (u.origin === location.origin && PACK.test(u.pathname)) {
    e.respondWith(caches.open(PACK_CACHE).then(c => c.match(e.request, { ignoreSearch: true }).then(r => r || fetch(e.request).then(n => { if (n.ok) c.put(e.request, n.clone()); return n; }))));
    return;
  }
  if (u.origin === location.origin && /\.json$/.test(u.pathname) && !/manifest/.test(u.pathname)) {
    e.respondWith(caches.open(CACHE).then(c => c.match(e.request).then(r => r || fetch(e.request).then(n => { if (n.ok) c.put(e.request, n.clone()); return n; }))));
    return;
  }
  e.respondWith(fetch(e.request).then(n => { if (n.ok && (u.origin === location.origin || /fonts\.(googleapis|gstatic)\.com$/.test(u.hostname))) caches.open(CACHE).then(c => c.put(e.request, n.clone())); return n; }).catch(() => caches.match(e.request)));
});
