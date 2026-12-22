import { Area, AreaChart, Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from "recharts";
import { fmtNum } from "../lib/format";

const axis = { stroke: "rgb(var(--muted))", fontSize: 11, tickLine: false, axisLine: false } as const;
const tip = { contentStyle: { background: "rgb(var(--surface))", border: "1px solid rgb(var(--line))", borderRadius: 12, fontSize: 12, color: "rgb(var(--ink))" }, cursor: { fill: "rgb(var(--raised))" } };

/** Fills missing UTC days with zero so gaps are visible as real zeros (the data is a count). */
export function fillDays(rows: { day: string; n: number }[], from: string, to: string) {
  const map = new Map(rows.map((r) => [r.day, r.n]));
  const out: { day: string; n: number }[] = [];
  for (let t = Date.parse(from + "T00:00:00Z"); t <= Date.parse(to + "T00:00:00Z"); t += 864e5) {
    const d = new Date(t).toISOString().slice(0, 10);
    out.push({ day: d, n: map.get(d) ?? 0 });
  }
  return out;
}

export function TrendChart({ data, height = 240, label = "Events" }: { data: { day: string; n: number }[]; height?: number; label?: string }) {
  return (
    <div style={{ height }}>
      <ResponsiveContainer>
        <AreaChart data={data} margin={{ top: 8, right: 8, left: -12, bottom: 0 }}>
          <defs><linearGradient id="ga" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stopColor="#ff6b6b" stopOpacity={0.35} /><stop offset="1" stopColor="#ff6b6b" stopOpacity={0} /></linearGradient></defs>
          <CartesianGrid vertical={false} stroke="rgb(var(--line))" strokeDasharray="3 3" />
          <XAxis dataKey="day" {...axis} tickFormatter={(d: string) => d.slice(5)} minTickGap={16} />
          <YAxis {...axis} allowDecimals={false} tickFormatter={(v: number) => fmtNum(v)} width={48} />
          <Tooltip {...tip} formatter={(v: number) => [fmtNum(v), label]} />
          <Area type="monotone" dataKey="n" stroke="#ff6b6b" strokeWidth={2} fill="url(#ga)" />
        </AreaChart>
      </ResponsiveContainer>
    </div>
  );
}

export function HBar({ data, height = 260 }: { data: { name: string; n: number }[]; height?: number }) {
  return (
    <div style={{ height }}>
      <ResponsiveContainer>
        <BarChart data={data} layout="vertical" margin={{ top: 0, right: 16, left: 8, bottom: 0 }}>
          <defs><linearGradient id="gb" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stopColor="#ff9f43" /><stop offset="1" stopColor="#ff4d8d" /></linearGradient></defs>
          <XAxis type="number" {...axis} allowDecimals={false} hide />
          <YAxis type="category" dataKey="name" {...axis} width={170} />
          <Tooltip {...tip} formatter={(v: number) => [fmtNum(v), "Count"]} />
          <Bar dataKey="n" fill="url(#gb)" radius={[0, 6, 6, 0]} barSize={14} />
        </BarChart>
      </ResponsiveContainer>
    </div>
  );
}
