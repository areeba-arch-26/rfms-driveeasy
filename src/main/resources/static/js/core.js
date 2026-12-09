/* Core helpers: API calls, router, layout, small UI utilities. Every other file builds on this one. */
const App = { user: null, routes: {}, cache: {} };

async function api(path, opts = {}) {
  const init = { method: opts.method || 'GET', credentials: 'same-origin', headers: {} };
  if (opts.form) {
    init.body = opts.form;
  } else if (opts.body !== undefined) {
    init.headers['Content-Type'] = 'application/json';
    init.body = JSON.stringify(opts.body);
  }
  const res = await fetch('/api' + path, init);
  const text = await res.text();
  let data = null;
  if (text) { try { data = JSON.parse(text); } catch (e) { data = text; } }
  if (res.status === 401 && !path.startsWith('/auth/')) {
    App.user = null;
    renderNav();
    location.hash = '#/login';
    throw new Error('Please log in again');
  }
  if (!res.ok) throw new Error((data && data.error) || ('Request failed (' + res.status + ')'));
  return data;
}

/* ---------- formatting ---------- */
const esc = s => String(s ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
const money = n => 'Rs ' + Number(n || 0).toLocaleString('en-PK', { maximumFractionDigits: 0 });
const fmtDT = s => s ? new Date(s).toLocaleString('en-GB', { dateStyle: 'medium', timeStyle: 'short' }) : '-';
const fmtD = s => s ? new Date(s).toLocaleDateString('en-GB', { dateStyle: 'medium' }) : '-';
const apiDT = v => (v && v.length === 16) ? v + ':00' : v;           // datetime-local -> ISO with seconds
const $ = (sel, root = document) => root.querySelector(sel);
const $$ = (sel, root = document) => Array.from(root.querySelectorAll(sel));
const photo = p => '/files/' + esc(p);

const STATUS_COLORS = {
  AVAILABLE: 'success', BOOKED: 'warning', RENTED: 'primary', UNDER_MAINTENANCE: 'danger',
  CONFIRMED: 'info', AWAITING_AGREEMENT: 'warning', PICKED_UP: 'primary', COMPLETED: 'success', CANCELLED: 'secondary',
  PENDING: 'warning', APPROVED: 'success', REJECTED: 'danger', NOT_SUBMITTED: 'secondary',
  OPEN: 'danger', RESOLVED: 'success', SCHEDULED: 'info', IN_PROGRESS: 'warning',
  ASSIGNED: 'info', ON_TRIP: 'primary'
};
const badge = s => `<span class="badge text-bg-${STATUS_COLORS[s] || 'secondary'}">${esc(String(s || '').replace(/_/g, ' '))}</span>`;

/* ---------- toasts and modals ---------- */
function toast(message, type = 'success') {
  const el = document.createElement('div');
  el.className = `toast align-items-center text-bg-${type} border-0`;
  el.innerHTML = `<div class="d-flex"><div class="toast-body">${esc(message)}</div><button class="btn-close btn-close-white me-2 m-auto" data-bs-dismiss="toast"></button></div>`;
  $('#toasts').appendChild(el);
  const t = new bootstrap.Toast(el, { delay: 4500 });
  el.addEventListener('hidden.bs.toast', () => el.remove());
  t.show();
}

function openModal(title, bodyHtml, o = {}) {
  const el = document.createElement('div');
  el.className = 'modal fade';
  el.innerHTML = `<div class="modal-dialog ${o.size || ''}"><div class="modal-content"><form>
    <div class="modal-header"><h5 class="modal-title">${title}</h5><button type="button" class="btn-close" data-bs-dismiss="modal"></button></div>
    <div class="modal-body">${bodyHtml}</div>
    <div class="modal-footer"><button type="button" class="btn btn-light" data-bs-dismiss="modal">Close</button>
    ${o.onSubmit ? `<button class="btn btn-primary" type="submit">${o.submitText || 'Save'}</button>` : ''}</div></form></div></div>`;
  document.body.appendChild(el);
  const m = new bootstrap.Modal(el);
  el.addEventListener('hidden.bs.modal', () => el.remove());
  const form = $('form', el);
  form.addEventListener('submit', async ev => {
    ev.preventDefault();
    if (!o.onSubmit) return;
    const btn = $('button[type=submit]', el);
    btn.disabled = true;
    try { await o.onSubmit(form, m); } catch (e) { toast(e.message, 'danger'); } finally { btn.disabled = false; }
  });
  m.show();
  if (o.onOpen) o.onOpen(el, m);
  return { el, m };
}

const confirmBox = (msg, onYes) => openModal('Please confirm', `<p class="mb-0">${esc(msg)}</p>`,
  { submitText: 'Yes, continue', onSubmit: async (f, m) => { await onYes(); m.hide(); } });

/* ---------- small form builders ---------- */
const field = (label, name, o = {}) => `<div class="${o.col || 'mb-3'}"><label class="form-label">${label}</label>
  <input class="form-control" name="${name}" type="${o.type || 'text'}" value="${esc(o.value ?? '')}" ${o.required ? 'required' : ''} ${o.attrs || ''}></div>`;
const area = (label, name, v = '') => `<div class="mb-3"><label class="form-label">${label}</label><textarea class="form-control" name="${name}" rows="3">${esc(v)}</textarea></div>`;
const select = (label, name, options, o = {}) => `<div class="${o.col || 'mb-3'}"><label class="form-label">${label}</label>
  <select class="form-select" name="${name}" ${o.required ? 'required' : ''}>${o.blank !== undefined ? `<option value="">${esc(o.blank)}</option>` : ''}
  ${options.map(x => `<option value="${esc(x.v)}" ${String(x.v) === String(o.value ?? '') ? 'selected' : ''}>${esc(x.t)}</option>`).join('')}</select></div>`;
const fd = form => Object.fromEntries(new FormData(form).entries());

/* ---------- cached lookups ---------- */
async function getBranches(force) { if (force || !App.cache.branches) App.cache.branches = await api('/branches'); return App.cache.branches; }
async function getCategories(force) { if (force || !App.cache.categories) App.cache.categories = await api('/categories'); return App.cache.categories; }

/* ---------- router ---------- */
function route(path, roles, handler) { App.routes[path] = { roles, handler }; }
function view(html, bind) { const root = $('#app'); root.innerHTML = html; if (bind) bind(root); }
const loading = () => view('<div class="text-center text-muted py-5"><div class="spinner-border"></div></div>');

async function router() {
  const path = (location.hash || '#/').replace(/^#/, '') || '/';
  const r = App.routes[path];
  if (!App.user && path !== '/login' && path !== '/signup') { location.hash = '#/login'; return; }
  if (!r) { location.hash = App.user ? '#/dashboard' : '#/login'; return; }
  if (r.roles && App.user && !r.roles.includes(App.user.role)) { view('<div class="alert alert-warning">You do not have access to this page.</div>'); return; }
  loading();
  try { await r.handler(); } catch (e) { view(`<div class="alert alert-danger">${esc(e.message)}</div>`); }
  renderNav();
}

/* ---------- navigation by role ---------- */
const MENUS = {
  CUSTOMER: [['dashboard', 'Dashboard'], ['search', 'Search & Book'], ['my-bookings', 'My Bookings'], ['documents', 'My Documents'], ['my-complaints', 'Complaints']],
  BRANCH_STAFF: [['dashboard', 'Dashboard'], ['customers', 'Customers'], ['pickups', 'Pickups'], ['returns', 'Returns'], ['bookings', 'Bookings'], ['complaints', 'Complaints']],
  DRIVER: [['dashboard', 'Dashboard'], ['trips', 'My Trips']],
  FLEET_MANAGER: [['dashboard', 'Dashboard'], ['vehicles', 'Vehicles'], ['maintenance', 'Maintenance'], ['assign-drivers', 'Drivers'], ['bookings', 'Bookings'], ['complaints', 'Complaints']],
  ADMIN: [['dashboard', 'Dashboard'], ['branches', 'Branches'], ['users', 'Users'], ['categories', 'Rates'], ['vehicles', 'Vehicles'], ['maintenance', 'Maintenance'],
          ['assign-drivers', 'Drivers'], ['bookings', 'Bookings'], ['customers', 'Customers'], ['complaints', 'Complaints']]
};

function renderNav() {
  const nav = $('#navbar');
  if (!App.user) {
    nav.innerHTML = `<div class="container"><a class="navbar-brand" href="#/login">Drive<span>Easy</span> Rentals</a></div>`;
    return;
  }
  const items = (MENUS[App.user.role] || []).map(([p, t]) =>
    `<li class="nav-item"><a class="nav-link ${location.hash === '#/' + p ? 'active' : ''}" href="#/${p}">${t}</a></li>`).join('');
  nav.innerHTML = `<div class="container">
    <a class="navbar-brand" href="#/dashboard">Drive<span>Easy</span></a>
    <button class="navbar-toggler" data-bs-toggle="collapse" data-bs-target="#navmenu"><span class="navbar-toggler-icon"></span></button>
    <div class="collapse navbar-collapse" id="navmenu">
      <ul class="navbar-nav me-auto">${items}</ul>
      <a class="text-white text-decoration-none me-3 bell" href="#/notifications" title="Notifications">&#128276;<span class="badge rounded-pill bg-danger d-none" id="bell-count"></span></a>
      <span class="navbar-text me-3 small">${esc(App.user.name)} <span class="badge text-bg-secondary">${esc(App.user.role.replace('_', ' '))}</span></span>
      <button class="btn btn-outline-light btn-sm" id="logout-btn">Logout</button>
    </div></div>`;
  $('#logout-btn').onclick = async () => {
    try { await api('/auth/logout', { method: 'POST' }); } catch (e) { /* ignore */ }
    App.user = null; App.cache = {}; location.hash = '#/login'; renderNav();
  };
  refreshBell();
}

async function refreshBell() {
  if (!App.user) return;
  try {
    const r = await api('/notifications/unread-count');
    const b = $('#bell-count');
    if (!b) return;
    b.textContent = r.count;
    b.classList.toggle('d-none', !r.count);
  } catch (e) { /* ignore */ }
}
