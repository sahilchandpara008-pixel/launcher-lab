// ReelHome website: mobile menu, header state, scroll reveals and the screenshot gallery.
// No tracking, cookies or storage.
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
