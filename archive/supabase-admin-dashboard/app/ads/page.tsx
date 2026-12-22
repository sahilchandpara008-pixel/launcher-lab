import { Shell } from "@/components/Shell";
import { requireAdmin } from "@/lib/admin";
import { saveAdPolicy } from "@/app/actions";

export const dynamic = "force-dynamic";

type Policy = {
  native_every_rows?: number;
  interstitial_every_details?: number;
  interstitial_min_interval_seconds?: number;
  max_interstitials_per_session?: number;
  rewarded_ad_free_minutes?: number;
};

export default async function Ads() {
  const { supabase } = await requireAdmin();
  const { data } = await supabase.from("app_configuration").select("value").eq("key", "ad_policy").maybeSingle();
  const p = (data?.value ?? {}) as Policy;
  return (
    <Shell>
      <h1>Ad frequency</h1>
      <div className="notice">
        These limits reach the app on its next launch. Ads never appear on the home screen, at app start-up,
        over other apps or tied to the launcher choice; those rules are in the app itself and can't be changed here.
      </div>
      <form className="stack" action={saveAdPolicy}>
        <label>Native ad after every N movie rows (2-20)<input name="native_every_rows" type="number" min={2} max={20} defaultValue={p.native_every_rows ?? 4} /></label>
        <label>Interstitial at most every N title pages (2-50)<input name="interstitial_every_details" type="number" min={2} max={50} defaultValue={p.interstitial_every_details ?? 4} /></label>
        <label>Minimum seconds between interstitials (60-3600)<input name="interstitial_min_interval_seconds" type="number" min={60} max={3600} defaultValue={p.interstitial_min_interval_seconds ?? 240} /></label>
        <label>Max interstitials per session (0-10)<input name="max_interstitials_per_session" type="number" min={0} max={10} defaultValue={p.max_interstitials_per_session ?? 3} /></label>
        <label>Ad-free minutes earned from a rewarded ad (15-1440)<input name="rewarded_ad_free_minutes" type="number" min={15} max={1440} defaultValue={p.rewarded_ad_free_minutes ?? 120} /></label>
        <button>Save</button>
      </form>
    </Shell>
  );
}
