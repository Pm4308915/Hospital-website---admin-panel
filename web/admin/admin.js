/**
 * Shreya Hospital — Admin CMS & Operations Controller
 */
const AdminApp = (() => {
  let currentUser = null;
  let cache = { doctors: [], specialties: [], departments: [], services: [], facilities: [], gallery: [], homepage: [], testimonials: [], pages: [], seo: [] };

  const $ = id => document.getElementById(id);
  const esc = s => String(s ?? '').replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;').replace(/'/g, '&#39;');
  const imgSrc = u => (!u ? '' : (u.startsWith('/') || u.startsWith('http') ? u : '/' + u));

  function getCookie(name) {
    const m = document.cookie.match(new RegExp('(?:^|; )' + name + '=([^;]*)'));
    return m ? decodeURIComponent(m[1]) : '';
  }

  async function ensureCsrf() {
    if (!getCookie('XSRF-TOKEN')) {
      await fetch('/admin/api/csrf', { credentials: 'same-origin' }).catch(() => {});
    }
    return getCookie('XSRF-TOKEN');
  }

  async function api(path, { method = 'GET', body } = {}) {
    const headers = {};
    if (method !== 'GET' && method !== 'HEAD') {
      headers['X-XSRF-TOKEN'] = await ensureCsrf();
    }
    if (body !== undefined) {
      headers['Content-Type'] = 'application/json';
    }
    const res = await fetch(path, {
      method,
      credentials: 'same-origin',
      headers,
      body: body !== undefined ? JSON.stringify(body) : undefined
    });
    if (res.status === 401) {
      window.location.href = '/admin/login.html';
      throw new Error('Session expired.');
    }
    const data = await res.json().catch(() => ({}));
    if (!res.ok) {
      throw new Error(data.error || data.message || `Request failed (${res.status})`);
    }
    return data;
  }

  function toast(msg, type = 'success') {
    const el = $('toast');
    el.textContent = msg;
    el.className = `toast show ${type}`;
    setTimeout(() => { el.className = 'toast'; }, 3500);
  }

  function openModal(title, html) {
    $('modalTitle').textContent = title;
    $('modalBody').innerHTML = html;
    $('cmsModal').classList.add('open');
  }

  function closeModal() {
    $('cmsModal').classList.remove('open');
  }

  async function uploadInto(fileInputId, folder, targetUrlInputId, previewImgId) {
    const input = $(fileInputId);
    if (!input || !input.files || !input.files[0]) return;
    const fd = new FormData();
    fd.append('file', input.files[0]);
    fd.append('folder', folder);
    try {
      const csrf = await ensureCsrf();
      const res = await fetch('/admin/api/media/upload', {
        method: 'POST',
        credentials: 'same-origin',
        headers: { 'X-XSRF-TOKEN': csrf },
        body: fd
      });
      const data = await res.json();
      if (!res.ok) throw new Error(data.error || 'Upload failed');
      if (targetUrlInputId && $(targetUrlInputId)) $(targetUrlInputId).value = data.url;
      if (previewImgId && $(previewImgId)) $(previewImgId).src = data.url;
      toast('Image uploaded successfully');
    } catch (e) {
      toast(e.message, 'error');
    }
  }

  // ---------- Navigation ----------
  const TITLES = {
    dashboard: 'Dashboard', doctors: 'Doctor Management', specialties: 'Specialty Management',
    departments: 'Departments', services: 'Medical Services', facilities: 'Facilities',
    appointments: 'Appointments', inquiries: 'Inquiries', gallery: 'Gallery Management',
    homepage: 'Homepage Management', pages: 'Website Pages', settings: 'Hospital Settings',
    seo: 'SEO Settings', profile: 'Admin Profile', logs: 'Activity Logs'
  };

  function nav(section) {
    document.querySelectorAll('.page-section').forEach(s => s.classList.remove('active'));
    document.querySelectorAll('.nav-item').forEach(n => n.classList.remove('active'));
    const sec = $('sec-' + section);
    if (sec) sec.classList.add('active');
    const btn = document.querySelector(`.nav-item[data-section="${section}"]`);
    if (btn) btn.classList.add('active');
    $('topbarTitle').textContent = TITLES[section] || section;
    if (window.innerWidth < 992) $('sidebar').classList.remove('open');

    const map = {
      dashboard: loadDashboard, doctors: loadDoctors, specialties: loadSpecialties,
      departments: loadDepartments, services: loadServices, facilities: loadFacilities,
      appointments: () => loadAppointments(0), inquiries: () => loadInquiries(0),
      gallery: loadGallery, homepage: loadHomepage, pages: loadPages,
      settings: loadSettings, seo: loadSeo, profile: loadProfile, logs: loadLogs
    };
    if (map[section]) map[section]();
  }

  // ---------- Dashboard ----------
  async function loadDashboard() {
    try {
      const st = await api('/admin/api/stats');
      $('st-doctors').textContent = st.totalDoctors ?? 0;
      $('st-specialties').textContent = st.totalSpecialties ?? 0;
      $('st-appts').textContent = st.totalAppointments ?? 0;
      $('st-pending').textContent = st.pendingAppointments ?? 0;
      $('st-confirmed').textContent = st.confirmedAppointments ?? 0;
      $('st-inquiries').textContent = st.totalInquiries ?? 0;
      $('badge-appts').textContent = st.totalAppointments ?? 0;
      $('badge-inqs').textContent = st.unreadInquiries ?? 0;

      const appts = st.recentAppointments || [];
      $('dash-recent-appts').innerHTML = appts.length ? appts.slice(0, 6).map(a => `
        <tr>
          <td><strong>${esc(a.token)}</strong></td>
          <td>${esc(a.patientName)}</td>
          <td>${esc(a.doctorName)}</td>
          <td>${esc(a.appointmentDate)}</td>
          <td>${statusBadge(a.status)}</td>
        </tr>`).join('') : '<tr><td colspan="5">No appointments yet.</td></tr>';

      const logs = st.recentActivity || [];
      $('dash-recent-logs').innerHTML = logs.length ? logs.slice(0, 6).map(l => `
        <tr>
          <td>${esc(l.actorUsername)}</td>
          <td><span class="badge badge-blue">${esc(l.action)}</span></td>
          <td>${esc(l.entityType || '')}</td>
          <td>${esc((l.createdAt || '').replace('T', ' ').slice(0, 16))}</td>
        </tr>`).join('') : '<tr><td colspan="4">No recent activity.</td></tr>';
    } catch (e) {
      toast(e.message, 'error');
    }
  }

  function statusBadge(st) {
    const cls = st === 'CONFIRMED' ? 'badge-green' : st === 'COMPLETED' ? 'badge-blue' : st === 'CANCELLED' ? 'badge-red' : 'badge-amber';
    return `<span class="badge ${cls}">${esc(st)}</span>`;
  }

  // ---------- Doctors CRUD ----------
  async function loadDoctors() {
    const [docs, specs, depts] = await Promise.all([
      api('/admin/api/doctors'),
      api('/admin/api/specialties'),
      api('/admin/api/departments')
    ]);
    cache.doctors = docs; cache.specialties = specs; cache.departments = depts;
    $('doctors-tbody').innerHTML = docs.length ? docs.map(d => `
      <tr>
        <td><img src="${esc(imgSrc(d.photoUrl) || '/images/Doctor-icon-768x768@2x-150x150.png')}" class="img-preview" onerror="this.src='/images/Doctor-icon-768x768@2x-150x150.png'" /></td>
        <td><strong>${esc(d.fullName)}</strong><br><small style="color:var(--muted)">${esc(d.qualification)} • ${esc(d.designation || '')}</small></td>
        <td>${esc(d.specialtyName || d.departmentName || '—')}</td>
        <td><small>${esc(d.consultationDays || '')}<br>${esc(d.consultationHours || '')}</small></td>
        <td>${d.displayOrder}</td>
        <td>
          <span class="badge ${d.active ? 'badge-green' : 'badge-gray'}">${d.active ? 'Active' : 'Inactive'}</span>
          ${d.featured ? '<span class="badge badge-blue">Featured</span>' : ''}
        </td>
        <td>
          <button class="btn btn-outline btn-sm" onclick="AdminApp.openDoctorModal(${d.id})">Edit</button>
          <button class="btn btn-outline btn-sm" onclick="AdminApp.toggleDoctor(${d.id})">${d.active ? 'Disable' : 'Enable'}</button>
          <button class="btn btn-danger btn-sm" onclick="AdminApp.deleteDoctor(${d.id})">Delete</button>
        </td>
      </tr>`).join('') : '<tr><td colspan="7">No doctors found.</td></tr>';
  }

  async function openDoctorModal(id) {
    if (!cache.specialties.length) await loadDoctors();
    const d = id ? cache.doctors.find(x => x.id === id) : {};
    openModal(id ? 'Edit Doctor' : 'Add Doctor', `
      <form id="doctorForm" style="display:grid;gap:0.85rem;">
        <div class="grid-2">
          <div class="form-group"><label>Full Name *</label><input name="fullName" value="${esc(d.fullName || '')}" required /></div>
          <div class="form-group"><label>Qualification *</label><input name="qualification" value="${esc(d.qualification || '')}" required /></div>
          <div class="form-group"><label>Designation</label><input name="designation" value="${esc(d.designation || '')}" /></div>
          <div class="form-group"><label>Experience</label><input name="experience" value="${esc(d.experience || '')}" placeholder="e.g. 12+ Years" /></div>
          <div class="form-group"><label>Specialty</label>
            <select name="specialtyId">
              <option value="">-- Select Specialty --</option>
              ${cache.specialties.map(s => `<option value="${s.id}" ${d.specialtyId === s.id ? 'selected' : ''}>${esc(s.name)}</option>`).join('')}
            </select>
          </div>
          <div class="form-group"><label>Department</label>
            <select name="departmentId">
              <option value="">-- Select Department --</option>
              ${cache.departments.map(dp => `<option value="${dp.id}" ${d.departmentId === dp.id ? 'selected' : ''}>${esc(dp.name)}</option>`).join('')}
            </select>
          </div>
          <div class="form-group"><label>Consultation Days</label><input name="consultationDays" value="${esc(d.consultationDays || 'Monday to Saturday')}" /></div>
          <div class="form-group"><label>Consultation Hours</label><input name="consultationHours" value="${esc(d.consultationHours || '')}" placeholder="10:00 AM - 02:00 PM" /></div>
          <div class="form-group"><label>Available Days (comma-separated)</label><input name="availableDaysStr" value="${esc((d.availableDays || ['MONDAY','TUESDAY','WEDNESDAY','THURSDAY','FRIDAY','SATURDAY']).join(', '))}" /></div>
          <div class="form-group"><label>Available Slots (morning, afternoon, evening)</label><input name="availableSlotsStr" value="${esc((d.availableSlots || ['morning','evening']).join(', '))}" /></div>
          <div class="form-group"><label>Registration No.</label><input name="regNo" value="${esc(d.regNo || '')}" /></div>
          <div class="form-group"><label>Display Order</label><input name="displayOrder" type="number" value="${d.displayOrder ?? 0}" /></div>
        </div>
        <div class="form-group">
          <label>Photo URL or Upload</label>
          <div style="display:flex;gap:0.65rem;align-items:center;">
            <img id="doc-prev" src="${esc(imgSrc(d.photoUrl) || '/images/Doctor-icon-768x768@2x-150x150.png')}" class="img-preview" />
            <input name="photoUrl" id="doc-photo-url" value="${esc(d.photoUrl || '')}" />
            <input type="file" id="doc-photo-file" accept="image/*" style="max-width:190px;" onchange="AdminApp.uploadInto('doc-photo-file','doctors','doc-photo-url','doc-prev')" />
          </div>
        </div>
        <div class="form-group"><label>Short Description</label><textarea name="shortDescription" rows="2">${esc(d.shortDescription || '')}</textarea></div>
        <div class="form-group"><label>Full Biography</label><textarea name="fullBiography" rows="3">${esc(d.fullBiography || '')}</textarea></div>
        <div style="display:flex;gap:1.5rem;">
          <label><input type="checkbox" name="active" ${d.active !== false ? 'checked' : ''} /> Active</label>
          <label><input type="checkbox" name="featured" ${d.featured ? 'checked' : ''} /> Featured on Homepage</label>
        </div>
        <button type="submit" class="btn btn-primary">Save Doctor</button>
      </form>
    `);
    $('doctorForm').onsubmit = async (e) => {
      e.preventDefault();
      const f = e.target;
      const payload = {
        fullName: f.fullName.value.trim(),
        qualification: f.qualification.value.trim(),
        designation: f.designation.value.trim(),
        experience: f.experience.value.trim(),
        specialtyId: f.specialtyId.value ? Number(f.specialtyId.value) : null,
        departmentId: f.departmentId.value ? Number(f.departmentId.value) : null,
        consultationDays: f.consultationDays.value.trim(),
        consultationHours: f.consultationHours.value.trim(),
        availableDays: f.availableDaysStr.value.split(',').map(s => s.trim().toUpperCase()).filter(Boolean),
        availableSlots: f.availableSlotsStr.value.split(',').map(s => s.trim().toLowerCase()).filter(Boolean),
        regNo: f.regNo.value.trim(),
        displayOrder: Number(f.displayOrder.value || 0),
        photoUrl: f.photoUrl.value.trim(),
        shortDescription: f.shortDescription.value.trim(),
        fullBiography: f.fullBiography.value.trim(),
        active: f.active.checked,
        featured: f.featured.checked
      };
      try {
        if (id) await api(`/admin/api/doctors/${id}`, { method: 'PUT', body: payload });
        else await api('/admin/api/doctors', { method: 'POST', body: payload });
        closeModal();
        toast('Doctor saved');
        loadDoctors();
      } catch (err) { toast(err.message, 'error'); }
    };
  }

  async function toggleDoctor(id) {
    try { await api(`/admin/api/doctors/${id}/toggle`, { method: 'PATCH' }); toast('Doctor status updated'); loadDoctors(); }
    catch (e) { toast(e.message, 'error'); }
  }

  async function deleteDoctor(id) {
    if (!confirm('Delete this doctor?')) return;
    try { await api(`/admin/api/doctors/${id}`, { method: 'DELETE' }); toast('Doctor deleted'); loadDoctors(); }
    catch (e) { toast(e.message, 'error'); }
  }

  // ---------- Specialties CRUD ----------
  async function loadSpecialties() {
    const list = await api('/admin/api/specialties');
    cache.specialties = list;
    $('specialties-tbody').innerHTML = list.length ? list.map(s => `
      <tr>
        <td>${s.imageUrl ? `<img src="${esc(imgSrc(s.imageUrl))}" class="img-preview" />` : '—'}</td>
        <td><strong>${esc(s.name)}</strong><br><small style="color:var(--muted)">/${esc(s.slug)}</small></td>
        <td>${esc(s.badge || '—')}</td>
        <td>${s.opdAvailable ? 'Yes' : 'No'}</td>
        <td>${s.featured ? '<span class="badge badge-blue">Featured</span>' : '—'}</td>
        <td>${s.displayOrder}</td>
        <td><span class="badge ${s.active ? 'badge-green' : 'badge-gray'}">${s.active ? 'Active' : 'Inactive'}</span></td>
        <td>
          <button class="btn btn-outline btn-sm" onclick="AdminApp.openSpecialtyModal(${s.id})">Edit</button>
          <button class="btn btn-danger btn-sm" onclick="AdminApp.deleteSpecialty(${s.id})">Delete</button>
        </td>
      </tr>`).join('') : '<tr><td colspan="8">No specialties.</td></tr>';
  }

  function openSpecialtyModal(id) {
    const s = id ? cache.specialties.find(x => x.id === id) : {};
    openModal(id ? 'Edit Specialty' : 'Add Specialty', `
      <form id="specForm" style="display:grid;gap:0.85rem;">
        <div class="grid-2">
          <div class="form-group"><label>Name *</label><input name="name" value="${esc(s.name || '')}" required /></div>
          <div class="form-group"><label>Badge</label><input name="badge" value="${esc(s.badge || '')}" placeholder="e.g. Center of Excellence" /></div>
          <div class="form-group"><label>FontAwesome Icon</label><input name="icon" value="${esc(s.icon || 'fa-stethoscope')}" /></div>
          <div class="form-group"><label>Display Order</label><input name="displayOrder" type="number" value="${s.displayOrder ?? 0}" /></div>
        </div>
        <div class="form-group">
          <label>Image URL or Upload</label>
          <div style="display:flex;gap:0.65rem;align-items:center;">
            <img id="spec-prev" src="${esc(imgSrc(s.imageUrl) || '/images/our-hospital.png')}" class="img-preview" />
            <input name="imageUrl" id="spec-img-url" value="${esc(s.imageUrl || '')}" />
            <input type="file" id="spec-img-file" accept="image/*" style="max-width:190px;" onchange="AdminApp.uploadInto('spec-img-file','specialties','spec-img-url','spec-prev')" />
          </div>
        </div>
        <div class="form-group"><label>Short Description</label><textarea name="shortDescription" rows="2">${esc(s.shortDescription || '')}</textarea></div>
        <div class="form-group"><label>Detailed Description</label><textarea name="detailedDescription" rows="3">${esc(s.detailedDescription || '')}</textarea></div>
        <div class="form-group"><label>Procedures (one per line)</label><textarea name="proceduresText" rows="4">${esc((s.procedures || []).join('\n'))}</textarea></div>
        <div style="display:flex;gap:1.5rem;">
          <label><input type="checkbox" name="opdAvailable" ${s.opdAvailable !== false ? 'checked' : ''} /> OPD Available</label>
          <label><input type="checkbox" name="featured" ${s.featured ? 'checked' : ''} /> Featured</label>
          <label><input type="checkbox" name="active" ${s.active !== false ? 'checked' : ''} /> Active</label>
        </div>
        <button type="submit" class="btn btn-primary">Save Specialty</button>
      </form>
    `);
    $('specForm').onsubmit = async (e) => {
      e.preventDefault();
      const f = e.target;
      const payload = {
        name: f.name.value.trim(),
        badge: f.badge.value.trim(),
        icon: f.icon.value.trim(),
        displayOrder: Number(f.displayOrder.value || 0),
        imageUrl: f.imageUrl.value.trim(),
        shortDescription: f.shortDescription.value.trim(),
        detailedDescription: f.detailedDescription.value.trim(),
        procedures: f.proceduresText.value.split('\n').map(x => x.trim()).filter(Boolean),
        opdAvailable: f.opdAvailable.checked,
        featured: f.featured.checked,
        active: f.active.checked
      };
      try {
        if (id) await api(`/admin/api/specialties/${id}`, { method: 'PUT', body: payload });
        else await api('/admin/api/specialties', { method: 'POST', body: payload });
        closeModal(); toast('Specialty saved'); loadSpecialties();
      } catch (err) { toast(err.message, 'error'); }
    };
  }

  async function deleteSpecialty(id) {
    if (!confirm('Delete this specialty?')) return;
    try { await api(`/admin/api/specialties/${id}`, { method: 'DELETE' }); toast('Specialty deleted'); loadSpecialties(); }
    catch (e) { toast(e.message, 'error'); }
  }

  // ---------- Departments CRUD ----------
  async function loadDepartments() {
    const list = await api('/admin/api/departments');
    cache.departments = list;
    $('departments-tbody').innerHTML = list.length ? list.map(d => `
      <tr>
        <td><strong>${esc(d.name)}</strong></td>
        <td>${esc(d.headDoctorName || '—')}</td>
        <td>${esc(d.floorLocation || '—')}</td>
        <td>${esc(d.phoneExt || '—')}</td>
        <td>${d.displayOrder}</td>
        <td><span class="badge ${d.active ? 'badge-green' : 'badge-gray'}">${d.active ? 'Active' : 'Inactive'}</span></td>
        <td>
          <button class="btn btn-outline btn-sm" onclick="AdminApp.openDepartmentModal(${d.id})">Edit</button>
          <button class="btn btn-danger btn-sm" onclick="AdminApp.deleteDepartment(${d.id})">Delete</button>
        </td>
      </tr>`).join('') : '<tr><td colspan="7">No departments.</td></tr>';
  }

  function openDepartmentModal(id) {
    const d = id ? cache.departments.find(x => x.id === id) : {};
    openModal(id ? 'Edit Department' : 'Add Department', `
      <form id="deptForm" style="display:grid;gap:0.85rem;">
        <div class="grid-2">
          <div class="form-group"><label>Name *</label><input name="name" value="${esc(d.name || '')}" required /></div>
          <div class="form-group"><label>Head Doctor</label><input name="headDoctorName" value="${esc(d.headDoctorName || '')}" /></div>
          <div class="form-group"><label>Floor Location</label><input name="floorLocation" value="${esc(d.floorLocation || '')}" /></div>
          <div class="form-group"><label>Phone Ext</label><input name="phoneExt" value="${esc(d.phoneExt || '')}" /></div>
          <div class="form-group"><label>Display Order</label><input name="displayOrder" type="number" value="${d.displayOrder ?? 0}" /></div>
        </div>
        <div class="form-group"><label>Description</label><textarea name="description" rows="3">${esc(d.description || '')}</textarea></div>
        <label><input type="checkbox" name="active" ${d.active !== false ? 'checked' : ''} /> Active</label>
        <button type="submit" class="btn btn-primary">Save Department</button>
      </form>
    `);
    $('deptForm').onsubmit = async (e) => {
      e.preventDefault();
      const f = e.target;
      const payload = {
        name: f.name.value.trim(), headDoctorName: f.headDoctorName.value.trim(),
        floorLocation: f.floorLocation.value.trim(), phoneExt: f.phoneExt.value.trim(),
        displayOrder: Number(f.displayOrder.value || 0), description: f.description.value.trim(),
        active: f.active.checked
      };
      try {
        if (id) await api(`/admin/api/departments/${id}`, { method: 'PUT', body: payload });
        else await api('/admin/api/departments', { method: 'POST', body: payload });
        closeModal(); toast('Department saved'); loadDepartments();
      } catch (err) { toast(err.message, 'error'); }
    };
  }

  async function deleteDepartment(id) {
    if (!confirm('Delete this department?')) return;
    try { await api(`/admin/api/departments/${id}`, { method: 'DELETE' }); toast('Department deleted'); loadDepartments(); }
    catch (e) { toast(e.message, 'error'); }
  }

  // ---------- Services CRUD ----------
  async function loadServices() {
    const list = await api('/admin/api/services');
    cache.services = list;
    $('services-tbody').innerHTML = list.length ? list.map(s => `
      <tr>
        <td>${s.imageUrl ? `<img src="${esc(imgSrc(s.imageUrl))}" class="img-preview" />` : '—'}</td>
        <td><strong>${esc(s.title)}</strong></td>
        <td>${s.featured ? '<span class="badge badge-blue">Featured</span>' : '—'}</td>
        <td>${s.displayOrder}</td>
        <td><span class="badge ${s.active ? 'badge-green' : 'badge-gray'}">${s.active ? 'Active' : 'Inactive'}</span></td>
        <td>
          <button class="btn btn-outline btn-sm" onclick="AdminApp.openServiceModal(${s.id})">Edit</button>
          <button class="btn btn-danger btn-sm" onclick="AdminApp.deleteService(${s.id})">Delete</button>
        </td>
      </tr>`).join('') : '<tr><td colspan="6">No services.</td></tr>';
  }

  function openServiceModal(id) {
    const s = id ? cache.services.find(x => x.id === id) : {};
    openModal(id ? 'Edit Service' : 'Add Service', `
      <form id="svcForm" style="display:grid;gap:0.85rem;">
        <div class="grid-2">
          <div class="form-group"><label>Title *</label><input name="title" value="${esc(s.title || '')}" required /></div>
          <div class="form-group"><label>Icon</label><input name="icon" value="${esc(s.icon || 'fa-heart-pulse')}" /></div>
          <div class="form-group"><label>Display Order</label><input name="displayOrder" type="number" value="${s.displayOrder ?? 0}" /></div>
        </div>
        <div class="form-group">
          <label>Image URL or Upload</label>
          <div style="display:flex;gap:0.65rem;align-items:center;">
            <img id="svc-prev" src="${esc(imgSrc(s.imageUrl) || '/images/our-hospital.png')}" class="img-preview" />
            <input name="imageUrl" id="svc-img-url" value="${esc(s.imageUrl || '')}" />
            <input type="file" id="svc-img-file" accept="image/*" style="max-width:190px;" onchange="AdminApp.uploadInto('svc-img-file','services','svc-img-url','svc-prev')" />
          </div>
        </div>
        <div class="form-group"><label>Short Description</label><textarea name="shortDescription" rows="2">${esc(s.shortDescription || '')}</textarea></div>
        <div class="form-group"><label>Detailed Description</label><textarea name="detailedDescription" rows="3">${esc(s.detailedDescription || '')}</textarea></div>
        <div style="display:flex;gap:1.5rem;">
          <label><input type="checkbox" name="featured" ${s.featured ? 'checked' : ''} /> Featured</label>
          <label><input type="checkbox" name="active" ${s.active !== false ? 'checked' : ''} /> Active</label>
        </div>
        <button type="submit" class="btn btn-primary">Save Service</button>
      </form>
    `);
    $('svcForm').onsubmit = async (e) => {
      e.preventDefault();
      const f = e.target;
      const payload = {
        title: f.title.value.trim(), icon: f.icon.value.trim(),
        displayOrder: Number(f.displayOrder.value || 0), imageUrl: f.imageUrl.value.trim(),
        shortDescription: f.shortDescription.value.trim(), detailedDescription: f.detailedDescription.value.trim(),
        featured: f.featured.checked, active: f.active.checked
      };
      try {
        if (id) await api(`/admin/api/services/${id}`, { method: 'PUT', body: payload });
        else await api('/admin/api/services', { method: 'POST', body: payload });
        closeModal(); toast('Service saved'); loadServices();
      } catch (err) { toast(err.message, 'error'); }
    };
  }

  async function deleteService(id) {
    if (!confirm('Delete this service?')) return;
    try { await api(`/admin/api/services/${id}`, { method: 'DELETE' }); toast('Service deleted'); loadServices(); }
    catch (e) { toast(e.message, 'error'); }
  }

  // ---------- Facilities CRUD ----------
  async function loadFacilities() {
    const list = await api('/admin/api/facilities');
    cache.facilities = list;
    $('facilities-tbody').innerHTML = list.length ? list.map(f => `
      <tr>
        <td>${f.imageUrl ? `<img src="${esc(imgSrc(f.imageUrl))}" class="img-preview" />` : '—'}</td>
        <td><strong>${esc(f.title)}</strong></td>
        <td>${esc(f.highlight || '—')}</td>
        <td>${f.featured ? '<span class="badge badge-blue">Featured</span>' : '—'}</td>
        <td>${f.displayOrder}</td>
        <td><span class="badge ${f.active ? 'badge-green' : 'badge-gray'}">${f.active ? 'Active' : 'Inactive'}</span></td>
        <td>
          <button class="btn btn-outline btn-sm" onclick="AdminApp.openFacilityModal(${f.id})">Edit</button>
          <button class="btn btn-danger btn-sm" onclick="AdminApp.deleteFacility(${f.id})">Delete</button>
        </td>
      </tr>`).join('') : '<tr><td colspan="7">No facilities.</td></tr>';
  }

  function openFacilityModal(id) {
    const fac = id ? cache.facilities.find(x => x.id === id) : {};
    openModal(id ? 'Edit Facility' : 'Add Facility', `
      <form id="facForm" style="display:grid;gap:0.85rem;">
        <div class="grid-2">
          <div class="form-group"><label>Title *</label><input name="title" value="${esc(fac.title || '')}" required /></div>
          <div class="form-group"><label>Highlight Badge</label><input name="highlight" value="${esc(fac.highlight || '')}" /></div>
          <div class="form-group"><label>Display Order</label><input name="displayOrder" type="number" value="${fac.displayOrder ?? 0}" /></div>
        </div>
        <div class="form-group">
          <label>Image URL or Upload</label>
          <div style="display:flex;gap:0.65rem;align-items:center;">
            <img id="fac-prev" src="${esc(imgSrc(fac.imageUrl) || '/images/our-hospital.png')}" class="img-preview" />
            <input name="imageUrl" id="fac-img-url" value="${esc(fac.imageUrl || '')}" />
            <input type="file" id="fac-img-file" accept="image/*" style="max-width:190px;" onchange="AdminApp.uploadInto('fac-img-file','facilities','fac-img-url','fac-prev')" />
          </div>
        </div>
        <div class="form-group"><label>Description</label><textarea name="description" rows="3">${esc(fac.description || '')}</textarea></div>
        <div style="display:flex;gap:1.5rem;">
          <label><input type="checkbox" name="featured" ${fac.featured ? 'checked' : ''} /> Featured</label>
          <label><input type="checkbox" name="active" ${fac.active !== false ? 'checked' : ''} /> Active</label>
        </div>
        <button type="submit" class="btn btn-primary">Save Facility</button>
      </form>
    `);
    $('facForm').onsubmit = async (e) => {
      e.preventDefault();
      const f = e.target;
      const payload = {
        title: f.title.value.trim(), highlight: f.highlight.value.trim(),
        displayOrder: Number(f.displayOrder.value || 0), imageUrl: f.imageUrl.value.trim(),
        description: f.description.value.trim(), featured: f.featured.checked, active: f.active.checked
      };
      try {
        if (id) await api(`/admin/api/facilities/${id}`, { method: 'PUT', body: payload });
        else await api('/admin/api/facilities', { method: 'POST', body: payload });
        closeModal(); toast('Facility saved'); loadFacilities();
      } catch (err) { toast(err.message, 'error'); }
    };
  }

  async function deleteFacility(id) {
    if (!confirm('Delete this facility?')) return;
    try { await api(`/admin/api/facilities/${id}`, { method: 'DELETE' }); toast('Facility deleted'); loadFacilities(); }
    catch (e) { toast(e.message, 'error'); }
  }

  // ---------- Appointments ----------
  async function loadAppointments(page = 0) {
    if ($('appt-specialty').options.length <= 1) {
      try {
        const specs = await api('/api/specialties');
        specs.forEach(s => {
          const o = document.createElement('option');
          o.value = s.slug; o.textContent = s.name;
          $('appt-specialty').appendChild(o);
        });
      } catch (e) {}
    }
    const params = new URLSearchParams({ page, size: 15 });
    if ($('appt-q').value.trim()) params.set('q', $('appt-q').value.trim());
    if ($('appt-date').value) params.set('date', $('appt-date').value);
    if ($('appt-status').value) params.set('status', $('appt-status').value);
    if ($('appt-specialty').value) params.set('specialty', $('appt-specialty').value);

    const data = await api('/admin/api/appointments?' + params.toString());
    const rows = data.content || [];
    $('appointments-tbody').innerHTML = rows.length ? rows.map(a => `
      <tr>
        <td><strong>${esc(a.token)}</strong></td>
        <td><strong>${esc(a.patientName)}</strong><br><small>${esc(a.genderAge || '')}</small></td>
        <td>${esc(a.phone)}<br><small>${esc(a.email || '')}</small></td>
        <td>${esc(a.specialtyName || a.specialtySlug)}<br><small>${esc(a.doctorName)}</small></td>
        <td>${esc(a.appointmentDate)}<br><small>${esc(a.timeSlot)}</small></td>
        <td>${statusBadge(a.status)}</td>
        <td style="white-space:nowrap;">
          <button class="btn btn-outline btn-sm" onclick="AdminApp.setApptStatus(${a.id},'CONFIRMED')">Confirm</button>
          <button class="btn btn-outline btn-sm" onclick="AdminApp.setApptStatus(${a.id},'COMPLETED')">Complete</button>
          <button class="btn btn-outline btn-sm" onclick="AdminApp.setApptStatus(${a.id},'CANCELLED')">Cancel</button>
          <button class="btn btn-danger btn-sm" onclick="AdminApp.deleteAppt(${a.id})">Delete</button>
        </td>
      </tr>`).join('') : '<tr><td colspan="7">No appointments found.</td></tr>';

    const pg = $('appt-pagination');
    pg.innerHTML = '';
    for (let i = 0; i < (data.totalPages || 0); i++) {
      const b = document.createElement('button');
      b.className = `btn btn-sm ${i === data.number ? 'btn-primary' : 'btn-outline'}`;
      b.textContent = i + 1;
      b.onclick = () => loadAppointments(i);
      pg.appendChild(b);
    }
  }

  async function setApptStatus(id, status) {
    try {
      await api(`/admin/api/appointments/${id}/status`, { method: 'PATCH', body: { status } });
      toast(`Appointment marked ${status}`);
      loadAppointments(0);
    } catch (e) { toast(e.message, 'error'); }
  }

  async function deleteAppt(id) {
    if (!confirm('Delete this appointment permanently?')) return;
    try { await api(`/admin/api/appointments/${id}`, { method: 'DELETE' }); toast('Appointment deleted'); loadAppointments(0); }
    catch (e) { toast(e.message, 'error'); }
  }

  // ---------- Inquiries ----------
  async function loadInquiries(page = 0) {
    const params = new URLSearchParams({ page, size: 20 });
    if ($('inq-q').value.trim()) params.set('q', $('inq-q').value.trim());
    if ($('inq-read').value !== '') params.set('read', $('inq-read').value);
    if ($('inq-resolved').value !== '') params.set('resolved', $('inq-resolved').value);

    const data = await api('/admin/api/inquiries?' + params.toString());
    const rows = data.content || [];
    $('inquiries-tbody').innerHTML = rows.length ? rows.map(i => `
      <tr>
        <td><strong>${esc(i.inquiryCode)}</strong></td>
        <td><strong>${esc(i.name)}</strong><br><small>${esc(i.phone)} ${i.email ? '• ' + esc(i.email) : ''}</small></td>
        <td><strong>${esc(i.subject)}</strong><br><small>${esc(i.message)}</small>${i.internalNotes ? `<br><small style="color:var(--primary)">Note: ${esc(i.internalNotes)}</small>` : ''}</td>
        <td>
          <span class="badge ${i.read ? 'badge-gray' : 'badge-amber'}">${i.read ? 'Read' : 'Unread'}</span>
          <span class="badge ${i.resolved ? 'badge-green' : 'badge-blue'}">${i.resolved ? 'Resolved' : 'Open'}</span>
        </td>
        <td><small>${esc((i.createdAt || '').replace('T', ' ').slice(0, 16))}</small></td>
        <td style="white-space:nowrap;">
          <button class="btn btn-outline btn-sm" onclick="AdminApp.patchInquiry(${i.id}, {read: ${!i.read}})">${i.read ? 'Unread' : 'Mark Read'}</button>
          <button class="btn btn-outline btn-sm" onclick="AdminApp.patchInquiry(${i.id}, {resolved: ${!i.resolved}})">${i.resolved ? 'Reopen' : 'Resolve'}</button>
          <button class="btn btn-outline btn-sm" onclick="AdminApp.noteInquiry(${i.id}, '${esc(i.internalNotes || '')}')">Note</button>
          <button class="btn btn-danger btn-sm" onclick="AdminApp.deleteInquiry(${i.id})">Delete</button>
        </td>
      </tr>`).join('') : '<tr><td colspan="6">No inquiries found.</td></tr>';
  }

  async function patchInquiry(id, body) {
    try { await api(`/admin/api/inquiries/${id}`, { method: 'PATCH', body }); toast('Inquiry updated'); loadInquiries(0); }
    catch (e) { toast(e.message, 'error'); }
  }

  function noteInquiry(id, existing) {
    openModal('Internal Administrative Note', `
      <form id="inqNoteForm">
        <div class="form-group"><label>Internal Note (never exposed publicly)</label><textarea name="notes" rows="4">${esc(existing)}</textarea></div>
        <button type="submit" class="btn btn-primary">Save Note</button>
      </form>
    `);
    $('inqNoteForm').onsubmit = async (e) => {
      e.preventDefault();
      await patchInquiry(id, { internalNotes: e.target.notes.value.trim(), read: true });
      closeModal();
    };
  }

  async function deleteInquiry(id) {
    if (!confirm('Delete this inquiry?')) return;
    try { await api(`/admin/api/inquiries/${id}`, { method: 'DELETE' }); toast('Inquiry deleted'); loadInquiries(0); }
    catch (e) { toast(e.message, 'error'); }
  }

  // ---------- Gallery ----------
  async function loadGallery() {
    const list = await api('/admin/api/gallery');
    cache.gallery = list;
    $('gallery-tbody').innerHTML = list.length ? list.map(g => `
      <tr>
        <td><img src="${esc(imgSrc(g.imageUrl))}" class="img-preview" /></td>
        <td><strong>${esc(g.title)}</strong><br><small>${esc(g.description || '')}</small></td>
        <td>${esc(g.category)}</td>
        <td>${g.displayOrder}</td>
        <td><span class="badge ${g.active ? 'badge-green' : 'badge-gray'}">${g.active ? 'Active' : 'Hidden'}</span></td>
        <td>
          <button class="btn btn-outline btn-sm" onclick="AdminApp.openGalleryModal(${g.id})">Edit</button>
          <button class="btn btn-danger btn-sm" onclick="AdminApp.deleteGallery(${g.id})">Delete</button>
        </td>
      </tr>`).join('') : '<tr><td colspan="6">No gallery images.</td></tr>';
  }

  function openGalleryModal(id) {
    const g = id ? cache.gallery.find(x => x.id === id) : {};
    openModal(id ? 'Edit Gallery Image' : 'Add Gallery Image', `
      <form id="galForm" style="display:grid;gap:0.85rem;">
        <div class="grid-2">
          <div class="form-group"><label>Title *</label><input name="title" value="${esc(g.title || '')}" required /></div>
          <div class="form-group"><label>Category *</label><input name="category" value="${esc(g.category || 'Campus')}" required /></div>
          <div class="form-group"><label>Display Order</label><input name="displayOrder" type="number" value="${g.displayOrder ?? 0}" /></div>
        </div>
        <div class="form-group">
          <label>Image URL or Upload *</label>
          <div style="display:flex;gap:0.65rem;align-items:center;">
            <img id="gal-prev" src="${esc(imgSrc(g.imageUrl) || '/images/our-hospital.png')}" class="img-preview" />
            <input name="imageUrl" id="gal-img-url" value="${esc(g.imageUrl || '')}" required />
            <input type="file" id="gal-img-file" accept="image/*" style="max-width:190px;" onchange="AdminApp.uploadInto('gal-img-file','gallery','gal-img-url','gal-prev')" />
          </div>
        </div>
        <div class="form-group"><label>Description</label><textarea name="description" rows="2">${esc(g.description || '')}</textarea></div>
        <label><input type="checkbox" name="active" ${g.active !== false ? 'checked' : ''} /> Active</label>
        <button type="submit" class="btn btn-primary">Save Image</button>
      </form>
    `);
    $('galForm').onsubmit = async (e) => {
      e.preventDefault();
      const f = e.target;
      const payload = {
        title: f.title.value.trim(), category: f.category.value.trim(),
        displayOrder: Number(f.displayOrder.value || 0), imageUrl: f.imageUrl.value.trim(),
        description: f.description.value.trim(), active: f.active.checked
      };
      try {
        if (id) await api(`/admin/api/gallery/${id}`, { method: 'PUT', body: payload });
        else await api('/admin/api/gallery', { method: 'POST', body: payload });
        closeModal(); toast('Gallery updated'); loadGallery();
      } catch (err) { toast(err.message, 'error'); }
    };
  }

  async function deleteGallery(id) {
    if (!confirm('Delete this gallery image?')) return;
    try { await api(`/admin/api/gallery/${id}`, { method: 'DELETE' }); toast('Gallery image deleted'); loadGallery(); }
    catch (e) { toast(e.message, 'error'); }
  }

  // ---------- Homepage & Testimonials ----------
  async function loadHomepage() {
    const [secs, tests] = await Promise.all([api('/admin/api/homepage'), api('/admin/api/testimonials')]);
    cache.homepage = secs; cache.testimonials = tests;
    $('homepage-tbody').innerHTML = secs.map(s => `
      <tr>
        <td><strong>${esc(s.sectionKey)}</strong></td>
        <td>${esc(s.title || '')}</td>
        <td>${esc(s.ctaText || '—')}</td>
        <td>${s.displayOrder}</td>
        <td><span class="badge ${s.active ? 'badge-green' : 'badge-gray'}">${s.active ? 'Active' : 'Hidden'}</span></td>
        <td><button class="btn btn-outline btn-sm" onclick="AdminApp.openHomepageModal(${s.id})">Edit</button></td>
      </tr>`).join('');

    $('testimonials-tbody').innerHTML = tests.map(t => `
      <tr>
        <td><strong>${esc(t.patientName)}</strong></td>
        <td>${esc(t.treatmentOrDepartment || '')}</td>
        <td>${'★'.repeat(t.rating || 5)}</td>
        <td><small>${esc(t.quote)}</small></td>
        <td><span class="badge ${t.active ? 'badge-green' : 'badge-gray'}">${t.active ? 'Active' : 'Hidden'}</span></td>
        <td>
          <button class="btn btn-outline btn-sm" onclick="AdminApp.openTestimonialModal(${t.id})">Edit</button>
          <button class="btn btn-danger btn-sm" onclick="AdminApp.deleteTestimonial(${t.id})">Delete</button>
        </td>
      </tr>`).join('');
  }

  function openHomepageModal(id) {
    const s = id ? cache.homepage.find(x => x.id === id) : {};
    openModal('Homepage Section', `
      <form id="hpForm" style="display:grid;gap:0.85rem;">
        <div class="grid-2">
          <div class="form-group"><label>Section Key *</label><input name="sectionKey" value="${esc(s.sectionKey || '')}" ${id ? 'readonly' : ''} required /></div>
          <div class="form-group"><label>Display Order</label><input name="displayOrder" type="number" value="${s.displayOrder ?? 1}" /></div>
        </div>
        <div class="form-group"><label>Title / Heading</label><input name="title" value="${esc(s.title || '')}" /></div>
        <div class="form-group"><label>Subtitle / Badge</label><input name="subtitle" value="${esc(s.subtitle || '')}" /></div>
        <div class="form-group"><label>Description</label><textarea name="description" rows="3">${esc(s.description || '')}</textarea></div>
        <div class="grid-2">
          <div class="form-group"><label>Primary CTA Text</label><input name="ctaText" value="${esc(s.ctaText || '')}" /></div>
          <div class="form-group"><label>Primary CTA Link</label><input name="ctaLink" value="${esc(s.ctaLink || '')}" /></div>
          <div class="form-group"><label>Secondary CTA Text</label><input name="ctaSecondaryText" value="${esc(s.ctaSecondaryText || '')}" /></div>
          <div class="form-group"><label>Secondary CTA Link</label><input name="ctaSecondaryLink" value="${esc(s.ctaSecondaryLink || '')}" /></div>
        </div>
        <label><input type="checkbox" name="active" ${s.active !== false ? 'checked' : ''} /> Active</label>
        <button type="submit" class="btn btn-primary">Save Section</button>
      </form>
    `);
    $('hpForm').onsubmit = async (e) => {
      e.preventDefault();
      const f = e.target;
      await api('/admin/api/homepage', {
        method: 'POST',
        body: {
          id: id || null, sectionKey: f.sectionKey.value.trim(), title: f.title.value.trim(),
          subtitle: f.subtitle.value.trim(), description: f.description.value.trim(),
          ctaText: f.ctaText.value.trim(), ctaLink: f.ctaLink.value.trim(),
          ctaSecondaryText: f.ctaSecondaryText.value.trim(), ctaSecondaryLink: f.ctaSecondaryLink.value.trim(),
          displayOrder: Number(f.displayOrder.value || 0), active: f.active.checked
        }
      });
      closeModal(); toast('Homepage section saved'); loadHomepage();
    };
  }

  function openTestimonialModal(id) {
    const t = id ? cache.testimonials.find(x => x.id === id) : {};
    openModal(id ? 'Edit Testimonial' : 'Add Testimonial', `
      <form id="testForm" style="display:grid;gap:0.85rem;">
        <div class="grid-2">
          <div class="form-group"><label>Patient Name *</label><input name="patientName" value="${esc(t.patientName || '')}" required /></div>
          <div class="form-group"><label>Department / Treatment</label><input name="treatmentOrDepartment" value="${esc(t.treatmentOrDepartment || '')}" /></div>
          <div class="form-group"><label>Rating (1-5)</label><input name="rating" type="number" min="1" max="5" value="${t.rating ?? 5}" /></div>
        </div>
        <div class="form-group"><label>Quote *</label><textarea name="quote" rows="3" required>${esc(t.quote || '')}</textarea></div>
        <label><input type="checkbox" name="active" ${t.active !== false ? 'checked' : ''} /> Active</label>
        <button type="submit" class="btn btn-primary">Save Testimonial</button>
      </form>
    `);
    $('testForm').onsubmit = async (e) => {
      e.preventDefault();
      const f = e.target;
      const body = { patientName: f.patientName.value.trim(), treatmentOrDepartment: f.treatmentOrDepartment.value.trim(), rating: Number(f.rating.value || 5), quote: f.quote.value.trim(), active: f.active.checked, featured: true };
      if (id) await api(`/admin/api/testimonials/${id}`, { method: 'PUT', body });
      else await api('/admin/api/testimonials', { method: 'POST', body });
      closeModal(); toast('Testimonial saved'); loadHomepage();
    };
  }

  async function deleteTestimonial(id) {
    if (!confirm('Delete this testimonial?')) return;
    await api(`/admin/api/testimonials/${id}`, { method: 'DELETE' });
    toast('Testimonial deleted'); loadHomepage();
  }

  // ---------- Website Pages ----------
  async function loadPages() {
    const list = await api('/admin/api/pages');
    cache.pages = list;
    $('pages-tbody').innerHTML = list.map(p => `
      <tr>
        <td><code>/${esc(p.slug)}</code></td>
        <td><strong>${esc(p.title)}</strong></td>
        <td><span class="badge ${p.published ? 'badge-green' : 'badge-gray'}">${p.published ? 'Published' : 'Draft'}</span></td>
        <td><small>${esc((p.updatedAt || '').replace('T', ' ').slice(0, 16))}</small></td>
        <td>
          <button class="btn btn-outline btn-sm" onclick="AdminApp.openPageModal(${p.id})">Edit</button>
          ${!p.systemPage ? `<button class="btn btn-danger btn-sm" onclick="AdminApp.deletePage(${p.id})">Delete</button>` : ''}
        </td>
      </tr>`).join('');
  }

  function openPageModal(id) {
    const p = id ? cache.pages.find(x => x.id === id) : {};
    openModal(id ? 'Edit Page' : 'Create Website Page', `
      <form id="pageForm" style="display:grid;gap:0.85rem;">
        <div class="grid-2">
          <div class="form-group"><label>Slug *</label><input name="slug" value="${esc(p.slug || '')}" ${p.systemPage ? 'readonly' : ''} required /></div>
          <div class="form-group"><label>Title *</label><input name="title" value="${esc(p.title || '')}" required /></div>
        </div>
        <div class="form-group"><label>Subtitle</label><input name="subtitle" value="${esc(p.subtitle || '')}" /></div>
        <div class="form-group"><label>HTML Content</label><textarea name="contentHtml" rows="6">${esc(p.contentHtml || '')}</textarea></div>
        <label><input type="checkbox" name="published" ${p.published !== false ? 'checked' : ''} /> Published</label>
        <button type="submit" class="btn btn-primary">Save Page</button>
      </form>
    `);
    $('pageForm').onsubmit = async (e) => {
      e.preventDefault();
      const f = e.target;
      const body = { slug: f.slug.value.trim(), title: f.title.value.trim(), subtitle: f.subtitle.value.trim(), contentHtml: f.contentHtml.value, published: f.published.checked };
      if (id) await api(`/admin/api/pages/${id}`, { method: 'PUT', body });
      else await api('/admin/api/pages', { method: 'POST', body });
      closeModal(); toast('Page saved'); loadPages();
    };
  }

  async function deletePage(id) {
    if (!confirm('Delete this page?')) return;
    await api(`/admin/api/pages/${id}`, { method: 'DELETE' });
    toast('Page deleted'); loadPages();
  }

  // ---------- Hospital Settings ----------
  async function loadSettings() {
    const data = await api('/admin/api/settings');
    const form = $('hospitalSettingsForm');
    Array.from(form.elements).forEach(el => {
      if (el.name && data[el.name] !== undefined) el.value = data[el.name];
    });
  }

  // ---------- SEO ----------
  async function loadSeo() {
    const list = await api('/admin/api/seo');
    cache.seo = list;
    $('seo-tbody').innerHTML = list.map(s => `
      <tr>
        <td><code>${esc(s.pageSlug)}</code></td>
        <td>${esc(s.pageTitle)}</td>
        <td><small>${esc(s.metaDescription || '')}</small></td>
        <td>
          <button class="btn btn-outline btn-sm" onclick="AdminApp.openSeoModal(${s.id})">Edit</button>
          <button class="btn btn-danger btn-sm" onclick="AdminApp.deleteSeo(${s.id})">Delete</button>
        </td>
      </tr>`).join('');
  }

  function openSeoModal(id) {
    const s = id ? cache.seo.find(x => x.id === id) : {};
    openModal('SEO Settings', `
      <form id="seoForm" style="display:grid;gap:0.85rem;">
        <div class="grid-2">
          <div class="form-group"><label>Page Slug *</label><input name="pageSlug" value="${esc(s.pageSlug || '')}" required /></div>
          <div class="form-group"><label>Page Title *</label><input name="pageTitle" value="${esc(s.pageTitle || '')}" required /></div>
        </div>
        <div class="form-group"><label>Meta Description</label><textarea name="metaDescription" rows="2">${esc(s.metaDescription || '')}</textarea></div>
        <div class="form-group"><label>Meta Keywords</label><input name="metaKeywords" value="${esc(s.metaKeywords || '')}" /></div>
        <div class="grid-2">
          <div class="form-group"><label>OG Title</label><input name="ogTitle" value="${esc(s.ogTitle || '')}" /></div>
          <div class="form-group"><label>OG Image URL</label><input name="ogImageUrl" value="${esc(s.ogImageUrl || '')}" /></div>
        </div>
        <div class="form-group"><label>OG Description</label><textarea name="ogDescription" rows="2">${esc(s.ogDescription || '')}</textarea></div>
        <button type="submit" class="btn btn-primary">Save SEO</button>
      </form>
    `);
    $('seoForm').onsubmit = async (e) => {
      e.preventDefault();
      const f = e.target;
      await api('/admin/api/seo', {
        method: 'POST',
        body: {
          id: id || null, pageSlug: f.pageSlug.value.trim(), pageTitle: f.pageTitle.value.trim(),
          metaDescription: f.metaDescription.value.trim(), metaKeywords: f.metaKeywords.value.trim(),
          ogTitle: f.ogTitle.value.trim(), ogDescription: f.ogDescription.value.trim(), ogImageUrl: f.ogImageUrl.value.trim()
        }
      });
      closeModal(); toast('SEO saved'); loadSeo();
    };
  }

  async function deleteSeo(id) {
    if (!confirm('Delete SEO entry?')) return;
    await api(`/admin/api/seo/${id}`, { method: 'DELETE' });
    toast('SEO deleted'); loadSeo();
  }

  // ---------- Profile, Users & Logs ----------
  async function loadProfile() {
    const me = await api('/admin/api/me');
    const u = me.user;
    $('profile-info').innerHTML = `
      <div><strong>Username:</strong> ${esc(u.username)}</div>
      <div><strong>Full Name:</strong> ${esc(u.fullName)}</div>
      <div><strong>Email:</strong> ${esc(u.email)}</div>
      <div><strong>Role:</strong> <span class="role-tag">${esc(u.role)}</span></div>
      <div><strong>Last Login:</strong> ${esc((u.lastLoginAt || '').replace('T', ' ').slice(0, 16))}</div>`;

    if (u.role === 'SUPER_ADMIN') {
      $('users-management-card').style.display = 'block';
      const users = await api('/admin/api/users');
      $('users-tbody').innerHTML = users.map(x => `
        <tr>
          <td><strong>${esc(x.username)}</strong></td>
          <td>${esc(x.fullName)}</td>
          <td>${esc(x.email)}</td>
          <td><span class="role-tag">${esc(x.role)}</span></td>
          <td><span class="badge ${x.active ? 'badge-green' : 'badge-gray'}">${x.active ? 'Active' : 'Disabled'}</span></td>
          <td><small>${esc((x.lastLoginAt || '').replace('T', ' ').slice(0, 16))}</small></td>
          <td><button class="btn btn-outline btn-sm" onclick="AdminApp.toggleUser(${x.id})">${x.active ? 'Disable' : 'Enable'}</button></td>
        </tr>`).join('');
    }
  }

  function openUserModal() {
    openModal('Create Admin User', `
      <form id="userForm" style="display:grid;gap:0.85rem;">
        <div class="grid-2">
          <div class="form-group"><label>Username *</label><input name="username" required minlength="3" /></div>
          <div class="form-group"><label>Full Name *</label><input name="fullName" required /></div>
          <div class="form-group"><label>Email *</label><input name="email" type="email" required /></div>
          <div class="form-group"><label>Role *</label>
            <select name="role">
              <option value="ADMIN">ADMIN</option>
              <option value="CONTENT_MANAGER">CONTENT_MANAGER</option>
              <option value="APPOINTMENT_MANAGER">APPOINTMENT_MANAGER</option>
              <option value="SUPER_ADMIN">SUPER_ADMIN</option>
            </select>
          </div>
        </div>
        <div class="form-group"><label>Password (min 8 chars) *</label><input name="password" type="password" minlength="8" required /></div>
        <button type="submit" class="btn btn-primary">Create User</button>
      </form>
    `);
    $('userForm').onsubmit = async (e) => {
      e.preventDefault();
      const f = e.target;
      try {
        await api('/admin/api/users', {
          method: 'POST',
          body: { username: f.username.value.trim(), fullName: f.fullName.value.trim(), email: f.email.value.trim(), role: f.role.value, password: f.password.value }
        });
        closeModal(); toast('Admin user created'); loadProfile();
      } catch (err) { toast(err.message, 'error'); }
    };
  }

  async function toggleUser(id) {
    try { await api(`/admin/api/users/${id}/toggle`, { method: 'PATCH' }); toast('User updated'); loadProfile(); }
    catch (e) { toast(e.message, 'error'); }
  }

  async function loadLogs() {
    const data = await api('/admin/api/audit-logs?page=0&size=50');
    const rows = data.content || [];
    $('logs-tbody').innerHTML = rows.map(l => `
      <tr>
        <td><small>${esc((l.createdAt || '').replace('T', ' ').slice(0, 19))}</small></td>
        <td><strong>${esc(l.actorUsername)}</strong></td>
        <td><span class="badge badge-blue">${esc(l.action)}</span></td>
        <td>${esc(l.entityType || '')} ${esc(l.entityId || '')}</td>
        <td><small>${esc(l.details || '')}</small></td>
        <td><small>${esc(l.ipAddress || '')}</small></td>
      </tr>`).join('');
  }

  // ---------- Boot ----------
  async function boot() {
    document.querySelectorAll('.nav-item[data-section]').forEach(btn => {
      btn.addEventListener('click', () => nav(btn.getAttribute('data-section')));
    });
    $('menuToggle').addEventListener('click', () => $('sidebar').classList.toggle('open'));
    $('logoutBtn').addEventListener('click', async () => {
      await api('/admin/api/logout', { method: 'POST' }).catch(() => {});
      window.location.href = '/admin/login.html';
    });

    try {
      await ensureCsrf();
      const me = await api('/admin/api/me');
      currentUser = me.user;
      $('currentUserName').textContent = currentUser.fullName || currentUser.username;
      $('currentUserRole').textContent = currentUser.role;
    } catch (e) {
      return;
    }

    $('hospitalSettingsForm').addEventListener('submit', async (e) => {
      e.preventDefault();
      const updates = {};
      Array.from(e.target.elements).forEach(el => {
        if (el.name) updates[el.name] = el.value;
      });
      try {
        await api('/admin/api/settings', { method: 'POST', body: updates });
        toast('Hospital settings saved');
      } catch (err) { toast(err.message, 'error'); }
    });

    $('changePasswordForm').addEventListener('submit', async (e) => {
      e.preventDefault();
      try {
        await api('/admin/api/change-password', {
          method: 'POST',
          body: { currentPassword: $('cp-current').value, newPassword: $('cp-new').value }
        });
        e.target.reset();
        toast('Password updated successfully');
      } catch (err) { toast(err.message, 'error'); }
    });

    loadDashboard();
  }

  document.addEventListener('DOMContentLoaded', boot);

  return {
    nav, closeModal, uploadInto,
    openDoctorModal, toggleDoctor, deleteDoctor,
    openSpecialtyModal, deleteSpecialty,
    openDepartmentModal, deleteDepartment,
    openServiceModal, deleteService,
    openFacilityModal, deleteFacility,
    loadAppointments, setApptStatus, deleteAppt,
    loadInquiries, patchInquiry, noteInquiry, deleteInquiry,
    openGalleryModal, deleteGallery,
    openHomepageModal, openTestimonialModal, deleteTestimonial,
    openPageModal, deletePage,
    openSeoModal, deleteSeo,
    openUserModal, toggleUser
  };
})();
