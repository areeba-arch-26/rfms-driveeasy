/* Customer pages: search and book, my bookings, documents, complaints. */

/* ---------- Requirement 5: search with live availability ---------- */
route('/search', ['CUSTOMER'], async () => {
  const [branches, categories, me] = await Promise.all([getBranches(), getCategories(), api('/customers/me')]);
  const cities = [...new Set(branches.map(b => b.city))];
  const pad = n => String(n).padStart(2, '0');
  const local = d => `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`;
  const now = new Date(); now.setMinutes(0); now.setHours(now.getHours() + 2);
  const later = new Date(now.getTime() + 3 * 86400000);
  const warn = me.blacklisted ? '<div class="alert alert-danger">Your account is blacklisted. You cannot book.</div>'
    : me.verificationStatus !== 'APPROVED' ? `<div class="alert alert-warning">Your documents are <strong>${esc(me.verificationStatus.replace('_', ' '))}</strong>. You can search, but booking needs approved CNIC and licence. <a href="#/documents">Open My Documents</a></div>` : '';
  view(`${warn}<div class="card mb-4"><div class="card-body"><form id="search-form" class="row g-2 align-items-end">
      ${select('City', 'city', cities.map(c => ({ v: c, t: c })), { blank: 'Any city', col: 'col-md-2' })}
      ${select('Branch', 'branchId', branches.map(b => ({ v: b.id, t: b.name })), { blank: 'Any branch', col: 'col-md-3' })}
      ${select('Category', 'categoryId', categories.map(c => ({ v: c.id, t: c.name })), { blank: 'Any category', col: 'col-md-2' })}
      ${select('Transmission', 'transmission', [{ v: 'MANUAL', t: 'Manual' }, { v: 'AUTOMATIC', t: 'Automatic' }], { blank: 'Any', col: 'col-md-2' })}
      ${field('Max price / day', 'maxPrice', { type: 'number', col: 'col-md-3', attrs: 'min="0" step="500"' })}
      ${field('Pickup', 'from', { type: 'datetime-local', value: local(now), required: true, col: 'col-md-3' })}
      ${field('Return', 'to', { type: 'datetime-local', value: local(later), required: true, col: 'col-md-3' })}
      <div class="col-md-3 mb-3"><div class="form-check"><input class="form-check-input" type="checkbox" name="withDriver" id="wd"><label class="form-check-label" for="wd">With a driver</label></div></div>
      <div class="col-md-3 mb-3"><button class="btn btn-primary w-100">Search available vehicles</button></div>
    </form></div></div><div id="results"></div>`, root => {
    const run = async ev => {
      if (ev) ev.preventDefault();
      const f = fd($('#search-form', root));
      const q = new URLSearchParams();
      ['city', 'branchId', 'categoryId', 'transmission', 'maxPrice'].forEach(k => { if (f[k]) q.set(k, f[k]); });
      q.set('from', apiDT(f.from)); q.set('to', apiDT(f.to)); q.set('withDriver', f.withDriver ? 'true' : 'false');
      $('#results', root).innerHTML = '<div class="text-center py-4"><div class="spinner-border"></div></div>';
      try {
        const list = await api('/vehicles/search?' + q.toString());
        const html = list.length ? `<div class="row g-3">${list.map(x => vehicleCard(x)).join('')}</div>` : '<div class="alert alert-info">No vehicle is available for these filters and dates.</div>';
        $('#results', root).innerHTML = `<p class="text-muted">${list.length} vehicle(s) available, ${list.length ? list[0].days : ''} day(s) billed</p>` + html;
        $$('[data-book]', root).forEach(b => b.onclick = () => bookModal(list.find(x => String(x.vehicle.id) === b.dataset.book), f, branches));
      } catch (e) { $('#results', root).innerHTML = `<div class="alert alert-danger">${esc(e.message)}</div>`; }
    };
    $('#search-form', root).onsubmit = run;
    run();
  });
});

function vehicleCard(x) {
  const v = x.vehicle;
  return `<div class="col-md-4"><div class="card h-100">
    <div class="vehicle-photo">${v.photos.length ? `<img src="${photo(v.photos[0])}" alt="">` : '&#128663;'}</div>
    <div class="card-body">
      <h6 class="mb-0">${esc(v.make)} ${esc(v.model)} <small class="text-muted">${esc(v.modelYear || '')}</small></h6>
      <div class="small text-muted mb-2">${esc(v.categoryName)} &middot; ${esc(v.transmission)} &middot; ${esc(v.fuelType)}<br>${esc(v.branchName)}, ${esc(v.city)}</div>
      ${v.driverOnly ? '<span class="badge text-bg-warning mb-2">Driver only</span>' : ''}
      <div class="d-flex justify-content-between"><span>${money(v.dailyRate)} / day</span><strong>${money(x.estimatedRent)}</strong></div>
      <div class="small text-muted">Security deposit ${money(x.depositAmount)}</div>
    </div>
    <div class="card-footer bg-white border-0"><button class="btn btn-primary w-100" data-book="${v.id}">Book</button></div></div></div>`;
}

function bookModal(x, f, branches) {
  const v = x.vehicle;
  const withDriver = !!f.withDriver || v.driverOnly;
  openModal('Book ' + esc(v.make + ' ' + v.model), `
    <p class="mb-2"><strong>${esc(v.registrationNo)}</strong> &middot; ${esc(v.branchName)}</p>
    <p class="small text-muted">${fmtDT(f.from)} to ${fmtDT(f.to)} &middot; ${withDriver ? 'With a driver' : 'Self-drive'}</p>
    ${select('Return to branch (different branch adds a fee)', 'returnBranchId', branches.map(b => ({ v: b.id, t: b.name + (b.id === v.branchId ? ' (same branch)' : '') })), { value: v.branchId })}
    ${select('Payment method for the security deposit (simulated)', 'paymentMethod', [{ v: 'CARD', t: 'Card' }, { v: 'EASYPAISA', t: 'Easypaisa' }, { v: 'JAZZCASH', t: 'JazzCash' }])}
    <div class="alert alert-light border mb-0">Estimated rent <strong>${money(x.estimatedRent)}</strong><br>Deposit to pay now <strong>${money(x.depositAmount)}</strong>
    <div class="small text-muted">The final bill is deducted from the deposit and the rest is refunded.</div></div>`,
    { submitText: 'Pay deposit and confirm', onSubmit: async (form, m) => {
      const b = fd(form);
      await api('/bookings', { method: 'POST', body: { vehicleId: v.id, startAt: apiDT(f.from), endAt: apiDT(f.to), withDriver,
        returnBranchId: Number(b.returnBranchId), paymentMethod: b.paymentMethod } });
      m.hide(); toast('Booking confirmed. Deposit paid (simulated).'); refreshBell(); location.hash = '#/my-bookings';
    } });
}

/* ---------- my bookings ---------- */
route('/my-bookings', ['CUSTOMER'], async () => {
  const list = await api('/bookings/mine');
  view(`<h4 class="mb-3">My bookings</h4>${list.length ? '' : '<div class="alert alert-info">No bookings yet. <a href="#/search">Find a vehicle</a></div>'}
    <div class="row g-3">${list.map(b => `<div class="col-lg-6"><div class="card"><div class="card-body">
      <div class="d-flex justify-content-between"><h6>#${b.id} &middot; ${esc(b.vehicleName)}</h6>${badge(b.status)}</div>
      <div class="small text-muted mb-2">${fmtDT(b.startAt)} &rarr; ${fmtDT(b.endAt)}<br>${esc(b.pickupBranch)} &rarr; ${esc(b.returnBranch)} &middot; ${b.withDriver ? 'With driver' + (b.driverName ? ': ' + esc(b.driverName) : ' (driver not assigned yet)') : 'Self-drive'}</div>
      <div class="small mb-2">Estimated rent ${money(b.estimatedRent)} &middot; Deposit ${money(b.depositAmount)}
        ${b.lateHours ? `<span class="badge text-bg-danger ms-1">Late ${b.lateHours} h</span>` : ''}</div>
      <div class="d-flex flex-wrap gap-2">
        ${b.agreementPending ? `<button class="btn btn-sm btn-warning" data-agree="${b.id}">Review &amp; accept agreement</button>` : ''}
        ${b.canCancel ? `<button class="btn btn-sm btn-outline-danger" data-cancel="${b.id}">Cancel</button>` : ''}
        ${['PICKED_UP', 'COMPLETED', 'AWAITING_AGREEMENT'].includes(b.status) ? `<button class="btn btn-sm btn-outline-secondary" data-report="${b.id}">Condition report</button>` : ''}
        ${b.hasInvoice ? `<button class="btn btn-sm btn-outline-primary" data-invoice="${b.id}">Invoice</button>` : ''}
        ${b.status === 'COMPLETED' && !b.hasFeedback ? `<button class="btn btn-sm btn-outline-success" data-rate="${b.id}">Rate this rental</button>` : ''}
      </div></div></div></div>`).join('')}</div>`, root => {
    $$('[data-cancel]', root).forEach(el => el.onclick = () => confirmBox('Cancel this booking? A deposit refund is made (20% is kept if pickup is less than 24 hours away).',
      async () => { await api(`/bookings/${el.dataset.cancel}/cancel`, { method: 'POST' }); toast('Booking cancelled'); router(); }));
    $$('[data-agree]', root).forEach(el => el.onclick = () => agreementModal(el.dataset.agree));
    $$('[data-invoice]', root).forEach(el => el.onclick = () => invoiceModal(el.dataset.invoice));
    $$('[data-report]', root).forEach(el => el.onclick = () => conditionModal(el.dataset.report));
    $$('[data-rate]', root).forEach(el => el.onclick = () => rateModal(el.dataset.rate));
  });
});

async function agreementModal(id) {
  const a = await api(`/rentals/${id}/agreement`);
  openModal('Digital rental agreement', `<pre class="terms">${esc(a.terms)}</pre>
    <div class="form-check"><input class="form-check-input" type="checkbox" required id="agree-box"><label class="form-check-label" for="agree-box">I have read and accept these terms for booking #${id}</label></div>`,
    { submitText: 'Accept and start rental', onSubmit: async (f, m) => {
      await api(`/rentals/${id}/agreement/accept`, { method: 'POST' });
      m.hide(); toast('Agreement accepted. Your rental has started.'); router();
    } });
}

async function conditionModal(id) {
  const list = await api(`/rentals/${id}/inspections`);
  openModal('Condition report', list.length ? list.map(i => `<h6>${esc(i.type)} inspection <small class="text-muted">${fmtDT(i.createdAt)}</small></h6>
    <p class="small mb-1">Fuel ${i.fuelLevelPercent}% &middot; Odometer ${i.odometer} km ${i.notes ? '&middot; ' + esc(i.notes) : ''}</p>
    ${i.damages.length ? `<ul class="small">${i.damages.map(d => `<li>${esc(d.description)} (${money(d.cost)})</li>`).join('')}</ul>` : ''}
    <div class="d-flex flex-wrap gap-2 mb-3">${i.photos.map(p => `<a href="${photo(p)}" target="_blank"><img class="thumb" src="${photo(p)}"></a>`).join('') || '<span class="text-muted small">No photos</span>'}</div>`).join('') : '<p>No inspection recorded yet.</p>', { size: 'modal-lg' });
}

async function invoiceModal(bookingId) {
  const i = await api('/invoices/booking/' + bookingId);
  showInvoice(i);
}

function showInvoice(i) {
  openModal('Invoice ' + esc(i.invoiceNumber), `<div id="invoice-print">
    <div class="d-flex justify-content-between"><div><strong>DriveEasy Rentals</strong><br><span class="small text-muted">Car Rental &amp; Fleet Management</span></div>
    <div class="text-end small">Invoice ${esc(i.invoiceNumber)}<br>${fmtDT(i.issuedAt)}</div></div><hr>
    <p class="small mb-2">Customer: <strong>${esc(i.customerName)}</strong><br>Vehicle: ${esc(i.vehicle)}<br>Booked: ${fmtDT(i.startAt)} to ${fmtDT(i.endAt)}<br>Returned: ${fmtDT(i.returnedAt)}</p>
    <table class="table table-sm"><thead><tr><th>Description</th><th class="text-end">Amount</th></tr></thead><tbody>
      ${i.lines.map(l => `<tr><td>${esc(l.description)}</td><td class="text-end">${money(l.amount)}</td></tr>`).join('')}
      <tr class="table-light"><th>Total bill</th><th class="text-end">${money(i.subtotal)}</th></tr>
      <tr><td>Security deposit paid</td><td class="text-end">${money(i.depositPaid)}</td></tr>
      <tr><td>Deducted from deposit</td><td class="text-end">- ${money(i.depositApplied)}</td></tr>
      ${i.refundAmount > 0 ? `<tr class="table-success"><th>Refund to customer</th><th class="text-end">${money(i.refundAmount)}</th></tr>` : ''}
      ${i.balanceDue > 0 ? `<tr class="table-warning"><th>Balance paid at counter</th><th class="text-end">${money(i.balanceDue)}</th></tr>` : ''}
    </tbody></table></div>
    <button type="button" class="btn btn-outline-secondary btn-sm no-print" onclick="window.print()">Print invoice</button>`, { size: 'modal-lg' });
}

function rateModal(bookingId) {
  openModal('Rate your rental', `${select('Rating', 'rating', [5, 4, 3, 2, 1].map(n => ({ v: n, t: '\u2605'.repeat(n) + ' (' + n + ')' })))}
    ${area('Comment (optional)', 'comment')}`, { submitText: 'Submit', onSubmit: async (f, m) => {
      const d = fd(f);
      await api('/feedback', { method: 'POST', body: { bookingId: Number(bookingId), rating: Number(d.rating), comment: d.comment } });
      m.hide(); toast('Thank you for your feedback'); router();
    } });
}

/* ---------- Requirement 3: documents ---------- */
route('/documents', ['CUSTOMER'], async () => {
  const c = await api('/customers/me');
  const locked = c.verificationStatus === 'PENDING';
  const img = (p, t) => p ? `<div class="me-3"><div class="small text-muted">${t}</div><a href="${photo(p)}" target="_blank"><img class="thumb" src="${photo(p)}"></a></div>` : '';
  view(`<h4 class="mb-3">My documents</h4>
    <div class="card mb-3"><div class="card-body">
      <p class="mb-1">Status: ${badge(c.verificationStatus)} ${c.blacklisted ? '<span class="badge text-bg-dark">Blacklisted</span>' : ''}</p>
      ${c.rejectionReason ? `<div class="alert alert-danger py-2">Rejected: ${esc(c.rejectionReason)}</div>` : ''}
      ${c.age !== null && c.age < 21 ? '<div class="alert alert-info py-2">You are under 21, so you can only book vehicles with a driver.</div>' : ''}
      <div class="d-flex">${img(c.cnicImage, 'CNIC')}${img(c.licenseImage, 'Driving licence')}</div>
    </div></div>
    <div class="card"><div class="card-body"><form id="doc-form" class="row">
      ${field('CNIC number (13 digits)', 'cnicNumber', { value: c.cnicNumber, required: true, col: 'col-md-6 mb-3', attrs: 'pattern="[0-9-]{13,15}"' })}
      ${field('Driving licence number', 'licenseNumber', { value: c.licenseNumber, required: true, col: 'col-md-6 mb-3' })}
      ${field('Licence expiry date', 'licenseExpiry', { type: 'date', value: c.licenseExpiry, required: true, col: 'col-md-6 mb-3' })}
      ${field('Date of birth', 'dateOfBirth', { type: 'date', value: c.dateOfBirth, required: true, col: 'col-md-6 mb-3' })}
      ${field('CNIC photo', 'cnicImage', { type: 'file', col: 'col-md-6 mb-3', attrs: 'accept="image/*"' })}
      ${field('Driving licence photo', 'licenseImage', { type: 'file', col: 'col-md-6 mb-3', attrs: 'accept="image/*"' })}
      <div class="col-12"><button class="btn btn-primary" ${locked ? 'disabled' : ''}>${locked ? 'Waiting for staff review' : 'Submit for verification'}</button></div>
    </form></div></div>`, root => {
    $('#doc-form', root).onsubmit = async ev => {
      ev.preventDefault();
      const form = new FormData(ev.target);
      ['cnicImage', 'licenseImage'].forEach(k => { const f = form.get(k); if (f && !f.size) form.delete(k); });
      try { await api('/customers/me/documents', { method: 'POST', form }); toast('Documents submitted. Branch staff will review them.'); router(); }
      catch (e) { toast(e.message, 'danger'); }
    };
  });
});

/* ---------- Requirement 11: complaints ---------- */
route('/my-complaints', ['CUSTOMER'], async () => {
  const [list, bookings] = await Promise.all([api('/complaints/mine'), api('/bookings/mine')]);
  view(`<div class="row"><div class="col-md-5"><div class="card mb-3"><div class="card-body"><h5>File a complaint</h5><form id="cmp-form">
      ${select('Related booking (optional)', 'bookingId', bookings.map(b => ({ v: b.id, t: '#' + b.id + ' ' + b.vehicleName })), { blank: 'None' })}
      ${field('Subject', 'subject', { required: true })}${area('Describe the problem', 'description')}
      <button class="btn btn-primary">Send</button></form></div></div></div>
    <div class="col-md-7"><h5>My complaints</h5>${list.length ? '' : '<p class="text-muted">None yet.</p>'}
      ${list.map(c => `<div class="card mb-2"><div class="card-body"><div class="d-flex justify-content-between"><strong>${esc(c.subject)}</strong>${badge(c.status)}</div>
        <div class="small text-muted">${fmtDT(c.createdAt)}</div><p class="mb-1">${esc(c.description)}</p>
        ${c.resolution ? `<div class="alert alert-success py-1 mb-0 small">Resolution: ${esc(c.resolution)}</div>` : ''}</div></div>`).join('')}</div></div>`, root => {
    $('#cmp-form', root).onsubmit = async ev => {
      ev.preventDefault();
      const d = fd(ev.target);
      try { await api('/complaints', { method: 'POST', body: { subject: d.subject, description: d.description, bookingId: d.bookingId ? Number(d.bookingId) : null } }); toast('Complaint sent'); router(); }
      catch (e) { toast(e.message, 'danger'); }
    };
  });
});

/* ---------- Requirement 10: notifications (all roles) ---------- */
route('/notifications', null, async () => {
  const list = await api('/notifications');
  view(`<div class="d-flex justify-content-between mb-3"><h4>Notifications</h4><button class="btn btn-outline-secondary btn-sm" id="read-all">Mark all as read</button></div>
    ${list.length ? '' : '<div class="alert alert-info">No notifications yet.</div>'}
    ${list.map(n => `<div class="card notice mb-2 ${n.read ? '' : 'unread'}"><div class="card-body py-2 d-flex justify-content-between">
      <div><span class="badge text-bg-light me-2">${esc(n.type.replace(/_/g, ' '))}</span>${esc(n.message)}<div class="small text-muted">${fmtDT(n.createdAt)}</div></div>
      ${n.read ? '' : `<button class="btn btn-sm btn-link" data-read="${n.id}">Mark read</button>`}</div></div>`).join('')}`, root => {
    $('#read-all', root).onclick = async () => { await api('/notifications/read-all', { method: 'POST' }); router(); refreshBell(); };
    $$('[data-read]', root).forEach(b => b.onclick = async () => { await api(`/notifications/${b.dataset.read}/read`, { method: 'POST' }); router(); refreshBell(); });
  });
});
