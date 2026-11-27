# Supabase setup

## 1. Create the table

Open the Supabase dashboard → your project → **SQL Editor**, paste the contents of
`migrations/20261128000000_init_tweak_presets.sql`, and run it once.

This creates the `tweak_presets` table and enables Row Level Security (RLS) so each
user can only read/write their own presets.

## 2. Get app credentials

Go to **Settings → API Keys** and copy:

- **Project URL** → `SUPABASE_URL`
- **Publishable key** (anon / public) → `SUPABASE_ANON_KEY`

Paste them in `app/src/main/java/com/ymtweaker/retro/SupabaseClient.kt`.

> Never use the Secret key / `service_role` in the Android app. The publishable key
> is safe to ship in the client, which is why RLS must stay enabled.
