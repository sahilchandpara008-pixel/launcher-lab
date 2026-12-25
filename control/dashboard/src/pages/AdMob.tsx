import { useEffect, useMemo, useState } from "react";
import { useSearchParams } from "react-router-dom";
import { Coins, ExternalLink, Link2, RefreshCw, Save, Unplug } from "lucide-react";
import { api, errorText } from "../lib/api";
import { useApi } from "../lib/hooks";
import { useCan } from "../lib/session";
import { fmtAgo, fmtMoney, fmtNum, fmtPct } from "../lib/format";
import { Button, Card, CsvButton, Empty, ErrorState, Field, Input, KV, LoadingBlock, Mono, Notice, PageHeader, Select, SourceNote, Stat, StatusPill, Switch, Table, Td, useConfirm, useToast } from "../components/ui";
import { CredentialRow, type Cred } from "../components/Credentials";
import { RangePicker, rangeQuery, type Range } from "../components/RangePicker";
import { TrendChart, fillDays } from "../components/Charts";
import { AdsEditor } from "../components/ConfigEditor";

export function AdmobOverview() {
  const can = useCan();
  const toast = useToast();
  const confirm = useConfirm();
  const [params] = useSearchParams();
  const { data, error, loading, reload } = useApi("/admob");
  const [clientId, setClientId] = useState("");
  const [r, setR] = useState<Range>({ range: "7d" });
  const [refresh, setRefresh] = useState(0);
  const report = useApi(can("reports.view") && data?.config.reporting_enabled ? `/admob/report?${rangeQuery(r)}${refresh ? "&refresh=1" : ""}` : null, [refresh]);
  useEffect(() => { if (data) setClientId(data.config.oauth_client_id); }, [data]);
  useEffect(() => { const s = params.get("admob"); if (s === "connected") toast.ok("AdMob connected."); if (s === "error") toast.error("AdMob connection failed. See Audit Logs for the reason."); }, [params]);
  const saveClient = async () => { try { await api.put("/admob", { oauth_client_id: clientId }); toast.ok("Client ID saved."); reload(); } catch (e) { toast.error(errorText(e)); } };
  const connect = async () => { try { const r = await api.post("/admob/oauth/start"); window.location.href = r.url; } catch (e) { toast.error(errorText(e)); } };
  const setReporting = async (v: boolean) => { try { await api.put("/admob", { reporting_enabled: v }); reload(); } catch (e) { toast.error(errorText(e)); } };
  const disconnect = async () => { if (!(await confirm({ title: "Disconnect AdMob reporting?", body: "The stored refresh token is deleted. Ads in the app are not affected.", danger: true, confirm: "Disconnect" }))) return; try { await api.post("/admob/disconnect"); toast.ok("Disconnected."); reload(); } catch (e) { toast.error(errorText(e)); } };
  const rows = report.data?.rows || [];
  const cur = report.data?.currency || "USD";
  const totals = useMemo(() => rows.reduce((a: any, x: any) => ({ earnings: a.earnings + (x.earnings || 0), impressions: a.impressions + (x.impressions || 0), requests: a.requests + (x.requests || 0), matched: a.matched + (x.matched || 0), clicks: a.clicks + (x.clicks || 0) }), { earnings: 0, impressions: 0, requests: 0, matched: 0, clicks: 0 }), [rows]);
  const byDay = useMemo(() => { if (!report.data?.range) return []; const m = new Map<string, number>(); for (const x of rows) m.set(x.date, (m.get(x.date) || 0) + (x.impressions || 0)); return fillDays([...m].map(([day, n]) => ({ day, n })), report.data.range.from, report.data.range.to); }, [rows, report.data]);
  const refreshToken = data?.credentials.find((c: Cred) => c.id === "admob.refresh_token");
  return (
    <>
      <PageHeader eyebrow="Monetisation" title="AdMob Overview" description="Earnings and delivery come only from the official AdMob Reporting API after you connect with Google OAuth. Without it, nothing is shown — never estimates."
        actions={<a href="https://apps.admob.com" target="_blank" rel="noreferrer noopener" className="focus-ring inline-flex h-10 items-center gap-2 rounded-xl border border-line bg-raised px-4 text-sm font-medium hover:bg-line/60"><ExternalLink className="h-4 w-4" />Open AdMob</a>} />
      {error ? <Card><ErrorState message={error} onRetry={reload} /></Card> : loading && !data ? <Card><LoadingBlock rows={6} /></Card> : data && (
        <div className="space-y-6">
          {!can("reports.view") ? <Card><Empty title="AdMob reports require reporting access" /></Card> : data.config.reporting_enabled && refreshToken?.set ? (
            <>
              <div className="flex flex-wrap items-center justify-between gap-3"><RangePicker value={r} onChange={setR} /><div className="flex gap-2"><Button icon={<RefreshCw className="h-4 w-4" />} onClick={() => setRefresh((n) => n + 1)}>Refresh</Button><CsvButton href={`/api/admin/admob/report?${rangeQuery(r)}&format=csv`} /></div></div>
              {report.error ? <Card><ErrorState message={report.error} onRetry={report.reload} /></Card> : report.loading && !report.data ? <Card><LoadingBlock rows={4} /></Card> : report.data?.status !== "ok" ? <Card><Empty title="AdMob report unavailable">{report.data?.message}</Empty></Card> : (
                <>
                  <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
                    <Stat tone="accent" label="Estimated earnings" value={fmtMoney(totals.earnings, cur)} hint={report.data.range.label} />
                    <Stat label="Impressions" value={fmtNum(totals.impressions)} />
                    <Stat label="Match rate" value={totals.requests ? fmtPct(totals.matched / totals.requests) : "—"} hint={`${fmtNum(totals.requests)} requests`} />
                    <Stat label="Clicks" value={fmtNum(totals.clicks)} />
                  </div>
                  <Card title="Impressions per day"><TrendChart data={byDay} label="Impressions" /><SourceNote>{report.data.source} · {report.data.cached ? "cached" : "fresh"} {fmtAgo(report.data.fetched_at)}</SourceNote></Card>
                  <Card padded={false} title="By day and ad unit">
                    <Table head={["Date", "Ad unit", "Earnings", "Requests", "Match rate", "Impressions", "Show rate", "CTR", "eCPM"]} empty={!rows.length && <Empty title="No AdMob data for this period" />}>
                      {rows.map((x: any, i: number) => <tr key={i} className="hover:bg-raised/40"><Td>{x.date}</Td><Td>{x.ad_unit_name || x.ad_unit}</Td><Td className="num">{fmtMoney(x.earnings, cur)}</Td><Td className="num">{fmtNum(x.requests)}</Td><Td className="num">{fmtPct(x.match_rate)}</Td><Td className="num">{fmtNum(x.impressions)}</Td><Td className="num">{fmtPct(x.show_rate)}</Td><Td className="num">{fmtPct(x.ctr)}</Td><Td className="num">{fmtMoney(x.rpm, cur)}</Td></tr>)}
                    </Table>
                  </Card>
                </>
              )}
            </>
          ) : (
            <Card><Empty icon={<Coins className="h-5 w-5" />} title="AdMob reporting is not connected">Connect with Google OAuth below. Until then no earnings, impressions or fill rates are shown.</Empty></Card>
          )}
          <div className="grid gap-6 lg:grid-cols-2">
            <Card title="Connect AdMob reporting" description="Read-only access with the admob.report and admob.readonly scopes.">
              <div className="space-y-4">
                <Field label="Google OAuth client ID" hint="Google Cloud Console → APIs & Services → Credentials → OAuth client (Web application).">
                  <div className="flex gap-2"><Input disabled={!can("admob.edit")} value={clientId} onChange={(e) => setClientId(e.target.value)} placeholder="1234-abc.apps.googleusercontent.com" /><Button icon={<Save className="h-4 w-4" />} disabled={!can("admob.edit")} onClick={saveClient}>Save</Button></div>
                </Field>
                <Field label="Authorised redirect URI (add this to the OAuth client)"><Mono copy>{data.redirect_uri}</Mono></Field>
                <div className="space-y-3">{data.credentials.map((c: Cred) => <CredentialRow key={c.id} cred={c} onChange={reload} />)}</div>
                <div className="flex flex-wrap items-center gap-2">
                  {can("*") && <Button variant="primary" icon={<Link2 className="h-4 w-4" />} onClick={connect}>{refreshToken?.set ? "Reconnect AdMob" : "Connect AdMob"}</Button>}
                  {can("*") && refreshToken?.set && <Button variant="danger" icon={<Unplug className="h-4 w-4" />} onClick={disconnect}>Disconnect</Button>}
                </div>
                <div className="flex items-center justify-between gap-4 rounded-xl border border-line p-3"><div><div className="text-sm font-medium">Reporting</div><div className="text-xs text-muted">Read reports when connected</div></div><Switch label="Reporting" checked={data.config.reporting_enabled} disabled={!can("admob.edit")} onChange={setReporting} /></div>
                <Notice tone="warn">If the Google OAuth consent screen is in Testing mode, Google expires the refresh token after 7 days. Publish the consent screen (internal use is fine) to keep the connection.</Notice>
              </div>
            </Card>
            <Card title="Status">
              <KV items={[["Publisher", data.config.publisher_id], ["App", data.config.app_id], ["Reporting connection", <StatusPill key="h" status={data.health?.status || "not_configured"} />], ["Last check", data.health ? `${fmtAgo(data.health.checked_at)} — ${data.health.detail}` : "never"], ["Ads in app", data.ads.enabled ? "On" : "Off (emergency switch)"]]} />
              <SourceNote>{data.test_ads_note}</SourceNote>
            </Card>
          </div>
        </div>
      )}
    </>
  );
}

export function AdUnits() {
  const { data, error, loading, reload } = useApi("/admob");
  const units = data ? [
    { format: "Native", key: "native", id: data.config.ad_units.native, where: "Discovery feed" },
    { format: "Native", key: "native_details", id: data.config.ad_units.native_details, where: "Below the title overview" },
    { format: "Native", key: "native_search", id: data.config.ad_units.native_search, where: "Title search results" },
    { format: "Interstitial", key: "interstitial", id: data.config.ad_units.interstitial, where: "Between title detail pages, never at startup or on the home screen" },
    { format: "Rewarded", key: "rewarded", id: data.config.ad_units.rewarded, where: "Only when the user taps to watch for ad-free time" },
  ] : [];
  return (
    <>
      <PageHeader eyebrow="Monetisation" title="Ad Units" description="Release builds use these IDs. They are read-only here: changing an ad unit needs a new Android build." />
      {error ? <Card><ErrorState message={error} onRetry={reload} /></Card> : loading && !data ? <Card><LoadingBlock /></Card> : data && (
        <div className="space-y-6">
          <Card title="AdMob app"><KV items={[["App ID", <Mono key="a" copy>{data.config.app_id}</Mono>], ["Publisher ID", <Mono key="p" copy>{data.config.publisher_id}</Mono>], ["app-ads.txt line", <Mono key="t" copy>google.com, pub-2912525931713146, DIRECT, f08c47fec0942fa0</Mono>]]} /></Card>
          <Card padded={false} title="Units">
            <Table head={["Format", "Ad unit ID", "Placement", "Remote switch (published)"]}>
              {units.map((u) => <tr key={u.key}><Td className="font-medium">{u.format}</Td><Td><Mono copy>{u.id}</Mono></Td><Td className="text-xs text-muted">{u.where}</Td><Td><StatusPill status={data.ads.enabled && data.ads[u.key] ? "ok" : "disabled"} label={data.ads.enabled && data.ads[u.key] ? "On" : "Off"} /></Td></tr>)}
            </Table>
            <div className="px-5 pb-4"><SourceNote>{data.test_ads_note}</SourceNote></div>
          </Card>
        </div>
      )}
    </>
  );
}

export function AdFrequency() {
  const { data, error, loading, reload } = useApi("/config");
  return (
    <>
      <PageHeader eyebrow="Monetisation" title="Ad Frequency" description="How often ads appear. Saved to the same draft as Remote Configuration; publish to apply." />
      {error ? <Card><ErrorState message={error} onRetry={reload} /></Card> : loading && !data ? <Card><LoadingBlock rows={5} /></Card> : data && <AdsEditor cfg={data} reload={reload} fields="frequency" />}
    </>
  );
}

const CHECKS: [string, string, string][] = [
  ["account_connected", "AdMob account access", "You can sign in to the AdMob account that owns pub-2912525931713146."],
  ["app_approval", "App approval", "AdMob reviews new apps. Until approved, ads may be limited or not served."],
  ["store_linked", "Store listing linked", "Link the app to its Google Play listing in AdMob once the listing is public."],
  ["app_ads_txt", "app-ads.txt verified", "AdMob crawls the developer website from the Play listing for app-ads.txt."],
  ["consent_message", "Consent messages (UMP)", "UMP error 3 means no consent form is published for this app. Publish European regulations and US state messages in Privacy & messaging."],
  ["ad_units", "Ad unit delivery", "\"App not approved\" on native and no-fill on interstitial/rewarded are normal before approval and with low traffic."],
];

export function AdDiagnostics() {
  const can = useCan();
  const toast = useToast();
  const { data, error, loading, reload } = useApi("/settings/admob_checklist");
  const [v, setV] = useState<any>(null);
  useEffect(() => { if (data) setV(data.value); }, [data]);
  const save = async () => { try { await api.put("/settings/admob_checklist", { value: { ...v, last_verified: Math.floor(Date.now() / 1000) } }); toast.ok("Checklist saved."); reload(); } catch (e) { toast.error(errorText(e)); } };
  return (
    <>
      <PageHeader eyebrow="Monetisation" title="Ad Diagnostics" description="A manual checklist. These statuses are what you have confirmed in AdMob yourself; the dashboard does not change Google account settings or publish consent messages." actions={can("admob.edit") && <Button variant="primary" icon={<Save className="h-4 w-4" />} onClick={save}>Save checklist</Button>} />
      {error ? <Card><ErrorState message={error} onRetry={reload} /></Card> : loading || !v ? <Card><LoadingBlock rows={6} /></Card> : (
        <div className="space-y-4">
          {CHECKS.map(([key, title, help]) => (
            <Card key={key}>
              <div className="flex flex-col gap-4 md:flex-row md:items-start">
                <div className="min-w-0 flex-1"><div className="flex items-center gap-2 font-medium">{title}<StatusPill status={v[key]?.status || "unknown"} /></div><p className="mt-1 text-sm text-muted">{help}</p></div>
                <div className="grid w-full gap-2 md:w-96">
                  <Select disabled={!can("admob.edit")} value={v[key]?.status || "unknown"} onChange={(s) => setV({ ...v, [key]: { ...v[key], status: s } })} options={[{ value: "unknown", label: "Not checked" }, { value: "pending", label: "Pending" }, { value: "warning", label: "Needs attention" }, { value: "error", label: "Problem" }, { value: "ok", label: "Confirmed OK" }]} />
                  <Input disabled={!can("admob.edit")} placeholder="Note (what you saw in AdMob)" value={v[key]?.note || ""} onChange={(e) => setV({ ...v, [key]: { ...v[key], note: e.target.value } })} />
                </div>
              </div>
            </Card>
          ))}
          <SourceNote>Last confirmed: {v.last_verified ? fmtAgo(v.last_verified) : "never"}. Stored in D1 settings.admob_checklist.</SourceNote>
        </div>
      )}
    </>
  );
}
