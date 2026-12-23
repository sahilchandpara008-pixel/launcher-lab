import { useEffect, useState, type ReactNode } from "react";
import { Link } from "react-router-dom";
import { ClipboardCheck, Coins, Database, Film, FileJson, Gauge, HeartPulse, Image, KeyRound, Library, Info, LogOut, Megaphone, Rocket, ScrollText, ShieldCheck, SlidersHorizontal, Tv, Users, Wrench } from "lucide-react";
import { useApi } from "../lib/hooks";
import { ROLE_LABEL, signOut, useCan, useMe } from "../lib/session";
import { Button, Card, List, ListRow, PageHeader, Segmented, StatusPill } from "../components/ui";

export type Theme = "system" | "light" | "dark";
export function applyTheme(t: Theme) {
  const dark = t === "dark" || (t === "system" && matchMedia("(prefers-color-scheme: dark)").matches);
  document.documentElement.classList.toggle("dark", dark);
}
export function useTheme() {
  const [t, setT] = useState<Theme>(() => { try { return (localStorage.getItem("rh-theme") as Theme) || "system"; } catch { return "system"; } });
  useEffect(() => {
    applyTheme(t);
    try { localStorage.setItem("rh-theme", t); } catch { /* ignore */ }
    const mq = matchMedia("(prefers-color-scheme: dark)");
    const on = () => t === "system" && applyTheme("system");
    mq.addEventListener("change", on);
    return () => mq.removeEventListener("change", on);
  }, [t]);
  return [t, setT] as const;
}

export default function Settings() {
  const me = useMe();
  const [theme, setTheme] = useTheme();
  return (
    <>
      <PageHeader title="Settings" />
      <div className="space-y-6">
        <List>
          <ListRow to="/settings/content" icon={<Film />} title="Movies and banners" detail="Featured movies, TV, collections and banners" />
          <ListRow to="/settings/app" icon={<SlidersHorizontal />} title="App settings" detail="Features, release and app information" />
          <ListRow to="/settings/people" icon={<Users />} title="People and privacy" detail="Who can sign in, and privacy checks" />
          <ListRow to="/settings/advanced" icon={<Wrench />} title="Advanced" detail="Health, integrations, audit log and raw configuration" />
        </List>
        <Card title="Your account">
          <div className="space-y-4">
            <div><div className="break-all font-medium">{me.email}</div><div className="text-xs text-muted">{ROLE_LABEL[me.role]}</div></div>
            <div className="flex flex-wrap items-center justify-between gap-3"><span className="text-sm">Appearance</span><Segmented label="Appearance" value={theme} onChange={setTheme} options={[{ value: "system", label: "Auto" }, { value: "light", label: "Light" }, { value: "dark", label: "Dark" }]} /></div>
            <Button variant="secondary" className="w-full sm:w-auto" icon={<LogOut className="h-4 w-4" />} onClick={() => signOut(me)}>Sign out</Button>
          </div>
        </Card>
      </div>
    </>
  );
}

const Section = ({ title, back = "/settings", backLabel = "Settings", children }: { title: string; back?: string; backLabel?: string; children: ReactNode }) => (
  <><PageHeader title={title} back={{ to: back, label: backLabel }} /><List>{children}</List></>
);

export function ContentSettings() {
  return (
    <Section title="Movies and banners">
      <ListRow to="/settings/content/movies" icon={<Film />} title="Featured movies" />
      <ListRow to="/settings/content/tv" icon={<Tv />} title="Featured TV shows" />
      <ListRow to="/settings/content/collections" icon={<Library />} title="Collections" />
      <ListRow to="/settings/content/banners" icon={<Image />} title="Banners" />
    </Section>
  );
}

export function AppSettings() {
  return (
    <Section title="App settings">
      <ListRow to="/settings/app/features" icon={<Gauge />} title="Features" detail="What the app can switch without an update" />
      <ListRow to="/settings/app/release" icon={<Rocket />} title="Release" detail="Current version and Play Store status" />
      <ListRow to="/settings/app/info" icon={<Info />} title="App information" detail="Package, links and support email" />
    </Section>
  );
}

export function PeopleSettings() {
  const can = useCan();
  return (
    <Section title="People and privacy">
      <ListRow to="/settings/people/admins" icon={<Users />} title="People" detail={can("*") ? "Who can sign in and what they can do" : "Owner only"} />
      <ListRow to="/settings/people/privacy" icon={<ShieldCheck />} title="Privacy and consent" detail="What the app collects and your checks" />
    </Section>
  );
}

export function AdvancedSettings() {
  return (
    <Section title="Advanced">
      <ListRow to="/settings/advanced/health" icon={<HeartPulse />} title="Health checks" />
      <ListRow to="/settings/advanced/integrations" icon={<KeyRound />} title="Integrations and credentials" />
      <ListRow to="/settings/advanced/audit" icon={<ScrollText />} title="Audit log" />
      <ListRow to="/settings/advanced/config" icon={<FileJson />} title="Raw configuration" detail="The exact file the app reads, history and rollback" />
      <ListRow to="/settings/advanced/admob-checklist" icon={<ClipboardCheck />} title="AdMob checklist" detail="Record what you confirmed in AdMob" />
      <ListRow to="/ads/admob/reports" icon={<Coins />} title="AdMob reports and connection" />
      <ListRow to="/ads/meta/advanced" icon={<Megaphone />} title="Meta advanced" />
      <ListRow to="/settings/advanced/general" icon={<Database />} title="Limits and retention" />
    </Section>
  );
}

/** Read-only summary, so ad switches live in one place (Ads) and actions in one place (Activity). */
export function FeaturesSummary() {
  const cfg = useApi("/config");
  const p = cfg.data?.published;
  return (
    <>
      <PageHeader title="Features" back={{ to: "/settings/app", label: "App settings" }} description="Things the current app can change without an update." />
      <List>
        <ListRow to="/ads" title="Ads" status={p ? <StatusPill status={p.ads.enabled ? "ok" : "disabled"} label={p.ads.enabled ? "On" : "Off"} /> : null} detail="Change in Ads" />
        <ListRow to="/activity/manage" title="Usage counting" status={p ? <StatusPill status={p.analytics_events.length ? "ok" : "disabled"} label={p.analytics_events.length ? `${p.analytics_events.length} actions` : "Off"} /> : null} detail="Change in Activity" />
        <ListRow title="Home screen (launcher)" detail="Optional. People choose it in Android’s own settings. It can’t be changed from here." />
      </List>
      <p className="mt-4 text-xs text-muted">Anything else needs a new app version. <Link className="text-coral" to="/settings/app/release">See release</Link></p>
    </>
  );
}
