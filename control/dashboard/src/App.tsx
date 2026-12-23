import { useCallback, useEffect, useRef, useState, type ReactNode } from "react";
import { Navigate, NavLink, Route, Routes, useLocation } from "react-router-dom";
import { Activity as ActivityIcon, Coins, Home as HomeIcon, Loader2, LogOut, Settings as SettingsIcon, UserRound, WifiOff } from "lucide-react";
import { api, ApiError, FIXTURES, NetworkError, SESSION_EVENT, errorText } from "./lib/api";
import { SessionCtx, ROLE_LABEL, goToSignIn, signOut, type Me } from "./lib/session";
import { BackLink, Button, ErrorState, cx } from "./components/ui";
import Home from "./pages/Home";
import AdsPage from "./pages/Ads";
import Activity, { ManageEvents } from "./pages/Activity";
import Settings, { AdvancedSettings, AppSettings, ContentSettings, FeaturesSummary, PeopleSettings, applyTheme } from "./pages/Settings";
import MetaPage from "./pages/Meta";
import { AdmobOverview, AdDiagnostics } from "./pages/AdMob";
import RemoteConfig from "./pages/RemoteConfig";
import { AppInfo, ReleaseInfo } from "./pages/AppInfo";
import { Featured, Banners, Collections } from "./pages/Content";
import { ApiHealth, Integrations, Privacy, Admins, AuditLogs, GeneralSettings } from "./pages/System";

const NAV = [
  { to: "/", label: "Home", icon: HomeIcon, match: (p: string) => p === "/" },
  { to: "/ads", label: "Ads", icon: Coins, match: (p: string) => p.startsWith("/ads") },
  { to: "/activity", label: "Activity", icon: ActivityIcon, match: (p: string) => p.startsWith("/activity") },
  { to: "/settings", label: "Settings", icon: SettingsIcon, match: (p: string) => p.startsWith("/settings") },
];

/** Old addresses keep working: each goes to the new place for the same task. */
export const ALIASES: Record<string, string> = {
  "/live": "/activity", "/analytics": "/activity", "/marketing/events": "/activity/manage",
  "/marketing/meta": "/ads?tab=meta", "/marketing/pixel": "/ads?tab=meta", "/marketing/capi": "/ads/meta/advanced",
  "/marketing/campaigns": "/ads/meta/advanced", "/marketing/diagnostics": "/ads/meta/advanced",
  "/monetisation/overview": "/ads?tab=admob", "/monetisation/units": "/ads?tab=admob", "/monetisation/frequency": "/ads?tab=admob",
  "/monetisation/diagnostics": "/ads?tab=admob&why=1",
  "/app/config": "/settings/advanced/config", "/app/features": "/settings/app/features", "/app/info": "/settings/app/info", "/app/release": "/settings/app/release",
  "/content/movies": "/settings/content/movies", "/content/tv": "/settings/content/tv", "/content/banners": "/settings/content/banners", "/content/collections": "/settings/content/collections",
  "/system/health": "/settings/advanced/health", "/system/integrations": "/settings/advanced/integrations", "/system/privacy": "/settings/people/privacy",
  "/system/admins": "/settings/people/admins", "/system/audit": "/settings/advanced/audit", "/system/settings": "/settings/advanced/general",
};

function Alias({ to }: { to: string }) {
  const loc = useLocation();
  // Keep any extra query (for example ?admob=connected after the AdMob sign-in returns).
  const [path, q] = to.split("?");
  const params = new URLSearchParams(q);
  new URLSearchParams(loc.search).forEach((v, k) => params.set(k, v));
  const s = params.toString();
  return <Navigate to={path + (s ? `?${s}` : "")} replace />;
}
const Sub = ({ to, label, children }: { to: string; label: string; children: ReactNode }) => <><BackLink to={to} label={label} />{children}</>;

function AccountMenu({ me }: { me: Me }) {
  const [open, setOpen] = useState(false);
  const ref = useRef<HTMLDivElement>(null);
  useEffect(() => {
    if (!open) return;
    const close = (e: MouseEvent | KeyboardEvent) => { if (e instanceof KeyboardEvent ? e.key === "Escape" : !ref.current?.contains(e.target as Node)) setOpen(false); };
    document.addEventListener("mousedown", close); document.addEventListener("keydown", close);
    return () => { document.removeEventListener("mousedown", close); document.removeEventListener("keydown", close); };
  }, [open]);
  return (
    <div className="relative" ref={ref}>
      <button type="button" aria-haspopup="menu" aria-expanded={open} onClick={() => setOpen((o) => !o)} className="focus-ring flex min-h-[44px] items-center gap-2 rounded-xl px-2 hover:bg-raised" aria-label="Account">
        <span className="grid h-8 w-8 place-items-center rounded-full bg-raised text-muted"><UserRound className="h-4 w-4" /></span>
        <span className="hidden text-left text-xs sm:block"><span className="block max-w-[180px] truncate font-medium text-ink">{me.email}</span><span className="block text-muted">{ROLE_LABEL[me.role]}</span></span>
      </button>
      {open && (
        <div role="menu" className="absolute right-0 top-12 z-50 w-64 rounded-2xl border border-line bg-surface p-2 shadow-xl">
          <div className="px-3 py-2"><div className="break-all text-sm font-medium">{me.email}</div><div className="text-xs text-muted">{ROLE_LABEL[me.role]}</div></div>
          <button role="menuitem" type="button" onClick={() => signOut(me)} className="focus-ring flex min-h-[44px] w-full items-center gap-2 rounded-xl px-3 text-left text-sm hover:bg-raised"><LogOut className="h-4 w-4" />Sign out</button>
        </div>
      )}
    </div>
  );
}

type Boot = { state: "loading" } | { state: "ready"; me: Me } | { state: "offline" } | { state: "expired" } | { state: "error"; message: string };

export default function App() {
  const [boot, setBoot] = useState<Boot>({ state: "loading" });
  const [online, setOnline] = useState(navigator.onLine);
  const [expired, setExpired] = useState(false);
  const loc = useLocation();

  const loadMe = useCallback(async (silent = false) => {
    try {
      const me = await api.get<Me>("/me");
      setBoot({ state: "ready", me });
      setExpired(false);
    } catch (e) {
      if (e instanceof ApiError && e.status === 401) { if (silent) setExpired(true); else setBoot({ state: "expired" }); return; }
      // A network blip never signs anyone out. Keep the page and try again later.
      if (e instanceof NetworkError) { if (!silent) setBoot((b) => (b.state === "ready" ? b : { state: "offline" })); return; }
      if (!silent) setBoot({ state: "error", message: errorText(e) });
    }
  }, []);

  useEffect(() => { try { applyTheme((localStorage.getItem("rh-theme") as any) || "system"); } catch { applyTheme("system"); } loadMe(); }, [loadMe]);
  useEffect(() => {
    const onExpired = () => setExpired(true);
    const onOnline = () => { setOnline(true); loadMe(true); };
    const onOffline = () => setOnline(false);
    // Coming back to the tab (after backgrounding, rotating or unlocking) quietly re-checks the session.
    const onVisible = () => { if (document.visibilityState === "visible" && navigator.onLine) loadMe(true); };
    window.addEventListener(SESSION_EVENT, onExpired); window.addEventListener("online", onOnline); window.addEventListener("offline", onOffline);
    document.addEventListener("visibilitychange", onVisible); window.addEventListener("pageshow", onVisible);
    return () => { window.removeEventListener(SESSION_EVENT, onExpired); window.removeEventListener("online", onOnline); window.removeEventListener("offline", onOffline); document.removeEventListener("visibilitychange", onVisible); window.removeEventListener("pageshow", onVisible); };
  }, [loadMe]);
  useEffect(() => { if (boot.state === "offline" && online) loadMe(); }, [online, boot.state, loadMe]);
  useEffect(() => { window.scrollTo(0, 0); }, [loc.pathname]);

  if (boot.state === "loading") return <div className="grid min-h-[100svh] place-items-center"><Loader2 className="h-6 w-6 motion-safe:animate-spin text-coral" aria-label="Loading" /></div>;
  if (boot.state === "offline") return <Centered><WifiOff className="mx-auto mb-3 h-6 w-6 text-muted" /><h1 className="text-xl font-semibold">You’re offline</h1><p className="mt-1 text-sm text-muted">You’re still signed in. This page will load when you’re back online.</p><Button className="mt-4" onClick={() => loadMe()}>Try again</Button></Centered>;
  if (boot.state === "expired") return <Centered><h1 className="text-xl font-semibold">Please sign in</h1><p className="mt-1 text-sm text-muted">Your session has ended.</p><Button variant="primary" className="mt-4" onClick={goToSignIn}>Sign in</Button></Centered>;
  if (boot.state === "error") return <Centered><ErrorState message={boot.message} onRetry={() => loadMe()} /></Centered>;
  const me = boot.me;

  return (
    <SessionCtx.Provider value={me}>
      <a href="#main" className="sr-only focus:not-sr-only focus:fixed focus:left-4 focus:top-4 focus:z-[70] focus:rounded-xl focus:bg-surface focus:p-3">Skip to content</a>
      {FIXTURES && <div className="bg-amber-100 px-4 py-2 text-center text-xs text-amber-900 dark:bg-amber-500/15 dark:text-amber-200" role="note">Sample data preview. Not connected to your app or your accounts.</div>}
      {!online && <div className="bg-raised px-4 py-2 text-center text-xs" role="status">You’re offline. You’re still signed in; changes can’t be saved until you reconnect.</div>}
      {expired && <div className="bg-red-50 px-4 py-2 text-center text-sm text-red-800 dark:bg-red-500/15 dark:text-red-200" role="alert">Your session has ended. <button type="button" className="font-semibold underline" onClick={goToSignIn}>Sign in again</button></div>}
      <div className="lg:flex">
        <aside className="sticky top-0 hidden h-[100svh] w-56 shrink-0 flex-col border-r border-line bg-surface p-3 lg:flex">
          <div className="mb-4 flex items-center gap-2 px-2 py-2"><img src="/logo-144.webp" alt="" width="32" height="32" className="h-8 w-8 rounded-lg" /><span className="font-semibold">ReelHome</span></div>
          <nav aria-label="Main" className="space-y-1">
            {NAV.map((n) => <NavLink key={n.to} to={n.to} aria-current={n.match(loc.pathname) ? "page" : undefined} className={cx("focus-ring flex min-h-[44px] items-center gap-3 rounded-xl px-3 text-sm", n.match(loc.pathname) ? "bg-raised font-semibold text-ink" : "text-muted hover:bg-raised hover:text-ink")}><n.icon className={cx("h-5 w-5", n.match(loc.pathname) && "text-coral")} />{n.label}</NavLink>)}
          </nav>
        </aside>
        <div className="min-w-0 flex-1">
          <header className="sticky top-0 z-30 flex h-14 items-center justify-between gap-3 border-b border-line bg-bg/95 px-4 backdrop-blur pt-[env(safe-area-inset-top)] sm:px-6 lg:justify-end">
            <div className="flex items-center gap-2 lg:hidden"><img src="/logo-144.webp" alt="" width="28" height="28" className="h-7 w-7 rounded-lg" /><span className="font-semibold">ReelHome</span></div>
            <AccountMenu me={me} />
          </header>
          <main id="main" className="pb-nav mx-auto w-full max-w-3xl px-4 py-6 sm:px-6 lg:max-w-5xl">
            <Routes>
              <Route path="/" element={<Home />} />
              <Route path="/ads" element={<AdsPage />} />
              <Route path="/ads/admob/reports" element={<Sub to="/ads?tab=admob" label="Ads"><AdmobOverview /></Sub>} />
              <Route path="/ads/meta/advanced" element={<Sub to="/ads?tab=meta" label="Ads"><MetaPage initial="overview" /></Sub>} />
              <Route path="/activity" element={<Activity />} />
              <Route path="/activity/manage" element={<ManageEvents />} />
              <Route path="/settings" element={<Settings />} />
              <Route path="/settings/content" element={<ContentSettings />} />
              <Route path="/settings/content/movies" element={<Sub to="/settings/content" label="Movies and banners"><Featured kind="featured_movies" /></Sub>} />
              <Route path="/settings/content/tv" element={<Sub to="/settings/content" label="Movies and banners"><Featured kind="featured_tv" /></Sub>} />
              <Route path="/settings/content/collections" element={<Sub to="/settings/content" label="Movies and banners"><Collections /></Sub>} />
              <Route path="/settings/content/banners" element={<Sub to="/settings/content" label="Movies and banners"><Banners /></Sub>} />
              <Route path="/settings/app" element={<AppSettings />} />
              <Route path="/settings/app/features" element={<FeaturesSummary />} />
              <Route path="/settings/app/release" element={<Sub to="/settings/app" label="App settings"><ReleaseInfo /></Sub>} />
              <Route path="/settings/app/info" element={<Sub to="/settings/app" label="App settings"><AppInfo /></Sub>} />
              <Route path="/settings/people" element={<PeopleSettings />} />
              <Route path="/settings/people/admins" element={<Sub to="/settings/people" label="People and privacy"><Admins /></Sub>} />
              <Route path="/settings/people/privacy" element={<Sub to="/settings/people" label="People and privacy"><Privacy /></Sub>} />
              <Route path="/settings/advanced" element={<AdvancedSettings />} />
              <Route path="/settings/advanced/health" element={<Sub to="/settings/advanced" label="Advanced"><ApiHealth /></Sub>} />
              <Route path="/settings/advanced/integrations" element={<Sub to="/settings/advanced" label="Advanced"><Integrations /></Sub>} />
              <Route path="/settings/advanced/audit" element={<Sub to="/settings/advanced" label="Advanced"><AuditLogs /></Sub>} />
              <Route path="/settings/advanced/config" element={<Sub to="/settings/advanced" label="Advanced"><RemoteConfig /></Sub>} />
              <Route path="/settings/advanced/admob-checklist" element={<Sub to="/settings/advanced" label="Advanced"><AdDiagnostics /></Sub>} />
              <Route path="/settings/advanced/general" element={<Sub to="/settings/advanced" label="Advanced"><GeneralSettings /></Sub>} />
              {Object.entries(ALIASES).map(([from, to]) => <Route key={from} path={from} element={<Alias to={to} />} />)}
              <Route path="*" element={<Navigate to="/" replace />} />
            </Routes>
          </main>
        </div>
      </div>
      <nav aria-label="Main" className="fixed inset-x-0 bottom-0 z-40 border-t border-line bg-surface/95 pb-[env(safe-area-inset-bottom)] backdrop-blur lg:hidden">
        <ul className="mx-auto grid max-w-md grid-cols-4">
          {NAV.map((n) => {
            const active = n.match(loc.pathname);
            return (
              <li key={n.to}>
                <NavLink to={n.to} aria-current={active ? "page" : undefined} className={cx("focus-ring flex min-h-[60px] flex-col items-center justify-center gap-1 text-2xs", active ? "font-semibold text-coral" : "text-muted")}>
                  <n.icon className="h-6 w-6" aria-hidden="true" />{n.label}
                </NavLink>
              </li>
            );
          })}
        </ul>
      </nav>
    </SessionCtx.Provider>
  );
}

const Centered = ({ children }: { children: ReactNode }) => <div className="grid min-h-[100svh] place-items-center p-6 text-center"><div className="w-full max-w-sm">{children}</div></div>;
