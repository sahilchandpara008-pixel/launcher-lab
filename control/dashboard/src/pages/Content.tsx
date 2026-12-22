import { useEffect, useMemo, useState } from "react";
import { ArrowDown, ArrowUp, Film, Image as ImageIcon, Library, Plus, Search, Trash2 } from "lucide-react";
import { api, errorText } from "../lib/api";
import { useApi } from "../lib/hooks";
import { useCan } from "../lib/session";
import { fmtTime, fromUnix, toUnix } from "../lib/format";
import { Badge, Button, Card, Dialog, Empty, ErrorState, Field, Input, LoadingBlock, Notice, PageHeader, Select, SourceNote, StatusPill, Switch, useConfirm, useToast } from "../components/ui";

const IMG = "https://reelhome-api.help-raxmon.workers.dev/t/p/w185";
const KIND_LABEL: Record<string, string> = { featured_movies: "Featured Movies", featured_tv: "Featured TV Shows", collection: "Collections" };

function TmdbPicker({ open, onClose, onPick, type }: { open: boolean; onClose: () => void; onPick: (t: any) => void; type: "movie" | "tv" | "multi" }) {
  const [q, setQ] = useState("");
  const [res, setRes] = useState<any[] | null>(null);
  const [busy, setBusy] = useState(false);
  const [err, setErr] = useState<string | null>(null);
  const search = async () => { if (q.trim().length < 2) return; setBusy(true); try { const r = await api.get(`/tmdb/search?q=${encodeURIComponent(q)}&type=${type}`); setRes(r.results); setErr(null); } catch (e) { setErr(errorText(e)); } finally { setBusy(false); } };
  return (
    <Dialog wide open={open} onClose={onClose} title="Find a title on TMDB">
      <form className="flex gap-2" onSubmit={(e) => { e.preventDefault(); search(); }}><Input autoFocus placeholder="Search movies and series" value={q} onChange={(e) => setQ(e.target.value)} /><Button type="submit" loading={busy} icon={<Search className="h-4 w-4" />}>Search</Button></form>
      {err && <p className="mt-3 text-sm text-red-500">{err}</p>}
      <div className="mt-4 grid grid-cols-3 gap-3 sm:grid-cols-5">
        {res?.map((t) => (
          <button key={`${t.media_type}${t.tmdb_id}`} onClick={() => onPick(t)} className="focus-ring group overflow-hidden rounded-xl border border-line text-left hover:border-coral">
            {t.poster_path ? <img src={`${IMG}${t.poster_path}`} alt="" className="aspect-[2/3] w-full object-cover" loading="lazy" /> : <div className="grid aspect-[2/3] place-items-center bg-raised text-muted"><Film className="h-5 w-5" /></div>}
            <div className="p-2"><div className="truncate text-xs font-medium">{t.title}</div><div className="text-[11px] text-muted">{t.media_type === "tv" ? "Series" : "Movie"} {t.year}</div></div>
          </button>
        ))}
      </div>
      {res && !res.length && <Empty title="No matches" />}
      <SourceNote>Search runs through the existing reelhome-api Worker. Only the TMDB id, title and poster path are stored.</SourceNote>
    </Dialog>
  );
}

function Schedule({ value, onChange, disabled }: { value: { starts_at: number | null; ends_at: number | null }; onChange: (v: { starts_at: number | null; ends_at: number | null }) => void; disabled?: boolean }) {
  return (
    <div className="grid gap-3 sm:grid-cols-2">
      <Field label="Show from (optional)"><Input disabled={disabled} type="datetime-local" value={fromUnix(value.starts_at)} onChange={(e) => onChange({ ...value, starts_at: toUnix(e.target.value) })} /></Field>
      <Field label="Show until (optional)"><Input disabled={disabled} type="datetime-local" value={fromUnix(value.ends_at)} onChange={(e) => onChange({ ...value, ends_at: toUnix(e.target.value) })} /></Field>
    </div>
  );
}

function CollectionCard({ col, items, reload, type }: { col: any; items: any[]; reload: () => void; type: "movie" | "tv" | "multi" }) {
  const can = useCan();
  const toast = useToast();
  const confirm = useConfirm();
  const [pick, setPick] = useState(false);
  const [sched, setSched] = useState({ starts_at: col.starts_at, ends_at: col.ends_at });
  const edit = can("content.edit");
  const patch = async (b: any, msg: string) => { try { await api.patch(`/content/collections/${col.id}`, b); toast.ok(msg); reload(); } catch (e) { toast.error(errorText(e)); } };
  const add = async (t: any) => { setPick(false); try { await api.post(`/content/collections/${col.id}/items`, t); toast.ok(`${t.title} added.`); reload(); } catch (e) { toast.error(errorText(e)); } };
  const move = async (i: number, d: number) => { const ids = items.map((x) => x.id); const j = i + d; if (j < 0 || j >= ids.length) return; [ids[i], ids[j]] = [ids[j], ids[i]]; try { await api.put(`/content/collections/${col.id}/order`, { item_ids: ids }); reload(); } catch (e) { toast.error(errorText(e)); } };
  const remove = async (it: any) => { try { await api.del(`/content/items/${it.id}`); reload(); } catch (e) { toast.error(errorText(e)); } };
  const del = async () => { if (!(await confirm({ title: `Delete “${col.title}”?`, body: "The row and its titles are removed.", danger: true, confirm: "Delete" }))) return; try { await api.del(`/content/collections/${col.id}`); toast.ok("Deleted."); reload(); } catch (e) { toast.error(errorText(e)); } };
  return (
    <Card title={<span className="flex items-center gap-2">{col.title}<StatusPill status={col.status} /></span>} description={`${items.length} titles · /${col.slug} · updated ${fmtTime(col.updated_at)}`}
      actions={edit && <div className="flex items-center gap-2"><span className="text-xs text-muted">Published</span><Switch label="Published" checked={col.status === "published"} onChange={(v) => patch({ status: v ? "published" : "draft" }, v ? "Published." : "Moved to draft.")} /><Button size="sm" variant="ghost" onClick={del} aria-label="Delete"><Trash2 className="h-3.5 w-3.5" /></Button></div>}>
      {items.length ? (
        <div className="flex gap-3 overflow-x-auto pb-2">
          {items.map((it, i) => (
            <div key={it.id} className="w-28 shrink-0">
              <div className="relative overflow-hidden rounded-xl border border-line">
                {it.poster_path ? <img src={`${IMG}${it.poster_path}`} alt="" className="aspect-[2/3] w-full object-cover" loading="lazy" /> : <div className="grid aspect-[2/3] place-items-center bg-raised text-muted"><Film className="h-5 w-5" /></div>}
                {edit && <div className="absolute inset-x-1 bottom-1 flex justify-between gap-1">
                  <button className="rounded-md bg-black/70 p-1 text-white" onClick={() => move(i, -1)} aria-label="Move left"><ArrowUp className="h-3 w-3 -rotate-90" /></button>
                  <button className="rounded-md bg-black/70 p-1 text-white" onClick={() => remove(it)} aria-label="Remove"><Trash2 className="h-3 w-3" /></button>
                  <button className="rounded-md bg-black/70 p-1 text-white" onClick={() => move(i, 1)} aria-label="Move right"><ArrowDown className="h-3 w-3 -rotate-90" /></button>
                </div>}
              </div>
              <div className="mt-1 truncate text-xs">{it.title}</div>
            </div>
          ))}
        </div>
      ) : <Empty title="No titles yet" icon={<Film className="h-5 w-5" />}>Add titles from TMDB search.</Empty>}
      {edit && <div className="mt-4 space-y-4 border-t border-line pt-4">
        <Button size="sm" icon={<Plus className="h-3.5 w-3.5" />} onClick={() => setPick(true)}>Add title</Button>
        <Schedule value={sched} onChange={setSched} />
        <Button size="sm" variant="ghost" onClick={() => patch(sched, "Schedule saved.")}>Save schedule</Button>
      </div>}
      <TmdbPicker open={pick} onClose={() => setPick(false)} onPick={add} type={type} />
    </Card>
  );
}

function useContent() { return useApi("/content"); }

function NewCollection({ kind, reload }: { kind: string; reload: () => void }) {
  const toast = useToast();
  const [open, setOpen] = useState(false);
  const [title, setTitle] = useState("");
  const [desc, setDesc] = useState("");
  const create = async () => { try { await api.post("/content/collections", { kind, title, description: desc }); toast.ok("Created as draft."); setOpen(false); setTitle(""); setDesc(""); reload(); } catch (e) { toast.error(errorText(e)); } };
  return <>
    <Button variant="primary" icon={<Plus className="h-4 w-4" />} onClick={() => setOpen(true)}>New row</Button>
    <Dialog open={open} onClose={() => setOpen(false)} title={`New ${KIND_LABEL[kind]} row`} footer={<><Button variant="ghost" onClick={() => setOpen(false)}>Cancel</Button><Button variant="primary" disabled={!title.trim()} onClick={create}>Create</Button></>}>
      <div className="space-y-4"><Field label="Title"><Input value={title} onChange={(e) => setTitle(e.target.value)} placeholder="e.g. Weekend picks" /></Field><Field label="Description (optional)"><Input value={desc} onChange={(e) => setDesc(e.target.value)} /></Field></div>
    </Dialog>
  </>;
}

function AppNote() { return <Notice title="Not shown in the app yet">ReelHome 2.5.0 does not read this content. It is served at GET /api/v1/android/content for a future build; the contract for Codex is in ANDROID_API_CONTRACT.md.</Notice>; }

export function Featured({ kind }: { kind: "featured_movies" | "featured_tv" }) {
  const can = useCan();
  const { data, error, loading, reload } = useContent();
  const cols = (data?.collections || []).filter((c: any) => c.kind === kind);
  return (
    <>
      <PageHeader eyebrow="Content" title={KIND_LABEL[kind]} description="Hand-picked rows of titles. Stored as TMDB references in D1." actions={can("content.edit") && <NewCollection kind={kind} reload={reload} />} />
      <div className="mb-6"><AppNote /></div>
      {error ? <Card><ErrorState message={error} onRetry={reload} /></Card> : loading && !data ? <Card><LoadingBlock rows={4} /></Card> : cols.length ? (
        <div className="space-y-6">{cols.map((c: any) => <CollectionCard key={c.id} col={c} items={data.items.filter((i: any) => i.collection_id === c.id)} reload={reload} type={kind === "featured_tv" ? "tv" : "movie"} />)}</div>
      ) : <Card><Empty icon={<Film className="h-5 w-5" />} title="No rows yet">Create a row, then add titles from TMDB.</Empty></Card>}
    </>
  );
}

export function Collections() {
  const can = useCan();
  const { data, error, loading, reload } = useContent();
  const cols = (data?.collections || []).filter((c: any) => c.kind === "collection");
  return (
    <>
      <PageHeader eyebrow="Content" title="Collections" description="Themed lists mixing movies and series." actions={can("content.edit") && <NewCollection kind="collection" reload={reload} />} />
      <div className="mb-6"><AppNote /></div>
      {error ? <Card><ErrorState message={error} onRetry={reload} /></Card> : loading && !data ? <Card><LoadingBlock rows={4} /></Card> : cols.length ? (
        <div className="space-y-6">{cols.map((c: any) => <CollectionCard key={c.id} col={c} items={data.items.filter((i: any) => i.collection_id === c.id)} reload={reload} type="multi" />)}</div>
      ) : <Card><Empty icon={<Library className="h-5 w-5" />} title="No collections yet" /></Card>}
    </>
  );
}

const blank = { title: "", subtitle: "", tmdb_id: null, media_type: null, image_path: null, action_url: "", status: "draft", position: 0, starts_at: null, ends_at: null };

export function Banners() {
  const can = useCan();
  const toast = useToast();
  const confirm = useConfirm();
  const { data, error, loading, reload } = useContent();
  const [editing, setEditing] = useState<any>(null);
  const [pick, setPick] = useState(false);
  const save = async () => {
    const b = { ...editing, action_url: editing.action_url || null, subtitle: editing.subtitle || null };
    try { if (editing.id) await api.patch(`/content/banners/${editing.id}`, b); else await api.post("/content/banners", b); toast.ok("Banner saved."); setEditing(null); reload(); } catch (e) { toast.error(errorText(e)); }
  };
  const del = async (b: any) => { if (!(await confirm({ title: `Delete “${b.title}”?`, body: "This cannot be undone.", danger: true, confirm: "Delete" }))) return; try { await api.del(`/content/banners/${b.id}`); reload(); } catch (e) { toast.error(errorText(e)); } };
  return (
    <>
      <PageHeader eyebrow="Content" title="Banners" description="Promotional banners pointing at a title or a link." actions={can("content.edit") && <Button variant="primary" icon={<Plus className="h-4 w-4" />} onClick={() => setEditing({ ...blank })}>New banner</Button>} />
      <div className="mb-6"><AppNote /></div>
      {error ? <Card><ErrorState message={error} onRetry={reload} /></Card> : loading && !data ? <Card><LoadingBlock rows={4} /></Card> : data.banners.length ? (
        <div className="grid gap-4 md:grid-cols-2">
          {data.banners.map((b: any) => (
            <Card key={b.id} padded={false}>
              <div className="relative aspect-[16/7] overflow-hidden rounded-t-2xl bg-raised">
                {b.image_path ? <img src={`https://reelhome-api.help-raxmon.workers.dev/t/p/w780${b.image_path}`} alt="" className="h-full w-full object-cover" /> : <div className="grid h-full place-items-center text-muted"><ImageIcon className="h-6 w-6" /></div>}
                <div className="absolute inset-0 bg-gradient-to-t from-black/80 to-transparent" /><div className="absolute bottom-3 left-4 right-4 text-white"><div className="font-semibold">{b.title}</div>{b.subtitle && <div className="text-xs opacity-80">{b.subtitle}</div>}</div>
              </div>
              <div className="flex items-center justify-between gap-2 p-4"><div className="flex items-center gap-2"><StatusPill status={b.status} />{(b.starts_at || b.ends_at) && <Badge>scheduled</Badge>}</div>
                {can("content.edit") && <div className="flex gap-1"><Button size="sm" onClick={() => setEditing({ ...b, action_url: b.action_url || "" })}>Edit</Button><Button size="sm" variant="ghost" onClick={() => del(b)} aria-label="Delete"><Trash2 className="h-3.5 w-3.5" /></Button></div>}</div>
            </Card>
          ))}
        </div>
      ) : <Card><Empty icon={<ImageIcon className="h-5 w-5" />} title="No banners yet" /></Card>}
      <Dialog wide open={!!editing} onClose={() => setEditing(null)} title={editing?.id ? "Edit banner" : "New banner"} footer={<><Button variant="ghost" onClick={() => setEditing(null)}>Cancel</Button><Button variant="primary" disabled={!editing?.title?.trim()} onClick={save}>Save</Button></>}>
        {editing && <div className="space-y-4">
          <div className="grid gap-4 sm:grid-cols-2"><Field label="Title"><Input value={editing.title} onChange={(e) => setEditing({ ...editing, title: e.target.value })} /></Field><Field label="Subtitle"><Input value={editing.subtitle || ""} onChange={(e) => setEditing({ ...editing, subtitle: e.target.value })} /></Field></div>
          <Field label="Linked title"><div className="flex items-center gap-2"><Input readOnly value={editing.tmdb_id ? `${editing.media_type}:${editing.tmdb_id} ${editing._title || ""}` : "None"} /><Button onClick={() => setPick(true)}>Pick from TMDB</Button>{editing.tmdb_id && <Button variant="ghost" onClick={() => setEditing({ ...editing, tmdb_id: null, media_type: null, image_path: null })}>Clear</Button>}</div></Field>
          <Field label="Link (optional)" hint="https:// or reelhome:// only"><Input value={editing.action_url} onChange={(e) => setEditing({ ...editing, action_url: e.target.value })} /></Field>
          <div className="grid gap-4 sm:grid-cols-2"><Field label="Status"><Select className="w-full" value={editing.status} onChange={(s) => setEditing({ ...editing, status: s })} options={[{ value: "draft", label: "Draft" }, { value: "published", label: "Published" }]} /></Field><Field label="Order"><Input type="number" value={editing.position} onChange={(e) => setEditing({ ...editing, position: Number(e.target.value) })} /></Field></div>
          <Schedule value={editing} onChange={(s) => setEditing({ ...editing, ...s })} />
        </div>}
      </Dialog>
      <TmdbPicker open={pick} onClose={() => setPick(false)} type="multi" onPick={(t) => { setPick(false); setEditing({ ...editing, tmdb_id: t.tmdb_id, media_type: t.media_type, image_path: t.backdrop_path || null, _title: t.title, title: editing.title || t.title }); }} />
    </>
  );
}
