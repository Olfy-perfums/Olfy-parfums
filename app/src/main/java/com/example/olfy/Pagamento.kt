package com.example.olfy

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONArray
import org.json.JSONObject

/**
 * Pagamento via Stripe Checkout (página hospedada pelo Stripe, aberta no navegador).
 * O app nunca vê dados de cartão. Ao voltar (onResume) consultamos o servidor.
 */
class Pagamento : AppCompatActivity() {
    private var pedidoId = -1
    private var ocupado = false
    private var finalizado = false
    private lateinit var btn: Button
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_pagamento)
        aplicarInsets()
        configurarVoltar()

        findViewById<Spinner>(R.id.spinnerPais).adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_dropdown_item,
            listOf("Brasil", "Portugal", "Estados Unidos"))
        findViewById<TextView>(R.id.txtTotal).text = CarrinhoStore.totalFinal.brl()
        val desc = CarrinhoStore.desconto
        if (desc > 0) findViewById<TextView>(R.id.txtDescontoClube).apply {
            visibility = android.view.View.VISIBLE
            text = "Desconto do Clube Olfy (${Clube.percentualDesconto()}%): -${desc.brl()}"
        }
        findViewById<TextView>(R.id.txtItens).text = "(${CarrinhoStore.quantidade})"
        status = findViewById(R.id.txtStatusPagamento)
        btn = findViewById(R.id.btnFinalizarCompra)
        btn.text = if (Config.modoDemo) "Finalizar compra (demo)" else "Pagar com Stripe"
        btn.setOnClickListener { iniciar() }
    }

    private fun mostrar(msg: String) { status.text = msg; status.visibility = android.view.View.VISIBLE }

    private fun concluir(servidorId: Int) {
        if (finalizado) return
        val pais = findViewById<Spinner>(R.id.spinnerPais).selectedItem as String
        val numero = CarrinhoStore.finalizar(if (servidorId > 0) "STRIPE" else "DEMO", null, pais)
        if (numero < 0) {
            mostrar(CarrinhoStore.ultimoErro ?: "Não foi possível concluir o pedido")
            return
        }
        finalizado = true
        if (servidorId > 0) Pedidos.vincular(numero, servidorId)
        startActivity(Intent(this, PagamentoConcluido::class.java))
        finish()
    }

    private fun iniciar() {
        if (CarrinhoStore.itens.isEmpty()) { Toast.makeText(this, "Seu carrinho está vazio", Toast.LENGTH_SHORT).show(); return }
        if (Config.modoDemo) { concluir(-1); return }
        if (pedidoId > 0) { verificar(); return }   // já abriu o Stripe: "Já paguei, verificar"
        if (ocupado) return
        if (!Sessao.email.contains("@")) { mostrar("Faça login com um e-mail válido para pagar."); return }
        // confere o estoque ANTES de cobrar, para nunca cobrar algo que não dá para entregar
        CarrinhoStore.validarEstoque()?.let { mostrar(it); return }
        ocupado = true; btn.alpha = 0.5f
        mostrar("Criando pagamento seguro…")
        val itens = JSONArray()
        val pct = Clube.percentualDesconto()
        for (i in CarrinhoStore.itens)   // preço já com o desconto do Clube: é o que o Stripe cobra
            itens.put(JSONObject().put("nome", i.produto.nome).put("marca", i.produto.marca)
                .put("tamanho", i.tamanho).put("preco", CarrinhoStore.precoFinal(i, pct)).put("qtd", i.qtd))
        val corpo = JSONObject().put("email", Sessao.email).put("itens", itens)
        Api.post("checkout_pedido.php", corpo) { r, erro ->
            ocupado = false; btn.alpha = 1f
            if (r == null) { oferecerDemo(erro ?: "Erro desconhecido"); return@post }
            pedidoId = r.getInt("pedido_id")
            btn.text = "Já paguei, verificar"
            mostrar("Conclua o pagamento no navegador e volte ao app.")
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(r.getString("url"))))
        }
    }

    private fun oferecerDemo(erro: String) {
        mostrar("$erro\nToque novamente em \"Finalizar\" para tentar de novo, ou use o modo demonstração.")
        btn.text = "Continuar em modo demo"
        btn.setOnClickListener { Config.modoDemo = true; concluir(-1) }
    }

    private fun verificar() {
        if (pedidoId <= 0 || ocupado) return
        ocupado = true
        Api.get("status_pedido.php?id=$pedidoId") { r, erro ->
            ocupado = false
            when {
                r == null -> mostrar(erro ?: "Erro ao verificar")
                r.optString("status") == "pago" -> concluir(pedidoId)
                else -> mostrar("Pagamento ainda não confirmado. Se já pagou, aguarde alguns segundos e toque em verificar.")
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (pedidoId > 0) verificar()
    }
}
