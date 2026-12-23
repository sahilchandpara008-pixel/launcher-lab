import { useCallback, useMemo, useState } from "react";
import { Link } from "react-router-dom";
import { Coins, Film, Megaphone, RefreshCw } from "lucide-react";
import { useApi } from "../lib/hooks";
import { FIXTURES } from "../lib/api";
import { useCan, useMe } from "../lib/session";
import { fmtNum } from "../lib/format";
import { SUMMARY, topIssue, totals, type Ads } from "../lib/labels";
import { Badge, Button, LearnMore, List, ListRow, Notice, Segmented, Skeleton, StatusPill, cx } from "../components/ui";

type R = "today" | "7d" | "30d";
const RANGES: { value: R; label: string }[] = [{ value: "today", label: "Today" }, { value: "7d", label: "7 days" }, { value: "30d", label: "30 days" }];

function Sparkline({ points }: { points: number[] }) {
  const max = Math.max(...points, 1), w = 120, h = 32;
  const d = points.map((v, i) => `${i === 0 ? "M" : "L"}${(i / (points.length - 1)) * w},${h - (v / max) * (h - 4) - 2}`).join(" ");
  return <svg viewBox={`0 0 ${w} ${h}`} className="h-8 w-28 text-coral" aria-hidden="true"><path d={d} fill="none" stroke="currentColor" strokeWidth="2" strokeLinejoin="round" strokeLinecap="round" /></svg>;
}

export default function Home() {
  const can = useCan();
  const me = useMe();
  const [range, setRange] = useState<R>("7d");
  const cfg = useApi("/config");
  const analytics = useApi(`/analytics?range=${range}`);
  const health = useApi("/health");
  const admob = useApi("/admob");
  const meta = useApi("/meta");
  const report = useApi(can("reports.view") && admob.data?.config?.reporting_enabled ? "/admob/report?range=7d" : null);
  const [refreshedAt, setRefreshedAt] = useState(Date.now());
  const refresh = useCallback(async () => {
    await Promise.all([cfg.reload(), analytics.reload(), health.reload(), admob.reload(), meta.reload(), report.reload()]);
    setRefreshedAt(Date.now());
  }, [cfg, analytics, health, admob, meta, report]);

  const ads: Ads | null = cfg.data?.published?.ads ?? null;
  const collected: string[] = cfg.data?.published?.analytics_events ?? [];
  const issue = topIssue({ ads, healthHistory: health.data?.history, integrations: health.data?.integrations, admobChecklist: admob.data?.checklist });
  const sums = useMemo(() => totals(analytics.data?.rows ?? []), [analytics.data]);
  const trend = useMemo(() => {
    if (!analytics.data || range === "today") return null;
    const byDay = new Map<string, number>();
    for (const r of analytics.data.rows) if (r.event === "fb_mobile_activate_app") byDay.set(r.day, (byDay.get(r.day) || 0) + r.count);
    const days: number[] = [];
    for (let t = Date.parse(analytics.data.range.from); t <= Date.parse(analytics.data.range.to); t += 864e5) days.push(byDay.get(new Date(t).toISOString().slice(0, 10)) || 0);
    return days.filter((n) => n > 0).length >= 3 ? days : null;
  }, [analytics.data, range]);

  // Status rows: confirmed facts only.
  const servedUnits = (report.data?.rows ?? []).filter((r: any) => (r.impressions || 0) > 0).length;
  const admobRow = !ads ? null : !ads.enabled
    ? { status: <StatusPill status="error" label="All ads off" />, detail: "Turn ads back on in Ads" }
    : report.data?.status === "ok"
      ? servedUnits ? { status: <StatusPill status="ok" label="Serving ads" />, detail: `Ads shown in the last 7 days` } : { status: <StatusPill status="warning" label="No ads shown" />, detail: "See why ads are missing" }
      : { status: <StatusPill status="unknown" label="Switched on" />, detail: "Serving not confirmed. Check in AdMob" };
  const appEvents = meta.data?.android;
  const metaRow = !meta.data ? null : appEvents?.meta_sdk_in_current_release && appEvents?.activation_event_published
    ? { status: <StatusPill status="unknown" label="Configured" />, detail: "Receiving data not confirmed. Check in Events Manager" }
    : { status: <StatusPill status="not_configured" label="Not set up" />, detail: "Set up app events" };
  const movie = (health.data?.history ?? []).filter((h: any) => h.check_name === "Movie API (reelhome-api)").sort((a: any, b: any) => b.at - a.at)[0];
  const movieRow = !health.data ? null : movie
    ? { status: <StatusPill status={movie.status === "ok" ? "ok" : movie.status === "error" ? "error" : "unknown"} label={movie.status === "ok" ? "Answering" : movie.status === "error" ? "Not answering" : "Unknown"} />, detail: movie.status === "ok" ? "Last checked " + new Date(movie.at * 1000).toLocaleString("en-IN", { dateStyle: "medium", timeStyle: "short" }) : "Open health checks" }
    : { status: <StatusPill status="not_checked" />, detail: "Run a health check" };

  const loadingFirst = cfg.loading && !cfg.data;
  return (
    <div className="space-y-6">
      <header className="flex items-center justify-between gap-3">
        <div className="min-w-0">
          <div className="flex items-center gap-2"><h1 className="text-2xl font-semibold tracking-tight">ReelHome</h1><Badge tone={me.environment === "production" ? "neutral" : "warn"}>{FIXTURES ? "Sample data" : me.environment === "production" ? "Live" : me.environment}</Badge></div>
          <p className="text-xs text-muted">Updated {new Date(refreshedAt).toLocaleTimeString("en-IN", { timeStyle: "short" })}</p>
        </div>
        <Button size="sm" variant="secondary" icon={<RefreshCw className={cx("h-4 w-4", (cfg.loading || analytics.loading) && "motion-safe:animate-spin")} />} onClick={refresh} aria-label="Refresh">Refresh</Button>
      </header>

      {loadingFirst ? <Skeleton className="h-20 rounded-2xl" /> : issue ? (
        <Notice tone="warn" title={issue.text} action={<Link to={issue.action.to} className="focus-ring inline-flex min-h-[44px] items-center rounded-xl bg-coral px-4 text-sm font-medium text-on-accent">{issue.action.label}</Link>} />
      ) : cfg.data && health.data ? <p className="text-sm text-muted">No problems found in the latest checks.</p> : null}

      <section aria-labelledby="usage">
        <div className="mb-3 flex flex-wrap items-center justify-between gap-2">
          <h2 id="usage" className="text-lg font-semibold">Usage</h2>
          <Segmented label="Period" value={range} onChange={setRange} options={RANGES} />
        </div>
        {analytics.error && !analytics.data ? <Notice tone="error" title="Couldn’t load usage" action={<Button size="sm" onClick={analytics.reload}>Try again</Button>}>{analytics.error}</Notice> : (
          <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
            {SUMMARY.map((s, i) => {
              const on = collected.includes(s.event);
              const v = sums.get(s.event) ?? 0;
              return (
                <div key={s.event} className="flex items-center justify-between gap-3 rounded-2xl border border-line bg-surface p-4">
                  <div className="min-w-0">
                    <div className="text-xs text-muted">{s.label}</div>
                    {analytics.loading && !analytics.data ? <Skeleton className="mt-1 h-8 w-16" /> : <div className="num mt-0.5 text-2xl font-semibold">{!cfg.data ? "—" : on ? fmtNum(v) : <span className="text-base font-normal text-muted">Not collected</span>}</div>}
                  </div>
                  {i === 0 && trend && on && <Sparkline points={trend} />}
                </div>
              );
            })}
          </div>
        )}
        <LearnMore label="What do these numbers mean?">Counts of actions from people who agreed to share usage in the app. They are not unique people or installs. Days follow UTC (05:30 IST starts a new day).</LearnMore>
      </section>

      <section aria-labelledby="services">
        <h2 id="services" className="mb-3 text-lg font-semibold">Services</h2>
        <List>
          <ListRow to="/ads" icon={<Coins />} title="AdMob" status={admobRow?.status} detail={admobRow?.detail ?? (admob.error ? "Couldn’t load" : "Loading…")} />
          <ListRow to="/ads?tab=meta" icon={<Megaphone />} title="Meta" status={metaRow?.status} detail={metaRow?.detail ?? (meta.error ? "Couldn’t load" : "Loading…")} />
          <ListRow to="/settings/advanced/health" icon={<Film />} title="Movie catalogue" status={movieRow?.status} detail={movieRow?.detail ?? (health.error ? "Couldn’t load" : "Loading…")} />
        </List>
      </section>
    </div>
  );
}
