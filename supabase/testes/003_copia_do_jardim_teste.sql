-- Arquivo: supabase/testes/003_copia_do_jardim_teste.sql
-- Confere que ninguém lê nem altera a cópia de outra pessoa, nem mesmo uma zamiga aceita.
-- Roda depois do 002_zamigos_teste.sql e usa as funções "confere" e "recusado" dele. NÃO rode no painel do Supabase.
\set ON_ERROR_STOP on
\set dani '''00000000-0000-0000-0000-00000000000d'''
\set eva '''00000000-0000-0000-0000-00000000000e'''

insert into auth.users values (:dani, '{"arroba":"dani"}'), (:eva, '{"arroba":"eva"}');
update perfil set participa = true where id in (:dani, :eva);
insert into seguir (seguidor_id, seguido_id, aceito, aceito_em) values (:eva, :dani, true, now());

set role authenticated;
select set_config('teste.uid', :dani, false);
insert into copia_jardim values (:dani, 'p1', 'PLANTA', '{"nome":"Jiboia"}', null, 1);
insert into storage.objects values ('jardim', '00000000-0000-0000-0000-00000000000d/f.webp');
select confere('cópia: a dona vê a própria', (select count(*) = 1 from copia_jardim));
select confere('cópia: a dona vê a própria foto', (select count(*) = 1 from storage.objects where bucket_id = 'jardim'));

select set_config('teste.uid', :eva, false);
select confere('cópia: a relação de zamiga existe', sou_zamigo_de(:dani));
select confere('cópia: zamiga não vê', not exists (select 1 from copia_jardim));
select confere('cópia: zamiga não vê a foto', not exists (select 1 from storage.objects where bucket_id = 'jardim'));
select confere('cópia: zamiga não altera', recusado('update copia_jardim set tipo = ''REGISTRO'''));
select confere('cópia: zamiga não apaga', recusado('delete from copia_jardim'));
select confere('cópia: zamiga não grava em nome da dona', recusado('insert into copia_jardim values (''00000000-0000-0000-0000-00000000000d'', ''x'', ''PLANTA'', ''{}'', null, 1)'));
select confere('cópia: zamiga não envia foto na pasta da dona', recusado('insert into storage.objects values (''jardim'', ''00000000-0000-0000-0000-00000000000d/x.webp'')'));
select confere('cópia: zamiga não apaga a foto', recusado('delete from storage.objects where bucket_id = ''jardim'''));
insert into copia_jardim values (:eva, 'p1', 'PLANTA', '{}', null, 1);
select confere('cópia: não passa a própria linha para outra pessoa', recusado('update copia_jardim set dono_id = ''00000000-0000-0000-0000-00000000000d'', item_id = ''p2'''));

select set_config('teste.uid', :dani, false);
select apagar_minha_conta();
reset role;
select confere('cópia: apagar a conta apaga só a cópia dela', (select count(*) = 1 and bool_and(dono_id = :eva) from copia_jardim));

set role anon;
select set_config('teste.uid', '', false);
select confere('cópia: sem login, nada', recusado('select * from copia_jardim'));
reset role;
