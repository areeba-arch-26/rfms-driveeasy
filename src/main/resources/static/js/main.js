/* Start-up: find out who is logged in, then run the router. */
route('/', null, async () => { location.hash = App.user ? '#/dashboard' : '#/login'; });

window.addEventListener('hashchange', router);
(async function start() {
  try { App.user = await api('/auth/me'); } catch (e) { App.user = null; }
  renderNav();
  if (!location.hash || location.hash === '#/') location.hash = App.user ? '#/dashboard' : '#/login';
  else router();
  setInterval(refreshBell, 60000);
})();
