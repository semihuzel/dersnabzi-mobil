package com.dersnabzi.mobil.analiz

import com.dersnabzi.mobil.model.YuzVerisi
import kotlin.random.Random

/**
 * Kamera yokken uygulamayı denemek için yapay yüz verisi üretir.
 * Bu oturumlar ekranda ve veritabanında "örnek veri" olarak işaretlenir.
 */
class OrnekVeriUretici(private val rastgele: Random = Random.Default) {

    private var adim = 0

    fun sonraki(): YuzVerisi? {
        val an = adim++ % 40
        return when (an) {
            in 14..19 -> yuz(yatay = 34f, goz = 0.9f)   // yana bakıyor
            in 27..30 -> yuz(yatay = 2f, goz = 0.05f)   // gözleri kapalı
            in 35..37 -> null                           // kadrajdan çıktı
            else -> yuz(yatay = 0f, goz = 0.9f)
        }
    }

    private fun yuz(yatay: Float, goz: Float) = YuzVerisi(
        yatayAci = yatay + rastgele.nextInt(-6, 7),
        dikeyAci = rastgele.nextInt(-5, 6).toFloat(),
        gozAcikligi = goz
    )
}
