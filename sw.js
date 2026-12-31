// Офлайн-работа сайта.
// 1) Оболочка и тексты разделов сохраняются при установке (CACHE, меняется с каждой версией).
// 2) Библия хранится в отдельном кэше со своей версией: обновление страницы его не стирает,
//    старый набор удаляет сама страница только после полной загрузки нового.
// 3) Пакеты молитв, иконы, картинки уроков и шрифты докачиваются в фоне после открытия страницы
//    по списку offline.json; у каждого файла там отпечаток, и изменённый файл скачивается заново,
//    а старая копия служит, пока новая не сохранена.
// Удаляются только собственные кэши приложения (имена начинаются с «molitvoslov-»): на том же адресе GitHub Pages могут быть другие сайты.
const CACHE = "molitvoslov-v53";
const BIBLE_CACHE = "molitvoslov-bible-2";
const PACK_CACHE = "molitvoslov-packs-1", MEDIA_CACHE = "molitvoslov-media-1";
const OWN = k => k.startsWith("molitvoslov-");
const KEEP = [CACHE, BIBLE_CACHE, PACK_CACHE, MEDIA_CACHE];
const BIBLE = /\/(nt|ot|nc)\.json$/;
const PACK = /\/data\/pack-[\w-]+\.json$/;
const MEDIA = /\/(icons\/[\w.-]+\.(jpg|png)|otkrytki\/[\w.-]+\.jpg|lessons\/[\w.-]+\.(jpg|png|svg)|fonts\/[\w./-]+\.(woff2|otf))$/;
const SHELL = ["./", "index.html", "prayers.js", "cu.js", "meta.js", "path.js", "widgets.js", "packs.js", "manifest.json", "icon-192.png", "fonts/fonts.css"];
// Небольшие тексты разделов сохраняются заранее, чтобы без интернета открывался любой раздел, а не только уже открытый
const DATA = ["rules", "akathists", "lessons", "sprosit", "temy", "icons", "otkrytki", "memo-nikolski", "saints2027", "saints2028", "readings2027", "readings2028", "post-dni2028", "kalendar-2026-12"].map(n => "data/" + n + ".json");

self.addEventListener("install", e => {
  e.waitUntil(Promise.all([caches.open(CACHE).then(c => c.addAll(SHELL).then(() => Promise.all(DATA.map(u => c.add(new Request(u, { cache: "no-cache" })).catch(() => {}))))), // сбой одного текста не ломает остальные
    // Акафисты связаны с кнопками у икон: новый пакет нужен сразу вместе со страницей, а не после фоновой докачки
    caches.open(PACK_CACHE).then(c => c.add(new Request("data/pack-akathists.json", { cache: "no-cache" }))).catch(() => {})]));
  self.skipWaiting();
});
// При первом переходе на отдельный кэш переносим уже скачанные части Библии из прежних кэшей самого приложения
async function moveBible(ks){ const b = await caches.open(BIBLE_CACHE);
  for (const k of ks) { if (!OWN(k) || KEEP.includes(k) || k.startsWith("molitvoslov-bible-")) continue; const c = await caches.open(k);
    for (const r of await c.keys()) if (BIBLE.test(new URL(r.url).pathname) && !(await b.match(r, { ignoreSearch: true }))) { const v = await c.match(r); if (v) await b.put(r, v); } } }
self.addEventListener("activate", e => { e.waitUntil(caches.keys().then(async ks => { try { await moveBible(ks); } catch (x) {}
  return Promise.all(ks.filter(k => OWN(k) && !KEEP.includes(k) && !k.startsWith("molitvoslov-bible-")).map(k => caches.delete(k))); })); self.clients.claim(); });

// Копия файла в любом кэше самого приложения: файл находится, в какой бы кэш его ни положила установка или фоновая докачка
async function anyOwn(req){ for (const k of await caches.keys()) if (OWN(k)) { const r = await (await caches.open(k)).match(req, { ignoreSearch: true }); if (r) return r; } return null; }
// Сначала сохранённое (в своём кэше, затем в любом своём), без него сеть (и сохранить), без сети — любая своя копия
const cacheFirst = (name, req) => caches.open(name).then(async c => {
  const r = (await c.match(req, { ignoreSearch: true })) || (await anyOwn(req)); if (r) return r;
  try { const n = await fetch(req); if (n.ok) c.put(req, n.clone()); return n; } catch (x) { return (await anyOwn(req)) || Response.error(); } });
self.addEventListener("fetch", e => {
  const u = new URL(e.request.url);
  if (e.request.method !== "GET") return;
  const own = u.origin === location.origin;
  // Файлы Android-приложения качает сам браузер, мимо этого обработчика: не сохраняем их и не отдаём старую копию вместо новой
  if (own && /\.(apk|mp4)$/i.test(u.pathname)) return; // живые открытки (видео) тоже: большие, браузер берёт их сам
  if (own && BIBLE.test(u.pathname)) {
    // текущий набор Библии, иначе сеть (и сохранить), без сети — прежний набор самого приложения
    e.respondWith(caches.open(BIBLE_CACHE).then(c => c.match(e.request, { ignoreSearch: true }).then(r => r || fetch(e.request).then(n => { if (n.ok) c.put(e.request, n.clone()); return n; }).catch(async () => {
      for (const k of await caches.keys()) if (k.startsWith("molitvoslov-bible-")) { const r = await (await caches.open(k)).match(e.request, { ignoreSearch: true }); if (r) return r; }
      return Response.error(); }))));
    return;
  }
  if (own && PACK.test(u.pathname)) { e.respondWith(cacheFirst(PACK_CACHE, e.request)); return; }
  if (own && MEDIA.test(u.pathname)) { e.respondWith(cacheFirst(MEDIA_CACHE, e.request)); return; }
  if (own && /\.json$/.test(u.pathname) && !/manifest|offline\.json|version\.json/.test(u.pathname)) { e.respondWith(cacheFirst(CACHE, e.request)); return; }
  e.respondWith(fetch(e.request).then(n => { if (n.ok && own && !/offline\.json|version\.json/.test(u.pathname)) caches.open(CACHE).then(c => c.put(e.request, n.clone())); return n; })
    .catch(() => caches.open(CACHE).then(c => c.match(e.request)).then(r => r || anyOwn(e.request)).then(r => r || Response.error())));
});

// Фоновая докачка по списку offline.json: страница присылает «fill» после загрузки.
// Каждый файл отдельно: ошибка одного не мешает другим; пропущенное докачается при следующем открытии.
let filling = null;
async function fill(){
  const r = await fetch("offline.json", { cache: "no-cache" }); if (!r.ok) return;
  const L = await r.json(), todo = [];
  for (const [path, h] of L.files) {
    const name = PACK.test("/" + path) ? PACK_CACHE : MEDIA_CACHE, c = await caches.open(name), old = await c.match(path, { ignoreSearch: true });
    if (!old || old.headers.get("X-Lampada-Hash") !== h) todo.push([c, path, h]);
  }
  let i = 0;
  const worker = async () => { while (i < todo.length) { const [c, path, h] = todo[i++];
    try { const n = await fetch(path, { cache: "no-cache" }); if (!n.ok) continue;
      const hd = new Headers(n.headers); hd.set("X-Lampada-Hash", h);
      await c.put(path, new Response(await n.blob(), { status: 200, headers: hd })); } catch (x) {} } };
  await Promise.all([worker(), worker(), worker(), worker()]);
}
// После докачки страница узнаёт об этом и обновляет строку «Без интернета» в Настройках
const tell = () => self.clients.matchAll().then(cs => cs.forEach(c => c.postMessage("filled"))).catch(() => {});
self.addEventListener("message", e => { if (e.data === "fill") { if (!filling) filling = fill().catch(() => {}).finally(() => { filling = null; tell(); }); e.waitUntil(filling); } });
