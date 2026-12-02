# Olfy – app Android (Kotlin, XML)

Abra a pasta `Olfy-parfums-main` no Android Studio (AGP 8.6.0, SDK 36) e rode no emulador "Medium Phone API 36".

## Telas
**Loja:** Splash · Login · Criar conta · Recuperar senha · Início do quiz · Quiz (6 etapas com fotos) · Resultado do quiz (perfil dinâmico) ·
Home · Categorias · Lista de perfumes / busca · Detalhes do produto · Carrinho · Pagamento · Pagamento concluído · Acompanhar pedido · Configurações

**Painel administrativo** (Configurações → Painel administrativo): Dashboard (gráfico) · Perfumes (buscar, editar, excluir) ·
Adicionar/editar perfume (escolhe imagem da galeria) · Categorias (ativar/desativar, editar, excluir) · Nova categoria

## Imagens
Os 33 frascos foram recortados dos prints do documento `Imgs_perfumes_Olfy.docx` e ficam em `app/src/main/res/drawable-nodpi/p_*.png`.
As fotos do quiz são `q<etapa>_<opção>.png`; categorias `cat_*.png`; coleções `col_*.jpg`, `fam_*.jpg`; banner `banner_home.png`.
Para trocar a imagem de um perfume, substitua o arquivo com o mesmo nome (ou use a tela "Editar perfume").

## Observações
- Os dados (catálogo, categorias, carrinho, alterações do admin) ficam em memória: ao fechar o app voltam ao padrão.
- Os recortes vêm de prints de baixa resolução; com as imagens originais em alta, basta substituir os `p_*.png`.


---

# 💳 Monetização: Stripe + Assinaturas (Clube Olfy) + Rastreio

## O que foi adicionado
- **Pagamento com Stripe Checkout**: ao finalizar, o app abre a página segura do Stripe no navegador. Nenhum dado de cartão passa pelo app. Ao voltar, o app confirma o pagamento no servidor.
- **Clube Olfy (assinaturas mensais)**: Essencial R$ 39,90 · Premium R$ 79,90 · Luxo R$ 149,90, cobradas pelo Stripe (modo subscription). Acesso pelo card na Home e em Configurações. Dá para cancelar no app.
- **Rastreio de entrega**: tela "Acompanhar pedido" com linha do tempo de eventos, código de rastreio e atualização automática (30 s). Em **Configurações → Meus pedidos** ficam todos os pedidos.
- **Servidor PHP** (`servidor_php/`) que guarda a chave secreta do Stripe, cria as sessões de pagamento, recebe o webhook (assinatura HMAC verificada) e consulta o rastreio.

## Como rodar (XAMPP)
1. Copie a pasta `servidor_php` para `C:\xampp\htdocs\olfy` e ligue **Apache + MySQL** no XAMPP.
2. No phpMyAdmin, importe `servidor_php/schema.sql`.
3. Crie uma conta em stripe.com (modo **teste**) e copie a chave secreta (`sk_test_...`) em `servidor_php/config.php` → `stripe_secret`.
4. Teste no navegador: `http://localhost/olfy/retorno.php?ok=1` deve abrir uma página.
5. Rode o app no emulador. O servidor é acessado em `http://10.0.2.2/olfy/` (já configurado em `Config.kt`).
   - Em celular real, troque `SERVIDOR` em `Config.kt` pelo IPv4 do PC (ex.: `http://192.168.0.15/olfy/`) e `base_url` no `config.php`.
6. Cartão de teste do Stripe: `4242 4242 4242 4242`, qualquer validade futura e CVC.

### Webhook (recomendado)
Instale o Stripe CLI e rode `stripe listen --forward-to localhost/olfy/webhook.php`. Ele mostra um `whsec_...`; coloque em `config.php` → `stripe_webhook`.
> Mesmo sem webhook o app funciona: `status_pedido.php` consulta o Stripe diretamente.

## Rastreio
Em `config.php` → `rastreio_provider`:
- `demo` (padrão): linha do tempo simulada (uma etapa a cada 2 minutos).
- `linketrack`: API real de rastreio dos Correios (Link & Track). Coloque seu `user` e `token` (https://linketrack.com/) e informe o código de rastreio do pedido.
- `manual`: você cadastra os eventos em `http://localhost/olfy/admin_despachar.php?token=SUA_SENHA` (troque `admin_token`!).

O código de rastreio de cada pedido pago é definido nesse mesmo painel (`admin_despachar.php`).

## Modo demonstração (sem servidor)
Se o servidor estiver desligado, ao finalizar o app mostra o erro e oferece **"Continuar em modo demo"** (pedido, assinatura e rastreio simulados, sem cobrança). Também dá para forçar em `Config.kt` → `modoDemo = true`.

## Limites desta versão (honestidade)
- Os dados do catálogo, carrinho e login continuam **em memória** (o login é fictício). Pedidos e assinaturas reais ficam no MySQL do servidor, mas o histórico "Meus pedidos" e a assinatura atual do app são mantidos em memória durante a sessão.
- Não foi possível testar com o Stripe e com a Link & Track reais neste ambiente; o servidor foi testado com versões simuladas de ambos. Você precisa usar suas chaves de teste.
- Para publicar de verdade: HTTPS no servidor, senha de admin forte, autenticação real de usuários e conferir as regras do Stripe/Correios.


---

# 🗄️ Banco de dados no app (Room / SQLite) — integrado na v4

O banco que você já tinha (pasta `banco/`: `schema.sql` + `GUIA_BANCO_DE_DADOS.md`) agora está **ligado ao app**:
- **Login e cadastro reais** (senha com hash PBKDF2), recuperação de senha, sessão que sobrevive ao fechar o app.
- **Catálogo, categorias, favoritos, carrinho, estoque e quiz** gravados no banco (arquivo `olfy.db` no aparelho).
- **Pedidos**: ao pagar (Stripe ou demo) o pedido é gravado no banco, o estoque baixa e o painel admin mostra as vendas reais.
- **Painel administrativo** só aparece para o admin; CRUD de perfumes e categorias gravam no banco.

Contas de teste (criadas na 1ª abertura; troque antes de publicar): `admin@olfy.com / admin123` e `cliente@olfy.com / 123456`.

## Dois bancos, cada um com seu papel
- **Room (no celular):** usuários, catálogo, carrinho, favoritos, pedidos, estoque.
- **Servidor PHP (`servidor_php/`, MySQL ou SQLite):** só o que precisa ser seguro: sessões de pagamento Stripe, assinaturas e rastreio. O app liga o pedido local ao pedido do servidor.

## Para rodar
1. Abra no Android Studio e faça **Sync Gradle** (baixa Room e KSP; precisa de internet).
2. **Desinstale o app antigo do emulador** (o banco novo é criado na primeira abertura).
3. Para ver o banco: **View → Tool Windows → App Inspection → Database Inspector**. No Beekeeper dá para abrir uma cópia do `olfy.db` (Device Explorer → `/data/data/com.example.olfy/databases/`), como conexão SQLite.

## Limites
- O Kotlin foi **compilado aqui com stubs** das bibliotecas, e as 49 consultas dos DAOs foram validadas contra o `schema.sql`; mas o processador do Room (KSP) e o Gradle só rodam no seu Android Studio — o primeiro Sync é o teste real. Se der erro, me mande a mensagem.
- O catálogo é carregado pelo `Seed.kt` só na primeira abertura.


---

# ✅ v5 — o que mudou

## Novidades no app
- **Favoritos**: Configurações → **Meus favoritos** (o coração na tela do perfume grava no banco; precisa estar logado).
- **Clube Olfy de verdade**: a assinatura fica gravada no banco (tabela `assinatura`) e o **desconto vale nas compras** (Essencial 5%, Premium 10%, Luxo 15%), tanto no total do carrinho/pagamento quanto no que o Stripe cobra. Para trocar de plano, cancele o atual (no Stripe o cancelamento é feito no servidor, para parar a cobrança).
- **Painel admin → aba Assinaturas** (e card "Clube Olfy" no Dashboard): assinantes ativos, receita mensal (MRR), novas em 30 dias, canceladas/churn, assinantes por plano e a lista de quem assinou.
- **Configurações → Status do servidor**: diagnóstico que mostra se o servidor está no ar e o que falta (banco, cURL, chave do Stripe, Stripe aceitando a chave).
- O pagamento agora **confere o estoque antes de cobrar** no Stripe.

## Como ligar o servidor (Stripe + rastreio) — jeito mais simples, sem MySQL
1. Abra `servidor_php/iniciar_servidor.bat` no Bloco de Notas e troque `sk_test_COLE_SUA_CHAVE_AQUI` pela sua chave de teste do Stripe (dashboard.stripe.com/test/apikeys → "Chave secreta").
2. Dê dois cliques no `.bat` e **deixe a janela aberta** (usa o PHP do XAMPP, em `C:\xampp\php`; o XAMPP não precisa estar ligado).
3. No navegador do PC abra `http://localhost:8000/ping.php`: tudo deve aparecer `"ok": true`.
4. No app: **Configurações → Status do servidor** deve mostrar ✅. O app tenta sozinho `10.0.2.2:8000` e `10.0.2.2/olfy/` (XAMPP/Apache).
5. Teste: cartão `4242 4242 4242 4242`, validade futura, CVC qualquer.
- Se preferir MySQL (XAMPP ou o `tsi_004`): rode `servidor_php/schema.sql` **dentro** do banco escolhido e ajuste `db_dsn`/usuário/senha em `config.php` (a senha só no seu PC, nunca no app).

## Rastreio
- Padrão: **demo** — o servidor gera um código (`OLF000001BR`) e a linha do tempo avança sozinha (uma etapa a cada 2 min). Também funciona no modo demo do app, sem servidor.
- Real: `rastreio_provider = linketrack` em `config.php`, com seu usuário/token em linketrack.com, e o código dos Correios cadastrado em `admin_despachar.php`.

## Banco do app
- O banco foi para a **versão 2** (nova tabela `assinatura`). Ao abrir, o banco antigo é **recriado** (dados de teste somem e o seed repopula). Se já estava logado, o app desloga sozinho.
- Os dados de assinaturas do painel admin vêm do banco **deste aparelho**. Num app em produção com vários aparelhos, o ideal é o admin ler do servidor.

## Ainda não testado de verdade
Compilação (Kotlin) e consultas SQL foram validadas aqui; o Gradle/Room e o Stripe/Link&Track reais só rodam no seu ambiente.
