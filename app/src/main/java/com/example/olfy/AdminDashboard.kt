package com.example.olfy

import android.os.Bundle
import android.view.LayoutInflater
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

class AdminDashboard : AdminBase(R.layout.activity_admin_dashboard) {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AdminTabs.setup(this, AdminTabs.DASHBOARD)
        findViewById<LineChartView>(R.id.chart).apply {
            rotulos = Painel.dias
            valores = Painel.vendas7dias
        }
        findViewById<android.view.View>(R.id.cardAssinaturas).setOnClickListener {
            startActivity(android.content.Intent(this, AdminAssinaturas::class.java))
            finish()
        }
        val top = findViewById<LinearLayout>(R.id.containerTop)
        Painel.maisVendidos.forEachIndexed { i, (info, img) ->
            val (nome, marca, vendas) = info
            val v = LayoutInflater.from(this).inflate(R.layout.item_admin_top, top, false)
            v.findViewById<TextView>(R.id.txtRank).text = (i + 1).toString()
            v.findViewById<ImageView>(R.id.imgProduto).setImageResource(img)
            v.findViewById<TextView>(R.id.txtNome).text = nome
            v.findViewById<TextView>(R.id.txtMarca).text = marca
            v.findViewById<TextView>(R.id.txtVendas).text = "$vendas vendas"
            top.addView(v)
        }
    }

    override fun onResume() {
        super.onResume()
        findViewById<TextView>(R.id.statVendas).text = Painel.totalVendas().brl()
        findViewById<TextView>(R.id.statPedidos).text = Painel.pedidos().toString()
        findViewById<TextView>(R.id.statUsuarios).text = Painel.usuarios().toString()
        findViewById<TextView>(R.id.statAssinantes).text =
            "${Painel.assinantesAtivos()} assinantes ativos · ${Painel.receitaMensalRecorrente().brl()}/mês"
        findViewById<TextView>(R.id.statPerfumes).text = Catalogo.unicos().size.toString()
    }
}
