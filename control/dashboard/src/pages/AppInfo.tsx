import { useEffect, useState } from "react";
import { Save } from "lucide-react";
import { api, errorText } from "../lib/api";
import { useApi } from "../lib/hooks";
import { useCan } from "../lib/session";
import { fmtTime } from "../lib/format";
import { Button, Card, ErrorState, Field, Input, KV, LoadingBlock, Mono, Notice, PageHeader, Select, SourceNote, StatusPill, useToast } from "../components/ui";

export function AppInfo() {
  const { data, error, loading, reload } = useApi("/settings/app_info");
  const v = data?.value;
  return (
    <>
      <PageHeader eyebrow="Application" title="App Information" description="Facts about the ReelHome Android app and its public pages. Version details are edited on Release Information." />
      {error ? <Card><ErrorState message={error} onRetry={reload} /></Card> : loading || !v ? <Card><LoadingBlock rows={6} /></Card> : (
        <div className="grid gap-6 lg:grid-cols-2">
          <Card title="App">
            <KV items={[["Name", v.app_name], ["Package", <Mono key="p" copy>{v.package}</Mono>], ["Price", "Free, supported by AdMob ads"], ["Accounts", "No sign-in. Watchlist and settings stay on the device."], ["Play Store listing", <a key="s" className="text-coral underline" href={v.store_url} target="_blank" rel="noreferrer noopener">{v.store_url}</a>], ["Listing status", <StatusPill key="st" status={v.store_status === "production" ? "ok" : "pending"} label={v.store_status.replace(/_/g, " ")} />]]} />
            <SourceNote>The listing is not claimed as published unless you set the status to production on Release Information.</SourceNote>
          </Card>
          <Card title="Public pages and services">
            <KV items={[["Website", <a key="w" className="text-coral underline" href={v.website} target="_blank" rel="noreferrer noopener">{v.website}</a>], ["Privacy policy", <a key="pp" className="text-coral underline" href={v.privacy_url} target="_blank" rel="noreferrer noopener">{v.privacy_url}</a>], ["Support email", v.support_email], ["Movie data", v.movie_api], ["Android API", "https://reelhome-control.help-raxmon.workers.dev/api/v1/android"]]} />
          </Card>
        </div>
      )}
    </>
  );
}

export function ReleaseInfo() {
  const can = useCan();
  const toast = useToast();
  const { data, error, loading, reload } = useApi("/settings/app_info");
  const [v, setV] = useState<any>(null);
  useEffect(() => { if (data) setV(data.value); }, [data]);
  const save = async () => { try { await api.put("/settings/app_info", { value: { current_version_name: v.current_version_name, current_version_code: Number(v.current_version_code), min_event_version_code: Number(v.min_event_version_code), store_status: v.store_status } }); toast.ok("Release information saved."); reload(); } catch (e) { toast.error(errorText(e)); } };
  return (
    <>
      <PageHeader eyebrow="Application" title="Release Information" description="Record the version that is live and which versions may send events. Builds are made by Codex; this page never creates an Android build." />
      {error ? <Card><ErrorState message={error} onRetry={reload} /></Card> : loading || !v ? <Card><LoadingBlock rows={5} /></Card> : (
        <div className="grid gap-6 lg:grid-cols-3">
          <Card className="lg:col-span-2" title="Current release">
            <div className="grid gap-4 sm:grid-cols-2">
              <Field label="Version name"><Input disabled={!can("config.edit")} value={v.current_version_name} onChange={(e) => setV({ ...v, current_version_name: e.target.value })} /></Field>
              <Field label="Version code"><Input type="number" disabled={!can("config.edit")} value={v.current_version_code} onChange={(e) => setV({ ...v, current_version_code: e.target.value })} /></Field>
              <Field label="Lowest version code allowed to send events" hint="Events from older builds are refused with 403."><Input type="number" disabled={!can("config.edit")} value={v.min_event_version_code} onChange={(e) => setV({ ...v, min_event_version_code: e.target.value })} /></Field>
              <Field label="Google Play status" hint="Set only what Play Console shows.">
                <Select disabled={!can("config.edit")} className="w-full" value={v.store_status} onChange={(s) => setV({ ...v, store_status: s })} options={[{ value: "not_verified", label: "Not verified" }, { value: "internal_testing", label: "Internal testing" }, { value: "closed_testing", label: "Closed testing" }, { value: "open_testing", label: "Open testing" }, { value: "production", label: "Production (public)" }]} />
              </Field>
            </div>
            <div className="mt-5"><Button variant="primary" icon={<Save className="h-4 w-4" />} disabled={!can("config.edit")} onClick={save}>Save</Button></div>
            <SourceNote>Saved {fmtTime(data.value?.updated_at)} · D1 settings.app_info</SourceNote>
          </Card>
          <Card title="Version 18 facts">
            <div className="space-y-3 text-sm text-muted">
              <p>Reads <code>/api/v1/android/config</code> on foreground, at most once a minute, and keeps ad settings for 24 hours.</p>
              <p>Sends first-party events only after the user agrees, and only for events in <code>analytics_events</code>.</p>
              <p>Includes the Meta SDK. Requires opt-in and published event names.</p>
            </div>
            <div className="mt-4"><Notice>Need something new in the app? See the Codex contract in ANDROID_API_CONTRACT.md.</Notice></div>
          </Card>
        </div>
      )}
    </>
  );
}
