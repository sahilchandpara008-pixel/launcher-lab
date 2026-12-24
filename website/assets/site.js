// ReelHome website: mobile menu, header state, scroll reveals and the screenshot gallery.
// Campaign tag, Google Play links and opt-in Meta Pixel measurement.
(function () {
  const PACKAGE = 'com.reelhome.app';
  const params = new URLSearchParams(location.search);
  const only = (name, value) => params.getAll(name).length === 1 && params.get(name) === value;
  const campaign = only('utm_source', 'meta') && only('utm_campaign', 'reelhome_launcher');
  const playLinks = document.querySelectorAll('a[data-play]');
  if (campaign) {
    // Tagged launcher campaign only: add the referrer to Play, and keep the two values on internal links.
    const referrer = encodeURIComponent('utm_source=meta&utm_campaign=reelhome_launcher');
    playLinks.forEach(a => { a.href = 'https://play.google.com/store/apps/details?id=' + PACKAGE + '&referrer=' + referrer; });
    document.querySelectorAll('a[href]').forEach(a => {
      const raw = a.getAttribute('href');
      if (!raw.startsWith('/') || raw.startsWith('//')) return;
      const url = new URL(raw, location.origin);
      url.searchParams.set('utm_source', 'meta');
      url.searchParams.set('utm_campaign', 'reelhome_launcher');
      a.setAttribute('href', url.pathname + url.search + url.hash);
    });
  }

  const PAGES = {'/': 'home', '/download/': 'download', '/download': 'download', '/about/': 'about',
    '/faq/': 'faq', '/support/': 'support', '/contact/': 'contact'};
  const marketing = Object.prototype.hasOwnProperty.call(PAGES, location.pathname);
  const pageType = marketing ? PAGES[location.pathname] : 'other';
  let active = false;
  function track(kind, name, data) {
    if (!active) return;
    try { window.fbq(kind, id, name, data); } catch {}
  }

  // One navigation and one event per genuine click. Never waits for measurement.
  let lastClick = 0;
  function onPlay(e) {
    const a = e.target.closest && e.target.closest('a[data-play]');
    if (!a || (e.type === 'auxclick' && e.button !== 1)) return;
    const now = Date.now();
    if (now - lastClick < 1000) { e.preventDefault(); return; }
    lastClick = now;
    const data = {app_name: 'ReelHome', package_name: PACKAGE, platform: 'Android', destination: 'Google Play',
      site: 'reelhome', button_location: a.getAttribute('data-play'), page_type: pageType};
    if (params.get('utm_source') === 'meta') data.campaign_source = 'meta';
    track('trackSingleCustom', 'GooglePlayRedirect', data);
  }
  document.addEventListener('click', onPlay);
  document.addEventListener('auxclick', onPlay);

  // Intentional views only: the screenshot viewer and feature buttons announce themselves.
  document.addEventListener('rh:view', e => {
    track('trackSingleCustom', e.detail.event, {site: 'reelhome', page_type: pageType, item: e.detail.item});
  });
  document.querySelectorAll('details').forEach(d => {
    const q = d.querySelector('summary');
    if (!q || !/launcher|home screen/i.test(q.textContent)) return;
    d.addEventListener('toggle', () => {
      if (d.open) track('trackSingleCustom', 'LauncherInfoView', {site: 'reelhome', page_type: pageType, item: 'faq'});
    });
  });

  const panel = document.getElementById('rh-privacy');
  const choices = document.getElementById('rh-choices');
  const id = '2041004783112823';
  if (!panel || !choices || location.hostname !== 'reelhome-delta.vercel.app') return;
  const key = 'reelhome_pixel_v1';
  const allow = document.getElementById('rh-yes');
  const blocked = navigator.globalPrivacyControl === true;
  function readChoice() {
    try {
      const saved = JSON.parse(localStorage.getItem(key));
      // An "allow" given before more events were added is asked again; "deny" always stands.
      if (saved && saved.until > Date.now() && (saved.choice === 'deny' || saved.v === 2)) return saved.choice;
    } catch {}
    return null;
  }
  function start() {
    if (blocked || active) return;
    active = true;
    const q = window.fbq = window._fbq = function () {
      if (q.callMethod) q.callMethod.apply(q, arguments);
      else q.queue.push(arguments);
    };
    q.queue = [];
    q.push = q;
    q.loaded = true;
    q.disablePushState = true; // one PageView per page load; anchor jumps are not new pages
    q.version = '2.0';
    q('consent', 'grant');
    q('set', 'autoConfig', false, id);
    q('init', id);
    if (marketing) q('trackSingle', id, 'PageView', {site: 'reelhome', page_type: pageType, platform: 'web'});
    if (pageType === 'download') q('trackSingle', id, 'ViewContent', {content_name: 'ReelHome',
      content_category: 'Android Application', content_ids: [PACKAGE], site: 'reelhome'});
    const script = document.createElement('script');
    script.async = true;
    script.src = 'https://connect.facebook.net/en_US/fbevents.js';
    document.head.appendChild(script);
  }
  function stop() {
    const was = active;
    active = false;
    if (was) window.fbq('consent', 'revoke');
    for (const name of ['_fbp', '_fbc']) {
      for (const domain of ['', '; Domain=' + location.hostname, '; Domain=.' + location.hostname]) {
        document.cookie = name + '=; Max-Age=0; Path=/; Secure; SameSite=Lax' + domain;
      }
    }
    if (was) location.reload();
  }
  function choose(choice) {
    if (blocked) choice = 'deny';
    try {
      localStorage.setItem(key, JSON.stringify({choice, until: Date.now() + 180 * 86400000, v: 2}));
    } catch {}
    panel.hidden = true;
    if (choice === 'allow') start();
    else stop();
  }
  choices.hidden = false;
  choices.onclick = () => { panel.hidden = false; document.getElementById('rh-no').focus(); };
  document.getElementById('rh-no').onclick = () => choose('deny');
  allow.onclick = () => choose('allow');
  if (blocked) {
    allow.disabled = true;
    document.getElementById('rh-note').textContent = 'Global Privacy Control is on. Ad measurement is off.';
    stop();
  } else if (readChoice() === 'allow') start();
  else if (marketing && !readChoice()) panel.hidden = false;
  window.addEventListener('storage', e => {
    if (e.key && e.key !== key) return;
    panel.hidden = true;
    if (readChoice() === 'allow') start();
    else stop();
  });
  window.addEventListener('pageshow', e => {
    if (e.persisted && active && readChoice() !== 'allow') stop();
  });
})();
// Keep the copyright year current between builds.
document.querySelectorAll('[data-year]').forEach(function (el) { el.textContent = String(new Date().getFullYear()); });

(function () {
  document.documentElement.classList.remove("no-js");

  var header = document.querySelector(".site-header");
  var onScroll = function () { if (header) header.classList.toggle("scrolled", window.scrollY > 8); };
  window.addEventListener("scroll", onScroll, { passive: true });
  onScroll();

  // Mobile navigation
  var menuBtn = document.querySelector(".menu-btn");
  var nav = document.getElementById("site-nav");
  if (menuBtn && nav) {
    var setOpen = function (open) {
      nav.classList.toggle("open", open);
      menuBtn.setAttribute("aria-expanded", String(open));
      menuBtn.setAttribute("aria-label", open ? "Close menu" : "Open menu");
    };
    menuBtn.addEventListener("click", function () { setOpen(menuBtn.getAttribute("aria-expanded") !== "true"); });
    nav.addEventListener("click", function (e) { if (e.target.closest("a")) setOpen(false); });
    document.addEventListener("keydown", function (e) { if (e.key === "Escape" && nav.classList.contains("open")) { setOpen(false); menuBtn.focus(); } });
    window.matchMedia("(min-width: 961px)").addEventListener("change", function () { setOpen(false); });
  }

  // Reveal on scroll (skipped when the person prefers reduced motion)
  var reduce = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
  var reveals = document.querySelectorAll(".reveal");
  if (reduce || !("IntersectionObserver" in window)) {
    reveals.forEach(function (el) { el.classList.add("in"); });
  } else {
    var io = new IntersectionObserver(function (entries) {
      entries.forEach(function (entry) { if (entry.isIntersecting) { entry.target.classList.add("in"); io.unobserve(entry.target); } });
    }, { rootMargin: "0px 0px -8% 0px" });
    reveals.forEach(function (el) { io.observe(el); });
  }

  // Sticky download button on phones: appears once the first button has scrolled away.
  var sticky = document.querySelector(".play-sticky");
  var firstPlay = document.querySelector("main a[data-play]");
  if (sticky && firstPlay && "IntersectionObserver" in window) {
    new IntersectionObserver(function (entries) {
      var e = entries[0];
      sticky.classList.toggle("show", !e.isIntersecting && e.boundingClientRect.top < 0);
    }).observe(firstPlay);
  }

  var view = function (event, item) { document.dispatchEvent(new CustomEvent("rh:view", { detail: { event: event, item: item } })); };

  // Screenshot gallery
  var track = document.querySelector(".gallery-track");
  if (!track) return;
  var shots = Array.prototype.slice.call(track.querySelectorAll(".shot"));
  var prev = document.querySelector(".gallery-controls .prev");
  var next = document.querySelector(".gallery-controls .next");
  var step = function () { return shots.length > 1 ? shots[1].offsetLeft - shots[0].offsetLeft : track.clientWidth; };
  var update = function () {
    if (!prev || !next) return;
    prev.disabled = track.scrollLeft <= 4;
    next.disabled = track.scrollLeft + track.clientWidth >= track.scrollWidth - 4;
  };
  var go = function (dir) { track.scrollBy({ left: dir * step(), behavior: reduce ? "auto" : "smooth" }); };
  if (prev) prev.addEventListener("click", function () { go(-1); });
  if (next) next.addEventListener("click", function () { go(1); });
  track.addEventListener("scroll", update, { passive: true });
  window.addEventListener("resize", update);
  track.addEventListener("keydown", function (e) {
    if (e.key === "ArrowRight") { e.preventDefault(); go(1); }
    if (e.key === "ArrowLeft") { e.preventDefault(); go(-1); }
  });
  update();

  // Full-screen preview
  var box = document.getElementById("lightbox");
  if (!box || typeof box.showModal !== "function") return;
  var img = box.querySelector("img");
  var cap = box.querySelector("figcaption");
  var index = 0;
  var opener = null;
  var show = function (i) {
    index = (i + shots.length) % shots.length;
    var s = shots[index];
    img.src = s.getAttribute("data-full");
    img.alt = s.querySelector("img").alt;
    box.querySelector(".prev").hidden = box.querySelector(".next").hidden = false;
    cap.textContent = s.querySelector("figcaption strong").textContent + " - " + s.getAttribute("data-caption");
  };
  shots.forEach(function (s, i) {
    s.querySelector("button").addEventListener("click", function () {
      opener = s.querySelector("button"); show(i); box.showModal(); box.querySelector(".close").focus();
      view("ScreenshotView", s.querySelector("figcaption strong").textContent);
    });
  });
  box.querySelector(".prev").addEventListener("click", function () { show(index - 1); });
  box.querySelector(".next").addEventListener("click", function () { show(index + 1); });
  box.querySelector(".close").addEventListener("click", function () { box.close(); });
  box.addEventListener("click", function (e) { if (e.target === box || e.target.classList.contains("lightbox-inner")) box.close(); });
  box.addEventListener("keydown", function (e) {
    if (e.key === "ArrowRight") show(index + 1);
    if (e.key === "ArrowLeft") show(index - 1);
  });
  box.addEventListener("close", function () { if (opener) opener.focus(); });
  Array.prototype.forEach.call(document.querySelectorAll(".see-screen"), function (button) {
    button.addEventListener("click", function () {
      opener = button;
      img.src = button.getAttribute("data-full");
      img.alt = button.getAttribute("data-alt");
      cap.textContent = button.getAttribute("data-alt");
      box.querySelector(".prev").hidden = box.querySelector(".next").hidden = true;
      box.showModal(); box.querySelector(".close").focus();
      view(button.getAttribute("data-event"), button.getAttribute("data-feature"));
    });
  });
})();
