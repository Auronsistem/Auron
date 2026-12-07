-- SPLASH: directorio administrativo de perfiles y control de cambios.
alter table public.profiles
  add column if not exists updated_at timestamptz not null default now();

create or replace function public.touch_splash_profile_updated_at()
returns trigger
language plpgsql
set search_path = ''
as $$
begin
  new.updated_at := now();
  return new;
end;
$$;

drop trigger if exists touch_splash_profile_updated_at on public.profiles;
create trigger touch_splash_profile_updated_at
before update on public.profiles
for each row execute function public.touch_splash_profile_updated_at();

create unique index if not exists profiles_username_lower_unique
  on public.profiles (lower(btrim(username)))
  where username is not null and btrim(username) <> '';

create or replace function public.admin_list_splash_profiles()
returns table (
  username text,
  display_name text,
  created_at timestamptz,
  updated_at timestamptz
)
language plpgsql
stable
security definer
set search_path = ''
as $$
begin
  if lower(coalesce(auth.jwt() ->> 'email', '')) <> 'elfacupro67@gmail.com' then
    raise exception 'No autorizado' using errcode = '42501';
  end if;

  return query
    select p.username, p.display_name, p.created_at, p.updated_at
    from public.profiles as p
    order by p.created_at desc;
end;
$$;

revoke all on function public.admin_list_splash_profiles() from public;
revoke all on function public.admin_list_splash_profiles() from anon;
grant execute on function public.admin_list_splash_profiles() to authenticated;
