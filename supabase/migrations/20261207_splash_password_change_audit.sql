-- SPLASH: registrar solo la fecha de cambio de contraseña, nunca la contraseña.
alter table public.profiles
  add column if not exists password_changed_at timestamptz;

drop function if exists public.admin_list_splash_profiles();
create function public.admin_list_splash_profiles()
returns table (
  username text,
  display_name text,
  created_at timestamptz,
  updated_at timestamptz,
  password_changed_at timestamptz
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
    select p.username, p.display_name, p.created_at, p.updated_at, p.password_changed_at
    from public.profiles as p
    order by p.created_at desc;
end;
$$;

revoke all on function public.admin_list_splash_profiles() from public;
revoke all on function public.admin_list_splash_profiles() from anon;
grant execute on function public.admin_list_splash_profiles() to authenticated;
