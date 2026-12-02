package com.example.olfy

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.PorterDuff
import androidx.annotation.DrawableRes
import android.net.Uri
import android.widget.ImageView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.text.NumberFormat
import java.util.Locale

data class Produto(
    val nome: String,
    val marca: String,
    val preco: Double? = null,
    val cor: Int = Color.parseColor("#F4B6C2"),
    val tags: String = "",
    @DrawableRes val img: Int = 0,
    val categoria: String = "",
    val descricao: String = "",
    val notas: List<String> = emptyList(),
    val uri: String? = null,
    val id: Long = 0
) {
    val descricaoFinal: String
        get() = descricao.ifBlank {
            "$nome de $marca é uma fragrância marcante, pensada para deixar uma assinatura " +
                "inesquecível por onde você passa. Longa duração e excelente projeção."
        }
    val notasFinal: List<String>
        get() = notas.ifEmpty {
            when (categoria) {
                "Árabes" -> listOf("Oud", "Âmbar", "Baunilha")
                "Nichos" -> listOf("Especiarias", "Madeiras", "Âmbar")
                "Designers" -> listOf("Flor de laranjeira", "Jasmim", "Almíscar")
                "Nacionais" -> listOf("Frutas", "Flores brancas", "Madeiras")
                else -> listOf("Jasmim", "Rosa", "Baunilha")
            }
        }
}

data class Categoria(
    var nome: String,
    var descricao: String,
    var ativo: Boolean = true,
    var marcas: String = "",
    @DrawableRes val img: Int = 0,
    val notas: MutableList<String> = mutableListOf(),
    val id: Long = 0
)

data class ItemCarrinho(
    val produto: Produto,
    val preco: Double,
    val precoAntigo: Double? = null,
    var qtd: Int = 1,
    val tamanho: String = "100ml",
    val id: Long = 0
)

fun Double.brl(): String = NumberFormat.getCurrencyInstance(Locale("pt", "BR")).format(this)
    .replace(' ', ' ')

fun ImageView.pintarFrasco(cor: Int) = setColorFilter(cor, PorterDuff.Mode.MULTIPLY)

/** Aplica o padding das barras do sistema (edge-to-edge) na raiz `main`. */
fun Activity.aplicarInsets() {
    ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
        val b = insets.getInsets(WindowInsetsCompat.Type.systemBars())
        v.setPadding(b.left, b.top, b.right, b.bottom)
        insets
    }
}

/** Configura o botão voltar do cabeçalho (`btnVoltar`), se existir. */
fun Activity.configurarVoltar() {
    findViewById<android.view.View>(R.id.btnVoltar)?.setOnClickListener { finish() }
}

object BottomNav {
    const val HOME = 0
    const val CATEGORIAS = 1
    const val CARRINHO = 2
    const val CONFIG = 3

    fun setup(a: Activity, selecionado: Int) {
        val itens = listOf(
            R.id.navHome to R.id.navHomeLine,
            R.id.navCategorias to R.id.navCategoriasLine,
            R.id.navCarrinho to R.id.navCarrinhoLine,
            R.id.navConfig to R.id.navConfigLine
        )
        itens.forEachIndexed { i, (item, linha) ->
            a.findViewById<android.view.View>(linha).visibility =
                if (i == selecionado) android.view.View.VISIBLE else android.view.View.INVISIBLE
            a.findViewById<android.view.View>(item).setOnClickListener {
                if (i == selecionado) return@setOnClickListener
                when (i) {
                    HOME -> a.startActivity(Intent(a, Home::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP))
                    CATEGORIAS -> a.startActivity(Intent(a, CategoriasLoja::class.java))
                    CARRINHO -> a.startActivity(Intent(a, Carrinho::class.java))
                    else -> a.startActivity(Intent(a, Configuracoes::class.java))
                }
            }
        }
    }
}


/** Mostra a imagem real do perfume (arquivo escolhido pelo admin ou recurso do app). */
fun ImageView.carregar(p: Produto) {
    clearColorFilter()
    when {
        p.uri != null -> setImageURI(Uri.parse(p.uri))
        p.img != 0 -> setImageResource(p.img)
        else -> { setImageResource(R.drawable.ic_perfume); pintarFrasco(p.cor) }
    }
}

object CatalogoInicial {
    private fun p(n: String, m: String, preco: Double?, cor: String, img: Int, cat: String, tags: String = "") =
        Produto(n, m, preco, Color.parseColor(cor), tags, img, cat)

    val maisVendidos = listOf(
        p("Liz", "O Boticário", 189.90, "#F2A65A", R.drawable.p_liz, "Nacionais", "floral frutal"),
        p("Scandal", "Jean Paul Gaultier", 579.90, "#F4B6C2", R.drawable.p_scandal, "Designers", "floral doce"),
        p("La Bomba", "Carolina Herrera", 619.90, "#E85A9A", R.drawable.p_labomba, "Nichos", "floral doce"),
        p("Good Girl", "Carolina Herrera", 799.90, "#2A3A8C", R.drawable.p_goodgirl, "Nichos", "floral"),
        p("Irresistible", "Givenchy", 800.00, "#F4B6C2", R.drawable.p_irresistible, "Designers", "floral"),
        p("J'adore", "Dior", 1250.00, "#F7D9A8", R.drawable.p_jadore, "Designers", "floral")
    )
    val arabes = listOf(
        p("Lattafa", "Lattafa", 189.90, "#A03A2E", R.drawable.p_lattafa, "Árabes", "oud âmbar"),
        p("Khadlaj", "Khadlaj", 579.90, "#F4B6C2", R.drawable.p_khadlaj, "Árabes", "floral"),
        p("Fakhar", "Lattafa", 159.90, "#D9A98C", R.drawable.p_fakhar, "Árabes", "floral doce"),
        p("Ameerat Arab", "Lattafa", 119.90, "#7A1F2B", R.drawable.p_ameerat, "Árabes", "oud"),
        p("Salvo Intense", "Maison Alhambra", 129.99, "#2B2B2B", R.drawable.p_salvo, "Árabes", "amadeirado"),
        p("Fakhar Extrait", "Lattafa", 129.99, "#3A3A3A", R.drawable.p_fakhar_extrait, "Árabes", "amadeirado")
    )
    val nacionais = listOf(
        p("Deo Parfum Ilía", "Natura", 139.99, "#2AA6B5", R.drawable.p_ilia, "Nacionais", "cítrico fresco"),
        p("Luna Intenso", "Natura", 145.00, "#8C2A3A", R.drawable.p_luna, "Nacionais", "floral frutal"),
        p("Dark Mint", "O Boticário", 229.90, "#3A3A3A", R.drawable.p_darkmint, "Nacionais", "amadeirado"),
        p("Zaad Infinity", "O Boticário", 210.00, "#3A4A8C", R.drawable.p_zaad, "Nacionais", "cítrico aromático"),
        p("Quasar", "O Boticário", 129.90, "#2A6BD9", R.drawable.p_quasar, "Nacionais", "cítrico fresco"),
        p("Malbec Tradicional", "O Boticário", 189.99, "#5A1F1F", R.drawable.p_malbec, "Nacionais", "amadeirado")
    )
    val nichos = listOf(
        p("Home Intense", "Dior", 899.90, "#C98A3A", R.drawable.p_homeintense, "Nichos", "amadeirado"),
        p("212 VIP Black", "Carolina Herrera", 769.99, "#2B2B2B", R.drawable.p_212vip, "Nichos", "amadeirado"),
        maisVendidos[2],
        maisVendidos[3],
        p("Xerjoff Alexandria II EDP", "Alexandria", 2550.00, "#7A1F2B", R.drawable.p_xerjoff, "Nichos", "oud âmbar"),
        p("Sauvage", "Dior", 805.00, "#2A3A5C", R.drawable.p_sauvage, "Nichos", "cítrico amadeirado")
    )
    val designers = listOf(
        p("CK One", "Calvin Klein", 419.90, "#E8E8E8", R.drawable.p_ckone, "Designers", "cítrico fresco"),
        maisVendidos[1],
        p("Good Girl", "Carolina Herrera", 700.00, "#7A4A8C", R.drawable.p_goodgirl2, "Designers", "floral"),
        p("Versace Eros", "Versace", 599.00, "#2A8CD9", R.drawable.p_eros, "Designers", "cítrico fresco"),
        maisVendidos[4],
        maisVendidos[5]
    )
    val baunilha = listOf(
        p("Instance Baunilha Glow", "Eudora", 129.90, "#C9D6E8", R.drawable.p_instance, "Nacionais", "baunilha"),
        p("Golden Vanilla", "Benetton", 199.90, "#E3C27A", R.drawable.p_golden, "Designers", "baunilha"),
        p("Vanilla Fine Fragrance", "Chanson d'Eau", 189.90, "#F1D9A8", R.drawable.p_vanilla, "Designers", "baunilha"),
        p("Vintage Baunilha e Açafrão", "Granado", 209.90, "#D9E0D0", R.drawable.p_vintage, "Nacionais", "baunilha")
    )
    val myWay = p("My Way", "Scents & Stories", 699.79, "#F4B6C2", R.drawable.p_myway, "Designers", "baunilha floral")
    val prada = p("Prada", "Prada", 599.90, "#F4B6C2", R.drawable.p_prada, "Designers", "floral")
    val recomendados = listOf(
        p("Miss Dior", "Dior", 899.90, "#F4B6C2", R.drawable.p_missdior, "Designers", "floral"),
        p("Chance", "Chanel", 1119.90, "#F1D9A8", R.drawable.p_chance, "Designers", "floral"),
        p("Flowerbomb", "Viktor&Rolf", 749.90, "#F4B6C2", R.drawable.p_flowerbomb, "Designers", "floral")
    )

    /** Perfumes cadastrados pelo painel administrativo. */
    val adicionados = mutableListOf<Produto>()

    /** Perfumes originais que o admin excluiu (ou substituiu ao editar). */
    private val removidos = mutableSetOf<String>()

    fun chave(p: Produto) = "${p.nome}|${p.marca}|${p.preco}"
    private fun vis(l: List<Produto>) = l.filter { chave(it) !in removidos }

    val todos: List<Produto>
        get() = adicionados + vis(
            listOf(myWay, prada) + recomendados + baunilha + maisVendidos +
                arabes + nacionais + nichos + designers
        )

    /** Lista sem repetições (um mesmo perfume aparece em mais de uma categoria). */
    fun unicos(): List<Produto> = todos.distinctBy { chave(it) }

    fun remover(p: Produto) {
        if (!adicionados.remove(p)) removidos.add(chave(p))
    }

    /** Edita um perfume: se for original do catálogo, ele é substituído por uma cópia editada. */
    fun substituir(antigo: Produto, novo: Produto) {
        val i = adicionados.indexOf(antigo)
        if (i >= 0) adicionados[i] = novo else { removidos.add(chave(antigo)); adicionados.add(0, novo) }
    }

    fun destaques() = vis(maisVendidos)

    fun categoria(titulo: String): List<Produto> = when (titulo) {
        "Mais vendidos" -> destaques()
        "Árabes" -> vis(arabes) + adicionados.filter { it.categoria == titulo }
        "Nacionais" -> vis(nacionais) + adicionados.filter { it.categoria == titulo }
        "Nichos" -> vis(nichos) + adicionados.filter { it.categoria == titulo }
        "Designers" -> vis(designers) + adicionados.filter { it.categoria == titulo }
        "Todos" -> unicos()
        else -> unicos().filter { it.categoria == titulo }
    }

    fun buscar(q: String): List<Produto> {
        val t = q.trim().lowercase()
        return todos.filter { "${it.nome} ${it.marca} ${it.tags} ${it.categoria}".lowercase().contains(t) }
            .distinctBy { chave(it) }
    }

    fun achar(nome: String, marca: String, preco: Double): Produto =
        todos.firstOrNull { it.nome == nome && it.marca == marca && (it.preco ?: 0.0) == preco }
            ?: todos.firstOrNull { it.nome == nome } ?: myWay

    fun porNome(nome: String): Produto = todos.firstOrNull { it.nome == nome } ?: myWay
}

data class PedidoLocal(val numero: Int, val servidorId: Int, val itens: List<ItemCarrinho>, val inicio: Long) {
    val total get() = itens.sumOf { it.preco * it.qtd }
}

/** Assinatura ativa do usuário (Clube Olfy). */
object Assinatura {
    var id = -1      // id da assinatura no servidor (-1 = demo)
    var plano = ""   // essencial | premium | luxo
    var ativa = false
    var origem = ""  // STRIPE | DEMO
    val nome get() = Planos.por(plano)?.nome ?: ""
}

data class Plano(val chave: String, val nome: String, val preco: Double, val beneficios: List<String>, val destaque: Boolean = false, val desconto: Int = 0)

object Planos {
    val todos = listOf(
        Plano("essencial", "Essencial", 39.90, listOf("1 decant de 5ml por mês", "5% de desconto na loja", "Acesso ao quiz premium"), desconto = 5),
        Plano("premium", "Premium", 79.90, listOf("2 decants de 10ml por mês", "10% de desconto na loja", "Frete grátis em todos os pedidos"), true, 10),
        Plano("luxo", "Luxo", 149.90, listOf("1 frasco de 30ml por mês", "15% de desconto na loja", "Frete grátis + acesso antecipado a lançamentos"), desconto = 15))
    fun por(chave: String) = todos.firstOrNull { it.chave == chave }
}
