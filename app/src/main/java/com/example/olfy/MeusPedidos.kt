package com.example.olfy

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity

class MeusPedidos : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_meus_pedidos)
        aplicarInsets()
        configurarVoltar()
    }

    override fun onResume() {
        super.onResume()
        val box = findViewById<LinearLayout>(R.id.containerLista)
        box.removeAllViews()
        val lista = Pedidos.lista()
        findViewById<View>(R.id.txtVazio).visibility = if (lista.isEmpty()) View.VISIBLE else View.GONE
        val dp = resources.displayMetrics.density
        for (p in lista) {
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundResource(R.drawable.bg_card_product)
                elevation = 2 * dp
                setPadding((16 * dp).toInt(), (14 * dp).toInt(), (16 * dp).toInt(), (14 * dp).toInt())
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = (12 * dp).toInt() }
                setOnClickListener {
                    startActivity(Intent(this@MeusPedidos, Pedido::class.java).putExtra(Pedido.EXTRA_NUMERO, p.numero))
                }
            }
            val fmt = java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale("pt", "BR"))
            card.addView(TextView(this).apply {
                text = "Pedido " + CarrinhoStore.codigoPedido(p.numero); textSize = 16f
                setTypeface(android.graphics.Typeface.SERIF, android.graphics.Typeface.BOLD)
                setTextColor(resources.getColor(R.color.olfy_navy))
            })
            card.addView(TextView(this).apply {
                text = p.itens.joinToString(", ") { it.produto.nome }; textSize = 12f
                setTextColor(resources.getColor(R.color.olfy_muted))
            })
            card.addView(TextView(this).apply {
                text = "${fmt.format(java.util.Date(p.inicio))} · ${p.total.brl()}\nToque para rastrear"; textSize = 12f
                setTextColor(resources.getColor(R.color.olfy_text))
                setPadding(0, (6 * dp).toInt(), 0, 0)
            })
            box.addView(card)
        }
    }
}
