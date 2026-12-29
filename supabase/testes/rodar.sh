#!/bin/sh
# Arquivo: supabase/testes/rodar.sh
# Testa os scripts SQL num banco Postgres temporário. Uso: supabase/testes/rodar.sh (precisa do psql e de um Postgres local)
set -e
cd "$(dirname "$0")/.."
dropdb --if-exists zamigos_teste
createdb zamigos_teste
for arquivo in testes/preparar.sql 001_perfil.sql 002_zamigos.sql testes/002_zamigos_teste.sql \
  003_copia_do_jardim.sql testes/003_copia_do_jardim_teste.sql; do
  psql -q -v ON_ERROR_STOP=1 -d zamigos_teste -f "$arquivo" -o /dev/null
done
dropdb zamigos_teste
echo "Todas as regras de acesso passaram."
