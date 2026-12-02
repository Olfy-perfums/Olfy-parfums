# Olfy Parfums — Banco de dados completo

Tecnologia: **Room (SQLite)**, o padrão do Android para Kotlin. Os dados passam a ficar gravados no aparelho (arquivo `olfy.db`) em vez de em memória.

> **Status honesto:** eu li as 24 telas/classes do projeto e montei tudo em cima delas. O esquema SQL foi **executado e testado** (fluxo carrinho → pedido → estoque → dashboard, mais as regras de integridade), e as 55 consultas dos DAOs foram **validadas contra o esquema**. Porém **não consegui compilar o Kotlin aqui** (sem Android SDK/rede). Então a primeira sincronização do Gradle no seu Android Studio é o teste real; se aparecer algum erro, me mande a mensagem que eu corrijo.

---

## 1. O que eu analisei e o que mudou na sua estrutura

| Sua tabela | Como ficou | Por quê |
|---|---|---|
| `adm` | `adm` — `gmail`→`email`, `senha`→`senha_hash`, **+** `ativo`, `criado_em` | Senha nunca é gravada pura (PBKDF2 + sal). `email` porque nem todo e-mail é Gmail |
| `adm_estoque` (nome_produto, quantidade, descrição, preço) | `adm_estoque` por **tamanho** (`variacao_id`), **+** `quantidade_minima`, `preco_custo`, `adm_id`, `atualizado_em`. Saíram nome/descrição/preço (vêm do produto por chave estrangeira) | Evita dado duplicado e divergente. Mais `estoque_movimento` (histórico de entradas/saídas) |
| `usuário` | `usuario` **+** `cpf`, `telefone`, `ativo`, `criado_em` | A tela de login aceita "E-mail ou CPF" |
| `produto` (nome, preço, descrição, categorias) | `produto` com `marca_id`, `categoria_id` (chaves estrangeiras), **+** `tags`, `cor_hex`, `imagem_res`, `imagem_uri`, `destaque`, `ativo`, datas | O app já tinha marca, tags, cor do frasco, imagem, "mais vendidos" |
| `carrinho` (id perfume, total preço, quantidade) | `carrinho` (`usuario_id`, `status`) **+** `carrinho_item` (`variacao_id`, `quantidade`, `preco_unitario`, `preco_antigo`) | Um carrinho tem **vários** perfumes; o total é a soma dos itens (view `v_carrinho_total`), então não fica desatualizado |

**Tabelas novas (o app precisava delas):**

| Tabela | Usada em |
|---|---|
| `marca` | Lista/detalhes de perfumes (20 marcas) |
| `categoria` | Home, Categorias, Admin → Categorias (nome, descrição, ativo, marcas, imagem) |
| `nota_olfativa`, `produto_nota`, `categoria_nota` | Chips de notas nos detalhes e nos formulários do admin |
| `produto_variacao` | Botões **50 ml / 100 ml** da tela de detalhes (cada tamanho com preço próprio) |
| `favorito` | Coração da tela de detalhes (antes só mostrava um Toast) |
| `pedido`, `pedido_item`, `pagamento` | Pagamento → Pagamento concluído → Acompanhar pedido → Dashboard |
| `estoque_movimento` | Baixa automática de estoque a cada venda |
| `quiz_resultado` | As 6 respostas do quiz + perfil obtido |

### Diagrama

```mermaid
erDiagram
    adm ||--o{ adm_estoque : atualiza
    usuario ||--o{ carrinho : tem
    usuario ||--o{ pedido : faz
    usuario ||--o{ favorito : marca
    usuario ||--o{ quiz_resultado : responde
    marca ||--o{ produto : possui
    categoria ||--o{ produto : agrupa
    produto ||--|{ produto_variacao : "50ml e 100ml"
    produto ||--o{ produto_nota : tem
    nota_olfativa ||--o{ produto_nota : compoe
    produto_variacao ||--|| adm_estoque : "saldo"
    produto_variacao ||--o{ carrinho_item : entra
    carrinho ||--|{ carrinho_item : contem
    pedido ||--|{ pedido_item : contem
    pedido ||--|| pagamento : "pago por"
    produto ||--o{ favorito : "e favoritado"
```

### Regras de integridade que o banco garante
- E-mail e CPF de usuário **não repetem**; nome de categoria e marca também não.
- Estoque **nunca fica negativo** (a baixa só acontece se houver saldo, dentro de uma transação — se um item faltar, o pedido inteiro é desfeito).
- Perfume **já vendido não é apagado de verdade**: é desativado, e o `pedido_item` guarda uma "foto" (nome, marca, preço) para o histórico nunca quebrar.
- Categoria com perfumes **não pode ser excluída** (o app orienta a desativar).
- Número do cartão e CVV **não são gravados** — só os 4 últimos dígitos.

---

## 2. Passo a passo para aplicar

### Caminho rápido (recomendado): projeto já pronto
Já apliquei todas as alterações abaixo numa cópia do seu projeto: **`Olfy-parfums-com-banco.zip`**.
1. Extraia e abra a pasta `Olfy-parfums-main` no Android Studio.
2. **File → Sync Project with Gradle Files** (baixa o Room e o KSP; precisa de internet).
3. **Desinstale o app do emulador** (ou *Clear storage*), depois rode. Pule para o [passo 7](#7-testar).

### Caminho manual (se preferir aplicar no seu projeto atual)

#### Passo 1 — Gradle
`build.gradle.kts` (raiz), dentro de `plugins { }`:
```kotlin
id("com.google.devtools.ksp") version "1.9.24-1.0.20" apply false
```
`app/build.gradle.kts`:
```kotlin
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    id("com.google.devtools.ksp")          // novo
}

ksp { arg("room.schemaLocation", "$projectDir/schemas") }   // novo (fora de android { })

dependencies {
    // ...suas dependências atuais...
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")
}
```
> A versão do KSP precisa acompanhar o Kotlin do projeto (você usa 1.9.24 → `1.9.24-1.0.20`). Se um dia atualizar o Kotlin, atualize o KSP junto.

#### Passo 2 — Copiar os arquivos novos
Para `app/src/main/java/com/example/olfy/`:

| Arquivo | Conteúdo |
|---|---|
| `data/Entities.kt` | As 18 tabelas |
| `data/Daos.kt` | Todas as consultas SQL |
| `data/OlfyDatabase.kt` | Abre o banco + `Seguranca` (hash de senha) |
| `data/Seed.kt` | Carga inicial (usa seu catálogo atual) |
| `Repositorio.kt` | Objetos que as telas usam: `Catalogo`, `Categorias`, `CarrinhoStore`, `Sessao`, `Painel`, `Auth`, `Favoritos`, `QuizRepo`, `Imagens`, `Recursos` |
| `OlfyApp.kt` | `Application` que dá acesso ao contexto |

Os objetos de `Repositorio.kt` mantêm **os mesmos nomes e métodos** que você já usava (`Catalogo.categoria(...)`, `Catalogo.buscar(...)`, `CarrinhoStore.total`...). Por isso **Home, ListaPerfumes, CategoriasLoja, AdminPerfumes e Carrinho quase não mudam**.

#### Passo 3 — AndroidManifest.xml
```xml
<application
    android:name=".OlfyApp"
    android:allowBackup="true"
```

#### Passo 4 — Dados.kt
1. `data class Produto`: acrescente no final `val id: Long = 0` (depois de `val uri: String? = null,`).
2. `data class Categoria`: acrescente no final `val id: Long = 0`.
3. `data class ItemCarrinho`: acrescente no final `val id: Long = 0`.
4. Renomeie `object Catalogo` → `object CatalogoInicial` (vira só a fonte da carga inicial).
5. **Apague** do arquivo os objetos `Categorias`, `Sessao`, `Painel` e `CarrinhoStore` (agora estão no `Repositorio.kt`).

#### Passo 5 — Ajustar as telas

| Arquivo | O que mudar |
|---|---|
| `Login.kt` | No `else`: `val erro = Auth.entrar(email, senha)`; se `erro != null` → Toast, senão abre `InicioQuiz` |
| `CriarConta.kt` | No `else`: `Auth.registrar(nome, email, senha)`; Toast com o erro ou "Conta criada!" |
| `RecuperarSenha.kt` | No `else`: `Auth.alterarSenha(email, atual, nova)` |
| `Configuracoes.kt` | `rowAdmin` só visível se `Sessao.isAdmin`; no "Sair" troque `Sessao.email = ""` por `Sessao.sair()` |
| `Carrinho.kt` | `−` → `CarrinhoStore.alterarQtd(item, -1)`; `+` → `alterarQtd(item, +1)`; lixeira → `CarrinhoStore.remover(item)` |
| `Pagamento.kt` | Ver bloco abaixo |
| `DetalhesProduto.kt` | Favorito: `Favoritos.eh(produto)` ao abrir e `Favoritos.alternar(produto)` no clique. No "Adicionar": checar `Catalogo.estoque(produto, ml)` |
| `Quiz.kt` | Antes de abrir o resultado: `QuizRepo.salvar(respostas)` |
| `QuizResultado.kt` | `Catalogo.nichos[0]`… → `Catalogo.porNomes("Home Intense", "212 VIP Black", "Sauvage")` (idem para baunilha, árabes e recomendados) |
| `FormPerfume.kt` | Ver bloco abaixo |
| `AdminCategorias.kt` | Alternar ativo: `Categorias.salvar(c)`; excluir: `if (Categorias.excluir(c)) … else Toast "tem perfumes"` |
| `FormCategoria.kt` | `lista.add(...)` → `Categorias.salvar(Categoria(...))`; ao editar, chame `Categorias.salvar(existente)`; duplicada: `it.id != (existente?.id ?: 0L)` |
| `AdminDashboard.kt` | `statUsuarios` → `Painel.usuarios().toString()` |
| `LineChartView.kt` | `val max = maxOf(2.5f, ceil(valores.max()*2f)/2f)` — senão vendas acima de R$ 2,5 mil estouram o gráfico |

**Pagamento.kt** — substitua `CarrinhoStore.finalizar(); startActivity(...); finish()` por:
```kotlin
val metodo = when (grupo.checkedRadioButtonId) {
    R.id.rbPix -> "PIX"
    R.id.rbBoleto -> "BOLETO"
    else -> "CARTAO"
}
val final4 = if (cartao)
    findViewById<EditText>(R.id.edtNumeroCartao).text.filter { it.isDigit() }.takeLast(4).toString()
else null
val pais = findViewById<Spinner>(R.id.spinnerPais).selectedItem as String
if (CarrinhoStore.finalizar(metodo, final4, pais) < 0) {
    Toast.makeText(this, CarrinhoStore.ultimoErro ?: "Não foi possível concluir o pedido", Toast.LENGTH_LONG).show()
} else {
    startActivity(Intent(this, PagamentoConcluido::class.java))
    finish()
}
```

**FormPerfume.kt** — no `Produto(...)` troque o `uri` e o salvamento:
```kotlin
// copia a imagem da galeria para a pasta do app (o URI da galeria expira quando o app fecha)
uri = uri?.let { if (it.scheme == "file") it.toString() else Imagens.copiar(this, it) }
...
if (Catalogo.salvar(novo, antigo) < 0) {
    edtNome.error = "Já existe um perfume com esse nome, marca e categoria"
} else {
    Toast.makeText(this, "Perfume salvo", Toast.LENGTH_SHORT).show()
    finish()
}
```
> Importante: sem a cópia da imagem, uma foto escolhida pelo admin **some** depois de reiniciar o app — com os dados salvos no banco isso passaria a ser um bug visível.

#### Passo 6 — Sincronizar e rodar
**Sync Gradle → Rebuild Project → desinstalar o app antigo → Run.** Na primeira abertura o `Seed.kt` cria as 4 categorias, os 34 perfumes (20 marcas, variações de 100/50 ml, notas e 20 unidades de estoque cada) e duas contas de teste.

---

## 7. Testar

**Contas de demonstração** (criadas pelo `Seed.kt` — troque ou remova antes de publicar):

| Perfil | E-mail | Senha |
|---|---|---|
| Administrador | `admin@olfy.com` | `admin123` |
| Cliente | `cliente@olfy.com` | `123456` |

**Roteiro de teste:**
1. Crie uma conta nova → feche e reabra o app → entre com ela (os dados persistem).
2. Login com senha errada → deve mostrar "Senha incorreta".
3. Abra um perfume → ❤ favorito → saia e volte: continua favoritado.
4. Adicione ao carrinho (50 ml e 100 ml do mesmo perfume viram **2 linhas**) → feche o app → o carrinho continua.
5. Pague → "Pagamento concluído" mostra `#00987` → **Configurações → Meus pedidos** abre o pedido.
6. Entre como **admin** → Configurações → Painel administrativo: o dashboard mostra a venda que você acabou de fazer.
7. Admin → Perfumes → adicione um perfume com foto da galeria → feche e reabra o app → a foto continua.
8. Admin → Categorias → tente excluir "Nichos" → deve recusar (tem perfumes).

**Ver o banco por dentro:** Android Studio → **View → Tool Windows → App Inspection → Database Inspector** → escolha `olfy.db`. Dá para ver todas as tabelas e rodar SQL (as consultas prontas estão no fim do `schema.sql`).

---

## 8. Mudanças de comportamento que você vai notar

- **Login agora valida de verdade.** Antes qualquer texto entrava. Agora precisa de conta cadastrada.
- **Painel administrativo só aparece para o admin** (antes qualquer usuário via a linha em Configurações).
- **Carrinho começa vazio.** Antes vinha com dois itens de demonstração (My Way e Prada).
- **Dashboard começa zerado** e cresce com as vendas reais. Sumiram os números fictícios (R$ 48.820, 140 pedidos, 1.250 usuários e os "mais vendidos" fixos).
- **Excluir perfume vendido** só o desativa (preserva o histórico).

## 9. Decisões que tomei (e como mudar)

- **Consultas na thread principal** (`allowMainThreadQueries()`): as telas atuais são síncronas e o volume é pequeno, então isso evita reescrever todas elas. É o atalho mais simples, não o ideal: se o catálogo crescer muito, migre as chamadas para corrotinas (`lifecycleScope` + `Dispatchers.IO`).
- **Preço do 50 ml = 62% do 100 ml**, a mesma regra que a tela de detalhes já usava. Agora fica gravado em `produto_variacao`, e o admin pode ajustar direto no banco.
- **Pagamento é simulado**, como no app original: não há gateway real (cartão/Pix/boleto). O pedido nasce como "Pagamento aprovado".
- **Admin também compra:** no primeiro login, o admin ganha um registro em `usuario` com o mesmo e-mail, porque carrinho e pedido pertencem a um `usuario`.
- **Se alterar o esquema depois** (nova coluna, por exemplo): aumente `version` em `@Database` e escreva uma `Migration`. Os esquemas exportados ficam em `app/schemas/`. Durante o desenvolvimento, desinstalar o app é mais rápido.

## 10. Opcional / próximos passos

- **Tela de estoque do admin** (a tabela `adm_estoque` já está pronta e `Catalogo.salvar(..., estoque = n)` já aceita a quantidade): falta só um campo "Estoque" no `activity_form_perfume.xml`. `Painel.estoqueBaixo()` lista o que está abaixo do mínimo.
- **Campo CPF** no `activity_criar_conta.xml` → passar como 4º parâmetro de `Auth.registrar(...)`.
- **Status do pedido** na tela "Acompanhar pedido": hoje o texto é fixo; a coluna `pedido.status` (`PAGAMENTO_APROVADO`, `EM_PREPARACAO`, `ENVIADO`, `ENTREGUE`) já existe para ligar a isso, e o admin poderia avançar o status.
- **Marcar "Mais vendidos"** pelo admin: a coluna `produto.destaque` já existe; falta um interruptor no formulário.
