package com.kim.oraclelettres.data

import android.content.Context
import com.kim.oraclelettres.data.model.NameEntry
import com.kim.oraclelettres.data.model.NameTranscriber
import com.kim.oraclelettres.data.model.NameTranscription
import com.kim.oraclelettres.data.model.NameView
import com.kim.oraclelettres.data.model.TranslitRules
import org.json.JSONObject

/** Lit names_fr.json (ou _en) et translit_rules.json (ou _en) (une fois par langue), et transcrit un prénom. */
object NameRepository {

    private class Data(val names: List<NameEntry>, val rules: TranslitRules)

    private val cache = LanguageCache<Data>()

    private fun get(context: Context): Data =
        cache.get { load(context.applicationContext) }

    private fun load(context: Context): Data {
        fun read(file: String) = context.assets.open(file).bufferedReader().use { it.readText() }
        return Data(
            names = NameTranscriber.parseNames(Language.readAsset(context, "names")),
            rules = NameTranscriber.parseRules(read(if (Language.isFrench) "translit_rules.json" else "translit_rules_en.json"))
        )
    }

    /** La note de names_fr.json (écran À propos). */
    fun note(context: Context): String =
        JSONObject(Language.readAsset(context, "names")).getString("note")

    fun transcribe(context: Context, input: String): NameTranscription {
        val d = get(context)
        return NameTranscriber.transcribe(input, d.names, d.rules)
    }

    /** Un prénom gardé dans le journal (voir [NameTranscriber.restore]). */
    fun restore(context: Context, input: String, ids: List<Int>): NameView {
        val d = get(context)
        return NameTranscriber.restore(input, ids, d.names, d.rules)
    }
}
