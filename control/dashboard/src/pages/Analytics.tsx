import { useMemo, useState } from "react";
import { BarChart3 } from "lucide-react";
import { useApi } from "../lib/hooks";
import { fmtNum } from "../lib/format";
import { Card, CsvButton, Empty, ErrorState, LoadingBlock, Notice, PageHeader, Select, SourceNote, Table, Td } from "../components/ui";
import { RangePicker, rangeQuery, type Range } from "../components/RangePicker";
import { TrendChart, fillDays } from "../components/Charts";
import { ANDROID_EVENTS } from "../lib/events";

export default function Analytics() {
  const [r, setR] = useState<Range>({ range: "30d" });
  const [event, setEvent] = useState("");
  const q = `${rangeQuery(r)}${event ? `&event=${event}` : ""}`;
  const { data, error, loading, reload } = useApi(`/analytics?${q}`);
  const byDay = useMemo(() => {
    if (!data) return [];
    const m = new Map<string, number>();
    for (const x of data.rows) m.set(x.day, (m.get(x.day) || 0) + x.count);
    return fillDays([...m].map(([day, n]) => ({ day, n })), data.range.from, data.range.to);
  }, [data]);
  const byEvent = useMemo(() => {
    if (!data) return [];
    const m = new Map<string, { n: number; versions: Set<number> }>();
    for (const x of data.rows) { const e = m.get(x.event) || { n: 0, versions: new Set() }; e.n += x.count; e.versions.add(x.version_code); m.set(x.event, e); }
    return [...m].map(([event, v]) => ({ event, n: v.n, versions: [...v.versions].sort().join(", ") })).sort((a, b) => b.n - a.n);
  }, [data]);
  const total = byEvent.reduce((s, x) => s + x.n, 0);
  return (
    <>
      <PageHeader eyebrow="Overview" title="Analytics" description="Daily counts of each first-party event. These are event counts, not people: ReelHome has no user id, so unique users, retention and session length are not calculated."
        actions={<><Select value={event} onChange={setEvent} options={[{ value: "", label: "All events" }, ...ANDROID_EVENTS.map((e) => ({ value: e, label: e }))]} /><RangePicker value={r} onChange={setR} /><CsvButton href={`/api/admin/analytics?${q}&format=csv`} /></>} />
      {error ? <Card><ErrorState message={error} onRetry={reload} /></Card> : (
        <div className="space-y-6">
          <Notice>Only users who said yes to sharing usage counts are included, and only for events enabled in the published configuration. Counts are lower than real usage by design.</Notice>
          <Card title={event || "All events"} description={data ? `${fmtNum(total)} events · ${data.range.label}` : undefined}>
            {loading && !data ? <LoadingBlock rows={5} /> : total === 0 ? <Empty icon={<BarChart3 className="h-5 w-5" />} title="No events in this period" /> : <TrendChart data={byDay} height={280} />}
            {data && <SourceNote>{data.source}</SourceNote>}
          </Card>
          <Card padded={false} title="By event">
            <Table head={["Event", "Count", "Share", "App versions"]} empty={!loading && !byEvent.length && <Empty title="No events" />}>
              {byEvent.map((x) => (
                <tr key={x.event} className="hover:bg-raised/40"><Td><code className="text-xs">{x.event}</code></Td><Td className="num">{fmtNum(x.n)}</Td>
                  <Td><div className="flex items-center gap-2"><div className="h-1.5 w-24 overflow-hidden rounded-full bg-raised"><div className="grad h-full" style={{ width: `${(x.n / total) * 100}%` }} /></div><span className="num text-xs text-muted">{((x.n / total) * 100).toFixed(1)}%</span></div></Td>
                  <Td className="text-muted">{x.versions}</Td></tr>
              ))}
            </Table>
          </Card>
        </div>
      )}
    </>
  );
}
