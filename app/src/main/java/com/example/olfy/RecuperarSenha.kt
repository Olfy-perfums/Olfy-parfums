package com.example.olfy

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity

class RecuperarSenha : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_recuperar_senha)
        aplicarInsets()
        configurarVoltar()

        val email = findViewById<EditText>(R.id.edtEmail)
        val atual = findViewById<EditText>(R.id.edtSenhaAtual)
        val nova = findViewById<EditText>(R.id.edtNovaSenha)
        val confirmar = findViewById<EditText>(R.id.edtConfirmarSenha)

        findViewById<Button>(R.id.btnAlterarSenha).setOnClickListener {
            val msg = when {
                email.text.isBlank() || atual.text.isBlank() || nova.text.isBlank() -> "Preencha todos os campos"
                nova.text.toString() != confirmar.text.toString() -> "As senhas não coincidem"
                else -> null
            }
            if (msg != null) Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
            else {
                val erro = Auth.alterarSenha(email.text.toString(), atual.text.toString(), nova.text.toString())
                Toast.makeText(this, erro ?: "Senha alterada!", Toast.LENGTH_SHORT).show()
                if (erro == null) finish()
            }
        }
    }
}
