const CACHE = "flipqr-v13";
const CORE = ["./","./index.html","./jsqr.js","./qrcode.js","./zxing-reader.js","./zxing_reader.wasm","./libheif.js","./manifest.webmanifest","./icon-192.png","./icon-512.png","./icon-maskable.png"];
self.addEventListener("install", e => {
  e.waitUntil(caches.open(CACHE).then(c => c.addAll(CORE)).then(() => self.skipWaiting()));
});
self.addEventListener("activate", e => {
  e.waitUntil(caches.keys().then(ks => Promise.all(ks.filter(k => k !== CACHE).map(k => caches.delete(k)))).then(() => self.clients.claim()));
});
self.addEventListener("fetch", e => {
  const req = e.request;
  if (req.method !== "GET") return;
  if (req.mode === "navigate") {
    e.respondWith(fetch(req).then(res => {
      try { const c = res.clone(); caches.open(CACHE).then(x => x.put("./index.html", c)); } catch (_) {}
      return res;
    }).catch(() => caches.match("./index.html")));
    return;
  }
  e.respondWith(caches.match(req).then(hit => hit || fetch(req).then(res => {
    try { const c = res.clone(); caches.open(CACHE).then(x => x.put(req, c)); } catch (_) {}
    return res;
  }).catch(() => caches.match("./index.html"))));
});
