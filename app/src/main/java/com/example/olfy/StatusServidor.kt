package com.example.olfy

import android.graphics.Typeface
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity

/** Diagnóstico: mostra se o servidor PHP está no ar e o que falta (banco, chave do Stripe, cURL...). */
class StatusServidor : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_status_servidor)
        aplicarInsets()
        configurarVoltar()
        findViewById<Button>(R.id.btnVerificar).setOnClickListener { verificar() }
        findViewById<Button>(R.id.btnDemo).apply {
            text = if (Config.modoDemo) "Sair do modo demonstração" else "Usar modo demonstração"
            setOnClickListener {
                Config.modoDemo = !Config.modoDemo
                text = if (Config.modoDemo) "Sair do modo demonstração" else "Usar modo demonstração"
                verificar()
            }
        }
        verificar()
    }

    private fun verificar() {
        val resumo = findViewById<TextView>(R.id.txtResumo)
        val box = findViewById<LinearLayout>(R.id.containerChecks)
        box.removeAllViews()
        if (Config.modoDemo) {
            resumo.text = "Modo demonstração ligado: pagamento, assinatura e rastreio são simulados (sem servidor, sem cobrança)."
            return
        }
        resumo.text = "Verificando…"
        Api.get("ping.php") { r, erro ->
            if (r == null) {
                resumo.text = "❌ Servidor não encontrado.\n\n$erro\n\nComo ligar: dê dois cliques em iniciar_servidor.bat " +
                    "(pasta servidor_php), ou ligue o Apache do XAMPP com a pasta em htdocs/olfy."
                return@get
            }
            val ok = r.optBoolean("ok")
            resumo.text = if (ok) "✅ Servidor funcionando (${Config.base})"
                          else "⚠️ Servidor no ar (${Config.base}), mas falta configurar:"
            val dp = resources.displayMetrics.density
            val checks = r.optJSONArray("checks") ?: return@get
            for (i in 0 until checks.length()) {
                val c = checks.getJSONObject(i)
                val bom = c.optBoolean("ok")
                val obrig = c.optBoolean("obrigatorio", true)
                val card = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    setBackgroundResource(R.drawable.bg_card_product)
                    elevation = 2 * dp
                    setPadding((14 * dp).toInt(), (10 * dp).toInt(), (14 * dp).toInt(), (10 * dp).toInt())
                    layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = (10 * dp).toInt() }
                }
                card.addView(TextView(this).apply {
                    text = (if (bom) "✓  " else if (obrig) "✗  " else "•  ") + c.optString("nome")
                    textSize = 14f; setTypeface(typeface, Typeface.BOLD)
                    setTextColor(resources.getColor(if (bom) R.color.olfy_green_text else if (obrig) R.color.olfy_burgundy else R.color.olfy_muted))
                })
                card.addView(TextView(this).apply {
                    text = c.optString("detalhe"); textSize = 12f
                    setTextColor(resources.getColor(R.color.olfy_text))
                })
                box.addView(card)
            }
        }
    }
}
