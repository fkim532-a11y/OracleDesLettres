package com.kim.oraclelettres.data

import android.content.Context
import org.json.JSONObject

/** Lit les prières des 22 lettres dans assets/prayers_fr.json ou _en (une fois par langue). */
object PrayerRepository {

    private val cache = LanguageCache<Map<Int, String>>()

    /** La prière de chaque lettre, par id de lettre (1 = Aleph … 22 = Tav). */
    fun getPrayers(context: Context): Map<Int, String> =
        cache.get { load(context.applicationContext) }

    private fun load(context: Context): Map<Int, String> {
        val text = Language.readAsset(context, "prayers")
        val array = JSONObject(text).getJSONArray("prayers")
        return (0 until array.length()).associate { i ->
            val o = array.getJSONObject(i)
            o.getInt("id") to o.getString("text")
        }
    }
}
