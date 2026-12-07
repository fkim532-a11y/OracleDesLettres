package com.kim.oraclelettres.data

import android.content.Context
import com.kim.oraclelettres.data.model.BreastplateData
import com.kim.oraclelettres.data.model.Stone
import org.json.JSONObject

/** Lit le pectoral dans assets/breastplate_fr.json (une seule fois, puis le garde). */
object BreastplateRepository {

    private val cache = LanguageCache<BreastplateData>()

    fun get(context: Context): BreastplateData =
        cache.get { load(context.applicationContext) }

    private fun load(context: Context): BreastplateData {
        val text = Language.readAsset(context, "breastplate")
        val o = JSONObject(text)
        val stones = o.getJSONArray("stones")
        return BreastplateData(
            intro = o.getString("intro"),
            note = o.getString("note"),
            stones = List(stones.length()) { i ->
                val s = stones.getJSONObject(i)
                val letters = s.getJSONArray("letters")
                Stone(
                    id = s.getInt("id"),
                    row = s.getInt("row"),
                    col = s.getInt("col"),
                    hebrewName = s.getString("hebrewName"),
                    translit = s.getString("translit"),
                    name = s.getString("name"),
                    color = android.graphics.Color.parseColor(s.getString("color")),
                    tribeHebrew = s.getString("tribeHebrew"),
                    tribe = s.getString("tribe"),
                    tribeMeaning = s.getString("tribeMeaning"),
                    letters = List(letters.length()) { letters.getInt(it) }
                )
            }
        )
    }
}
