/* Requirement 12: one dashboard per role, charts for management, CSV report export. */

const kpi = (label, value, color = '') => `<div class="col-6 col-lg-3"><div class="card h-100"><div class="card-body"><div class="kpi ${color}">${value}</div><div class="kpi-label">${label}</div></div></div></div>`;

route('/dashboard', null, async () => {
  const d = await api('/dashboard');
  if (d.role === 'CUSTOMER') return customerDashboard(d);
  if (d.role === 'BRANCH_STAFF') return staffDashboard(d);
  if (d.role === 'DRIVER') return driverDashboard(d);
  return managementDashboard(d);
});

function customerDashboard(d) {
  const notice = d.blacklisted ? '<div class="alert alert-danger">Your account is blacklisted.</div>'
    : d.verificationStatus !== 'APPROVED' ? `<div class="alert alert-warning">Documents: <strong>${esc(d.verificationStatus.replace('_', ' '))}</strong>. <a href="#/documents">Upload or check your CNIC and licence</a> to start booking.</div>` : '';
  view(`<h4 class="mb-3">Hello, ${esc(App.user.name)}</h4>${notice}
    <div class="row g-3 mb-4">${kpi('Upcoming bookings', d.upcomingBookings)}${kpi('Active rentals', d.activeRentals, 'text-primary')}${kpi('Completed rentals', d.completedRentals, 'text-success')}${kpi('Unread alerts', d.unreadNotifications, 'text-danger')}</div>
    <div class="d-flex justify-content-between"><h5>Current bookings</h5><a class="btn btn-primary btn-sm" href="#/search">Search &amp; book a vehicle</a></div>
    ${d.currentBookings.length ? d.currentBookings.map(b => `<div class="card my-2"><div class="card-body py-2 d-flex justify-content-between">
      <div><strong>#${b.id} ${esc(b.vehicleName)}</strong><div class="small text-muted">${fmtDT(b.startAt)} &rarr; ${fmtDT(b.endAt)}</div></div>${badge(b.status)}</div></div>`).join('') : '<p class="text-muted mt-2">No current bookings.</p>'}`);
}

function staffDashboard(d) {
  const mini = (list, empty) => list.length ? `<div class="table-responsive card"><table class="table table-sm mb-0"><tbody>${list.map(b => `<tr><td>#${b.id}</td><td>${esc(b.customerName)}</td><td>${esc(b.vehicleName)}</td><td class="small">${fmtDT(b.startAt)} &rarr; ${fmtDT(b.endAt)}</td><td>${badge(b.status)} ${b.lateHours ? `<span class="badge text-bg-danger">Late ${b.lateHours} h</span>` : ''}</td></tr>`).join('')}</tbody></table></div>` : `<p class="text-muted">${empty}</p>`;
  view(`<h4 class="mb-3">Branch dashboard</h4><div class="row g-3 mb-4">
    ${kpi('Documents to verify', d.pendingVerifications, 'text-warning')}${kpi('Pickups today', d.pickupsToday.length, 'text-primary')}${kpi('Returns due / late', d.returnsDue.length, 'text-danger')}${kpi('Open complaints', d.openComplaints)}</div>
    <h5>Pickups today</h5>${mini(d.pickupsToday, 'No pickups today.')}<h5 class="mt-4">Returns due today or late</h5>${mini(d.returnsDue, 'No returns due.')}
    <p class="mt-3 small text-muted">${d.awaitingAgreement} booking(s) are waiting for the customer to accept the agreement.</p>`);
}

function driverDashboard(d) {
  view(`<h4 class="mb-3">Driver dashboard</h4><div class="row g-3">${kpi('Assigned trips', d.assignedTrips, 'text-info')}${kpi('On the road', d.tripsOnRoad, 'text-primary')}${kpi('Completed trips', d.completedTrips, 'text-success')}${kpi('Unread alerts', d.unreadNotifications, 'text-danger')}</div>
    <a class="btn btn-primary mt-4" href="#/trips">Open my trips</a>`);
}

function managementDashboard(d) {
  const u = d.fleetUsage;
  view(`<div class="d-flex justify-content-between align-items-center mb-3"><h4>${App.user.role === 'ADMIN' ? 'Admin' : 'Fleet manager'} dashboard</h4>
      <div class="d-flex gap-2 flex-wrap justify-content-end">
        <div class="btn-group"><button class="btn btn-outline-secondary btn-sm dropdown-toggle" data-bs-toggle="dropdown">Export reports (CSV)</button><ul class="dropdown-menu">
          ${[['revenue', 'Revenue per branch'], ['bookings', 'All bookings'], ['invoices', 'Invoices'], ['fleet', 'Fleet status'], ['maintenance', 'Maintenance history']].map(([k, t]) => `<li><a class="dropdown-item" href="/api/reports/csv/${k}">${t}</a></li>`).join('')}</ul></div>
        <button class="btn btn-outline-primary btn-sm" id="run-checks">Run reminder checks now</button></div></div>
    <div class="row g-3 mb-4">${kpi('Total revenue', money(d.totalRevenue), 'text-success')}${kpi('Active rentals', d.activeRentals, 'text-primary')}${kpi('Late rentals', d.lateRentals.length, 'text-danger')}${kpi('Fleet utilisation', u.utilizationPercent + '%')}
      ${kpi('Maintenance due', d.maintenanceDue.length, 'text-warning')}${kpi('Bookings needing driver', d.driverNeeded)}${kpi('Open complaints', d.openComplaints)}${kpi('Average rating', d.averageRating ?? '-')}</div>
    <div class="row g-3 mb-4">
      <div class="col-lg-5"><div class="card"><div class="card-body"><h6>Revenue per branch</h6><canvas id="ch-rev" height="220"></canvas></div></div></div>
      <div class="col-lg-3"><div class="card"><div class="card-body"><h6>Fleet usage (${u.totalVehicles} vehicles)</h6><canvas id="ch-fleet" height="220"></canvas></div></div></div>
      <div class="col-lg-4"><div class="card"><div class="card-body"><h6>Most rented vehicles</h6><canvas id="ch-top" height="220"></canvas></div></div></div></div>
    <div class="row g-3">
      <div class="col-lg-6"><h6>Late rentals</h6>${d.lateRentals.length ? `<div class="card"><table class="table table-sm mb-0"><tbody>${d.lateRentals.map(b => `<tr><td>#${b.id} ${esc(b.vehicleName)}</td><td>${esc(b.customerName)}</td><td><span class="badge text-bg-danger">Late ${b.lateHours} h</span></td></tr>`).join('')}</tbody></table></div>` : '<p class="text-muted">No late rentals.</p>'}</div>
      <div class="col-lg-6"><h6>Pending maintenance</h6>${(d.maintenanceDue.length + d.maintenancePlanned.length) ? `<div class="card"><table class="table table-sm mb-0"><tbody>
        ${d.maintenanceDue.map(m => `<tr class="table-warning"><td>${esc(m.vehicle)}</td><td colspan="2">${esc(m.reason)}</td></tr>`).join('')}
        ${d.maintenancePlanned.map(m => `<tr><td>${esc(m.vehicle)}</td><td>${fmtD(m.scheduledDate)}</td><td>${badge(m.status)}</td></tr>`).join('')}</tbody></table></div>` : '<p class="text-muted">Nothing pending.</p>'}</div></div>`, root => {
    $('#run-checks', root).onclick = async () => { const r = await api('/admin/run-checks', { method: 'POST' });
      toast(`Checks done: ${r.pickupReminders} pickup, ${r.returnReminders} return, ${r.lateAlerts} late alerts`); refreshBell(); };
    const colors = ['#0d6efd', '#198754', '#ffc107', '#dc3545', '#6f42c1', '#20c997'];
    new Chart($('#ch-rev', root), { type: 'bar', data: { labels: d.revenuePerBranch.map(r => r.branch), datasets: [{ label: 'Revenue (Rs)', data: d.revenuePerBranch.map(r => Number(r.revenue)), backgroundColor: colors }] }, options: { plugins: { legend: { display: false } } } });
    new Chart($('#ch-fleet', root), { type: 'doughnut', data: { labels: Object.keys(u.byStatus).map(s => s.replace('_', ' ')), datasets: [{ data: Object.values(u.byStatus), backgroundColor: ['#198754', '#ffc107', '#0d6efd', '#dc3545'] }] } });
    new Chart($('#ch-top', root), { type: 'bar', data: { labels: d.mostRentedVehicles.map(v => v.registrationNo), datasets: [{ label: 'Bookings', data: d.mostRentedVehicles.map(v => Number(v.bookings)), backgroundColor: '#0d6efd' }] }, options: { indexAxis: 'y', plugins: { legend: { display: false } } } });
  });
}
