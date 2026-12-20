package com.dersnabzi.mobil.analiz

import com.dersnabzi.mobil.model.DikkatDurumu
import com.dersnabzi.mobil.model.Olcum
import com.dersnabzi.mobil.model.YuzVerisi
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Yüz verisini 0-100 arası dikkat skoruna çevirir.
 *
 * 1. Kalibrasyon: ilk [KALIBRASYON_ADEDI] ölçümün ortalaması "çalışma pozisyonu" kabul edilir.
 *    Böylece telefona değil kitaba ya da bilgisayara bakan biri de odaklı sayılabilir.
 * 2. Yön puanı: baş bu pozisyondan ne kadar saparsa puan o kadar düşer.
 * 3. Göz puanı: gözler normal açıklığının altına indikçe puan düşer.
 * 4. Yumuşatma: tek bir göz kırpma skoru çökertmesin diye önceki skorla harmanlanır.
 *
 * Android sınıfı kullanmaz, bu yüzden telefonsuz test edilebilir.
 */
class DikkatHesaplayici {

    private val kalibrasyon = mutableListOf<YuzVerisi>()
    private var referans: YuzVerisi? = null
    private var yumusakSkor = 100f
    private var kapaliGozSerisi = 0
    private var saniye = 0

    val kalibreEdildi: Boolean
        get() = referans != null

    /** Saniyede bir çağrılır. Kalibrasyon sürerken null döner. [veri] null ise yüz yok demektir. */
    fun isle(veri: YuzVerisi?): Olcum? {
        val ref = referans
        if (ref == null) {
            if (veri != null) kalibreEt(veri)
            return null
        }

        val hamSkor: Float
        if (veri == null) {
            hamSkor = 0f
            kapaliGozSerisi = 0
        } else {
            val goz = gozPuani(veri, ref)
            kapaliGozSerisi = if (goz < GOZ_KAPALI_ESIGI) kapaliGozSerisi + 1 else 0
            hamSkor = 100f * yonPuani(veri, ref) * (0.2f + 0.8f * goz)
        }

        yumusakSkor += YUMUSATMA * (hamSkor - yumusakSkor)
        val skor = yumusakSkor.roundToInt().coerceIn(0, 100)

        val durum = when {
            veri == null -> DikkatDurumu.YUZ_YOK
            kapaliGozSerisi >= 2 -> DikkatDurumu.GOZ_KAPALI
            skor >= ODAK_ESIGI -> DikkatDurumu.ODAKLI
            else -> DikkatDurumu.DAGINIK
        }
        return Olcum(saniye++, skor, durum)
    }

    private fun kalibreEt(veri: YuzVerisi) {
        kalibrasyon.add(veri)
        if (kalibrasyon.size < KALIBRASYON_ADEDI) return
        referans = YuzVerisi(
            yatayAci = kalibrasyon.map { it.yatayAci }.average().toFloat(),
            dikeyAci = kalibrasyon.map { it.dikeyAci }.average().toFloat(),
            // Aşağı bakarken gözler kısık görünür, alt sınır yanlış kalibrasyonu önler.
            gozAcikligi = kalibrasyon.map { it.gozAcikligi }.average().toFloat().coerceIn(0.4f, 1f)
        )
    }

    private fun yonPuani(veri: YuzVerisi, ref: YuzVerisi): Float {
        val yatay = veri.yatayAci - ref.yatayAci
        val dikey = veri.dikeyAci - ref.dikeyAci
        val sapma = sqrt(yatay * yatay + dikey * dikey)
        return (1f - (sapma - TOLERANS_DERECE) / (KOPUS_DERECE - TOLERANS_DERECE)).coerceIn(0f, 1f)
    }

    private fun gozPuani(veri: YuzVerisi, ref: YuzVerisi): Float {
        val oran = veri.gozAcikligi / ref.gozAcikligi
        return (oran / 0.7f).coerceIn(0f, 1f)
    }

    companion object {
        const val KALIBRASYON_ADEDI = 3
        const val ODAK_ESIGI = 60
        private const val TOLERANS_DERECE = 12f
        private const val KOPUS_DERECE = 38f
        private const val GOZ_KAPALI_ESIGI = 0.35f
        private const val YUMUSATMA = 0.5f
    }
}
