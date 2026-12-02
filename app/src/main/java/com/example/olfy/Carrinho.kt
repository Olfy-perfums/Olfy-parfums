package com.example.olfy

import android.content.Intent
import android.graphics.Paint
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity

class Carrinho : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_carrinho)
        aplicarInsets()
        BottomNav.setup(this, BottomNav.CARRINHO)

        findViewById<Button>(R.id.btnFinalizar).setOnClickListener {
            if (CarrinhoStore.itens.isEmpty())
                Toast.makeText(this, "Seu carrinho está vazio", Toast.LENGTH_SHORT).show()
            else startActivity(Intent(this, Pagamento::class.java))
        }
        render()
    }

    override fun onResume() {
        super.onResume()
        render()
    }

    private fun render() {
        val container = findViewById<LinearLayout>(R.id.containerItens)
        container.removeAllViews()
        for (item in CarrinhoStore.itens.toList()) {
            val v = LayoutInflater.from(this).inflate(R.layout.item_carrinho, container, false)
            v.findViewById<ImageView>(R.id.imgItem).carregar(item.produto)
            v.findViewById<TextView>(R.id.txtDetalhe).text = "${item.tamanho} · ${item.produto.marca}"
            v.findViewById<TextView>(R.id.txtNome).text = item.produto.nome
            v.findViewById<TextView>(R.id.txtPreco).text = item.preco.brl()
            v.findViewById<TextView>(R.id.txtPrecoAntigo).apply {
                if (item.precoAntigo != null) {
                    text = item.precoAntigo.brl()
                    paintFlags = paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
                } else visibility = View.GONE
            }
            val qtd = v.findViewById<TextView>(R.id.txtQtd)
            qtd.text = item.qtd.toString()
            v.findViewById<View>(R.id.btnMenos).setOnClickListener {
                CarrinhoStore.alterarQtd(item, -1)
                render()
            }
            v.findViewById<View>(R.id.btnMais).setOnClickListener { CarrinhoStore.alterarQtd(item, +1); render() }
            v.findViewById<View>(R.id.btnRemover).setOnClickListener {
                CarrinhoStore.remover(item)
                render()
            }
            v.findViewById<View>(R.id.imgItem).setOnClickListener { DetalhesProduto.abrir(this, item.produto) }
            container.addView(v)
        }
        val vazio = CarrinhoStore.itens.isEmpty()
        findViewById<View>(R.id.boxVazio).visibility = if (vazio) View.VISIBLE else View.GONE
        findViewById<Button>(R.id.btnFinalizar).alpha = if (vazio) 0.5f else 1f
        findViewById<TextView>(R.id.txtTotal).text = CarrinhoStore.totalFinal.brl()
    }
}
