package com.kim.oraclelettres.data

import android.annotation.SuppressLint
import android.content.Context
import com.kim.oraclelettres.data.model.Letter
import com.kim.oraclelettres.data.model.LetterGroup
import com.kim.oraclelettres.data.model.LetterMeditation
import com.kim.oraclelettres.data.model.LetterThemes
import org.json.JSONObject

/**
 * Lit les 22 lettres dans assets/letters_fr.json ou _en (une fois par langue).
 * Les textes ne sont jamais modifiés : on les charge et on les affiche.
 */
object LetterRepository {

    private val cache = LanguageCache<List<Letter>>()

    fun getLetters(context: Context): List<Letter> =
        cache.get { load(context.applicationContext) }

    fun getLetter(context: Context, id: Int): Letter? =
        getLetters(context).firstOrNull { it.id == id }

    private fun load(context: Context): List<Letter> {
        val text = Language.readAsset(context, "letters")
        val array = JSONObject(text).getJSONArray("letters")
        return List(array.length()) { i -> parseLetter(context, array.getJSONObject(i)) }
    }

    private fun parseLetter(context: Context, o: JSONObject): Letter {
        val keywords = o.getJSONArray("keywords")
        val themes = o.getJSONObject("themes")
        val meditation = o.getJSONObject("meditation")
        val symbol = o.getString("symbol")
        val image = o.getString("image")
        return Letter(
            id = o.getInt("id"),
            char = o.getString("char"),
            name = o.getString("name"),
            value = o.getInt("value"),
            group = LetterGroup.fromJson(o.getString("group")),
            pictogram = o.getString("pictogram"),
            keywords = List(keywords.length()) { keywords.getString(it) },
            symbolism = o.getString("symbolism"),
            message = o.getString("message"),
            question = o.getString("question"),
            themes = LetterThemes(
                love = themes.getString("love"),
                work = themes.getString("work"),
                wellbeing = themes.getString("wellbeing"),
                spiritual = themes.getString("spiritual")
            ),
            meditation = LetterMeditation(
                intention = meditation.getString("intention"),
                guide = meditation.getString("guide")
            ),
            image = image,
            symbol = symbol,
            symbolWidth = o.optDouble("symbolWidth", 0.54).toFloat(),
            symbolRes = drawableId(context, symbol),
            imageRes = drawableId(context, image)
        )
    }

    // Retrouve l'image par son nom (les symboles sont protégés par res/raw/keep.xml)
    @SuppressLint("DiscouragedApi")
    private fun drawableId(context: Context, name: String): Int =
        context.resources.getIdentifier(name, "drawable", context.packageName)
}
