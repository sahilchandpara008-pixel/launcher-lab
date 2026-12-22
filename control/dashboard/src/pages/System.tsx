import { useEffect, useState } from "react";
import { HeartPulse, KeyRound, Play, Plus, RefreshCw, Save, ScrollText, Trash2, Users } from "lucide-react";
import { api, errorText } from "../lib/api";
import { useApi } from "../lib/hooks";
import { useCan, useMe } from "../lib/session";
import { fmtAgo, fmtNum, fmtTime } from "../lib/format";
import { Badge, Button, Card, CsvButton, Dialog, Empty, ErrorState, Field, Input, KV, LoadingBlock, Mono, Notice, PageHeader, Select, SourceNote, Stat, StatusPill, Switch, Table, Td, useConfirm, useToast } from "../components/ui";
import { CredentialRow, type Cred } from "../components/Credentials";
import { RangePicker, rangeQuery, type Range } from "../components/RangePicker";

export function ApiHealth() {
  const toast = useToast();
  const { data, error, loading, reload } = useApi("/health");
  const [checks, setChecks] = useState<any[] | null>(null);
  const [busy, setBusy] = useState(false);
  const run = async () => { setBusy(true); try { const r = await api.post("/health/run"); setChecks(r.checks); reload(); } catch (e) { toast.error(errorText(e)); } finally { setBusy(false); } };
  useEffect(() => { run(); }, []);
  return (
    <>
      <PageHeader eyebrow="System" title="API Health" description="Live checks of the services this dashboard depends on. Run on demand and once a day at 03:00 UTC." actions={<Button variant="primary" icon={<Play className="h-4 w-4" />} loading={busy} onClick={run}>Run checks</Button>} />
      <div className="space-y-6">
        <Card padded={false} title="Checks">
          {!checks ? <div className="p-5"><LoadingBlock rows={5} /></div> : (
            <Table head={["Service", "Status", "Detail", "Latency"]}>
              {checks.map((c) => <tr key={c.check}><Td className="font-medium">{c.check}</Td><Td><StatusPill status={c.status} /></Td><Td className="text-xs text-muted">{c.detail}</Td><Td className="num text-muted">{c.latency_ms} ms</Td></tr>)}
            </Table>
          )}
        </Card>
        {error ? <Card><ErrorState message={error} onRetry={reload} /></Card> : loading && !data ? null : data && (
          <div className="grid gap-6 lg:grid-cols-2">
            <Card title="Integrations">
              {data.integrations.length ? <div className="space-y-3">{data.integrations.map((i: any) => <div key={i.integration} className="flex items-start justify-between gap-4"><div><div className="text-sm font-medium capitalize">{i.integration}</div><div className="text-xs text-muted">{i.detail}</div></div><div className="text-right"><StatusPill status={i.status} /><div className="mt-1 text-[11px] text-muted">{fmtAgo(i.checked_at)}</div></div></div>)}</div> : <Empty title="No integration checks yet" />}
            </Card>
            <Card title="Storage and budget">
              <KV items={[["Raw events stored", fmtNum(data.usage.raw_events_stored)], ["Events today", `${fmtNum(data.usage.events_today)} of ${fmtNum(data.usage.daily_event_budget)} budget`], ["Audit rows", fmtNum(data.usage.audit_rows)], ["CAPI queue rows", fmtNum(data.usage.capi_queue_rows)]]} />
              <SourceNote>{data.usage.note}</SourceNote>
            </Card>
          </div>
        )}
      </div>
    </>
  );
}

export function Integrations() {
  const can = useCan();
  const toast = useToast();
  const confirm = useConfirm();
  const { data, error, loading, reload } = useApi("/credentials");
  const rotate = async () => {
    if (!(await confirm({ title: "Re-encrypt all credentials?", body: <>Use this after setting a new <code>CREDENTIALS_KEY</code> (and the old one as <code>CREDENTIALS_KEY_PREVIOUS</code>). Every stored credential is decrypted and encrypted again with the current key.</>, confirm: "Re-encrypt" }))) return;
    try { const r = await api.post("/credentials/rotate"); toast.ok(`${r.rotated} credential(s) re-encrypted.`); reload(); } catch (e) { toast.error(errorText(e)); }
  };
  return (
    <>
      <PageHeader eyebrow="System" title="Integration Settings" description="Every stored credential, in one place. Values are write-only, encrypted with AES-256-GCM using a key held in Worker secrets." actions={can("*") && <Button icon={<KeyRound className="h-4 w-4" />} onClick={rotate}>Rotate encryption key</Button>} />
      {error ? <Card><ErrorState message={error} onRetry={reload} /></Card> : loading && !data ? <Card><LoadingBlock rows={5} /></Card> : data && (
        <div className="space-y-6">
          {!data.encryption_ready && <Notice tone="error" title="Encryption key missing">The CREDENTIALS_KEY Worker secret is not set, so credentials cannot be saved. The deploy workflow creates it automatically; see CLOUDFLARE_SETUP.md.</Notice>}
          <Card title="Encryption"><KV items={[["Status", <StatusPill key="s" status={data.encryption_ready ? "ok" : "error"} label={data.encryption_ready ? "Ready" : "Missing key"} />], ["Current key id", <Mono key="k">{data.key_id}</Mono>], ["Previous key loaded", data.previous_key_configured ? "Yes (rotation in progress)" : "No"]]} /></Card>
          {(["meta", "admob"] as const).map((g) => (
            <Card key={g} title={g === "meta" ? "Meta" : "Google AdMob"}>
              <div className="space-y-3">{data.credentials.filter((c: any) => c.integration === g).map((c: Cred) => <CredentialRow key={c.id} cred={c} onChange={reload} />)}</div>
            </Card>
          ))}
          <Card title="Movie data (TMDB)"><KV items={[["Proxy", "reelhome-api.help-raxmon.workers.dev (existing Worker, unchanged)"], ["TMDB key", "Held only by the reelhome-api Worker. This dashboard never sees it."]]} /></Card>
        </div>
      )}
    </>
  );
}

const PRIVACY_ITEMS: [string, string, string][] = [
  ["first_party_disclosed", "Privacy policy describes first-party usage counts", "The policy explains the optional, anonymous counts sent to reelhome-control, what they contain and how long they are kept."],
  ["consent_verified", "In-app consent tested", "You confirmed on a device that saying no sends nothing, and that the choice can be changed in Profile."],
  ["meta_disclosed_in_policy", "Privacy policy describes Meta", "Needed before any Meta SDK, Pixel or Conversions API production use. Not needed for test events."],
  ["data_processing_reviewed", "Data safety form matches", "Play Console Data safety answers match what the app and services really collect."],
  ["admob_consent_published", "AdMob consent messages published", "European regulations and US state messages are published in AdMob Privacy & messaging."],
];

export function Privacy() {
  const can = useCan();
  const toast = useToast();
  const { data, error, loading, reload } = useApi("/settings/privacy");
  const [v, setV] = useState<any>({});
  useEffect(() => { if (data) setV(data.value || {}); }, [data]);
  const save = async () => { try { await api.put("/settings/privacy", { value: v }); toast.ok("Privacy checklist saved."); reload(); } catch (e) { toast.error(errorText(e)); } };
  return (
    <>
      <PageHeader eyebrow="System" title="Privacy and Consent" description="What ReelHome collects, and the checks that must pass before production marketing tracking can be considered." actions={can("*") && <Button variant="primary" icon={<Save className="h-4 w-4" />} onClick={save}>Save</Button>} />
      {error ? <Card><ErrorState message={error} onRetry={reload} /></Card> : loading && !data ? <Card><LoadingBlock rows={5} /></Card> : (
        <div className="grid gap-6 lg:grid-cols-3">
          <div className="space-y-4 lg:col-span-2">
            {PRIVACY_ITEMS.map(([k, title, help]) => (
              <Card key={k}><div className="flex items-start justify-between gap-4"><div><div className="font-medium">{title}</div><p className="mt-1 text-sm text-muted">{help}</p></div><Switch label={title} checked={!!v[k]} disabled={!can("*")} onChange={(x) => setV({ ...v, [k]: x })} /></div></Card>
            ))}
            <SourceNote>These are your own confirmations. The dashboard does not edit the website, the policy, Play Console or AdMob.</SourceNote>
          </div>
          <div className="space-y-6">
            <Card title="What the app sends">
              <ul className="list-disc space-y-1.5 pl-5 text-sm text-muted">
                <li>Event name, app version, a random id per event, the time, and consent = true.</li>
                <li>No device id, advertising id, account, installed-app list or launcher layout.</li>
                <li>Nothing at all unless the user says yes, and only for enabled events.</li>
              </ul>
            </Card>
            <Card title="What the server keeps">
              <ul className="list-disc space-y-1.5 pl-5 text-sm text-muted">
                <li>Raw events for the retention window (default 48 hours), then deleted.</li>
                <li>Daily counts per event and version.</li>
                <li>Network addresses are used in memory for rate limiting only, hashed, and never stored.</li>
                <li>Nothing from the app is forwarded to Meta.</li>
              </ul>
            </Card>
          </div>
        </div>
      )}
    </>
  );
}

export function Admins() {
  const can = useCan();
  const me = useMe();
  const toast = useToast();
  const confirm = useConfirm();
  const { data, error, loading, reload } = useApi(can("*") ? "/admins" : null);
  const [open, setOpen] = useState(false);
  const [form, setForm] = useState({ email: "", role: "VIEWER", display_name: "" });
  if (!can("*")) return <><PageHeader eyebrow="System" title="Admin Users" /><Card><Empty icon={<Users className="h-5 w-5" />} title="Owner only">Ask an owner to manage administrators.</Empty></Card></>;
  const add = async () => { try { await api.post("/admins", form); toast.ok("Administrator added. Also allow this email in the Cloudflare Access policy."); setOpen(false); setForm({ email: "", role: "VIEWER", display_name: "" }); reload(); } catch (e) { toast.error(errorText(e)); } };
  const update = async (email: string, b: any) => { try { await api.patch(`/admins/${encodeURIComponent(email)}`, b); reload(); } catch (e) { toast.error(errorText(e)); } };
  const remove = async (email: string) => { if (!(await confirm({ title: `Remove ${email}?`, body: "They lose dashboard access immediately. Also remove them from the Access policy.", danger: true, confirm: "Remove" }))) return; try { await api.del(`/admins/${encodeURIComponent(email)}`); reload(); } catch (e) { toast.error(errorText(e)); } };
  return (
    <>
      <PageHeader eyebrow="System" title="Admin Users" description="Roles inside the dashboard. Cloudflare Access decides who can reach it at all." actions={<Button variant="primary" icon={<Plus className="h-4 w-4" />} onClick={() => setOpen(true)}>Add administrator</Button>} />
      {error ? <Card><ErrorState message={error} onRetry={reload} /></Card> : loading && !data ? <Card><LoadingBlock rows={4} /></Card> : data && (
        <div className="space-y-6">
          <Notice>{data.access_note}</Notice>
          <Card padded={false} title="Administrators">
            <Table head={["Email", "Role", "Status", "Last seen", "Added", ""]}>
              {data.admins.map((a: any) => {
                const isOwner = data.owner_emails.includes(a.email);
                return (
                  <tr key={a.email}>
                    <Td><div className="font-medium">{a.email}</div>{a.display_name && <div className="text-xs text-muted">{a.display_name}</div>}</Td>
                    <Td>{isOwner ? <Badge tone="accent">Owner</Badge> : <Select value={a.role} onChange={(r) => update(a.email, { role: r })} options={[{ value: "ADMINISTRATOR", label: "Administrator" }, { value: "MARKETING_MANAGER", label: "Marketing manager" }, { value: "VIEWER", label: "Viewer" }]} />}</Td>
                    <Td>{isOwner ? <StatusPill status="active" /> : <Switch label="Active" checked={a.status === "active"} onChange={(v) => update(a.email, { status: v ? "active" : "disabled" })} />}</Td>
                    <Td className="text-muted">{fmtAgo(a.last_seen_at)}</Td><Td className="text-xs text-muted">{fmtTime(a.created_at)} by {a.created_by}</Td>
                    <Td>{!isOwner && a.email !== me.email && <Button size="sm" variant="ghost" onClick={() => remove(a.email)} aria-label="Remove"><Trash2 className="h-3.5 w-3.5" /></Button>}</Td>
                  </tr>
                );
              })}
            </Table>
          </Card>
          <Card title="Roles">
            <KV items={[["Owner", "Everything, including credentials, admins, privacy and general settings. Set with OWNER_EMAILS."], ["Administrator", "App configuration, publishing, content, AdMob settings, audit logs."], ["Marketing manager", "Meta settings, tests, event marks, campaign reports. No credentials."], ["Viewer", "Read-only dashboards and reports."]]} />
          </Card>
        </div>
      )}
      <Dialog open={open} onClose={() => setOpen(false)} title="Add administrator" footer={<><Button variant="ghost" onClick={() => setOpen(false)}>Cancel</Button><Button variant="primary" onClick={add}>Add</Button></>}>
        <div className="space-y-4">
          <Field label="Email"><Input type="email" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} /></Field>
          <Field label="Name (optional)"><Input value={form.display_name} onChange={(e) => setForm({ ...form, display_name: e.target.value })} /></Field>
          <Field label="Role"><Select className="w-full" value={form.role} onChange={(r) => setForm({ ...form, role: r })} options={[{ value: "ADMINISTRATOR", label: "Administrator" }, { value: "MARKETING_MANAGER", label: "Marketing manager" }, { value: "VIEWER", label: "Viewer" }]} /></Field>
        </div>
      </Dialog>
    </>
  );
}

export function AuditLogs() {
  const can = useCan();
  const [r, setR] = useState<Range>({ range: "30d" });
  const [actor, setActor] = useState("");
  const [action, setAction] = useState("");
  const q = `${rangeQuery(r)}${actor ? `&actor=${encodeURIComponent(actor)}` : ""}${action ? `&action=${encodeURIComponent(action)}` : ""}`;
  const { data, error, loading, reload } = useApi(can("system.view") ? `/audit?${q}` : null);
  if (!can("system.view")) return <><PageHeader eyebrow="System" title="Audit Logs" /><Card><Empty title="Not available for your role" /></Card></>;
  return (
    <>
      <PageHeader eyebrow="System" title="Audit Logs" description="Every change made in the dashboard. Credential values are never written here." actions={<><RangePicker value={r} onChange={setR} /><CsvButton href={`/api/admin/audit?${q}&format=csv`} /></>} />
      <Card padded={false}>
        <div className="flex flex-wrap gap-2 border-b border-line px-5 py-3">
          <Input className="max-w-xs" placeholder="Filter by email" value={actor} onChange={(e) => setActor(e.target.value)} />
          <Select value={action} onChange={setAction} options={[{ value: "", label: "All actions" }, ...["config", "ads", "meta", "admob", "credential", "content", "admin", "settings"].map((a) => ({ value: a, label: a }))]} />
          <Button variant="ghost" icon={<RefreshCw className="h-4 w-4" />} onClick={reload}>Refresh</Button>
        </div>
        {error ? <ErrorState message={error} onRetry={reload} /> : loading && !data ? <div className="p-5"><LoadingBlock rows={6} /></div> : (
          <Table head={["When", "Who", "Action", "Target", "Details"]} empty={!data.rows.length && <Empty icon={<ScrollText className="h-5 w-5" />} title="No entries" />}>
            {data.rows.map((x: any) => <tr key={x.id} className="hover:bg-raised/40"><Td className="whitespace-nowrap text-muted">{fmtTime(x.at)}</Td><Td><div>{x.actor}</div><div className="text-[11px] text-muted">{x.role}</div></Td><Td><code className="text-xs">{x.action}</code></Td><Td className="text-xs">{x.target}</Td><Td className="max-w-md text-xs text-muted">{x.summary}</Td></tr>)}
          </Table>
        )}
      </Card>
    </>
  );
}

const GENERAL: [string, string, string][] = [
  ["event_retention_hours", "Raw event retention (hours)", "6–168. Raw events power Live Activity and are then deleted. Daily counts are kept."],
  ["daily_event_budget", "Daily event budget", "0–60000. After this many accepted events in a UTC day, new events get 429. Protects the D1 free tier (100,000 rows written/day)."],
  ["live_poll_seconds", "Live Activity refresh (seconds)", "10–120"],
  ["delivery_log_retention_days", "Conversions API log retention (days)", "1–90"],
  ["health_log_retention_days", "Health log retention (days)", "1–90"],
  ["audit_retention_days", "Audit log retention (days)", "30–1095"],
];

export function GeneralSettings() {
  const can = useCan();
  const toast = useToast();
  const { data, error, loading, reload } = useApi("/settings/general");
  const [v, setV] = useState<any>(null);
  useEffect(() => { if (data) setV(data.value); }, [data]);
  const save = async () => { try { const value = Object.fromEntries(GENERAL.map(([k]) => [k, Number(v[k])])); await api.put("/settings/general", { value }); toast.ok("Settings saved."); reload(); } catch (e) { toast.error(errorText(e)); } };
  return (
    <>
      <PageHeader eyebrow="System" title="General Settings" description="Retention and free-tier protection." actions={can("*") && <Button variant="primary" icon={<Save className="h-4 w-4" />} onClick={save}>Save</Button>} />
      {error ? <Card><ErrorState message={error} onRetry={reload} /></Card> : loading || !v ? <Card><LoadingBlock rows={6} /></Card> : (
        <div className="grid gap-6 lg:grid-cols-3">
          <Card className="lg:col-span-2" title="Retention and limits">
            <div className="grid gap-4 sm:grid-cols-2">{GENERAL.map(([k, label, hint]) => <Field key={k} label={label} hint={hint}><Input type="number" disabled={!can("*")} value={v[k] ?? ""} onChange={(e) => setV({ ...v, [k]: e.target.value })} /></Field>)}</div>
          </Card>
          <div className="space-y-6">
            <Stat label="Cloudflare plan" value="Workers Free" hint="No paid features are used. Nothing here can upgrade your plan." />
            <Card title="Free tier at a glance"><ul className="list-disc space-y-1 pl-5 text-xs text-muted"><li>100,000 Worker requests per day (all Workers in the account)</li><li>D1: 5 million rows read and 100,000 rows written per day, 5 GB storage</li><li>Each accepted event writes about 3 rows (insert, daily count, later delete)</li></ul></Card>
          </div>
        </div>
      )}
    </>
  );
}
