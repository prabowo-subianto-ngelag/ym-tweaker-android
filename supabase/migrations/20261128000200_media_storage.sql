-- Migrasi media: kolom lampiran pesan + bucket storage publik untuk gambar/video.
-- Idempotent: aman dijalankan ulang di SQL Editor Supabase.

-- 1. Kolom lampiran pada tabel pesan (kalau belum ada).
alter table public.messages
    add column if not exists attachment_url  text,
    add column if not exists attachment_type text;

-- 2. Bucket storage publik "chat-media" (baca publik, tulis oleh pengguna login).
insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values (
    'chat-media',
    'chat-media',
    true,
    10485760, -- 10 MB
    array['image/png', 'image/jpeg', 'image/gif', 'image/webp', 'video/mp4', 'video/3gpp', 'video/webm']
)
on conflict (id) do nothing;

-- 3. Policy storage: baca publik; insert/update/delete hanya pengguna login di bucket ini.
drop policy if exists "chat-media read public" on storage.objects;
create policy "chat-media read public" on storage.objects
    for select using (bucket_id = 'chat-media');

drop policy if exists "chat-media insert auth" on storage.objects;
create policy "chat-media insert auth" on storage.objects
    for insert to authenticated
    with check (bucket_id = 'chat-media');

drop policy if exists "chat-media update auth" on storage.objects;
create policy "chat-media update auth" on storage.objects
    for update to authenticated
    using (bucket_id = 'chat-media');

drop policy if exists "chat-media delete auth" on storage.objects;
create policy "chat-media delete auth" on storage.objects
    for delete to authenticated
    using (bucket_id = 'chat-media');
