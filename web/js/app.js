/**
 * Shreya Hospital - Modern Web Application JS
 * Handles navigation, hospital metadata, dynamic specialties/doctors/panels,
 * appointment schedule validation, and honest server success/error feedback.
 */

const API_BASE = '/api';
let hospitalInfoPromise = null;

async function getCsrfToken() {
    const match = document.cookie.match(/(?:^|; )XSRF-TOKEN=([^;]*)/);
    if (match) return decodeURIComponent(match[1]);
    await fetch(`${API_BASE}/csrf`, { credentials: 'same-origin' }).catch(() => {});
    const m2 = document.cookie.match(/(?:^|; )XSRF-TOKEN=([^;]*)/);
    return m2 ? decodeURIComponent(m2[1]) : '';
}

document.addEventListener('DOMContentLoaded', () => {
    initNavigation();
    initStats();
    initDoctorDirectory();
    initPanelsDirectory();
    initAppointmentWizard();
    initContactForm();
});

function escapeHtml(str) {
    if (str === null || str === undefined) return '';
    return String(str)
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;')
        .replace(/'/g, '&#39;');
}

async function getHospitalInfo() {
    if (!hospitalInfoPromise) {
        hospitalInfoPromise = (async () => {
            try {
                let res = await fetch(`${API_BASE}/hospital`).catch(() => null);
                if (!res || !res.ok) {
                    res = await fetch('data/hospital_info.json');
                }
                return await res.json();
            } catch (e) {
                return {};
            }
        })();
    }
    return hospitalInfoPromise;
}

async function fetchJsonWithFallback(apiPath, jsonPath) {
    let res = await fetch(`${API_BASE}/${apiPath}`).catch(() => null);
    if (!res || !res.ok) {
        res = await fetch(jsonPath);
    }
    if (!res.ok) {
        throw new Error(`Failed to fetch ${apiPath}`);
    }
    return await res.json();
}

/**
 * Mobile Navigation Drawer Toggle
 */
function initNavigation() {
    const toggleBtn = document.querySelector('.mobile-menu-btn');
    const navMenu = document.querySelector('.nav-menu');

    if (toggleBtn && navMenu) {
        toggleBtn.addEventListener('click', () => {
            const isOpen = navMenu.classList.toggle('open');
            toggleBtn.setAttribute('aria-expanded', isOpen);
            toggleBtn.innerHTML = isOpen ? '<i class="fa-solid fa-xmark"></i>' : '<i class="fa-solid fa-bars"></i>';
        });

        navMenu.querySelectorAll('a').forEach(link => {
            link.addEventListener('click', () => {
                navMenu.classList.remove('open');
                toggleBtn.setAttribute('aria-expanded', 'false');
                toggleBtn.innerHTML = '<i class="fa-solid fa-bars"></i>';
            });
        });
    }
}

/**
 * Sync live stats from server (/api/stats)
 */
async function initStats() {
    const statsContainer = document.querySelector('.stats-strip');
    if (!statsContainer) return;

    try {
        const res = await fetch(`${API_BASE}/stats`).catch(() => null);
        if (res && res.ok) {
            const data = await res.json();
            if (data.doctors !== undefined && document.getElementById('stat-doctors')) {
                document.getElementById('stat-doctors').textContent = `${data.doctors}`;
            }
            if (data.tpaPanels !== undefined && document.getElementById('stat-panels')) {
                document.getElementById('stat-panels').textContent = `${data.tpaPanels}`;
            }
            if (data.departments !== undefined && document.getElementById('stat-departments')) {
                document.getElementById('stat-departments').textContent = `${data.departments}`;
            }
        }
    } catch (e) {
        // Server-rendered numbers already present
    }
}

/**
 * Populate specialty <select> dynamically from specialties.json
 */
async function populateSpecialtyDropdown(selectEl) {
    if (!selectEl) return [];
    const specialties = await fetchJsonWithFallback('specialties', 'data/specialties.json');
    const firstOption = selectEl.querySelector('option[value=""]');
    const defaultLabel = firstOption ? firstOption.textContent : '-- Select Department --';

    selectEl.innerHTML = `<option value="">${escapeHtml(defaultLabel)}</option>`;
    specialties
        .filter(spec => spec.opd_available !== false)
        .forEach(spec => {
            const opt = document.createElement('option');
            opt.value = spec.id;
            opt.textContent = spec.name;
            selectEl.appendChild(opt);
        });
    return specialties;
}

/**
 * Doctor Directory: Dynamic Specialty Dropdown, Search & Filtering
 */
async function initDoctorDirectory() {
    const grid = document.getElementById('doctors-grid');
    const searchInput = document.getElementById('doctor-search');
    const specialtyFilter = document.getElementById('specialty-filter');

    if (!grid) return;

    let allDoctors = [];
    const hospitalInfo = await getHospitalInfo();

    try {
        await populateSpecialtyDropdown(specialtyFilter);
        allDoctors = await fetchJsonWithFallback('doctors', 'data/doctors.json');
        renderDoctors(allDoctors, grid);

        const urlParams = new URLSearchParams(window.location.search);
        const specParam = urlParams.get('specialty');
        if (specParam && specialtyFilter) {
            specialtyFilter.value = specParam;
            filterDoctors();
        }

        if (searchInput) {
            searchInput.addEventListener('input', filterDoctors);
        }
        if (specialtyFilter) {
            specialtyFilter.addEventListener('change', filterDoctors);
        }
    } catch (err) {
        console.error('Error loading doctor data:', err);
        const helpline = escapeHtml(hospitalInfo.emergency_phone || hospitalInfo.helpline || 'hospital reception');
        grid.innerHTML = `<p class="error-msg">Unable to load doctors right now. Please call hospital reception at ${helpline}.</p>`;
    }

    function filterDoctors() {
        const query = (searchInput ? searchInput.value : '').toLowerCase().trim();
        const selectedSpecialty = specialtyFilter ? specialtyFilter.value : '';

        const filtered = allDoctors.filter(doc => {
            const matchesQuery = !query ||
                (doc.name && doc.name.toLowerCase().includes(query)) ||
                (doc.department && doc.department.toLowerCase().includes(query)) ||
                (doc.qualification && doc.qualification.toLowerCase().includes(query)) ||
                (doc.bio && doc.bio.toLowerCase().includes(query));

            const matchesSpecialty = !selectedSpecialty || doc.specialty_id === selectedSpecialty;
            return matchesQuery && matchesSpecialty;
        });

        renderDoctors(filtered, grid);
    }
}

function renderDoctors(doctors, container) {
    if (!doctors || doctors.length === 0) {
        container.innerHTML = `
            <div style="grid-column: 1 / -1; text-align: center; padding: 3rem 1rem;">
                <i class="fa-solid fa-user-doctor" style="font-size: 3rem; color: #94a3b8; margin-bottom: 1rem;"></i>
                <h4 style="font-size: 1.25rem; color: #334155;">No doctors found matching criteria</h4>
                <p style="color: #64748b; margin-top: 0.5rem;">Try adjusting your search terms or view our full department list.</p>
            </div>
        `;
        return;
    }

    container.innerHTML = doctors.map(doc => `
        <div class="doctor-card" data-id="${escapeHtml(doc.id)}">
            <img src="${escapeHtml(doc.photo)}" alt="${escapeHtml(doc.name)}" class="doctor-avatar" onerror="this.src='images/Doctor-icon-768x768@2x-150x150.png'">
            <h4>${escapeHtml(doc.name)}</h4>
            <div class="doctor-dept">${escapeHtml(doc.department)}</div>
            <div class="doctor-qual">${escapeHtml(doc.qualification)} ${doc.experience ? '• ' + escapeHtml(doc.experience) : ''}</div>

            <div class="doctor-details-box">
                <div class="detail-row">
                    <i class="fa-regular fa-clock"></i>
                    <span><strong>OPD Timings:</strong> ${escapeHtml(doc.consultation_time)}</span>
                </div>
                <div class="detail-row">
                    <i class="fa-regular fa-calendar-check"></i>
                    <span><strong>Days:</strong> ${escapeHtml(doc.days)}</span>
                </div>
                ${doc.reg_no ? `
                <div class="detail-row">
                    <i class="fa-solid fa-id-badge"></i>
                    <span><strong>Reg No:</strong> ${escapeHtml(doc.reg_no)}</span>
                </div>` : ''}
            </div>

            <p style="font-size: 0.85rem; color: #475569; margin-bottom: 1.25rem; flex: 1;">${escapeHtml(doc.bio || '')}</p>

            <a href="appointment.html?doctor=${encodeURIComponent(doc.id)}&specialty=${encodeURIComponent(doc.specialty_id)}" class="btn btn-secondary btn-sm" style="width: 100%;">
                <i class="fa-regular fa-calendar-check"></i> Book OPD Consultation
            </a>
        </div>
    `).join('');
}

/**
 * Cashless & TPA Panels Directory (JSON-driven from panels.json)
 */
async function initPanelsDirectory() {
    const corpGrid = document.getElementById('panels-corporate-grid');
    const insGrid = document.getElementById('panels-insurance-grid');
    const tpaGrid = document.getElementById('panels-tpa-grid');
    const searchInput = document.getElementById('panel-search');

    if (!corpGrid || !insGrid || !tpaGrid) return;

    const corpIcons = [
        'fa-building-columns', 'fa-id-card-clip', 'fa-medal', 'fa-shield',
        'fa-droplet', 'fa-city', 'fa-person-military-rifle', 'fa-bus',
        'fa-landmark', 'fa-file-invoice', 'fa-mountain', 'fa-hand-holding-heart',
        'fa-building', 'fa-plane-departure'
    ];

    try {
        const panels = await fetchJsonWithFallback('panels', 'data/panels.json');

        function renderPanelLists(query = '') {
            const q = query.toLowerCase().trim();

            const corpList = (panels.corporate_govt || []).filter(item => !q || item.toLowerCase().includes(q));
            corpGrid.innerHTML = corpList.length
                ? corpList.map((name, idx) => `
                    <div class="panel-card" style="justify-content: flex-start; gap: 0.75rem; padding: 1rem 1.25rem; text-align: left;">
                        <i class="fa-solid ${corpIcons[idx % corpIcons.length]}" style="color: var(--secondary); flex-shrink: 0;"></i>
                        <span>${escapeHtml(name)}</span>
                    </div>
                `).join('')
                : '<p style="color: var(--text-muted); grid-column: 1 / -1;">No matching government or corporate panels.</p>';

            const insList = (panels.insurance || []).filter(item => !q || item.toLowerCase().includes(q));
            insGrid.innerHTML = insList.length
                ? insList.map(name => `<div class="panel-card">${escapeHtml(name)}</div>`).join('')
                : '<p style="color: var(--text-muted); grid-column: 1 / -1;">No matching insurance companies.</p>';

            const tpaList = (panels.tpa || []).filter(item => !q || item.toLowerCase().includes(q));
            tpaGrid.innerHTML = tpaList.length
                ? tpaList.map(name => `<div class="panel-card">${escapeHtml(name)}</div>`).join('')
                : '<p style="color: var(--text-muted); grid-column: 1 / -1;">No matching TPA partners.</p>';
        }

        renderPanelLists();
        if (searchInput) {
            searchInput.addEventListener('input', () => renderPanelLists(searchInput.value));
        }
    } catch (err) {
        console.error('Error loading panels data:', err);
        const msg = '<p style="color: var(--emergency); grid-column: 1 / -1;">Unable to load panel list. Please contact the TPA desk.</p>';
        corpGrid.innerHTML = msg;
        insGrid.innerHTML = msg;
        tpaGrid.innerHTML = msg;
    }
}

/**
 * OPD Appointment Wizard: Dynamic Dropdowns, Schedule Enforcement & Honest Submission
 */
async function initAppointmentWizard() {
    const form = document.getElementById('appointment-form');
    if (!form) return;

    const specialtySelect = document.getElementById('appt-specialty');
    const doctorSelect = document.getElementById('appt-doctor');
    const dateInput = document.getElementById('appt-date');
    const slotSelect = document.getElementById('appt-slot');
    const notesInput = document.getElementById('patient-notes');
    const notesCounter = document.getElementById('notes-char-count');
    const scheduleInfoBox = document.getElementById('doctor-schedule-info');
    const slotHintBox = document.getElementById('slot-availability-hint');
    const errorBox = document.getElementById('booking-error-box');

    const hospitalInfo = await getHospitalInfo();
    let docs = [];

    // Minimum date: today (server rejects past dates)
    if (dateInput) {
        const now = new Date();
        const yyyy = now.getFullYear();
        const mm = String(now.getMonth() + 1).padStart(2, '0');
        const dd = String(now.getDate()).padStart(2, '0');
        dateInput.min = `${yyyy}-${mm}-${dd}`;
    }

    if (notesInput && notesCounter) {
        notesInput.addEventListener('input', () => {
            notesCounter.textContent = String(notesInput.value.length);
        });
    }

    function showFormError(message) {
        if (!errorBox) return;
        errorBox.textContent = message;
        errorBox.style.display = 'block';
        errorBox.scrollIntoView({ behavior: 'smooth', block: 'center' });
    }

    function hideFormError() {
        if (errorBox) {
            errorBox.style.display = 'none';
            errorBox.textContent = '';
        }
    }

    function getSelectedDoctor() {
        const id = doctorSelect ? doctorSelect.value : '';
        return docs.find(d => d.id === id) || null;
    }

    function slotKeyFromOption(val) {
        const lower = (val || '').toLowerCase();
        if (lower.includes('morning')) return 'morning';
        if (lower.includes('afternoon')) return 'afternoon';
        if (lower.includes('evening')) return 'evening';
        return '';
    }

    function updateDoctorScheduleUI() {
        const doc = getSelectedDoctor();
        if (scheduleInfoBox) {
            if (doc) {
                scheduleInfoBox.innerHTML = `
                    <i class="fa-regular fa-clock"></i>
                    <div>
                        <strong>${escapeHtml(doc.name)}</strong> (${escapeHtml(doc.qualification)})<br>
                        <span><strong>OPD Timings:</strong> ${escapeHtml(doc.consultation_time)} &bull; <strong>Days:</strong> ${escapeHtml(doc.days)}</span>
                    </div>
                `;
                scheduleInfoBox.style.display = 'flex';
            } else {
                scheduleInfoBox.style.display = 'none';
                scheduleInfoBox.innerHTML = '';
            }
        }

        // Enable/disable slots based on doctor's available_slots
        if (slotSelect) {
            const allowedSlots = (doc && Array.isArray(doc.available_slots)) ? doc.available_slots : ['morning', 'afternoon', 'evening'];
            let firstEnabledValue = null;
            Array.from(slotSelect.options).forEach(opt => {
                const key = slotKeyFromOption(opt.value);
                const enabled = allowedSlots.includes(key);
                opt.disabled = !enabled;
                if (enabled && !firstEnabledValue) {
                    firstEnabledValue = opt.value;
                }
            });
            const selectedOpt = slotSelect.options[slotSelect.selectedIndex];
            if (selectedOpt && selectedOpt.disabled && firstEnabledValue) {
                slotSelect.value = firstEnabledValue;
            }
        }
        checkDateAndSlotAvailability();
    }

    function checkDateAndSlotAvailability() {
        if (!slotHintBox) return true;
        const doc = getSelectedDoctor();
        const dateVal = dateInput ? dateInput.value : '';
        let warningMsg = '';

        if (dateVal) {
            const chosenDate = new Date(dateVal + 'T12:00:00');
            const dayNames = ['SUNDAY', 'MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY'];
            const dayName = dayNames[chosenDate.getDay()];
            const readableDay = chosenDate.toLocaleDateString('en-US', { weekday: 'long' });

            if (doc && Array.isArray(doc.available_days)) {
                if (!doc.available_days.includes(dayName)) {
                    warningMsg = `${doc.name} is not available on ${readableDay}. Available OPD days: ${doc.days}.`;
                }
            } else if (dayName === 'SUNDAY') {
                warningMsg = `Routine OPD consultations are closed on Sundays. Please pick Monday to Saturday (for emergencies, call ${hospitalInfo.emergency_phone || '0120-4775450'}).`;
            }
        }

        if (!warningMsg && doc && slotSelect) {
            const slotKey = slotKeyFromOption(slotSelect.value);
            if (Array.isArray(doc.available_slots) && !doc.available_slots.includes(slotKey)) {
                warningMsg = `${doc.name} is only available during: ${doc.consultation_time}.`;
            }
        }

        if (warningMsg) {
            slotHintBox.textContent = warningMsg;
            slotHintBox.style.display = 'block';
            return false;
        } else {
            slotHintBox.style.display = 'none';
            slotHintBox.textContent = '';
            return true;
        }
    }

    try {
        await populateSpecialtyDropdown(specialtySelect);
        docs = await fetchJsonWithFallback('doctors', 'data/doctors.json');

        function populateDoctors(selectedSpecialtyId) {
            doctorSelect.innerHTML = '<option value="">-- Any Available Specialist --</option>';
            const filtered = selectedSpecialtyId
                ? docs.filter(d => d.specialty_id === selectedSpecialtyId)
                : docs;

            filtered.forEach(d => {
                const opt = document.createElement('option');
                opt.value = d.id;
                opt.textContent = `${d.name} (${d.department})`;
                opt.dataset.dept = d.department;
                doctorSelect.appendChild(opt);
            });
            updateDoctorScheduleUI();
        }

        if (specialtySelect) {
            specialtySelect.addEventListener('change', (e) => {
                populateDoctors(e.target.value);
            });
            populateDoctors('');
        }

        if (doctorSelect) {
            doctorSelect.addEventListener('change', updateDoctorScheduleUI);
        }
        if (dateInput) {
            dateInput.addEventListener('change', checkDateAndSlotAvailability);
        }
        if (slotSelect) {
            slotSelect.addEventListener('change', checkDateAndSlotAvailability);
        }

        // Pre-fill from URL query parameters after dropdowns are populated
        const urlParams = new URLSearchParams(window.location.search);
        const preDoctor = urlParams.get('doctor');
        const preSpecialty = urlParams.get('specialty');

        if (preSpecialty && specialtySelect) {
            specialtySelect.value = preSpecialty;
            populateDoctors(preSpecialty);
        }
        if (preDoctor && doctorSelect) {
            doctorSelect.value = preDoctor;
            updateDoctorScheduleUI();
        }
    } catch (e) {
        console.warn('Could not load specialty/doctor lists dynamically', e);
    }

    // Form submission with real success/error handling
    form.addEventListener('submit', async (e) => {
        e.preventDefault();
        hideFormError();

        if (!checkDateAndSlotAvailability()) {
            showFormError(slotHintBox.textContent);
            return;
        }

        const consentBox = document.getElementById('appt-consent');
        if (consentBox && !consentBox.checked) {
            showFormError('Please accept the Privacy Policy consent checkbox to continue.');
            return;
        }

        const submitBtn = form.querySelector('button[type="submit"]');
        const originalText = submitBtn.innerHTML;
        submitBtn.innerHTML = '<i class="fa-solid fa-spinner fa-spin"></i> Confirming OPD Slot...';
        submitBtn.disabled = true;

        const formData = new FormData(form);
        const payload = Object.fromEntries(formData.entries());
        payload.consent = consentBox ? Boolean(consentBox.checked) : true;

        try {
            const csrfToken = await getCsrfToken();
            const res = await fetch(`${API_BASE}/appointments`, {
                method: 'POST',
                credentials: 'same-origin',
                headers: { 'Content-Type': 'application/json', 'X-XSRF-TOKEN': csrfToken },
                body: JSON.stringify(payload)
            });

            const data = await res.json().catch(() => ({}));
            if (!res.ok || !data.success) {
                showFormError(data.error || `Booking could not be confirmed (HTTP ${res.status}). Please check your details and try again.`);
                return;
            }

            showAppointmentSuccess(data, payload, hospitalInfo);
        } catch (err) {
            const helpline = hospitalInfo.emergency_phone || hospitalInfo.helpline || 'reception';
            showFormError(`Could not reach the hospital booking server. Your appointment has NOT been booked. Please try again or call ${helpline}.`);
        } finally {
            submitBtn.innerHTML = originalText;
            submitBtn.disabled = false;
        }
    });
}

function showAppointmentSuccess(data, payload, hospitalInfo) {
    const form = document.getElementById('appointment-form');
    const successBox = document.getElementById('booking-success-box');
    const tokenDisplay = document.getElementById('booking-token-display');
    const summaryDisplay = document.getElementById('booking-summary-display');
    const whatsappBtn = document.getElementById('booking-whatsapp-btn');

    if (form) form.style.display = 'none';
    if (successBox) {
        successBox.style.display = 'block';
        const token = data.token;
        if (tokenDisplay) tokenDisplay.textContent = token;

        if (summaryDisplay) {
            const patientName = escapeHtml(payload.patientName || payload.name);
            const phone = escapeHtml(payload.phone);
            const genderAge = escapeHtml(payload.genderAge || '');
            const specialty = escapeHtml(payload.specialty || 'General OPD');
            const date = escapeHtml(payload.date);
            const slot = escapeHtml(payload.timeSlot);
            const shortAddress = escapeHtml(hospitalInfo.short_address || 'Shalimar Garden, Ghaziabad');
            const hospitalName = escapeHtml(hospitalInfo.name || 'Shreya Hospital');

            summaryDisplay.innerHTML = `
                <p><strong>Patient Name:</strong> ${patientName}</p>
                ${genderAge ? `<p><strong>Gender &amp; Age:</strong> ${genderAge}</p>` : ''}
                <p><strong>Phone:</strong> ${phone}</p>
                <p><strong>Department:</strong> ${specialty}</p>
                <p><strong>Date &amp; Slot:</strong> ${date} (${slot})</p>
                <p style="margin-top: 0.5rem; color: #047857;">Please present this digital token at the ${hospitalName} reception desk (${shortAddress}) 15 minutes prior to your consultation.</p>
            `;
        }

        if (whatsappBtn) {
            const waNumber = data.whatsappNumber || hospitalInfo.whatsapp_number || '';
            if (waNumber) {
                const msg = encodeURIComponent(`Hello Shreya Hospital, I have booked OPD Appointment Token ${token} for ${payload.patientName} on ${payload.date} (${payload.timeSlot}). Please confirm.`);
                whatsappBtn.href = `https://wa.me/${encodeURIComponent(waNumber)}?text=${msg}`;
                whatsappBtn.style.display = 'inline-flex';
            } else {
                whatsappBtn.style.display = 'none';
            }
        }

        successBox.scrollIntoView({ behavior: 'smooth' });
    }
}

/**
 * Contact Form Submission with Real Success/Failure Feedback
 */
function initContactForm() {
    const contactForm = document.getElementById('contact-form');
    if (!contactForm) return;

    const msgInput = document.getElementById('contact-msg');
    const charCount = document.getElementById('contact-char-count');
    if (msgInput && charCount) {
        msgInput.addEventListener('input', () => {
            charCount.textContent = String(msgInput.value.length);
        });
    }

    contactForm.addEventListener('submit', async (e) => {
        e.preventDefault();
        const submitBtn = contactForm.querySelector('button[type="submit"]');
        const resBox = document.getElementById('contact-response-box');
        const originalBtnHtml = submitBtn.innerHTML;
        const hospitalInfo = await getHospitalInfo();

        const consentBox = document.getElementById('contact-consent');
        if (consentBox && !consentBox.checked) {
            if (resBox) {
                resBox.style.display = 'block';
                resBox.innerHTML = `<div class="form-alert-error" style="margin-top: 1rem;">Please accept the Privacy Policy consent checkbox before submitting.</div>`;
            }
            return;
        }

        submitBtn.disabled = true;
        submitBtn.textContent = 'Sending Message...';

        const payload = Object.fromEntries(new FormData(contactForm).entries());
        payload.consent = consentBox ? Boolean(consentBox.checked) : true;

        try {
            const csrfToken = await getCsrfToken();
            const res = await fetch(`${API_BASE}/contact`, {
                method: 'POST',
                credentials: 'same-origin',
                headers: { 'Content-Type': 'application/json', 'X-XSRF-TOKEN': csrfToken },
                body: JSON.stringify(payload)
            });

            const data = await res.json().catch(() => ({}));
            if (!res.ok || !data.success) {
                if (resBox) {
                    resBox.style.display = 'block';
                    resBox.innerHTML = `
                        <div class="form-alert-error" style="margin-top: 1rem;">
                            <strong>Submission failed:</strong> ${escapeHtml(data.error || `Server returned error (HTTP ${res.status}).`)}
                        </div>
                    `;
                }
                return;
            }

            if (resBox) {
                resBox.style.display = 'block';
                resBox.innerHTML = `
                    <div style="background: #ecfdf5; border: 1px solid #10b981; color: #065f46; padding: 1rem; border-radius: 8px; margin-top: 1rem;">
                        <strong>Thank you!</strong> Your inquiry (<strong>${escapeHtml(data.inquiryId || '')}</strong>) has been received. Our clinical coordinator will call you back at <strong>${escapeHtml(payload.phone)}</strong> shortly.
                    </div>
                `;
            }
            contactForm.reset();
            if (charCount) charCount.textContent = '0';
        } catch (err) {
            const helpline = escapeHtml(hospitalInfo.emergency_phone || hospitalInfo.helpline || 'hospital reception');
            if (resBox) {
                resBox.style.display = 'block';
                resBox.innerHTML = `
                    <div class="form-alert-error" style="margin-top: 1rem;">
                        <strong>Unable to send message:</strong> Could not connect to the hospital server. Please try again or call ${helpline}.
                    </div>
                `;
            }
        } finally {
            submitBtn.disabled = false;
            submitBtn.innerHTML = originalBtnHtml;
        }
    });
}
