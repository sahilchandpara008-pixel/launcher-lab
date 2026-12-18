# ReelHome admin dashboard

Next.js 14 (App Router) + Supabase. Admin-only: every page and server action
checks the signed-in user against the `admins` table on the server, and the
database's row-level security enforces the same rule again.

## Setup
1. Apply `../backend/supabase/migrations/*.sql` to your Supabase project.
2. Create an admin user in Supabase (Authentication > Users > Add user, email + password).
3. In the SQL editor: `insert into public.admins (user_id) values ('<that user id>');`
4. `cp .env.example .env.local` and fill in the URL and anon key.
5. `npm install` then `npm run dev` (local) or deploy to Vercel with the same env vars.

## Pages
Overview (user statistics, active users, Premium, API health) · Banners · Collections ·
Ad frequency (writes `app_configuration.ad_policy`, read by the app) · App configuration ·
Notifications (drafts/queue; delivery needs FCM).
