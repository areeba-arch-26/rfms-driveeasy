/* Fleet pages: vehicles, maintenance, driver assignment, driver trips. */

/* ---------- Requirement 4: fleet management ---------- */
route('/vehicles', ['FLEET_MANAGER', 'ADMIN'], async () => {
  const [list, branches, categories] = await Promise.all([api('/vehicles'), getBranches(true), getCategories(true)]);
  const bf = sessionStorage.getItem('vehBranch') || '';
  const rows = list.filter(v => !bf || String(v.branchId) === bf);
  view(`<div class="d-flex justify-content-between mb-3"><h4>Vehicles <small class="text-muted">(${rows.length})</small></h4>
    <div class="d-flex gap-2"><select class="form-select w-auto" id="veh-branch"><option value="">All branches</option>${branches.map(b => `<option value="${b.id}" ${String(b.id) === bf ? 'selected' : ''}>${esc(b.name)}</option>`).join('')}</select>
    <button class="btn btn-primary" id="add-veh">+ Add vehicle</button></div></div>
    <div class="table-responsive card"><table class="table table-hover mb-0"><thead class="table-light"><tr><th></th><th>Registration</th><th>Vehicle</th><th>Category</th><th>Branch</th><th>Transmission</th><th>Odometer</th><th>Next service</th><th>Status</th><th></th></tr></thead><tbody>
    ${rows.map(v => `<tr><td style="width:60px">${v.photos.length ? `<img class="thumb" style="height:40px;width:56px" src="${photo(v.photos[0])}">` : '&#128663;'}</td>
      <td><strong>${esc(v.registrationNo)}</strong></td><td>${esc(v.make)} ${esc(v.model)} ${esc(v.modelYear || '')}</td><td>${esc(v.categoryName)}</td><td>${esc(v.branchName)}</td>
      <td>${esc(v.transmission)}</td><td>${v.odometer.toLocaleString()} km</td>
      <td class="small">${v.nextServiceKm ? v.nextServiceKm.toLocaleString() + ' km' : ''}<br>${fmtD(v.nextServiceDate)} ${v.serviceDue ? '<span class="badge text-bg-danger">Due</span>' : ''}</td>
      <td>${badge(v.status)}</td>
      <td class="text-nowrap"><button class="btn btn-sm btn-outline-primary" data-edit="${v.id}">Edit</button>
        <button class="btn btn-sm btn-outline-secondary" data-photos="${v.id}">Photos</button>
        <button class="btn btn-sm btn-outline-danger" data-remove="${v.id}">Remove</button></td></tr>`).join('')}</tbody></table></div>`, root => {
    $('#veh-branch', root).onchange = e => { sessionStorage.setItem('vehBranch', e.target.value); router(); };
    const form = v => `<div class="row">
      ${field('Registration no.', 'registrationNo', { value: v.registrationNo, required: true, col: 'col-md-4 mb-3' })}
      ${field('Make', 'make', { value: v.make, required: true, col: 'col-md-4 mb-3' })}${field('Model', 'model', { value: v.model, required: true, col: 'col-md-4 mb-3' })}
      ${field('Year', 'modelYear', { type: 'number', value: v.modelYear, col: 'col-md-3 mb-3' })}
      ${select('Category', 'categoryId', categories.map(c => ({ v: c.id, t: c.name })), { value: v.categoryId, required: true, col: 'col-md-3 mb-3' })}
      ${select('Branch', 'branchId', branches.map(b => ({ v: b.id, t: b.name })), { value: v.branchId, required: true, col: 'col-md-3 mb-3' })}
      ${select('Transmission', 'transmission', [{ v: 'MANUAL', t: 'Manual' }, { v: 'AUTOMATIC', t: 'Automatic' }], { value: v.transmission, col: 'col-md-3 mb-3' })}
      ${field('Fuel type', 'fuelType', { value: v.fuelType || 'PETROL', col: 'col-md-3 mb-3' })}
      ${field('Odometer (km)', 'odometer', { type: 'number', value: v.odometer ?? 0, col: 'col-md-3 mb-3' })}
      ${field('Fuel level (%)', 'fuelLevelPercent', { type: 'number', value: v.fuelLevelPercent ?? 100, col: 'col-md-3 mb-3' })}
      ${field('Tank (litres)', 'tankCapacityLitres', { type: 'number', value: v.tankCapacityLitres ?? 40, col: 'col-md-3 mb-3' })}
      ${field('Service every (km)', 'serviceIntervalKm', { type: 'number', value: v.serviceIntervalKm ?? 5000, col: 'col-md-3 mb-3' })}
      ${field('Service every (days)', 'serviceIntervalDays', { type: 'number', value: v.serviceIntervalDays ?? 180, col: 'col-md-3 mb-3' })}</div>`;
    const payload = d => ({ ...d, modelYear: d.modelYear ? Number(d.modelYear) : null, categoryId: Number(d.categoryId), branchId: Number(d.branchId), odometer: Number(d.odometer),
      fuelLevelPercent: Number(d.fuelLevelPercent), tankCapacityLitres: Number(d.tankCapacityLitres), serviceIntervalKm: Number(d.serviceIntervalKm), serviceIntervalDays: Number(d.serviceIntervalDays) });
    $('#add-veh', root).onclick = () => openModal('Add vehicle', form({}), { size: 'modal-lg', onSubmit: async (f, m) => {
      await api('/vehicles', { method: 'POST', body: payload(fd(f)) }); m.hide(); toast('Vehicle added. You can now add photos.'); router(); } });
    $$('[data-edit]', root).forEach(b => b.onclick = () => { const v = list.find(x => String(x.id) === b.dataset.edit);
      openModal('Edit vehicle', form(v), { size: 'modal-lg', onSubmit: async (f, m) => { await api('/vehicles/' + v.id, { method: 'PUT', body: payload(fd(f)) }); m.hide(); toast('Vehicle updated'); router(); } }); });
    $$('[data-remove]', root).forEach(b => b.onclick = () => confirmBox('Remove this vehicle from the fleet? Old bookings and invoices are kept.',
      async () => { await api('/vehicles/' + b.dataset.remove, { method: 'DELETE' }); toast('Vehicle removed'); router(); }));
    $$('[data-photos]', root).forEach(b => b.onclick = () => photosModal(list.find(x => String(x.id) === b.dataset.photos)));
  });
});

function photosModal(v) {
  const draw = vehicle => `<div class="d-flex flex-wrap gap-3 mb-3">${vehicle.photos.map(p => `<div class="text-center"><img class="thumb" src="${photo(p)}"><br>
    <button type="button" class="btn btn-sm btn-link text-danger" data-del="${esc(p)}">Delete</button></div>`).join('') || '<span class="text-muted">No photos yet.</span>'}</div>
    <input class="form-control" type="file" name="files" accept="image/*" multiple>`;
  const { el } = openModal('Photos: ' + esc(v.registrationNo), draw(v), { submitText: 'Upload selected photos', onSubmit: async (f, m) => {
    const form = new FormData(); Array.from(f.files.files).forEach(x => form.append('files', x));
    if (!f.files.files.length) throw new Error('Choose at least one image');
    await api(`/vehicles/${v.id}/photos`, { method: 'POST', form }); m.hide(); toast('Photos uploaded'); router(); } });
  $$('[data-del]', el).forEach(b => b.onclick = async () => { await api(`/vehicles/${v.id}/photos?path=${encodeURIComponent(b.dataset.del)}`, { method: 'DELETE' }); toast('Photo deleted'); bootstrap.Modal.getInstance(el).hide(); router(); });
}

/* ---------- Requirement 9: maintenance ---------- */
route('/maintenance', ['FLEET_MANAGER', 'ADMIN'], async () => {
  const [due, records, vehicles] = await Promise.all([api('/maintenance/due'), api('/maintenance'), api('/vehicles')]);
  const active = records.filter(r => ['SCHEDULED', 'IN_PROGRESS'].includes(r.status));
  const hist = records.filter(r => !['SCHEDULED', 'IN_PROGRESS'].includes(r.status));
  const vf = sessionStorage.getItem('mntVeh') || '';
  view(`<div class="d-flex justify-content-between mb-3"><h4>Maintenance</h4><button class="btn btn-primary" id="sched">+ Schedule service</button></div>
    <h6>Service due alerts</h6>${due.length ? `<div class="table-responsive card mb-4"><table class="table mb-0"><tbody>${due.map(d => `<tr class="table-warning"><td><strong>${esc(d.vehicle)}</strong></td><td>${esc(d.reason)}</td>
      <td class="text-end"><button class="btn btn-sm btn-primary" data-sched="${d.vehicleId}">Schedule</button></td></tr>`).join('')}</tbody></table></div>` : '<div class="alert alert-success">No vehicle is due for service.</div>'}
    <h6>Planned and in progress</h6><div class="table-responsive card mb-4"><table class="table mb-0"><thead class="table-light"><tr><th>Vehicle</th><th>Type</th><th>Date</th><th>Status</th><th>Notes</th><th></th></tr></thead><tbody>
    ${active.map(r => `<tr><td>${esc(r.vehicle)}</td><td>${esc(r.type)}</td><td>${fmtD(r.scheduledDate)}</td><td>${badge(r.status)}</td><td class="small">${esc(r.notes || '')}</td>
      <td class="text-nowrap">${r.status === 'SCHEDULED' ? `<button class="btn btn-sm btn-warning" data-start="${r.id}">Start</button> ` : `<button class="btn btn-sm btn-success" data-done="${r.id}">Complete</button> `}
      <button class="btn btn-sm btn-outline-danger" data-cancel="${r.id}">Cancel</button></td></tr>`).join('') || '<tr><td colspan="6" class="text-muted">Nothing planned.</td></tr>'}</tbody></table></div>
    <div class="d-flex justify-content-between"><h6>Maintenance history</h6><select class="form-select form-select-sm w-auto" id="mnt-veh"><option value="">All vehicles</option>
      ${vehicles.map(v => `<option value="${v.id}" ${String(v.id) === vf ? 'selected' : ''}>${esc(v.registrationNo)}</option>`).join('')}</select></div>
    <div class="table-responsive card"><table class="table mb-0"><thead class="table-light"><tr><th>Vehicle</th><th>Type</th><th>Scheduled</th><th>Completed</th><th>Odometer</th><th>Cost</th><th>Status</th></tr></thead><tbody>
    ${hist.filter(r => !vf || String(r.vehicleId) === vf).map(r => `<tr><td>${esc(r.vehicle)}</td><td>${esc(r.type)}</td><td>${fmtD(r.scheduledDate)}</td><td>${fmtD(r.completedDate)}</td><td>${r.odometerAtService ?? '-'}</td><td>${r.cost != null ? money(r.cost) : '-'}</td><td>${badge(r.status)}</td></tr>`).join('') || '<tr><td colspan="7" class="text-muted">No history.</td></tr>'}</tbody></table></div>`, root => {
    $('#mnt-veh', root).onchange = e => { sessionStorage.setItem('mntVeh', e.target.value); router(); };
    const schedule = vehicleId => openModal('Schedule maintenance', `${select('Vehicle', 'vehicleId', vehicles.map(v => ({ v: v.id, t: v.registrationNo + ' - ' + v.make + ' ' + v.model })), { value: vehicleId, required: true })}
      ${select('Type', 'type', ['SERVICE', 'REPAIR', 'TYRES', 'OTHER'].map(x => ({ v: x, t: x })))}
      ${field('Date', 'scheduledDate', { type: 'date', required: true, attrs: `min="${new Date().toISOString().slice(0, 10)}"` })}${area('Notes', 'notes')}
      <div class="small text-muted">A vehicle that is already booked on that date cannot be scheduled. The vehicle cannot be booked on its maintenance date.</div>`,
      { submitText: 'Schedule', onSubmit: async (f, m) => { const d = fd(f); await api('/maintenance', { method: 'POST', body: { ...d, vehicleId: Number(d.vehicleId) } }); m.hide(); toast('Maintenance scheduled'); router(); } });
    $('#sched', root).onclick = () => schedule('');
    $$('[data-sched]', root).forEach(b => b.onclick = () => schedule(b.dataset.sched));
    $$('[data-start]', root).forEach(b => b.onclick = async () => { try { await api(`/maintenance/${b.dataset.start}/start`, { method: 'POST' }); toast('Vehicle is now under maintenance'); router(); } catch (e) { toast(e.message, 'danger'); } });
    $$('[data-cancel]', root).forEach(b => b.onclick = () => confirmBox('Cancel this maintenance?', async () => { await api(`/maintenance/${b.dataset.cancel}/cancel`, { method: 'POST' }); router(); }));
    $$('[data-done]', root).forEach(b => b.onclick = () => openModal('Complete maintenance', `${field('Cost (Rs)', 'cost', { type: 'number', attrs: 'min="0"' })}${field('Odometer now (km)', 'odometer', { type: 'number' })}${area('Notes', 'notes')}`,
      { submitText: 'Mark completed', onSubmit: async (f, m) => { const d = fd(f);
        await api(`/maintenance/${b.dataset.done}/complete`, { method: 'POST', body: { cost: d.cost ? Number(d.cost) : null, odometer: d.odometer ? Number(d.odometer) : null, notes: d.notes } });
        m.hide(); toast('Maintenance completed. The next service date and km were reset.'); router(); } }));
  });
});

/* ---------- Requirement 6: driver assignment (manager) ---------- */
route('/assign-drivers', ['FLEET_MANAGER', 'ADMIN'], async () => {
  const all = await api('/bookings');
  const withDriver = all.filter(b => b.withDriver && ['CONFIRMED', 'AWAITING_AGREEMENT', 'PICKED_UP'].includes(b.status));
  const needs = withDriver.filter(b => b.needsDriver);
  const assigned = withDriver.filter(b => !b.needsDriver);
  view(`<h4 class="mb-3">Driver assignment</h4><h6>Bookings that need a driver</h6>
    ${bookingTable(needs.map(b => bookingRow(b, `<button class="btn btn-sm btn-primary" data-assign="${b.id}">Assign driver</button>`)).join(''), 'Every booking with a driver has one assigned.')}
    <h6 class="mt-4">Assigned</h6>${bookingTable(assigned.map(b => bookingRow(b, b.status !== 'PICKED_UP' ? `<button class="btn btn-sm btn-outline-secondary" data-assign="${b.id}">Change driver</button>` : '')).join(''), 'None.')}`, root => {
    $$('[data-assign]', root).forEach(btn => btn.onclick = async () => {
      const drivers = await api('/driver-assignments/available?bookingId=' + btn.dataset.assign);
      if (!drivers.length) { toast('No driver is free at that time', 'warning'); return; }
      openModal('Assign a driver to booking #' + btn.dataset.assign, select('Available drivers', 'driverId', drivers.map(d => ({ v: d.id, t: `${d.name} (${d.experienceYears || 0} yrs)` })), { required: true }),
        { submitText: 'Assign', onSubmit: async (f, m) => { await api('/driver-assignments', { method: 'POST', body: { bookingId: Number(btn.dataset.assign), driverId: Number(fd(f).driverId) } }); m.hide(); toast('Driver assigned'); router(); } });
    });
  });
});

/* ---------- Requirement 6: driver trips ---------- */
route('/trips', ['DRIVER'], async () => {
  const list = await api('/driver-assignments/mine');
  view(`<h4 class="mb-3">My trips</h4>${list.length ? '' : '<div class="alert alert-info">No trips assigned yet.</div>'}
    <div class="row g-3">${list.map(t => `<div class="col-md-6"><div class="card"><div class="card-body">
      <div class="d-flex justify-content-between"><h6>Booking #${t.bookingId} &middot; ${esc(t.vehicle)}</h6>${badge(t.status)}</div>
      <div class="small mb-2">Customer: <strong>${esc(t.customerName)}</strong> (${esc(t.customerPhone || '')})<br>Pickup: ${esc(t.pickupLocation)}<br>Drop-off: ${esc(t.dropoffLocation)}<br>${fmtDT(t.startAt)} &rarr; ${fmtDT(t.endAt)}</div>
      ${t.status === 'ASSIGNED' ? `<button class="btn btn-sm btn-primary" data-status="ON_TRIP" data-id="${t.id}">Start trip</button>` : ''}
      ${t.status === 'ON_TRIP' ? `<button class="btn btn-sm btn-success" data-status="COMPLETED" data-id="${t.id}">Complete trip</button>` : ''}
    </div></div></div>`).join('')}</div>`, root => {
    $$('[data-status]', root).forEach(b => b.onclick = async () => { try { await api(`/driver-assignments/${b.dataset.id}/status`, { method: 'POST', body: { status: b.dataset.status } }); toast('Trip updated'); router(); } catch (e) { toast(e.message, 'danger'); } });
  });
});
