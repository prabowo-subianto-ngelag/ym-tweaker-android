-- Skema chat YM Messenger Retro: profil, percakapan (DM + grup), anggota, dan pesan.
-- Idempotent: aman dijalankan ulang.
-- Dipecah menjadi dua bagian agar mudah ditempel di SQL Editor:
--   Bagian 1: tabel + RLS + index
--   Bagian 2: policy RLS

-- ========== BAGIAN 1: TABEL ==========

create table if not exists public.ymtweaker_profiles (
    id           uuid primary key references auth.users (id) on delete cascade,
    username     text not null unique,
    display_name text,
    created_at   timestamptz not null default now()
);

create table if not exists public.chat_groups (
    id         uuid primary key default gen_random_uuid(),
    name       text,
    type       text not null default 'group' check (type in ('dm', 'group')),
    owner_id   uuid references auth.users (id) on delete cascade,
    created_at timestamptz not null default now()
);

create table if not exists public.group_members (
    group_id  uuid references public.chat_groups (id) on delete cascade,
    user_id   uuid references auth.users (id) on delete cascade,
    joined_at timestamptz not null default now(),
    primary key (group_id, user_id)
);

create table if not exists public.messages (
    id              bigint generated always as identity primary key,
    group_id        uuid not null references public.chat_groups (id) on delete cascade,
    sender_id       uuid not null references auth.users (id) on delete cascade,
    body            text not null default '',
    attachment_url  text,
    attachment_type text,
    created_at      timestamptz not null default now()
);

alter table public.ymtweaker_profiles enable row level security;
alter table public.chat_groups enable row level security;
alter table public.group_members enable row level security;
alter table public.messages enable row level security;

create index if not exists messages_group_id_idx on public.messages (group_id);
create index if not exists group_members_user_id_idx on public.group_members (user_id);

-- ========== BAGIAN 2: POLICY RLS ==========

-- Profil: dibaca semua pengguna login; hanya diri sendiri yang ubah/tambah.
drop policy if exists profiles_read_all on public.ymtweaker_profiles;
create policy profiles_read_all on public.ymtweaker_profiles
    for select using (auth.role() = 'authenticated');

drop policy if exists profiles_insert_own on public.ymtweaker_profiles;
create policy profiles_insert_own on public.ymtweaker_profiles
    for insert with check (auth.uid() = id);

drop policy if exists profiles_update_own on public.ymtweaker_profiles;
create policy profiles_update_own on public.ymtweaker_profiles
    for update using (auth.uid() = id);

-- Percakapan: hanya anggota yang bisa lihat; owner yang bisa buat/ubah.
drop policy if exists groups_read_members on public.chat_groups;
create policy groups_read_members on public.chat_groups
    for select using (
        auth.uid() = owner_id
        or exists (
            select 1 from public.group_members m
            where m.group_id = chat_groups.id and m.user_id = auth.uid()
        )
    );

drop policy if exists groups_insert_owner on public.chat_groups;
create policy groups_insert_owner on public.chat_groups
    for insert with check (auth.uid() = owner_id);

drop policy if exists groups_update_owner on public.chat_groups;
create policy groups_update_owner on public.chat_groups
    for update using (auth.uid() = owner_id);

-- Anggota: dibaca semua pengguna login; masuk sebagai diri sendiri, atau oleh owner grup.
drop policy if exists members_read_all on public.group_members;
create policy members_read_all on public.group_members
    for select using (auth.role() = 'authenticated');

drop policy if exists members_insert_self_or_owner on public.group_members;
create policy members_insert_self_or_owner on public.group_members
    for insert with check (
        auth.uid() = user_id
        or exists (
            select 1 from public.chat_groups g
            where g.id = group_members.group_id and g.owner_id = auth.uid()
        )
    );

-- Pesan: hanya anggota grup yang bisa baca; kirim hanya sebagai diri sendiri dan harus anggota.
drop policy if exists messages_read_members on public.messages;
create policy messages_read_members on public.messages
    for select using (
        exists (
            select 1 from public.group_members m
            where m.group_id = messages.group_id and m.user_id = auth.uid()
        )
    );

drop policy if exists messages_insert_member on public.messages;
create policy messages_insert_member on public.messages
    for insert with check (
        sender_id = auth.uid()
        and exists (
            select 1 from public.group_members m
            where m.group_id = messages.group_id and m.user_id = auth.uid()
        )
    );
