package com.example.olfy

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView

/** Lista os perfumes marcados com o coração (tabela `favorito` do banco). */
class MeusFavoritos : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_meus_favoritos)
        aplicarInsets()
        configurarVoltar()
        findViewById<RecyclerView>(R.id.recycler).layoutManager = GridLayoutManager(this, 2)
    }

    // recarrega ao voltar da tela de detalhes (o usuário pode ter desfavoritado)
    override fun onResume() {
        super.onResume()
        val lista = if (Sessao.logado) Favoritos.lista() else emptyList()
        findViewById<TextView>(R.id.txtContagem).text =
            if (lista.size == 1) "1 perfume" else "${lista.size} perfumes"
        findViewById<View>(R.id.txtVazio).visibility = if (lista.isEmpty()) View.VISIBLE else View.GONE
        findViewById<RecyclerView>(R.id.recycler).adapter =
            ProdutoAdapter(lista, false) { DetalhesProduto.abrir(this, it) }
    }
}
