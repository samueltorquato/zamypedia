-- Arquivo: supabase/003_copia_do_jardim.sql
-- Como usar: no painel do Supabase, abra "SQL Editor", cole todo este arquivo e clique em "Run".
-- Rode uma única vez, depois do 002_zamigos.sql e ANTES de instalar a versão 0.5.0.
--
-- Cria a cópia de segurança do jardim. Regra única: cada pessoa só vê e altera a PRÓPRIA cópia.
-- Os zamigos não têm acesso nenhum a ela. Quem confere é o banco (RLS), e não o celular.

begin;

-- Uma linha por planta, uma por registro e uma com o perfil e os lembretes ("perfil").
-- Os campos ficam juntos em "dados" (JSON), assim um campo novo no app não exige mudar o banco.
create table public.copia_jardim (
  -- "on delete cascade": apagar a conta apaga também a cópia
  dono_id uuid not null references public.perfil (id) on delete cascade,
  item_id text not null check (char_length(item_id) <= 40),
  tipo text not null check (tipo in ('PLANTA', 'REGISTRO', 'PERFIL')),
  dados jsonb not null check (octet_length(dados::text) <= 1000000),
  -- Caminho da foto na pasta "jardim"
  foto text,
  -- Hora da mudança no celular, em milissegundos. Serve para ficar sempre com a versão mais recente.
  alterado_em bigint not null,
  primary key (dono_id, item_id)
);

alter table public.copia_jardim enable row level security;
revoke all on public.copia_jardim from anon, authenticated;
grant select, insert, update, delete on public.copia_jardim to authenticated;

create policy "cada pessoa so acessa a propria copia" on public.copia_jardim for all to authenticated
  using (dono_id = (select auth.uid())) with check (dono_id = (select auth.uid()));

-- Fotos: pasta privada, uma subpasta por pessoa, até 1 MB por foto
insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values ('jardim', 'jardim', false, 1048576, array['image/webp']);

create policy "jardim: ver foto propria" on storage.objects for select to authenticated
  using (bucket_id = 'jardim' and (storage.foldername(name))[1] = (select auth.uid())::text);
create policy "jardim: enviar foto propria" on storage.objects for insert to authenticated
  with check (bucket_id = 'jardim' and (storage.foldername(name))[1] = (select auth.uid())::text);
create policy "jardim: trocar foto propria" on storage.objects for update to authenticated
  using (bucket_id = 'jardim' and (storage.foldername(name))[1] = (select auth.uid())::text)
  with check (bucket_id = 'jardim' and (storage.foldername(name))[1] = (select auth.uid())::text);
create policy "jardim: apagar foto propria" on storage.objects for delete to authenticated
  using (bucket_id = 'jardim' and (storage.foldername(name))[1] = (select auth.uid())::text);

commit;
