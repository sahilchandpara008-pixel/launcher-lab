import { Shell } from "@/components/Shell";
import { requireAdmin } from "@/lib/admin";

export const dynamic = "force-dynamic";

type Stats = Record<string, number>;

async function tmdbHealth(): Promise<{ ok: boolean; note: string }> {
  const key = process.env.TMDB_API_KEY;
  if (!key) return { ok: false, note: "TMDB_API_KEY not set on the server" };
  try {
    const isToken = key.startsWith("eyJ");
    const url = isToken
      ? "https://api.themoviedb.org/3/configuration"
      : `https://api.themoviedb.org/3/configuration?api_key=${encodeURIComponent(key)}`;
    const res = await fetch(url, {
      headers: isToken ? { Authorization: `Bearer ${key}` } : {},
      cache: "no-store",
      signal: AbortSignal.timeout(5000)
    });
    return { ok: res.ok, note: res.ok ? "Responding" : `HTTP ${res.status}` };
  } catch (e) {
    return { ok: false, note: e instanceof Error ? e.message : "Unreachable" };
  }
}

export default async function Overview() {
  const { supabase } = await requireAdmin();
  const started = Date.now();
  const { data, error } = await supabase.rpc("admin_stats");
  const dbMs = Date.now() - started;
  const stats = (data ?? {}) as Stats;
  const tmdb = await tmdbHealth();

  const cards: [string, string][] = [
    ["users_total", "Users"],
    ["guests", "Guest accounts"],
    ["active_7d", "Active, last 7 days"],
    ["active_30d", "Active, last 30 days"],
    ["watchlist_items", "Watchlist items"],
    ["subscriptions_active", "Active Premium"],
    ["banners_active", "Live banners"],
    ["collections_active", "Live collections"]
  ];

  return (
    <Shell>
      <h1>Overview</h1>
      {error && <div className="notice">Couldn't load statistics: {error.message}</div>}
      <div className="grid">
        {cards.map(([key, label]) => (
          <div className="card" key={key}>
            <div className="stat">{stats[key] ?? "–"}</div>
            <div className="muted">{label}</div>
          </div>
        ))}
      </div>
      <h2>API health</h2>
      <table>
        <thead><tr><th>Service</th><th>Status</th><th>Detail</th></tr></thead>
        <tbody>
          <tr>
            <td>Supabase database</td>
            <td className={error ? "bad" : "ok"}>{error ? "Error" : "OK"}</td>
            <td>{error ? error.message : `${dbMs} ms`}</td>
          </tr>
          <tr>
            <td>TMDB API</td>
            <td className={tmdb.ok ? "ok" : "bad"}>{tmdb.ok ? "OK" : "Check"}</td>
            <td>{tmdb.note}</td>
          </tr>
        </tbody>
      </table>
      <p className="muted">Statistics are aggregates only. Active users are counted from synced profiles.</p>
    </Shell>
  );
}
