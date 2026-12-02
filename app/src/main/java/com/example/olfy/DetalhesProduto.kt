package com.example.olfy

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class DetalhesProduto : AppCompatActivity() {
    companion object {
        private const val EXTRA_NOME = "nome"
        private const val EXTRA_MARCA = "marca"
        private const val EXTRA_PRECO = "preco"
        fun abrir(ctx: Context, p: Produto) =
            ctx.startActivity(
                Intent(ctx, DetalhesProduto::class.java)
                    .putExtra(EXTRA_NOME, p.nome)
                    .putExtra(EXTRA_MARCA, p.marca)
                    .putExtra(EXTRA_PRECO, p.preco ?: 0.0)
            )
    }

    private var qtd = 1
    private var tamanho100 = true
    private var favorito = false
    private lateinit var produto: Produto

    private val precoBase get() = produto.preco ?: 0.0
    private val precoUnit get() = if (tamanho100) precoBase else precoBase * 0.62

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_detalhes_produto)
        aplicarInsets()
        configurarVoltar()

        produto = Catalogo.achar(
            intent.getStringExtra(EXTRA_NOME) ?: "My Way",
            intent.getStringExtra(EXTRA_MARCA) ?: "",
            intent.getDoubleExtra(EXTRA_PRECO, 0.0)
        )
        findViewById<TextView>(R.id.txtNome).text = produto.nome
        findViewById<TextView>(R.id.txtMarca).text = produto.marca
        findViewById<TextView>(R.id.txtDescricao).text = produto.descricaoFinal
        findViewById<ImageView>(R.id.imgProduto).carregar(produto)

        val notas = findViewById<LinearLayout>(R.id.containerNotas)
        val dp = resources.displayMetrics.density
        produto.notasFinal.forEach { n ->
            notas.addView(TextView(this).apply {
                text = n
                textSize = 12f
                setTextColor(getColor(R.color.olfy_gold_dark))
                setBackgroundResource(R.drawable.bg_chip)
                gravity = Gravity.CENTER
                setPadding((14 * dp).toInt(), 0, (14 * dp).toInt(), 0)
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, (32 * dp).toInt())
                    .apply { marginEnd = (8 * dp).toInt() }
            })
        }

        val b50 = findViewById<TextView>(R.id.btn50ml)
        val b100 = findViewById<TextView>(R.id.btn100ml)
        fun tamanho(is100: Boolean) {
            tamanho100 = is100
            b50.setBackgroundResource(if (!is100) R.drawable.bg_size_selected else R.drawable.bg_size)
            b50.setTextColor(getColor(if (!is100) R.color.white else R.color.black))
            b100.setBackgroundResource(if (is100) R.drawable.bg_size_selected else R.drawable.bg_size)
            b100.setTextColor(getColor(if (is100) R.color.white else R.color.black))
            atualizarPreco()
        }
        b50.setOnClickListener { tamanho(false) }
        b100.setOnClickListener { tamanho(true) }

        val txtQtd = findViewById<TextView>(R.id.txtQtd)
        findViewById<View>(R.id.btnMenos).setOnClickListener {
            if (qtd > 1) { qtd--; txtQtd.text = "%02d".format(qtd); atualizarPreco() }
        }
        findViewById<View>(R.id.btnMais).setOnClickListener {
            qtd++; txtQtd.text = "%02d".format(qtd); atualizarPreco()
        }
        favorito = Favoritos.eh(produto)
        findViewById<ImageView>(R.id.btnFavorito).alpha = if (favorito) 1f else 0.6f
        findViewById<ImageView>(R.id.btnFavorito).setOnClickListener {
            if (!Sessao.logado) {
                Toast.makeText(this, "Entre na sua conta para favoritar", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            favorito = Favoritos.alternar(produto)
            it.alpha = if (favorito) 1f else 0.6f
            Toast.makeText(this, if (favorito) "Adicionado aos favoritos" else "Removido dos favoritos",
                Toast.LENGTH_SHORT).show()
        }
        findViewById<Button>(R.id.btnAddCarrinho).setOnClickListener {
            val ml = if (tamanho100) 100 else 50
            if (!Sessao.logado) {
                Toast.makeText(this, "Entre na sua conta para comprar", Toast.LENGTH_SHORT).show()
            } else if (Catalogo.estoque(produto, ml) < qtd) {
                Toast.makeText(this, "Estoque insuficiente deste tamanho", Toast.LENGTH_SHORT).show()
            } else {
                CarrinhoStore.adicionar(produto, qtd, precoUnit, "${ml}ml")
                Toast.makeText(this, "Adicionado ao carrinho", Toast.LENGTH_SHORT).show()
                startActivity(Intent(this, Carrinho::class.java))
            }
        }

        val semelhantes = Catalogo.todos
            .filter { it.categoria == produto.categoria && it.nome != produto.nome }
            .distinctBy { it.nome + it.marca }.take(8)
        findViewById<RecyclerView>(R.id.recyclerSemelhantes).apply {
            layoutManager = LinearLayoutManager(this@DetalhesProduto, LinearLayoutManager.HORIZONTAL, false)
            adapter = MiniAdapter(semelhantes) { abrir(this@DetalhesProduto, it) }
        }
        atualizarPreco()
    }

    private fun atualizarPreco() {
        val unit = precoUnit
        findViewById<TextView>(R.id.txtPreco).text = if (produto.preco != null) unit.brl() else "Consulte"
        findViewById<TextView>(R.id.txtTotalItem).text = (unit * qtd).brl()
    }
}

class MiniAdapter(
    private val itens: List<Produto>,
    private val onClick: (Produto) -> Unit
) : RecyclerView.Adapter<MiniAdapter.VH>() {
    class VH(v: View) : RecyclerView.ViewHolder(v) {
        val img: ImageView = v.findViewById(R.id.imgProduto)
        val nome: TextView = v.findViewById(R.id.txtNome)
        val preco: TextView = v.findViewById(R.id.txtPreco)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(LayoutInflater.from(parent.context).inflate(R.layout.item_produto_mini, parent, false))

    override fun getItemCount() = itens.size

    override fun onBindViewHolder(h: VH, position: Int) {
        val p = itens[position]
        h.img.carregar(p)
        h.nome.text = p.nome
        h.preco.text = p.preco?.brl() ?: ""
        h.itemView.setOnClickListener { onClick(p) }
    }
}
