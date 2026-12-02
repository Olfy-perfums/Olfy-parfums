package com.example.olfy

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        aplicarInsets()
        findViewById<android.view.View>(R.id.logoSplash).apply {
            alpha = 0f
            scaleX = 0.9f; scaleY = 0.9f
            animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(700).start()
        }
        Handler(Looper.getMainLooper()).postDelayed({
            startActivity(Intent(this, if (Sessao.logado) Home::class.java else Login::class.java))
            finish()
        }, 1200)
    }
}
