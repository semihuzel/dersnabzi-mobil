package com.dersnabzi.mobil.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.dersnabzi.mobil.R
import com.dersnabzi.mobil.analiz.DikkatHesaplayici
import com.dersnabzi.mobil.analiz.OturumOzeti
import com.dersnabzi.mobil.model.Oturum

/** Geçmiş oturum listesini RecyclerView'a bağlar. */
class OturumAdapter(
    private val tiklandi: (Oturum) -> Unit
) : RecyclerView.Adapter<OturumAdapter.Satir>() {

    private var oturumlar: List<Oturum> = emptyList()

    class Satir(gorunum: View) : RecyclerView.ViewHolder(gorunum) {
        val konu: TextView = gorunum.findViewById(R.id.satirKonu)
        val bilgi: TextView = gorunum.findViewById(R.id.satirBilgi)
        val skor: TextView = gorunum.findViewById(R.id.satirSkor)
    }

    fun guncelle(yeni: List<Oturum>) {
        oturumlar = yeni
        notifyDataSetChanged()
    }

    override fun getItemCount(): Int = oturumlar.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Satir =
        Satir(LayoutInflater.from(parent.context).inflate(R.layout.satir_oturum, parent, false))

    override fun onBindViewHolder(holder: Satir, position: Int) {
        val oturum = oturumlar[position]
        val context = holder.itemView.context
        val sure = OturumOzeti.sureYaz(oturum.sureSn)
        val ek = if (oturum.ornekVeri) " · " + context.getString(R.string.ornek_etiketi) else ""
        val renk = if (oturum.ortalamaSkor >= DikkatHesaplayici.ODAK_ESIGI) R.color.odakli else R.color.daginik

        holder.konu.text = oturum.konu
        holder.bilgi.text = "${tarihYaz(oturum.baslangic)} · $sure$ek"
        holder.skor.text = oturum.ortalamaSkor.toString()
        holder.skor.setTextColor(ContextCompat.getColor(context, renk))
        holder.itemView.setOnClickListener { tiklandi(oturum) }
    }
}
