package com.dersnabzi.mobil.analiz

import com.dersnabzi.mobil.model.DikkatDurumu
import com.dersnabzi.mobil.model.Olcum
import com.dersnabzi.mobil.model.Oturum
import kotlin.math.roundToInt

/** Saniyelik ölçümlerden oturum özetini çıkaran saf fonksiyonlar. */
object OturumOzeti {

    /** Bu kadar saniyeden kısa kopuşlar "dağılma" sayılmaz. */
    const val DAGILMA_SN = 3

    fun hesapla(konu: String, baslangic: Long, olcumler: List<Olcum>, ornekVeri: Boolean): Oturum =
        Oturum(
            konu = konu,
            baslangic = baslangic,
            sureSn = olcumler.size,
            ortalamaSkor = if (olcumler.isEmpty()) 0 else olcumler.map { it.skor }.average().roundToInt(),
            odakliSn = olcumler.count { it.durum == DikkatDurumu.ODAKLI },
            enUzunOdakSn = enUzunOdak(olcumler),
            dagilmaSayisi = dagilmaSayisi(olcumler),
            ornekVeri = ornekVeri
        )

    fun enUzunOdak(olcumler: List<Olcum>): Int {
        var enUzun = 0
        var seri = 0
        for (olcum in olcumler) {
            seri = if (olcum.durum == DikkatDurumu.ODAKLI) seri + 1 else 0
            enUzun = maxOf(enUzun, seri)
        }
        return enUzun
    }

    fun dagilmaSayisi(olcumler: List<Olcum>): Int {
        var sayi = 0
        var seri = 0
        for (olcum in olcumler) {
            seri = if (olcum.durum == DikkatDurumu.ODAKLI) 0 else seri + 1
            if (seri == DAGILMA_SN) sayi++
        }
        return sayi
    }

    /** Her durumun toplam süre içindeki saniyesi. */
    fun dagilim(olcumler: List<Olcum>): Map<DikkatDurumu, Int> =
        DikkatDurumu.entries.associateWith { durum -> olcumler.count { it.durum == durum } }

    /** 75 -> "1:15", 3675 -> "1:01:15" */
    fun sureYaz(toplamSn: Int): String {
        val saat = toplamSn / 3600
        val dakika = toplamSn % 3600 / 60
        val saniye = (toplamSn % 60).toString().padStart(2, '0')
        return if (saat > 0) "$saat:${dakika.toString().padStart(2, '0')}:$saniye" else "$dakika:$saniye"
    }
}
