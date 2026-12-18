-- ReelHome database schema (Supabase / PostgreSQL)
-- Run in the Supabase SQL editor, or with `supabase db push`.
-- Every user table is owner-only via row-level security.
-- The app never uploads the installed-app list or launcher layout.

create extension if not exists pgcrypto;

-- ---------------------------------------------------------------------------
-- Admins and helper
-- ---------------------------------------------------------------------------
create table public.admins (
  user_id uuid primary key references auth.users (id) on delete cascade,
  created_at timestamptz not null default now()
);

create or replace function public.is_admin()
returns boolean
language sql
stable
security definer
set search_path = public
as $$
  select exists (select 1 from public.admins where user_id = auth.uid());
$$;

-- ---------------------------------------------------------------------------
-- Profiles (one per auth user, created automatically)
-- ---------------------------------------------------------------------------
create table public.profiles (
  id uuid primary key references auth.users (id) on delete cascade,
  display_name text,
  is_guest boolean not null default true,
  created_at timestamptz not null default now(),
  last_seen_at timestamptz not null default now()
);

create or replace function public.handle_new_user()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
  insert into public.profiles (id, is_guest)
  values (new.id, coalesce(new.is_anonymous, true))
  on conflict (id) do nothing;
  return new;
end;
$$;

create trigger on_auth_user_created
  after insert on auth.users
  for each row execute function public.handle_new_user();

-- ---------------------------------------------------------------------------
-- Per-user data (owner-only)
-- ---------------------------------------------------------------------------
create table public.user_preferences (
  user_id uuid primary key references auth.users (id) on delete cascade,
  answers jsonb not null default '{}'::jsonb,
  updated_at timestamptz not null default now()
);

create table public.favourite_movies (
  user_id uuid not null references auth.users (id) on delete cascade,
  title_key text not null,
  title jsonb,
  created_at timestamptz not null default now(),
  primary key (user_id, title_key)
);

create table public.favourite_actors (
  user_id uuid not null references auth.users (id) on delete cascade,
  person_id bigint not null,
  name text,
  created_at timestamptz not null default now(),
  primary key (user_id, person_id)
);

create table public.favourite_directors (
  user_id uuid not null references auth.users (id) on delete cascade,
  person_id bigint not null,
  name text,
  created_at timestamptz not null default now(),
  primary key (user_id, person_id)
);

create table public.watchlists (
  user_id uuid not null references auth.users (id) on delete cascade,
  title_key text not null,
  title jsonb not null,
  added_at timestamptz not null default now(),
  primary key (user_id, title_key)
);

create table public.viewing_history (
  id bigint generated always as identity primary key,
  user_id uuid not null references auth.users (id) on delete cascade,
  title_key text not null,
  viewed_at timestamptz not null default now()
);
create index viewing_history_user_time on public.viewing_history (user_id, viewed_at desc);

create table public.movie_ratings (
  user_id uuid not null references auth.users (id) on delete cascade,
  title_key text not null,
  reaction text check (reaction in ('like', 'dislike')),
  watched boolean not null default false,
  updated_at timestamptz not null default now(),
  primary key (user_id, title_key)
);

create table public.recommendations (
  user_id uuid not null references auth.users (id) on delete cascade,
  title_key text not null,
  score numeric not null,
  reason text,
  created_at timestamptz not null default now(),
  primary key (user_id, title_key)
);

create table public.notification_preferences (
  user_id uuid primary key references auth.users (id) on delete cascade,
  enabled boolean not null default false,
  topics text[] not null default '{}',
  updated_at timestamptz not null default now()
);

-- Written by a trusted server (service role) after verifying a Play purchase.
create table public.subscriptions (
  purchase_token text primary key,
  user_id uuid references auth.users (id) on delete set null,
  product_id text not null,
  status text not null check (status in ('active', 'grace', 'on_hold', 'cancelled', 'expired')),
  expires_at timestamptz,
  updated_at timestamptz not null default now()
);

-- ---------------------------------------------------------------------------
-- Shared catalogue caches (readable by everyone, written by admins/server)
-- ---------------------------------------------------------------------------
create table public.movie_cache (
  tmdb_id bigint primary key,
  data jsonb not null,
  fetched_at timestamptz not null default now()
);

create table public.tv_series_cache (
  tmdb_id bigint primary key,
  data jsonb not null,
  fetched_at timestamptz not null default now()
);

create table public.provider_availability (
  title_key text not null,
  region text not null default 'IN',
  data jsonb not null,
  fetched_at timestamptz not null default now(),
  primary key (title_key, region)
);

-- ---------------------------------------------------------------------------
-- Admin-managed content and configuration
-- ---------------------------------------------------------------------------
create table public.banners (
  id uuid primary key default gen_random_uuid(),
  title text not null,
  subtitle text,
  image_url text,
  title_key text,
  sort_order int not null default 0,
  active boolean not null default true,
  starts_at timestamptz,
  ends_at timestamptz,
  created_at timestamptz not null default now()
);

create table public.featured_collections (
  id uuid primary key default gen_random_uuid(),
  name text not null,
  description text,
  title_keys text[] not null default '{}',
  sort_order int not null default 0,
  active boolean not null default true,
  created_at timestamptz not null default now()
);

create table public.app_configuration (
  key text primary key,
  value jsonb not null,
  is_public boolean not null default false,
  updated_at timestamptz not null default now()
);

-- Notifications drafted in the dashboard. Delivery needs FCM (not configured yet).
create table public.admin_notifications (
  id uuid primary key default gen_random_uuid(),
  title text not null,
  body text not null,
  title_key text,
  topic text not null default 'personalized',
  status text not null default 'draft' check (status in ('draft', 'queued', 'sent', 'cancelled')),
  scheduled_at timestamptz,
  created_at timestamptz not null default now()
);

-- Default ad frequency limits; the app reads this key without signing in.
insert into public.app_configuration (key, value, is_public) values (
  'ad_policy',
  '{"native_every_rows": 4, "interstitial_every_details": 4, "interstitial_min_interval_seconds": 240, "max_interstitials_per_session": 3, "rewarded_ad_free_minutes": 120}'::jsonb,
  true
) on conflict (key) do nothing;

-- ---------------------------------------------------------------------------
-- Row-level security
-- ---------------------------------------------------------------------------
alter table public.admins enable row level security;
alter table public.profiles enable row level security;
alter table public.user_preferences enable row level security;
alter table public.favourite_movies enable row level security;
alter table public.favourite_actors enable row level security;
alter table public.favourite_directors enable row level security;
alter table public.watchlists enable row level security;
alter table public.viewing_history enable row level security;
alter table public.movie_ratings enable row level security;
alter table public.recommendations enable row level security;
alter table public.notification_preferences enable row level security;
alter table public.subscriptions enable row level security;
alter table public.movie_cache enable row level security;
alter table public.tv_series_cache enable row level security;
alter table public.provider_availability enable row level security;
alter table public.banners enable row level security;
alter table public.featured_collections enable row level security;
alter table public.app_configuration enable row level security;
alter table public.admin_notifications enable row level security;

-- Admins table: a user can see their own row; admins see all. Rows are added by hand in SQL.
create policy admins_read on public.admins for select to authenticated
  using (user_id = auth.uid() or public.is_admin());

-- Profiles: owner, plus admins can read for statistics.
create policy profiles_owner on public.profiles for all to authenticated
  using (id = auth.uid()) with check (id = auth.uid());
create policy profiles_admin_read on public.profiles for select to authenticated
  using (public.is_admin());

-- Owner-only user tables.
create policy user_preferences_owner on public.user_preferences for all to authenticated
  using (user_id = auth.uid()) with check (user_id = auth.uid());
create policy favourite_movies_owner on public.favourite_movies for all to authenticated
  using (user_id = auth.uid()) with check (user_id = auth.uid());
create policy favourite_actors_owner on public.favourite_actors for all to authenticated
  using (user_id = auth.uid()) with check (user_id = auth.uid());
create policy favourite_directors_owner on public.favourite_directors for all to authenticated
  using (user_id = auth.uid()) with check (user_id = auth.uid());
create policy watchlists_owner on public.watchlists for all to authenticated
  using (user_id = auth.uid()) with check (user_id = auth.uid());
create policy viewing_history_owner on public.viewing_history for all to authenticated
  using (user_id = auth.uid()) with check (user_id = auth.uid());
create policy movie_ratings_owner on public.movie_ratings for all to authenticated
  using (user_id = auth.uid()) with check (user_id = auth.uid());
create policy recommendations_owner on public.recommendations for all to authenticated
  using (user_id = auth.uid()) with check (user_id = auth.uid());
create policy notification_preferences_owner on public.notification_preferences for all to authenticated
  using (user_id = auth.uid()) with check (user_id = auth.uid());

-- Subscriptions: users read their own; only the service role (bypasses RLS) writes.
create policy subscriptions_owner_read on public.subscriptions for select to authenticated
  using (user_id = auth.uid() or public.is_admin());

-- Shared caches: anyone can read; admins write.
create policy movie_cache_read on public.movie_cache for select to anon, authenticated using (true);
create policy movie_cache_admin on public.movie_cache for all to authenticated
  using (public.is_admin()) with check (public.is_admin());
create policy tv_cache_read on public.tv_series_cache for select to anon, authenticated using (true);
create policy tv_cache_admin on public.tv_series_cache for all to authenticated
  using (public.is_admin()) with check (public.is_admin());
create policy providers_read on public.provider_availability for select to anon, authenticated using (true);
create policy providers_admin on public.provider_availability for all to authenticated
  using (public.is_admin()) with check (public.is_admin());

-- Banners and collections: active ones are public; admins manage all.
create policy banners_public on public.banners for select to anon, authenticated
  using (active and (starts_at is null or starts_at <= now()) and (ends_at is null or ends_at > now()));
create policy banners_admin on public.banners for all to authenticated
  using (public.is_admin()) with check (public.is_admin());
create policy collections_public on public.featured_collections for select to anon, authenticated
  using (active);
create policy collections_admin on public.featured_collections for all to authenticated
  using (public.is_admin()) with check (public.is_admin());

-- Configuration: public keys readable by anyone; admins manage all.
create policy config_public on public.app_configuration for select to anon, authenticated
  using (is_public);
create policy config_admin on public.app_configuration for all to authenticated
  using (public.is_admin()) with check (public.is_admin());

create policy admin_notifications_admin on public.admin_notifications for all to authenticated
  using (public.is_admin()) with check (public.is_admin());

-- ---------------------------------------------------------------------------
-- RPCs
-- ---------------------------------------------------------------------------

-- Called from the app's "Delete my account and data". Cascades to every user table.
create or replace function public.delete_my_account()
returns void
language plpgsql
security definer
set search_path = public, auth
as $$
begin
  if auth.uid() is null then
    raise exception 'not signed in';
  end if;
  delete from auth.users where id = auth.uid();
end;
$$;

revoke all on function public.delete_my_account() from public, anon;
grant execute on function public.delete_my_account() to authenticated;

-- Dashboard statistics. Aggregates only; no personal data leaves this function.
create or replace function public.admin_stats()
returns jsonb
language plpgsql
stable
security definer
set search_path = public
as $$
declare
  result jsonb;
begin
  if not public.is_admin() then
    raise exception 'admins only';
  end if;
  select jsonb_build_object(
    'users_total', (select count(*) from public.profiles),
    'guests', (select count(*) from public.profiles where is_guest),
    'active_7d', (select count(*) from public.user_preferences where updated_at > now() - interval '7 days'),
    'active_30d', (select count(*) from public.user_preferences where updated_at > now() - interval '30 days'),
    'watchlist_items', (select count(*) from public.watchlists),
    'subscriptions_active', (select count(*) from public.subscriptions where status in ('active', 'grace')),
    'subscriptions_total', (select count(*) from public.subscriptions),
    'banners_active', (select count(*) from public.banners where active),
    'collections_active', (select count(*) from public.featured_collections where active)
  ) into result;
  return result;
end;
$$;

revoke all on function public.admin_stats() from public, anon;
grant execute on function public.admin_stats() to authenticated;
