-- =====================================================================
-- SIPEKA Mobile - Pertemuan 15: fitur Pengumuman dan Pengajuan Potongan Pupuk
-- Jalankan di Supabase: SQL Editor > New query > paste > Run
-- Aman dijalankan berulang kali.
-- =====================================================================

-- 0) Fungsi bantu: apakah pengguna yang login adalah OWNER?
create or replace function public.is_owner()
returns boolean
language sql
security definer
set search_path = public
stable
as $$
  select exists (
    select 1 from public.users
    where id = auth.uid() and upper(role::text) = 'OWNER'
  );
$$;
grant execute on function public.is_owner() to authenticated;

-- 1) PENGUMUMAN: Owner membuat dan menghapus, semua pengguna membaca
create table if not exists public.pengumuman (
  id uuid primary key default gen_random_uuid(),
  judul text not null,
  isi text not null,
  penulis text,
  created_by uuid default auth.uid(),
  created_at timestamptz not null default now()
);
alter table public.pengumuman enable row level security;

drop policy if exists "pengumuman_select" on public.pengumuman;
create policy "pengumuman_select" on public.pengumuman
  for select to authenticated using (true);

drop policy if exists "pengumuman_insert_owner" on public.pengumuman;
create policy "pengumuman_insert_owner" on public.pengumuman
  for insert to authenticated with check (public.is_owner());

drop policy if exists "pengumuman_delete_owner" on public.pengumuman;
create policy "pengumuman_delete_owner" on public.pengumuman
  for delete to authenticated using (public.is_owner());

-- 2) PENGAJUAN POTONGAN PUPUK: Petani mengajukan, Owner menyetujui / menolak
create table if not exists public.pengajuan (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null default auth.uid(),
  nama_pemanen text not null,
  jenis text not null default 'Potongan Pupuk',
  jumlah bigint not null check (jumlah > 0),
  catatan text,
  status text not null default 'Menunggu' check (status in ('Menunggu','Disetujui','Ditolak')),
  catatan_owner text,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);
alter table public.pengajuan enable row level security;

drop policy if exists "pengajuan_select" on public.pengajuan;
create policy "pengajuan_select" on public.pengajuan
  for select to authenticated using (user_id = auth.uid() or public.is_owner());

drop policy if exists "pengajuan_insert_own" on public.pengajuan;
create policy "pengajuan_insert_own" on public.pengajuan
  for insert to authenticated with check (user_id = auth.uid() and status = 'Menunggu');

drop policy if exists "pengajuan_update_owner" on public.pengajuan;
create policy "pengajuan_update_owner" on public.pengajuan
  for update to authenticated using (public.is_owner()) with check (public.is_owner());

drop policy if exists "pengajuan_delete_own_pending" on public.pengajuan;
create policy "pengajuan_delete_own_pending" on public.pengajuan
  for delete to authenticated using (user_id = auth.uid() and status = 'Menunggu');

create or replace function public.pengajuan_touch()
returns trigger language plpgsql as $$
begin
  new.updated_at := now();
  return new;
end;
$$;
drop trigger if exists trg_pengajuan_touch on public.pengajuan;
create trigger trg_pengajuan_touch before update on public.pengajuan
  for each row execute function public.pengajuan_touch();

-- 3) Cek hasil (opsional)
select table_name from information_schema.tables
where table_schema = 'public' and table_name in ('pengumuman','pengajuan');
