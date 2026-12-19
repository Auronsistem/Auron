-- SPLASH: contactos privados, solicitudes de chat y alias locales.
create table if not exists public.chat_contacts (
  user_id uuid not null references auth.users(id) on delete cascade,
  contact_id uuid not null references auth.users(id) on delete cascade,
  display_name text not null check (char_length(btrim(display_name)) between 1 and 60),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  primary key (user_id, contact_id),
  constraint chat_contacts_not_self check (user_id <> contact_id)
);

alter table public.chat_contacts enable row level security;

drop policy if exists "users can view their own chat contacts" on public.chat_contacts;
create policy "users can view their own chat contacts"
on public.chat_contacts for select to authenticated
using ((select auth.uid()) = user_id);

drop policy if exists "users can add their own chat contacts" on public.chat_contacts;
create policy "users can add their own chat contacts"
on public.chat_contacts for insert to authenticated
with check (
  (select auth.uid()) = user_id
  and user_id <> contact_id
  and not public.is_user_pair_blocked(user_id, contact_id)
);

drop policy if exists "users can update their own chat contact names" on public.chat_contacts;
create policy "users can update their own chat contact names"
on public.chat_contacts for update to authenticated
using ((select auth.uid()) = user_id)
with check (
  (select auth.uid()) = user_id
  and user_id <> contact_id
  and not public.is_user_pair_blocked(user_id, contact_id)
);

drop policy if exists "users can remove their own chat contacts" on public.chat_contacts;
create policy "users can remove their own chat contacts"
on public.chat_contacts for delete to authenticated
using ((select auth.uid()) = user_id);

grant select, insert, update, delete on public.chat_contacts to authenticated;

-- Mantener accesibles los chats existentes: se convierten en contactos mutuos.
insert into public.chat_contacts(user_id, contact_id, display_name)
select c.participant_one, c.participant_two,
       coalesce(nullif(btrim(p.display_name), ''), nullif(btrim(p.username), ''), 'Usuario')
from public.conversations c
left join public.profiles p on p.id = c.participant_two
where c.participant_one <> c.participant_two
on conflict (user_id, contact_id) do nothing;

insert into public.chat_contacts(user_id, contact_id, display_name)
select c.participant_two, c.participant_one,
       coalesce(nullif(btrim(p.display_name), ''), nullif(btrim(p.username), ''), 'Usuario')
from public.conversations c
left join public.profiles p on p.id = c.participant_one
where c.participant_one <> c.participant_two
on conflict (user_id, contact_id) do nothing;

-- Devuelve solo el estado mínimo necesario para decidir qué chats mostrar.
create or replace function public.get_chat_contact_statuses(p_peer_ids uuid[])
returns table (
  peer_id uuid,
  i_added boolean,
  they_added boolean,
  blocked_by_me boolean,
  blocked_me boolean
)
language sql
stable
security definer
set search_path = ''
as $splash$
  select
    peers.peer_id,
    exists (
      select 1 from public.chat_contacts cc
      where cc.user_id = (select auth.uid()) and cc.contact_id = peers.peer_id
    ),
    exists (
      select 1 from public.chat_contacts cc
      where cc.user_id = peers.peer_id and cc.contact_id = (select auth.uid())
    ),
    exists (
      select 1 from public.user_blocks b
      where b.blocker_id = (select auth.uid()) and b.blocked_id = peers.peer_id
    ),
    exists (
      select 1 from public.user_blocks b
      where b.blocker_id = peers.peer_id and b.blocked_id = (select auth.uid())
    )
  from unnest(coalesce(p_peer_ids, '{}'::uuid[])) as peers(peer_id)
  where (select auth.uid()) is not null
    and peers.peer_id is not null
    and peers.peer_id <> (select auth.uid());
$splash$;

-- These SECURITY DEFINER helpers are needed by authenticated RLS/RPC flows,
-- but must not be callable by anonymous visitors.
revoke all on function public.get_chat_contact_statuses(uuid[]) from public, anon;
grant execute on function public.get_chat_contact_statuses(uuid[]) to authenticated;
revoke all on function public.is_user_pair_blocked(uuid, uuid) from public, anon;
grant execute on function public.is_user_pair_blocked(uuid, uuid) to authenticated;

-- Para enviar mensajes privados primero debes haber añadido a esa persona.
drop policy if exists "Participants can send messages as themselves" on public.messages;
create policy "Participants can send messages as themselves"
on public.messages for insert to authenticated
with check (
  sender_id = (select auth.uid())
  and exists (
    select 1
    from public.conversations c
    where c.id = messages.conversation_id
      and (
        (c.participant_one = (select auth.uid()) and c.participant_two <> (select auth.uid()))
        or
        (c.participant_two = (select auth.uid()) and c.participant_one <> (select auth.uid()))
      )
      and exists (
        select 1 from public.chat_contacts cc
        where cc.user_id = (select auth.uid())
          and cc.contact_id = case
            when c.participant_one = (select auth.uid()) then c.participant_two
            else c.participant_one
          end
      )
      and not public.is_user_pair_blocked(c.participant_one, c.participant_two)
  )
);
