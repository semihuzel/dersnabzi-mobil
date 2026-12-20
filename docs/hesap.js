// Android uygulamasındaki DikkatHesaplayici.kt ve OturumOzeti.kt dosyalarının tarayıcı karşılığı.
// Eşikler ve formül aynıdır.

export const DURUM = {
  ODAKLI: { ad: "ODAKLI", etiket: "Odaklı", renk: "#1F7A55" },
  DAGINIK: { ad: "DAGINIK", etiket: "Dikkat dağınık", renk: "#B45F06" },
  GOZ_KAPALI: { ad: "GOZ_KAPALI", etiket: "Gözler kapalı", renk: "#B3261E" },
  YUZ_YOK: { ad: "YUZ_YOK", etiket: "Yüz görünmüyor", renk: "#6A7780" },
};

export const KALIBRASYON_ADEDI = 3;
export const ODAK_ESIGI = 60;
const TOLERANS = 12, KOPUS = 38, GOZ_KAPALI_ESIGI = 0.35, YUMUSATMA = 0.5, DAGILMA_SN = 3;

const sinirla = (x, a, b) => Math.min(b, Math.max(a, x));
const ortalama = (d) => d.reduce((t, x) => t + x, 0) / d.length;

export class DikkatHesaplayici {
  #kalibrasyon = [];
  #ref = null;
  #yumusak = 100;
  #kapali = 0;
  #saniye = 0;

  /** veri: { yatay, dikey, goz } ya da yüz yoksa null. Kalibrasyon sürerken null döner. */
  isle(veri) {
    if (!this.#ref) {
      if (veri) this.#kalibreEt(veri);
      return null;
    }
    let ham = 0;
    if (veri) {
      const sapma = Math.hypot(veri.yatay - this.#ref.yatay, veri.dikey - this.#ref.dikey);
      const yon = sinirla(1 - (sapma - TOLERANS) / (KOPUS - TOLERANS), 0, 1);
      const goz = sinirla(veri.goz / this.#ref.goz / 0.7, 0, 1);
      this.#kapali = goz < GOZ_KAPALI_ESIGI ? this.#kapali + 1 : 0;
      ham = 100 * yon * (0.2 + 0.8 * goz);
    } else {
      this.#kapali = 0;
    }
    this.#yumusak += YUMUSATMA * (ham - this.#yumusak);
    const skor = sinirla(Math.round(this.#yumusak), 0, 100);
    const durum = !veri ? DURUM.YUZ_YOK
      : this.#kapali >= 2 ? DURUM.GOZ_KAPALI
      : skor >= ODAK_ESIGI ? DURUM.ODAKLI : DURUM.DAGINIK;
    return { saniye: this.#saniye++, skor, durum: durum.ad };
  }

  #kalibreEt(veri) {
    this.#kalibrasyon.push(veri);
    if (this.#kalibrasyon.length < KALIBRASYON_ADEDI) return;
    this.#ref = {
      yatay: ortalama(this.#kalibrasyon.map((v) => v.yatay)),
      dikey: ortalama(this.#kalibrasyon.map((v) => v.dikey)),
      goz: sinirla(ortalama(this.#kalibrasyon.map((v) => v.goz)), 0.4, 1),
    };
  }
}

export function ozet(olcumler) {
  let enUzun = 0, odakSerisi = 0, kopusSerisi = 0, dagilma = 0;
  const dagilim = Object.fromEntries(Object.keys(DURUM).map((k) => [k, 0]));
  for (const o of olcumler) {
    dagilim[o.durum]++;
    const odakli = o.durum === "ODAKLI";
    odakSerisi = odakli ? odakSerisi + 1 : 0;
    kopusSerisi = odakli ? 0 : kopusSerisi + 1;
    enUzun = Math.max(enUzun, odakSerisi);
    if (kopusSerisi === DAGILMA_SN) dagilma++;
  }
  return {
    sure: olcumler.length,
    ortalama: olcumler.length ? Math.round(ortalama(olcumler.map((o) => o.skor))) : 0,
    enUzun, dagilma, dagilim,
  };
}

export function sureYaz(sn) {
  const iki = (n) => String(n).padStart(2, "0");
  const s = Math.floor(sn / 3600), d = Math.floor((sn % 3600) / 60);
  return s ? `${s}:${iki(d)}:${iki(sn % 60)}` : `${d}:${iki(sn % 60)}`;
}

/** MediaPipe'ın 4x4 (sütun öncelikli) yüz matrisinden baş açıları, derece. */
export function basAcilari(m) {
  const derece = 180 / Math.PI;
  return {
    yatay: Math.atan2(m[8], m[10]) * derece,
    dikey: Math.asin(sinirla(-m[9] / Math.hypot(m[8], m[9], m[10]), -1, 1)) * derece,
  };
}

/** Kamera yokken denemek için yapay veri. */
export function ornekUretici(rastgele = Math.random) {
  let adim = 0;
  const oynat = (n) => Math.round((rastgele() * 2 - 1) * n);
  return () => {
    const an = adim++ % 40;
    if (an >= 35 && an <= 37) return null;
    const yana = an >= 14 && an <= 19, kapali = an >= 27 && an <= 30;
    return { yatay: (yana ? 34 : 0) + oynat(6), dikey: oynat(5), goz: kapali ? 0.05 : 0.9 };
  };
}
