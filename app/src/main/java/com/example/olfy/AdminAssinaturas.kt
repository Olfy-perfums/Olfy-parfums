package com.example.olfy

import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Painel admin: quantas pessoas assinaram o Clube Olfy, receita mensal, planos e lista de assinantes. */
class AdminAssinaturas : AdminBase(R.layout.activity_admin_assinaturas) {
    private val dp get() = resources.displayMetrics.density

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AdminTabs.setup(this, AdminTabs.ASSINATURAS)
    }

    override fun onResume() {
        super.onResume()
        desenhar()
    }

    private fun txt(t: String, size: Float, cor: Int, bold: Boolean = false, serif: Boolean = false) = TextView(this).apply {
        text = t; textSize = size; setTextColor(resources.getColor(cor))
        setTypeface(if (serif) Typeface.SERIF else Typeface.DEFAULT, if (bold) Typeface.BOLD else Typeface.NORMAL)
    }

    private fun card(vertical: Boolean = true, topo: Int = 12): LinearLayout = LinearLayout(this).apply {
        orientation = if (vertical) LinearLayout.VERTICAL else LinearLayout.HORIZONTAL
        setBackgroundResource(R.drawable.bg_card_product)
        elevation = 2 * dp
        setPadding((14 * dp).toInt(), (12 * dp).toInt(), (14 * dp).toInt(), (12 * dp).toInt())
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = (topo * dp).toInt() }
    }

    private fun stat(titulo: String, valor: String): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setBackgroundResource(R.drawable.bg_card_product)
        elevation = 2 * dp
        setPadding((14 * dp).toInt(), (12 * dp).toInt(), (14 * dp).toInt(), (12 * dp).toInt())
        addView(txt(titulo, 11f, R.color.olfy_muted))
        addView(txt(valor, 20f, R.color.olfy_navy, bold = true).apply { setPadding(0, (4 * dp).toInt(), 0, 0) })
    }

    private fun linhaStats(a: LinearLayout, b: LinearLayout) = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = (12 * dp).toInt() }
        addView(a, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = (6 * dp).toInt() })
        addView(b, LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = (6 * dp).toInt() })
    }

    private fun desenhar() {
        val box = findViewById<LinearLayout>(R.id.conteudo)
        box.removeAllViews()
        val ativos = Painel.assinantesAtivos()
        val mrr = Painel.receitaMensalRecorrente()

        box.addView(linhaStats(stat("Assinantes ativos", ativos.toString()), stat("Receita mensal (MRR)", mrr.brl())))
        box.addView(linhaStats(
            stat("Novas (30 dias)", Painel.assinaturasNovas30dias().toString()),
            stat("Canceladas", "${Painel.assinaturasCanceladas()}  (${"%.0f".format(Painel.churn())}%)")))
        box.addView(txt("Receita anual projetada: ${(mrr * 12).brl()}", 12f, R.color.olfy_muted)
            .apply { setPadding(0, (10 * dp).toInt(), 0, 0) })

        // ---- por plano
        box.addView(txt("Assinantes por plano", 18f, R.color.olfy_navy, bold = true, serif = true)
            .apply { setPadding(0, (22 * dp).toInt(), 0, 0) })
        val porPlano = Painel.assinaturasPorPlano().associateBy { it.plano }
        val maximo = (porPlano.values.maxOfOrNull { it.qtd } ?: 1).coerceAtLeast(1)
        for (p in Planos.todos) {
            val qtd = porPlano[p.chave]?.qtd ?: 0
            val receita = porPlano[p.chave]?.receita ?: 0.0
            val c = card()
            c.addView(LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                addView(txt(p.nome, 15f, R.color.olfy_navy, bold = true, serif = true), LinearLayout.LayoutParams(0, -2, 1f))
                addView(txt("$qtd assinante${if (qtd == 1) "" else "s"} · ${receita.brl()}/mês", 12f, R.color.olfy_text))
            })
            // barra proporcional
            c.addView(LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(-1, (8 * dp).toInt()).apply { topMargin = (8 * dp).toInt() }
                setBackgroundColor(resources.getColor(R.color.olfy_line))
                addView(View(this@AdminAssinaturas).apply { setBackgroundColor(resources.getColor(R.color.olfy_gold)) },
                    LinearLayout.LayoutParams(0, -1, qtd.toFloat()))
                addView(View(this@AdminAssinaturas), LinearLayout.LayoutParams(0, -1, (maximo - qtd).toFloat().coerceAtLeast(0f)))
            })
            box.addView(c)
        }

        // ---- lista
        box.addView(txt("Assinantes", 18f, R.color.olfy_navy, bold = true, serif = true)
            .apply { setPadding(0, (22 * dp).toInt(), 0, 0) })
        val lista = Painel.assinaturasLista()
        if (lista.isEmpty()) {
            box.addView(txt("Ninguém assinou ainda. Quando um cliente assinar o Clube Olfy, ele aparece aqui.", 13f, R.color.olfy_muted)
                .apply { setPadding(0, (10 * dp).toInt(), 0, 0) })
        }
        val fmt = SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR"))
        for (a in lista) {
            val ativa = a.status == "ATIVA"
            val c = card(vertical = false, topo = 10).apply { gravity = Gravity.CENTER_VERTICAL }
            val esq = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            esq.addView(txt(a.nome, 14f, R.color.olfy_navy, bold = true))
            esq.addView(txt(a.email, 11f, R.color.olfy_muted))
            esq.addView(txt("${Planos.por(a.plano)?.nome ?: a.plano} · ${a.preco.brl()}/mês · desde ${fmt.format(Date(a.criadoEm))}" +
                if (a.origem == "DEMO") " · demo" else "", 11f, R.color.olfy_text))
            c.addView(esq, LinearLayout.LayoutParams(0, -2, 1f))
            c.addView(TextView(this).apply {
                text = if (ativa) "Ativa" else "Cancelada"; textSize = 11f
                setTypeface(typeface, Typeface.BOLD)
                setBackgroundResource(if (ativa) R.drawable.bg_badge_green else R.drawable.bg_badge_gray)
                setTextColor(resources.getColor(if (ativa) R.color.olfy_green_text else R.color.olfy_muted))
                gravity = Gravity.CENTER
                setPadding((10 * dp).toInt(), (4 * dp).toInt(), (10 * dp).toInt(), (4 * dp).toInt())
            })
            box.addView(c)
        }
        box.addView(txt("Dados das assinaturas registradas neste aparelho/banco do app.", 11f, R.color.olfy_muted)
            .apply { setPadding(0, (16 * dp).toInt(), 0, 0) })
    }
}
