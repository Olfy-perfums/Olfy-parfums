package com.example.olfy

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity

class Quiz : AppCompatActivity() {

    private class Etapa(
        val categoria: String,
        val pergunta: String,
        val opcoes: List<Pair<String, String>>
    )

    /** Foto circular de cada opção: etapa (linha) x opção (coluna). */
    private val fotos = listOf(
        listOf(R.drawable.q1_1, R.drawable.q1_2, R.drawable.q1_3, R.drawable.q1_4),
        listOf(R.drawable.q2_1, R.drawable.q2_2, R.drawable.q2_3, R.drawable.q2_4),
        listOf(R.drawable.q3_1, R.drawable.q3_2, R.drawable.q3_3, R.drawable.q3_4),
        listOf(R.drawable.q4_1, R.drawable.q4_2, R.drawable.q4_3, R.drawable.q4_4),
        listOf(R.drawable.q5_1, R.drawable.q5_2, R.drawable.q5_3, R.drawable.q5_4),
        listOf(R.drawable.q6_1, R.drawable.q6_2, R.drawable.q6_3, R.drawable.q6_4)
    )

    private val etapas = listOf(
        Etapa("FAMÍLIA OLFATIVA", "Qual estilo de perfume mais combina com você?", listOf(
            "Amadeirado" to "Intenso, elegante e sofisticado",
            "Floral" to "Delicado, romântico e feminino",
            "Doce" to "Envolvente e marcante",
            "Árabe" to "Exótico, quente e misterioso")),
        Etapa("OCASIÃO", "Quando você pretende usar seu perfume?", listOf(
            "Dia" to "Leve, fresco e luminoso",
            "Noite" to "Sedutor, intenso e marcante",
            "Ocasiões especiais" to "Sofisticado e inesquecível",
            "Dia a dia" to "Versátil e confortável")),
        Etapa("INTENSIDADE", "Como você prefere a presença do perfume?", listOf(
            "Suave" to "Discreta e delicada",
            "Equilibrada" to "Presente na medida certa",
            "Marcante" to "Notável e inesquecível",
            "Muito intensa" to "Forte e impactante")),
        Etapa("CLIMA", "Qual clima combina mais com a fragrância que você procura?", listOf(
            "Calor" to "Leve e refrescante",
            "Temperado" to "Equilibrado e versátil",
            "Frio" to "Envolvente e intenso",
            "Qualquer clima" to "Sempre perfeito")),
        Etapa("PERSONALIDADE", "Como você gostaria de ser percebido pelo seu perfume?", listOf(
            "Elegante" to "Sofisticado e maduro",
            "Delicado" to "Suave e feminino",
            "Poder" to "Confiante e marcante",
            "Misterioso" to "Enigmático e intrigante")),
        Etapa("PREFERÊNCIA", "Qual dessas características chama mais sua atenção?", listOf(
            "Fresco" to "Leve e revigorante",
            "Floral" to "Romântico e delicado",
            "Doce" to "Aconchegante e envolvente",
            "Especiado" to "Exótico, quente, especiarias"))
    )

    private val respostas = IntArray(etapas.size) { -1 }
    private var atual = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_quiz)
        aplicarInsets()
        findViewById<View>(R.id.btnVoltarQuiz).setOnClickListener { onBackPressedDispatcher.onBackPressed() }

        findViewById<Button>(R.id.btnContinuar).setOnClickListener {
            if (respostas[atual] < 0) {
                Toast.makeText(this, "Escolha uma opção para continuar", Toast.LENGTH_SHORT).show()
            } else if (atual == etapas.lastIndex) {
                QuizRepo.salvar(respostas)
                startActivity(Intent(this, QuizResultado::class.java)
                    .putExtra(QuizResultado.EXTRA_FAMILIA, respostas[0]))
                finish()
            } else {
                atual++
                mostrar()
            }
        }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (atual > 0) { atual--; mostrar() } else finish()
            }
        })
        mostrar()
    }

    private fun mostrar() {
        val e = etapas[atual]
        findViewById<TextView>(R.id.txtPasso).text = "%02d".format(atual + 1)
        findViewById<TextView>(R.id.txtTotal).text = "/ %02d".format(etapas.size)
        findViewById<ProgressBar>(R.id.progress).apply { max = etapas.size; progress = atual + 1 }
        findViewById<TextView>(R.id.txtCategoria).text = e.categoria
        findViewById<TextView>(R.id.txtPergunta).text = e.pergunta
        findViewById<Button>(R.id.btnContinuar).text =
            if (atual == etapas.lastIndex) "Finalizar quiz" else "Continuar"

        val container = findViewById<LinearLayout>(R.id.containerOpcoes)
        container.removeAllViews()
        e.opcoes.forEachIndexed { i, (titulo, sub) ->
            val v = LayoutInflater.from(this).inflate(R.layout.item_quiz_option, container, false)
            v.findViewById<TextView>(R.id.optTitle).text = titulo
            v.findViewById<TextView>(R.id.optSubtitle).text = sub
            v.findViewById<ImageView>(R.id.optImg).setImageResource(fotos[atual][i])
            val marcar = { filho: View, sel: Boolean ->
                filho.setBackgroundResource(if (sel) R.drawable.bg_card_selected else R.drawable.bg_card)
                filho.findViewById<View>(R.id.optCheck).visibility = if (sel) View.VISIBLE else View.INVISIBLE
            }
            marcar(v, respostas[atual] == i)
            v.setOnClickListener {
                respostas[atual] = i
                for (k in 0 until container.childCount) marcar(container.getChildAt(k), k == i)
            }
            container.addView(v)
        }
    }
}
