-- Arquivo: supabase/002_zamigos.sql
-- Como usar: no painel do Supabase, abra "SQL Editor", cole todo este arquivo e clique em "Run".
-- Rode uma única vez, depois do 001_perfil.sql e ANTES de distribuir a versão 0.4.0.
--
-- Regra principal: só vê o que uma pessoa compartilha quem teve o pedido ACEITO por ela.
-- O app não consegue burlar isso, porque quem confere é o banco (RLS), e não o celular.
--
-- O que este script cria:
-- 1. Campos novos no perfil (nome, minibio, foto e se a pessoa participa dos Zamigos).
-- 2. Tabelas: seguir (pedidos e seguidores), publicacao, curtida e comentario.
-- 3. Funções usadas pelo app.
-- 4. A pasta privada das fotos compartilhadas.

begin;

-- ---------------------------------------------------------------------------
-- 1. Perfil
-- ---------------------------------------------------------------------------
alter table public.perfil
  add column nome text check (char_length(nome) <= 50),
  add column minibio text check (char_length(minibio) <= 150),
  add column foto text,
  -- Só fica verdadeiro depois que a pessoa aceita, no app, participar dos Zamigos
  add column participa boolean not null default false,
  add column atualizado_em timestamptz not null default now();

-- A pessoa altera só estes campos do próprio perfil. O @ não muda.
revoke insert, update, delete on public.perfil from anon, authenticated;
grant select on public.perfil to authenticated;
grant update (nome, minibio, foto, participa) on public.perfil to authenticated;

create policy "cada pessoa altera o proprio perfil"
  on public.perfil for update to authenticated
  using ((select auth.uid()) = id)
  with check ((select auth.uid()) = id);

-- Marca a data quando algo visível muda. É o que gera o aviso "atualizou o perfil".
create function public.marcar_perfil_atualizado()
returns trigger language plpgsql set search_path = '' as $$
begin
  if (new.nome, new.minibio, new.foto) is distinct from (old.nome, old.minibio, old.foto) then
    new.atualizado_em := now();
  end if;
  return new;
end;
$$;
create trigger ao_atualizar_perfil before update on public.perfil
  for each row execute function public.marcar_perfil_atualizado();

-- ---------------------------------------------------------------------------
-- 2. Tabelas
-- ---------------------------------------------------------------------------
create table public.seguir (
  seguidor_id uuid not null references public.perfil (id) on delete cascade,
  seguido_id uuid not null references public.perfil (id) on delete cascade,
  aceito boolean not null default false,
  criado_em timestamptz not null default now(),
  aceito_em timestamptz,
  primary key (seguidor_id, seguido_id),
  check (seguidor_id <> seguido_id)
);
create index on public.seguir (seguido_id);

create table public.publicacao (
  -- O mesmo id do registro (ou da planta) no celular, para poder atualizar e apagar depois
  id uuid primary key,
  autor_id uuid not null references public.perfil (id) on delete cascade,
  tipo text not null check (char_length(tipo) <= 30),
  nome_planta text not null check (char_length(nome_planta) between 1 and 200),
  data date not null,
  foto text,
  criado_em timestamptz not null default now()
);
create index on public.publicacao (autor_id, criado_em desc);

create table public.curtida (
  publicacao_id uuid not null references public.publicacao (id) on delete cascade,
  autor_id uuid not null references public.perfil (id) on delete cascade,
  criado_em timestamptz not null default now(),
  primary key (publicacao_id, autor_id)
);

create table public.comentario (
  id uuid primary key default gen_random_uuid(),
  publicacao_id uuid not null references public.publicacao (id) on delete cascade,
  autor_id uuid not null references public.perfil (id) on delete cascade,
  texto text not null check (char_length(btrim(texto)) between 1 and 500),
  criado_em timestamptz not null default now()
);
create index on public.comentario (publicacao_id, criado_em);

-- ---------------------------------------------------------------------------
-- 3. Quem pode ver e fazer o quê (RLS)
-- ---------------------------------------------------------------------------
alter table public.seguir enable row level security;
alter table public.publicacao enable row level security;
alter table public.curtida enable row level security;
alter table public.comentario enable row level security;

revoke all on public.seguir, public.publicacao, public.curtida, public.comentario from anon, authenticated;
grant select, delete on public.seguir to authenticated;
grant select, delete on public.publicacao to authenticated;
grant insert (id, autor_id, tipo, nome_planta, data, foto) on public.publicacao to authenticated;
grant update (id, autor_id, tipo, nome_planta, data, foto) on public.publicacao to authenticated;
grant select, delete on public.curtida to authenticated;
grant insert (publicacao_id, autor_id) on public.curtida to authenticated;
grant select, delete on public.comentario to authenticated;
grant insert (publicacao_id, autor_id, texto) on public.comentario to authenticated;

-- "Fui aceito por esta pessoa, e ela participa dos Zamigos?"
create function public.sou_zamigo_de(p_autor uuid)
returns boolean language sql stable security definer set search_path = '' as $$
  select exists (
    select 1 from public.seguir s
    join public.perfil p on p.id = s.seguido_id
    where s.seguidor_id = auth.uid() and s.seguido_id = p_autor and s.aceito and p.participa
  );
$$;

create policy "zamigo aceito le o perfil" on public.perfil for select to authenticated
  using (public.sou_zamigo_de(id));

-- Pedidos: os dois lados veem e os dois podem desfazer. Criar e aceitar, só pelas funções abaixo.
create policy "ver as proprias relacoes" on public.seguir for select to authenticated
  using ((select auth.uid()) in (seguidor_id, seguido_id));
create policy "desfazer as proprias relacoes" on public.seguir for delete to authenticated
  using ((select auth.uid()) in (seguidor_id, seguido_id));

create policy "ver publicacoes proprias e de zamigos" on public.publicacao for select to authenticated
  using (autor_id = (select auth.uid()) or public.sou_zamigo_de(autor_id));
create policy "publicar em nome proprio" on public.publicacao for insert to authenticated
  with check (autor_id = (select auth.uid()));
create policy "alterar publicacao propria" on public.publicacao for update to authenticated
  using (autor_id = (select auth.uid())) with check (autor_id = (select auth.uid()));
create policy "apagar publicacao propria" on public.publicacao for delete to authenticated
  using (autor_id = (select auth.uid()));

-- Curtidas e comentários: a consulta a "publicacao" já passa pela regra acima,
-- então só vê, curte e comenta quem enxerga a publicação.
create policy "ver curtidas" on public.curtida for select to authenticated
  using (exists (select 1 from public.publicacao p where p.id = publicacao_id));
create policy "curtir" on public.curtida for insert to authenticated
  with check (autor_id = (select auth.uid()) and exists (select 1 from public.publicacao p where p.id = publicacao_id));
create policy "descurtir" on public.curtida for delete to authenticated
  using (autor_id = (select auth.uid()));

create policy "ver comentarios" on public.comentario for select to authenticated
  using (exists (select 1 from public.publicacao p where p.id = publicacao_id));
create policy "comentar" on public.comentario for insert to authenticated
  with check (autor_id = (select auth.uid()) and exists (select 1 from public.publicacao p where p.id = publicacao_id));
-- O próprio autor apaga seu comentário, e o dono da publicação apaga qualquer um dela
create policy "apagar comentario" on public.comentario for delete to authenticated
  using (
    autor_id = (select auth.uid())
    or exists (select 1 from public.publicacao p where p.id = publicacao_id and p.autor_id = (select auth.uid()))
  );

-- ---------------------------------------------------------------------------
-- 4. Funções usadas pelo app
-- "security definer" quer dizer que a função passa por cima do RLS. Por isso cada uma
-- confere auth.uid() e devolve só o necessário.
-- ---------------------------------------------------------------------------

-- Pede para seguir pelo @ exato. Não existe lista de usuários.
create function public.pedir_para_seguir(p_arroba text)
returns text language plpgsql security definer set search_path = '' as $$
declare
  v_eu uuid := auth.uid();
  v_alvo uuid;
begin
  if not exists (select 1 from public.perfil where id = v_eu and participa) then
    return 'nao_participa';
  end if;
  select id into v_alvo from public.perfil
    where arroba = lower(ltrim(btrim(p_arroba), '@')) and participa;
  if v_alvo is null then return 'nao_encontrado'; end if;
  if v_alvo = v_eu then return 'voce_mesmo'; end if;
  insert into public.seguir (seguidor_id, seguido_id) values (v_eu, v_alvo) on conflict do nothing;
  return case when found then 'enviado' else 'ja_existe' end;
end;
$$;

-- Aceita um pedido. Só funciona para pedidos feitos a quem está logado.
create function public.aceitar_pedido(p_seguidor uuid)
returns void language sql security definer set search_path = '' as $$
  update public.seguir set aceito = true, aceito_em = now()
  where seguido_id = auth.uid() and seguidor_id = p_seguidor and not aceito;
$$;

-- Seguidores, seguindo e pedidos. O nome de quem ainda não me aceitou não aparece, só o @ que eu já sabia.
create function public.minhas_relacoes()
returns table (id uuid, arroba text, nome text, me_segue boolean, aceito boolean)
language sql stable security definer set search_path = '' as $$
  select p.id, p.arroba, p.nome, true, s.aceito
    from public.seguir s join public.perfil p on p.id = s.seguidor_id where s.seguido_id = auth.uid()
  union all
  select p.id, p.arroba, case when s.aceito then p.nome end, false, s.aceito
    from public.seguir s join public.perfil p on p.id = s.seguido_id where s.seguidor_id = auth.uid()
  order by 2;
$$;

-- O cartão de perfil de um zamigo, com os números de seguidores e seguindo
create function public.perfil_do_zamigo(p_id uuid)
returns table (arroba text, nome text, minibio text, foto text, seguidores bigint, seguindo bigint)
language sql stable security definer set search_path = '' as $$
  select p.arroba, p.nome, p.minibio, p.foto,
    (select count(*) from public.seguir s where s.seguido_id = p.id and s.aceito),
    (select count(*) from public.seguir s where s.seguidor_id = p.id and s.aceito)
  from public.perfil p
  where p.id = p_id and (p.id = auth.uid() or public.sou_zamigo_de(p.id));
$$;

-- Feed: p_minhas = false traz as publicações dos zamigos, true traz as próprias. Respeita o RLS.
create function public.feed(p_minhas boolean)
returns table (
  id uuid, autor_id uuid, autor_arroba text, autor_nome text, autor_foto text,
  tipo text, nome_planta text, data date, foto text, criado_em timestamptz,
  curtidas bigint, curti boolean, comentarios bigint
)
language sql stable set search_path = '' as $$
  select p.id, p.autor_id, a.arroba, a.nome, a.foto, p.tipo, p.nome_planta, p.data, p.foto, p.criado_em,
    (select count(*) from public.curtida c where c.publicacao_id = p.id),
    exists (select 1 from public.curtida c where c.publicacao_id = p.id and c.autor_id = auth.uid()),
    (select count(*) from public.comentario c where c.publicacao_id = p.id)
  from public.publicacao p join public.perfil a on a.id = p.autor_id
  where (p.autor_id = auth.uid()) = p_minhas
  order by p.criado_em desc
  limit 100;
$$;

-- Comentários de uma publicação, com o @ de quem escreveu (que pode não ser meu zamigo)
create function public.comentarios_da_publicacao(p_publicacao uuid)
returns table (id uuid, autor_id uuid, autor_arroba text, autor_nome text, texto text, criado_em timestamptz, posso_apagar boolean)
language sql stable security definer set search_path = '' as $$
  select c.id, c.autor_id, a.arroba, a.nome, c.texto, c.criado_em, auth.uid() in (c.autor_id, p.autor_id)
  from public.comentario c
  join public.publicacao p on p.id = c.publicacao_id
  join public.perfil a on a.id = c.autor_id
  where c.publicacao_id = p_publicacao and (p.autor_id = auth.uid() or public.sou_zamigo_de(p.autor_id))
  order by c.criado_em
  limit 200;
$$;

-- Notificações, montadas na hora a partir das outras tabelas
create function public.notificacoes()
returns table (tipo text, pessoa_id uuid, arroba text, nome text, publicacao_id uuid, detalhe text, criado_em timestamptz)
language sql stable security definer set search_path = '' as $$
  select * from (
    select 'PEDIDO', p.id, p.arroba, p.nome, null::uuid, null::text, s.criado_em
      from public.seguir s join public.perfil p on p.id = s.seguidor_id
      where s.seguido_id = auth.uid() and not s.aceito
    union all
    select 'ACEITOU', p.id, p.arroba, p.nome, null, null, s.aceito_em
      from public.seguir s join public.perfil p on p.id = s.seguido_id
      where s.seguidor_id = auth.uid() and s.aceito
    union all
    select 'CURTIU', p.id, p.arroba, p.nome, b.id, b.nome_planta, c.criado_em
      from public.curtida c join public.publicacao b on b.id = c.publicacao_id join public.perfil p on p.id = c.autor_id
      where b.autor_id = auth.uid() and c.autor_id <> auth.uid()
    union all
    select 'COMENTOU', p.id, p.arroba, p.nome, b.id, c.texto, c.criado_em
      from public.comentario c join public.publicacao b on b.id = c.publicacao_id join public.perfil p on p.id = c.autor_id
      where b.autor_id = auth.uid() and c.autor_id <> auth.uid()
    union all
    select 'PLANTA_NOVA', p.id, p.arroba, p.nome, b.id, b.nome_planta, b.criado_em
      from public.publicacao b join public.perfil p on p.id = b.autor_id
      where b.tipo = 'PLANTA' and public.sou_zamigo_de(b.autor_id)
    union all
    -- Só conta a mudança feita depois do aceite, para não avisar do perfil que a pessoa acabou de conhecer
    select 'PERFIL', p.id, p.arroba, p.nome, null, null, p.atualizado_em
      from public.seguir s join public.perfil p on p.id = s.seguido_id
      where s.seguidor_id = auth.uid() and s.aceito and p.participa and p.atualizado_em > s.aceito_em
  ) n (tipo, pessoa_id, arroba, nome, publicacao_id, detalhe, criado_em)
  order by criado_em desc
  limit 100;
$$;

-- Deixa os Zamigos: apaga da nuvem tudo o que a pessoa compartilhou. A conta e o jardim continuam.
create function public.sair_dos_zamigos()
returns void language plpgsql security definer set search_path = '' as $$
declare v_eu uuid := auth.uid();
begin
  delete from public.comentario where autor_id = v_eu;
  delete from public.curtida where autor_id = v_eu;
  delete from public.publicacao where autor_id = v_eu;
  delete from public.seguir where v_eu in (seguidor_id, seguido_id);
  update public.perfil set nome = null, minibio = null, foto = null, participa = false where id = v_eu;
end;
$$;

-- Apaga a conta de quem está logado. As outras tabelas são limpas junto ("on delete cascade").
create function public.apagar_minha_conta()
returns void language sql security definer set search_path = '' as $$
  delete from auth.users where id = auth.uid();
$$;

-- Por padrão, qualquer um poderia chamar as funções. Aqui só quem entrou na conta pode.
revoke all on function
  public.sou_zamigo_de(uuid), public.pedir_para_seguir(text), public.aceitar_pedido(uuid), public.minhas_relacoes(),
  public.perfil_do_zamigo(uuid), public.feed(boolean), public.comentarios_da_publicacao(uuid), public.notificacoes(),
  public.sair_dos_zamigos(), public.apagar_minha_conta()
from public, anon;
grant execute on function
  public.sou_zamigo_de(uuid), public.pedir_para_seguir(text), public.aceitar_pedido(uuid), public.minhas_relacoes(),
  public.perfil_do_zamigo(uuid), public.feed(boolean), public.comentarios_da_publicacao(uuid), public.notificacoes(),
  public.sair_dos_zamigos(), public.apagar_minha_conta()
to authenticated;

-- ---------------------------------------------------------------------------
-- 5. Fotos: pasta privada, uma subpasta por pessoa, até 1 MB por foto
-- ---------------------------------------------------------------------------
insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values ('zamigos', 'zamigos', false, 1048576, array['image/webp']);

create policy "zamigos: ver fotos" on storage.objects for select to authenticated
  using (
    bucket_id = 'zamigos' and (
      (storage.foldername(name))[1] = (select auth.uid())::text
      -- O "case" evita erro se algum arquivo estiver fora de uma pasta com nome de id
      or case when (storage.foldername(name))[1] ~ '^[0-9a-f-]{36}$'
           then public.sou_zamigo_de(((storage.foldername(name))[1])::uuid) else false end
    )
  );
create policy "zamigos: enviar foto propria" on storage.objects for insert to authenticated
  with check (bucket_id = 'zamigos' and (storage.foldername(name))[1] = (select auth.uid())::text);
create policy "zamigos: trocar foto propria" on storage.objects for update to authenticated
  using (bucket_id = 'zamigos' and (storage.foldername(name))[1] = (select auth.uid())::text);
create policy "zamigos: apagar foto propria" on storage.objects for delete to authenticated
  using (bucket_id = 'zamigos' and (storage.foldername(name))[1] = (select auth.uid())::text);

commit;
