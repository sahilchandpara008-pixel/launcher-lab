import { useCallback, useState } from "react";
import { Activity, Pause, Play } from "lucide-react";
import { api, errorText } from "../lib/api";
import { useVisiblePoll } from "../lib/hooks";
import { fmtAgo } from "../lib/format";
import { Button, Card, Empty, ErrorState, PageHeader, Select, SourceNote, Table, Td, Stat } from "../components/ui";
import { ANDROID_EVENTS } from "../lib/events";
import { useEffect } from "react";

export default function Live() {
  const [rows, setRows] = useState<any[]>([]);
  const [last5, setLast5] = useState<number | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [event, setEvent] = useState("");
  const [paused, setPaused] = useState(false);
  const [updated, setUpdated] = useState<number | null>(null);
  const load = useCallback(async () => {
    try {
      const d = await api.get(`/live?since=0${event ? `&event=${event}` : ""}`);
      setRows(d.rows); setLast5(d.last_5_minutes); setUpdated(d.server_time); setError(null);
    } catch (e) { setError(errorText(e)); }
  }, [event]);
  useEffect(() => { load(); }, [load]);
  useVisiblePoll(load, 15, !paused);
  return (
    <>
      <PageHeader eyebrow="Overview" title="Live Activity" description="The latest accepted events, refreshed every 15 seconds while this tab is visible. Event ids and network addresses are never shown or stored."
        actions={<>
          <Select value={event} onChange={setEvent} options={[{ value: "", label: "All events" }, ...ANDROID_EVENTS.map((e) => ({ value: e, label: e }))]} />
          <Button icon={paused ? <Play className="h-4 w-4" /> : <Pause className="h-4 w-4" />} onClick={() => setPaused((p) => !p)}>{paused ? "Resume" : "Pause"}</Button>
        </>} />
      <div className="mb-6 grid gap-4 sm:grid-cols-3">
        <Stat tone="accent" label="Last 5 minutes" value={last5 ?? "—"} hint="Accepted events" />
        <Stat label="Shown" value={rows.length} hint="Most recent, up to 100 (48 h window)" />
        <Stat label="Updated" value={updated ? fmtAgo(updated) : "—"} hint={paused ? "Paused" : "Auto-refresh on"} />
      </div>
      <Card padded={false} title="Recent events">
        {error ? <ErrorState message={error} onRetry={load} /> : (
          <Table head={["Event", "App version", "Happened", "Received"]} empty={!rows.length && <Empty icon={<Activity className="h-5 w-5" />} title="No recent events">Events show up here within seconds of an opted-in user triggering an enabled event.</Empty>}>
            {rows.map((r, i) => (
              <tr key={i} className="hover:bg-raised/40"><Td><code className="text-xs">{r.event}</code></Td><Td className="num">{r.version_code}</Td><Td className="text-muted">{fmtAgo(r.event_time)}</Td><Td className="text-muted">{fmtAgo(r.received_at)}</Td></tr>
            ))}
          </Table>
        )}
        <div className="px-5 pb-4"><SourceNote>D1 event_ingestion (kept for the retention window in General Settings)</SourceNote></div>
      </Card>
    </>
  );
}
