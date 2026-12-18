import { Shell } from "@/components/Shell";
import { requireAdmin } from "@/lib/admin";
import { createCollection, deleteCollection, toggleCollection } from "@/app/actions";

export const dynamic = "force-dynamic";

export default async function Collections() {
  const { supabase } = await requireAdmin();
  const { data: collections, error } = await supabase.from("featured_collections").select("*").order("sort_order");
  return (
    <Shell>
      <h1>Movie collections and trending sections</h1>
      {error && <div className="notice">{error.message}</div>}
      <table>
        <thead><tr><th>Name</th><th>Titles</th><th>Order</th><th>Status</th><th /></tr></thead>
        <tbody>
          {(collections ?? []).map((c) => (
            <tr key={c.id}>
              <td><strong>{c.name}</strong><div className="muted">{c.description}</div></td>
              <td>{(c.title_keys as string[]).length}</td>
              <td>{c.sort_order}</td>
              <td className={c.active ? "ok" : "muted"}>{c.active ? "Live" : "Hidden"}</td>
              <td className="row">
                <form action={toggleCollection}><input type="hidden" name="id" value={c.id} /><input type="hidden" name="active" value={String(c.active)} /><button className="secondary">{c.active ? "Hide" : "Show"}</button></form>
                <form action={deleteCollection}><input type="hidden" name="id" value={c.id} /><button className="secondary">Delete</button></form>
              </td>
            </tr>
          ))}
          {(collections ?? []).length === 0 && <tr><td colSpan={5} className="muted">No collections yet.</td></tr>}
        </tbody>
      </table>
      <h2>New collection</h2>
      <form className="stack" action={createCollection}>
        <label>Name<input name="name" required maxLength={60} placeholder="Diwali family picks" /></label>
        <label>Description<input name="description" maxLength={160} /></label>
        <label>Title keys, separated by commas or spaces<textarea name="title_keys" rows={4} placeholder="movie:550, tv:1399" /></label>
        <label>Order<input name="sort_order" type="number" defaultValue={0} /></label>
        <button>Create collection</button>
      </form>
    </Shell>
  );
}
