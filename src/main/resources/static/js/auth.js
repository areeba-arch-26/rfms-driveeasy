/* Requirement 1: sign up, login, logout. */
route('/login', null, async () => {
  view(`<div class="row justify-content-center"><div class="col-md-5">
    <div class="card"><div class="card-body p-4">
      <h4 class="mb-1">Welcome back</h4><p class="text-muted">Log in to DriveEasy Rentals</p>
      <form id="login-form">
        ${field('Email', 'email', { type: 'email', required: true })}
        ${field('Password', 'password', { type: 'password', required: true })}
        <button class="btn btn-primary w-100">Log in</button>
      </form>
      <p class="mt-3 mb-0 small">New customer? <a href="#/signup">Create an account</a></p>
    </div></div>
    <div class="card mt-3"><div class="card-body small text-muted">
      <strong>Demo accounts</strong> (password <code>Pass@123</code>, admin uses <code>Admin@123</code>)<br>
      admin@driveeasy.com &middot; manager@driveeasy.com &middot; staff.peshawar@driveeasy.com &middot;
      driver1@driveeasy.com &middot; ali@example.com (customer)
    </div></div></div></div>`, root => {
    $('#login-form', root).onsubmit = async ev => {
      ev.preventDefault();
      try {
        App.user = await api('/auth/login', { method: 'POST', body: fd(ev.target) });
        location.hash = '#/dashboard';
        renderNav();
      } catch (e) { toast(e.message, 'danger'); }
    };
  });
});

route('/signup', null, async () => {
  view(`<div class="row justify-content-center"><div class="col-md-6"><div class="card"><div class="card-body p-4">
    <h4>Create a customer account</h4>
    <form id="signup-form" class="row">
      ${field('Full name', 'name', { required: true, col: 'col-md-6 mb-3' })}
      ${field('Phone', 'phone', { col: 'col-md-6 mb-3' })}
      ${field('Email', 'email', { type: 'email', required: true, col: 'col-md-6 mb-3' })}
      ${field('Date of birth', 'dateOfBirth', { type: 'date', required: true, col: 'col-md-6 mb-3' })}
      ${field('Password (min 6 characters)', 'password', { type: 'password', required: true, col: 'col-12 mb-3' })}
      <div class="col-12"><button class="btn btn-primary w-100">Sign up</button></div>
    </form>
    <p class="mt-3 mb-0 small">Already registered? <a href="#/login">Log in</a></p>
  </div></div></div></div>`, root => {
    $('#signup-form', root).onsubmit = async ev => {
      ev.preventDefault();
      try {
        await api('/auth/signup', { method: 'POST', body: fd(ev.target) });
        toast('Account created. Please log in, then upload your CNIC and licence.');
        location.hash = '#/login';
      } catch (e) { toast(e.message, 'danger'); }
    };
  });
});
