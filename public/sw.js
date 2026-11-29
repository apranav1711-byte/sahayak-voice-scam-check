// Minimal service worker so Chrome offers "Install app". Network-first; no offline caching of API calls.
self.addEventListener('install', () => self.skipWaiting());
self.addEventListener('activate', (e) => e.waitUntil(self.clients.claim()));
self.addEventListener('fetch', () => {});
