import { expect, it } from "vitest";
import { panelLogin, panelSession } from "../src/admin/panel";
import type { AdminEnv } from "../src/admin/env";

const root = "https://reelhome-panel.help-raxmon.workers.dev";
const env = { PANEL_VERIFIERS:"[]" } as AdminEnv;

it("presents a password form without embedding account information", async () => {
  const page = await panelLogin(new Request(root + "/login"),env);
  expect(page?.headers.get("cache-control")).toBe("no-store");
  const html = await page!.text();
  expect(html).toContain('autocomplete="current-password"');
  expect(html).not.toContain("@gmail.com");
});
it.each(["/login","/logout"])("rejects cross-origin submissions to %s", async route => {
  const req = new Request(root+route,{method:"POST",headers:{origin:"https://other.example"},body:new URLSearchParams()});
  expect((await panelLogin(req,env))?.status).toBe(403);
});
it("requires a session even with a caller-supplied identity header",async () => {
  const req = new Request(root,{headers:{"cf-access-authenticated-user-email":"owner@example.com"}});
  await expect(panelSession(req,env)).rejects.toMatchObject({status:401});
});
it("invalidates sessions when password material rotates",async () => {
  const req = new Request(root,{headers:{cookie:"__Host-rhpanel="+"a".repeat(64)}});
  const db = {prepare:()=>({bind:()=>({first:async()=>({email:"admin@example.com",generation:"old"})})})};
  const rotated = {DB:db,PANEL_VERIFIERS:JSON.stringify([{email:"admin@example.com",salt:"new"}])} as unknown as AdminEnv;
  await expect(panelSession(req,rotated)).rejects.toMatchObject({status:401});
});
