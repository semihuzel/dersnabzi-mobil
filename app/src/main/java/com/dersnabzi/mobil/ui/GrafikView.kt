package com.dersnabzi.mobil.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.dersnabzi.mobil.R
import com.dersnabzi.mobil.analiz.DikkatHesaplayici
import com.dersnabzi.mobil.analiz.OturumOzeti
import com.dersnabzi.mobil.model.Olcum

/**
 * Dikkat skorunun zaman içindeki çizgisi. Hazır grafik kütüphanesi yerine Canvas ile çizilir.
 * Her parça o saniyedeki durumun renginde, kesikli çizgi odak eşiğidir.
 */
class GrafikView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val yogunluk = resources.displayMetrics.density
    private var olcumler: List<Olcum> = emptyList()

    private val cizgi = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeWidth = 2.5f * yogunluk
        strokeCap = Paint.Cap.ROUND
    }
    private val kilavuz = Paint().apply {
        color = ContextCompat.getColor(context, R.color.cizgi)
        strokeWidth = yogunluk
    }
    private val yazi = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.metin_soluk)
        textSize = 11f * yogunluk * resources.configuration.fontScale
    }

    fun goster(yeni: List<Olcum>) {
        olcumler = yeni
        contentDescription = if (yeni.isEmpty()) "Henüz ölçüm yok"
        else "Dikkat grafiği, son skor ${yeni.last().skor}"
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val sol = 28f * yogunluk
        val sag = width - 4f * yogunluk
        val ust = 8f * yogunluk
        val alt = height - 20f * yogunluk
        fun y(skor: Int) = alt - (alt - ust) * skor / 100f

        for (deger in listOf(0, 50, 100)) {
            canvas.drawLine(sol, y(deger), sag, y(deger), kilavuz)
            canvas.drawText(deger.toString(), 0f, y(deger) + yazi.textSize / 3f, yazi)
        }
        esikCiz(canvas, sol, sag, y(DikkatHesaplayici.ODAK_ESIGI))

        if (olcumler.size < 2) return
        // Uzun oturumda binlerce noktayı tek tek çizmek yerine seyrelt.
        val adim = maxOf(1, olcumler.size / 400)
        val noktalar = olcumler.filterIndexed { i, _ -> i % adim == 0 || i == olcumler.lastIndex }
        val son = olcumler.last().saniye.toFloat()
        val ilk = olcumler.first().saniye.toFloat()
        fun x(saniye: Int) = sol + (sag - sol) * (saniye - ilk) / (son - ilk)

        for (i in 1 until noktalar.size) {
            val a = noktalar[i - 1]
            val b = noktalar[i]
            cizgi.color = b.durum.renk(context)
            canvas.drawLine(x(a.saniye), y(a.skor), x(b.saniye), y(b.skor), cizgi)
        }

        val taban = height - 4f * yogunluk
        canvas.drawText(OturumOzeti.sureYaz(ilk.toInt()), sol, taban, yazi)
        val sonYazi = OturumOzeti.sureYaz(son.toInt() + 1)
        canvas.drawText(sonYazi, sag - yazi.measureText(sonYazi), taban, yazi)
    }

    private fun esikCiz(canvas: Canvas, sol: Float, sag: Float, y: Float) {
        val parca = 4f * yogunluk
        var x = sol
        while (x < sag) {
            canvas.drawLine(x, y, minOf(x + parca, sag), y, yazi)
            x += parca * 2
        }
    }
}
