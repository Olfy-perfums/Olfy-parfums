package com.example.olfy

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity

class InicioQuiz : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_inicio_quiz)
        aplicarInsets()

        findViewById<Button>(R.id.btnComecar).setOnClickListener {
            startActivity(Intent(this, Quiz::class.java))
        }
        findViewById<Button>(R.id.btnPular).setOnClickListener {
            startActivity(Intent(this, Home::class.java))
            finish()
        }
    }
}
