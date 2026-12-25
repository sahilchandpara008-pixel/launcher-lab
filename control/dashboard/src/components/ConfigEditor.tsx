import { useEffect, useMemo, useState } from "react";
import { AlertOctagon, Power, Save, UploadCloud, Undo2 } from "lucide-react";
import { api, errorText } from "../lib/api";
import { useCan } from "../lib/session";
import { Badge, Button, Card, Field, Input, Switch, useConfirm, useToast } from "./ui";

export const INT_FIELDS: { key: string; label: string; unit: string; help: string }[] = [
  { key: "native_every_rows", label: "Feed ad every", unit: "rows", help: "Space sponsored cards in the discovery feed." },
  { key: "search_after_rows", label: "Search ad after", unit: "rows", help: "One card per title search. Each row contains 3 titles. No ads in people searches." },
  { key: "interstitial_every_details", label: "Interstitial every", unit: "detail views", help: "Full-screen ad after this many title detail pages." },
  { key: "interstitial_min_interval_seconds", label: "Minimum gap between interstitials", unit: "seconds", help: "Never two full-screen ads closer than this." },
  { key: "max_interstitials_per_session", label: "Interstitials per session", unit: "max", help: "0 stops interstitials without switching them off." },
  { key: "rewarded_ad_free_minutes", label: "Ad-free time after a rewarded video", unit: "minutes", help: "How long ads pause after the user watches a rewarded video." },
];
export const BOOL_FIELDS: { key: string; label: string; help: string }[] = [
  { key: "enabled", label: "All ads", help: "Master switch. Off hides every ad in the app." },
  { key: "native", label: "Discovery feed", help: "Sponsored cards between movie rows." },
  { key: "native_details", label: "Title details", help: "One card below the overview in 2.5.4 and later." },
  { key: "native_search", label: "Search results", help: "One card in movie and TV results in 2.5.4 and later." },
  { key: "interstitial", label: "Interstitial ads", help: "Full-screen ads between detail pages. Never at startup or on the home screen." },
  { key: "rewarded", label: "Rewarded ads", help: "Optional video the user chooses to watch for ad-free time." },
];

export function useConfigActions(cfg: any, reload: () => void) {
  const toast = useToast();
  const confirm = useConfirm();
  const saveDraft = async (ads: any) => {
    const base = cfg.draft || cfg.published;
    try { await api.put("/config/draft", { config: { ...base, ads } }); toast.ok("Saved as draft. Publish to send it to phones."); reload(); return true; }
    catch (e) { toast.error(errorText(e)); return false; }
  };
  const publish = async () => {
    const diff = cfg.diff as any[];
    if (!(await confirm({ title: "Publish to the Android app?", body: <>
      <ul className="list-disc space-y-1 pl-5">{diff.map((d, i) => <li key={i}><code>{d.path}</code>: {d.from === null ? `+ ${d.to}` : d.to === null ? `− ${d.from}` : `${JSON.stringify(d.from)} → ${JSON.stringify(d.to)}`}</li>)}</ul>
      <p className="mt-3">{cfg.cache_note}</p></>, confirm: "Publish" }))) return;
    try { const r = await api.post("/config/publish", { expected_revision: cfg.published_revision }); toast.ok(`Published revision ${r.revision}.`); reload(); } catch (e) { toast.error(errorText(e)); }
  };
  const discard = async () => {
    if (!(await confirm({ title: "Discard the draft?", body: "All unpublished changes are thrown away.", confirm: "Discard", danger: true }))) return;
    try { await api.del("/config/draft"); toast.ok("Draft discarded."); reload(); } catch (e) { toast.error(errorText(e)); }
  };
  const emergency = async (enabled: boolean) => {
    if (!(await confirm({ title: enabled ? "Switch ads back on?" : "Switch off all ads now?", body: enabled ? "Publishes ads.enabled = true immediately." : <>Publishes <code>ads.enabled = false</code> immediately, skipping the draft. Any unpublished draft is cleared. Phones stop showing ads on their next check.</>, confirm: enabled ? "Switch on" : "Switch off all ads", danger: !enabled, typeToConfirm: enabled ? undefined : "ADS OFF" }))) return;
    try { const r = await api.post("/config/emergency-ads", { enabled }); toast.ok(`Published revision ${r.revision}.`); reload(); } catch (e) { toast.error(errorText(e)); }
  };
  return { saveDraft, publish, discard, emergency };
}

export function AdsEditor({ cfg, reload, fields = "all" }: { cfg: any; reload: () => void; fields?: "all" | "switches" | "frequency" }) {
  const can = useCan();
  const working = cfg.draft || cfg.published;
  const [ads, setAds] = useState<any>(working.ads);
  const [busy, setBusy] = useState(false);
  useEffect(() => setAds(working.ads), [cfg]);
  const { saveDraft, publish, discard, emergency } = useConfigActions(cfg, reload);
  const edit = can("config.edit");
  const errors = useMemo(() => {
    const e: Record<string, string> = {};
    for (const f of INT_FIELDS) {
      const [min, max] = cfg.limits[f.key];
      const v = ads[f.key];
      if (!Number.isInteger(v) || v < min || v > max) e[f.key] = `Must be ${min}–${max}.`;
    }
    return e;
  }, [ads, cfg.limits]);
  const dirty = JSON.stringify(ads) !== JSON.stringify(working.ads);
  return (
    <div className="space-y-6">
      {cfg.draft && (
        <div className="flex flex-col gap-3 rounded-xl border border-coral/40 bg-coral/5 p-4 sm:flex-row sm:items-center">
          <div className="flex-1 text-sm"><b>Unpublished draft</b> by {cfg.draft_updated_by} · {cfg.diff.length} change(s)</div>
          <div className="flex gap-2">
            <Button size="sm" variant="ghost" icon={<Undo2 className="h-3.5 w-3.5" />} onClick={discard}>Discard</Button>
            {can("config.publish") ? <Button size="sm" variant="primary" icon={<UploadCloud className="h-3.5 w-3.5" />} onClick={publish}>Review and publish</Button> : <Badge>Needs an administrator to publish</Badge>}
          </div>
        </div>
      )}
      <div className={fields === "all" ? "grid gap-6 lg:grid-cols-2" : "grid gap-6"}>
        {fields !== "frequency" && (
          <Card title="Ad placements" description="The master switch overrides all five placements. Save and publish changes to apply them.">
            <div className="space-y-4">
              {BOOL_FIELDS.map((f) => (
                <div key={f.key} className="flex items-start justify-between gap-4">
                  <div><div className="flex items-center gap-2 text-sm font-medium">{f.label}{ads[f.key] !== cfg.published.ads[f.key] && <Badge tone="warn">changed</Badge>}</div><div className="text-xs text-muted">{f.help}</div></div>
                  <Switch label={f.label} checked={ads[f.key]} disabled={!edit} onChange={(v) => setAds({ ...ads, [f.key]: v })} />
                </div>
              ))}
            </div>
          </Card>
        )}
        {fields !== "switches" && (
          <Card title="Frequency limits" description="The app ignores the whole file if any value is outside its range, so the dashboard enforces the same ranges.">
            <div className="grid gap-4 sm:grid-cols-2">
              {INT_FIELDS.map((f) => (
                <Field key={f.key} label={`${f.label} (${f.unit})`} error={errors[f.key]} hint={`${f.help} Range ${cfg.limits[f.key][0]}–${cfg.limits[f.key][1]}.`}>
                  <Input type="number" disabled={!edit} min={cfg.limits[f.key][0]} max={cfg.limits[f.key][1]} value={Number.isFinite(ads[f.key]) ? ads[f.key] : ""} onChange={(e) => setAds({ ...ads, [f.key]: e.target.value === "" ? NaN : Number(e.target.value) })} />
                </Field>
              ))}
            </div>
          </Card>
        )}
      </div>
      <div className="flex flex-wrap items-center gap-2">
        <Button variant="primary" icon={<Save className="h-4 w-4" />} loading={busy} disabled={!edit || !dirty || Object.keys(errors).length > 0} onClick={async () => { setBusy(true); await saveDraft(ads); setBusy(false); }}>Save draft</Button>
        {dirty && <Button variant="ghost" onClick={() => setAds(working.ads)}>Reset</Button>}
        <div className="flex-1" />
        {can("config.publish") && (cfg.published.ads.enabled
          ? <Button variant="danger" icon={<AlertOctagon className="h-4 w-4" />} onClick={() => emergency(false)}>Emergency: all ads off</Button>
          : <Button icon={<Power className="h-4 w-4" />} onClick={() => emergency(true)}>Switch ads back on</Button>)}
      </div>
    </div>
  );
}
