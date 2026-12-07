package com.kim.oraclelettres.data

import android.content.Context
import com.kim.oraclelettres.data.model.Root
import org.json.JSONObject

/** Lit les racines dans assets/roots_fr.json (une seule fois, puis les garde). */
object RootRepository {

    private val cache = LanguageCache<List<Root>>()

    fun get(context: Context): List<Root> =
        cache.get { load(context.applicationContext) }

    private fun load(context: Context): List<Root> {
        val text = Language.readAsset(context, "roots")
        val roots = JSONObject(text).getJSONArray("roots")
        return List(roots.length()) { i ->
            val r = roots.getJSONObject(i)
            val letters = r.getJSONArray("letters")
            Root(
                root = r.getString("root"),
                letters = List(letters.length()) { letters.getInt(it) },
                meaning = r.getString("meaning"),
                example = r.getString("example"),
                exampleTranslit = r.getString("exampleTranslit"),
                exampleMeaning = r.getString("exampleMeaning"),
                message = r.optString("message")
            )
        }
    }
}
