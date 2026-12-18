"use server";

import { revalidatePath } from "next/cache";
import { redirect } from "next/navigation";
import { requireAdmin } from "@/lib/admin";
import { createClient } from "@/lib/supabase/server";

function text(form: FormData, name: string) {
  return String(form.get(name) ?? "").trim();
}

function int(form: FormData, name: string, fallback: number, min: number, max: number) {
  const n = Number.parseInt(text(form, name), 10);
  if (Number.isNaN(n)) return fallback;
  return Math.min(max, Math.max(min, n));
}

export async function signOut() {
  const supabase = await createClient();
  await supabase.auth.signOut();
  redirect("/login");
}

// ----------------------------------------------------------------- banners
export async function createBanner(form: FormData) {
  const { supabase } = await requireAdmin();
  const title = text(form, "title");
  if (!title) return;
  await supabase.from("banners").insert({
    title,
    subtitle: text(form, "subtitle") || null,
    image_url: text(form, "image_url") || null,
    title_key: text(form, "title_key") || null,
    sort_order: int(form, "sort_order", 0, -1000, 1000),
    starts_at: text(form, "starts_at") || null,
    ends_at: text(form, "ends_at") || null
  });
  revalidatePath("/banners");
}

export async function toggleBanner(form: FormData) {
  const { supabase } = await requireAdmin();
  await supabase.from("banners").update({ active: text(form, "active") !== "true" }).eq("id", text(form, "id"));
  revalidatePath("/banners");
}

export async function deleteBanner(form: FormData) {
  const { supabase } = await requireAdmin();
  await supabase.from("banners").delete().eq("id", text(form, "id"));
  revalidatePath("/banners");
}

// ------------------------------------------------------------- collections
export async function createCollection(form: FormData) {
  const { supabase } = await requireAdmin();
  const name = text(form, "name");
  if (!name) return;
  const keys = text(form, "title_keys").split(/[\s,]+/).filter((k) => /^(movie|tv):\d+$/.test(k));
  await supabase.from("featured_collections").insert({
    name,
    description: text(form, "description") || null,
    title_keys: keys,
    sort_order: int(form, "sort_order", 0, -1000, 1000)
  });
  revalidatePath("/collections");
}

export async function toggleCollection(form: FormData) {
  const { supabase } = await requireAdmin();
  await supabase.from("featured_collections").update({ active: text(form, "active") !== "true" }).eq("id", text(form, "id"));
  revalidatePath("/collections");
}

export async function deleteCollection(form: FormData) {
  const { supabase } = await requireAdmin();
  await supabase.from("featured_collections").delete().eq("id", text(form, "id"));
  revalidatePath("/collections");
}

// -------------------------------------------------------------- ad policy
export async function saveAdPolicy(form: FormData) {
  const { supabase } = await requireAdmin();
  const value = {
    native_every_rows: int(form, "native_every_rows", 4, 2, 20),
    interstitial_every_details: int(form, "interstitial_every_details", 4, 2, 50),
    interstitial_min_interval_seconds: int(form, "interstitial_min_interval_seconds", 240, 60, 3600),
    max_interstitials_per_session: int(form, "max_interstitials_per_session", 3, 0, 10),
    rewarded_ad_free_minutes: int(form, "rewarded_ad_free_minutes", 120, 15, 1440)
  };
  await supabase.from("app_configuration").upsert({ key: "ad_policy", value, is_public: true, updated_at: new Date().toISOString() });
  revalidatePath("/ads");
}

// ------------------------------------------------------- app configuration
export async function saveConfig(form: FormData) {
  const { supabase } = await requireAdmin();
  const key = text(form, "key");
  if (!/^[a-z0-9_]{2,64}$/.test(key)) redirect("/config?error=bad_key");
  let value: unknown;
  try {
    value = JSON.parse(text(form, "value") || "null");
  } catch {
    redirect("/config?error=bad_json");
  }
  await supabase.from("app_configuration").upsert({
    key,
    value,
    is_public: form.get("is_public") === "on",
    updated_at: new Date().toISOString()
  });
  revalidatePath("/config");
}

export async function deleteConfig(form: FormData) {
  const { supabase } = await requireAdmin();
  const key = text(form, "key");
  if (key === "ad_policy") return; // the app depends on this key
  await supabase.from("app_configuration").delete().eq("key", key);
  revalidatePath("/config");
}

// ---------------------------------------------------------- notifications
export async function createNotification(form: FormData) {
  const { supabase } = await requireAdmin();
  const title = text(form, "title");
  const body = text(form, "body");
  if (!title || !body) return;
  await supabase.from("admin_notifications").insert({
    title: title.slice(0, 80),
    body: body.slice(0, 240),
    title_key: text(form, "title_key") || null,
    topic: text(form, "topic") || "personalized",
    scheduled_at: text(form, "scheduled_at") || null
  });
  revalidatePath("/notifications");
}

export async function setNotificationStatus(form: FormData) {
  const { supabase } = await requireAdmin();
  const status = text(form, "status");
  if (!["draft", "queued", "cancelled"].includes(status)) return;
  await supabase.from("admin_notifications").update({ status }).eq("id", text(form, "id"));
  revalidatePath("/notifications");
}
