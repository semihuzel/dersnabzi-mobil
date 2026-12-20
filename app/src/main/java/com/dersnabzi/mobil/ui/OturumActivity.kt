package com.dersnabzi.mobil.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import com.dersnabzi.mobil.R
import com.dersnabzi.mobil.analiz.DikkatHesaplayici
import com.dersnabzi.mobil.analiz.OrnekVeriUretici
import com.dersnabzi.mobil.analiz.OturumOzeti
import com.dersnabzi.mobil.analiz.YuzAnalizoru
import com.dersnabzi.mobil.model.DikkatDurumu
import com.dersnabzi.mobil.model.Olcum
import com.dersnabzi.mobil.model.YuzVerisi
import com.dersnabzi.mobil.veri.Veritabani

/**
 * Canlı oturum ekranı. Kamera saniyede birçok kare üretir; biz saniyede bir kez
 * son kareye bakıp bir [Olcum] oluştururuz. Ekran arka plana alınınca ölçüm durur.
 */
class OturumActivity : AppCompatActivity() {

    private lateinit var konu: String
    private var ornek = false
    private var baslangic = 0L

    private val hesaplayici = DikkatHesaplayici()
    private val ornekUretici = OrnekVeriUretici()
    private val olcumler = mutableListOf<Olcum>()
    private var analizor: YuzAnalizoru? = null

    private var sonYuz: YuzVerisi? = null
    private var sonKareZamani = 0L
    private var dagilmaSerisi = 0
    private var bitti = false

    private lateinit var skorYazi: TextView
    private lateinit var durumYazi: TextView
    private lateinit var sureYazi: TextView
    private lateinit var grafik: GrafikView

    private val zamanlayici = Handler(Looper.getMainLooper())
    private val saniyelikIs = object : Runnable {
        override fun run() {
            saniyeIsle()
            zamanlayici.postDelayed(this, 1000)
        }
    }

    private val izinIste =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { verildi ->
            if (verildi) kamerayiAc() else izinYok()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_oturum)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        konu = intent.getStringExtra(EK_KONU).orEmpty()
        ornek = intent.getBooleanExtra(EK_ORNEK, false)
        baslangic = System.currentTimeMillis()

        skorYazi = findViewById(R.id.skor)
        durumYazi = findViewById(R.id.durum)
        sureYazi = findViewById(R.id.sure)
        grafik = findViewById(R.id.grafik)
        findViewById<TextView>(R.id.oturumKonu).text = konu
        findViewById<Button>(R.id.bitir).setOnClickListener { bitir() }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = cikisSor()
        })

        if (ornek) {
            findViewById<View>(R.id.ornekUyari).visibility = View.VISIBLE
            findViewById<View>(R.id.onizleme).visibility = View.GONE
        } else if (izinVar()) {
            kamerayiAc()
        } else {
            izinIste.launch(Manifest.permission.CAMERA)
        }
    }

    override fun onStart() {
        super.onStart()
        zamanlayici.postDelayed(saniyelikIs, 1000)
    }

    override fun onStop() {
        zamanlayici.removeCallbacks(saniyelikIs)
        super.onStop()
    }

    override fun onDestroy() {
        analizor?.kapat()
        super.onDestroy()
    }

    // --- Kamera ---

    private fun izinVar() = ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED

    private fun izinYok() {
        Toast.makeText(this, R.string.izin_gerekli, Toast.LENGTH_LONG).show()
        finish()
    }

    private fun kamerayiAc() {
        val gelecek = ProcessCameraProvider.getInstance(this)
        gelecek.addListener({
            if (!isDestroyed) {
                try {
                    kamerayiBagla(gelecek.get())
                } catch (e: Exception) {
                    Toast.makeText(this, R.string.kamera_hatasi, Toast.LENGTH_LONG).show()
                    finish()
                }
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun kamerayiBagla(saglayici: ProcessCameraProvider) {
        val onizleme = Preview.Builder().build()
        onizleme.setSurfaceProvider(findViewById<PreviewView>(R.id.onizleme).surfaceProvider)

        val yeniAnalizor = YuzAnalizoru(
            sonuc = { yuz ->
                sonYuz = yuz
                sonKareZamani = SystemClock.elapsedRealtime()
            },
            hata = { durumYazi.setText(R.string.analiz_hatasi) }
        )
        analizor = yeniAnalizor

        val analiz = ImageAnalysis.Builder()
            // Telefon yetişemezse eski kareleri atla, hep en yenisini işle.
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()
        analiz.setAnalyzer(ContextCompat.getMainExecutor(this), yeniAnalizor)

        val kamera = if (saglayici.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)) {
            CameraSelector.DEFAULT_FRONT_CAMERA
        } else {
            CameraSelector.DEFAULT_BACK_CAMERA
        }
        saglayici.unbindAll()
        saglayici.bindToLifecycle(this, kamera, onizleme, analiz)
    }

    // --- Ölçüm ---

    private fun saniyeIsle() {
        val veri: YuzVerisi?
        if (ornek) {
            veri = ornekUretici.sonraki()
        } else {
            // Kameradan taze kare gelmiyorsa tahmin yürütme, o saniyeyi atla.
            val kareTaze = sonKareZamani > 0 &&
                SystemClock.elapsedRealtime() - sonKareZamani < KARE_OMRU_MS
            if (!kareTaze) return
            veri = sonYuz
        }

        val olcum = hesaplayici.isle(veri)
        if (olcum == null) {
            durumYazi.setText(if (veri == null) R.string.yuzunu_goster else R.string.kalibrasyon)
            return
        }
        olcumler.add(olcum)
        goster(olcum)
        uyarGerekirse(olcum)
    }

    private fun goster(olcum: Olcum) {
        val renk = olcum.durum.renk(this)
        skorYazi.text = olcum.skor.toString()
        skorYazi.setTextColor(renk)
        durumYazi.text = olcum.durum.etiket
        durumYazi.setTextColor(renk)
        sureYazi.text = OturumOzeti.sureYaz(olcumler.size)
        grafik.goster(olcumler.takeLast(CANLI_PENCERE_SN))
    }

    /** Dikkat uzun süre dağınıksa telefonu bir kez titretir. */
    private fun uyarGerekirse(olcum: Olcum) {
        dagilmaSerisi = if (olcum.durum == DikkatDurumu.ODAKLI) 0 else dagilmaSerisi + 1
        if (dagilmaSerisi != UYARI_SN) return
        @Suppress("DEPRECATION")
        val titresim = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            titresim.vibrate(VibrationEffect.createOneShot(300, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            titresim.vibrate(300)
        }
    }

    // --- Bitiş ---

    private fun cikisSor() {
        AlertDialog.Builder(this)
            .setTitle(R.string.cikis_baslik)
            .setMessage(R.string.cikis_mesaj)
            .setPositiveButton(R.string.cik) { _, _ -> finish() }
            .setNegativeButton(R.string.devam, null)
            .show()
    }

    private fun bitir() {
        if (bitti) return
        if (olcumler.size < EN_AZ_OLCUM) {
            Toast.makeText(this, R.string.cok_kisa, Toast.LENGTH_SHORT).show()
            return
        }
        bitti = true
        zamanlayici.removeCallbacks(saniyelikIs)

        val veritabani = Veritabani(this)
        val id = veritabani.kaydet(
            OturumOzeti.hesapla(konu, baslangic, olcumler, ornek),
            olcumler
        )
        veritabani.close()
        startActivity(Intent(this, RaporActivity::class.java).putExtra(RaporActivity.EK_OTURUM_ID, id))
        finish()
    }

    companion object {
        const val EK_KONU = "konu"
        const val EK_ORNEK = "ornek"
        private const val KARE_OMRU_MS = 2000L
        private const val CANLI_PENCERE_SN = 60
        private const val UYARI_SN = 8
        private const val EN_AZ_OLCUM = 5
    }
}
