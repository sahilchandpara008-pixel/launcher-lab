import { Shell } from "@/components/Shell";
import { requireAdmin } from "@/lib/admin";
import { createBanner, deleteBanner, toggleBanner } from "@/app/actions";

export const dynamic = "force-dynamic";

export default async function Banners() {
  const { supabase } = await requireAdmin();
  const { data: banners, error } = await supabase.from("banners").select("*").order("sort_order");
  return (
    <Shell>
      <h1>Featured banners</h1>
      {error && <div className="notice">{error.message}</div>}
      <table>
        <thead><tr><th>Title</th><th>Links to</th><th>Order</th><th>Schedule</th><th>Status</th><th /></tr></thead>
        <tbody>
          {(banners ?? []).map((b) => (
            <tr key={b.id}>
              <td><strong>{b.title}</strong><div className="muted">{b.subtitle}</div></td>
              <td>{b.title_key ?? "–"}</td>
              <td>{b.sort_order}</td>
              <td className="muted">{b.starts_at ? new Date(b.starts_at).toLocaleDateString() : "now"} → {b.ends_at ? new Date(b.ends_at).toLocaleDateString() : "no end"}</td>
              <td className={b.active ? "ok" : "muted"}>{b.active ? "Live" : "Paused"}</td>
              <td className="row">
                <form action={toggleBanner}><input type="hidden" name="id" value={b.id} /><input type="hidden" name="active" value={String(b.active)} /><button className="secondary">{b.active ? "Pause" : "Activate"}</button></form>
                <form action={deleteBanner}><input type="hidden" name="id" value={b.id} /><button className="secondary">Delete</button></form>
              </td>
            </tr>
          ))}
          {(banners ?? []).length === 0 && <tr><td colSpan={6} className="muted">No banners yet.</td></tr>}
        </tbody>
      </table>
      <h2>Add a banner</h2>
      <form className="stack" action={createBanner}>
        <label>Title<input name="title" required maxLength={80} /></label>
        <label>Subtitle<input name="subtitle" maxLength={140} /></label>
        <label>Image URL (licensed artwork only)<input name="image_url" type="url" /></label>
        <label>Title it opens (e.g. movie:550 or tv:1399)<input name="title_key" pattern="(movie|tv):[0-9]+" /></label>
        <div className="row">
          <label>Order<input name="sort_order" type="number" defaultValue={0} /></label>
          <label>Starts<input name="starts_at" type="date" /></label>
          <label>Ends<input name="ends_at" type="date" /></label>
        </div>
        <button>Add banner</button>
      </form>
    </Shell>
  );
}
