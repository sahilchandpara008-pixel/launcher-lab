import { Shell } from "@/components/Shell";
import { requireAdmin } from "@/lib/admin";
import { deleteConfig, saveConfig } from "@/app/actions";

export const dynamic = "force-dynamic";

export default async function Config({ searchParams }: { searchParams: Promise<{ error?: string }> }) {
  const { supabase } = await requireAdmin();
  const { error: errorParam } = await searchParams;
  const { data: rows, error } = await supabase.from("app_configuration").select("*").order("key");
  const problem =
    errorParam === "bad_json" ? "That value isn't valid JSON." :
    errorParam === "bad_key" ? "Keys use lowercase letters, digits and underscores (2-64 characters)." : null;
  return (
    <Shell>
      <h1>App configuration</h1>
      {problem && <div className="notice">{problem}</div>}
      {error && <div className="notice">{error.message}</div>}
      <table>
        <thead><tr><th>Key</th><th>Value</th><th>Public</th><th>Updated</th><th /></tr></thead>
        <tbody>
          {(rows ?? []).map((r) => (
            <tr key={r.key}>
              <td><code>{r.key}</code></td>
              <td><code style={{ whiteSpace: "pre-wrap" }}>{JSON.stringify(r.value, null, 2)}</code></td>
              <td>{r.is_public ? "Yes" : "No"}</td>
              <td className="muted">{new Date(r.updated_at).toLocaleString()}</td>
              <td>
                {r.key !== "ad_policy" && (
                  <form action={deleteConfig}><input type="hidden" name="key" value={r.key} /><button className="secondary">Delete</button></form>
                )}
              </td>
            </tr>
          ))}
        </tbody>
      </table>
      <h2>Add or update a key</h2>
      <form className="stack" action={saveConfig}>
        <label>Key<input name="key" required pattern="[a-z0-9_]{2,64}" /></label>
        <label>Value (JSON)<textarea name="value" rows={6} required defaultValue='{"enabled": true}' /></label>
        <label className="row"><input type="checkbox" name="is_public" /> Readable by the app without signing in (never put secrets here)</label>
        <button>Save</button>
      </form>
    </Shell>
  );
}
