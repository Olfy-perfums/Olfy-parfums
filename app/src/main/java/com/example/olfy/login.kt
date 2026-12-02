package com.example.olfy

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity

class Login : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_login)
        aplicarInsets()

        val edtEmail = findViewById<EditText>(R.id.edtEmail)
        val edtSenha = findViewById<EditText>(R.id.edtSenha)

        findViewById<Button>(R.id.btnEntrar).setOnClickListener {
            if (edtEmail.text.toString().isBlank() || edtSenha.text.toString().isBlank()) {
                Toast.makeText(this, "Preencha e-mail/CPF e senha", Toast.LENGTH_SHORT).show()
            } else {
                val erro = Auth.entrar(edtEmail.text.toString(), edtSenha.text.toString())
                if (erro != null) Toast.makeText(this, erro, Toast.LENGTH_SHORT).show()
                else {
                    startActivity(Intent(this, InicioQuiz::class.java))
                    finish()
                }
            }
        }
        findViewById<TextView>(R.id.txtEsqueceu).setOnClickListener {
            startActivity(Intent(this, RecuperarSenha::class.java))
        }
        findViewById<TextView>(R.id.txtCriarConta).setOnClickListener {
            startActivity(Intent(this, CriarConta::class.java))
        }
    }
}
