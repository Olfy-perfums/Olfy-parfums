package com.example.olfy

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity

/** Abas do painel administrativo: Dashboard | Perfumes | Categorias | Assinaturas. */
object AdminTabs {
    const val DASHBOARD = 0
    const val PERFUMES = 1
    const val CATEGORIAS = 2
    const val ASSINATURAS = 3

    fun setup(a: Activity, selecionada: Int) {
        val abas = listOf(
            R.id.tabDashboard to AdminDashboard::class.java,
            R.id.tabPerfumes to AdminPerfumes::class.java,
            R.id.tabCategorias to AdminCategorias::class.java,
            R.id.tabAssinaturas to AdminAssinaturas::class.java
        )
        abas.forEachIndexed { i, (id, destino) ->
            val tv = a.findViewById<TextView>(id)
            val sel = i == selecionada
            tv.setBackgroundResource(if (sel) R.drawable.bg_tab_selected else R.drawable.bg_tab)
            tv.setTextColor(a.getColor(if (sel) R.color.white else R.color.olfy_navy))
            tv.setOnClickListener {
                if (!sel) {
                    a.startActivity(Intent(a, destino))
                    a.finish()
                }
            }
        }
    }
}

/** Chips de notas olfativas + botão "Adicionar nota olfativa +" (usado nos dois formulários). */
fun Activity.configurarNotas(notas: MutableList<String>) {
    val container = findViewById<LinearLayout>(R.id.containerNotas)
    val dp = resources.displayMetrics.density
    fun desenhar() {
        container.removeAllViews()
        notas.toList().forEach { n ->
            container.addView(TextView(this).apply {
                text = "$n  ✕"
                textSize = 12f
                setTextColor(getColor(R.color.olfy_gold_dark))
                setBackgroundResource(R.drawable.bg_chip)
                gravity = Gravity.CENTER
                setPadding((14 * dp).toInt(), 0, (14 * dp).toInt(), 0)
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, (32 * dp).toInt())
                    .apply { marginEnd = (8 * dp).toInt() }
                setOnClickListener { notas.remove(n); desenhar() }
            })
        }
    }
    desenhar()
    findViewById<View>(R.id.btnAddNota).setOnClickListener {
        val edt = EditText(this).apply {
            hint = "Ex.: Jasmim"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            setSingleLine()
        }
        AlertDialog.Builder(this)
            .setTitle("Nota olfativa")
            .setView(edt)
            .setPositiveButton("Adicionar") { _, _ ->
                val t = edt.text.toString().trim()
                if (t.isNotEmpty() && t !in notas) { notas.add(t); desenhar() }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
}

/** Evita repetir o boilerplate das activities do painel. */
abstract class AdminBase(private val layout: Int) : AppCompatActivity() {
    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(layout)
        aplicarInsets()
        configurarVoltar()
    }
}

