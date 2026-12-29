-- Arquivo: supabase/testes/002_zamigos_teste.sql
-- Confere as regras de acesso com três contas: Ana, Bia (zamiga aceita da Ana) e Caio (estranho).
-- Qualquer falha interrompe com "FALHOU". Rode com supabase/testes/rodar.sh, NÃO no painel do Supabase.
\set ON_ERROR_STOP on
\set ana '''00000000-0000-0000-0000-00000000000a'''
\set bia '''00000000-0000-0000-0000-00000000000b'''
\set caio '''00000000-0000-0000-0000-00000000000c'''
\set pub '''10000000-0000-0000-0000-000000000001'''

create function public.confere(p_nome text, p_ok boolean) returns void language plpgsql as $$
begin
  if p_ok is not true then raise exception 'FALHOU: %', p_nome; end if;
  raise notice 'ok: %', p_nome;
end $$;
-- Diz se um comando é recusado, por permissão (42501) ou por não afetar nenhuma linha
create function public.recusado(p_sql text) returns boolean language plpgsql as $$
declare n int;
begin
  execute p_sql; get diagnostics n = row_count; return n = 0;
exception when insufficient_privilege then return true;
end $$;
grant execute on function public.confere(text, boolean), public.recusado(text) to anon, authenticated;

insert into auth.users values (:ana, '{"arroba":"ana"}'), (:bia, '{"arroba":"bia"}'), (:caio, '{"arroba":"caio"}');
insert into storage.objects values ('zamigos', '00000000-0000-0000-0000-00000000000a/f.webp'), ('zamigos', 'solto.webp');

set role authenticated;
select set_config('teste.uid', :ana, false);
update perfil set nome = 'Ana', minibio = 'oi', participa = true where id = :ana;
select confere('não altera perfil dos outros', recusado('update perfil set nome = ''x'' where arroba = ''bia'''));
select confere('não troca o próprio @', recusado('update perfil set arroba = ''outro'' where arroba = ''ana'''));
insert into publicacao (id, autor_id, tipo, nome_planta, data) values (:pub, :ana, 'PLANTA', 'Jiboia', '2026-12-29');
select confere('não acha quem não participa', pedir_para_seguir('bia') = 'nao_encontrado');
select confere('não segue a si mesma', pedir_para_seguir('@ana') = 'voce_mesmo');

select set_config('teste.uid', :bia, false);
select confere('sem participar, não pede', pedir_para_seguir('ana') = 'nao_participa');
update perfil set nome = 'Bia', participa = true where id = :bia;
select confere('pede para seguir', pedir_para_seguir(' @ANA ') = 'enviado');
select confere('pedido repetido', pedir_para_seguir('ana') = 'ja_existe');
select confere('pendente: não vê perfil', not exists (select 1 from perfil where id = :ana));
select confere('pendente: não vê publicação', not exists (select 1 from publicacao));
select confere('pendente: não vê foto', not exists (select 1 from storage.objects));
select confere('pendente: não vê nome', (select nome is null and arroba = 'ana' from minhas_relacoes()));
select confere('não se aceita sozinha', recusado('update seguir set aceito = true'));
select aceitar_pedido(:ana);
select aceitar_pedido(:bia);
select confere('continua pendente', not exists (select 1 from seguir where aceito));
select confere('não cria relação direto', recusado('insert into seguir (seguidor_id, seguido_id, aceito) values (auth.uid(), ''00000000-0000-0000-0000-00000000000c'', true)'));

select set_config('teste.uid', :ana, false);
select confere('Ana vê o pedido', (select count(*) = 1 from notificacoes() where tipo = 'PEDIDO' and arroba = 'bia'));
select aceitar_pedido(:bia);

select set_config('teste.uid', :bia, false);
select confere('aceita: vê perfil', (select seguidores = 1 and nome = 'Ana' from perfil_do_zamigo(:ana)));
select confere('aceita: vê feed', (select count(*) = 1 from feed(false)) and not exists (select 1 from feed(true)));
select confere('aceita: vê só a foto da Ana', (select count(*) = 1 from storage.objects));
select confere('não publica em nome da Ana', recusado('insert into publicacao (id, autor_id, tipo, nome_planta, data) values (gen_random_uuid(), ''00000000-0000-0000-0000-00000000000a'', ''REGA'', ''x'', now())'));
select confere('não apaga publicação da Ana', recusado('delete from publicacao'));
select confere('não altera publicação da Ana', recusado('update publicacao set nome_planta = ''x'''));
select confere('não envia foto na pasta da Ana', recusado('insert into storage.objects values (''zamigos'', ''00000000-0000-0000-0000-00000000000a/x.webp'')'));
select confere('não apaga foto da Ana', recusado('delete from storage.objects'));
insert into curtida (publicacao_id, autor_id) values (:pub, :bia);
insert into comentario (publicacao_id, autor_id, texto) values (:pub, :bia, 'Linda!');
select confere('não curte em nome de outro', recusado('insert into curtida (publicacao_id, autor_id) select id, autor_id from publicacao'));
select confere('contagens', (select curtidas = 1 and curti and comentarios = 1 from feed(false)));

select set_config('teste.uid', :caio, false);
update perfil set participa = true where id = :caio;
select confere('estranho não vê perfis', (select count(*) = 1 from perfil));
select confere('estranho não vê perfil pela função', not exists (select 1 from perfil_do_zamigo(:ana)));
select confere('estranho não vê publicações', not exists (select 1 from publicacao) and not exists (select 1 from feed(false)));
select confere('estranho não vê curtidas e comentários', not exists (select 1 from curtida) and not exists (select 1 from comentario) and not exists (select 1 from comentarios_da_publicacao(:pub)));
select confere('estranho não vê relações', not exists (select 1 from seguir) and not exists (select 1 from minhas_relacoes()));
select confere('estranho não vê fotos', not exists (select 1 from storage.objects));
select confere('estranho não tem notificações', not exists (select 1 from notificacoes()));
select confere('estranho não curte', recusado(format('insert into curtida (publicacao_id, autor_id) values (%L, auth.uid())', :pub)));
select confere('estranho não comenta', recusado(format('insert into comentario (publicacao_id, autor_id, texto) values (%L, auth.uid(), ''oi'')', :pub)));

select set_config('teste.uid', :ana, false);
select confere('Ana vê curtida e comentário', (select count(*) = 2 from notificacoes() where tipo in ('CURTIU', 'COMENTOU')));
select confere('Ana vê o nome em comentário', (select autor_arroba = 'bia' and posso_apagar from comentarios_da_publicacao(:pub)));
delete from comentario where publicacao_id = :pub;
select confere('dona apaga comentário na publicação dela', not exists (select 1 from comentario));
update perfil set minibio = 'nova' where id = :ana;
select set_config('teste.uid', :bia, false);
select confere('Bia é avisada', (select array_agg(tipo order by tipo) = array['ACEITOU', 'PERFIL', 'PLANTA_NOVA'] from notificacoes()));

select set_config('teste.uid', :ana, false);
delete from seguir where seguidor_id = :bia;
select set_config('teste.uid', :bia, false);
select confere('removida: perde o acesso', not exists (select 1 from publicacao) and not exists (select 1 from storage.objects));

select pedir_para_seguir('ana');
select set_config('teste.uid', :ana, false);
select aceitar_pedido(:bia);
select sair_dos_zamigos();
select confere('sair apaga o que foi compartilhado', not exists (select 1 from publicacao) and not exists (select 1 from seguir) and (select nome is null and not participa from perfil));
select set_config('teste.uid', :bia, false);
select apagar_minha_conta();
reset role;
select confere('conta apagada, só a dela', (select count(*) = 2 from auth.users) and not exists (select 1 from perfil where arroba = 'bia'));

set role anon;
select set_config('teste.uid', '', false);
select confere('sem login, nada', recusado('select * from publicacao') and recusado('select feed(false)') and recusado('select apagar_minha_conta()'));
reset role;
