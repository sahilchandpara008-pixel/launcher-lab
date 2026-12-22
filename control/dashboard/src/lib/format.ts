export const nf = new Intl.NumberFormat("en-IN");
export const fmtNum = (n: number | null | undefined) => (n === null || n === undefined ? "—" : nf.format(n));
export const fmtMoney = (n: number | null | undefined, cur = "USD") => (n === null || n === undefined ? "—" : new Intl.NumberFormat("en-IN", { style: "currency", currency: cur, maximumFractionDigits: 2 }).format(n));
export const fmtPct = (n: number | null | undefined, already = false) => (n === null || n === undefined ? "—" : `${(already ? n : n * 100).toFixed(2)}%`);
export const fmtTime = (s: number | null | undefined) => (s ? new Date(s * 1000).toLocaleString("en-IN", { dateStyle: "medium", timeStyle: "short" }) : "—");
export const fmtAgo = (s: number | null | undefined) => {
  if (!s) return "never";
  const d = Math.floor(Date.now() / 1000) - s;
  if (d < 60) return `${d}s ago`;
  if (d < 3600) return `${Math.floor(d / 60)}m ago`;
  if (d < 86400) return `${Math.floor(d / 3600)}h ago`;
  return `${Math.floor(d / 86400)}d ago`;
};
export const toUnix = (local: string) => (local ? Math.floor(new Date(local).getTime() / 1000) : null);
export const fromUnix = (s: number | null) => (s ? new Date(s * 1000 - new Date().getTimezoneOffset() * 60000).toISOString().slice(0, 16) : "");
