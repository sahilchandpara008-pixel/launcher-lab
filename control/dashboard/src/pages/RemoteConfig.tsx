import { useState } from "react";
import { History, Eye, RotateCcw } from "lucide-react";
import { api, errorText } from "../lib/api";
import { useApi } from "../lib/hooks";
import { useCan } from "../lib/session";
import { fmtTime } from "../lib/format";
import { Badge, Button, Card, Dialog, ErrorState, LoadingBlock, Mono, PageHeader, SourceNote, Table, Td, Tabs, useConfirm, useToast } from "../components/ui";

export default function RemoteConfig() {
  const { data, error, loading, reload } = useApi("/config");
  const [tab, setTab] = useState("preview");
  return (
    <>
      <PageHeader title="Raw configuration" description="The exact file the Android app reads, its history, and rollback. Change ads in Ads and actions in Activity." />
      {error ? <Card><ErrorState message={error} onRetry={reload} /></Card> : loading && !data ? <Card><LoadingBlock rows={6} /></Card> : data && (
        <>
          <Tabs value={tab} onChange={setTab} tabs={[{ id: "preview", label: "Current file" }, { id: "history", label: `History (${data.revisions.length})` }]} />
          {tab === "preview" && <Preview data={data} reload={reload} />}
          {tab === "history" && <Revisions data={data} reload={reload} />}
        </>
      )}
    </>
  );
}

function Preview({ data, reload }: { data: any; reload: () => void }) {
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
          <DraftActions reload={reload} by={data.draft_updated_by} revision={data.published_revision} />
        </> : <p className="text-sm text-muted">No unpublished changes.</p>}
      </Card>
    </div>
  );
}

function DraftActions({ reload, by, revision }: { reload: () => void; by: string | null; revision: number }) {
  const can = useCan();
  const toast = useToast();
  const confirm = useConfirm();
  if (!can("config.edit") && !can("events.edit") && !can("marketing.edit")) return null;
  const discard = async () => {
    if (!(await confirm({ title: "Discard these unpublished changes?", body: `Saved by ${by || "an admin"}. Phones never saw them.`, confirm: "Discard", danger: true }))) return;
    try { await api.del("/config/draft"); toast.ok("Discarded."); reload(); } catch (e) { toast.error(errorText(e)); }
  };
  const publish = async () => {
    if (!(await confirm({ title: "Publish these changes?", body: "Phones pick them up the next time the app opens.", confirm: "Publish" }))) return;
    try { const r = await api.post("/config/publish", { expected_revision: revision }); toast.ok(`Published revision ${r.revision}.`); reload(); } catch (e) { toast.error(errorText(e)); }
  };
  return <div className="mt-4 flex flex-wrap gap-2"><Button variant="danger" onClick={discard}>Discard</Button>{can("config.publish") && <Button variant="primary" onClick={publish}>Publish</Button>}</div>;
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
