/* Requirement 2: admin manages branches, user accounts, vehicle categories and rental rates. */

route('/branches', ['ADMIN'], async () => {
  const list = await getBranches(true);
  view(`<div class="d-flex justify-content-between mb-3"><h4>Branches</h4><button class="btn btn-primary" id="add-br">+ Add branch</button></div>
    <div class="table-responsive card"><table class="table table-hover mb-0"><thead class="table-light"><tr><th>Name</th><th>City</th><th>Address</th><th>Phone</th><th></th></tr></thead><tbody>
    ${list.map(b => `<tr><td>${esc(b.name)}</td><td>${esc(b.city)}</td><td>${esc(b.address || '')}</td><td>${esc(b.phone || '')}</td>
      <td class="text-end"><button class="btn btn-sm btn-outline-primary" data-edit="${b.id}">Edit</button> <button class="btn btn-sm btn-outline-danger" data-del="${b.id}">Delete</button></td></tr>`).join('')}</tbody></table></div>`, root => {
    const form = b => `${field('Branch name', 'name', { value: b.name, required: true })}${field('City', 'city', { value: b.city, required: true })}${field('Address', 'address', { value: b.address })}${field('Phone', 'phone', { value: b.phone })}`;
    $('#add-br', root).onclick = () => openModal('Add branch', form({}), { onSubmit: async (f, m) => { await api('/branches', { method: 'POST', body: fd(f) }); App.cache.branches = null; m.hide(); toast('Branch added'); router(); } });
    $$('[data-edit]', root).forEach(x => x.onclick = () => { const b = list.find(y => String(y.id) === x.dataset.edit);
      openModal('Edit branch', form(b), { onSubmit: async (f, m) => { await api('/branches/' + b.id, { method: 'PUT', body: fd(f) }); App.cache.branches = null; m.hide(); toast('Branch updated'); router(); } }); });
    $$('[data-del]', root).forEach(x => x.onclick = () => confirmBox('Delete this branch?', async () => { await api('/branches/' + x.dataset.del, { method: 'DELETE' }); App.cache.branches = null; toast('Branch deleted'); router(); }));
  });
});

route('/users', ['ADMIN'], async () => {
  const f = sessionStorage.getItem('userRole') || '';
  const [list, branches] = await Promise.all([api('/admin/users' + (f ? '?role=' + f : '')), getBranches()]);
  const roles = ['CUSTOMER', 'BRANCH_STAFF', 'DRIVER', 'FLEET_MANAGER', 'ADMIN'];
  view(`<div class="d-flex justify-content-between mb-3"><h4>User accounts</h4><div class="d-flex gap-2">
    <select class="form-select w-auto" id="role-filter"><option value="">All roles</option>${roles.map(r => `<option ${r === f ? 'selected' : ''}>${r}</option>`).join('')}</select>
    <button class="btn btn-primary" id="add-user">+ Add user</button></div></div>
    <div class="table-responsive card"><table class="table table-hover mb-0"><thead class="table-light"><tr><th>Name</th><th>Email</th><th>Role</th><th>Branch</th><th>Status</th><th></th></tr></thead><tbody>
    ${list.map(u => `<tr><td>${esc(u.name)}</td><td>${esc(u.email)}</td><td>${esc(u.role.replace('_', ' '))}</td><td>${esc(u.branchName || '')}</td>
      <td>${u.active ? '<span class="badge text-bg-success">Active</span>' : '<span class="badge text-bg-secondary">Disabled</span>'}</td>
      <td class="text-end text-nowrap"><button class="btn btn-sm btn-outline-primary" data-edit="${u.id}">Edit</button>
      <button class="btn btn-sm btn-outline-${u.active ? 'danger' : 'success'}" data-toggle="${u.id}">${u.active ? 'Disable' : 'Enable'}</button></td></tr>`).join('')}</tbody></table></div>`, root => {
    $('#role-filter', root).onchange = e => { sessionStorage.setItem('userRole', e.target.value); router(); };
    $('#add-user', root).onclick = () => openModal('Add user', `<div class="row">
      ${field('Full name', 'name', { required: true, col: 'col-md-6 mb-3' })}${field('Phone', 'phone', { col: 'col-md-6 mb-3' })}
      ${field('Email', 'email', { type: 'email', required: true, col: 'col-md-6 mb-3' })}${field('Temporary password', 'password', { type: 'password', required: true, col: 'col-md-6 mb-3' })}
      ${select('Role', 'role', roles.map(r => ({ v: r, t: r.replace('_', ' ') })), { value: 'BRANCH_STAFF', col: 'col-md-6 mb-3' })}
      <div id="extra-branch" class="col-md-6">${select('Branch (staff only)', 'branchId', branches.map(b => ({ v: b.id, t: b.name })), { blank: 'Select branch' })}</div>
      <div id="extra-driver" class="col-12 d-none"><div class="row">${field('Driving licence no.', 'drivingLicenseNo', { col: 'col-md-6 mb-3' })}${field('Experience (years)', 'experienceYears', { type: 'number', col: 'col-md-6 mb-3' })}</div></div></div>`,
      { onOpen: el => { const sync = () => { const r = $('[name=role]', el).value; $('#extra-branch', el).classList.toggle('d-none', r !== 'BRANCH_STAFF'); $('#extra-driver', el).classList.toggle('d-none', r !== 'DRIVER'); };
          $('[name=role]', el).onchange = sync; sync(); },
        onSubmit: async (form, m) => { const d = fd(form);
          await api('/admin/users', { method: 'POST', body: { name: d.name, email: d.email, phone: d.phone, password: d.password, role: d.role,
            branchId: d.branchId ? Number(d.branchId) : null, drivingLicenseNo: d.drivingLicenseNo, experienceYears: d.experienceYears ? Number(d.experienceYears) : null } });
          m.hide(); toast('User created'); router(); } });
    $$('[data-toggle]', root).forEach(b => b.onclick = async () => { const u = list.find(x => String(x.id) === b.dataset.toggle);
      try { await api('/admin/users/' + u.id, { method: 'PUT', body: { active: !u.active } }); toast(u.active ? 'Account disabled' : 'Account enabled'); router(); } catch (e) { toast(e.message, 'danger'); } });
    $$('[data-edit]', root).forEach(b => b.onclick = () => { const u = list.find(x => String(x.id) === b.dataset.edit);
      openModal('Edit ' + esc(u.name), `${field('Full name', 'name', { value: u.name, required: true })}${field('Phone', 'phone', { value: u.phone })}
        ${u.role === 'BRANCH_STAFF' ? select('Branch', 'branchId', branches.map(x => ({ v: x.id, t: x.name })), { value: u.branchId }) : ''}
        ${field('New password (leave empty to keep)', 'newPassword', { type: 'password' })}`,
        { onSubmit: async (f, m) => { const d = fd(f);
          await api('/admin/users/' + u.id, { method: 'PUT', body: { name: d.name, phone: d.phone, branchId: d.branchId ? Number(d.branchId) : null, newPassword: d.newPassword } });
          m.hide(); toast('User updated'); router(); } }); });
  });
});

route('/categories', ['ADMIN'], async () => {
  const list = await getCategories(true);
  view(`<div class="d-flex justify-content-between mb-3"><h4>Vehicle categories and rental rates</h4><button class="btn btn-primary" id="add-cat">+ Add category</button></div>
    <div class="table-responsive card"><table class="table table-hover mb-0"><thead class="table-light"><tr><th>Category</th><th>Daily rate</th><th>Driver / day</th><th>Late fine / hour</th><th>Free km / day</th><th>Extra km</th><th>Deposit</th><th>Other branch fee</th><th>Fuel / litre</th><th></th></tr></thead><tbody>
    ${list.map(c => `<tr><td><strong>${esc(c.name)}</strong> ${c.driverOnly ? '<span class="badge text-bg-warning">driver only</span>' : ''}<div class="small text-muted">${esc(c.description || '')}</div></td>
      <td>${money(c.dailyRate)}</td><td>${money(c.driverDailyRate)}</td><td>${money(c.lateFeePerHour)}</td><td>${c.freeKmPerDay}</td><td>${money(c.extraKmRate)}</td><td>${money(c.depositAmount)}</td><td>${money(c.differentBranchFee)}</td><td>${money(c.fuelPricePerLitre)}</td>
      <td class="text-nowrap"><button class="btn btn-sm btn-outline-primary" data-edit="${c.id}">Edit</button> <button class="btn btn-sm btn-outline-danger" data-del="${c.id}">Delete</button></td></tr>`).join('')}</tbody></table></div>`, root => {
    const num = (l, n, v) => field(l, n, { type: 'number', value: v ?? 0, required: true, col: 'col-md-4 mb-3', attrs: 'min="0" step="any"' });
    const form = c => `<div class="row">${field('Category name', 'name', { value: c.name, required: true, col: 'col-md-6 mb-3' })}${field('Description', 'description', { value: c.description, col: 'col-md-6 mb-3' })}
      ${num('Daily rate (Rs)', 'dailyRate', c.dailyRate)}${num('Driver charge / day', 'driverDailyRate', c.driverDailyRate)}${num('Late fine / hour', 'lateFeePerHour', c.lateFeePerHour)}
      ${num('Free km / day', 'freeKmPerDay', c.freeKmPerDay ?? 200)}${num('Extra km rate', 'extraKmRate', c.extraKmRate)}${num('Security deposit', 'depositAmount', c.depositAmount)}
      ${num('Different branch fee', 'differentBranchFee', c.differentBranchFee)}${num('Fuel price / litre', 'fuelPricePerLitre', c.fuelPricePerLitre ?? 300)}
      <div class="col-md-4 mb-3 pt-4"><div class="form-check"><input class="form-check-input" type="checkbox" name="driverOnly" id="dro" ${c.driverOnly ? 'checked' : ''}><label class="form-check-label" for="dro">Driver only (no self-drive)</label></div></div></div>`;
    const body = f => { const d = fd(f); return { name: d.name, description: d.description, dailyRate: Number(d.dailyRate), driverDailyRate: Number(d.driverDailyRate), lateFeePerHour: Number(d.lateFeePerHour),
      freeKmPerDay: Number(d.freeKmPerDay), extraKmRate: Number(d.extraKmRate), depositAmount: Number(d.depositAmount), differentBranchFee: Number(d.differentBranchFee),
      fuelPricePerLitre: Number(d.fuelPricePerLitre), driverOnly: !!d.driverOnly }; };
    $('#add-cat', root).onclick = () => openModal('Add category', form({}), { size: 'modal-lg', onSubmit: async (f, m) => { await api('/categories', { method: 'POST', body: body(f) }); App.cache.categories = null; m.hide(); toast('Category added'); router(); } });
    $$('[data-edit]', root).forEach(b => b.onclick = () => { const c = list.find(x => String(x.id) === b.dataset.edit);
      openModal('Edit category and rates', form(c), { size: 'modal-lg', onSubmit: async (f, m) => { await api('/categories/' + c.id, { method: 'PUT', body: body(f) }); App.cache.categories = null; m.hide(); toast('Rates updated'); router(); } }); });
    $$('[data-del]', root).forEach(b => b.onclick = () => confirmBox('Delete this category?', async () => { await api('/categories/' + b.dataset.del, { method: 'DELETE' }); App.cache.categories = null; toast('Category deleted'); router(); }));
  });
});
