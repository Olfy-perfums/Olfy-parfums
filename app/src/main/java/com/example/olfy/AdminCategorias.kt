package com.example.olfy

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class AdminCategorias : AdminBase(R.layout.activity_admin_categorias) {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AdminTabs.setup(this, AdminTabs.CATEGORIAS)
        findViewById<View>(R.id.btnAddCategoria).setOnClickListener {
            startActivity(Intent(this, FormCategoria::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        render()
    }

    private fun render() {
        val container = findViewById<LinearLayout>(R.id.containerCategorias)
        container.removeAllViews()
        Categorias.lista.forEachIndexed { i, c ->
            val v = LayoutInflater.from(this).inflate(R.layout.item_admin_categoria, container, false)
            val img = v.findViewById<ImageView>(R.id.imgCategoria)
            if (c.img != 0) img.setImageResource(c.img) else img.setImageResource(R.drawable.ic_perfume)
            v.findViewById<TextView>(R.id.txtNome).text = c.nome
            v.findViewById<TextView>(R.id.txtDescricao).text = c.descricao
            v.findViewById<TextView>(R.id.txtQtd).text = "${Catalogo.categoria(c.nome).size} perfumes"
            val badge = v.findViewById<TextView>(R.id.badgeStatus)
            fun pintar() {
                badge.text = if (c.ativo) "Ativo" else "Inativo"
                badge.setBackgroundResource(if (c.ativo) R.drawable.bg_badge_green else R.drawable.bg_badge_gray)
                badge.setTextColor(getColor(if (c.ativo) R.color.olfy_green_text else R.color.olfy_muted))
            }
            pintar()
            badge.setOnClickListener { c.ativo = !c.ativo; Categorias.salvar(c); pintar() }
            v.findViewById<View>(R.id.btnEditar).setOnClickListener {
                startActivity(Intent(this, FormCategoria::class.java).putExtra(FormCategoria.EXTRA_INDICE, i))
            }
            v.findViewById<View>(R.id.btnExcluir).setOnClickListener {
                AlertDialog.Builder(this)
                    .setTitle("Excluir categoria")
                    .setMessage("Deseja excluir a categoria ${c.nome}?")
                    .setPositiveButton("Excluir") { _, _ ->
                        val ok = Categorias.excluir(c)
                        Toast.makeText(this,
                            if (ok) "Categoria excluída" else "Essa categoria tem perfumes: desative-a em vez de excluir",
                            Toast.LENGTH_LONG).show()
                        render()
                    }
                    .setNegativeButton("Cancelar", null)
                    .show()
            }
            container.addView(v)
        }
    }
}
