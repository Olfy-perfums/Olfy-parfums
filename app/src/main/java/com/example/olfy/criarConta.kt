package com.example.olfy

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity

class CriarConta : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_criar_conta)
        aplicarInsets()
        configurarVoltar()

        val email = findViewById<EditText>(R.id.edtEmail)
        val nome = findViewById<EditText>(R.id.edtCriaNome)
        val senha = findViewById<EditText>(R.id.edtCriaSenha)
        val confirmar = findViewById<EditText>(R.id.edtConfirmarSenha)

        findViewById<Button>(R.id.btnCriarConta).setOnClickListener {
            val msg = when {
                email.text.isBlank() || nome.text.isBlank() || senha.text.isBlank() -> "Preencha todos os campos"
                senha.text.toString() != confirmar.text.toString() -> "As senhas não coincidem"
                else -> null
            }
            if (msg != null) Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
            else {
                val erro = Auth.registrar(nome.text.toString(), email.text.toString(), senha.text.toString())
                Toast.makeText(this, erro ?: "Conta criada! Entre com seu e-mail e senha.", Toast.LENGTH_SHORT).show()
                if (erro == null) finish()
            }
        }
        findViewById<TextView>(R.id.txtEntrar).setOnClickListener { finish() }
    }
}
