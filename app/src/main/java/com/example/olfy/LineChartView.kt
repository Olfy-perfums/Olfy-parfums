package com.example.olfy

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View

/** Gráfico de linha simples (sem bibliotecas externas) usado no Dashboard. */
class LineChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    var valores: List<Float> = emptyList()
        set(v) { field = v; invalidate() }
    var rotulos: List<String> = emptyList()
        set(v) { field = v; invalidate() }

    private val dp = resources.displayMetrics.density
    private val linha = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#E0AE66"); style = Paint.Style.STROKE
        strokeWidth = 2.5f * dp; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
    }
    private val ponto = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E0AE66") }
    private val grade = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#33FFFFFF"); strokeWidth = 1f
    }
    private val texto = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#99FFFFFF"); textSize = 9f * dp
    }
    private val area = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (valores.size < 2) return
        val esq = 34f * dp
        val dir = 6f * dp
        val topo = 8f * dp
        val base = height - 20f * dp
        val w = width - esq - dir
        val h = base - topo
        val max = maxOf(2.5f, kotlin.math.ceil(valores.max() * 2f) / 2f)

        // grade horizontal + escala (R$ em milhares)
        for (i in 0..4) {
            val v = max * i / 4f
            val y = base - h * (v / max)
            canvas.drawLine(esq, y, width - dir, y, grade)
            canvas.drawText("R$ %.1fK".format(v), 0f, y + 3f * dp, texto)
        }

        val passo = w / (valores.size - 1)
        val path = Path()
        val fill = Path()
        valores.forEachIndexed { i, v ->
            val x = esq + passo * i
            val y = base - h * (v.coerceIn(0f, max) / max)
            if (i == 0) { path.moveTo(x, y); fill.moveTo(x, base); fill.lineTo(x, y) }
            else { path.lineTo(x, y); fill.lineTo(x, y) }
        }
        fill.lineTo(esq + passo * (valores.size - 1), base)
        fill.close()
        area.shader = LinearGradient(0f, topo, 0f, base,
            Color.parseColor("#55E0AE66"), Color.parseColor("#00E0AE66"), Shader.TileMode.CLAMP)
        canvas.drawPath(fill, area)
        canvas.drawPath(path, linha)

        valores.forEachIndexed { i, v ->
            val x = esq + passo * i
            val y = base - h * (v.coerceIn(0f, max) / max)
            canvas.drawCircle(x, y, 3.5f * dp, ponto)
            rotulos.getOrNull(i)?.let {
                val tw = texto.measureText(it)
                canvas.drawText(it, x - tw / 2f, height - 4f * dp, texto)
            }
        }
    }
}
