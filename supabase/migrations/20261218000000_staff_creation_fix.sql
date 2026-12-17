-- ============================================================
--  Najjarlaw Office — creating staff accounts from the app
--  Apply after 20261217000000_window_permissions_notifications.sql
-- ============================================================

-- The users window permission (or full admin) is enough to create a
-- staff account, and the administrator may pick a short password.
create or replace function public.admin_create_staff(
  p_full_name text,
  p_username  text,
  p_phone     text,
  p_password  text,
  p_role      text default 'assistant'
)
returns jsonb
language plpgsql
security definer
set search_path = public, extensions
as $$
declare
  v_result jsonb;
  v_id uuid;
  v_role public.user_role;
begin
  if not (public.is_admin() or public.has_permission('users')) then
    raise exception 'NOT_ADMIN' using errcode = 'P0001';
  end if;

  v_role := case when p_role in ('assistant', 'lawyer') then p_role::public.user_role else 'assistant'::public.user_role end;

  v_result := public._register_user(p_username, p_phone, p_password, 4);
  v_id := (v_result ->> 'user_id')::uuid;

  update public.profiles
     set full_name = coalesce(nullif(btrim(p_full_name), ''), p_username),
         role = v_role,
         status = 'approved'
   where id = v_id;

  insert into public.activity_log (actor_id, action, entity_type, entity_id, details)
  values (auth.uid(), 'staff_created', 'profile', v_id, jsonb_build_object('role', v_role));

  return jsonb_build_object('ok', true, 'user_id', v_id);
end;
$$;

revoke all on function public.admin_create_staff(text, text, text, text, text) from public, anon;
grant execute on function public.admin_create_staff(text, text, text, text, text) to authenticated;

notify pgrst, 'reload schema';
