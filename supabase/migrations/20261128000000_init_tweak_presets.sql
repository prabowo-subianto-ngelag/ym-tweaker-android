-- Initial schema for YM Tweaker Retro.
-- Matches Models.kt: Profile / TweakPreset / NewTweakPreset / TweakConfig.

-- Profil akun: login pakai username + password (tanpa email/HP di layar).
-- Email di dalam Supabase Auth bersifat buatan: username@ymtweaker.local.
create table if not exists public.ymtweaker_profiles (
    id           uuid primary key references auth.users (id) on delete cascade,
    username     text not null unique,
    display_name text,
    created_at   timestamptz not null default now(),
    constraint ymtweaker_profiles_username_chk
        check (username ~ '^[a-z0-9._]{3,20}$')
);

alter table public.ymtweaker_profiles enable row level security;

drop policy if exists "Profiles: read own" on public.ymtweaker_profiles;
create policy "Profiles: read own"
    on public.ymtweaker_profiles
    for select
    using (auth.uid() = id);

drop policy if exists "Profiles: insert own" on public.ymtweaker_profiles;
create policy "Profiles: insert own"
    on public.ymtweaker_profiles
    for insert
    with check (auth.uid() = id);

drop policy if exists "Profiles: update own" on public.ymtweaker_profiles;
create policy "Profiles: update own"
    on public.ymtweaker_profiles
    for update
    using (auth.uid() = id);

create table if not exists public.tweak_presets (
    id          bigint generated always as identity primary key,
    user_id     uuid not null references auth.users (id) on delete cascade,
    name        text not null,
    description text,
    config      jsonb not null,
    is_public   boolean not null default false,
    created_at  timestamptz not null default now()
);

create index if not exists tweak_presets_user_id_idx
    on public.tweak_presets (user_id);

-- Row Level Security: a user manages only their own presets.
alter table public.tweak_presets enable row level security;

drop policy if exists "Presets: read own or public" on public.tweak_presets;
create policy "Presets: read own or public"
    on public.tweak_presets
    for select
    using (auth.uid() = user_id or is_public = true);

drop policy if exists "Presets: insert own" on public.tweak_presets;
create policy "Presets: insert own"
    on public.tweak_presets
    for insert
    with check (auth.uid() = user_id);

drop policy if exists "Presets: update own" on public.tweak_presets;
create policy "Presets: update own"
    on public.tweak_presets
    for update
    using (auth.uid() = user_id);

drop policy if exists "Presets: delete own" on public.tweak_presets;
create policy "Presets: delete own"
    on public.tweak_presets
    for delete
    using (auth.uid() = user_id);
