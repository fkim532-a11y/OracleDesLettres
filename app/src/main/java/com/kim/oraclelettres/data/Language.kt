package com.kim.oraclelettres.data

import android.app.LocaleManager
import android.content.Context
import android.os.Build
import android.os.LocaleList
import java.io.FileNotFoundException
import java.util.Locale

/**
 * La langue de l'application (étape 11, 21/11) : le français si le téléphone (ou l'appli, depuis Android 13)
 * est réglé en français, l'anglais pour toutes les autres langues.
 */
object Language {

    val isFrench: Boolean get() = Locale.getDefault().language == "fr"

    /** « fr » ou « en » : le suffixe des fichiers de contenu (letters_fr.json, letters_en.json…). */
    val code: String get() = if (isFrench) "fr" else "en"

    /** Pour mettre en forme les dates et les heures. */
    val locale: Locale get() = if (isFrench) Locale.FRENCH else Locale.ENGLISH

    /** Le basculement dans l'appli n'existe qu'à partir d'Android 13 ; avant, l'appli suit le téléphone. */
    val canSwitch: Boolean get() = Build.VERSION.SDK_INT >= 33

    /**
     * Passe l'appli en « fr » ou « en » (Android 13 et plus) : Android garde ce choix pour l'appli seule
     * et recrée l'écran dans la nouvelle langue.
     */
    fun set(context: Context, code: String) {
        if (Build.VERSION.SDK_INT >= 33) {
            context.getSystemService(LocaleManager::class.java).applicationLocales = LocaleList.forLanguageTags(code)
        }
    }

    /** « texte » en français, “text” en anglais ; [nbsp] : espaces insécables (partages). */
    fun quote(s: String, nbsp: Boolean = false): String {
        if (!isFrench) return "\u201C$s\u201D"
        val space = if (nbsp) "\u00A0" else " "
        return "«$space$s$space»"
    }

    /** « : » en français (espace avant), « : » collé en anglais. */
    val colon: String get() = if (isFrench) " : " else ": "

    /** Lit assets/<base>_<langue>.json ; tant que la version anglaise n'existe pas, la version française. */
    fun readAsset(context: Context, base: String): String {
        val assets = context.applicationContext.assets
        return try {
            assets.open("${base}_$code.json").bufferedReader().use { it.readText() }
        } catch (_: FileNotFoundException) {
            assets.open("${base}_fr.json").bufferedReader().use { it.readText() }
        }
    }
}

/** Un contenu chargé une seule fois par langue : si la langue change, il est relu. */
class LanguageCache<T : Any> {
    @Volatile
    private var entry: Pair<String, T>? = null

    fun get(load: () -> T): T {
        val lang = Language.code
        entry?.let { if (it.first == lang) return it.second }
        return synchronized(this) {
            entry?.takeIf { it.first == lang }?.second ?: load().also { entry = lang to it }
        }
    }
}
