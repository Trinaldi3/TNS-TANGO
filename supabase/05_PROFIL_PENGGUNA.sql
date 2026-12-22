-- =====================================================================
-- SIPEKA Mobile - Pertemuan 15: Profil Pengguna
-- Jalankan di Supabase: SQL Editor > New query > paste > Run
-- Aman dijalankan berulang kali (pakai IF NOT EXISTS / DROP IF EXISTS).
-- =====================================================================

-- 1) Kolom baru di tabel public.users untuk halaman Edit Profil
alter table public.users add column if not exists no_hp text;
alter table public.users add column if not exists alamat text;
alter table public.users add column if not exists updated_at timestamptz default now();

-- 2) Pengguna boleh mengubah BARIS MILIKNYA SENDIRI (RLS)
alter table public.users enable row level security;

drop policy if exists "users_update_own" on public.users;
create policy "users_update_own"
on public.users
for update
to authenticated
using (id = auth.uid())
with check (id = auth.uid());

-- 3) Pengaman: role tidak boleh diubah lewat aplikasi (hanya lewat SQL Editor / dashboard)
create or replace function public.users_protect_role()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
  if auth.uid() is not null and new.role is distinct from old.role then
    raise exception 'Role tidak boleh diubah dari aplikasi';
  end if;
  new.updated_at := now();
  return new;
end;
$$;

drop trigger if exists trg_users_protect_role on public.users;
create trigger trg_users_protect_role
before update on public.users
for each row execute function public.users_protect_role();

-- 4) Cek hasil (opsional): harus muncul kolom no_hp, alamat, updated_at
select column_name, data_type
from information_schema.columns
where table_schema = 'public' and table_name = 'users'
order by ordinal_position;
