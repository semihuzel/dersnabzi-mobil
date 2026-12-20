package com.dersnabzi.mobil

import com.dersnabzi.mobil.analiz.DikkatHesaplayici
import com.dersnabzi.mobil.model.DikkatDurumu
import com.dersnabzi.mobil.model.YuzVerisi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DikkatHesaplayiciTest {

    private val duz = YuzVerisi(0f, 0f, 0.9f)

    private fun kalibreli(referans: YuzVerisi = duz) = DikkatHesaplayici().apply {
        repeat(DikkatHesaplayici.KALIBRASYON_ADEDI) { assertNull(isle(referans)) }
        assertTrue(kalibreEdildi)
    }

    @Test
    fun `kalibrasyon bitmeden yuz yoksa olcum uretmez`() {
        val h = DikkatHesaplayici()
        repeat(10) { assertNull(h.isle(null)) }
        assertTrue(!h.kalibreEdildi)
    }

    @Test
    fun `ayni pozisyonda kalan odakli sayilir`() {
        val h = kalibreli()
        repeat(5) {
            val o = h.isle(duz)!!
            assertEquals(100, o.skor)
            assertEquals(DikkatDurumu.ODAKLI, o.durum)
        }
    }

    @Test
    fun `kitaba bakarak kalibre eden kisi kitaba bakarken odaklidir`() {
        val kitap = YuzVerisi(15f, -22f, 0.5f)
        val h = kalibreli(kitap)
        assertEquals(DikkatDurumu.ODAKLI, h.isle(kitap)!!.durum)
    }

    @Test
    fun `basini ceviren kisi daginik sayilir`() {
        val h = kalibreli()
        val son = List(4) { h.isle(YuzVerisi(40f, 0f, 1f))!! }.last()
        assertEquals(DikkatDurumu.DAGINIK, son.durum)
        assertTrue(son.skor < 15)
    }

    @Test
    fun `tek goz kirpma odagi bozmaz`() {
        val h = kalibreli()
        h.isle(duz)
        assertEquals(DikkatDurumu.ODAKLI, h.isle(YuzVerisi(0f, 0f, 0f))!!.durum)
        assertEquals(DikkatDurumu.ODAKLI, h.isle(duz)!!.durum)
    }

    @Test
    fun `gozler kapali kalirsa durum degisir`() {
        val h = kalibreli()
        h.isle(YuzVerisi(0f, 0f, 0f))
        assertEquals(DikkatDurumu.GOZ_KAPALI, h.isle(YuzVerisi(0f, 0f, 0f))!!.durum)
    }

    @Test
    fun `yuz kaybolursa skor duser ve saniye ilerler`() {
        val h = kalibreli()
        val ilk = h.isle(null)!!
        val ikinci = h.isle(null)!!
        assertEquals(DikkatDurumu.YUZ_YOK, ilk.durum)
        assertTrue(ikinci.skor < ilk.skor)
        assertEquals(1, ikinci.saniye)
    }
}
