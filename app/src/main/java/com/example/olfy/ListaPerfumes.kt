package com.example.olfy

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView

class ListaPerfumes : AppCompatActivity() {
    companion object {
        const val EXTRA_TITULO = "titulo"
        const val EXTRA_BUSCA = "busca"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_lista_perfumes)
        aplicarInsets()
        configurarVoltar()
        BottomNav.setup(this, BottomNav.HOME)

        val busca = intent.getStringExtra(EXTRA_BUSCA)
        val titulo = intent.getStringExtra(EXTRA_TITULO) ?: "Mais vendidos"
        configurarBusca(this, busca)

        val secao = findViewById<TextView>(R.id.txtSecao)
        val produtos: List<Produto>
        if (busca != null) {
            produtos = Catalogo.buscar(busca)
            secao.text = "Perfumes"
            secao.setTextColor(resources.getColor(R.color.olfy_gold, theme))
            findViewById<TextView>(R.id.txtResultados).apply {
                visibility = View.VISIBLE
                text = "Resultados para “$busca”"
            }
        } else {
            produtos = Catalogo.categoria(titulo)
            secao.text = titulo
        }

        findViewById<TextView>(R.id.txtContagem).text = "${produtos.size} perfumes"
        findViewById<View>(R.id.txtVazio).visibility = if (produtos.isEmpty()) View.VISIBLE else View.GONE
        findViewById<RecyclerView>(R.id.recycler).apply {
            layoutManager = GridLayoutManager(this@ListaPerfumes, 2)
            adapter = ProdutoAdapter(produtos, busca != null) { DetalhesProduto.abrir(this@ListaPerfumes, it) }
        }
    }
}

class ProdutoAdapter(
    private val itens: List<Produto>,
    private val mostrarBotao: Boolean,
    private val onClick: (Produto) -> Unit
) : RecyclerView.Adapter<ProdutoAdapter.VH>() {

    class VH(v: View) : RecyclerView.ViewHolder(v) {
        val img: ImageView = v.findViewById(R.id.imgProduto)
        val nome: TextView = v.findViewById(R.id.txtNome)
        val marca: TextView = v.findViewById(R.id.txtMarca)
        val preco: TextView = v.findViewById(R.id.txtPreco)
        val botao: Button = v.findViewById(R.id.btnVerMais)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(LayoutInflater.from(parent.context).inflate(R.layout.item_produto, parent, false))

    override fun getItemCount() = itens.size

    override fun onBindViewHolder(h: VH, position: Int) {
        val p = itens[position]
        h.nome.text = p.nome
        h.marca.text = p.marca
        h.img.carregar(p)
        h.preco.text = p.preco?.brl() ?: "Consulte"
        h.botao.visibility = if (mostrarBotao) View.VISIBLE else View.GONE
        h.itemView.setOnClickListener { onClick(p) }
        h.botao.setOnClickListener { onClick(p) }
    }
}
