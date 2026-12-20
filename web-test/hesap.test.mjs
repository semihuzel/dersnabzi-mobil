import test from "node:test";
import assert from "node:assert/strict";
import { DikkatHesaplayici, ozet, sureYaz, basAcilari, ornekUretici } from "../docs/hesap.js";

const duz = { yatay: 0, dikey: 0, goz: 0.9 };
const kalibreli = (ref = duz) => {
  const h = new DikkatHesaplayici();
  for (let i = 0; i < 3; i++) assert.equal(h.isle(ref), null);
  return h;
};

test("aynı pozisyonda kalan odaklıdır", () => {
  const h = kalibreli();
  for (let i = 0; i < 5; i++) assert.deepEqual(h.isle(duz), { saniye: i, skor: 100, durum: "ODAKLI" });
});
test("kitaba bakarak kalibre eden kitaba bakarken odaklıdır", () => {
  const kitap = { yatay: 15, dikey: -22, goz: 0.5 };
  assert.equal(kalibreli(kitap).isle(kitap).durum, "ODAKLI");
});
test("başını çeviren dağınıktır", () => {
  const h = kalibreli(); let son;
  for (let i = 0; i < 4; i++) son = h.isle({ yatay: 40, dikey: 0, goz: 1 });
  assert.equal(son.durum, "DAGINIK"); assert.ok(son.skor < 15);
});
test("tek göz kırpma bozmaz, kapalı kalan göz bozar", () => {
  const h = kalibreli(), kapali = { yatay: 0, dikey: 0, goz: 0 };
  h.isle(duz);
  assert.equal(h.isle(kapali).durum, "ODAKLI");
  assert.equal(h.isle(kapali).durum, "GOZ_KAPALI");
});
test("yüz kaybolunca skor düşer", () => {
  const h = kalibreli(), a = h.isle(null), b = h.isle(null);
  assert.equal(a.durum, "YUZ_YOK"); assert.ok(b.skor < a.skor);
});
test("özet ve süre", () => {
  const s = ["ODAKLI", "DAGINIK", "YUZ_YOK", "DAGINIK", "DAGINIK", "ODAKLI"].map((durum, i) => ({ saniye: i, skor: 50, durum }));
  assert.equal(ozet(s).dagilma, 1); assert.equal(ozet([]).ortalama, 0); assert.equal(sureYaz(3675), "1:01:15");
});
test("matristen baş açıları", () => {
  const r = Math.PI / 6, c = Math.cos(r), s = Math.sin(r);
  const yana = basAcilari([c, 0, -s, 0, 0, 1, 0, 0, s, 0, c, 0, 0, 0, 0, 1]);
  assert.ok(Math.abs(yana.yatay - 30) < 1e-6 && Math.abs(yana.dikey) < 1e-6);
  const yukari = basAcilari([1, 0, 0, 0, 0, c, s, 0, 0, -s, c, 0, 0, 0, 0, 1]);
  assert.ok(Math.abs(yukari.dikey - 30) < 1e-6 && Math.abs(yukari.yatay) < 1e-6);
});
test("örnek veri bütün durumları üretir", () => {
  const h = new DikkatHesaplayici(), u = ornekUretici(() => 0.5);
  const o = Array.from({ length: 43 }, () => h.isle(u())).filter(Boolean);
  assert.ok(Object.values(ozet(o).dagilim).every((n) => n > 0));
});
