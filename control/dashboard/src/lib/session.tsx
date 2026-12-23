import { createContext, useContext } from "react";
import { FIXTURES } from "./api";
export type Me = { email: string; role: "OWNER" | "ADMINISTRATOR" | "MARKETING_MANAGER" | "VIEWER"; permissions: string[]; environment: string; logout_url: string };
export const SessionCtx = createContext<Me | null>(null);
export const useMe = () => useContext(SessionCtx)!;
export const useCan = () => { const me = useMe(); return (p: string) => me.permissions.includes("*") || me.permissions.includes(p); };
export const ROLE_LABEL: Record<string, string> = { OWNER: "Owner", ADMINISTRATOR: "Administrator", MARKETING_MANAGER: "Marketing manager", VIEWER: "Viewer" };

const PANEL_HOST = "reelhome-panel.help-raxmon.workers.dev";
/** Password sign-in lives at /login on the panel host; the other host uses Cloudflare Access. */
export function goToSignIn() {
  if (FIXTURES) { location.assign("/"); return; }
  if (location.hostname === PANEL_HOST) location.assign("/login");
  else location.reload();
}

/** Signs out with the method that matches how this page was opened. */
export function signOut(me: Me) {
  if (FIXTURES) { sessionStorage.clear(); location.assign("/?signed-out=1"); return; }
  if (me.logout_url === "/logout") {
    // The panel expects a same-origin form POST, which ends the session and returns to /login.
    const f = document.createElement("form");
    f.method = "post"; f.action = "/logout";
    document.body.appendChild(f); f.submit();
    return;
  }
  location.assign(me.logout_url || "/cdn-cgi/access/logout");
}
