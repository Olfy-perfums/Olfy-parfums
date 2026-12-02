package com.example.olfy

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity

class QuizResultado : AppCompatActivity() {
    companion object { const val EXTRA_FAMILIA = "familia" }

    private class Perfil(
        val titulo: String,
        val descricao: String,
        val notas: List<Pair<String, Int>>,
        val perfumes: List<Produto>
    )

    /** Busca no banco os perfumes recomendados (pelo nome); cai na lista inicial se o banco não tiver. */
    private fun achar(l: List<Produto>): List<Produto> =
        Catalogo.porNomes(*l.map { it.nome }.toTypedArray()).ifEmpty { l }

    private fun perfil(familia: Int): Perfil = when (familia) {
        0 -> Perfil(
            "Amadeirado marcante",
            "Você gosta de fragrâncias profundas e elegantes, com madeiras nobres, âmbar e uma presença que impõe respeito.",
            listOf("Cedro" to R.drawable.q1_1, "Âmbar" to R.drawable.q3_2, "Especiarias" to R.drawable.q6_4),
            achar(listOf(CatalogoInicial.nichos[0], CatalogoInicial.nichos[1], CatalogoInicial.nichos[5]))
        )
        2 -> Perfil(
            "Doce envolvente",
            "Seu estilo é acolhedor e sedutor, com notas gourmand de baunilha, caramelo e especiarias que abraçam quem passa.",
            listOf("Canela" to R.drawable.q1_3, "Caramelo" to R.drawable.q1_4, "Baunilha" to R.drawable.q6_3),
            achar(CatalogoInicial.baunilha.take(3))
        )
        3 -> Perfil(
            "Oriental misterioso",
            "Você é atraído por fragrâncias exóticas, quentes e intensas, com oud, âmbar e resinas que deixam rastro.",
            listOf("Oud" to R.drawable.q3_4, "Âmbar" to R.drawable.q1_4, "Especiarias" to R.drawable.q6_4),
            achar(CatalogoInicial.arabes.take(3))
        )
        else -> Perfil(
            "Floral elegante",
            "Você combina com fragrâncias que unem delicadeza, sofisticação e feminilidade. Seus sentidos se conectam com notas florais que transmitem leveza e elegância em todos os momentos.",
            listOf("Jasmim" to R.drawable.q5_2, "Rosa" to R.drawable.q6_2, "Baunilha" to R.drawable.q6_3),
            achar(CatalogoInicial.recomendados)
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_quiz_resultado)
        aplicarInsets()

        val p = perfil(intent.getIntExtra(EXTRA_FAMILIA, 1))
        findViewById<TextView>(R.id.txtPerfil).text = p.titulo
        findViewById<TextView>(R.id.txtDescricaoPerfil).text = p.descricao

        val imgs = listOf(R.id.imgNota1, R.id.imgNota2, R.id.imgNota3)
        val txts = listOf(R.id.txtNota1, R.id.txtNota2, R.id.txtNota3)
        p.notas.forEachIndexed { i, (nome, img) ->
            findViewById<ImageView>(imgs[i]).setImageResource(img)
            findViewById<TextView>(txts[i]).text = nome
        }

        val container = findViewById<LinearLayout>(R.id.containerRecomendados)
        p.perfumes.forEach { prod ->
            val v = LayoutInflater.from(this).inflate(R.layout.item_recomendado, container, false)
            v.findViewById<ImageView>(R.id.imgProduto).carregar(prod)
            v.findViewById<TextView>(R.id.txtNome).text = prod.nome
            v.findViewById<TextView>(R.id.txtMarca).text = prod.marca
            v.setOnClickListener { DetalhesProduto.abrir(this, prod) }
            container.addView(v)
        }

        findViewById<Button>(R.id.btnVerPerfumes).setOnClickListener {
            startActivity(Intent(this, Home::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP))
            finish()
        }
        findViewById<View>(R.id.btnRefazer).setOnClickListener {
            startActivity(Intent(this, Quiz::class.java))
            finish()
        }
    }
}
