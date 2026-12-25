import { useState } from "react";
import { Link } from "react-router-dom";
import { Activity, Ban, ListChecks, MousePointerClick, SlidersHorizontal } from "lucide-react";
import { useApi } from "../lib/hooks";
import { fmtAgo, fmtNum, fmtTime } from "../lib/format";
import { Card, Empty, ErrorState, LoadingBlock, Notice, PageHeader, SourceNote, Stat, StatusPill, Skeleton, Badge } from "../components/ui";
import { RangePicker, rangeQuery, type Range } from "../components/RangePicker";
import { TrendChart, HBar, fillDays } from "../components/Charts";

export default function Dashboard() {
  const [r, setR] = useState<Range>({ range: "7d" });
  const { data, error, loading, reload } = useApi(`/overview?${rangeQuery(r)}`);
  return (
    <>
      <PageHeader eyebrow="Overview" title="Dashboard" description="Live numbers from ReelHome's own consented event counter, plus the state of your app configuration and integrations. Nothing here is estimated." actions={<RangePicker value={r} onChange={setR} />} />
      {error && <Card><ErrorState message={error} onRetry={reload} /></Card>}
      {!error && (
        <div className="space-y-6">
          {data && data.analytics_enabled_events === 0 && (
            <Notice tone="warn" title="Event collection is switched off">
              No events are enabled in the published Android configuration, so the app does not ask users to share usage counts and nothing is collected. Turn on the events you need in <Link className="text-coral underline" to="/marketing/events">Event Manager</Link>, then publish.
            </Notice>
          )}
          <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
            {loading && !data ? Array.from({ length: 4 }).map((_, i) => <Skeleton key={i} className="h-[108px] rounded-2xl" />) : data && <>
              <Stat tone="accent" label="Events received" icon={<Activity className="h-4 w-4" />} value={fmtNum(data.events_total)} hint={data.range.label} />
              <Stat label="App activations (opens)" icon={<MousePointerClick className="h-4 w-4" />} value={data.analytics_enabled_events && data.events_total !== null ? fmtNum(data.activations) : "—"} hint="fb_mobile_activate_app from opted-in users. An open, not an install." />
              <Stat label="Events enabled" icon={<ListChecks className="h-4 w-4" />} value={`${data.analytics_enabled_events} / 26`} hint={`${data.meta_enabled_events} marked for Meta (requires consent)`} />
              <Stat label="Ads" icon={data.ads.enabled ? <SlidersHorizontal className="h-4 w-4" /> : <Ban className="h-4 w-4 text-red-500" />} value={data.ads.enabled ? "On" : "Off"} hint={`Config revision ${data.config.revision}${data.config.has_draft ? " · draft waiting" : ""}`} />
            </>}
          </div>

          <div className="grid gap-6 lg:grid-cols-3">
            <Card className="lg:col-span-2" title="Events per day" description="Accepted, de-duplicated events (UTC days)">
              {loading && !data ? <Skeleton className="h-60" /> : data && (data.events_total === 0
                ? <Empty title="No events in this period" icon={<Activity className="h-5 w-5" />}>{data.analytics_enabled_events === 0 ? "Collection is off." : "Events appear once opted-in users of version 18 use the enabled features."}</Empty>
                : <TrendChart data={fillDays(data.events_by_day, data.range.from, data.range.to)} />)}
              {data && <SourceNote>{data.source}</SourceNote>}
            </Card>
            <Card title="Top events">
              {loading && !data ? <LoadingBlock rows={5} /> : data && (data.top_events.length ? <HBar data={data.top_events.map((x: any) => ({ name: x.event, n: x.n }))} /> : <Empty title="Nothing yet" />)}
            </Card>
          </div>

          <div className="grid gap-6 lg:grid-cols-3">
            <Card title="Android configuration" actions={<Link to="/app/config" className="text-xs text-coral hover:underline">Open</Link>}>
              {data ? (
                <div className="space-y-2 text-sm">
                  <Row k="Published revision" v={<span className="num">{data.config.revision}</span>} />
                  <Row k="Published" v={fmtTime(data.config.published_at)} />
                  <Row k="By" v={<span className="truncate">{data.config.published_by}</span>} />
                  <Row k="Discovery feed" v={data.ads.enabled && data.ads.native ? `Every ${data.ads.native_every_rows} rows` : "Off"} />
                  <Row k="Title details" v={data.ads.enabled && data.ads.native_details ? "Below overview" : "Off"} />
                  <Row k="Search results" v={data.ads.enabled && data.ads.native_search ? `After ${data.ads.search_after_rows * 3} titles` : "Off"} />
                  <Row k="Rewarded" v={data.ads.enabled && data.ads.rewarded ? `${data.ads.rewarded_ad_free_minutes} min ad-free` : "Off"} />
                  <Row k="Interstitial" v={data.ads.enabled && data.ads.interstitial && data.ads.max_interstitials_per_session > 0 ? `Every ${data.ads.interstitial_every_details} details, ≥${data.ads.interstitial_min_interval_seconds}s apart` : "Off"} />
                  <Row k="Max interstitials" v={`${data.ads.max_interstitials_per_session} per session`} />
                  {data.config.has_draft && <Badge tone="warn">Unpublished draft</Badge>}
                </div>
              ) : <LoadingBlock />}
            </Card>
            <Card title="Integrations" actions={<Link to="/system/health" className="text-xs text-coral hover:underline">Health</Link>}>
              {data ? (
                <div className="space-y-3 text-sm">
                  {["meta", "admob"].map((k) => {
                    const h = data.health.find((x: any) => x.integration === k);
                    return <Row key={k} k={k === "meta" ? "Meta" : "AdMob reporting"} v={<span className="flex items-center gap-2"><StatusPill status={h?.status || "not_configured"} />{h && <span className="text-xs text-muted">{fmtAgo(h.checked_at)}</span>}</span>} />;
                  })}
                  <Row k="Meta SDK in app" v={<StatusPill status="ok" label="Included in v18" />} />
                  <Row k="Website Pixel" v={<StatusPill status="ok" label="Opt-in" />} />
                </div>
              ) : <LoadingBlock />}
            </Card>
            <Card title="App">
              {data ? (
                <div className="space-y-2 text-sm">
                  <Row k="Name" v={data.app?.app_name} />
                  <Row k="Package" v={<code className="text-xs">{data.app?.package}</code>} />
                  <Row k="Version" v={`${data.app?.current_version_name} (${data.app?.current_version_code})`} />
                  <Row k="Play Store" v={<StatusPill status={data.app?.store_status === "production" ? "ok" : "pending"} label={String(data.app?.store_status || "").replace(/_/g, " ")} />} />
                </div>
              ) : <LoadingBlock />}
            </Card>
          </div>
        </div>
      )}
    </>
  );
}

const Row = ({ k, v }: { k: string; v: React.ReactNode }) => <div className="flex items-center justify-between gap-4"><span className="text-muted">{k}</span><span className="min-w-0 text-right">{v}</span></div>;
