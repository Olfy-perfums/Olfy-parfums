package com.example.olfy

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class AdminPerfumes : AdminBase(R.layout.activity_admin_perfumes) {
    private var filtro = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AdminTabs.setup(this, AdminTabs.PERFUMES)
        findViewById<View>(R.id.btnAdd).setOnClickListener {
            startActivity(Intent(this, FormPerfume::class.java))
        }
        findViewById<EditText>(R.id.edtBuscaAdmin).setOnEditorActionListener { v, id, _ ->
            if (id == EditorInfo.IME_ACTION_SEARCH) { filtro = v.text.toString().trim(); render(); true } else false
        }
    }

    override fun onResume() {
        super.onResume()
        render()
    }

    private fun render() {
        val lista = Catalogo.unicos().filter {
            filtro.isBlank() || "${it.nome} ${it.marca}".contains(filtro, ignoreCase = true)
        }
        findViewById<TextView>(R.id.txtTotalPerfumes).text = "${lista.size} perfumes cadastrados"
        val container = findViewById<LinearLayout>(R.id.containerPerfumes)
        container.removeAllViews()
        for (p in lista) {
            val v = LayoutInflater.from(this).inflate(R.layout.item_admin_perfume, container, false)
            v.findViewById<ImageView>(R.id.imgProduto).carregar(p)
            v.findViewById<TextView>(R.id.txtNome).text = p.nome
            v.findViewById<TextView>(R.id.txtMarca).text = p.marca
            v.findViewById<TextView>(R.id.txtPreco).text = p.preco?.brl() ?: "—"
            v.findViewById<View>(R.id.btnEditar).setOnClickListener {
                startActivity(Intent(this, FormPerfume::class.java)
                    .putExtra(FormPerfume.EXTRA_NOME, p.nome)
                    .putExtra(FormPerfume.EXTRA_MARCA, p.marca)
                    .putExtra(FormPerfume.EXTRA_PRECO, p.preco ?: 0.0))
            }
            v.findViewById<View>(R.id.btnExcluir).setOnClickListener {
                AlertDialog.Builder(this)
                    .setTitle("Excluir perfume")
                    .setMessage("Deseja excluir ${p.nome} (${p.marca})?")
                    .setPositiveButton("Excluir") { _, _ ->
                        Catalogo.remover(p)
                        Toast.makeText(this, "Perfume excluído", Toast.LENGTH_SHORT).show()
                        render()
                    }
                    .setNegativeButton("Cancelar", null)
                    .show()
            }
            container.addView(v)
        }
    }
}
