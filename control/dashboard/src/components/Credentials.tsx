import { useState } from "react";
import { KeyRound, Lock } from "lucide-react";
import { api, errorText } from "../lib/api";
import { fmtTime } from "../lib/format";
import { useCan } from "../lib/session";
import { Badge, Button, Dialog, Field, Input, StatusPill, useConfirm, useToast } from "./ui";

export type Cred = { id: string; label: string; help: string; set: boolean; masked: string | null; updated_at: number | null; updated_by: string | null; user_settable: boolean; needs_rotation: boolean };

/** Write-only credential row. The value is sent once to the Worker, encrypted there, and never comes back. */
export function CredentialRow({ cred, onChange }: { cred: Cred; onChange: () => void }) {
  const can = useCan();
  const confirm = useConfirm();
  const toast = useToast();
  const [open, setOpen] = useState(false);
  const [value, setValue] = useState("");
  const [busy, setBusy] = useState(false);
  const owner = can("*");
  const save = async () => {
    setBusy(true);
    try { await api.put(`/credentials/${cred.id}`, { value }); toast.ok(`${cred.label} saved and encrypted.`); setOpen(false); setValue(""); onChange(); }
    catch (e) { toast.error(errorText(e)); }
    finally { setBusy(false); }
  };
  const revoke = async () => {
    if (!(await confirm({ title: `Remove ${cred.label}?`, body: <>The dashboard will stop using it straight away. Also revoke it at the provider if it may have leaked.</>, confirm: "Remove", danger: true }))) return;
    try { await api.del(`/credentials/${cred.id}`); toast.ok("Removed."); onChange(); } catch (e) { toast.error(errorText(e)); }
  };
  return (
    <div className="flex flex-col gap-3 rounded-xl border border-line bg-bg/40 p-4 sm:flex-row sm:items-center">
      <div className="grid h-9 w-9 shrink-0 place-items-center rounded-lg bg-raised text-muted"><KeyRound className="h-4 w-4" /></div>
      <div className="min-w-0 flex-1">
        <div className="flex flex-wrap items-center gap-2 text-sm font-medium">{cred.label}<StatusPill status={cred.set ? "ok" : "not_configured"} label={cred.set ? "Stored" : "Not set"} />{cred.needs_rotation && <Badge tone="warn">Old key</Badge>}</div>
        <div className="mt-0.5 text-xs text-muted">{cred.set ? <><span className="font-mono">{cred.masked}</span> · updated {fmtTime(cred.updated_at)} by {cred.updated_by}</> : cred.help}</div>
      </div>
      {cred.user_settable && owner && (
        <div className="flex gap-2">
          <Button size="sm" onClick={() => setOpen(true)}>{cred.set ? "Replace" : "Add"}</Button>
          {cred.set && <Button size="sm" variant="ghost" onClick={revoke}>Remove</Button>}
        </div>
      )}
      {!owner && cred.user_settable && <span className="text-xs text-muted">Owner only</span>}
      {!cred.user_settable && cred.set && owner && <Button size="sm" variant="ghost" onClick={revoke}>Remove</Button>}
      <Dialog open={open} onClose={() => { setOpen(false); setValue(""); }} title={`${cred.set ? "Replace" : "Add"} ${cred.label}`} footer={<>
        <Button variant="ghost" onClick={() => { setOpen(false); setValue(""); }}>Cancel</Button>
        <Button variant="primary" loading={busy} disabled={value.trim().length < 4} onClick={save}>Save securely</Button>
      </>}>
        <p className="mb-4 text-muted">{cred.help}</p>
        <Field label="Value" hint="Sent once over HTTPS, encrypted with AES-256-GCM in the Worker, and never shown again. Not saved in your browser.">
          <Input type="password" autoComplete="off" spellCheck={false} value={value} onChange={(e) => setValue(e.target.value)} placeholder="Paste here" />
        </Field>
        <div className="mt-4 flex items-center gap-2 text-xs text-muted"><Lock className="h-3.5 w-3.5" />Only the last 4 characters are kept for display.</div>
      </Dialog>
    </div>
  );
}
