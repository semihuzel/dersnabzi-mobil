package com.dersnabzi.mobil.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.dersnabzi.mobil.R
import com.dersnabzi.mobil.veri.Veritabani

/** Giriş ekranı: konu yazılır, oturum başlatılır, geçmiş oturumlar listelenir. */
class AnaActivity : AppCompatActivity() {

    private lateinit var veritabani: Veritabani
    private lateinit var konuGirisi: EditText
    private val oturumAdapter = OturumAdapter { oturum ->
        startActivity(
            Intent(this, RaporActivity::class.java).putExtra(RaporActivity.EK_OTURUM_ID, oturum.id)
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_ana)
        veritabani = Veritabani(this)
        konuGirisi = findViewById(R.id.konu)

        val liste = findViewById<RecyclerView>(R.id.liste)
        liste.layoutManager = LinearLayoutManager(this)
        liste.adapter = oturumAdapter

        findViewById<Button>(R.id.baslat).setOnClickListener { oturumAc(ornek = false) }
        findViewById<Button>(R.id.ornek).setOnClickListener { oturumAc(ornek = true) }
    }

    override fun onResume() {
        super.onResume()
        val oturumlar = veritabani.oturumlar()
        oturumAdapter.guncelle(oturumlar)
        findViewById<TextView>(R.id.bos).visibility =
            if (oturumlar.isEmpty()) View.VISIBLE else View.GONE
    }

    override fun onDestroy() {
        veritabani.close()
        super.onDestroy()
    }

    private fun oturumAc(ornek: Boolean) {
        val konu = konuGirisi.text.toString().trim()
        if (konu.isEmpty()) {
            konuGirisi.error = getString(R.string.konu_bos)
            konuGirisi.requestFocus()
            return
        }
        startActivity(
            Intent(this, OturumActivity::class.java)
                .putExtra(OturumActivity.EK_KONU, konu)
                .putExtra(OturumActivity.EK_ORNEK, ornek)
        )
    }
}
