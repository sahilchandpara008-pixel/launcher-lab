import { useEffect, useMemo, useState, type ReactNode } from "react";
import { Link, useSearchParams } from "react-router-dom";
import { ChevronRight, Copy, ExternalLink, Minus, Plus } from "lucide-react";
import { useApi, useRemembered } from "../lib/hooks";
import { useCan } from "../lib/session";
import { useConfigSave } from "../lib/configSave";
import { adChanges, adTiming, META_APP_ID, PLAY_URL, SHARED_PIXEL_ID, type Ads } from "../lib/labels";
import { Button, Card, Disclosure, ErrorState, LearnMore, List, ListRow, LoadingBlock, Mono, Notice, PageHeader, StatusPill, Switch, Tabs, cx, useToast } from "../components/ui";

const TABS = ["admob", "meta"] as const;
type Tab = (typeof TABS)[number];
const ext = "focus-ring inline-flex min-h-[44px] items-center gap-1.5 rounded-xl px-1 text-sm font-medium text-coral";

export default function AdsPage() {
  const [params, setParams] = useSearchParams();
  const [remembered, remember] = useRemembered<Tab>("rh-ads-tab", "admob", TABS);
  const tab: Tab = (TABS as readonly string[]).includes(params.get("tab") || "") ? (params.get("tab") as Tab) : remembered;
  const setTab = (t: string) => { remember(t as Tab); const p = new URLSearchParams(params); p.set("tab", t); p.delete("why"); setParams(p, { replace: true }); };
  return (
    <>
      <PageHeader title="Ads" />
      <Tabs value={tab} onChange={setTab} tabs={[{ id: "admob", label: "Earn with AdMob" }, { id: "meta", label: "Promote with Meta" }]} />
      {tab === "admob" ? <AdMobTab openWhy={params.get("why") === "1"} /> : <MetaTab />}
    </>
  );
}

// ---- AdMob ---------------------------------------------------------------------------------------------
const UNITS: { key: "native" | "interstitial" | "rewarded"; title: string; about: string }[] = [
  { key: "native", title: "Native", about: "Ad cards mixed into movie lists." },
  { key: "interstitial", title: "Interstitial", about: "Full-screen ads between movie pages. Never at startup or on the home screen." },
  { key: "rewarded", title: "Rewarded", about: "A video the user chooses to watch for time without ads." },
];

function Stepper({ label, value, onChange, min, max, unit, disabled }: { label: string; value: number; onChange: (n: number) => void; min: number; max: number; unit: string; disabled?: boolean }) {
  const bad = !Number.isInteger(value) || value < min || value > max;
  return (
    <div>
      <div className="mb-1.5 text-xs font-medium" id={`l-${label}`}>{label}</div>
      <div className="flex items-center gap-2">
        <button type="button" disabled={disabled || value <= min} onClick={() => onChange(Math.max(min, (Number.isInteger(value) ? value : min) - 1))} className="focus-ring grid h-11 w-11 place-items-center rounded-xl border border-line bg-surface disabled:opacity-40" aria-label={`Decrease ${label}`}><Minus className="h-4 w-4" /></button>
        <input aria-labelledby={`l-${label}`} inputMode="numeric" disabled={disabled} value={Number.isFinite(value) ? value : ""} onChange={(e) => onChange(e.target.value === "" ? NaN : Math.round(Number(e.target.value)))}
          className={cx("focus-ring h-11 w-20 rounded-xl border bg-surface text-center text-base", bad ? "border-red-600" : "border-line")} />
        <button type="button" disabled={disabled || value >= max} onClick={() => onChange(Math.min(max, (Number.isInteger(value) ? value : min) + 1))} className="focus-ring grid h-11 w-11 place-items-center rounded-xl border border-line bg-surface disabled:opacity-40" aria-label={`Increase ${label}`}><Plus className="h-4 w-4" /></button>
        <span className="text-sm text-muted">{unit}</span>
      </div>
      <div className={cx("mt-1 text-xs", bad ? "text-red-700 dark:text-red-300" : "text-muted")}>{bad ? `Choose ${min} to ${max}.` : `${min} to ${max}`}</div>
    </div>
  );
}

function AdMobTab({ openWhy }: { openWhy: boolean }) {
  const can = useCan();
  const cfg = useApi("/config");
  const admob = useApi("/admob");
  const report = useApi(can("reports.view") && admob.data?.config?.reporting_enabled ? "/admob/report?range=7d" : null);
  const { save, busy, blockedBy } = useConfigSave(cfg.data, cfg.reload);
  const published: Ads | null = cfg.data?.published?.ads ?? null;
  // Only the fields the person changed. Kept if saving fails.
  const [edits, setEdits] = useState<Partial<Ads>>({});
  const [open, setOpen] = useState<string | null>(null);
  const ads = useMemo(() => (published ? { ...published, ...edits } : null), [published, edits]);
  const changes = published && ads ? adChanges(published, ads) : [];
  const editable = can("config.edit");
  const minutes = ads ? Math.round(ads.interstitial_min_interval_seconds / 60) : 0;
  const invalid = !!ads && ([
    [ads.native_every_rows, 3, 100], [ads.interstitial_every_details, 4, 100], [minutes, 2, 1440], [ads.max_interstitials_per_session, 0, 5], [ads.rewarded_ad_free_minutes, 15, 1440],
  ] as const).some(([v, a, b]) => !Number.isInteger(v) || v < a || v > b);
  const set = (k: keyof Ads, v: unknown) => setEdits((e) => {
    const n = { ...e, [k]: v } as Partial<Ads>;
    if (published && published[k] === v) delete (n as any)[k];
    return n;
  });
  const onSave = async () => {
    if (!cfg.data || !ads) return;
    if (await save({ ...cfg.data.published, ads }, changes)) { setEdits({}); setOpen(null); }
  };
  const served = (unitId: string) => {
    if (report.data?.status !== "ok") return null;
    const rows = report.data.rows.filter((r: any) => r.ad_unit === unitId || r.ad_unit?.endsWith(unitId.split("/")[1]));
    return rows.reduce((s: number, r: any) => s + (r.impressions || 0), 0);
  };

  if (cfg.error && !cfg.data) return <Card><ErrorState message={cfg.error} onRetry={cfg.reload} lastOk={cfg.lastOk} /></Card>;
  if (!ads || !published) return <Card><LoadingBlock rows={4} /></Card>;
  return (
    <div className="space-y-6">
      {blockedBy && <Notice tone="warn" title={`${blockedBy} has unpublished changes`} action={<Link className={ext} to="/settings/advanced/config">Review them<ChevronRight className="h-4 w-4" /></Link>}>Saving here is paused so their work isn’t overwritten.</Notice>}

      <List>
        <div className="flex min-h-[64px] items-center gap-3 px-4 py-3 sm:px-5">
          <div className="min-w-0 flex-1"><div className="font-medium">All ads</div><div className="text-xs text-muted">{ads.enabled ? "Ads are allowed in the app." : "Every ad is switched off in the app."}</div></div>
          <Switch label="All ads" checked={ads.enabled} disabled={!editable || !!blockedBy} onChange={(v) => set("enabled", v)} />
        </div>
        {UNITS.map((u) => {
          const on = ads.enabled && ads[u.key];
          const unitId = admob.data?.config?.ad_units?.[u.key] as string | undefined;
          const impressions = unitId ? served(unitId) : null;
          return (
            <div key={u.key} className="px-4 py-4 sm:px-5">
              <div className="flex items-start gap-3">
                <div className="min-w-0 flex-1">
                  <div className="font-medium">{u.title}</div>
                  <div className="text-xs text-muted">{u.about}</div>
                  <div className="mt-2 text-sm">{adTiming(ads, u.key)}</div>
                  <dl className="mt-2 grid grid-cols-2 gap-2 text-xs">
                    <div><dt className="text-muted">Enabled in app</dt><dd className="mt-0.5"><StatusPill status={on ? "ok" : "disabled"} label={on ? "On" : "Off"} /></dd></div>
                    <div><dt className="text-muted">Serving ads</dt><dd className="mt-0.5">{impressions === null
                      ? <a className="inline-flex min-h-[24px] items-center gap-1 font-medium text-coral" href="https://apps.admob.com" target="_blank" rel="noreferrer noopener">Check in AdMob<ExternalLink className="h-3.5 w-3.5" /></a>
                      : impressions > 0 ? <StatusPill status="ok" label={`${impressions.toLocaleString("en-IN")} shown in 7 days`} /> : <StatusPill status="warning" label="None shown in 7 days" />}</dd></div>
                  </dl>
                </div>
                {editable && <Button size="sm" aria-expanded={open === u.key} onClick={() => setOpen(open === u.key ? null : u.key)}>{open === u.key ? "Close" : "Edit"}</Button>}
              </div>
              {open === u.key && (
                <div className="mt-4 space-y-4 rounded-xl bg-raised p-4">
                  <div className="flex items-center justify-between gap-3"><span className="text-sm font-medium">Show {u.title.toLowerCase()} ads</span><Switch label={`Show ${u.title} ads`} checked={ads[u.key]} disabled={!!blockedBy} onChange={(v) => set(u.key, v)} /></div>
                  {u.key === "native" && <Stepper label="One ad card after every" value={ads.native_every_rows} min={3} max={100} unit="rows" onChange={(n) => set("native_every_rows", n)} disabled={!!blockedBy} />}
                  {u.key === "interstitial" && <>
                    <Stepper label="Show after every" value={ads.interstitial_every_details} min={4} max={100} unit="movie pages" onChange={(n) => set("interstitial_every_details", n)} disabled={!!blockedBy} />
                    <Stepper label="Wait at least" value={minutes} min={2} max={1440} unit="minutes between them" onChange={(n) => set("interstitial_min_interval_seconds", Number.isFinite(n) ? n * 60 : NaN)} disabled={!!blockedBy} />
                    <Stepper label="At most" value={ads.max_interstitials_per_session} min={0} max={5} unit="per session" onChange={(n) => set("max_interstitials_per_session", n)} disabled={!!blockedBy} />
                  </>}
                  {u.key === "rewarded" && <Stepper label="Ad-free time after watching" value={ads.rewarded_ad_free_minutes} min={15} max={1440} unit="minutes" onChange={(n) => set("rewarded_ad_free_minutes", n)} disabled={!!blockedBy} />}
                </div>
              )}
            </div>
          );
        })}
      </List>

      {changes.length > 0 && (
        <div className="sticky bottom-[calc(5rem+env(safe-area-inset-bottom))] z-20 flex items-center gap-3 rounded-2xl border border-line bg-surface p-3 shadow-lg lg:bottom-4">
          <span className="min-w-0 flex-1 text-sm">{changes.length} unsaved {changes.length === 1 ? "change" : "changes"}</span>
          <Button variant="ghost" onClick={() => setEdits({})} disabled={busy}>Discard</Button>
          <Button variant="primary" onClick={onSave} loading={busy} disabled={invalid || !!blockedBy}>Save changes</Button>
        </div>
      )}

      <WhyMissing open={openWhy} checklist={admob.data?.checklist} />

      <List>
        <ListRow to="/ads/admob/reports" title="Reports and connection" detail="Earnings and requests from AdMob, when connected" />
        <ListRow href="https://apps.admob.com" title="Open AdMob" detail="Review status, payments and policy messages" />
      </List>
    </div>
  );
}

const CHECKS: { key: string; title: string; fix: ReactNode }[] = [
  { key: "store_linked", title: "App linked to its Play Store listing", fix: <>In AdMob, open the app, then App settings → Add store. Use the package below.</> },
  { key: "app_ads_txt", title: "app-ads.txt found on the website", fix: <>AdMob reads app-ads.txt from the website on the Play listing. It can take a few days to update.</> },
  { key: "app_approval", title: "App approved by AdMob", fix: <>New apps show “Requires review” or “Limited ad serving” at first. Serving improves after review.</> },
  { key: "consent_message", title: "Privacy messages published", fix: <>In AdMob → Privacy & messaging, publish the European and US state messages for ReelHome. Without them some people see no ads.</> },
  { key: "ad_units", title: "Test phone shows ads", fix: <>“No fill” is normal with little traffic or before approval. Never tap your own ads.</> },
];

function WhyMissing({ open, checklist }: { open: boolean; checklist: any }) {
  const toast = useToast();
  useEffect(() => { if (open) document.getElementById("why-ads")?.scrollIntoView({ block: "start" }); }, [open]);
  const copy = () => navigator.clipboard?.writeText(PLAY_URL).then(() => toast.ok("Play link copied"), () => toast.error("Couldn’t copy"));
  return (
    <Disclosure id="why-ads" defaultOpen={open} title="Why are ads missing?">
      <p className="mb-4 text-sm text-muted">Check these in order. Statuses are what was last confirmed in AdMob{checklist?.last_verified ? ` on ${new Date(checklist.last_verified * 1000).toLocaleDateString("en-IN", { dateStyle: "medium" })}` : ""}.</p>
      <ol className="space-y-3">
        {CHECKS.map((c, i) => {
          const s = checklist?.[c.key]?.status || "unknown";
          return (
            <li key={c.key} className="rounded-xl border border-line p-3">
              <div className="flex flex-wrap items-center justify-between gap-2"><span className="font-medium">{i + 1}. {c.title}</span><StatusPill status={s === "ok" ? "ok" : s === "error" ? "error" : s === "warning" ? "warning" : s === "pending" ? "pending" : "unknown"} label={s === "ok" ? "Done" : s === "error" ? "Problem" : s === "warning" ? "Check" : s === "pending" ? "Waiting" : "Not checked"} /></div>
              <p className="mt-1 text-xs text-muted">{c.fix}</p>
              {checklist?.[c.key]?.note && <p className="mt-1 text-xs">Note: {checklist[c.key].note}</p>}
            </li>
          );
        })}
      </ol>
      <div className="mt-4 space-y-3 rounded-xl bg-raised p-3">
        <div><div className="text-xs text-muted">Package</div><Mono copy>com.reelhome.app</Mono></div>
        <Button size="sm" icon={<Copy className="h-4 w-4" />} onClick={copy}>Copy Play link</Button>
      </div>
      <p className="mt-3 text-xs text-muted">To update these statuses, go to Settings → Advanced → AdMob checklist.</p>
    </Disclosure>
  );
}

// ---- Meta ----------------------------------------------------------------------------------------------------
function MetaTab() {
  const meta = useApi("/meta");
  if (meta.error && !meta.data) return <Card><ErrorState message={meta.error} onRetry={meta.reload} lastOk={meta.lastOk} /></Card>;
  if (!meta.data) return <Card><LoadingBlock rows={4} /></Card>;
  const a = meta.data.android || {};
  const configured = !!a.meta_sdk_in_current_release && !!a.activation_event_published;
  const marked = (a.meta_events_published || []).length;
  return (
    <div className="space-y-6">
      <Card title="Android app events" description="What the app tells Meta, after the user agrees.">
        <dl className="grid grid-cols-2 gap-3 text-sm">
          <div><dt className="text-xs text-muted">Set up</dt><dd className="mt-0.5"><StatusPill status={configured ? "ok" : "not_configured"} label={configured ? "Configured" : "Not set up"} /></dd></div>
          <div><dt className="text-xs text-muted">Receiving data</dt><dd className="mt-0.5"><StatusPill status="unknown" label="Unknown" /></dd></div>
        </dl>
        <p className="mt-3 text-sm">{marked} of 26 actions can be sent to Meta.</p>
        <LearnMore>The app sends an action to Meta only if the person agreed in the app and the action is allowed below. This page can’t see Meta’s side, so “Receiving data” stays unknown until you check Events Manager.</LearnMore>
        <div className="mt-1 flex flex-wrap gap-x-4">
          <Link className={ext} to="/activity/manage">Choose actions<ChevronRight className="h-4 w-4" /></Link>
          <a className={ext} href="https://business.facebook.com/events_manager2" target="_blank" rel="noreferrer noopener">Check in Events Manager<ExternalLink className="h-4 w-4" /></a>
        </div>
      </Card>

      <Card title="Website Pixel" description="Measures visits to the ReelHome website, after visitors agree.">
        <dl className="grid grid-cols-2 gap-3 text-sm">
          <div><dt className="text-xs text-muted">Set up</dt><dd className="mt-0.5"><StatusPill status={meta.data.website_pixel?.installed ? "ok" : "not_configured"} label={meta.data.website_pixel?.installed ? "Configured" : "Not set up"} /></dd></div>
          <div><dt className="text-xs text-muted">Receiving data</dt><dd className="mt-0.5"><StatusPill status="unknown" label="Unknown" /></dd></div>
        </dl>
        <dl className="mt-3 space-y-2 text-sm">
          <div><dt className="text-xs text-muted">Consent</dt><dd>Off until the visitor taps Allow. Can be withdrawn in Cookie choices.</dd></div>
          <div><dt className="text-xs text-muted">Events sent after Allow</dt><dd>PageView, ViewContent, GooglePlayRedirect, ScreenshotView, FeatureView, LauncherInfoView</dd></div>
          <div><dt className="text-xs text-muted">Download buttons open</dt><dd><a className="break-all text-coral" href={PLAY_URL} target="_blank" rel="noopener noreferrer">{PLAY_URL}</a></dd></div>
        </dl>
        <a className={ext} href="https://reelhome-delta.vercel.app/download/" target="_blank" rel="noopener noreferrer">Open the download page to test</a>
        <p className="mt-3 rounded-xl bg-raised p-3 text-sm"><b>This Pixel is shared.</b> It also receives Shopdeck traffic, so its numbers in Meta are not all ReelHome visits.</p>
      </Card>

      <Disclosure title="Advanced">
        <div className="space-y-3 text-sm">
          <div><div className="text-xs text-muted">Meta App ID</div><Mono copy>{meta.data.config?.app_id || META_APP_ID}</Mono></div>
          <div><div className="text-xs text-muted">Website Pixel ID (shared)</div><Mono copy>{SHARED_PIXEL_ID}</Mono></div>
          <p className="text-xs text-muted">This dashboard never creates campaigns, changes budgets or spends money.</p>
          <Link className={ext} to="/ads/meta/advanced">IDs, Conversions API, tokens and diagnostics<ChevronRight className="h-4 w-4" /></Link>
        </div>
      </Disclosure>
    </div>
  );
}
