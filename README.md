# Zamiopédia

> Antes chamado Zamypedia. O nome mudou na terceira entrega, mas o pacote do app (`br.com.zamypedia`), o repositório e o banco do celular continuam com o nome antigo, para que a versão nova instale por cima da antiga sem perder o jardim.

App Android de cultivo de plantas domésticas, para uso pessoal e de pequenos grupos, sem fins comerciais.

**Pilha técnica (aprovada em 23/11/2026):** Kotlin, Jetpack Compose, Room (banco no celular), Supabase no plano gratuito (contas e, depois, sincronização e catálogo).

## O que já funciona (primeira entrega)

- Criar conta (e-mail, @ e senha) com aviso de @ disponível, e entrar.
- Barra inferior com as quatro abas: Perfil, Meu Jardim, Linha do tempo e Os Jardins. Perfil, Linha do tempo e Os Jardins ainda mostram "em breve".
- Meu Jardim: grade de três colunas, filtro Tenho, Já tive e Quero ter, e três formas de ordenar.
- Adicionar, editar e excluir planta, com foto da câmera ou da galeria. A foto é comprimida (WebP, até 1280 px) e perde a localização GPS.
- Depois do primeiro login, o jardim funciona sem internet. Nesta entrega as plantas ficam só no celular: desinstalar o app apaga o jardim.

## O que chega na segunda entrega

- Ficha da planta com três abas: **Informações** (Bloco 01: taxonomia, luz, água, solo, nutrientes, sinais nas folhas, pragas e doenças), **História** (Bloco 02: desde quando está em casa, com só o ano obrigatório, situação de floração e datas em que floresceu) e **Cuidados** (Bloco 03: Reguei, Adubei, Podei, Troquei de vaso e Limpei as folhas, com a data de hoje ou outra escolhida no calendário, e histórico com opção de apagar).
- Lembretes que aprendem o ritmo de cada cuidado: com dois registros ou mais, o app calcula o intervalo médio das últimas 5 datas e prevê a próxima. Com menos de dois registros não há lembrete.
- Um único aviso por dia, às 8h, juntando todos os cuidados que vencem. Funciona sem internet.
- Configurações (engrenagem no Perfil): ligar ou desligar cada tipo de lembrete, mudar o horário do aviso e sair da conta.
- O banco do celular passa para a versão 2. As plantas da primeira entrega são mantidas.
- Testes do cálculo dos lembretes em `app/src/test`. No Android Studio, clique com o botão direito em `CalculoLembretesTest` e escolha **Run**.

## O que chega na terceira entrega (feedback da usuária de teste)

- **Nome e ícone:** o app passa a se chamar Zamiopédia, com ícone de zamioculca desenhado a partir da foto enviada pela usuária. O desenho é gerado por `ferramentas/gerar_icone.py`.
- **Meu Jardim** lembra a última ordenação escolhida.
- **Aba Informações:** hierarquia taxonômica em campos separados (Reino, Divisão/Filo, Classe, Ordem, Família, Subfamília, Gênero, Espécie) e listas de opções no lugar das caixas de texto: Luz (uma), Tipo de vaso (uma), Solo (várias), Camada de drenagem (uma) e Camada de cobertura (várias), em ordem alfabética. Um campo de Anotações livre guarda o que estava escrito nas caixas antigas.
- **Aba História:** desde quando está em casa, data da morte (com só o ano obrigatório) e possíveis motivos. Ao informar a morte, uma planta "Tenho" passa para "Já tive".
- **Aba Cuidados:** a floração veio da História para cá. Todo registro aceita foto opcional. Reguei pede o tipo de rega, Adubei os nutrientes (mais "Outros"), Troquei de vaso o tipo do vaso novo (e atualiza a aba Informações). Novos registros: Identifiquei uma doença (sintomas), Identifiquei uma praga e Como tratei (título e descrição, com as doenças e pragas da planta como sugestão de título).
- **Perfil:** foto, nome, @, minibio de até 150 caracteres e o plantômetro (quantas plantas tem, já teve e quer ter). Em Configurações, a opção **Alterar perfil**. Nome, minibio e foto ficam só no celular por enquanto.
- O banco do celular passa para a versão 3. As plantas e registros da segunda entrega são mantidos.
- Listas de opções ficam em `app/src/main/java/br/com/zamypedia/dados/Opcoes.kt`, com testes em `OpcoesTest`.

## Como rodar pela primeira vez

### 1. Supabase (uma vez só, para a equipe toda)

1. Crie uma conta gratuita em https://supabase.com (não é preciso cartão).
2. Clique em **New project**. Em **Region**, escolha **South America (São Paulo)**. Anote a senha do banco num lugar seguro.
3. No menu lateral, abra **SQL Editor**, cole todo o arquivo `supabase/001_perfil.sql` e clique em **Run**.
4. Em **Project Settings > API**, copie o **Project URL** e a chave **anon public**. Nunca use nem compartilhe a chave **service_role**.
5. Opcional: em **Authentication > Sign In / Providers > Email**, a opção **Confirm email** vem ligada. Com ela ligada, quem cria a conta recebe um e-mail e só consegue entrar depois de confirmar. Para um grupo pequeno pode ficar ligada.

### 2. Android Studio (em cada computador)

1. Instale o Android Studio (gratuito): https://developer.android.com/studio
2. **File > Open** e escolha esta pasta. Espere o Android Studio baixar o que precisa (a primeira vez demora).
3. Abra o arquivo `local.properties` na raiz do projeto (o Android Studio cria sozinho) e acrescente as duas linhas de `local.properties.exemplo`, com o endereço e a chave anon do passo 1.4. Esse arquivo não vai para o GitHub.
4. Conecte um celular Android 8 ou mais novo com a **Depuração USB** ligada, ou crie um emulador em **Device Manager**, e clique em **Run** (▶).

## Distribuir para o grupo

O passo a passo para gerar o APK assinado e instalar nos celulares está em [DISTRIBUIR.md](DISTRIBUIR.md).

## Organização das pastas

| Pasta | O que tem |
| --- | --- |
| `app/src/main/java/br/com/zamypedia/ui/` | Telas (conta, jardim, perfil, configurações, navegação, tema) |
| `app/src/main/java/br/com/zamypedia/dados/Opcoes.kt` | Listas de opções (luz, solo, sintomas, pragas...) |
| `app/src/main/java/br/com/zamypedia/dados/local/` | Banco do celular (Room) e sessão |
| `app/src/main/java/br/com/zamypedia/dados/nuvem/` | Conexão com o Supabase |
| `app/src/main/java/br/com/zamypedia/lembretes/` | Cálculo dos lembretes e aviso diário |
| `app/src/main/java/br/com/zamypedia/util/Fotos.kt` | Compressão das fotos |
| `supabase/` | Scripts SQL para colar no painel do Supabase |
| `ferramentas/` | Script que gera o ícone do app |

## Segurança e privacidade

- A chave anon fica no app, o que é normal. Quem protege os dados são as regras de segurança (RLS) do banco.
- Coletamos só e-mail, @ e senha. A senha é guardada criptografada pelo Supabase.
- As fotos não guardam a localização de onde foram tiradas.
