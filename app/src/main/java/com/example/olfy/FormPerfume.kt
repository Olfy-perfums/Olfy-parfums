package com.example.olfy

import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.ImageView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts

/** Tela "Adicionar perfume" (ou "Editar perfume", quando recebe um perfume existente). */
class FormPerfume : AdminBase(R.layout.activity_form_perfume) {
    companion object {
        const val EXTRA_NOME = "nome"
        const val EXTRA_MARCA = "marca"
        const val EXTRA_PRECO = "preco"
    }

    private var original: Produto? = null
    private var uri: Uri? = null
    private val notas = mutableListOf<String>()

    private val escolher = registerForActivityResult(ActivityResultContracts.GetContent()) { u ->
        if (u != null) { uri = u; mostrarImagem() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val edtNome = findViewById<EditText>(R.id.edtNome)
        val edtMarca = findViewById<EditText>(R.id.edtMarca)
        val edtPreco = findViewById<EditText>(R.id.edtPreco)
        val edtDescricao = findViewById<EditText>(R.id.edtDescricao)
        val spinner = findViewById<Spinner>(R.id.spinnerCategoria)

        val categorias = Categorias.nomes()
        spinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, categorias)

        val nomeExtra = intent.getStringExtra(EXTRA_NOME)
        if (nomeExtra != null) {
            val p = Catalogo.achar(nomeExtra, intent.getStringExtra(EXTRA_MARCA) ?: "",
                intent.getDoubleExtra(EXTRA_PRECO, 0.0))
            original = p
            findViewById<TextView>(R.id.txtTituloForm).text = "Editar perfume"
            edtNome.setText(p.nome)
            edtMarca.setText(p.marca)
            edtPreco.setText(p.preco?.let { "%.2f".format(it).replace('.', ',') } ?: "")
            edtDescricao.setText(p.descricao)
            notas.addAll(p.notas)
            spinner.setSelection(categorias.indexOf(p.categoria).coerceAtLeast(0))
            if (p.uri != null) uri = Uri.parse(p.uri)
            mostrarImagem()
        }
        configurarNotas(notas)

        findViewById<View>(R.id.btnSelecionarArquivo).setOnClickListener { escolher.launch("image/*") }
        findViewById<View>(R.id.btnCancelar).setOnClickListener { finish() }
        findViewById<View>(R.id.btnSalvar).setOnClickListener {
            val nome = edtNome.text.toString().trim()
            val marca = edtMarca.text.toString().trim()
            val preco = edtPreco.text.toString().trim().replace(',', '.').toDoubleOrNull()
            when {
                nome.isEmpty() -> edtNome.error = "Informe o nome"
                marca.isEmpty() -> edtMarca.error = "Informe a marca"
                preco == null || preco <= 0 -> edtPreco.error = "Informe um preço válido"
                categorias.isEmpty() -> Toast.makeText(this, "Cadastre uma categoria primeiro", Toast.LENGTH_SHORT).show()
                else -> {
                    val antigo = original
                    val novo = Produto(
                        nome = nome, marca = marca, preco = preco,
                        cor = antigo?.cor ?: android.graphics.Color.parseColor("#F4B6C2"),
                        tags = antigo?.tags ?: "",
                        img = if (uri == null) (antigo?.img ?: 0) else 0,
                        categoria = spinner.selectedItem as String,
                        descricao = edtDescricao.text.toString().trim(),
                        notas = notas.toList(),
                        // copia a foto da galeria para a pasta do app (o URI da galeria expira)
                        uri = uri?.let { if (it.scheme == "file") it.toString() else Imagens.copiar(this, it) }
                    )
                    if (Catalogo.salvar(novo, antigo) < 0) {
                        edtNome.error = "Já existe um perfume com esse nome, marca e categoria"
                    } else {
                        Toast.makeText(this, "Perfume salvo", Toast.LENGTH_SHORT).show()
                        finish()
                    }
                }
            }
        }
    }

    private fun mostrarImagem() {
        val img = findViewById<ImageView>(R.id.imgPerfume)
        val box = findViewById<View>(R.id.boxSemImagem)
        val p = original
        when {
            uri != null -> { img.setImageURI(uri); box.visibility = View.GONE }
            p != null && p.img != 0 -> { img.setImageResource(p.img); box.visibility = View.GONE }
            else -> box.visibility = View.VISIBLE
        }
    }
}
