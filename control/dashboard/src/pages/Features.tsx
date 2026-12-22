import { Link } from "react-router-dom";
import { useApi } from "../lib/hooks";
import { Card, ErrorState, KV, LoadingBlock, Notice, PageHeader, StatusPill } from "../components/ui";
import { AdsEditor } from "../components/ConfigEditor";

export default function Features() {
  const { data, error, loading, reload } = useApi("/config");
  const working = data ? data.draft || data.published : null;
  return (
    <>
      <PageHeader eyebrow="Application" title="Feature Management" description="Features that version 17 can switch remotely. Only these are supported by the current app; other features need a new Android build." />
      {error ? <Card><ErrorState message={error} onRetry={reload} /></Card> : loading && !data ? <Card><LoadingBlock rows={6} /></Card> : data && (
        <div className="space-y-6">
          <AdsEditor cfg={data} reload={reload} fields="switches" />
          <Card title="Usage counting" description="Controlled per event in Event Manager">
            <KV items={[
              ["ReelHome analytics", <StatusPill key="a" status={working.analytics_events.length ? "ok" : "disabled"} label={working.analytics_events.length ? `${working.analytics_events.length} events` : "Off"} />],
              ["Consent question in app", working.analytics_events.length ? "Shown once to each user" : "Not shown while no events are enabled"],
              ["Meta app events", <StatusPill key="m" status="not_present" label="Needs SDK build" />],
              ["Launcher (home app)", "Optional, chosen only through Android's own settings. Not remotely controllable."],
            ]} />
            <div className="mt-4"><Notice>Open <Link to="/marketing/events" className="text-coral underline">Event Manager</Link> to change events.</Notice></div>
          </Card>
        </div>
      )}
    </>
  );
}
