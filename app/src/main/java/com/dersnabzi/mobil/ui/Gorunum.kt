package com.dersnabzi.mobil.ui

import android.content.Context
import androidx.core.content.ContextCompat
import com.dersnabzi.mobil.R
import com.dersnabzi.mobil.model.DikkatDurumu
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Ekranların ortak kullandığı küçük görünüm yardımcıları. */
fun DikkatDurumu.renk(context: Context): Int = ContextCompat.getColor(
    context,
    when (this) {
        DikkatDurumu.ODAKLI -> R.color.odakli
        DikkatDurumu.DAGINIK -> R.color.daginik
        DikkatDurumu.GOZ_KAPALI -> R.color.goz_kapali
        DikkatDurumu.YUZ_YOK -> R.color.yuz_yok
    }
)

fun tarihYaz(zaman: Long): String =
    SimpleDateFormat("d MMMM, HH.mm", Locale("tr", "TR")).format(Date(zaman))
