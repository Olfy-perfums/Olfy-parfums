package com.example.olfy

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView

class Home : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_home)
        aplicarInsets()
        BottomNav.setup(this, BottomNav.HOME)
        configurarBusca(this)

        val abrir = { titulo: String ->
            startActivity(Intent(this, ListaPerfumes::class.java)
                .putExtra(ListaPerfumes.EXTRA_TITULO, titulo))
        }
        findViewById<View>(R.id.catNacionais).setOnClickListener { abrir("Nacionais") }
        findViewById<View>(R.id.catArabes).setOnClickListener { abrir("Árabes") }
        findViewById<View>(R.id.catNichos).setOnClickListener { abrir("Nichos") }
        findViewById<View>(R.id.catDesigners).setOnClickListener { abrir("Designers") }
        findViewById<View>(R.id.btnVerTodosVendidos).setOnClickListener { abrir("Mais vendidos") }
        findViewById<View>(R.id.btnSeeMore).setOnClickListener { abrir("Mais vendidos") }
        findViewById<View>(R.id.btnVerColecao).setOnClickListener { abrir("Todos") }
        findViewById<View>(R.id.tileCol1).setOnClickListener { abrir("Designers") }
        findViewById<View>(R.id.tileCol2).setOnClickListener { abrir("Nacionais") }
        findViewById<View>(R.id.tileCol3).setOnClickListener { abrir("Árabes") }
        findViewById<View>(R.id.tileCol4).setOnClickListener { abrir("Nichos") }
        findViewById<View>(R.id.cardClube).setOnClickListener {
            startActivity(Intent(this, Assinaturas::class.java))
        }
        findViewById<View>(R.id.btnQuizPromo).setOnClickListener {
            startActivity(Intent(this, Quiz::class.java))
        }
        val buscar = { termo: String ->
            startActivity(Intent(this, ListaPerfumes::class.java).putExtra(ListaPerfumes.EXTRA_BUSCA, termo))
        }
        findViewById<View>(R.id.tileCitricos).setOnClickListener { buscar("cítrico") }
        findViewById<View>(R.id.tileFlorais).setOnClickListener { buscar("floral") }
        findViewById<View>(R.id.btnPerfil).setOnClickListener {
            startActivity(Intent(this, Configuracoes::class.java))
        }

        findViewById<RecyclerView>(R.id.recyclerVendidos).apply {
            layoutManager = GridLayoutManager(this@Home, 2)
            adapter = ProdutoAdapter(Catalogo.destaques(), false) { DetalhesProduto.abrir(this@Home, it) }
        }
    }
}

/** Faz o campo de busca (`edtBusca`) abrir a tela de resultados ao pressionar "buscar". */
fun androidx.appcompat.app.AppCompatActivity.configurarBusca(a: android.app.Activity, textoInicial: String? = null) {
    val edt = findViewById<EditText>(R.id.edtBusca) ?: return
    if (textoInicial != null) edt.setText(textoInicial)
    edt.setOnEditorActionListener { v, id, _ ->
        if (id == EditorInfo.IME_ACTION_SEARCH && v.text.isNotBlank()) {
            a.startActivity(Intent(a, ListaPerfumes::class.java)
                .putExtra(ListaPerfumes.EXTRA_BUSCA, v.text.toString().trim()))
            true
        } else false
    }
}
