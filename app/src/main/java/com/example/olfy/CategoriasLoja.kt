package com.example.olfy

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity

/** Tela "Categorias" da barra inferior: lista as categorias ativas com a quantidade de perfumes. */
class CategoriasLoja : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_categorias_loja)
        aplicarInsets()
        configurarVoltar()
        BottomNav.setup(this, BottomNav.CATEGORIAS)
    }

    override fun onResume() {
        super.onResume()
        val container = findViewById<LinearLayout>(R.id.containerCategorias)
        container.removeAllViews()
        val todas = Categorias.lista.filter { it.ativo } +
            listOf(Categoria("Mais vendidos", "Os queridinhos dos nossos clientes.", true, "", R.drawable.p_goodgirl))
        for (c in todas) {
            val v = LayoutInflater.from(this).inflate(R.layout.item_categoria_loja, container, false)
            v.findViewById<ImageView>(R.id.imgCategoria).setImageResource(c.img)
            v.findViewById<TextView>(R.id.txtNome).text = c.nome
            v.findViewById<TextView>(R.id.txtDescricao).text = c.descricao
            v.findViewById<TextView>(R.id.txtQtd).text = "${Catalogo.categoria(c.nome).size} perfumes"
            v.setOnClickListener {
                startActivity(Intent(this, ListaPerfumes::class.java)
                    .putExtra(ListaPerfumes.EXTRA_TITULO, c.nome))
            }
            container.addView(v)
        }
    }
}
