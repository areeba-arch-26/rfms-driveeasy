/* Branch staff pages: customer verification, pickups, returns, bookings, complaints. */

const bookingRow = (b, actions = '') => `<tr><td>#${b.id}</td><td>${esc(b.customerName)}<div class="small text-muted">${esc(b.customerPhone || '')}</div></td>
  <td>${esc(b.vehicleName)}</td><td class="small">${fmtDT(b.startAt)}<br>${fmtDT(b.endAt)}</td>
  <td class="small">${esc(b.pickupBranch)} &rarr; ${esc(b.returnBranch)}</td><td>${b.withDriver ? 'Driver' + (b.driverName ? ': ' + esc(b.driverName) : ' (none yet)') : 'Self-drive'}</td>
  <td>${badge(b.status)} ${b.lateHours ? `<span class="badge text-bg-danger">Late ${b.lateHours} h</span>` : ''}</td><td>${actions}</td></tr>`;
const bookingTable = (rows, empty = 'Nothing here.') => rows ? `<div class="table-responsive card"><table class="table table-hover mb-0"><thead class="table-light"><tr>
  <th>Booking</th><th>Customer</th><th>Vehicle</th><th>Dates</th><th>Branches</th><th>Driver</th><th>Status</th><th></th></tr></thead><tbody>${rows}</tbody></table></div>` : `<div class="alert alert-info">${empty}</div>`;

/* ---------- Requirement 3: verification, approve, reject, blacklist ---------- */
route('/customers', ['BRANCH_STAFF', 'ADMIN'], async () => {
  const current = sessionStorage.getItem('custFilter') || 'PENDING';
  const q = current === 'ALL' ? '' : '?status=' + current;
  const list = await api('/customers' + q);
  const img = (p, t) => p ? `<div class="me-2 text-center"><a href="${photo(p)}" target="_blank"><img class="thumb" src="${photo(p)}"></a><div class="small text-muted">${t}</div></div>` : `<div class="me-2 small text-muted">No ${t} photo</div>`;
  view(`<div class="d-flex justify-content-between align-items-center mb-3"><h4>Customers</h4>
      <select class="form-select w-auto" id="cust-filter">${['PENDING', 'APPROVED', 'REJECTED', 'NOT_SUBMITTED', 'ALL'].map(s => `<option ${s === current ? 'selected' : ''}>${s}</option>`).join('')}</select></div>
    ${list.length ? '' : '<div class="alert alert-info">No customers with this status.</div>'}
    <div class="row g-3">${list.map(c => {
      const expired = c.licenseExpiry && new Date(c.licenseExpiry) < new Date();
      return `<div class="col-lg-6"><div class="card h-100"><div class="card-body">
        <div class="d-flex justify-content-between"><h6>${esc(c.name)} ${c.blacklisted ? '<span class="badge text-bg-dark">Blacklisted</span>' : ''}</h6>${badge(c.verificationStatus)}</div>
        <div class="small text-muted mb-2">${esc(c.email)} &middot; ${esc(c.phone || '')}</div>
        <div class="small mb-2">CNIC: ${esc(c.cnicNumber || '-')}<br>Licence: ${esc(c.licenseNumber || '-')} (expires ${fmtD(c.licenseExpiry)}) ${expired ? '<span class="badge text-bg-danger">Expired</span>' : ''}<br>
          Age: ${c.age ?? '-'} ${c.age !== null && c.age < 21 ? '<span class="badge text-bg-warning">Under 21: driver only</span>' : ''}</div>
        <div class="d-flex mb-2">${img(c.cnicImage, 'CNIC')}${img(c.licenseImage, 'Licence')}</div>
        ${c.rejectionReason ? `<div class="small text-danger">Rejected: ${esc(c.rejectionReason)}</div>` : ''}
        ${c.blacklistReason ? `<div class="small text-danger">Blacklist reason: ${esc(c.blacklistReason)}</div>` : ''}
        <div class="d-flex flex-wrap gap-2 mt-2">
          ${c.verificationStatus === 'PENDING' ? `<button class="btn btn-sm btn-success" data-approve="${c.id}">Approve</button><button class="btn btn-sm btn-outline-danger" data-reject="${c.id}">Reject</button>` : ''}
          ${c.blacklisted ? `<button class="btn btn-sm btn-outline-secondary" data-unblack="${c.id}">Remove from blacklist</button>` : `<button class="btn btn-sm btn-outline-dark" data-black="${c.id}">Blacklist</button>`}
        </div></div></div></div>`;
    }).join('')}</div>`, root => {
    $('#cust-filter', root).onchange = e => { sessionStorage.setItem('custFilter', e.target.value); router(); };
    const reasonModal = (title, id, path, okMsg) => openModal(title, area('Reason', 'reason'), { submitText: 'Confirm', onSubmit: async (f, m) => {
      const r = fd(f).reason.trim(); if (!r) throw new Error('Please enter a reason');
      await api(`/customers/${id}/${path}`, { method: 'POST', body: { reason: r } }); m.hide(); toast(okMsg); router(); } });
    $$('[data-approve]', root).forEach(b => b.onclick = async () => { try { await api(`/customers/${b.dataset.approve}/approve`, { method: 'POST' }); toast('Customer approved'); router(); } catch (e) { toast(e.message, 'danger'); } });
    $$('[data-reject]', root).forEach(b => b.onclick = () => reasonModal('Reject documents', b.dataset.reject, 'reject', 'Documents rejected'));
    $$('[data-black]', root).forEach(b => b.onclick = () => reasonModal('Blacklist customer', b.dataset.black, 'blacklist', 'Customer blacklisted'));
    $$('[data-unblack]', root).forEach(b => b.onclick = async () => { await api(`/customers/${b.dataset.unblack}/unblacklist`, { method: 'POST' }); toast('Removed from blacklist'); router(); });
  });
});

/* ---------- Requirement 7: pickup ---------- */
route('/pickups', ['BRANCH_STAFF', 'FLEET_MANAGER', 'ADMIN'], async () => {
  const bid = App.user.branchId ? '&branchId=' + App.user.branchId : '';
  const [ready, waiting] = await Promise.all([api('/bookings?status=CONFIRMED' + bid), api('/bookings?status=AWAITING_AGREEMENT' + bid)]);
  view(`<h4 class="mb-3">Pickups</h4><h6>Ready for pickup</h6>
    ${bookingTable(ready.map(b => bookingRow(b, `<button class="btn btn-sm btn-primary" data-pickup="${b.id}">Record pickup</button>`)).join(''), 'No confirmed bookings waiting.')}
    <h6 class="mt-4">Waiting for the customer to accept the agreement</h6>
    ${bookingTable(waiting.map(b => bookingRow(b)).join(''), 'None.')}`, root => {
    $$('[data-pickup]', root).forEach(btn => btn.onclick = async () => {
      const b = ready.find(x => String(x.id) === btn.dataset.pickup);
      const v = await api('/vehicles/' + b.vehicleId);
      openModal(`Pickup for booking #${b.id}`, `<p class="small text-muted">${esc(b.vehicleName)} &middot; ${esc(b.customerName)}</p>
        <div class="row">${field('Fuel level (%)', 'fuel', { type: 'number', value: v.fuelLevelPercent, required: true, col: 'col-6 mb-3', attrs: 'min="0" max="100"' })}
        ${field('Odometer (km)', 'odo', { type: 'number', value: v.odometer, required: true, col: 'col-6 mb-3', attrs: `min="${v.odometer}"` })}</div>
        ${area('Condition notes (scratches, dents, interior)', 'notes')}
        <div class="mb-2"><label class="form-label">Condition photos (at least one)</label><input class="form-control" type="file" name="photos" accept="image/*" multiple required></div>`,
        { submitText: 'Save pickup inspection', onSubmit: async (f, m) => {
          const d = fd(f); const form = new FormData();
          form.append('data', new Blob([JSON.stringify({ fuelLevelPercent: Number(d.fuel), odometer: Number(d.odo), notes: d.notes })], { type: 'application/json' }));
          Array.from(f.photos.files).forEach(file => form.append('photos', file));
          await api(`/rentals/${b.id}/pickup`, { method: 'POST', form });
          m.hide(); toast('Pickup recorded. The customer must now accept the digital agreement.'); router();
        } });
    });
  });
});

/* ---------- Requirement 8: return and billing ---------- */
route('/returns', ['BRANCH_STAFF', 'FLEET_MANAGER', 'ADMIN'], async () => {
  const bid = App.user.branchId ? '?status=PICKED_UP&branchId=' + App.user.branchId : '?status=PICKED_UP';
  const [list, branches] = await Promise.all([api('/bookings' + bid), getBranches()]);
  view(`<h4 class="mb-3">Returns</h4>${bookingTable(list.map(b => bookingRow(b, `<button class="btn btn-sm btn-primary" data-return="${b.id}">Record return</button>`)).join(''), 'No vehicles are out on rent.')}`, root => {
    $$('[data-return]', root).forEach(btn => btn.onclick = async () => {
      const b = list.find(x => String(x.id) === btn.dataset.return);
      const v = await api('/vehicles/' + b.vehicleId);
      const defaultBranch = App.user.branchId || b.returnBranchId;
      openModal(`Return for booking #${b.id}`, `<p class="small text-muted">${esc(b.vehicleName)} &middot; ${esc(b.customerName)} &middot; due ${fmtDT(b.endAt)}</p>
        <div class="row">${field('Fuel level (%)', 'fuel', { type: 'number', required: true, col: 'col-6 mb-3', attrs: 'min="0" max="100"' })}
        ${field('Odometer (km)', 'odo', { type: 'number', required: true, col: 'col-6 mb-3', attrs: `min="${v.odometer}"`, value: v.odometer })}</div>
        ${select('Returned at branch', 'returnBranchId', branches.map(x => ({ v: x.id, t: x.name })), { value: defaultBranch })}
        ${area('Return notes', 'notes')}
        <label class="form-label">Damage found (leave empty if none)</label><div id="dmg-rows"></div>
        <button type="button" class="btn btn-sm btn-outline-secondary mb-3" id="add-dmg">+ Add damage</button>
        <div class="mb-2"><label class="form-label">Return photos</label><input class="form-control" type="file" name="photos" accept="image/*" multiple></div>`,
        { submitText: 'Complete return and generate invoice', size: 'modal-lg',
          onOpen: el => { $('#add-dmg', el).onclick = () => { const r = document.createElement('div'); r.className = 'row g-2 mb-2 dmg';
            r.innerHTML = `<div class="col-8"><input class="form-control" placeholder="Describe the damage" data-d></div><div class="col-3"><input class="form-control" type="number" min="0" placeholder="Cost (Rs)" data-c></div><div class="col-1"><button type="button" class="btn btn-outline-danger">&times;</button></div>`;
            $('button', r).onclick = () => r.remove(); $('#dmg-rows', el).appendChild(r); }; },
          onSubmit: async (f, m) => {
            const d = fd(f);
            const damages = $$('.dmg', f).map(r => ({ description: $('[data-d]', r).value.trim(), cost: Number($('[data-c]', r).value || 0) })).filter(x => x.description);
            const form = new FormData();
            form.append('data', new Blob([JSON.stringify({ fuelLevelPercent: Number(d.fuel), odometer: Number(d.odo), returnBranchId: Number(d.returnBranchId), notes: d.notes, damages })], { type: 'application/json' }));
            Array.from(f.photos.files).forEach(file => form.append('photos', file));
            const res = await api(`/rentals/${b.id}/return`, { method: 'POST', form });
            m.hide(); toast('Return completed. Invoice generated.'); router(); showInvoice(res.invoice);
          } });
    });
  });
});

/* ---------- bookings overview ---------- */
route('/bookings', ['BRANCH_STAFF', 'FLEET_MANAGER', 'ADMIN'], async () => {
  const f = sessionStorage.getItem('bookFilter') || 'ALL';
  const q = f === 'ALL' ? '' : '?status=' + f;
  const list = await api('/bookings' + q);
  view(`<div class="d-flex justify-content-between mb-3"><h4>Bookings</h4>
    <select class="form-select w-auto" id="bk-filter">${['ALL', 'CONFIRMED', 'AWAITING_AGREEMENT', 'PICKED_UP', 'COMPLETED', 'CANCELLED'].map(s => `<option ${s === f ? 'selected' : ''}>${s}</option>`).join('')}</select></div>
    ${bookingTable(list.map(b => bookingRow(b, b.hasInvoice ? `<button class="btn btn-sm btn-outline-primary" data-inv="${b.id}">Invoice</button>` : '')).join(''), 'No bookings found.')}`, root => {
    $('#bk-filter', root).onchange = e => { sessionStorage.setItem('bookFilter', e.target.value); router(); };
    $$('[data-inv]', root).forEach(b => b.onclick = () => invoiceModal(b.dataset.inv));
  });
});

/* ---------- Requirement 11: staff resolve complaints and see ratings ---------- */
route('/complaints', ['BRANCH_STAFF', 'FLEET_MANAGER', 'ADMIN'], async () => {
  const [list, ratings] = await Promise.all([api('/complaints'), api('/feedback')]);
  view(`<h4 class="mb-3">Complaints</h4>${list.length ? '' : '<div class="alert alert-info">No complaints.</div>'}
    ${list.map(c => `<div class="card mb-2"><div class="card-body"><div class="d-flex justify-content-between"><strong>${esc(c.subject)}</strong>${badge(c.status)}</div>
      <div class="small text-muted">${esc(c.customerName)} ${c.bookingId ? '&middot; booking #' + c.bookingId : ''} &middot; ${fmtDT(c.createdAt)}</div>
      <p class="mb-2">${esc(c.description)}</p>
      ${c.status === 'OPEN' ? `<button class="btn btn-sm btn-success" data-resolve="${c.id}">Resolve</button>` : `<div class="alert alert-success py-1 mb-0 small">Resolution: ${esc(c.resolution)}</div>`}</div></div>`).join('')}
    <h5 class="mt-4">Customer ratings</h5>
    <div class="table-responsive card"><table class="table mb-0"><thead class="table-light"><tr><th>Rental</th><th>Customer</th><th>Rating</th><th>Comment</th></tr></thead><tbody>
    ${ratings.map(r => `<tr><td>#${r.bookingId} ${esc(r.vehicle)}</td><td>${esc(r.customerName)}</td><td>${'\u2605'.repeat(r.rating)}</td><td>${esc(r.comment || '')}</td></tr>`).join('') || '<tr><td colspan="4" class="text-muted">No ratings yet.</td></tr>'}</tbody></table></div>`, root => {
    $$('[data-resolve]', root).forEach(b => b.onclick = () => openModal('Resolve complaint', area('Resolution', 'resolution'), { submitText: 'Mark resolved', onSubmit: async (f, m) => {
      const r = fd(f).resolution.trim(); if (!r) throw new Error('Please write the resolution');
      await api(`/complaints/${b.dataset.resolve}/resolve`, { method: 'POST', body: { resolution: r } }); m.hide(); toast('Complaint resolved'); router(); } }));
  });
});
