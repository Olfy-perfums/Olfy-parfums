package com.example.olfy

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity

class PagamentoConcluido : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_pagamento_concluido)
        aplicarInsets()

        val itens = CarrinhoStore.ultimoPedido
        val total = itens.sumOf { it.preco * it.qtd }
        findViewById<TextView>(R.id.txtPedido).text =
            "Pedido " + CarrinhoStore.codigoPedido(CarrinhoStore.ultimoNumero)
        findViewById<TextView>(R.id.txtSubtotal).text = "Subtotal: ${total.brl()}"
        findViewById<TextView>(R.id.txtTotal).text = "Total: ${total.brl()}"

        val container = findViewById<LinearLayout>(R.id.containerItens)
        for (item in itens) {
            val v = LayoutInflater.from(this).inflate(R.layout.item_resumo, container, false)
            v.findViewById<ImageView>(R.id.imgItem).carregar(item.produto)
            v.findViewById<TextView>(R.id.txtNome).text = item.produto.nome
            v.findViewById<TextView>(R.id.txtDetalhe).text = "${item.tamanho} · ${item.produto.marca}"
            v.findViewById<TextView>(R.id.txtPreco).text = item.preco.brl()
            container.addView(v)
        }

        findViewById<Button>(R.id.btnVoltarLoja).setOnClickListener {
            startActivity(Intent(this, Home::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP))
            finish()
        }
        findViewById<Button>(R.id.btnAcompanhar).setOnClickListener {
            startActivity(Intent(this, Pedido::class.java)
                .putExtra(Pedido.EXTRA_NUMERO, CarrinhoStore.ultimoNumero))
        }
    }
}
