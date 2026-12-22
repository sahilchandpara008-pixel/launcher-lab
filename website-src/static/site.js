// ReelHome website: mobile menu, header state, scroll reveals and the screenshot gallery.
(function () {
  const panel = document.getElementById('rh-privacy');
  const choices = document.getElementById('rh-choices');
  if (!panel || !choices || location.hostname !== 'reelhome-delta.vercel.app') return;
  const key = 'reelhome_pixel_v1';
  const id = '2041004783112823';
  const landing = /^\/(download\/?)?$/.test(location.pathname);
  const allow = document.getElementById('rh-yes');
  const blocked = navigator.globalPrivacyControl === true;
  let active = false;
  function readChoice() {
    try {
      const saved = JSON.parse(localStorage.getItem(key));
      if (saved && saved.until > Date.now()) return saved.choice;
    } catch {}
    return null;
  }
  function start() {
    if (blocked || active || !landing) return;
    active = true;
    const q = window.fbq = window._fbq = function () {
      if (q.callMethod) q.callMethod.apply(q, arguments);
      else q.queue.push(arguments);
    };
    q.queue = [];
    q.push = q;
    q.loaded = true;
    q.version = '2.0';
    q('consent', 'grant');
    q('set', 'autoConfig', false, id);
    q('init', id);
    q('trackSingle', id, 'PageView', {site:'reelhome'});
    const script = document.createElement('script');
    script.async = true;
    script.src = 'https://connect.facebook.net/en_US/fbevents.js';
    document.head.appendChild(script);
  }
  function stop() {
    if (active) window.fbq('consent', 'revoke');
    for (const name of ['_fbp','_fbc']) {
      for (const domain of ['', '; Domain=' + location.hostname]) {
        document.cookie = name + '=; Max-Age=0; Path=/; Secure; SameSite=Lax' + domain;
      }
    }
    if (active) location.reload();
  }
  function choose(choice) {
    if (blocked) choice = 'deny';
    try {
      localStorage.setItem(key, JSON.stringify({choice, until: Date.now() + 180*86400000}));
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
  else if (landing && !readChoice()) panel.hidden = false;
  window.addEventListener('storage', e => {
    if (e.key && e.key !== key) return;
    panel.hidden = true;
    if (readChoice() === 'allow') start();
    else stop();
  });
  window.addEventListener('pageshow', e => {
    if (e.persisted && active && readChoice() !== 'allow') stop();
  });
  document.addEventListener('click', e => {
    const a = e.target.closest('a[href]');
    if (!active || !a || a.origin !== 'https://play.google.com' ||
        a.pathname !== '/store/apps/details' || new URL(a.href).searchParams.get('id') !== 'com.reelhome.app') return;
    window.fbq('trackSingleCustom', id, 'GooglePlayRedirect', {site:'reelhome'});
  });
})();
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
  var show = function (i) {
    index = (i + shots.length) % shots.length;
    var s = shots[index];
    img.src = s.getAttribute("data-full");
    img.alt = s.querySelector("img").alt;
    cap.textContent = s.querySelector("figcaption strong").textContent + " - " + s.getAttribute("data-caption");
  };
  shots.forEach(function (s, i) {
    s.querySelector("button").addEventListener("click", function () { show(i); box.showModal(); box.querySelector(".close").focus(); });
  });
  box.querySelector(".prev").addEventListener("click", function () { show(index - 1); });
  box.querySelector(".next").addEventListener("click", function () { show(index + 1); });
  box.querySelector(".close").addEventListener("click", function () { box.close(); });
  box.addEventListener("click", function (e) { if (e.target === box || e.target.classList.contains("lightbox-inner")) box.close(); });
  box.addEventListener("keydown", function (e) {
    if (e.key === "ArrowRight") show(index + 1);
    if (e.key === "ArrowLeft") show(index - 1);
  });
  box.addEventListener("close", function () { var b = shots[index].querySelector("button"); if (b) b.focus(); });
})();
