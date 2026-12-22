import { useState } from "react";
import { History, Eye, RotateCcw } from "lucide-react";
import { api, errorText } from "../lib/api";
import { useApi } from "../lib/hooks";
import { useCan } from "../lib/session";
import { fmtTime } from "../lib/format";
import { Badge, Button, Card, Dialog, ErrorState, LoadingBlock, Mono, PageHeader, SourceNote, Table, Td, Tabs, useConfirm, useToast } from "../components/ui";
import { AdsEditor } from "../components/ConfigEditor";

export default function RemoteConfig() {
  const { data, error, loading, reload } = useApi("/config");
  const [tab, setTab] = useState("edit");
  return (
    <>
      <PageHeader eyebrow="Application" title="Remote Configuration" description="Everything the Android app reads from GET /api/v1/android/config. Edit a draft, preview it, publish it, and roll back to any earlier revision." />
      {error ? <Card><ErrorState message={error} onRetry={reload} /></Card> : loading && !data ? <Card><LoadingBlock rows={6} /></Card> : data && (
        <>
          <Tabs value={tab} onChange={setTab} tabs={[{ id: "edit", label: "Edit" }, { id: "preview", label: "Preview JSON" }, { id: "history", label: `Revisions (${data.revisions.length})` }]} />
          {tab === "edit" && <AdsEditor cfg={data} reload={reload} />}
          {tab === "preview" && <Preview data={data} />}
          {tab === "history" && <Revisions data={data} reload={reload} />}
        </>
      )}
    </>
  );
}

function Preview({ data }: { data: any }) {
  const pub = JSON.stringify(data.published);
  return (
    <div className="grid gap-6 lg:grid-cols-2">
      <Card title={`Published · revision ${data.published_revision}`} description={`${fmtTime(data.published_at)} by ${data.published_by} · ${new TextEncoder().encode(pub).length} bytes of 16384`}>
        <pre className="max-h-[480px] overflow-auto rounded-xl bg-bg p-4 font-mono text-xs leading-relaxed">{JSON.stringify(data.published, null, 2)}</pre>
        <div className="mt-3"><Mono copy>{data.public_url}</Mono></div>
        <SourceNote>{data.cache_note}</SourceNote>
      </Card>
      <Card title="Draft" description={data.draft ? `Saved ${fmtTime(data.draft_updated_at)} by ${data.draft_updated_by}` : "No draft"}>
        {data.draft ? <>
          <pre className="max-h-[320px] overflow-auto rounded-xl bg-bg p-4 font-mono text-xs leading-relaxed">{JSON.stringify(data.draft, null, 2)}</pre>
          <div className="mt-4 space-y-1 text-sm">{data.diff.map((d: any, i: number) => <div key={i} className="font-mono text-xs"><span className="text-muted">{d.path}</span> {d.from === null ? <span className="text-emerald-500">+ {String(d.to)}</span> : d.to === null ? <span className="text-red-500">− {String(d.from)}</span> : <><span className="text-red-500 line-through">{JSON.stringify(d.from)}</span> → <span className="text-emerald-500">{JSON.stringify(d.to)}</span></>}</div>)}</div>
        </> : <p className="text-sm text-muted">Change something on the Edit tab, Event Manager or Feature Management to create a draft.</p>}
      </Card>
    </div>
  );
}

function Revisions({ data, reload }: { data: any; reload: () => void }) {
  const can = useCan();
  const toast = useToast();
  const confirm = useConfirm();
  const [view, setView] = useState<any>(null);
  const open = async (rev: number) => { try { setView(await api.get(`/config/revisions/${rev}`)); } catch (e) { toast.error(errorText(e)); } };
  const rollback = async (rev: number) => {
    const r = view?.revision === rev ? view : await api.get(`/config/revisions/${rev}`);
    if (!(await confirm({ title: `Roll back to revision ${rev}?`, body: <>Publishes revision {rev} again as a new revision. Changes compared with what is live now:<ul className="mt-2 list-disc pl-5">{r.diff_to_published.length ? r.diff_to_published.map((d: any, i: number) => <li key={i}><code>{d.path}</code>: live {JSON.stringify(d.to)} → {JSON.stringify(d.from)}</li>) : <li>None</li>}</ul>{data.draft && <p className="mt-2">The current draft will be cleared.</p>}</>, confirm: "Roll back" }))) return;
    try { const res = await api.post("/config/rollback", { revision: rev }); toast.ok(`Published revision ${res.revision}.`); setView(null); reload(); } catch (e) { toast.error(errorText(e)); }
  };
  return (
    <Card padded={false} title="Revision history" description="Every publish and rollback is kept.">
      <Table head={["Revision", "Action", "When", "By", "Note", ""]}>
        {data.revisions.map((r: any) => (
          <tr key={r.revision} className="hover:bg-raised/40">
            <Td><span className="num font-medium">{r.revision}</span> {r.revision === data.published_revision && <Badge tone="accent">live</Badge>}</Td>
            <Td className="capitalize text-muted">{r.action}{r.based_on ? ` (from ${r.based_on})` : ""}</Td><Td className="text-muted">{fmtTime(r.created_at)}</Td><Td className="text-muted">{r.created_by}</Td><Td className="max-w-xs truncate text-muted">{r.note || "—"}</Td>
            <Td><div className="flex justify-end gap-1"><Button size="sm" variant="ghost" icon={<Eye className="h-3.5 w-3.5" />} onClick={() => open(r.revision)}>View</Button>{can("config.publish") && r.revision !== data.published_revision && <Button size="sm" icon={<RotateCcw className="h-3.5 w-3.5" />} onClick={() => rollback(r.revision)}>Roll back</Button>}</div></Td>
          </tr>
        ))}
      </Table>
      <div className="px-5 pb-4"><SourceNote><History className="inline h-3 w-3" /> D1 configuration_revisions</SourceNote></div>
      <Dialog wide open={!!view} onClose={() => setView(null)} title={`Revision ${view?.revision}`}>
        {view && <pre className="max-h-[420px] overflow-auto rounded-xl bg-bg p-4 font-mono text-xs">{JSON.stringify(view.json, null, 2)}</pre>}
      </Dialog>
    </Card>
  );
}
