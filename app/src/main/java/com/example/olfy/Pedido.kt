package com.example.olfy

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity

/** Acompanhamento do pedido com rastreio: servidor (API de rastreio) ou simulação local no modo demo. */
class Pedido : AppCompatActivity() {
    companion object { const val EXTRA_NUMERO = "numero" }

    private lateinit var pedido: PedidoLocal
    private val handler = Handler(Looper.getMainLooper())
    private val atualizar = object : Runnable {
        override fun run() { carregarRastreio(); handler.postDelayed(this, 30_000) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_pedido)
        aplicarInsets()
        configurarVoltar()

        val numero = intent.getIntExtra(EXTRA_NUMERO, CarrinhoStore.ultimoNumero)
        pedido = Pedidos.porNumero(numero)
            ?: PedidoLocal(CarrinhoStore.ultimoNumero, -1, CarrinhoStore.ultimoPedido, System.currentTimeMillis())

        findViewById<TextView>(R.id.txtPedido).text = "Pedido " + CarrinhoStore.codigoPedido(pedido.numero)
        findViewById<TextView>(R.id.txtTotal).text = "Total: " + pedido.total.brl()

        val container = findViewById<LinearLayout>(R.id.containerItens)
        val dp = resources.displayMetrics.density
        for (item in pedido.itens) {
            container.addView(ImageView(this).apply {
                carregar(item.produto)
                scaleType = ImageView.ScaleType.FIT_CENTER
                setBackgroundResource(R.drawable.bg_card)
                setPadding((8 * dp).toInt(), (8 * dp).toInt(), (8 * dp).toInt(), (8 * dp).toInt())
                layoutParams = LinearLayout.LayoutParams((72 * dp).toInt(), (88 * dp).toInt())
                    .apply { marginEnd = (10 * dp).toInt() }
            })
        }
        findViewById<Button>(R.id.btnVoltarLoja).setOnClickListener {
            startActivity(Intent(this, Home::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP))
            finish()
        }
        findViewById<View>(R.id.btnAtualizar).setOnClickListener { carregarRastreio() }
    }

    override fun onResume() { super.onResume(); handler.post(atualizar) }
    override fun onPause() { super.onPause(); handler.removeCallbacks(atualizar) }

    private fun carregarRastreio() {
        if (pedido.servidorId <= 0 || Config.modoDemo) {
            mostrar(Rastreio.demo(pedido.inicio), "OLF%06dBR".format(pedido.numero), "Correios (simulado)")
            return
        }
        Api.get("rastreio.php?id=${pedido.servidorId}") { r, erro ->
            if (r == null) { findViewById<TextView>(R.id.txtVazio).apply { text = erro ?: "Erro"; visibility = View.VISIBLE }; return@get }
            val codigo = r.optString("codigo").takeIf { it.isNotBlank() && it != "null" }
            mostrar(Rastreio.doJson(r.optJSONArray("eventos")), codigo, r.optString("transportadora").takeIf { it != "null" })
        }
    }

    private fun mostrar(eventos: List<EventoRastreio>, codigo: String?, transp: String?) {
        val dp = resources.displayMetrics.density
        findViewById<TextView>(R.id.txtCodigo).text =
            if (codigo != null) "Código de rastreio: $codigo" + (transp?.let { " · $it" } ?: "")
            else "Código de rastreio: aguardando postagem"
        findViewById<TextView>(R.id.txtBadge).text = eventos.firstOrNull()?.status ?: "Em preparação"
        findViewById<View>(R.id.txtVazio).visibility = if (eventos.isEmpty()) View.VISIBLE else View.GONE
        val box = findViewById<LinearLayout>(R.id.containerTimeline)
        box.removeAllViews()
        eventos.forEachIndexed { i, e ->
            val linha = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            val coluna = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = android.view.Gravity.CENTER_HORIZONTAL }
            coluna.addView(View(this).apply {
                setBackgroundResource(if (i == 0) R.drawable.bg_badge_gold else R.drawable.bg_badge_gray)
                layoutParams = LinearLayout.LayoutParams((18 * dp).toInt(), (18 * dp).toInt())
            })
            if (i < eventos.size - 1) coluna.addView(View(this).apply {
                setBackgroundColor(resources.getColor(R.color.olfy_line))
                layoutParams = LinearLayout.LayoutParams((2 * dp).toInt(), (34 * dp).toInt())
            })
            val textos = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding((14 * dp).toInt(), 0, 0, (10 * dp).toInt())
            }
            textos.addView(TextView(this).apply {
                text = e.status; textSize = 14f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setTextColor(resources.getColor(if (i == 0) R.color.olfy_text else R.color.olfy_muted))
            })
            textos.addView(TextView(this).apply {
                text = listOf(e.data, e.local).filter { it.isNotBlank() }.joinToString(" · ")
                textSize = 11f; setTextColor(resources.getColor(R.color.olfy_muted))
            })
            linha.addView(coluna); linha.addView(textos, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            box.addView(linha, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        }
    }
}
