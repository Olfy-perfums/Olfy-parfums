package com.example.olfy

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import android.graphics.Color
import android.net.Uri
import com.example.olfy.data.AdmEstoqueEntity
import com.example.olfy.data.AssinaturaEntity
import com.example.olfy.data.AssinaturaLinha
import com.example.olfy.data.AssinaturaPlano
import com.example.olfy.data.CarrinhoEntity
import com.example.olfy.data.CarrinhoItemEntity
import com.example.olfy.data.CategoriaEntity
import com.example.olfy.data.CategoriaNotaEntity
import com.example.olfy.data.EstoqueMovimentoEntity
import com.example.olfy.data.FavoritoEntity
import com.example.olfy.data.MarcaEntity
import com.example.olfy.data.NotaEntity
import com.example.olfy.data.OlfyDatabase
import com.example.olfy.data.PagamentoEntity
import com.example.olfy.data.PedidoEntity
import com.example.olfy.data.PedidoItemEntity
import com.example.olfy.data.ProdutoEntity
import com.example.olfy.data.ProdutoNotaEntity
import com.example.olfy.data.ProdutoView
import com.example.olfy.data.QuizResultadoEntity
import com.example.olfy.data.Seguranca
import com.example.olfy.data.UsuarioEntity
import com.example.olfy.data.VariacaoEntity
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID
import java.util.concurrent.Callable

private val db: OlfyDatabase get() = OlfyDatabase.get(OlfyApp.instance)

private fun agora() = System.currentTimeMillis()
private fun arredondar(v: Double) = Math.round(v * 100) / 100.0
private fun corParaHex(cor: Int) = String.format("#%06X", cor and 0xFFFFFF)
private fun mlDe(tamanho: String) = tamanho.filter { it.isDigit() }.toIntOrNull() ?: 100

private fun ProdutoView.paraProduto(notas: List<String> = emptyList()) = Produto(
    nome = nome,
    marca = marca,
    preco = preco,
    cor = runCatching { Color.parseColor(corHex) }.getOrDefault(Color.parseColor("#F4B6C2")),
    tags = tags,
    img = Recursos.id(imagemRes),
    categoria = categoria,
    descricao = descricao,
    notas = notas,
    uri = imagemUri,
    id = id
)

/** Igual a paraProduto, mas já carregando as notas olfativas (usado nas telas de detalhe/edição). */
private fun ProdutoView.completo() = paraProduto(db.notaDao().notasDoProduto(id))

// ============================================================ recursos / imagens

object Recursos {
    /** "p_liz" -> R.drawable.p_liz (0 se não existir). */
    fun id(nome: String?): Int {
        if (nome.isNullOrBlank()) return 0
        val ctx = OlfyApp.instance
        return ctx.resources.getIdentifier(nome, "drawable", ctx.packageName)
    }

    /** R.drawable.p_liz -> "p_liz". */
    fun nome(id: Int): String? =
        if (id == 0) null else runCatching { OlfyApp.instance.resources.getResourceEntryName(id) }.getOrNull()
}

object Imagens {
    /**
     * Copia a imagem escolhida na galeria para a pasta privada do app e devolve o URI do arquivo.
     * Necessário porque o URI da galeria perde a permissão quando o app fecha.
     */
    fun copiar(ctx: Context, origem: Uri): String? {
        return try {
            val pasta = File(ctx.filesDir, "perfumes").apply { mkdirs() }
            val destino = File(pasta, "${UUID.randomUUID()}.jpg")
            val entrada = ctx.contentResolver.openInputStream(origem) ?: return null
            entrada.use { i -> destino.outputStream().use { o -> i.copyTo(o) } }
            Uri.fromFile(destino).toString()
        } catch (e: Exception) {
            null
        }
    }
}

// ================================================================== sessão

/** Usuário logado, guardado em SharedPreferences (sobrevive ao fechar o app). */
object Sessao {
    private val prefs get() = OlfyApp.instance.getSharedPreferences("sessao", Context.MODE_PRIVATE)

    val usuarioId: Long get() = prefs.getLong("uid", 0)
    val admId: Long get() = prefs.getLong("adm", 0)
    val isAdmin: Boolean get() = admId > 0
    val logado: Boolean get() = usuarioId > 0

    val email: String get() = prefs.getString("email", "") ?: ""
    private val nomeReal: String get() = prefs.getString("nome", "") ?: ""

    val nome: String
        get() = nomeReal.ifBlank {
            email.substringBefore("@").replaceFirstChar { it.uppercase() }.ifBlank { "Cliente Olfy" }
        }

    fun iniciar(usuarioId: Long, nome: String, email: String, admId: Long = 0) {
        prefs.edit().putLong("uid", usuarioId).putString("nome", nome)
            .putString("email", email).putLong("adm", admId).apply()
    }

    fun sair() {
        prefs.edit().clear().apply()
    }
}

// ============================================================= autenticação

/** Todas as funções devolvem `null` em caso de sucesso, ou a mensagem de erro para mostrar no Toast. */
object Auth {
    private fun chave(login: String): String {
        val l = login.trim()
        return if ('@' in l) l.lowercase() else l.filter { it.isDigit() }
    }

    fun registrar(nome: String, email: String, senha: String, cpf: String? = null): String? {
        val e = email.trim().lowercase()
        val c = cpf?.filter { it.isDigit() }?.takeIf { it.isNotEmpty() }
        if ('@' !in e) return "Informe um e-mail válido"
        if (senha.length < 6) return "A senha deve ter pelo menos 6 caracteres"
        if (db.usuarioDao().porLogin(e) != null || db.admDao().porEmail(e) != null) return "E-mail já cadastrado"
        if (c != null && db.usuarioDao().porLogin(c) != null) return "CPF já cadastrado"
        db.usuarioDao().inserir(UsuarioEntity(nome = nome.trim(), email = e, cpf = c, senhaHash = Seguranca.hash(senha)))
        return null
    }

    fun entrar(login: String, senha: String): String? {
        val k = chave(login)

        // 1) administrador (tabela adm)
        val adm = if ('@' in k) db.admDao().porEmail(k) else null
        if (adm != null) {
            if (!Seguranca.confere(senha, adm.senhaHash)) return "Senha incorreta"
            // o admin também pode comprar: mantemos um "usuario" com o mesmo e-mail
            val u = db.usuarioDao().porLogin(adm.email) ?: run {
                db.usuarioDao().inserir(UsuarioEntity(nome = adm.nome, email = adm.email, senhaHash = adm.senhaHash))
                db.usuarioDao().porLogin(adm.email)!!
            }
            Sessao.iniciar(u.id, adm.nome, adm.email, adm.id)
            return null
        }

        // 2) cliente (tabela usuario) — por e-mail ou CPF
        val u = db.usuarioDao().porLogin(k) ?: return "Usuário não encontrado"
        if (!Seguranca.confere(senha, u.senhaHash)) return "Senha incorreta"
        Sessao.iniciar(u.id, u.nome, u.email)
        return null
    }

    fun alterarSenha(email: String, atual: String, nova: String): String? {
        val e = email.trim().lowercase()
        if (nova.length < 6) return "A nova senha deve ter pelo menos 6 caracteres"
        val adm = db.admDao().porEmail(e)
        val usuario = db.usuarioDao().porLogin(e)
        if (adm == null && usuario == null) return "E-mail não encontrado"
        val hashAtual = adm?.senhaHash ?: usuario!!.senhaHash
        if (!Seguranca.confere(atual, hashAtual)) return "Senha atual incorreta"
        val novo = Seguranca.hash(nova)
        adm?.let { db.admDao().atualizarSenha(it.id, novo) }
        usuario?.let { db.usuarioDao().atualizarSenha(it.id, novo) }
        return null
    }
}

// =============================================================== catálogo

/** Mesma API que o antigo `Catalogo` do Dados.kt, mas lendo/gravando no banco. */
object Catalogo {
    val todos: List<Produto> get() = db.produtoDao().todos().map { it.paraProduto() }

    fun unicos(): List<Produto> = todos

    fun destaques(): List<Produto> = db.produtoDao().destaques().map { it.paraProduto() }

    fun categoria(titulo: String): List<Produto> = when (titulo) {
        "Mais vendidos" -> destaques()
        "Todos" -> todos
        else -> db.produtoDao().porCategoria(titulo).map { it.paraProduto() }
    }

    fun buscar(q: String): List<Produto> {
        val t = q.trim().lowercase()
        return todos.filter { "${it.nome} ${it.marca} ${it.tags} ${it.categoria}".lowercase().contains(t) }
    }

    fun achar(nome: String, marca: String, preco: Double): Produto {
        val dao = db.produtoDao()
        val v = dao.porNomeMarcaPreco(nome, marca, preco) ?: dao.porNome(nome) ?: dao.todos().firstOrNull()
        return v?.completo() ?: Produto(nome = "Perfume indisponível", marca = "")
    }

    fun porNome(nome: String): Produto = achar(nome, "", 0.0)

    /** Busca vários perfumes pelo nome (usado nas recomendações do quiz). */
    fun porNomes(vararg nomes: String): List<Produto> =
        nomes.mapNotNull { db.produtoDao().porNome(it)?.paraProduto() }

    /**
     * Exclui o perfume. Se ele já foi vendido, só é desativado (o histórico de pedidos continua intacto);
     * se nunca foi vendido, é apagado de verdade (variações e estoque saem em cascata).
     */
    fun remover(p: Produto) {
        if (p.id == 0L) return
        if (db.produtoDao().contarVendas(p.id) == 0) db.produtoDao().excluir(p.id)
        else db.produtoDao().inativar(p.id, agora())
    }

    /**
     * Cadastra (antigo == null) ou edita um perfume, com variações de 100/50 ml, notas e estoque.
     * Devolve o id, ou -1 se já existir outro perfume com mesmo nome + marca + categoria.
     * `estoque` (opcional) define a quantidade para os dois tamanhos.
     */
    fun salvar(novo: Produto, antigo: Produto?, estoque: Int? = null): Long {
        return try {
            db.runInTransaction(Callable<Long> {
                val marcaId = db.marcaDao().porNome(novo.marca)?.id
                    ?: db.marcaDao().inserir(MarcaEntity(nome = novo.marca))
                val categoria = db.categoriaDao().porNome(novo.categoria)
                    ?: throw IllegalStateException("Categoria inexistente: ${novo.categoria}")

                val id: Long
                if (antigo == null || antigo.id == 0L) {
                    id = db.produtoDao().inserir(
                        ProdutoEntity(
                            nome = novo.nome, marcaId = marcaId, categoriaId = categoria.id, preco = novo.preco,
                            descricao = novo.descricao, tags = novo.tags, corHex = corParaHex(novo.cor),
                            imagemRes = Recursos.nome(novo.img), imagemUri = novo.uri
                        )
                    )
                } else {
                    id = antigo.id
                    val atual = db.produtoDao().entidade(id) ?: throw IllegalStateException("Perfume não encontrado")
                    db.produtoDao().atualizar(
                        atual.copy(
                            nome = novo.nome, marcaId = marcaId, categoriaId = categoria.id, preco = novo.preco,
                            descricao = novo.descricao, tags = novo.tags, corHex = corParaHex(novo.cor),
                            imagemRes = Recursos.nome(novo.img), imagemUri = novo.uri, atualizadoEm = agora()
                        )
                    )
                }
                gravarNotas(id, novo.notas)
                sincronizarVariacoes(id, novo.preco, estoque)
                id
            })
        } catch (e: SQLiteConstraintException) {
            -1L
        }
    }

    private fun gravarNotas(produtoId: Long, notas: List<String>) {
        db.notaDao().limparProduto(produtoId)
        notas.map { it.trim() }.filter { it.isNotEmpty() }.forEachIndexed { i, nome ->
            val notaId = db.notaDao().porNome(nome)?.id ?: db.notaDao().inserir(NotaEntity(nome = nome))
            db.notaDao().ligarProduto(ProdutoNotaEntity(produtoId, notaId, i))
        }
    }

    private fun sincronizarVariacoes(produtoId: Long, preco: Double?, estoque: Int?) {
        if (preco == null) return
        listOf(100 to preco, 50 to arredondar(preco * 0.62)).forEach { (ml, valor) ->
            val existente = db.variacaoDao().porProdutoTamanho(produtoId, ml)
            if (existente == null) {
                val vid = db.variacaoDao().inserir(VariacaoEntity(produtoId = produtoId, tamanhoMl = ml, preco = valor))
                db.estoqueDao().inserir(AdmEstoqueEntity(variacaoId = vid, quantidade = estoque ?: 20))
            } else {
                db.variacaoDao().atualizarPreco(existente.id, valor)
                if (estoque != null) db.estoqueDao().definir(existente.id, estoque, Sessao.admId.takeIf { it > 0 }, agora())
            }
        }
    }

    /** Quantidade em estoque de um perfume num tamanho (para mostrar "últimas unidades", por exemplo). */
    fun estoque(p: Produto, ml: Int = 100): Int {
        val v = db.variacaoDao().porProdutoTamanho(p.id, ml) ?: return 0
        return db.estoqueDao().quantidade(v.id) ?: 0
    }
}

// ============================================================== categorias

object Categorias {
    val lista: List<Categoria> get() = db.categoriaDao().todas().map { it.paraCategoria() }

    fun nomes(): List<String> = db.categoriaDao().ativas().map { it.nome }

    private fun CategoriaEntity.paraCategoria() = Categoria(
        nome = nome, descricao = descricao, ativo = ativo, marcas = marcasDestaque,
        img = Recursos.id(imagemRes), notas = db.notaDao().notasDaCategoria(id).toMutableList(), id = id
    )

    /** Insere (id == 0) ou atualiza. Devolve o id, ou -1 se o nome já existir. */
    fun salvar(c: Categoria): Long {
        return try {
            db.runInTransaction(Callable<Long> {
                val e = CategoriaEntity(
                    id = c.id, nome = c.nome, descricao = c.descricao, ativo = c.ativo,
                    marcasDestaque = c.marcas, imagemRes = Recursos.nome(c.img)
                )
                val id = if (c.id == 0L) db.categoriaDao().inserir(e) else { db.categoriaDao().atualizar(e); c.id }
                db.notaDao().limparCategoria(id)
                c.notas.forEach { nome ->
                    val nid = db.notaDao().porNome(nome)?.id ?: db.notaDao().inserir(NotaEntity(nome = nome))
                    db.notaDao().ligarCategoria(CategoriaNotaEntity(id, nid))
                }
                id
            })
        } catch (e: SQLiteConstraintException) {
            -1L
        }
    }

    /** `false` se a categoria ainda tem perfumes (nesse caso, desative-a em vez de excluir). */
    fun excluir(c: Categoria): Boolean {
        if (db.categoriaDao().contarProdutos(c.id) > 0) return false
        db.categoriaDao().excluir(c.id)
        return true
    }
}

// ============================================================== favoritos

object Favoritos {
    fun eh(p: Produto): Boolean =
        Sessao.logado && p.id > 0 && db.favoritoDao().existe(Sessao.usuarioId, p.id) > 0

    /** Liga/desliga o favorito. Devolve o novo estado. */
    fun alternar(p: Produto): Boolean {
        if (!Sessao.logado || p.id == 0L) return false
        return if (eh(p)) {
            db.favoritoDao().remover(Sessao.usuarioId, p.id); false
        } else {
            db.favoritoDao().inserir(FavoritoEntity(Sessao.usuarioId, p.id)); true
        }
    }

    fun lista(): List<Produto> = db.favoritoDao().doUsuario(Sessao.usuarioId).map { it.paraProduto() }
}

// =============================================================== carrinho

object CarrinhoStore {
    private class SemEstoque(val nome: String) : RuntimeException()

    /** Mensagem do último `finalizar()` que falhou (ex.: estoque insuficiente). */
    var ultimoErro: String? = null
        private set

    private fun carrinhoId(): Long {
        val uid = Sessao.usuarioId
        check(uid > 0) { "Nenhum usuário logado" }
        return db.carrinhoDao().aberto(uid)?.id ?: db.carrinhoDao().inserir(CarrinhoEntity(usuarioId = uid))
    }

    val itens: List<ItemCarrinho>
        get() {
            if (!Sessao.logado) return emptyList()
            return db.carrinhoDao().itens(carrinhoId()).map { v ->
                val produto = db.produtoDao().porId(v.produtoId)?.paraProduto() ?: Produto(nome = "Perfume", marca = "")
                ItemCarrinho(produto, v.preco, v.precoAntigo, v.quantidade, "${v.tamanhoMl}ml", v.id)
            }
        }

    val total: Double get() = itens.sumOf { it.preco * it.qtd }
    val quantidade: Int get() = itens.sumOf { it.qtd }

    /** Preço unitário já com o desconto do Clube Olfy (se o usuário for assinante). */
    fun precoFinal(item: ItemCarrinho, pct: Int = Clube.percentualDesconto()): Double =
        arredondar(item.preco * (100 - pct) / 100.0)

    /** Total a pagar (soma dos preços unitários com desconto × quantidade, para bater com o que vai ao Stripe). */
    val totalFinal: Double get() { val pct = Clube.percentualDesconto(); return itens.sumOf { precoFinal(it, pct) * it.qtd } }
    val desconto: Double get() = arredondar(total - totalFinal)

    /** Confere o estoque ANTES de cobrar no Stripe. Devolve a mensagem de erro ou null se está tudo certo. */
    fun validarEstoque(): String? {
        for (i in itens) if (Catalogo.estoque(i.produto, mlDe(i.tamanho)) < i.qtd)
            return "Estoque insuficiente de ${i.produto.nome} (${i.tamanho})"
        return null
    }

    fun adicionar(produto: Produto, qtd: Int, preco: Double = produto.preco ?: 0.0, tamanho: String = "100ml") {
        val variacao = db.variacaoDao().porProdutoTamanho(produto.id, mlDe(tamanho)) ?: return
        val cid = carrinhoId()
        val existente = db.carrinhoDao().itemPorVariacao(cid, variacao.id)
        if (existente != null) db.carrinhoDao().atualizarQtd(existente.id, existente.quantidade + qtd)
        else db.carrinhoDao().inserirItem(
            CarrinhoItemEntity(carrinhoId = cid, variacaoId = variacao.id, quantidade = qtd, precoUnitario = preco)
        )
        db.carrinhoDao().tocar(cid, agora())
    }

    /** +1 / -1 na quantidade; ao chegar em zero o item sai do carrinho. */
    fun alterarQtd(item: ItemCarrinho, delta: Int) {
        val nova = item.qtd + delta
        if (nova <= 0) db.carrinhoDao().removerItem(item.id) else db.carrinhoDao().atualizarQtd(item.id, nova)
    }

    fun remover(item: ItemCarrinho) = db.carrinhoDao().removerItem(item.id)

    /**
     * Fecha a compra numa única transação: cria pedido + itens + pagamento, baixa o estoque,
     * registra a movimentação e esvazia o carrinho. Devolve o número do pedido, ou -1 se falhar
     * (veja `ultimoErro`). Se qualquer passo falhar, nada é gravado.
     */
    fun finalizar(metodo: String = "CARTAO", cartaoFinal: String? = null, pais: String = "Brasil"): Int {
        ultimoErro = null
        val lista = itens
        if (lista.isEmpty()) { ultimoErro = "Seu carrinho está vazio"; return -1 }
        val uid = Sessao.usuarioId
        val cid = carrinhoId()

        return try {
            db.runInTransaction(Callable<Int> {
                val t = agora()
                val pct = Clube.percentualDesconto()
                val subtotal = lista.sumOf { it.preco * it.qtd }
                val totalPago = lista.sumOf { precoFinal(it, pct) * it.qtd }
                val numero = (db.pedidoDao().maiorNumero() ?: 986) + 1
                val pedidoId = db.pedidoDao().inserir(
                    PedidoEntity(numero = numero, usuarioId = uid, subtotal = subtotal, desconto = arredondar(subtotal - totalPago), total = arredondar(totalPago),
                        metodoPagamento = metodo, criadoEm = t, atualizadoEm = t)
                )
                lista.forEach { item ->
                    val ml = mlDe(item.tamanho)
                    val variacao = db.variacaoDao().porProdutoTamanho(item.produto.id, ml)
                        ?: throw SemEstoque(item.produto.nome)
                    if (db.estoqueDao().baixar(variacao.id, item.qtd, t) == 0) throw SemEstoque(item.produto.nome)
                    db.pedidoDao().inserirItem(
                        PedidoItemEntity(pedidoId = pedidoId, produtoId = item.produto.id, variacaoId = variacao.id,
                            nomeProduto = item.produto.nome, marca = item.produto.marca, tamanhoMl = ml,
                            precoUnitario = precoFinal(item, pct), quantidade = item.qtd)
                    )
                    db.estoqueDao().inserirMovimento(
                        EstoqueMovimentoEntity(variacaoId = variacao.id, tipo = "SAIDA", quantidade = item.qtd,
                            motivo = "Venda ${codigoPedido(numero)}", pedidoId = pedidoId, criadoEm = t)
                    )
                }
                db.pedidoDao().inserirPagamento(
                    PagamentoEntity(pedidoId = pedidoId, metodo = metodo, valor = arredondar(totalPago), pais = pais,
                        cartaoFinal = cartaoFinal, criadoEm = t)
                )
                db.carrinhoDao().limpar(cid)
                numero
            })
        } catch (e: SemEstoque) {
            ultimoErro = "Estoque insuficiente de ${e.nome}"
            -1
        }
    }

    // ---- leitura do último pedido (telas "Pagamento concluído" e "Acompanhar pedido")

    val ultimoPedido: List<ItemCarrinho>
        get() {
            val pedido = db.pedidoDao().ultimoDoUsuario(Sessao.usuarioId) ?: return emptyList()
            return db.pedidoDao().itens(pedido.id).map { pi ->
                val produto = pi.produtoId?.let { db.produtoDao().porId(it) }?.paraProduto()
                    ?: Produto(nome = pi.nomeProduto, marca = pi.marca, preco = pi.precoUnitario)
                ItemCarrinho(produto, pi.precoUnitario, null, pi.quantidade, "${pi.tamanhoMl}ml", pi.id)
            }
        }

    val ultimoNumero: Int
        get() = db.pedidoDao().ultimoDoUsuario(Sessao.usuarioId)?.numero ?: 0

    fun codigoPedido(n: Int) = "#%05d".format(n)
}

// ================================================================== quiz

object QuizRepo {
    private fun nomePerfil(familia: Int) = when (familia) {
        0 -> "Amadeirado marcante"
        2 -> "Doce envolvente"
        3 -> "Oriental misterioso"
        else -> "Floral elegante"
    }

    /** `respostas` = índice da opção escolhida em cada uma das 6 etapas. */
    fun salvar(respostas: IntArray) {
        if (!Sessao.logado || respostas.size < 6) return
        db.quizDao().inserir(
            QuizResultadoEntity(
                usuarioId = Sessao.usuarioId, familia = respostas[0], ocasiao = respostas[1],
                intensidade = respostas[2], clima = respostas[3], personalidade = respostas[4],
                preferencia = respostas[5], perfil = nomePerfil(respostas[0])
            )
        )
    }
}

// =============================================================== painel adm

/** Números do dashboard — agora calculados dos pedidos reais. */
object Painel {
    private fun ultimos7Dias(): List<Pair<String, Double>> {
        val formato = SimpleDateFormat("dd/MM", Locale.US)
        val cal = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, -6)
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        val porDia = db.pedidoDao().vendasPorDia(cal.timeInMillis).associate { it.dia to it.total }
        return (0..6).map {
            val dia = formato.format(cal.time)
            cal.add(Calendar.DAY_OF_YEAR, 1)
            dia to (porDia[dia] ?: 0.0)
        }
    }

    /** Rótulos do eixo X do gráfico (dd/MM). */
    val dias: List<String> get() = ultimos7Dias().map { it.first }

    /** Vendas por dia em MILHARES de reais (é a escala que o LineChartView espera). */
    val vendas7dias: List<Float> get() = ultimos7Dias().map { (it.second / 1000.0).toFloat() }

    /** (nome, marca, nº de vendas) to imagem — mesmo formato que o AdminDashboard já usa. */
    val maisVendidos: List<Pair<Triple<String, String, Int>, Int>>
        get() = db.pedidoDao().maisVendidos(3).map { v ->
            val img = Recursos.id(v.produtoId?.let { db.produtoDao().porId(it)?.imagemRes })
            Triple(v.nome, v.marca, v.vendas) to (if (img != 0) img else R.drawable.ic_perfume)
        }

    fun totalVendas(): Double = db.pedidoDao().totalVendido() ?: 0.0
    fun pedidos(): Int = db.pedidoDao().contar()
    fun usuarios(): Int = db.usuarioDao().contar()
    fun perfumes(): Int = db.produtoDao().todos().size
    fun estoqueBaixo() = db.estoqueDao().baixo()

    // ---- assinaturas (Clube Olfy)
    fun assinantesAtivos(): Int = db.assinaturaDao().contarAtivas()
    fun assinaturasCanceladas(): Int = db.assinaturaDao().contarCanceladas()
    fun assinaturasTotal(): Int = db.assinaturaDao().contarTodas()
    fun assinaturasNovas30dias(): Int = db.assinaturaDao().novasDesde(agora() - 30L * 24 * 3600 * 1000)
    fun receitaMensalRecorrente(): Double = db.assinaturaDao().receitaMensal()
    fun assinaturasPorPlano(): List<AssinaturaPlano> = db.assinaturaDao().porPlano()
    fun assinaturasLista(): List<AssinaturaLinha> = db.assinaturaDao().lista()
    /** Taxa de cancelamento (churn) = canceladas / total já contratadas. */
    fun churn(): Double { val t = assinaturasTotal(); return if (t == 0) 0.0 else assinaturasCanceladas() * 100.0 / t }
}

// ============================================================ Clube Olfy (assinaturas)

/** Assinatura mensal do usuário logado, gravada no banco (a cobrança em si é feita pelo Stripe no servidor). */
object Clube {
    private val dao get() = db.assinaturaDao()

    /** Atualiza o cache `Assinatura` (usado pelas telas) com o que está no banco para o usuário logado. */
    fun carregar() {
        val a = if (Sessao.logado) dao.ativaDoUsuario(Sessao.usuarioId) else null
        Assinatura.ativa = a != null
        Assinatura.plano = a?.plano ?: ""
        Assinatura.id = a?.servidorId ?: -1
        Assinatura.origem = a?.origem ?: ""
    }

    fun percentualDesconto(): Int {
        if (!Sessao.logado) return 0
        val a = dao.ativaDoUsuario(Sessao.usuarioId) ?: return 0
        return Planos.por(a.plano)?.desconto ?: 0
    }

    /** Ativa o plano (cancelando o anterior, se houver) numa única transação. */
    fun ativar(plano: Plano, servidorId: Int, origem: String) {
        check(Sessao.logado) { "Nenhum usuário logado" }
        db.runInTransaction(Callable<Unit> {
            dao.cancelarDoUsuario(Sessao.usuarioId, agora())
            dao.inserir(AssinaturaEntity(usuarioId = Sessao.usuarioId, plano = plano.chave, preco = plano.preco,
                origem = origem, servidorId = servidorId, criadoEm = agora()))
        })
        carregar()
    }

    fun cancelar() {
        if (Sessao.logado) dao.cancelarDoUsuario(Sessao.usuarioId, agora())
        carregar()
    }
}

// ============================================================ pedidos (histórico)

/** Histórico de pedidos do usuário logado + vínculo com o pedido do servidor (Stripe/rastreio). */
object Pedidos {
    private val prefs get() = OlfyApp.instance.getSharedPreferences("pedidos_servidor", Context.MODE_PRIVATE)

    /** Liga o pedido local (número) ao id do pedido no servidor, usado para pagar/rastrear. */
    fun vincular(numero: Int, servidorId: Int) { prefs.edit().putInt("n$numero", servidorId).apply() }
    fun servidorId(numero: Int): Int = prefs.getInt("n$numero", -1)

    private fun PedidoEntity.paraLocal(): PedidoLocal {
        val itens = db.pedidoDao().itens(id).map { pi ->
            val produto = pi.produtoId?.let { db.produtoDao().porId(it) }?.paraProduto()
                ?: Produto(nome = pi.nomeProduto, marca = pi.marca, preco = pi.precoUnitario)
            ItemCarrinho(produto, pi.precoUnitario, null, pi.quantidade, "${pi.tamanhoMl}ml", pi.id)
        }
        return PedidoLocal(numero, servidorId(numero), itens, criadoEm)
    }

    fun lista(): List<PedidoLocal> =
        if (!Sessao.logado) emptyList() else db.pedidoDao().doUsuario(Sessao.usuarioId).map { it.paraLocal() }

    fun porNumero(numero: Int): PedidoLocal? = lista().firstOrNull { it.numero == numero }
}
