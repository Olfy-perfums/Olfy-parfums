package com.example.olfy

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONObject

/**
 * Clube Olfy: assinatura mensal paga via Stripe Checkout (mode=subscription).
 * O banco do app (tabela `assinatura`) guarda quem assinou; o painel admin lê dali.
 */
class Assinaturas : AppCompatActivity() {
    private var pendente = -1
    private var servidorFalhou = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_assinaturas)
        aplicarInsets()
        configurarVoltar()
        findViewById<Button>(R.id.btnCancelar).setOnClickListener { cancelar() }
    }

    override fun onResume() {
        super.onResume()
        Clube.carregar()
        desenhar()
        if (Config.modoDemo || !Sessao.logado) return
        // volta do navegador (ou reabertura): confirma no servidor
        val rota = if (pendente > 0) "status_assinatura.php?id=$pendente"
                   else "status_assinatura.php?email=${Uri.encode(Sessao.email)}"
        Api.get(rota) { r, _ ->
            if (r == null) return@get          // servidor fora do ar: não mexe no que já está gravado
            when (r.optString("status")) {
                "ativa" -> {
                    val plano = Planos.por(r.optString("plano"))
                    val sid = r.optInt("id", -1)
                    if (plano != null && (!Assinatura.ativa || Assinatura.id != sid)) {
                        Clube.ativar(plano, sid, "STRIPE")
                        msg("Assinatura ativada! Seus descontos já valem nas compras.")
                    }
                    pendente = -1
                }
                "pendente" -> if (pendente > 0) msg("Aguardando a confirmação do pagamento…")
                // cancelada direto no painel do Stripe: reflete aqui
                "nenhuma" -> if (Assinatura.ativa && Assinatura.origem == "STRIPE" && pendente <= 0) Clube.cancelar()
            }
            desenhar()
        }
    }

    private fun msg(t: String?) {
        findViewById<TextView>(R.id.txtMsg).apply { text = t ?: ""; visibility = if (t == null) View.GONE else View.VISIBLE }
    }

    private fun desenhar() {
        val atual = findViewById<TextView>(R.id.txtAtual)
        val plano = Planos.por(Assinatura.plano)
        atual.visibility = if (Assinatura.ativa) View.VISIBLE else View.GONE
        atual.text = "Você é assinante: Clube Olfy ${plano?.nome ?: ""}" +
            (plano?.let { "\nDesconto de ${it.desconto}% aplicado nas suas compras" } ?: "") +
            (if (Assinatura.origem == "DEMO") "\n(assinatura de demonstração, sem cobrança)" else "")
        findViewById<View>(R.id.btnCancelar).visibility = if (Assinatura.ativa) View.VISIBLE else View.GONE

        val box = findViewById<LinearLayout>(R.id.containerPlanos)
        box.removeAllViews()
        val dp = resources.displayMetrics.density
        for (p in Planos.todos) {
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundResource(if (p.destaque) R.drawable.bg_card_selected else R.drawable.bg_card_product)
                elevation = 2 * dp
                setPadding((18 * dp).toInt(), (16 * dp).toInt(), (18 * dp).toInt(), (16 * dp).toInt())
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = (14 * dp).toInt() }
            }
            card.addView(TextView(this).apply {
                text = p.nome + if (p.destaque) "  ★ Mais popular" else ""; textSize = 19f
                setTypeface(android.graphics.Typeface.SERIF, android.graphics.Typeface.BOLD)
                setTextColor(resources.getColor(R.color.olfy_navy))
            })
            card.addView(TextView(this).apply {
                text = p.preco.brl() + " / mês"; textSize = 15f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setTextColor(resources.getColor(R.color.olfy_gold_dark))
                setPadding(0, (2 * dp).toInt(), 0, (8 * dp).toInt())
            })
            for (b in p.beneficios) card.addView(TextView(this).apply {
                text = "✓  $b"; textSize = 13f; setTextColor(resources.getColor(R.color.olfy_text))
                setPadding(0, (2 * dp).toInt(), 0, (2 * dp).toInt())
            })
            val ativo = Assinatura.ativa && Assinatura.plano == p.chave
            val bloqueado = Assinatura.ativa && !ativo
            card.addView(Button(this, null, 0, R.style.Olfy_Button).apply {
                text = when {
                    ativo -> "Seu plano atual"
                    bloqueado -> "Cancele o plano atual para trocar"
                    else -> "Assinar ${p.nome}"
                }
                gravity = Gravity.CENTER
                isAllCaps = false
                textSize = 14f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setTextColor(resources.getColor(R.color.black))
                isEnabled = !ativo && !bloqueado; alpha = if (ativo || bloqueado) 0.5f else 1f
                layoutParams = LinearLayout.LayoutParams(-1, (48 * dp).toInt()).apply { topMargin = (12 * dp).toInt() }
                setOnClickListener { assinar(p) }
            })
            box.addView(card)
        }
    }

    private fun assinar(p: Plano) {
        if (!Sessao.logado) { msg("Entre na sua conta para assinar."); return }
        if (servidorFalhou) { Config.modoDemo = true; servidorFalhou = false }   // 2º toque após erro = usar demo
        if (Config.modoDemo) {
            Clube.ativar(p, -1, "DEMO")
            msg("Modo demonstração: assinatura ativada sem cobrança.")
            desenhar(); return
        }
        msg("Abrindo pagamento seguro…")
        Api.post("checkout_assinatura.php", JSONObject().put("email", Sessao.email).put("plano", p.chave)) { r, erro ->
            if (r == null) {
                servidorFalhou = true
                msg("$erro\nToque em Assinar de novo para continuar em modo demonstração (sem cobrança).")
                return@post
            }
            pendente = r.getInt("assinatura_id")
            msg("Conclua o pagamento no navegador e volte ao app.")
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(r.getString("url"))))
        }
    }

    private fun cancelar() {
        // assinatura real: cancela no Stripe primeiro (senão a cobrança continuaria)
        if (Assinatura.origem == "STRIPE" && Assinatura.id > 0 && !Config.modoDemo) {
            Api.post("cancelar_assinatura.php", JSONObject().put("id", Assinatura.id).put("email", Sessao.email)) { r, erro ->
                if (r == null) { msg("Não foi possível cancelar agora: $erro"); return@post }
                Clube.cancelar(); msg("Assinatura cancelada. Nenhuma nova cobrança será feita."); desenhar()
            }
        } else {
            Clube.cancelar(); msg("Assinatura cancelada."); desenhar()
        }
    }
}
