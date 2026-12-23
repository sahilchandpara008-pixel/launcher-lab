import { useMemo, useState } from "react";
import { Link } from "react-router-dom";
import { Activity as ActivityIcon, ChevronRight, Search, SlidersHorizontal } from "lucide-react";
import { useApi } from "../lib/hooks";
import { useCan } from "../lib/session";
import { useConfigSave, type ChangeLine } from "../lib/configSave";
import { JOURNEYS, friendlyName, journeyOf, totals } from "../lib/labels";
import { fmtNum } from "../lib/format";
import { Button, Card, Empty, ErrorState, Input, LearnMore, LoadingBlock, Notice, PageHeader, Segmented, Switch, cx } from "../components/ui";

type R = "today" | "7d" | "30d";
const RANGES: { value: R; label: string }[] = [{ value: "today", label: "Today" }, { value: "7d", label: "7 days" }, { value: "30d", label: "30 days" }];

function SearchBox({ value, onChange, label }: { value: string; onChange: (v: string) => void; label: string }) {
  return (
    <div className="relative">
      <Search className="pointer-events-none absolute left-3 top-3 h-5 w-5 text-muted" aria-hidden="true" />
      <Input type="search" aria-label={label} placeholder={label} className="pl-10" value={value} onChange={(e) => onChange(e.target.value)} />
    </div>
  );
}

export default function Activity() {
  const [range, setRange] = useState<R>("7d");
  const [q, setQ] = useState("");
  const [tech, setTech] = useState(false);
  const data = useApi(`/analytics?range=${range}`);
  const cfg = useApi("/config");
  const live = useApi("/live?since=0");
  const collected: string[] = cfg.data?.published?.analytics_events ?? [];
  const rows = useMemo(() => {
    const t = totals(data.data?.rows ?? []);
    return [...t].map(([event, n]) => ({ event, n, name: friendlyName(event), journey: journeyOf(event) })).sort((a, b) => b.n - a.n);
  }, [data.data]);
  const needle = q.trim().toLowerCase();
  const shown = rows.filter((r) => !needle || r.name.toLowerCase().includes(needle) || r.event.includes(needle) || r.journey.toLowerCase().includes(needle));
  const max = rows[0]?.n || 1;

  return (
    <>
      <PageHeader title="Activity" description="What people do in the app, counted only for those who agreed to share usage." />
      <div className="mb-4 flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <Segmented label="Period" value={range} onChange={setRange} options={RANGES} />
        <Link to="/activity/manage" className="focus-ring inline-flex min-h-[44px] items-center justify-center gap-2 rounded-xl border border-line bg-surface px-4 text-sm font-medium hover:bg-raised"><SlidersHorizontal className="h-4 w-4" />Manage event collection</Link>
      </div>
      {live.data && <p className="mb-4 text-sm text-muted">{live.data.last_5_minutes ? `${live.data.last_5_minutes} actions in the last 5 minutes.` : "No actions in the last 5 minutes."}</p>}
      <Card padded={false}>
        <div className="flex flex-col gap-3 p-4 sm:flex-row sm:items-center sm:p-5">
          <div className="flex-1"><SearchBox value={q} onChange={setQ} label="Search actions" /></div>
          <label className="flex items-center justify-between gap-3 text-sm sm:justify-start"><span>Show technical names</span><Switch label="Show technical names" checked={tech} onChange={setTech} /></label>
        </div>
        {data.error && !data.data ? <ErrorState message={data.error} onRetry={data.reload} lastOk={data.lastOk} />
          : !data.data || !cfg.data ? <div className="px-5 pb-5"><LoadingBlock rows={5} /></div>
          : collected.length === 0 ? <Empty icon={<ActivityIcon className="h-5 w-5" />} title="Usage counting is off" action={<Link className="text-sm font-medium text-coral" to="/activity/manage">Choose actions to count</Link>}>The app isn’t asking anyone to share usage yet.</Empty>
          : rows.length === 0 ? <Empty icon={<ActivityIcon className="h-5 w-5" />} title="No data yet">Nothing has been counted in this period.</Empty>
          : shown.length === 0 ? <Empty title="No matching actions" />
          : (
            <ol className="divide-y divide-line border-t border-line">
              {shown.map((r) => (
                <li key={r.event} className="px-4 py-3 sm:px-5">
                  <div className="flex items-baseline justify-between gap-3">
                    <div className="min-w-0"><div className="font-medium">{r.name}</div><div className="text-xs text-muted">{r.journey}{tech && <> · <code className="break-all">{r.event}</code></>}</div></div>
                    <div className="num shrink-0 text-lg font-semibold">{fmtNum(r.n)}</div>
                  </div>
                  <div className="mt-2 h-1.5 overflow-hidden rounded-full bg-raised" aria-hidden="true"><div className="h-full rounded-full bg-coral/70" style={{ width: `${Math.max(2, (r.n / max) * 100)}%` }} /></div>
                </li>
              ))}
            </ol>
          )}
      </Card>
      <LearnMore>Each number counts actions, not people. ReelHome has no user IDs, so it can’t tell how many different people did something. Days follow UTC. Raw actions are kept for 48 hours, then only daily totals remain.</LearnMore>
    </>
  );
}

export function ManageEvents() {
  const can = useCan();
  const cfg = useApi("/config");
  const counts = useApi("/events?range=30d");
  const { save, busy, canPublish, blockedBy } = useConfigSave(cfg.data, async () => { await cfg.reload(); await counts.reload(); });
  const [q, setQ] = useState("");
  const [tech, setTech] = useState(false);
  const [edits, setEdits] = useState<Record<string, { a?: boolean; m?: boolean }>>({});
  const editable = can("events.edit") || can("marketing.edit");
  const pub = cfg.data?.published;
  const val = (e: string, k: "a" | "m") => edits[e]?.[k] ?? (k === "a" ? pub?.analytics_events.includes(e) : pub?.meta_events.includes(e)) ?? false;
  const set = (e: string, k: "a" | "m", v: boolean) => setEdits((x) => {
    const base = k === "a" ? pub.analytics_events.includes(e) : pub.meta_events.includes(e);
    const cur = { ...x[e], [k]: v };
    if (v === base) delete cur[k];
    const n = { ...x, [e]: cur };
    if (!Object.keys(cur).length) delete n[e];
    return n;
  });
  const lines: ChangeLine[] = Object.entries(edits).flatMap(([e, c]) => [
    ...(c.a !== undefined ? [{ label: `${friendlyName(e)} · ReelHome`, from: c.a ? "Off" : "On", to: c.a ? "On" : "Off" }] : []),
    ...(c.m !== undefined ? [{ label: `${friendlyName(e)} · Meta`, from: c.m ? "Off" : "On", to: c.m ? "On" : "Off" }] : []),
  ]);
  const countOf = (e: string) => counts.data?.events?.find((x: any) => x.event === e)?.count;
  const needle = q.trim().toLowerCase();

  const onSave = async () => {
    const order = JOURNEYS.flatMap((j) => j.events.map((x) => x.event));
    const analytics = order.filter((e) => val(e, "a"));
    const metaList = order.filter((e) => val(e, "m"));
    const firstOn = pub.analytics_events.length === 0 && analytics.length > 0;
    const metaNoOpen = metaList.length > 0 && !metaList.includes("fb_mobile_activate_app");
    const extra = <>{firstOn && <p className="text-amber-800 dark:text-amber-300">This is the first counted action, so the app will ask each person once whether to share usage. People who say no send nothing.</p>}{metaNoOpen && <p className="text-amber-800 dark:text-amber-300">Meta usually needs “App opened” turned on for the other actions to be measured.</p>}</>;
    if (await save({ ...cfg.data.published, analytics_events: analytics, meta_events: metaList }, lines, extra)) setEdits({});
  };

  return (
    <>
      <PageHeader title="Event collection" back={{ to: "/activity", label: "Activity" }} description="Choose which actions may be counted. A switch only allows an action after the person agrees in the app. People who say no send nothing." />
      {cfg.error && !cfg.data ? <Card><ErrorState message={cfg.error} onRetry={cfg.reload} lastOk={cfg.lastOk} /></Card> : !pub ? <Card><LoadingBlock rows={8} /></Card> : (
        <div className="space-y-4">
          {blockedBy && <Notice tone="warn" title={`${blockedBy} has unpublished changes`} action={<Link className="inline-flex min-h-[44px] items-center gap-1 text-sm font-medium text-coral" to="/settings/advanced/config">Review them<ChevronRight className="h-4 w-4" /></Link>}>Saving here is paused so their work isn’t overwritten.</Notice>}
          {!editable && <Notice>You can view these settings. Your role can’t change them.</Notice>}
          <div className="flex flex-col gap-3 sm:flex-row sm:items-center">
            <div className="flex-1"><SearchBox value={q} onChange={setQ} label="Search actions" /></div>
            <label className="flex items-center justify-between gap-3 text-sm"><span>Show technical names</span><Switch label="Show technical names" checked={tech} onChange={setTech} /></label>
          </div>
          <LearnMore>“ReelHome” counts the action in this dashboard. “Meta” lets the app pass it to Meta for ad measurement. They are separate. Turning a switch on doesn’t prove anything was delivered; check Meta’s Events Manager for that.</LearnMore>
          {JOURNEYS.map((j) => {
            const evs = j.events.filter((e) => !needle || e.name.toLowerCase().includes(needle) || e.event.includes(needle) || j.title.toLowerCase().includes(needle));
            if (!evs.length) return null;
            return (
              <section key={j.id} aria-labelledby={`j-${j.id}`} className="rounded-2xl border border-line bg-surface">
                <h2 id={`j-${j.id}`} className="px-4 pb-1 pt-4 font-semibold sm:px-5">{j.title}</h2>
                <ul className="divide-y divide-line">
                  {evs.map((e) => {
                    const c = countOf(e.event);
                    return (
                      <li key={e.event} className="flex flex-col gap-2 px-4 py-3 sm:flex-row sm:items-center sm:px-5">
                        <div className="min-w-0 flex-1">
                          <div className="font-medium">{e.name}{edits[e.event] && <span className="ml-2 text-xs font-normal text-coral">changed</span>}</div>
                          <div className="text-xs text-muted">{c === undefined ? "" : `${fmtNum(c)} in 30 days`}{tech && <> · <code className="break-all">{e.event}</code></>}</div>
                        </div>
                        <div className="flex gap-6">
                          <label className={cx("flex items-center gap-2 text-sm")}><span className="w-16 sm:w-auto">ReelHome</span><Switch label={`${e.name}: count in ReelHome`} checked={val(e.event, "a")} disabled={!editable || !!blockedBy || busy} onChange={(v) => set(e.event, "a", v)} /></label>
                          <label className="flex items-center gap-2 text-sm"><span className="w-10 sm:w-auto">Meta</span><Switch label={`${e.name}: send to Meta`} checked={val(e.event, "m")} disabled={!editable || !!blockedBy || busy} onChange={(v) => set(e.event, "m", v)} /></label>
                        </div>
                      </li>
                    );
                  })}
                </ul>
              </section>
            );
          })}
          {lines.length > 0 && (
            <div className="sticky bottom-[calc(5rem+env(safe-area-inset-bottom))] z-20 flex items-center gap-3 rounded-2xl border border-line bg-surface p-3 shadow-lg lg:bottom-4">
              <span className="min-w-0 flex-1 text-sm">{lines.length} unsaved {lines.length === 1 ? "change" : "changes"}</span>
              <Button variant="ghost" onClick={() => setEdits({})} disabled={busy}>Discard</Button>
              <Button variant="primary" onClick={onSave} loading={busy} disabled={!!blockedBy}>{canPublish ? "Save changes" : "Save for review"}</Button>
            </div>
          )}
        </div>
      )}
    </>
  );
}
