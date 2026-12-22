import { useMemo, useState } from "react";
import { Link } from "react-router-dom";
import { ListChecks, Search, UploadCloud, Undo2 } from "lucide-react";
import { api, errorText } from "../lib/api";
import { useApi } from "../lib/hooks";
import { useCan } from "../lib/session";
import { fmtNum } from "../lib/format";
import { Badge, Button, Card, Empty, ErrorState, Input, LoadingBlock, Notice, PageHeader, Select, SourceNote, Switch, Table, Td, useConfirm, useToast } from "../components/ui";
import { RangePicker, rangeQuery, type Range } from "../components/RangePicker";

export default function EventManager() {
  const can = useCan();
  const toast = useToast();
  const confirm = useConfirm();
  const [r, setR] = useState<Range>({ range: "30d" });
  const [q, setQ] = useState("");
  const [cat, setCat] = useState("");
  const [busy, setBusy] = useState(false);
  const ev = useApi(`/events?${rangeQuery(r)}`);
  const cfg = useApi("/config");
  const canEdit = can("events.edit") || can("marketing.edit");
  const working = cfg.data ? (cfg.data.draft || cfg.data.published) : null;
  const cats = useMemo(() => [...new Set((ev.data?.events || []).map((e: any) => e.category))] as string[], [ev.data]);
  const list = (ev.data?.events || []).filter((e: any) => (!q || e.event.includes(q) || e.friendly_name.toLowerCase().includes(q.toLowerCase())) && (!cat || e.category === cat));

  const saveLists = async (analytics: string[], meta: string[], message: string) => {
    if (!working) return;
    setBusy(true);
    try {
      const order = (ev.data.events as any[]).map((e) => e.event);
      const sort = (a: string[]) => order.filter((e) => a.includes(e));
      await api.put("/config/draft", { config: { ...working, analytics_events: sort(analytics), meta_events: sort(meta) } });
      toast.ok(message); await Promise.all([cfg.reload(), ev.reload()]);
    } catch (e) { toast.error(errorText(e)); } finally { setBusy(false); }
  };
  const toggle = (event: string, kind: "analytics" | "meta", on: boolean) => {
    const a = new Set<string>(working.analytics_events), m = new Set<string>(working.meta_events);
    (kind === "analytics" ? a : m)[on ? "add" : "delete"](event);
    saveLists([...a], [...m], `Draft updated: ${event} ${on ? "on" : "off"} for ${kind === "analytics" ? "ReelHome analytics" : "Meta"}.`);
  };
  const bulk = async (kind: "analytics" | "meta", on: boolean) => {
    const names = list.map((e: any) => e.event);
    if (!(await confirm({ title: `${on ? "Enable" : "Disable"} ${names.length} events for ${kind === "analytics" ? "ReelHome analytics" : "Meta"}?`, body: <>This changes the draft only. Nothing reaches phones until the draft is published.{kind === "meta" && on && <> Meta marks have no effect in version 17, which has no Meta SDK.</>}</>, confirm: on ? "Enable" : "Disable", danger: !on }))) return;
    const a = new Set<string>(working.analytics_events), m = new Set<string>(working.meta_events);
    for (const n of names) (kind === "analytics" ? a : m)[on ? "add" : "delete"](n);
    saveLists([...a], [...m], `Draft updated for ${names.length} events.`);
  };
  const publish = async () => {
    const diff = cfg.data.diff as any[];
    const turningOn = cfg.data.published.analytics_events.length === 0 && working.analytics_events.length > 0;
    if (!(await confirm({ title: "Publish to the Android app?", body: <>
      <ul className="list-disc space-y-1 pl-5">{diff.map((d, i) => <li key={i}><code>{d.path}</code>: {d.from === null ? `+ ${d.to}` : d.to === null ? `− ${d.from}` : `${JSON.stringify(d.from)} → ${JSON.stringify(d.to)}`}</li>)}</ul>
      {turningOn && <p className="mt-3 text-amber-600 dark:text-amber-300">Turning on the first event makes version 17 show the "share usage counts?" question to users once. People who say no send nothing.</p>}
      <p className="mt-2">Phones pick this up when the app next comes to the foreground (at most once a minute).</p></>, confirm: "Publish" }))) return;
    try { const res = await api.post("/config/publish", { expected_revision: cfg.data.published_revision, note: "Event settings" }); toast.ok(`Published revision ${res.revision}.`); cfg.reload(); ev.reload(); } catch (e) { toast.error(errorText(e)); }
  };
  const discard = async () => {
    if (!(await confirm({ title: "Discard the draft?", body: "All unpublished changes (events and ad settings) are thrown away.", confirm: "Discard", danger: true }))) return;
    try { await api.del("/config/draft"); toast.ok("Draft discarded."); cfg.reload(); ev.reload(); } catch (e) { toast.error(errorText(e)); }
  };

  return (
    <>
      <PageHeader eyebrow="Marketing" title="Event Manager" description="Choose which of the app's 26 events ReelHome counts, and which are marked for Meta. Changes go to a draft first. The user's consent in the app always wins over these settings."
        actions={<RangePicker value={r} onChange={setR} />} />
      <div className="mb-6 space-y-3">
        <Notice tone="warn" title="Meta column has no effect in version 17">The current release has no active Meta SDK. An event name starting with fb_ does not mean it reached Meta. The Meta switches are stored for a future SDK build.</Notice>
        {cfg.data?.draft && (
          <div className="flex flex-col gap-3 rounded-xl border border-coral/40 bg-coral/5 p-4 sm:flex-row sm:items-center">
            <div className="flex-1 text-sm"><b>Unpublished draft</b> · {cfg.data.diff.length} change(s) from revision {cfg.data.published_revision}</div>
            <div className="flex gap-2">
              <Button size="sm" variant="ghost" icon={<Undo2 className="h-3.5 w-3.5" />} onClick={discard}>Discard</Button>
              {can("config.publish") ? <Button size="sm" variant="primary" icon={<UploadCloud className="h-3.5 w-3.5" />} onClick={publish}>Review and publish</Button> : <Badge>Ask an administrator to publish</Badge>}
            </div>
          </div>
        )}
      </div>
      <Card padded={false} title="Events" description={working ? `${working.analytics_events.length} counted · ${working.meta_events.length} marked for Meta (${cfg.data?.draft ? "draft" : "published"})` : undefined}
        actions={canEdit && working && <div className="hidden gap-1 md:flex">
          <Button size="sm" variant="ghost" disabled={busy} onClick={() => bulk("analytics", true)}>All on</Button>
          <Button size="sm" variant="ghost" disabled={busy} onClick={() => bulk("analytics", false)}>All off</Button>
          <Button size="sm" variant="ghost" disabled={busy} onClick={() => bulk("meta", false)}>Clear Meta</Button>
        </div>}>
        <div className="flex flex-wrap gap-2 border-b border-line px-5 py-3">
          <div className="relative min-w-[200px] flex-1"><Search className="pointer-events-none absolute left-3 top-3 h-4 w-4 text-muted" /><Input className="pl-9" placeholder="Search events" value={q} onChange={(e) => setQ(e.target.value)} /></div>
          <Select value={cat} onChange={setCat} options={[{ value: "", label: "All categories" }, ...cats.map((c) => ({ value: c, label: c }))]} />
        </div>
        {ev.error ? <ErrorState message={ev.error} onRetry={ev.reload} /> : !ev.data || !working ? <div className="p-5"><LoadingBlock rows={8} /></div> : (
          <Table head={["Event", "Category", "Count", "Last received", "ReelHome analytics", "Meta"]} empty={!list.length && <Empty icon={<ListChecks className="h-5 w-5" />} title="No events match" />}>
            {list.map((e: any) => {
              const a = working.analytics_events.includes(e.event), m = working.meta_events.includes(e.event);
              return (
                <tr key={e.event} className="hover:bg-raised/40">
                  <Td><div className="flex items-center gap-2"><code className="text-xs font-semibold">{e.event}</code>{e.meta_standard ? <Badge>Meta standard name</Badge> : null}</div><div className="mt-0.5 text-xs text-muted">{e.friendly_name} — {e.description}</div></Td>
                  <Td className="text-xs capitalize text-muted">{e.category}</Td>
                  <Td className="num">{fmtNum(e.count)}</Td>
                  <Td className="text-xs text-muted">{e.last_received_day || "never"}</Td>
                  <Td><div className="flex items-center gap-2"><Switch label={`${e.event} analytics`} checked={a} disabled={!canEdit || busy} onChange={(v) => toggle(e.event, "analytics", v)} />{a !== e.analytics_published && <Badge tone="warn">draft</Badge>}</div></Td>
                  <Td><div className="flex items-center gap-2"><Switch label={`${e.event} Meta`} checked={m} disabled={!canEdit || busy} onChange={(v) => toggle(e.event, "meta", v)} />{m !== e.meta_published && <Badge tone="warn">draft</Badge>}</div></Td>
                </tr>
              );
            })}
          </Table>
        )}
        <div className="px-5 pb-4"><SourceNote>Counts from D1 event_daily_metrics for {ev.data?.range.label}. Sent by version 17 only for opted-in users. See also <Link className="underline" to="/app/config">Remote Configuration</Link>.</SourceNote></div>
      </Card>
    </>
  );
}
