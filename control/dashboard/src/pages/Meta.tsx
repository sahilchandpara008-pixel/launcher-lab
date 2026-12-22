import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { ExternalLink, FlaskConical, Plug, RefreshCw, Save, Send, ShieldCheck, Stethoscope, Unplug } from "lucide-react";
import { api, errorText } from "../lib/api";
import { useApi } from "../lib/hooks";
import { useCan } from "../lib/session";
import { fmtAgo, fmtMoney, fmtNum, fmtPct, fmtTime } from "../lib/format";
import { Badge, Button, Card, CsvButton, Empty, ErrorState, Field, Input, KV, LoadingBlock, Notice, PageHeader, Select, SourceNote, StatusPill, Switch, Table, Tabs, Td, useConfirm, useToast } from "../components/ui";
import { CredentialRow, type Cred } from "../components/Credentials";
import { RangePicker, rangeQuery, type Range } from "../components/RangePicker";

const TABS = [
  { id: "overview", label: "Overview" }, { id: "android", label: "Android App Events" }, { id: "pixel", label: "Website Pixel" },
  { id: "capi", label: "Conversions API" }, { id: "config", label: "Event Configuration" }, { id: "test", label: "Test Events" },
  { id: "diagnostics", label: "Diagnostics" }, { id: "campaigns", label: "Campaign Reporting" },
];
const SWITCHES: [string, string, string][] = [
  ["integration", "Meta integration", "Master switch. Off stops all Meta calls from the dashboard."],
  ["conversions_api", "Conversions API", "Allows test events to your dataset. Production delivery stays blocked until an authorised source exists."],
  ["campaign_reporting", "Campaign reporting", "Reads campaign insights with the read-only Marketing API token."],
  ["android_measurement", "Android measurement", "Records that you want app events in Meta. Has no effect until Codex ships a build with the Meta SDK."],
  ["website_pixel", "Website pixel", "No pixel is installed on the website. Adding one needs a website and privacy policy change."],
  ["test_mode", "Test mode", "Keep on: events go only to Test events in Events Manager."],
];

export default function MetaPage({ initial }: { initial: string }) {
  const [tab, setTab] = useState(initial);
  useEffect(() => setTab(initial), [initial]);
  const { data, error, loading, reload } = useApi("/meta");
  return (
    <>
      <PageHeader eyebrow="Marketing" title="Meta Ads Integration" description="Connect your Meta Business assets, test the Conversions API safely, and read campaign results. Nothing here launches campaigns, changes budgets or spends money."
        actions={<a href="https://business.facebook.com/events_manager2" target="_blank" rel="noreferrer noopener" className="focus-ring inline-flex h-10 items-center gap-2 rounded-xl border border-line bg-raised px-4 text-sm font-medium hover:bg-line/60"><ExternalLink className="h-4 w-4" />Open Events Manager</a>} />
      <Tabs tabs={TABS} value={tab} onChange={setTab} />
      {error ? <Card><ErrorState message={error} onRetry={reload} /></Card> : loading && !data ? <Card><LoadingBlock rows={6} /></Card> : data && (
        <>
          {tab === "overview" && <Overview data={data} reload={reload} />}
          {tab === "android" && <Android data={data} />}
          {tab === "pixel" && <Pixel data={data} />}
          {tab === "capi" && <Capi data={data} reload={reload} />}
          {tab === "config" && <EventConfig data={data} />}
          {tab === "test" && <TestEvents data={data} reload={reload} />}
          {tab === "diagnostics" && <Diagnostics />}
          {tab === "campaigns" && <Campaigns data={data} />}
        </>
      )}
    </>
  );
}

function Overview({ data, reload }: { data: any; reload: () => void }) {
  const can = useCan();
  const toast = useToast();
  const confirm = useConfirm();
  const [form, setForm] = useState<any>(data.config);
  const [busy, setBusy] = useState<string | null>(null);
  const [checks, setChecks] = useState<any[] | null>(null);
  useEffect(() => setForm(data.config), [data.config]);
  const edit = can("marketing.edit");
  const set = (k: string, v: unknown) => setForm((f: any) => ({ ...f, [k]: v }));
  const save = async () => {
    setBusy("save");
    try { await api.put("/meta", form); toast.ok("Meta settings saved."); reload(); } catch (e) { toast.error(errorText(e)); } finally { setBusy(null); }
  };
  const run = async (name: string, path: string) => {
    setBusy(name);
    try { const r = await api.post(path); setChecks(r.checks.map((c: any) => ({ ...c, status: c.status ?? (c.ok ? "ok" : "not_configured") }))); reload(); }
    catch (e) { toast.error(errorText(e)); } finally { setBusy(null); }
  };
  const disconnect = async () => {
    if (!(await confirm({ title: "Disconnect Meta?", body: <>All Meta switches turn off, stored Meta tokens are deleted from the dashboard and pending test deliveries are cancelled. Your Meta Business account is not changed.</>, confirm: "Disconnect", danger: true, typeToConfirm: "DISCONNECT" }))) return;
    try { await api.post("/meta/disconnect"); toast.ok("Meta disconnected."); reload(); } catch (e) { toast.error(errorText(e)); }
  };
  const toggle = async (k: string, v: boolean) => {
    if (k === "test_mode" && !v && !(await confirm({ title: "Turn off test mode?", body: "Production delivery stays blocked anyway until an authorised source and the privacy checklist are complete." }))) return;
    setForm((f: any) => ({ ...f, switches: { ...f.switches, [k]: v } }));
  };
  const statusOf = data.health?.status || "not_configured";
  return (
    <div className="grid gap-6 lg:grid-cols-3">
      <div className="space-y-6 lg:col-span-2">
        <Card title="Business assets" description="IDs are not secret. Tokens go in the secure fields below." actions={<StatusPill status={statusOf} />}>
          <div className="grid gap-4 sm:grid-cols-2">
            <Field label="Integration name"><Input disabled={!edit} value={form.integration_name} onChange={(e) => set("integration_name", e.target.value)} /></Field>
            <Field label="Business Portfolio ID"><Input disabled={!edit} inputMode="numeric" value={form.business_portfolio_id} onChange={(e) => set("business_portfolio_id", e.target.value)} placeholder="e.g. 1234567890" /></Field>
            <Field label="Ad Account ID" hint="Digits only, without act_"><Input disabled={!edit} inputMode="numeric" value={form.ad_account_id} onChange={(e) => set("ad_account_id", e.target.value.replace(/^act_/, ""))} /></Field>
            <Field label="Meta App ID" hint="Used by Codex for the Android SDK. Not secret."><Input disabled={!edit} inputMode="numeric" value={form.app_id} onChange={(e) => set("app_id", e.target.value)} /></Field>
            <Field label="Pixel ID" hint="Website pixel. Usually the same number as the dataset."><Input disabled={!edit} inputMode="numeric" value={form.pixel_id} onChange={(e) => set("pixel_id", e.target.value)} /></Field>
            <Field label="Dataset ID" hint="Events Manager → Data sources → your dataset"><Input disabled={!edit} inputMode="numeric" value={form.dataset_id} onChange={(e) => set("dataset_id", e.target.value)} /></Field>
            <Field label="Graph API version"><Select disabled={!edit} value={form.api_version} onChange={(v) => set("api_version", v)} options={["v27.0", "v26.0", "v25.0"].map((v) => ({ value: v, label: v }))} className="w-full" /></Field>
            <Field label="Environment" hint={form.environment === "production" ? "Production delivery is still blocked until the checklist passes." : "Test: only test events are allowed."}>
              <Select disabled={!can("*")} value={form.environment} onChange={(v) => set("environment", v)} options={[{ value: "test", label: "Test" }, { value: "production", label: "Production" }]} className="w-full" />
            </Field>
          </div>
          <div className="mt-6 flex flex-wrap gap-2">
            <Button variant="primary" icon={<Save className="h-4 w-4" />} loading={busy === "save"} disabled={!edit} onClick={save}>Save</Button>
            <Button icon={<Plug className="h-4 w-4" />} loading={busy === "test"} disabled={!can("marketing.test")} onClick={() => run("test", "/meta/test-connection")}>Test Connection</Button>
            <Button icon={<ShieldCheck className="h-4 w-4" />} loading={busy === "validate"} onClick={() => run("validate", "/meta/validate")}>Validate</Button>
            <Button variant="ghost" icon={<RefreshCw className="h-4 w-4" />} onClick={reload}>Refresh</Button>
            {can("*") && <Button variant="danger" icon={<Unplug className="h-4 w-4" />} onClick={disconnect}>Disconnect</Button>}
          </div>
          {checks && (
            <div className="mt-5 divide-y divide-line rounded-xl border border-line">
              {checks.map((c) => <div key={c.name} className="flex items-start justify-between gap-4 px-4 py-3 text-sm"><div><div className="font-medium">{c.name}</div><div className="text-xs text-muted">{c.detail}</div></div><StatusPill status={c.status} /></div>)}
            </div>
          )}
        </Card>
        <Card title="Secure credentials" description="Write-only. Values are encrypted in the Worker and never returned to the browser.">
          <div className="space-y-3">{data.credentials.map((c: Cred) => <CredentialRow key={c.id} cred={c} onChange={reload} />)}</div>
        </Card>
      </div>
      <div className="space-y-6">
        <Card title="Switches" description="Saved with the Save button">
          <div className="space-y-4">
            {SWITCHES.map(([k, label, help]) => (
              <div key={k} className="flex items-start justify-between gap-4">
                <div><div className="text-sm font-medium">{label}</div><div className="text-xs text-muted">{help}</div></div>
                <Switch label={label} checked={!!form.switches[k]} disabled={!edit || k === "website_pixel"} onChange={(v) => toggle(k, v)} />
              </div>
            ))}
          </div>
        </Card>
        <Card title="What is what">
          <div className="space-y-3 text-xs text-muted">
            <p><b className="text-ink">Pixel</b> runs in a website's browser. Not installed on reelhome-delta.vercel.app.</p>
            <p><b className="text-ink">Dataset</b> is where Meta stores events from all sources (pixel, app, server).</p>
            <p><b className="text-ink">Android SDK</b> sends app events from the phone. Needs the <b className="text-ink">App ID</b> and <b className="text-ink">Client Token</b> built into the app by Codex. Not in version 17.</p>
            <p><b className="text-ink">Conversions API</b> sends events from a server to the dataset with a dataset access token.</p>
            <p><b className="text-ink">Marketing API</b> reads campaign results with a separate read-only token.</p>
          </div>
        </Card>
        <Card title="Last check">
          {data.health ? <KV items={[["Status", <StatusPill key="s" status={data.health.status} />], ["When", fmtAgo(data.health.checked_at)], ["Detail", data.health.detail]]} /> : <p className="text-sm text-muted">Run Test Connection after adding the IDs and tokens.</p>}
          {data.updated_at && <SourceNote>Settings saved {fmtTime(data.updated_at)} by {data.updated_by}</SourceNote>}
        </Card>
      </div>
    </div>
  );
}

function Android({ data }: { data: any }) {
  return (
    <div className="space-y-6">
      <Notice tone="warn" title="No Meta SDK in the current release">{data.android.explanation}</Notice>
      <div className="grid gap-6 lg:grid-cols-2">
        <Card title="Android SDK status">
          <KV items={[
            ["Current release", data.android.current_release], ["Meta SDK", <StatusPill key="a" status="not_present" label="Not active" />],
            ["App ID in app", "Not built in"], ["Client Token in app", "Not built in"],
            ["Activation event in meta_events", data.android.activation_event_published ? "Listed (no effect in v17)" : "Not listed"],
            ["meta_events published", data.android.meta_events_published.length ? data.android.meta_events_published.join(", ") : "None"],
          ]} />
        </Card>
        <Card title="When Codex adds the SDK">
          <ol className="list-decimal space-y-2 pl-5 text-sm text-muted">
            <li>Add the Meta App ID here (not secret) and create the Client Token in the Meta app's Advanced settings.</li>
            <li>Codex builds them into a new release from GitHub secrets. They are never sent by this dashboard.</li>
            <li>The app only sends Meta events after the user agrees, and only for events listed in <code>meta_events</code>.</li>
            <li>Then turn on the events in <Link className="text-coral underline" to="/marketing/events">Event Manager</Link> and check them in Events Manager → Test events.</li>
          </ol>
        </Card>
      </div>
    </div>
  );
}

function Pixel({ data }: { data: any }) {
  return (
    <div className="grid gap-6 lg:grid-cols-2">
      <Card title="Website pixel">
        <KV items={[["Pixel ID", data.config.pixel_id || "Not set"], ["Installed on website", <StatusPill key="p" status="not_present" label="No" />], ["Website", "https://reelhome-delta.vercel.app"]]} />
        <div className="mt-4"><Notice>{data.website_pixel.explanation}</Notice></div>
      </Card>
      <Card title="If you add it later">
        <ol className="list-decimal space-y-2 pl-5 text-sm text-muted">
          <li>Update the privacy policy to describe the Meta Pixel and cookies.</li>
          <li>Add a cookie consent banner that blocks the pixel until visitors agree.</li>
          <li>Install the pixel on the website, then verify the domain in Business Settings.</li>
          <li>Send the same event_id from the pixel and the server so Meta removes duplicates.</li>
        </ol>
        <SourceNote>This dashboard does not change the public website.</SourceNote>
      </Card>
    </div>
  );
}

function Capi({ data, reload }: { data: any; reload: () => void }) {
  const can = useCan();
  const toast = useToast();
  const { data: d, reload: reloadD } = useApi("/meta/deliveries");
  const act = async (id: number, what: "retry" | "cancel") => {
    try { const r = await api.post(`/meta/deliveries/${id}/${what}`); toast.info(what === "retry" ? `${r.outcome}: ${r.detail}` : "Cancelled."); reloadD(); reload(); } catch (e) { toast.error(errorText(e)); }
  };
  const count = (s: string) => data.capi.queue.find((q: any) => q.status === s)?.n ?? 0;
  return (
    <div className="space-y-6">
      <div className="grid gap-6 lg:grid-cols-3">
        <Card title="Production delivery" className="lg:col-span-2">
          <div className="mb-3"><StatusPill status="disabled" label="Blocked" /></div>
          <ul className="list-disc space-y-1.5 pl-5 text-sm text-muted">{data.capi.production_blockers.map((b: string) => <li key={b}>{b}</li>)}</ul>
          <SourceNote>There is no public endpoint that forwards events to Meta. Only an administrator's Send Test Event can reach your dataset.</SourceNote>
        </Card>
        <Card title="Queue">
          <KV items={[["Pending", count("pending")], ["Delivered", count("delivered")], ["Failed", count("failed")], ["Cancelled", count("cancelled")]]} />
          <SourceNote>Retries: 1 min, 5 min, 30 min, 2 h, 12 h, then failed.</SourceNote>
        </Card>
      </div>
      <Card padded={false} title="Delivery history" actions={<Button size="sm" variant="ghost" icon={<RefreshCw className="h-3.5 w-3.5" />} onClick={reloadD}>Refresh</Button>}>
        <Table head={["#", "Event", "Status", "Attempts", "Created", "Last error", ""]} empty={d && !d.deliveries.length && <Empty icon={<Send className="h-5 w-5" />} title="No deliveries yet">Send a test event from the Test Events tab.</Empty>}>
          {d?.deliveries.map((x: any) => (
            <tr key={x.id} className="hover:bg-raised/40">
              <Td className="num text-muted">{x.id}</Td><Td><div className="font-medium">{x.event_name}</div><div className="font-mono text-[11px] text-muted">{x.event_id}</div></Td>
              <Td><StatusPill status={x.status} /> {x.is_test ? <Badge>test</Badge> : null}</Td><Td className="num">{x.attempts}</Td><Td className="text-muted">{fmtAgo(x.created_at)}</Td>
              <Td className="max-w-xs truncate text-xs text-muted" >{x.last_error || "—"}</Td>
              <Td>{can("marketing.test") && (x.status === "failed" || x.status === "pending") && <div className="flex gap-1">{x.status === "failed" && <Button size="sm" onClick={() => act(x.id, "retry")}>Retry</Button>}<Button size="sm" variant="ghost" onClick={() => act(x.id, "cancel")}>Cancel</Button></div>}</Td>
            </tr>
          ))}
        </Table>
      </Card>
    </div>
  );
}

function EventConfig({ data }: { data: any }) {
  return (
    <div className="grid gap-6 lg:grid-cols-2">
      <Card title="How events are matched">
        <KV items={[["Deduplication", "Every event carries a unique event_id. Meta drops repeats with the same event_name and event_id."], ["Timestamps", "event_time in Unix seconds, set when the event happens."], ["action_source", "website for dashboard tests. app would be used by the Android SDK."], ["Attribution window", data.config.attribution_window]]} />
      </Card>
      <Card title="Which events go where" actions={<Link to="/marketing/events" className="text-xs text-coral hover:underline">Open Event Manager</Link>}>
        <p className="text-sm text-muted">Turn each of the 26 Android events on for ReelHome's own counter and, separately, mark it for Meta. Meta marks have no effect until an SDK build ships, and the user's consent always wins.</p>
        <div className="mt-4"><KV items={[["Marked for Meta (published)", data.android.meta_events_published.length]]} /></div>
      </Card>
    </div>
  );
}

function TestEvents({ data, reload }: { data: any; reload: () => void }) {
  const can = useCan();
  const toast = useToast();
  const [name, setName] = useState(data.test_event_names[0]);
  const [busy, setBusy] = useState(false);
  const [last, setLast] = useState<any>(null);
  const testCode = data.credentials.find((c: Cred) => c.id === "meta.test_event_code");
  const send = async () => {
    setBusy(true);
    try { const r = await api.post("/meta/test-event", { event_name: name }); setLast(r); (r.outcome === "delivered" ? toast.ok : toast.error)(r.detail); reload(); }
    catch (e) { toast.error(errorText(e)); } finally { setBusy(false); }
  };
  return (
    <div className="grid gap-6 lg:grid-cols-2">
      <Card title="Send a test event" description="Goes only to Events Manager → Test events, because a test event code is attached.">
        <div className="space-y-4">
          <Field label="Event"><Select value={name} onChange={setName} options={data.test_event_names.map((n: string) => ({ value: n, label: n }))} className="w-full" /></Field>
          <KV items={[["Dataset", data.config.dataset_id || "Not set"], ["Test event code", testCode?.set ? testCode.masked : "Not set"], ["Conversions API switch", data.config.switches.conversions_api ? "On" : "Off"]]} />
          <Button variant="primary" icon={<FlaskConical className="h-4 w-4" />} loading={busy} disabled={!can("marketing.test")} onClick={send}>Send Test Event</Button>
          <p className="text-xs text-muted">Purchases, registrations, subscriptions and installs are not offered, so no fake conversions can be sent.</p>
        </div>
      </Card>
      <Card title="Result">
        {last ? <KV items={[["Outcome", <StatusPill key="o" status={last.outcome === "delivered" ? "delivered" : last.outcome === "retry" ? "pending" : "failed"} />], ["Detail", last.detail], ["event_id", <code key="e" className="text-xs">{last.event_id}</code>]]} />
          : <Empty title="Nothing sent yet">After sending, open Events Manager → your dataset → Test events to see it arrive.</Empty>}
      </Card>
    </div>
  );
}

function Diagnostics() {
  const { data, error, reload } = useApi("/meta/diagnostics");
  return (
    <Card padded={false} title="Event diagnostics" actions={<Button size="sm" variant="ghost" icon={<Stethoscope className="h-3.5 w-3.5" />} onClick={reload}>Re-check</Button>}>
      {error ? <ErrorState message={error} onRetry={reload} /> : !data ? <div className="p-5"><LoadingBlock rows={6} /></div> : (
        <div className="divide-y divide-line">{data.items.map((i: any) => <div key={i.name} className="flex items-start justify-between gap-4 px-5 py-3.5"><div><div className="text-sm font-medium">{i.name}</div><div className="text-xs text-muted">{i.detail}</div></div><StatusPill status={i.status} /></div>)}</div>
      )}
    </Card>
  );
}

function Campaigns({ data: meta }: { data: any }) {
  const [r, setR] = useState<Range>({ range: "30d" });
  const [refresh, setRefresh] = useState(0);
  const { data, error, loading, reload } = useApi(`/meta/campaigns?${rangeQuery(r)}${refresh ? "&refresh=1" : ""}`, [refresh]);
  const rows = data?.rows || [];
  const cur = rows[0]?.currency || "INR";
  const sum = (k: string) => rows.reduce((s: number, x: any) => s + (x[k] || 0), 0);
  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <RangePicker value={r} onChange={setR} />
        <div className="flex gap-2"><Button icon={<RefreshCw className="h-4 w-4" />} onClick={() => setRefresh((n) => n + 1)}>Refresh from Meta</Button><CsvButton href={`/api/admin/meta/campaigns?${rangeQuery(r)}&format=csv`} /></div>
      </div>
      {error ? <Card><ErrorState message={error} onRetry={reload} /></Card> : loading && !data ? <Card><LoadingBlock rows={5} /></Card> : data.status !== "ok" ? (
        <Card><Empty icon={<Plug className="h-5 w-5" />} title={data.status === "error" ? "Meta returned an error" : "Campaign reporting is not connected"}>{data.message}</Empty></Card>
      ) : (
        <>
          <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
            {[["Spend", fmtMoney(sum("spend"), cur)], ["Impressions", fmtNum(sum("impressions"))], ["Clicks", fmtNum(sum("clicks"))], ["Installs reported by Meta", rows.some((x: any) => x.meta_reported_installs !== null) ? fmtNum(sum("meta_reported_installs")) : "—"]].map(([l, v]) => (
              <div key={l} className="rounded-2xl border border-line bg-surface p-5"><div className="text-xs text-muted">{l}</div><div className="num mt-2 text-2xl font-semibold">{v}</div></div>
            ))}
          </div>
          <Card padded={false} title="Campaigns" description={`Ad account act_${meta.config.ad_account_id} · ${data.cached ? "cached" : "fresh"} · ${fmtAgo(data.fetched_at)}`}>
            <Table head={["Campaign", "Objective", "Spend", "Impr.", "Reach", "Clicks", "CTR", "CPC", "CPM", "Installs (Meta)"]} empty={!rows.length && <Empty title="No campaign delivery in this period" />}>
              {rows.map((x: any) => (
                <tr key={x.campaign_id} className="hover:bg-raised/40">
                  <Td><div className="font-medium">{x.campaign_name}</div><div className="font-mono text-[11px] text-muted">{x.campaign_id}</div></Td><Td className="text-xs text-muted">{x.objective || "—"}</Td>
                  <Td className="num">{fmtMoney(x.spend, x.currency || cur)}</Td><Td className="num">{fmtNum(x.impressions)}</Td><Td className="num">{fmtNum(x.reach)}</Td><Td className="num">{fmtNum(x.clicks)}</Td>
                  <Td className="num">{fmtPct(x.ctr, true)}</Td><Td className="num">{fmtMoney(x.cpc, x.currency || cur)}</Td><Td className="num">{fmtMoney(x.cpm, x.currency || cur)}</Td><Td className="num">{fmtNum(x.meta_reported_installs)}</Td>
                </tr>
              ))}
            </Table>
            <div className="px-5 pb-4"><SourceNote>{data.source}. Installs are Meta's attributed count, not ReelHome's. Read only: this dashboard cannot create, pause or edit ads.</SourceNote></div>
          </Card>
        </>
      )}
    </div>
  );
}
