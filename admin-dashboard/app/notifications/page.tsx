import { Shell } from "@/components/Shell";
import { requireAdmin } from "@/lib/admin";
import { createNotification, setNotificationStatus } from "@/app/actions";

export const dynamic = "force-dynamic";

const topics = [
  ["new_releases", "New releases"],
  ["trending", "Trending titles"],
  ["new_episodes", "New episodes"],
  ["actors", "Favourite actors"],
  ["personalized", "Personalized recommendations"]
];

export default async function Notifications() {
  const { supabase } = await requireAdmin();
  const { data: rows, error } = await supabase.from("admin_notifications").select("*").order("created_at", { ascending: false }).limit(50);
  return (
    <Shell>
      <h1>Notifications</h1>
      <div className="notice">
        Drafts and queue only. Sending push messages needs Firebase Cloud Messaging, which isn't connected yet.
        People only receive topics they opted into in the app.
      </div>
      {error && <div className="notice">{error.message}</div>}
      <table>
        <thead><tr><th>Message</th><th>Topic</th><th>Scheduled</th><th>Status</th><th /></tr></thead>
        <tbody>
          {(rows ?? []).map((n) => (
            <tr key={n.id}>
              <td><strong>{n.title}</strong><div className="muted">{n.body}</div></td>
              <td>{n.topic}</td>
              <td className="muted">{n.scheduled_at ? new Date(n.scheduled_at).toLocaleString() : "–"}</td>
              <td>{n.status}</td>
              <td className="row">
                {n.status === "draft" && (
                  <form action={setNotificationStatus}><input type="hidden" name="id" value={n.id} /><input type="hidden" name="status" value="queued" /><button className="secondary">Queue</button></form>
                )}
                {(n.status === "draft" || n.status === "queued") && (
                  <form action={setNotificationStatus}><input type="hidden" name="id" value={n.id} /><input type="hidden" name="status" value="cancelled" /><button className="secondary">Cancel</button></form>
                )}
              </td>
            </tr>
          ))}
          {(rows ?? []).length === 0 && <tr><td colSpan={5} className="muted">Nothing drafted yet.</td></tr>}
        </tbody>
      </table>
      <h2>New notification</h2>
      <form className="stack" action={createNotification}>
        <label>Title (max 80)<input name="title" required maxLength={80} /></label>
        <label>Message (max 240)<textarea name="body" required maxLength={240} rows={3} /></label>
        <label>Opens title (optional, e.g. movie:550)<input name="title_key" pattern="(movie|tv):[0-9]+" /></label>
        <label>Topic<select name="topic">{topics.map(([v, l]) => <option key={v} value={v}>{l}</option>)}</select></label>
        <label>Schedule (optional)<input name="scheduled_at" type="datetime-local" /></label>
        <button>Save draft</button>
      </form>
    </Shell>
  );
}
