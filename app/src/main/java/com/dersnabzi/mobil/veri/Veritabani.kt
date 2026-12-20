package com.dersnabzi.mobil.veri

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.dersnabzi.mobil.model.DikkatDurumu
import com.dersnabzi.mobil.model.Olcum
import com.dersnabzi.mobil.model.Oturum

/** Oturumları ve saniyelik ölçümleri telefonda (SQLite) saklar. */
class Veritabani(context: Context) : SQLiteOpenHelper(context, "dersnabzi.db", null, 1) {

    override fun onConfigure(db: SQLiteDatabase) {
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE oturum (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                konu TEXT NOT NULL,
                baslangic INTEGER NOT NULL,
                sure_sn INTEGER NOT NULL,
                ortalama_skor INTEGER NOT NULL,
                odakli_sn INTEGER NOT NULL,
                en_uzun_odak_sn INTEGER NOT NULL,
                dagilma_sayisi INTEGER NOT NULL,
                ornek_veri INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE olcum (
                oturum_id INTEGER NOT NULL REFERENCES oturum(id) ON DELETE CASCADE,
                saniye INTEGER NOT NULL,
                skor INTEGER NOT NULL,
                durum TEXT NOT NULL,
                PRIMARY KEY (oturum_id, saniye)
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // İlk sürüm: henüz taşınacak eski veri yok.
    }

    /** Oturumu ve ölçümlerini birlikte yazar; biri başarısız olursa hiçbiri yazılmaz. */
    fun kaydet(oturum: Oturum, olcumler: List<Olcum>): Long {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val id = db.insertOrThrow("oturum", null, ContentValues().apply {
                put("konu", oturum.konu)
                put("baslangic", oturum.baslangic)
                put("sure_sn", oturum.sureSn)
                put("ortalama_skor", oturum.ortalamaSkor)
                put("odakli_sn", oturum.odakliSn)
                put("en_uzun_odak_sn", oturum.enUzunOdakSn)
                put("dagilma_sayisi", oturum.dagilmaSayisi)
                put("ornek_veri", if (oturum.ornekVeri) 1 else 0)
            })
            for (olcum in olcumler) {
                db.insertOrThrow("olcum", null, ContentValues().apply {
                    put("oturum_id", id)
                    put("saniye", olcum.saniye)
                    put("skor", olcum.skor)
                    put("durum", olcum.durum.name)
                })
            }
            db.setTransactionSuccessful()
            return id
        } finally {
            db.endTransaction()
        }
    }

    fun oturumlar(): List<Oturum> =
        readableDatabase.rawQuery("SELECT * FROM oturum ORDER BY baslangic DESC", null).use { c ->
            buildList { while (c.moveToNext()) add(oturumOku(c)) }
        }

    fun oturum(id: Long): Oturum? =
        readableDatabase.rawQuery("SELECT * FROM oturum WHERE id = ?", arrayOf(id.toString())).use { c ->
            if (c.moveToFirst()) oturumOku(c) else null
        }

    fun olcumler(oturumId: Long): List<Olcum> =
        readableDatabase.rawQuery(
            "SELECT saniye, skor, durum FROM olcum WHERE oturum_id = ? ORDER BY saniye",
            arrayOf(oturumId.toString())
        ).use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(Olcum(c.getInt(0), c.getInt(1), DikkatDurumu.valueOf(c.getString(2))))
                }
            }
        }

    fun sil(id: Long) {
        writableDatabase.delete("oturum", "id = ?", arrayOf(id.toString()))
    }

    private fun oturumOku(c: Cursor): Oturum {
        fun tam(ad: String) = c.getInt(c.getColumnIndexOrThrow(ad))
        return Oturum(
            id = c.getLong(c.getColumnIndexOrThrow("id")),
            konu = c.getString(c.getColumnIndexOrThrow("konu")),
            baslangic = c.getLong(c.getColumnIndexOrThrow("baslangic")),
            sureSn = tam("sure_sn"),
            ortalamaSkor = tam("ortalama_skor"),
            odakliSn = tam("odakli_sn"),
            enUzunOdakSn = tam("en_uzun_odak_sn"),
            dagilmaSayisi = tam("dagilma_sayisi"),
            ornekVeri = tam("ornek_veri") == 1
        )
    }
}
