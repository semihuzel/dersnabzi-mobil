package com.dersnabzi.mobil

import com.dersnabzi.mobil.analiz.DikkatHesaplayici
import com.dersnabzi.mobil.analiz.OrnekVeriUretici
import com.dersnabzi.mobil.analiz.OturumOzeti
import com.dersnabzi.mobil.model.DikkatDurumu
import com.dersnabzi.mobil.model.DikkatDurumu.DAGINIK
import com.dersnabzi.mobil.model.DikkatDurumu.ODAKLI
import com.dersnabzi.mobil.model.DikkatDurumu.YUZ_YOK
import com.dersnabzi.mobil.model.Olcum
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class OturumOzetiTest {

    private fun seri(vararg durumlar: DikkatDurumu) =
        durumlar.mapIndexed { i, d -> Olcum(i, if (d == ODAKLI) 90 else 30, d) }

    @Test
    fun `bos oturum sifir doner`() {
        val o = OturumOzeti.hesapla("x", 0, emptyList(), false)
        assertEquals(0, o.sureSn)
        assertEquals(0, o.ortalamaSkor)
    }

    @Test
    fun `ortalama ve odakli sure dogru hesaplanir`() {
        val o = OturumOzeti.hesapla("x", 0, seri(ODAKLI, ODAKLI, DAGINIK, ODAKLI), false)
        assertEquals(75, o.ortalamaSkor)
        assertEquals(3, o.odakliSn)
        assertEquals(2, o.enUzunOdakSn)
    }

    @Test
    fun `kisa kopus dagilma sayilmaz uzun kopus bir kez sayilir`() {
        assertEquals(0, OturumOzeti.dagilmaSayisi(seri(ODAKLI, DAGINIK, DAGINIK, ODAKLI)))
        assertEquals(1, OturumOzeti.dagilmaSayisi(seri(ODAKLI, DAGINIK, YUZ_YOK, DAGINIK, DAGINIK, ODAKLI)))
    }

    @Test
    fun `sure yazimi`() {
        assertEquals("0:05", OturumOzeti.sureYaz(5))
        assertEquals("1:15", OturumOzeti.sureYaz(75))
        assertEquals("1:01:15", OturumOzeti.sureYaz(3675))
    }

    @Test
    fun `ornek veri butun durumlari uretir`() {
        val uretici = OrnekVeriUretici(Random(1))
        val h = DikkatHesaplayici()
        val olcumler = List(43) { h.isle(uretici.sonraki()) }.filterNotNull()
        val dagilim = OturumOzeti.dagilim(olcumler)
        assertEquals(olcumler.size, dagilim.values.sum())
        assertTrue(dagilim.values.all { it > 0 })
    }
}
