package com.example.olfy

import android.os.Handler
import android.os.Looper
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Cliente HTTP mínimo (sem dependências). Callbacks sempre na thread principal. */
object Api {
    private val main = Handler(Looper.getMainLooper())

    fun get(caminho: String, cb: (JSONObject?, String?) -> Unit) = chamar("GET", caminho, null, cb)
    fun post(caminho: String, corpo: JSONObject, cb: (JSONObject?, String?) -> Unit) = chamar("POST", caminho, corpo, cb)

    private fun chamar(metodo: String, caminho: String, corpo: JSONObject?, cb: (JSONObject?, String?) -> Unit) {
        Thread {
            var json: JSONObject? = null
            var erro: String? = null
            val candidatos = listOfNotNull(Config.base) + Config.SERVIDORES.filter { it != Config.base }
            val falhas = mutableListOf<String>()
            for (base in candidatos) {
                try {
                    val c = URL(base + caminho).openConnection() as HttpURLConnection
                    c.requestMethod = metodo
                    c.connectTimeout = 4000
                    c.readTimeout = 30000
                    if (corpo != null) {
                        c.doOutput = true
                        c.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                        c.outputStream.use { it.write(corpo.toString().toByteArray()) }
                    }
                    val codigo = c.responseCode
                    val stream = if (codigo in 200..299) c.inputStream else c.errorStream
                    val texto = stream?.bufferedReader()?.use { it.readText() } ?: ""
                    c.disconnect()
                    val t = texto.trim()
                    val obj = try {
                        if (t.startsWith("[")) JSONObject().put("lista", JSONArray(t)) else JSONObject(t)
                    } catch (e: Exception) {
                        // respondeu, mas não é o servidor Olfy (ex.: página 404 do Apache): tenta o próximo endereço
                        falhas.add("$base: HTTP $codigo (resposta que não é do servidor Olfy)")
                        continue
                    }
                    Config.base = base
                    if (obj.has("erro")) erro = obj.getString("erro") else json = obj
                    falhas.clear()
                    break
                } catch (e: Exception) {
                    falhas.add("$base: ${e.javaClass.simpleName} ${e.message ?: ""}".trim())
                }
            }
            if (json == null && erro == null) {
                erro = "Não consegui falar com o servidor Olfy. Tentei:\n" + falhas.joinToString("\n") +
                    "\nConfira se ele está ligado (Configurações > Status do servidor)."
            }
            main.post { cb(json, erro) }
        }.start()
    }
}

data class EventoRastreio(val data: String, val status: String, val local: String)

object Rastreio {
    /** Linha do tempo simulada (modo demo): avança uma etapa a cada 2 minutos. */
    fun demo(inicio: Long): List<EventoRastreio> {
        val etapas = listOf(
            "Pedido confirmado" to "Olfy",
            "Pedido separado e embalado" to "Centro de distribuição - São Paulo/SP",
            "Objeto postado" to "Agência dos Correios - São Paulo/SP",
            "Objeto em trânsito" to "Unidade de tratamento - Campinas/SP",
            "Objeto saiu para entrega" to "Unidade de distribuição - sua cidade",
            "Objeto entregue" to "Endereço do destinatário")
        val passo = ((System.currentTimeMillis() - inicio) / 120_000L).toInt()
        val fmt = java.text.SimpleDateFormat("dd/MM HH:mm", java.util.Locale("pt", "BR"))
        return etapas.withIndex().filter { it.index <= passo }
            .map { EventoRastreio(fmt.format(java.util.Date(inicio + it.index * 120_000L)), it.value.first, it.value.second) }
            .reversed()
    }

    fun doJson(a: JSONArray?): List<EventoRastreio> {
        if (a == null) return emptyList()
        return (0 until a.length()).map {
            val o = a.getJSONObject(it)
            EventoRastreio(o.optString("data"), o.optString("status"), o.optString("local"))
        }
    }
}
