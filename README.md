# DersNabzı Mobil

Ders çalışırken dikkatin ne zaman dağıldığını gösteren Android uygulaması. Kotlin ile yazıldı.

**[Tarayıcıda dene](https://semihuzel.github.io/dersnabzi-mobil/)** (telefon veya bilgisayar, kurulum gerekmez)

<p>
<img src="ekran/1_Giris_Ekrani.png" width="30%" alt="Giriş ekranı ve geçmiş oturumlar">
<img src="ekran/2_Canli_Oturum.png" width="30%" alt="Canlı oturum: skor, durum ve grafik">
<img src="ekran/3_Oturum_Raporu.png" width="30%" alt="Oturum raporu">
</p>

Görüntüler emülatörde, kamerasız örnek oturumla alındı.

## Nasıl çalışır?

1. Ön kamera görüntüsünden baş yönü ve göz açıklığı okunur.
2. İlk üç ölçümde kullanıcının çalışma pozisyonu öğrenilir.
3. Her saniye 0-100 arası bir skor hesaplanır: `100 × yön puanı × (0,2 + 0,8 × göz puanı)`, ardından önceki skorla yumuşatılır.
4. Oturum bitince ortalama skor, en uzun odak, dağılma sayısı ve grafik gösterilir.

Kamera görüntüsü kaydedilmez ve cihazdan çıkmaz. Yalnızca skorlar saklanır.

## Klasörler

| Klasör | İçerik |
|---|---|
| `app/` | Android uygulaması (CameraX, ML Kit, SQLite, özel Canvas grafiği) |
| `app/src/test/` | Skor ve özet hesaplarının birim testleri |
| `docs/` | Web denemesi: aynı skor hesabı, yüz algılama için MediaPipe |
| `web-test/` | Web hesabının testleri (`node --test web-test/hesap.test.mjs`) |

## Android uygulamasını çalıştırma

Projeyi Android Studio ile aç, Java 21 seç ve çalıştır. En düşük sürüm Android 7.0 (API 24).

## Sınırlar

Skor, baş yönü ve göz açıklığına dayanan bir tahmindir; gerçek dikkati ölçmez. Karanlık ortam ve yüzün kapanması sonucu bozar.
