import { useState } from "react";
import { Select, Input, Button } from "./ui";

export type Range = { range: string; from?: string; to?: string };
export const rangeQuery = (r: Range) => (r.range === "custom" ? `range=custom&from=${r.from}&to=${r.to}` : `range=${r.range}`);

export function RangePicker({ value, onChange }: { value: Range; onChange: (r: Range) => void }) {
  const [from, setFrom] = useState(value.from || new Date(Date.now() - 6 * 864e5).toISOString().slice(0, 10));
  const [to, setTo] = useState(value.to || new Date().toISOString().slice(0, 10));
  return (
    <div className="flex flex-wrap items-center gap-2">
      <Select value={value.range} onChange={(v) => onChange(v === "custom" ? { range: v, from, to } : { range: v })} options={[
        { value: "today", label: "Today" }, { value: "yesterday", label: "Yesterday" }, { value: "7d", label: "Last 7 days" },
        { value: "30d", label: "Last 30 days" }, { value: "90d", label: "Last 90 days" }, { value: "custom", label: "Custom range" },
      ]} />
      {value.range === "custom" && <>
        <Input type="date" className="w-40" value={from} onChange={(e) => setFrom(e.target.value)} aria-label="From" />
        <Input type="date" className="w-40" value={to} onChange={(e) => setTo(e.target.value)} aria-label="To" />
        <Button onClick={() => onChange({ range: "custom", from, to })}>Apply</Button>
      </>}
      <span className="text-[11px] text-muted">Dates in UTC</span>
    </div>
  );
}
