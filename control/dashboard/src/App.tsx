import { useEffect, useState, type ReactNode } from "react";
import { NavLink, Route, Routes, useLocation, Navigate } from "react-router-dom";
import {
  LayoutDashboard, Activity, BarChart3, Megaphone, Code2, Server, ListChecks, LineChart, Stethoscope, Coins, Boxes, Gauge, ShieldAlert,
  SlidersHorizontal, ToggleRight, Info, Rocket, Film, Tv, Image, Library, HeartPulse, Plug, ShieldCheck, Users, ScrollText, Settings,
  ChevronsLeft, Menu, Moon, Sun, LogOut, Loader2,
} from "lucide-react";
import { api, errorText } from "./lib/api";
import { SessionCtx, type Me } from "./lib/session";
import { cx, ErrorState } from "./components/ui";
import Dashboard from "./pages/Dashboard";
import Live from "./pages/Live";
import Analytics from "./pages/Analytics";
import MetaPage from "./pages/Meta";
import EventManager from "./pages/EventManager";
import { AdmobOverview, AdUnits, AdFrequency, AdDiagnostics } from "./pages/AdMob";
import RemoteConfig from "./pages/RemoteConfig";
import Features from "./pages/Features";
import { AppInfo, ReleaseInfo } from "./pages/AppInfo";
import { Featured, Banners, Collections } from "./pages/Content";
import { ApiHealth, Integrations, Privacy, Admins, AuditLogs, GeneralSettings } from "./pages/System";

type Item = { to: string; label: string; icon: ReactNode };
const NAV: { group: string; items: Item[] }[] = [
  { group: "Overview", items: [
    { to: "/", label: "Dashboard", icon: <LayoutDashboard /> }, { to: "/live", label: "Live Activity", icon: <Activity /> }, { to: "/analytics", label: "Analytics", icon: <BarChart3 /> }] },
  { group: "Marketing", items: [
    { to: "/marketing/meta", label: "Meta Ads Integration", icon: <Megaphone /> }, { to: "/marketing/pixel", label: "Meta Pixel", icon: <Code2 /> },
    { to: "/marketing/capi", label: "Conversions API", icon: <Server /> }, { to: "/marketing/events", label: "Event Manager", icon: <ListChecks /> },
    { to: "/marketing/campaigns", label: "Campaign Performance", icon: <LineChart /> }, { to: "/marketing/diagnostics", label: "Event Diagnostics", icon: <Stethoscope /> }] },
  { group: "Monetisation", items: [
    { to: "/monetisation/overview", label: "AdMob Overview", icon: <Coins /> }, { to: "/monetisation/units", label: "Ad Units", icon: <Boxes /> },
    { to: "/monetisation/frequency", label: "Ad Frequency", icon: <Gauge /> }, { to: "/monetisation/diagnostics", label: "Ad Diagnostics", icon: <ShieldAlert /> }] },
  { group: "Application", items: [
    { to: "/app/config", label: "Remote Configuration", icon: <SlidersHorizontal /> }, { to: "/app/features", label: "Feature Management", icon: <ToggleRight /> },
    { to: "/app/info", label: "App Information", icon: <Info /> }, { to: "/app/release", label: "Release Information", icon: <Rocket /> }] },
  { group: "Content", items: [
    { to: "/content/movies", label: "Featured Movies", icon: <Film /> }, { to: "/content/tv", label: "Featured TV Shows", icon: <Tv /> },
    { to: "/content/banners", label: "Banners", icon: <Image /> }, { to: "/content/collections", label: "Collections", icon: <Library /> }] },
  { group: "System", items: [
    { to: "/system/health", label: "API Health", icon: <HeartPulse /> }, { to: "/system/integrations", label: "Integration Settings", icon: <Plug /> },
    { to: "/system/privacy", label: "Privacy and Consent", icon: <ShieldCheck /> }, { to: "/system/admins", label: "Admin Users", icon: <Users /> },
    { to: "/system/audit", label: "Audit Logs", icon: <ScrollText /> }, { to: "/system/settings", label: "General Settings", icon: <Settings /> }] },
];

const ROLE_LABEL: Record<string, string> = { OWNER: "Owner", ADMINISTRATOR: "Administrator", MARKETING_MANAGER: "Marketing manager", VIEWER: "Viewer" };

export default function App() {
  const [me, setMe] = useState<Me | null>(null);
  const [err, setErr] = useState<string | null>(null);
  const [collapsed, setCollapsed] = useState(() => { try { return localStorage.getItem("rh-nav") === "1"; } catch { return false; } });
  const [mobile, setMobile] = useState(false);
  const [dark, setDark] = useState(document.documentElement.classList.contains("dark"));
  const loc = useLocation();
  useEffect(() => { api.get<Me>("/me").then(setMe).catch((e) => setErr(errorText(e))); }, []);
  useEffect(() => setMobile(false), [loc.pathname]);
  useEffect(() => { document.documentElement.classList.toggle("dark", dark); try { localStorage.setItem("rh-theme", dark ? "dark" : "light"); } catch { /* ignore */ } }, [dark]);
  useEffect(() => { try { localStorage.setItem("rh-nav", collapsed ? "1" : "0"); } catch { /* ignore */ } }, [collapsed]);

  if (err) return <div className="grid min-h-full place-items-center p-6"><div className="w-full max-w-md rounded-2xl border border-line bg-surface"><ErrorState message={err} onRetry={() => location.reload()} /></div></div>;
  if (!me) return <div className="grid min-h-full place-items-center"><Loader2 className="h-6 w-6 animate-spin text-coral" /></div>;

  const sidebar = (
    <nav className="flex h-full flex-col">
      <div className={cx("flex h-16 items-center gap-3 px-4", collapsed && "lg:justify-center lg:px-0")}>
        <div className="grad grid h-9 w-9 shrink-0 place-items-center rounded-xl shadow-lg shadow-coral/30"><svg viewBox="0 0 24 24" className="h-4 w-4 fill-white"><path d="M8 5v14l11-7z" /></svg></div>
        <div className={cx("min-w-0", collapsed && "lg:hidden")}><div className="text-sm font-semibold leading-tight">ReelHome</div><div className="text-[11px] text-muted">Admin console</div></div>
      </div>
      <div className="flex-1 space-y-5 overflow-y-auto px-3 pb-4 pt-2">
        {NAV.map((g) => (
          <div key={g.group}>
            <div className={cx("mb-1.5 px-2 text-[10px] font-semibold uppercase tracking-[.16em] text-muted/80", collapsed && "lg:hidden")}>{g.group}</div>
            <ul className="space-y-0.5">
              {g.items.map((i) => (
                <li key={i.to}>
                  <NavLink to={i.to} end={i.to === "/"} title={collapsed ? i.label : undefined}
                    className={({ isActive }) => cx("focus-ring group flex items-center gap-3 rounded-lg px-2 py-1.5 text-sm transition [&_svg]:h-4 [&_svg]:w-4 [&_svg]:shrink-0",
                      collapsed && "lg:justify-center", isActive ? "bg-raised font-medium text-ink" : "text-muted hover:bg-raised/60 hover:text-ink")}>
                    {({ isActive }) => <><span className={cx(isActive && "text-coral")}>{i.icon}</span><span className={cx("truncate", collapsed && "lg:hidden")}>{i.label}</span></>}
                  </NavLink>
                </li>
              ))}
            </ul>
          </div>
        ))}
      </div>
    </nav>
  );

  return (
    <SessionCtx.Provider value={me}>
      <div className="flex min-h-full">
        <aside className={cx("fixed inset-y-0 left-0 z-40 hidden border-r border-line bg-surface transition-[width] lg:block", collapsed ? "w-[68px]" : "w-64")}>{sidebar}</aside>
        {mobile && <div className="fixed inset-0 z-40 bg-black/50 lg:hidden" onClick={() => setMobile(false)} />}
        <aside className={cx("fixed inset-y-0 left-0 z-50 w-72 border-r border-line bg-surface transition-transform lg:hidden", mobile ? "translate-x-0" : "-translate-x-full")}>{sidebar}</aside>
        <div className={cx("flex min-w-0 flex-1 flex-col transition-[padding]", collapsed ? "lg:pl-[68px]" : "lg:pl-64")}>
          <header className="sticky top-0 z-30 flex h-16 items-center gap-3 border-b border-line bg-bg/80 px-4 backdrop-blur sm:px-6">
            <button className="focus-ring rounded-lg p-2 text-muted hover:bg-raised lg:hidden" onClick={() => setMobile(true)} aria-label="Open menu"><Menu className="h-5 w-5" /></button>
            <button className="focus-ring hidden rounded-lg p-2 text-muted hover:bg-raised lg:block" onClick={() => setCollapsed((c) => !c)} aria-label="Collapse sidebar"><ChevronsLeft className={cx("h-5 w-5 transition", collapsed && "rotate-180")} /></button>
            <div className="flex-1" />
            {me.environment !== "production" && <span className="rounded-md bg-amber-500/15 px-2 py-1 text-xs font-medium text-amber-600 dark:text-amber-300">{me.environment}</span>}
            <button className="focus-ring rounded-lg p-2 text-muted hover:bg-raised" onClick={() => setDark((d) => !d)} aria-label="Toggle theme">{dark ? <Sun className="h-4 w-4" /> : <Moon className="h-4 w-4" />}</button>
            <div className="hidden text-right sm:block"><div className="text-xs font-medium">{me.email}</div><div className="text-[11px] text-muted">{ROLE_LABEL[me.role]}</div></div>
            <a href={me.logout_url} className="focus-ring inline-flex items-center gap-1.5 rounded-lg border border-line px-3 py-1.5 text-xs text-muted hover:text-ink" title="Sign out of Cloudflare Access"><LogOut className="h-3.5 w-3.5" />Sign out</a>
          </header>
          <main className="mx-auto w-full max-w-7xl flex-1 px-4 py-6 sm:px-6 lg:px-8">
            <Routes>
              <Route path="/" element={<Dashboard />} />
              <Route path="/live" element={<Live />} />
              <Route path="/analytics" element={<Analytics />} />
              <Route path="/marketing/meta" element={<MetaPage initial="overview" />} />
              <Route path="/marketing/pixel" element={<MetaPage initial="pixel" />} />
              <Route path="/marketing/capi" element={<MetaPage initial="capi" />} />
              <Route path="/marketing/events" element={<EventManager />} />
              <Route path="/marketing/campaigns" element={<MetaPage initial="campaigns" />} />
              <Route path="/marketing/diagnostics" element={<MetaPage initial="diagnostics" />} />
              <Route path="/monetisation/overview" element={<AdmobOverview />} />
              <Route path="/monetisation/units" element={<AdUnits />} />
              <Route path="/monetisation/frequency" element={<AdFrequency />} />
              <Route path="/monetisation/diagnostics" element={<AdDiagnostics />} />
              <Route path="/app/config" element={<RemoteConfig />} />
              <Route path="/app/features" element={<Features />} />
              <Route path="/app/info" element={<AppInfo />} />
              <Route path="/app/release" element={<ReleaseInfo />} />
              <Route path="/content/movies" element={<Featured kind="featured_movies" />} />
              <Route path="/content/tv" element={<Featured kind="featured_tv" />} />
              <Route path="/content/banners" element={<Banners />} />
              <Route path="/content/collections" element={<Collections />} />
              <Route path="/system/health" element={<ApiHealth />} />
              <Route path="/system/integrations" element={<Integrations />} />
              <Route path="/system/privacy" element={<Privacy />} />
              <Route path="/system/admins" element={<Admins />} />
              <Route path="/system/audit" element={<AuditLogs />} />
              <Route path="/system/settings" element={<GeneralSettings />} />
              <Route path="*" element={<Navigate to="/" replace />} />
            </Routes>
          </main>
        </div>
      </div>
    </SessionCtx.Provider>
  );
}
