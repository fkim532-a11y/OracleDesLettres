package com.kim.oraclelettres.data

import android.content.Context
import com.kim.oraclelettres.data.model.Sefira
import com.kim.oraclelettres.data.model.TreeData
import com.kim.oraclelettres.data.model.TreePath
import org.json.JSONObject

/** Lit l'Arbre de Vie dans assets/tree_fr.json (une seule fois, puis le garde). */
object TreeRepository {

    private val cache = LanguageCache<TreeData>()

    fun getTree(context: Context): TreeData =
        cache.get { load(context.applicationContext) }

    private fun load(context: Context): TreeData {
        val text = Language.readAsset(context, "tree")
        val o = JSONObject(text)
        val sefirot = o.getJSONArray("sefirot")
        val paths = o.getJSONArray("paths")
        return TreeData(
            source = o.getString("source"),
            intro = o.getString("intro"),
            note = o.getString("note"),
            sefirot = List(sefirot.length()) { i ->
                val s = sefirot.getJSONObject(i)
                Sefira(
                    id = s.getInt("id"),
                    hebrew = s.getString("hebrew"),
                    translit = s.getString("translit"),
                    name = s.getString("name"),
                    x = s.getDouble("x").toFloat(),
                    y = s.getDouble("y").toFloat(),
                    text = s.getString("text")
                )
            },
            paths = List(paths.length()) { i ->
                val p = paths.getJSONObject(i)
                TreePath(
                    letter = p.getInt("letter"),
                    char = p.getString("char"),
                    from = p.getInt("from"),
                    to = p.getInt("to")
                )
            }
        )
    }
}
