/**
 * admin.js — Shreya Hospital Admin Panel Frontend Controller
 */

const $ = id => document.getElementById(id);
let _appointments = [], _contacts = [], _doctors = [], current = 'dashboard';
const docNames = {};

// ---------- Token & HTTP ----------
const getToken = () => localStorage.getItem('adminToken') || '';

function redirectToLogin() {
  localStorage.removeItem('adminToken');
  window.location.href = 'login.html';
}

async function api(path, { method = 'GET', body, auth = true } = {}) {
  const headers = {};
  if (body) headers['Content-Type'] = 'application/json';
  if (auth) {
    const t = getToken();
    if (!t) { redirectToLogin(); throw Object.assign(new Error('No token'), { kind: 'auth' }); }
    headers['Authorization'] = 'Bearer ' + t;
  }
  let res;
  try {
    res = await fetch(path, { method, headers, body: body ? JSON.stringify(body) : undefined });
  } catch (netErr) {
    throw new Error('Unable to connect to server. Please check if the server is running.');
  }
  if (res.status === 401) { redirectToLogin(); throw Object.assign(new Error('Session expired. Please login again.'), { kind: 'auth' }); }
  const data = await res.json().catch(() => ({}));
  if (!res.ok) throw new Error(data.error || data.message || `Server error (${res.status})`);
  return data;
}

async function checkAuth() {
  const t = getToken();
  if (!t) { redirectToLogin(); return; }
  try {
    const d = await api('/admin/api/check?token=' + encodeURIComponent(t));
    if (!d.valid && !d.success) { redirectToLogin(); return; }
    loadDashboardData();
  } catch (e) {
    if (e.kind !== 'auth') redirectToLogin();
  }
}

async function handleLogout() {
  try { await api('/admin/api/logout', { method: 'POST', body: { token: getToken() } }); } catch (e) {}
  redirectToLogin();
}

// ---------- Helpers ----------
const esc = s => String(s ?? '').replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;').replace(/'/g, '&#39;');
const truncate = (s, n) => (s = String(s || '')).length > n ? s.slice(0, n) + '…' : s;
const setText = (id, v) => { const el = $(id); if (el) el.textContent = v; };
const setVal = (id, v) => { const el = $(id); if (el) el.value = v; };
const list = (d, k) => Array.isArray(d) ? d : (d && Array.isArray(d[k]) ? d[k] : []);
const loadingRow = c => `<tr><td colspan="${c}" style="text-align:center; padding:1.75rem; color:#64748b;"><i class="fa fa-spinner fa-spin"></i> Loading...</td></tr>`;
const msgRow = (c, m) => `<tr><td colspan="${c}" style="text-align:center; padding:2rem; color:#64748b;">${m}</td></tr>`;
const say = (el, t, c) => { if (el) { el.textContent = t; el.className = 'form-msg ' + c; } };
const docName = id => docNames[id] || id || '—';

async function loadDoctorMap() {
  if (Object.keys(docNames).length) return;
  try {
    const list = await api('/api/doctors', { auth: false });
    if (Array.isArray(list)) list.forEach(d => { if (d.id) docNames[d.id] = d.name; });
  } catch (e) {}
}

async function tableLoad(c) {
  const tb = $(c.body);
  if (tb) tb.innerHTML = loadingRow(c.cols);
  try {
    if (c.pre) await c.pre();
    const items = c.pick(await api(c.path, { auth: c.auth !== false }));
    c.store(items);
    if (!tb) return;
    tb.innerHTML = items.length ? items.map(c.row).join('') : msgRow(c.cols, c.empty);
    if (c.info) setText(c.info, items.length ? `Showing ${items.length} record(s)` : '');
  } catch (e) {
    if (tb && e.kind !== 'auth') tb.innerHTML = msgRow(c.cols, '⚠ ' + esc(e.message));
  }
}

// ---------- Navigation ----------
const TITLES = {
  dashboard: 'Operational Dashboard',
  appointments: 'Patient OPD Bookings',
  contacts: 'Patient Inquiries & Messages',
  doctors: 'Specialist Doctor Directory',
  specialties: 'Clinical Departments & OT',
  panels: 'Cashless Insurance & TPA Empanelment',
  settings: 'Hospital System Settings'
};

function navigateTo(section) {
  current = section;
  document.querySelectorAll('.page-section').forEach(s => s.classList.remove('active'));
  document.querySelectorAll('.nav-item').forEach(n => n.classList.remove('active'));
  const sec = $('sec-' + section); if (sec) sec.classList.add('active');
  const nav = document.querySelector('[data-section="' + section + '"]'); if (nav) nav.classList.add('active');
  setText('topbarTitle', TITLES[section] || section);
  const loaders = {
    dashboard: loadDashboardData,
    appointments: loadAppointments,
    contacts: loadContacts,
    doctors: loadDoctors,
    specialties: loadSpecialties,
    panels: loadPanels,
    settings: loadSettings
  };
  if (loaders[section]) loaders[section]();
  if (window.innerWidth < 992) { const s = $('sidebar'); if (s) s.classList.remove('open'); }
}

function toggleSidebar() { const s = $('sidebar'); if (s) s.classList.toggle('open'); }

// ---------- Dashboard Data ----------
async function loadDashboardData() {
  const [s, a] = await Promise.allSettled([api('/admin/api/stats'), api('/admin/api/appointments'), loadDoctorMap()]);
  const st = s.status === 'fulfilled' && s.value ? s.value : {};
  const apps = a.status === 'fulfilled' ? list(a.value, 'appointments') : null;
  const pub = async (p, f) => { try { return f(await api(p, { auth: false })); } catch (e) { return '—'; } };
  const cnt = k => pub('/api/panels', d => (d[k] || []).length);

  const totalAppts = st.totalAppointments ?? (apps ? apps.length : 0);
  const totalContacts = st.totalContacts ?? 0;

  setText('stat-appointments', totalAppts);
  setText('stat-contacts', totalContacts);
  setText('badge-appointments', totalAppts);
  setText('badge-contacts', totalContacts);

  setText('stat-doctors', st.totalDoctors ?? 16);
  setText('stat-specialties', st.totalSpecialties ?? 10);
  setText('stat-tpa', st.totalTPAs ?? 19);
  setText('stat-insurers', st.totalInsurers ?? 21);

  const tb = $('recentAppBody');
  if (!tb) return;
  if (!apps) { tb.innerHTML = msgRow(7, '⚠ Could not load appointments.'); return; }
  const recent = apps.slice(-5).reverse();
  tb.innerHTML = recent.length ? recent.map(x => `
    <tr>
      <td><span class="badge badge-blue">${esc(x.token || '—')}</span></td>
      <td><strong>${esc(x.patientName || x.name || '—')}</strong></td>
      <td><span class="badge badge-teal">${esc(x.specialty || '—')}</span></td>
      <td>${esc(docName(x.doctorId || x.doctor))}</td>
      <td>${esc(x.date || '—')}</td>
      <td>${esc(x.timeSlot || x.slot || '—')}</td>
      <td><span class="badge badge-green"><i class="fa fa-circle-check"></i> ${esc(x.status || 'CONFIRMED')}</span></td>
    </tr>
  `).join('') : msgRow(7, 'No appointments booked yet.');
}

// ---------- Appointments & Inquiries ----------
function loadAppointments() {
  return tableLoad({
    body: 'appBody', cols: 10, info: 'appInfo', path: '/admin/api/appointments',
    empty: 'No appointments found in records.', pre: loadDoctorMap,
    pick: d => list(d, 'appointments'), store: v => _appointments = v,
    row: (a, i) => `
      <tr>
        <td>${i + 1}</td>
        <td><span class="badge badge-blue">${esc(a.token || '—')}</span></td>
        <td>
          <strong>${esc(a.patientName || a.name || '—')}</strong>
          <div style="font-size:0.78rem; color:#64748b;">Phone: ${esc(a.phone || '—')}</div>
        </td>
        <td>${esc(a.phone || '—')}</td>
        <td><span class="badge badge-teal">${esc(a.specialty || '—')}</span></td>
        <td>${esc(docName(a.doctorId || a.doctor))}</td>
        <td>${esc(a.date || '—')}</td>
        <td>${esc(a.timeSlot || a.slot || '—')}</td>
        <td><span class="badge badge-green"><i class="fa fa-circle-check"></i> ${esc(a.status || 'CONFIRMED')}</span></td>
        <td>
          <button class="btn-icon btn-delete" title="Delete appointment" data-delapp="${i}">
            <i class="fa fa-trash"></i>
          </button>
        </td>
      </tr>
    `
  });
}

function loadContacts() {
  return tableLoad({
    body: 'contactBody', cols: 7, info: 'contactInfo', path: '/admin/api/contacts',
    empty: 'No patient inquiries received yet.',
    pick: d => list(d, 'contacts'), store: v => _contacts = v,
    row: (c, i) => `
      <tr>
        <td>${i + 1}</td>
        <td><strong>${esc(c.name || '—')}</strong></td>
        <td>${esc(c.phone || '—')}</td>
        <td><a href="mailto:${esc(c.email || '')}" style="color:var(--accent);">${esc(c.email || '—')}</a></td>
        <td><strong>${esc(c.subject || '—')}</strong></td>
        <td style="max-width:280px;" title="${esc(c.message || '')}">${esc(truncate(c.message, 70))}</td>
        <td>${esc(c.createdAt ? c.createdAt.substring(0, 10) : '—')}</td>
      </tr>
    `
  });
}

// ---------- Doctors Directory ----------
function loadDoctors() {
  return tableLoad({
    body: 'doctorBody', cols: 7, path: '/api/doctors', auth: false,
    empty: 'No doctors found.',
    pick: d => Array.isArray(d) ? d : [],
    store: v => {
      _doctors = v;
      setText('doctorCount', v.length);
      v.forEach(d => { if (d.id) docNames[d.id] = d.name; });
    },
    row: (d, i) => `
      <tr>
        <td>${i + 1}</td>
        <td><strong>${esc(d.name || '—')}</strong></td>
        <td><span class="badge badge-teal">${esc(d.department || d.specialty || '—')}</span></td>
        <td>${esc(d.qualification || '—')}</td>
        <td>${esc(d.experience || '—')}</td>
        <td>${esc(d.days || d.opdDays || '')} &bull; ${esc(d.consultation_time || d.opdTime || '')}</td>
        <td>
          <button class="btn-icon btn-delete" title="Delete doctor" onclick="deleteDoctor(${i}, '${esc(d.name)}')">
            <i class="fa fa-trash"></i>
          </button>
        </td>
      </tr>
    `
  });
}

function toggleAddDoctor() {
  const c = $('addDoctorCard');
  if (c) c.style.display = c.style.display === 'none' ? 'block' : 'none';
}

async function handleAddDoctor(e) {
  e.preventDefault();
  const f = e.target, m = $('addDoctorMsg'), b = f.querySelector('[type=submit]');
  say(m, 'Saving specialist...', 'info');
  if (b) b.disabled = true;
  try {
    await api('/admin/api/doctors', { method: 'POST', body: Object.fromEntries(new FormData(f)) });
    say(m, '✅ Doctor added successfully!', 'success');
    f.reset();
    loadDoctors();
  } catch (err) {
    say(m, '❌ ' + err.message, 'error');
  } finally {
    if (b) b.disabled = false;
  }
}

async function deleteDoctor(index, name) {
  if (!confirm('Are you sure you want to remove Dr. ' + name + ' from directory?')) return;
  try {
    await api('/admin/api/doctors?index=' + index, { method: 'DELETE' });
    loadDoctors();
  } catch (e) {
    alert('Failed to delete doctor: ' + e.message);
  }
}

// ---------- Specialties ----------
async function loadSpecialties() {
  const tb = $('specialtyBody');
  if (tb) tb.innerHTML = loadingRow(4);
  try {
    const list = await api('/api/specialties', { auth: false });
    if (!Array.isArray(list) || !list.length) {
      if (tb) tb.innerHTML = msgRow(4, 'No specialties found.');
      return;
    }
    if (tb) {
      tb.innerHTML = list.map((s, i) => `
        <tr>
          <td>${i + 1}</td>
          <td><strong>${esc(s.name || '—')}</strong></td>
          <td>${esc(truncate(s.summary || s.description || '', 100))}</td>
          <td><span class="badge badge-purple">${Array.isArray(s.procedures) ? s.procedures.length : 0} Procedures</span></td>
        </tr>
      `).join('');
    }
  } catch (e) {
    if (tb) tb.innerHTML = msgRow(4, '⚠ Error loading specialties.');
  }
}

// ---------- Panels ----------
async function loadPanels() {
  const grid = $('panelsGrid');
  if (!grid) return;
  grid.innerHTML = '<div style="text-align:center; padding:2rem;"><i class="fa fa-spinner fa-spin"></i> Loading panel partners...</div>';
  try {
    const data = await api('/api/panels', { auth: false });
    const sections = [
      { key: 'tpa', label: 'TPA Partners', color: 'teal' },
      { key: 'insurance', label: 'Insurance Companies', color: 'blue' },
      { key: 'corporate_govt', label: 'Government & Corporate Panels', color: 'purple' }
    ];
    grid.innerHTML = sections.map(sec => {
      const arr = data[sec.key] || [];
      return `
        <div class="panel-card">
          <div class="panel-card-header ${sec.color}">
            <span>${sec.label}</span>
            <span class="panel-count">${arr.length}</span>
          </div>
          <ul class="panel-list">
            ${arr.map(p => `<li><i class="fa fa-circle-check"></i> ${esc(p)}</li>`).join('')}
            ${!arr.length ? '<li style="color:#94a3b8;">None listed</li>' : ''}
          </ul>
        </div>
      `;
    }).join('');
  } catch (e) {
    grid.innerHTML = '<div style="color:#ef4444; padding:1.5rem;">Error loading panels.</div>';
  }
}

// ---------- Settings ----------
async function loadSettings() {
  try {
    const d = await api('/api/hospital', { auth: false });
    setVal('set-name', d.name || '');
    setVal('set-tagline', d.tagline || '');
    setVal('set-emergency', d.emergency_phone || '');
    setVal('set-email', d.email || '');
    setVal('set-address', d.address || '');
  } catch (e) {}
}

async function handleSaveSettings(e) {
  e.preventDefault();
  const f = e.target, m = $('settingsMsg'), b = f.querySelector('[type=submit]');
  say(m, 'Saving settings...', 'info');
  if (b) b.disabled = true;
  try {
    await api('/admin/api/settings', { method: 'POST', body: Object.fromEntries(new FormData(f)) });
    say(m, '✅ Hospital settings updated successfully!', 'success');
  } catch (err) {
    say(m, '❌ ' + err.message, 'error');
  } finally {
    if (b) b.disabled = false;
  }
}

async function handleChangePassword(e) {
  e.preventDefault();
  const m = $('pwdMsg');
  const current = $('pwd-current').value;
  const newpwd = $('pwd-new').value;
  const confirm = $('pwd-confirm').value;

  if (newpwd !== confirm) {
    say(m, '❌ Passwords do not match.', 'error');
    return;
  }

  say(m, 'Updating password...', 'info');
  try {
    await api('/admin/api/settings', {
      method: 'POST',
      body: { changePassword: true, currentPassword: current, newPassword: newpwd }
    });
    say(m, '✅ Password updated! Logging out in 2 seconds...', 'success');
    setTimeout(redirectToLogin, 2000);
  } catch (err) {
    say(m, '❌ ' + err.message, 'error');
  }
}

// ---------- Table Search Filter ----------
function filterTable(tbodyId, query) {
  const tb = $(tbodyId);
  if (!tb) return;
  const q = query.toLowerCase().trim();
  Array.from(tb.rows).forEach(row => {
    row.style.display = row.textContent.toLowerCase().includes(q) ? '' : 'none';
  });
}

// ---------- Export CSV ----------
function exportCSV(type) {
  let rows = [], filename = '';
  if (type === 'appointments' && _appointments.length) {
    filename = 'shreya_appointments_' + new Date().toISOString().slice(0, 10) + '.csv';
    rows.push(['Token', 'Patient Name', 'Phone', 'Specialty', 'Doctor', 'Date', 'Time Slot', 'Status'].join(','));
    _appointments.forEach(a => {
      rows.push([
        a.token, a.patientName || a.name, a.phone,
        a.specialty, docName(a.doctorId || a.doctor), a.date, a.timeSlot || a.slot, a.status || 'CONFIRMED'
      ].map(v => '"' + (v || '') + '"').join(','));
    });
  } else if (type === 'contacts' && _contacts.length) {
    filename = 'shreya_inquiries_' + new Date().toISOString().slice(0, 10) + '.csv';
    rows.push(['Patient Name', 'Phone', 'Email', 'Subject', 'Message', 'Date'].join(','));
    _contacts.forEach(c => {
      rows.push([
        c.name, c.phone, c.email, c.subject, c.message,
        c.createdAt ? c.createdAt.slice(0, 10) : ''
      ].map(v => '"' + (v || '').replace(/"/g, '""') + '"').join(','));
    });
  } else {
    alert('No data available to export.');
    return;
  }

  const blob = new Blob([rows.join('\n')], { type: 'text/csv;charset=utf-8;' });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  a.click();
  URL.revokeObjectURL(url);
}


// ---------- Delete appointment ----------
document.addEventListener('click', e => {
  const b = e.target.closest('[data-delapp]');
  if (b) deleteAppointment(+b.dataset.delapp);
});

async function deleteAppointment(i) {
  const a = _appointments[i];
  if (!a) return;
  const who = a.patientName || a.name || 'this patient';
  if (!confirm(`Are you sure you want to permanently delete the appointment for ${who} (${a.token})?\n\nThis action cannot be undone.`)) return;
  try {
    await api('/admin/api/appointments/' + encodeURIComponent(a.token), { method: 'DELETE' });
    await loadAppointments();
    loadDashboardData();
  } catch (e) {
    if (e.kind !== 'auth') alert('Failed to delete appointment: ' + e.message);
  }
}