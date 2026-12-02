package com.example.olfy

/**
 * Configuração de rede.
 * O app tenta os endereços abaixo, na ordem, e guarda o que responder:
 *  - http://10.0.2.2:8000/      -> servidor iniciado por iniciar_servidor.bat (PHP + SQLite, sem MySQL)
 *  - http://10.0.2.2/olfy/      -> Apache do XAMPP, pasta htdocs/olfy
 * (10.0.2.2 é "o seu PC" visto de dentro do emulador.)
 * Em celular REAL, troque 10.0.2.2 pelo IPv4 do PC (ex.: 192.168.0.15).
 *
 * modoDemo = true: o app funciona sem servidor (pagamento, assinatura e rastreio simulados).
 */
object Config {
    val SERVIDORES = listOf("http://10.0.2.2:8000/", "http://10.0.2.2/olfy/")

    /** último endereço que respondeu */
    var base: String? = null
    var modoDemo = false
}
