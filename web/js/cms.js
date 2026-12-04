/**
 * Shreya Hospital — Dynamic CMS Frontend & Interactive Controller
 * Loads all hospital settings, SEO metadata, navigation, doctors, specialties,
 * services, facilities, panels, gallery, testimonials, and custom pages from Spring Boot APIs.
 */

const CMS = (() => {
  const esc = (s) => String(s ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');

  const digits = (s) => String(s ?? '').replace(/[^0-9]/g, '');
  const telHref = (s) => String(s ?? '').trim().replace(/[^0-9+]/g, '');

  function getCookie(name) {
    const match = document.cookie.match(new RegExp('(?:^|; )' + name + '=([^;]*)'));
    return match ? decodeURIComponent(match[1]) : '';
  }

  async function ensureCsrf() {
    if (!getCookie('XSRF-TOKEN')) {
      await fetch('/api/csrf', { credentials: 'same-origin' }).catch(() => {});
    }
    return getCookie('XSRF-TOKEN');
  }

  async function apiGet(url) {
    const res = await fetch(url, { credentials: 'same-origin' });
    if (!res.ok) throw new Error(`HTTP ${res.status}`);
    return res.json();
  }

  async function apiPost(url, payload) {
    const token = await ensureCsrf();
    const res = await fetch(url, {
      method: 'POST',
      credentials: 'same-origin',
      headers: {
        'Content-Type': 'application/json',
        'X-XSRF-TOKEN': token || ''
      },
      body: JSON.stringify(payload)
    });
    const data = await res.json().catch(() => ({}));
    if (!res.ok) {
      throw new Error(data.error || data.message || `Request failed (${res.status})`);
    }
    return data;
  }

  function currentPageSlug() {
    let p = window.location.pathname.replace(/^\/+|\/+$/g, '').replace(/\.html$/i, '');
    if (!p || p === 'index') return 'home';
    if (p === 'page') {
      const sp = new URLSearchParams(window.location.search).get('slug');
      return sp || 'page';
    }
    return p;
  }

  function applyTheme(info) {
    if (info.theme_primary_color) {
      document.documentElement.style.setProperty('--primary', info.theme_primary_color);
    }
    if (info.theme_accent_color) {
      document.documentElement.style.setProperty('--accent', info.theme_accent_color);
    }
  }

  async function applySeo(slug, info) {
    try {
      const seo = await apiGet(`/api/seo/${encodeURIComponent(slug)}`);
      if (seo.pageTitle) document.title = seo.pageTitle;
      setMeta('description', seo.metaDescription);
      setMeta('keywords', seo.metaKeywords);
      setOg('og:title', seo.ogTitle || seo.pageTitle);
      setOg('og:description', seo.ogDescription || seo.metaDescription);
      if (seo.ogImageUrl) setOg('og:image', seo.ogImageUrl);
    } catch (e) {
      if (info && info.name) {
        if (!document.title || document.title.includes('{{')) {
          document.title = `${info.name} | ${info.tagline || 'Multi-Speciality Hospital'}`;
        }
      }
    }
  }

  function setMeta(name, content) {
    if (!content) return;
    let el = document.querySelector(`meta[name="${name}"]`);
    if (!el) {
      el = document.createElement('meta');
      el.setAttribute('name', name);
      document.head.appendChild(el);
    }
    el.setAttribute('content', content);
  }

  function setOg(prop, content) {
    if (!content) return;
    let el = document.querySelector(`meta[property="${prop}"]`);
    if (!el) {
      el = document.createElement('meta');
      el.setAttribute('property', prop);
      document.head.appendChild(el);
    }
    el.setAttribute('content', content);
  }

  function renderLayout(info, slug) {
    const name = info.name || 'Shreya Hospital';
    const accreditation = (info.accreditation || 'NABH Accredited | CGHS Empanelled').replace(/\|/g, '•');
    const logo = info.logo_url || 'images/cropped-shreya-192x192.png';
    const emergencyPhone = info.emergency_phone || '0120-4775450';
    const helpline = info.helpline || '0120-4775450 to 54';
    const apptMobile = info.appointment_mobile || '+91-7838737363';
    const diagMobile = info.diagnostics_mobile || '+91-7838353838';
    const whatsapp = info.whatsapp_number || digits(apptMobile) || '917838737363';
    const address = info.address || 'Plot No. 837, Shalimar Garden, Ext-I, Ghaziabad, UP - 201005';
    const shortAddr = info.short_address || 'Shalimar Garden Ext-I, Ghaziabad';
    const landmark = info.landmark || '';
    const email = info.email || 'info@shreyahospital.com';

    const topbarRoot = document.getElementById('cms-topbar');
    if (topbarRoot) {
      topbarRoot.innerHTML = `
        <aside class="top-bar" aria-label="Emergency and Helpline Bar">
          <div class="container top-bar-inner">
            <div class="top-bar-emergency">
              <span class="emergency-pill"><i class="fa-solid fa-truck-medical"></i> 24x7 Emergency</span>
              <span>Helpline: <a href="tel:${esc(telHref(emergencyPhone))}" style="color:#fff;font-weight:700;">${esc(helpline)}</a> | OPD: <a href="tel:${esc(telHref(apptMobile))}" style="color:#38bdf8;">${esc(apptMobile)}</a></span>
            </div>
            <div class="top-bar-links">
              <a href="tel:${esc(telHref(diagMobile))}"><i class="fa-solid fa-microscope"></i> Diagnostics: ${esc(diagMobile)}</a>
              <a href="/panels"><i class="fa-solid fa-shield-halved"></i> Cashless / TPA</a>
              <a href="/contact"><i class="fa-solid fa-location-dot"></i> ${esc(shortAddr)}</a>
            </div>
          </div>
        </aside>`;
    }

    const navItems = [
      { href: '/', label: 'Home', key: 'home' },
      { href: '/about', label: 'About Us', key: 'about' },
      { href: '/specialties', label: 'Specialties', key: 'specialties' },
      { href: '/doctors', label: 'Doctors & OPD', key: 'doctors' },
      { href: '/services', label: 'Services', key: 'services' },
      { href: '/facilities', label: 'Facilities', key: 'facilities' },
      { href: '/gallery', label: 'Gallery', key: 'gallery' },
      { href: '/panels', label: 'Cashless Panels', key: 'panels' },
      { href: '/contact', label: 'Contact', key: 'contact' }
    ];

    const headerRoot = document.getElementById('cms-header');
    if (headerRoot) {
      headerRoot.innerHTML = `
        <header class="site-header">
          <div class="container header-inner">
            <a href="/" class="brand-wrapper" aria-label="${esc(name)} Home">
              <img src="${esc(logo)}" alt="${esc(name)} Logo" class="brand-logo" onerror="this.style.display='none'">
              <div class="brand-text">
                <h1>${esc(name.toUpperCase())}</h1>
                <p>${esc(accreditation)}</p>
              </div>
            </a>
            <nav aria-label="Main Navigation">
              <ul class="nav-menu">
                ${navItems.map(n => `<li><a href="${n.href}" class="nav-link${slug === n.key ? ' active' : ''}">${n.label}</a></li>`).join('')}
              </ul>
            </nav>
            <div class="header-actions">
              <a href="/appointment" class="btn btn-accent btn-sm">
                <i class="fa-regular fa-calendar-check"></i> Book OPD
              </a>
              <a href="tel:${esc(telHref(emergencyPhone))}" class="btn btn-emergency btn-sm">
                <i class="fa-solid fa-phone"></i> Emergency
              </a>
              <button class="mobile-menu-btn" aria-label="Toggle navigation menu" aria-expanded="false">
                <i class="fa-solid fa-bars"></i>
              </button>
            </div>
          </div>
        </header>`;
      initMobileNav();
    }

    const footerRoot = document.getElementById('cms-footer');
    if (footerRoot) {
      const year = new Date().getFullYear();
      const fb = info.facebook_url || '#';
      const yt = info.youtube_url || '#';
      const ig = info.instagram_url || '';
      footerRoot.innerHTML = `
        <footer class="site-footer">
          <div class="container">
            <div class="footer-grid">
              <div class="footer-col">
                <h4>${esc(name)}</h4>
                <p>${esc(info.about ? info.about.slice(0, 180) + (info.about.length > 180 ? '...' : '') : '')}</p>
                <div style="display:flex;gap:0.75rem;font-size:1.25rem;margin-top:1rem;">
                  ${fb !== '#' ? `<a href="${esc(fb)}" target="_blank" rel="noopener" aria-label="Facebook"><i class="fa-brands fa-facebook" style="color:#94a3b8;"></i></a>` : ''}
                  <a href="https://wa.me/${esc(whatsapp)}" target="_blank" rel="noopener" aria-label="WhatsApp"><i class="fa-brands fa-whatsapp" style="color:#25d366;"></i></a>
                  ${yt !== '#' ? `<a href="${esc(yt)}" target="_blank" rel="noopener" aria-label="YouTube"><i class="fa-brands fa-youtube" style="color:#ef4444;"></i></a>` : ''}
                  ${ig ? `<a href="${esc(ig)}" target="_blank" rel="noopener" aria-label="Instagram"><i class="fa-brands fa-instagram" style="color:#ec4899;"></i></a>` : ''}
                </div>
              </div>
              <div class="footer-col">
                <h4>Quick Links</h4>
                <ul class="footer-links">
                  <li><a href="/about"><i class="fa-solid fa-angle-right"></i> About Us</a></li>
                  <li><a href="/doctors"><i class="fa-solid fa-angle-right"></i> Find a Doctor</a></li>
                  <li><a href="/appointment"><i class="fa-solid fa-angle-right"></i> Book Appointment</a></li>
                  <li><a href="/specialties"><i class="fa-solid fa-angle-right"></i> Specialties</a></li>
                  <li><a href="/services"><i class="fa-solid fa-angle-right"></i> Medical Services</a></li>
                  <li><a href="/facilities"><i class="fa-solid fa-angle-right"></i> Facilities</a></li>
                  <li><a href="/gallery"><i class="fa-solid fa-angle-right"></i> Photo Gallery</a></li>
                  <li><a href="/panels"><i class="fa-solid fa-angle-right"></i> Cashless TPA List</a></li>
                </ul>
              </div>
              <div class="footer-col">
                <h4>Policies &amp; Portal</h4>
                <ul class="footer-links">
                  <li><a href="/contact"><i class="fa-solid fa-angle-right"></i> Contact Us</a></li>
                  <li><a href="/privacy"><i class="fa-solid fa-angle-right"></i> Privacy Policy</a></li>
                  <li><a href="/terms"><i class="fa-solid fa-angle-right"></i> Terms &amp; Conditions</a></li>
                  <li><a href="/admin/login.html"><i class="fa-solid fa-lock"></i> Staff Admin Portal</a></li>
                </ul>
              </div>
              <div class="footer-col">
                <h4>Hospital Contact</h4>
                <ul class="footer-contact-list">
                  <li><i class="fa-solid fa-location-dot"></i><span>${esc(address)}${landmark ? ' (' + esc(landmark) + ')' : ''}</span></li>
                  <li><i class="fa-solid fa-phone"></i><span>${esc(helpline)}</span></li>
                  <li><i class="fa-solid fa-calendar-check"></i><span>OPD Helpline: ${esc(apptMobile)}</span></li>
                  <li><i class="fa-solid fa-microscope"></i><span>Diagnostics: ${esc(diagMobile)}</span></li>
                  <li><i class="fa-solid fa-envelope"></i><span>${esc(email)}</span></li>
                </ul>
              </div>
            </div>
            <div class="footer-bottom">
              <div>&copy; ${year} ${esc(info.footer_text || (name + ', Ghaziabad. All Rights Reserved.'))}</div>
              <div>
                <a href="/privacy" style="color:#94a3b8;text-decoration:underline;">Privacy Policy</a> &bull;
                <a href="/terms" style="color:#94a3b8;text-decoration:underline;">Terms</a> &bull;
                <a href="/admin/login.html" style="color:#94a3b8;text-decoration:underline;"><i class="fa-solid fa-lock"></i> Staff Login</a>
              </div>
            </div>
          </div>
        </footer>
        <div class="floating-actions">
          <a href="https://wa.me/${esc(whatsapp)}?text=Hello%20${encodeURIComponent(name)},%20I%20would%20like%20to%20enquire%20about%20doctor%20consultation." target="_blank" rel="noopener" class="float-btn float-whatsapp" data-tooltip="WhatsApp Us" aria-label="WhatsApp"><i class="fa-brands fa-whatsapp"></i></a>
          <a href="tel:${esc(telHref(emergencyPhone))}" class="float-btn float-emergency" data-tooltip="24x7 Emergency" aria-label="Call Emergency"><i class="fa-solid fa-truck-medical"></i></a>
          <a href="/appointment" class="float-btn float-call" data-tooltip="Book Appointment" aria-label="Book Appointment"><i class="fa-regular fa-calendar-check"></i></a>
        </div>`;
    }
  }

  function initMobileNav() {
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

  function bindHospitalTokens(info) {
    document.querySelectorAll('[data-hospital]').forEach(el => {
      const key = el.getAttribute('data-hospital');
      if (info[key] !== undefined) {
        el.textContent = info[key];
      }
    });
  }

  async function boot() {
    const slug = currentPageSlug();
    let info = {};
    try {
      info = await apiGet('/api/hospital');
    } catch (e) {
      console.warn('Failed to load hospital settings:', e);
    }
    applyTheme(info);
    renderLayout(info, slug);
    bindHospitalTokens(info);
    await applySeo(slug, info);
    return { info, slug };
  }

  return {
    esc,
    digits,
    telHref,
    apiGet,
    apiPost,
    boot,
    currentPageSlug
  };
})();
