begin;

alter table public.build_jobs add column if not exists has_attachment boolean not null default false;

create table if not exists public.build_attachments (
  job_id uuid primary key references public.build_jobs(id) on delete cascade,
  payload jsonb not null check (jsonb_typeof(payload) = 'object' and octet_length(payload::text) <= 2800000)
);
alter table public.build_attachments enable row level security;
revoke all on public.build_attachments from public, anon, authenticated;

create or replace function public.yap_create_job_with_attachment(
  p_id uuid, p_owner_hash text, p_prompt text, p_context text, p_response_mode text, p_attachment jsonb
) returns jsonb language plpgsql security definer set search_path = public, pg_temp as $$
declare
  result jsonb;
  existing_attachment jsonb;
begin
  if p_attachment is not null and (jsonb_typeof(p_attachment) <> 'object'
     or octet_length(p_attachment::text) > 2800000) then
    return public.yap_fail_envelope(400, 'invalid_attachment', 'Lampiran tidak valid.');
  end if;

  result := public.yap_create_job(p_id, p_owner_hash, p_prompt, p_context, p_response_mode);
  if result->>'ok' <> 'true' then return result; end if;
  if result->>'created' = 'true' then
    if p_attachment is null then return result; end if;
    insert into public.build_attachments (job_id, payload) values (p_id, p_attachment);
    update public.build_jobs set has_attachment = true where id = p_id;
    return jsonb_set(result, '{job,has_attachment}', 'true');
  end if;

  select payload into existing_attachment from public.build_attachments where job_id = p_id;
  if existing_attachment is distinct from p_attachment then
    return public.yap_fail_envelope(409, 'id_reused', 'ID sudah dipakai.');
  end if;
  return result;
end;
$$;

create or replace function public.yap_get_job_attachment(p_id uuid, p_lease uuid)
returns jsonb language sql security definer set search_path = public, pg_temp as $$
  select a.payload from public.build_attachments a join public.build_jobs j on j.id = a.job_id
   where j.id = p_id and j.status = 'building' and j.lease_id = p_lease and j.lease_expires_at > now();
$$;

revoke all on function public.yap_create_job_with_attachment(uuid,text,text,text,text,jsonb) from public, anon, authenticated;
revoke all on function public.yap_get_job_attachment(uuid,uuid) from public, anon, authenticated;
grant execute on function public.yap_create_job_with_attachment(uuid,text,text,text,text,jsonb) to service_role;
grant execute on function public.yap_get_job_attachment(uuid,uuid) to service_role;
commit;
