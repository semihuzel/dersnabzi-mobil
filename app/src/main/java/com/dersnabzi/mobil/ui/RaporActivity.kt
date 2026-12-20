package com.dersnabzi.mobil.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.dersnabzi.mobil.R
import com.dersnabzi.mobil.analiz.OturumOzeti
import com.dersnabzi.mobil.model.DikkatDurumu
import com.dersnabzi.mobil.model.Oturum
import com.dersnabzi.mobil.veri.Veritabani
import kotlin.math.roundToInt

/** Kayıtlı bir oturumun ayrıntılı raporu. */
class RaporActivity : AppCompatActivity() {

    private lateinit var veritabani: Veritabani

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_rapor)
        veritabani = Veritabani(this)

        val oturum = veritabani.oturum(intent.getLongExtra(EK_OTURUM_ID, -1))
        if (oturum == null) {
            finish()
            return
        }
        val olcumler = veritabani.olcumler(oturum.id)

        yaz(R.id.raporKonu, oturum.konu)
        yaz(R.id.raporTarih, tarihYaz(oturum.baslangic))
        yaz(R.id.ortalama, oturum.ortalamaSkor.toString())
        yaz(R.id.raporSure, OturumOzeti.sureYaz(oturum.sureSn))
        yaz(R.id.enUzun, OturumOzeti.sureYaz(oturum.enUzunOdakSn))
        yaz(R.id.dagilma, oturum.dagilmaSayisi.toString())
        yaz(R.id.dagilim, dagilimYaz(OturumOzeti.dagilim(olcumler), oturum.sureSn))
        findViewById<GrafikView>(R.id.raporGrafik).goster(olcumler)
        findViewById<View>(R.id.raporOrnek).visibility =
            if (oturum.ornekVeri) View.VISIBLE else View.GONE

        findViewById<Button>(R.id.paylas).setOnClickListener { paylas(oturum) }
        findViewById<Button>(R.id.sil).setOnClickListener { silSor(oturum) }
    }

    override fun onDestroy() {
        veritabani.close()
        super.onDestroy()
    }

    private fun yaz(id: Int, metin: String) {
        findViewById<TextView>(id).text = metin
    }

    private fun dagilimYaz(dagilim: Map<DikkatDurumu, Int>, toplam: Int): String =
        dagilim.filterValues { it > 0 }.entries
            .sortedByDescending { it.value }
            .joinToString("\n") { (durum, sn) ->
                "${durum.etiket}: ${OturumOzeti.sureYaz(sn)} (%${(sn * 100f / toplam).roundToInt()})"
            }

    private fun paylas(oturum: Oturum) {
        val metin = buildString {
            appendLine("DersNabzı raporu: ${oturum.konu}")
            if (oturum.ornekVeri) appendLine("(örnek veri)")
            appendLine("Süre: ${OturumOzeti.sureYaz(oturum.sureSn)}")
            appendLine("Ortalama dikkat: ${oturum.ortalamaSkor}/100")
            appendLine("En uzun odak: ${OturumOzeti.sureYaz(oturum.enUzunOdakSn)}")
            append("Dağılma sayısı: ${oturum.dagilmaSayisi}")
        }
        val gonder = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, metin)
        startActivity(Intent.createChooser(gonder, getString(R.string.paylas)))
    }

    private fun silSor(oturum: Oturum) {
        AlertDialog.Builder(this)
            .setTitle(R.string.sil_baslik)
            .setMessage(R.string.sil_mesaj)
            .setPositiveButton(R.string.sil) { _, _ ->
                veritabani.sil(oturum.id)
                finish()
            }
            .setNegativeButton(R.string.vazgec, null)
            .show()
    }

    companion object {
        const val EK_OTURUM_ID = "oturum_id"
    }
}
