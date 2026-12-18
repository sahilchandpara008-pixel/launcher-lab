# ReelHome backend (Supabase)

`supabase/migrations/20261218000000_init.sql` creates every table from the spec with
row-level security, the `delete_my_account()` and `admin_stats()` functions, and the
default `ad_policy` configuration the app reads.

## Apply
- Supabase dashboard: SQL editor > paste the file > Run, or
- CLI: `supabase link --project-ref <ref>` then `supabase db push`.

## Required project settings
- Authentication > Sign In / Providers > **Allow anonymous sign-ins: on** (guest sync).
- Add the first admin: create a user under Authentication > Users, then
  `insert into public.admins (user_id) values ('<user id>');`

See ../docs/DATABASE.md for the table reference.
