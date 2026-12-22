export interface AdminEnv {
  DB: D1Database;
  ASSETS: Fetcher;
  CONTROL?: Fetcher;            // service binding to reelhome-control (health checks)
  MOVIES?: Fetcher;
  ADMIN_RL?: RateLimit;
  PANEL_VERIFIERS?: string;
  ENVIRONMENT: string;          // "production" | "preview" | "local"
  ACCESS_TEAM_DOMAIN?: string;  // e.g. yourteam.cloudflareaccess.com
  ACCESS_AUD?: string;          // Access application AUD tag
  ACCESS_TEST_JWKS?: string;    // local tests only; ignored unless ENVIRONMENT === "local"
  OWNER_EMAILS?: string;        // comma separated, always OWNER
  CREDENTIALS_KEY?: string;     // secret: base64 32 bytes
  CREDENTIALS_KEY_ID?: string;
  CREDENTIALS_KEY_PREVIOUS?: string;
  CREDENTIALS_KEY_PREVIOUS_ID?: string;
  TMDB_PROXY_URL?: string;
  PUBLIC_API_URL?: string;
  META_GRAPH_BASE?: string;     // tests only (local mock); production uses graph.facebook.com
  GOOGLE_OAUTH_BASE?: string;   // tests only
}

export type Role = "OWNER" | "ADMINISTRATOR" | "MARKETING_MANAGER" | "VIEWER";

export interface Admin {
  email: string;
  role: Role;
  permissions: string[];
}

export const PERMISSIONS: Record<Role, string[]> = {
  OWNER: ["*"],
  ADMINISTRATOR: ["view", "config.edit", "config.publish", "content.edit", "admob.edit", "events.edit", "system.view"],
  MARKETING_MANAGER: ["view", "marketing.edit", "marketing.test", "reports.view"],
  VIEWER: ["view", "reports.view"],
};

export function can(a: Admin, perm: string) {
  return a.permissions.includes("*") || a.permissions.includes(perm);
}
