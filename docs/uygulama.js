import { DURUM, ODAK_ESIGI, DikkatHesaplayici, ozet, sureYaz, basAcilari, ornekUretici } from "./hesap.js";

const SURUM = "1.5.0";
const KUTUPHANE = `https://cdn.jsdelivr.net/npm/@mediapipe/tasks-vision@${SURUM}`;
const MODEL = "https://storage.googleapis.com/mediapipe-models/face_landmarker/face_landmarker/float16/1/face_landmarker.task";
const ANAHTAR = "dersnabzi-mobil-oturumlar";
const $ = (id) => document.getElementById(id);

let oturum = null;      // süren oturum
let algilayici = null;  // bir kez yüklenir
let acikRapor = null;

// --- Kayıt (yalnızca bu tarayıcıda) ---
let bellek = [];
try { bellek = JSON.parse(localStorage.getItem(ANAHTAR)) || []; } catch { /* kapalıysa bellekte tut */ }
function kaydet() {
  try { localStorage.setItem(ANAHTAR, JSON.stringify(bellek)); } catch { /* bellekte kalır */ }
}

// --- Ekranlar ---
function ekran(ad) {
  for (const id of ["giris", "oturum", "rapor"]) $(id).hidden = id !== ad;
  scrollTo(0, 0);
}

const tarihYaz = (t) => new Date(t).toLocaleString("tr-TR", { day: "numeric", month: "long", hour: "2-digit", minute: "2-digit" });

function girisGoster() {
  $("bos").hidden = bellek.length > 0;
  $("liste").replaceChildren(...bellek.map((o) => {
    const oz = ozet(o.olcumler);
    const dugme = document.createElement("button"), sol = document.createElement("span");
    const ad = document.createElement("b"), bilgi = document.createElement("small"), skor = document.createElement("strong");
    ad.textContent = o.konu;
    bilgi.textContent = `${tarihYaz(o.zaman)} · ${sureYaz(oz.sure)}${o.ornek ? " · örnek veri" : ""}`;
    skor.textContent = oz.ortalama;
    skor.style.color = (oz.ortalama >= ODAK_ESIGI ? DURUM.ODAKLI : DURUM.DAGINIK).renk;
    sol.append(ad, bilgi);
    dugme.append(sol, skor);
    dugme.onclick = () => raporGoster(o);
    const li = document.createElement("li");
    li.append(dugme);
    return li;
  }));
  ekran("giris");
}

function raporGoster(o) {
  acikRapor = o;
  delete $("sil").dataset.onay;
  $("sil").textContent = "Oturumu sil";
  const oz = ozet(o.olcumler);
  $("raporKonu").textContent = o.konu;
  $("raporTarih").textContent = tarihYaz(o.zaman);
  $("raporOrnek").hidden = !o.ornek;
  $("ortalama").textContent = oz.ortalama;
  $("rSure").textContent = sureYaz(oz.sure);
  $("rUzun").textContent = sureYaz(oz.enUzun);
  $("rDagilma").textContent = oz.dagilma;
  $("dagilim").replaceChildren(...Object.entries(oz.dagilim).filter(([, n]) => n).sort((a, b) => b[1] - a[1]).map(([k, n]) => {
    const li = document.createElement("li");
    li.textContent = `${DURUM[k].etiket}: ${sureYaz(n)} (%${Math.round((n * 100) / oz.sure)})`;
    return li;
  }));
  ekran("rapor");
  ciz($("raporGrafik"), o.olcumler);
}

// --- Grafik ---
function ciz(tuval, olcumler) {
  const oran = devicePixelRatio || 1, en = tuval.clientWidth, boy = tuval.clientHeight;
  tuval.width = en * oran;
  tuval.height = boy * oran;
  const c = tuval.getContext("2d");
  c.scale(oran, oran);
  c.font = "11px system-ui, sans-serif";
  const sol = 28, sag = en - 4, ust = 8, alt = boy - 20;
  const y = (s) => alt - ((alt - ust) * s) / 100;
  const cizgi = (x1, y1, x2, y2, renk, kalin) => {
    c.strokeStyle = renk; c.lineWidth = kalin; c.beginPath(); c.moveTo(x1, y1); c.lineTo(x2, y2); c.stroke();
  };
  c.fillStyle = "#5A6B76";
  for (const s of [0, 50, 100]) { cizgi(sol, y(s), sag, y(s), "#D5DDE2", 1); c.fillText(s, 0, y(s) + 4); }
  c.setLineDash([4, 4]);
  cizgi(sol, y(ODAK_ESIGI), sag, y(ODAK_ESIGI), "#5A6B76", 1);
  c.setLineDash([]);
  if (olcumler.length < 2) return;
  const ilk = olcumler[0].saniye, son = olcumler.at(-1).saniye;
  const x = (s) => sol + ((sag - sol) * (s - ilk)) / (son - ilk);
  c.lineCap = "round";
  for (let i = 1; i < olcumler.length; i++) {
    const a = olcumler[i - 1], b = olcumler[i];
    cizgi(x(a.saniye), y(a.skor), x(b.saniye), y(b.skor), DURUM[b.durum].renk, 2.5);
  }
  c.fillText(sureYaz(ilk), sol, boy - 4);
  const sonYazi = sureYaz(son + 1);
  c.fillText(sonYazi, sag - c.measureText(sonYazi).width, boy - 4);
}

// --- Yüz algılama ---
let yukleme = null;
function algilayiciYukle() {
  // Aynı anda iki kez yüklenmesin; hata olursa sonraki deneme baştan başlasın.
  yukleme ??= yukle().catch((e) => { yukleme = null; throw e; });
  return yukleme;
}

async function yukle() {
  const { FaceLandmarker, FilesetResolver } = await import(`${KUTUPHANE}/vision_bundle.mjs`);
  const dosyalar = await FilesetResolver.forVisionTasks(`${KUTUPHANE}/wasm`);
  algilayici = await FaceLandmarker.createFromOptions(dosyalar, {
    baseOptions: { modelAssetPath: MODEL },
    runningMode: "VIDEO",
    numFaces: 1,
    outputFaceBlendshapes: true,
    outputFacialTransformationMatrixes: true,
  });
}

function yuzOku(video) {
  const s = algilayici.detectForVideo(video, performance.now());
  const matris = s.facialTransformationMatrixes?.[0], sekiller = s.faceBlendshapes?.[0]?.categories;
  if (!matris || !sekiller) return null;
  const kirpma = (ad) => sekiller.find((k) => k.categoryName === ad)?.score ?? 0;
  return { ...basAcilari(matris.data), goz: 1 - (kirpma("eyeBlinkLeft") + kirpma("eyeBlinkRight")) / 2 };
}

// --- Oturum ---
function konuAl() {
  const konu = $("konu").value.trim();
  $("konuHata").textContent = konu ? "" : "Önce bir konu yaz";
  if (!konu) $("konu").focus();
  return konu;
}

const HATALAR = {
  NotAllowedError: "Kamera izni verilmedi. Tarayıcı ayarından izin verip yeniden dene.",
  NotFoundError: "Kamera bulunamadı. Kamerasız örnek oturumu deneyebilirsin.",
  NotReadableError: "Kamerayı başka bir uygulama kullanıyor olabilir.",
};

async function baslat(ornek) {
  const konu = konuAl();
  if (!konu || oturum) return;
  $("girisHata").textContent = "";
  const bu = { konu, ornek, zaman: Date.now(), olcumler: [], hesap: new DikkatHesaplayici(), akis: null, sayac: 0 };
  oturum = bu;
  $("oturumKonu").textContent = konu;
  $("sure").textContent = "0:00";
  $("skor").textContent = "–";
  $("skor").style.color = $("durum").style.color = "";
  $("durum").textContent = ornek ? "Hazırlanıyor" : "Kamera açılıyor";
  $("video").hidden = ornek;
  $("ornekKutu").hidden = !ornek;
  $("bitir").disabled = true;
  ekran("oturum");
  ciz($("grafik"), []);

  let oku = ornekUretici();
  if (!ornek) {
    try {
      const akis = await navigator.mediaDevices.getUserMedia({ video: { facingMode: "user", width: 640, height: 480 }, audio: false });
      if (oturum !== bu) { akis.getTracks().forEach((t) => t.stop()); return; }
      bu.akis = akis;
      $("video").srcObject = akis;
      await $("video").play();
      $("durum").textContent = "Yüz algılama yükleniyor";
      await algilayiciYukle();
      if (oturum !== bu) return;
      oku = () => yuzOku($("video"));
    } catch (e) {
      if (oturum !== bu) return;
      console.error(e);
      kapat();
      girisGoster();
      $("girisHata").textContent = HATALAR[e.name] || "Yüz algılama yüklenemedi. İnternetini kontrol edip yeniden dene.";
      return;
    }
  }
  bu.sayac = setInterval(() => {
    if (document.hidden) return; // sekme arkadayken ölçme
    let veri;
    try { veri = oku(); } catch (e) { console.error(e); $("durum").textContent = "Yüz analizi çalışmadı"; return; }
    const o = bu.hesap.isle(veri);
    if (!o) { $("durum").textContent = veri ? "Çalıştığın yere bak, ayarlanıyor" : "Yüzünü kadraja al"; return; }
    bu.olcumler.push(o);
    const d = DURUM[o.durum];
    $("skor").textContent = o.skor;
    $("durum").textContent = d.etiket;
    $("skor").style.color = $("durum").style.color = d.renk;
    $("sure").textContent = sureYaz(bu.olcumler.length);
    $("bitir").disabled = bu.olcumler.length < 5;
    ciz($("grafik"), bu.olcumler.slice(-60));
  }, 1000);
}

function kapat() {
  clearInterval(oturum?.sayac);
  oturum?.akis?.getTracks().forEach((t) => t.stop());
  $("video").srcObject = null;
  oturum = null;
}

$("form").onsubmit = (e) => { e.preventDefault(); baslat(false); };
$("konu").oninput = () => { $("konuHata").textContent = ""; };
// Konu yazılırken model arka planda yüklensin, oturum beklemeden başlasın.
$("konu").onfocus = () => algilayiciYukle().catch(() => {});
$("ornek").onclick = () => baslat(true);
$("vazgec").onclick = () => { kapat(); girisGoster(); };
$("bitir").onclick = () => {
  const { konu, ornek, zaman, olcumler } = oturum;
  kapat();
  const kayit = { konu, ornek, zaman, olcumler };
  bellek = [kayit, ...bellek].slice(0, 20);
  kaydet();
  raporGoster(kayit);
};
$("yeni").onclick = girisGoster;
$("sil").onclick = () => {
  if ($("sil").dataset.onay) {
    bellek = bellek.filter((o) => o !== acikRapor);
    kaydet();
    girisGoster();
  }
  const onay = !$("sil").dataset.onay && !$("rapor").hidden;
  if (onay) $("sil").dataset.onay = "1"; else delete $("sil").dataset.onay;
  $("sil").textContent = onay ? "Emin misin? Silmek için tekrar bas" : "Oturumu sil";
};
addEventListener("resize", () => { if (!$("rapor").hidden) ciz($("raporGrafik"), acikRapor.olcumler); });

girisGoster();
