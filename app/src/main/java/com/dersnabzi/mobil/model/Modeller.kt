package com.dersnabzi.mobil.model

/** Kullanıcının bir saniyedeki hali. Veritabanına [ordinal] değil [name] yazılır. */
enum class DikkatDurumu(val etiket: String) {
    ODAKLI("Odaklı"),
    DAGINIK("Dikkat dağınık"),
    GOZ_KAPALI("Gözler kapalı"),
    YUZ_YOK("Yüz görünmüyor")
}

/** Kameradan gelen tek karenin sayısal özeti. Görüntünün kendisi tutulmaz. */
data class YuzVerisi(
    val yatayAci: Float,      // başın sağa-sola dönüşü (derece)
    val dikeyAci: Float,      // başın yukarı-aşağı eğimi (derece)
    val gozAcikligi: Float    // 0 = kapalı, 1 = tam açık
)

/** Oturumun bir saniyesi. */
data class Olcum(
    val saniye: Int,
    val skor: Int,
    val durum: DikkatDurumu
)

/** Biten oturumun listede ve raporda gösterilen özeti. */
data class Oturum(
    val id: Long = 0,
    val konu: String,
    val baslangic: Long,
    val sureSn: Int,
    val ortalamaSkor: Int,
    val odakliSn: Int,
    val enUzunOdakSn: Int,
    val dagilmaSayisi: Int,
    val ornekVeri: Boolean = false
)
