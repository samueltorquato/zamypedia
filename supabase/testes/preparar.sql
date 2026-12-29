-- Arquivo: supabase/testes/preparar.sql
-- Imita, num Postgres comum, o mínimo do Supabase que os scripts usam. NÃO rode no painel do Supabase.
create role anon; create role authenticated;
create schema auth; create schema storage;
create table auth.users (id uuid primary key, raw_user_meta_data jsonb);
create function auth.uid() returns uuid language sql stable as $$ select nullif(current_setting('teste.uid', true), '')::uuid $$;
create table storage.buckets (id text primary key, name text, public boolean, file_size_limit bigint, allowed_mime_types text[]);
create table storage.objects (bucket_id text, name text);
alter table storage.objects enable row level security;
create function storage.foldername(name text) returns text[] language sql immutable
  as $$ select (string_to_array(name, '/'))[1 : cardinality(string_to_array(name, '/')) - 1] $$;
grant usage on schema public, auth, storage to anon, authenticated;
grant all on storage.objects to authenticated;
-- O Supabase dá acesso amplo às tabelas novas, e o RLS é que limita
alter default privileges in schema public grant all on tables to anon, authenticated;
alter default privileges in schema public grant all on functions to anon, authenticated;
