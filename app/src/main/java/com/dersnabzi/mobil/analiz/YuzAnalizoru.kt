package com.dersnabzi.mobil.analiz

import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.dersnabzi.mobil.model.YuzVerisi
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions

/**
 * CameraX'ten gelen kareleri ML Kit'e verir, sonucu [YuzVerisi] olarak geri bildirir.
 * Kareler işlendikten sonra hemen serbest bırakılır, hiçbir görüntü kaydedilmez.
 */
class YuzAnalizoru(
    private val sonuc: (YuzVerisi?) -> Unit,
    private val hata: (Exception) -> Unit
) : ImageAnalysis.Analyzer {

    private val algilayici = FaceDetection.getClient(
        FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL) // göz açıklığı için
            .setMinFaceSize(0.15f)
            .build()
    )

    @androidx.annotation.OptIn(ExperimentalGetImage::class)
    override fun analyze(kare: ImageProxy) {
        val goruntu = kare.image
        if (goruntu == null) {
            kare.close()
            return
        }
        val girdi = InputImage.fromMediaImage(goruntu, kare.imageInfo.rotationDegrees)
        algilayici.process(girdi)
            .addOnSuccessListener { yuzler -> sonuc(enBuyukYuz(yuzler)?.let(::cevir)) }
            .addOnFailureListener { e -> hata(e) }
            // Kare kapatılmazsa CameraX yeni kare göndermez.
            .addOnCompleteListener { kare.close() }
    }

    fun kapat() = algilayici.close()

    /** Kadrajda birden fazla kişi varsa kameraya en yakın olanı alır. */
    private fun enBuyukYuz(yuzler: List<Face>): Face? =
        yuzler.maxByOrNull { it.boundingBox.width() * it.boundingBox.height() }

    private fun cevir(yuz: Face): YuzVerisi {
        // Baş çok dönükken ML Kit göz bilgisi veremez; o durumda yön puanı zaten düşüktür.
        val sol = yuz.leftEyeOpenProbability ?: 1f
        val sag = yuz.rightEyeOpenProbability ?: 1f
        return YuzVerisi(
            yatayAci = yuz.headEulerAngleY,
            dikeyAci = yuz.headEulerAngleX,
            gozAcikligi = (sol + sag) / 2f
        )
    }
}
