import { useRef, useState, type ReactNode } from "react";
import { api, ApiError, errorText } from "./api";
import { useCan } from "./session";
import { useConfirm, useToast } from "../components/ui";

export type ChangeLine = { label: string; from: string; to: string };

/** Saves a change to the Android configuration safely: confirm with old and new values, publish against the
 *  revision the person was looking at, never twice at once, and keep their edits if anything fails. */
export function useConfigSave(cfg: any, reload: () => Promise<void> | void) {
  const can = useCan();
  const confirm = useConfirm();
  const toast = useToast();
  const [busy, setBusy] = useState(false);
  const inflight = useRef(false);
  const canPublish = can("config.publish");
  const blockedBy: string | null = cfg?.draft ? cfg.draft_updated_by || "another admin" : null;

  async function save(next: unknown, lines: ChangeLine[], extra?: ReactNode): Promise<boolean> {
    if (inflight.current || !cfg) return false;
    if (blockedBy) { toast.error(`There are unpublished changes from ${blockedBy}. Review them in Settings › Advanced › Raw configuration first.`); return false; }
    const ok = await confirm({
      title: canPublish ? "Publish these changes?" : "Save for review?",
      confirm: canPublish ? "Publish" : "Save for review",
      body: <>
        <ul className="space-y-2">{lines.map((l, i) => <li key={i} className="rounded-xl bg-raised p-3"><div className="text-xs">{l.label}</div><div className="mt-0.5 text-ink"><span className="line-through decoration-1 opacity-70">{l.from}</span> → <b>{l.to}</b></div></li>)}</ul>
        {extra}
        <p>{canPublish ? "Phones pick this up the next time the app opens, within about a minute." : "An administrator needs to publish it before phones see it."}</p>
      </>,
    });
    if (!ok) return false;
    inflight.current = true; setBusy(true);
    let draftSaved = false;
    try {
      await api.put("/config/draft", { config: next });
      draftSaved = true;
      if (canPublish) {
        await api.post("/config/publish", { expected_revision: cfg.published_revision });
        toast.ok("Published.");
      } else toast.ok("Saved for review.");
      await reload();
      return true;
    } catch (e) {
      if (draftSaved && canPublish) await api.del("/config/draft").catch(() => {});
      if (e instanceof ApiError && e.status === 409) toast.error("Someone else changed these settings a moment ago. Your edits are still here. Check them and save again.");
      else toast.error(`Not saved. ${errorText(e)} Your edits are still here.`);
      await Promise.resolve(reload()).catch(() => {});
      return false;
    } finally { inflight.current = false; setBusy(false); }
  }
  return { save, busy, canPublish, blockedBy };
}
