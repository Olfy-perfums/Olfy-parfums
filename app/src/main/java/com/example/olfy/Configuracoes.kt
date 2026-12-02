package com.example.olfy

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity

class Configuracoes : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_configuracoes)
        aplicarInsets()
        configurarVoltar()
        BottomNav.setup(this, BottomNav.CONFIG)

        findViewById<TextView>(R.id.txtInicial).text = Sessao.nome.take(1)
        findViewById<TextView>(R.id.txtNomeUsuario).text = Sessao.nome
        findViewById<TextView>(R.id.txtEmailUsuario).text =
            Sessao.email.ifBlank { "cliente@olfy.com" }

        findViewById<View>(R.id.rowPedidos).setOnClickListener {
            startActivity(Intent(this, MeusPedidos::class.java))
        }
        findViewById<View>(R.id.rowFavoritos).setOnClickListener {
            startActivity(Intent(this, MeusFavoritos::class.java))
        }
        findViewById<View>(R.id.rowAssinatura).setOnClickListener {
            startActivity(Intent(this, Assinaturas::class.java))
        }
        findViewById<View>(R.id.rowServidor).setOnClickListener {
            startActivity(Intent(this, StatusServidor::class.java))
        }
        findViewById<View>(R.id.rowQuiz).setOnClickListener {
            startActivity(Intent(this, InicioQuiz::class.java))
        }
        findViewById<View>(R.id.rowAdmin).visibility = if (Sessao.isAdmin) View.VISIBLE else View.GONE
        findViewById<View>(R.id.rowAdmin).setOnClickListener {
            startActivity(Intent(this, AdminDashboard::class.java))
        }
        findViewById<View>(R.id.rowSair).setOnClickListener {
            Sessao.sair()
            Assinatura.ativa = false; Assinatura.plano = ""; Assinatura.id = -1; Assinatura.origem = ""
            startActivity(Intent(this, Login::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        }
    }
}
