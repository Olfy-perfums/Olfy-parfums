package com.example.olfy

import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

/** Tela "Nova categoria" (ou edição, quando recebe o índice de uma categoria). */
class FormCategoria : AdminBase(R.layout.activity_form_categoria) {
    companion object { const val EXTRA_INDICE = "indice" }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val edtNome = findViewById<EditText>(R.id.edtNome)
        val edtMarcas = findViewById<EditText>(R.id.edtMarcas)
        val edtDescricao = findViewById<EditText>(R.id.edtDescricao)
        val ativo = findViewById<Switch>(R.id.switchAtivo)

        val indice = intent.getIntExtra(EXTRA_INDICE, -1)
        val existente = Categorias.lista.getOrNull(indice)
        val notas = mutableListOf<String>()
        if (existente != null) {
            findViewById<TextView>(R.id.txtTituloForm).text = "Editar categoria"
            edtNome.setText(existente.nome)
            edtMarcas.setText(existente.marcas)
            edtDescricao.setText(existente.descricao)
            ativo.isChecked = existente.ativo
            notas.addAll(existente.notas)
        }
        configurarNotas(notas)

        findViewById<View>(R.id.btnCancelar).setOnClickListener { finish() }
        findViewById<View>(R.id.btnSalvar).setOnClickListener {
            val nome = edtNome.text.toString().trim()
            val duplicada = Categorias.lista.any { it.id != (existente?.id ?: 0L) && it.nome.equals(nome, ignoreCase = true) }
            when {
                nome.isEmpty() -> edtNome.error = "Informe o nome da categoria"
                duplicada -> edtNome.error = "Já existe uma categoria com esse nome"
                else -> {
                    val desc = edtDescricao.text.toString().trim()
                    val marcas = edtMarcas.text.toString().trim()
                    val id = Categorias.salvar(
                        Categoria(nome, desc, ativo.isChecked, marcas, existente?.img ?: 0, notas.toMutableList(), existente?.id ?: 0L))
                    if (id < 0) edtNome.error = "Já existe uma categoria com esse nome"
                    else {
                        Toast.makeText(this, "Categoria salva", Toast.LENGTH_SHORT).show()
                        finish()
                    }
                }
            }
        }
    }
}
