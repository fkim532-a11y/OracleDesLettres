package com.kim.oraclelettres.ui.share

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.kim.oraclelettres.R
import com.kim.oraclelettres.data.SettingsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.hypot
import kotlin.random.Random

/**
 * Une image à partager (modèle B validé le 18/11) : sur le ciel de nuit, la lettre (ou le mot) en or,
 * le nom, une ligne dessous, le symbole argenté s'il y en a un, une citation, puis le nom de l'application.
 */
data class ShareCard(
    val hebrew: String,              // la grande lettre, ou le mot hébreu
    val title: String,               // « ALEPH », « AYIN · TAV », « JEAN »
    val subtitle: String? = null,    // « Le bœuf · valeur 1 »
    val hebrewLine: String? = null,  // une ligne en hébreu sous le titre (la date de naissance hébraïque)
    val symbolRes: Int = 0,          // le symbole argenté, 0 = aucun
    val quote: String? = null,       // la question de la lettre, le sens d'une racine…
    val caption: String? = null,     // « Ma lettre du jour »
    val body: String = "",           // le texte sous l'image : la lecture en entier
    val signed: Boolean = false,     // commence par « Tirage de François » (ou « Mon tirage »)
    val themeLabel: String? = null,  // « Bien-être », après la signature
    val glow: Int? = null            // couleur du halo (celle du groupe, pour une lettre seule) ; null = halo doré
) {
    /** Le texte qui accompagne l'image : la signature, la lecture, le nom de l'application. */
    fun text(appName: String, signature: String?): String = listOfNotNull(
        signature?.let { s -> listOfNotNull(s, themeLabel).joinToString(" · ") },
        body.ifBlank { null },
        appName
    ).joinToString("\n\n")
}

object ShareImage {

    private const val W = 1080
    private const val H = 1920
    // « Or poli », comme GoldBrush dans l'appli (20/11)
    private val GOLD = intArrayOf(
        0xFFFFF3C4.toInt(), 0xFFF0C95A.toInt(), 0xFFA9781E.toInt(),
        0xFFE7B94A.toInt(), 0xFFFBE29A.toInt(), 0xFF9A6B17.toInt()
    )
    private val GOLD_STOPS = floatArrayOf(0f, 0.28f, 0.5f, 0.62f, 0.8f, 1f)
    private const val IVORY = 0xFFD9CFB6.toInt()
    private const val IVORY_LIGHT = 0xFFEFE6D2.toInt()
    private const val GOLD_MID = 0xFFC9A44C.toInt()

    /** Dessine l'image, l'enregistre dans le cache et ouvre le menu de partage d'Android. */
    suspend fun share(context: Context, card: ShareCard) {
        val appName = context.getString(R.string.share_app_name)
        val name = SettingsRepository.userName(context).first().trim()
        val signature = if (!card.signed) null
            else if (name.isEmpty()) context.getString(R.string.share_mine)
            else context.getString(R.string.share_by, name)
        val uri = withContext(Dispatchers.Default) {
            val bitmap = draw(context, card, appName)
            val dir = File(context.cacheDir, "shared").apply { mkdirs() }
            dir.listFiles()?.forEach { it.delete() }   // un seul fichier à la fois
            val file = File(dir, "oracle_${System.currentTimeMillis()}.png")
            file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bitmap.recycle()
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, card.text(appName, signature))
            clipData = ClipData.newRawUri(null, uri)   // l'aperçu de l'image dans le menu de partage
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, context.getString(R.string.share)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun draw(context: Context, card: ShareCard, appName: String): Bitmap {
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        sky(context, c)

        val hebrewFont = ResourcesCompat.getFont(context, R.font.frank_ruhl_libre) ?: Typeface.SERIF
        val regular = ResourcesCompat.getFont(context, R.font.cormorant_garamond_regular) ?: Typeface.SERIF
        val italic = ResourcesCompat.getFont(context, R.font.cormorant_garamond_italic) ?: Typeface.SERIF
        val medium = ResourcesCompat.getFont(context, R.font.cormorant_garamond_medium) ?: Typeface.SERIF

        // La lettre (ou le mot) en or : aussi grande que possible, 470 px au plus pour une lettre seule
        val big = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = hebrewFont
            fontVariationSettings = "'wght' 700"
            textSize = 470f
        }
        val maxWidth = W * 0.84f
        if (big.measureText(card.hebrew) > maxWidth) big.textSize *= maxWidth / big.measureText(card.hebrew)
        if (card.hebrew.length > 2) big.textSize = big.textSize.coerceAtMost(300f)
        // Sans symbole ni citation (une racine inconnue), le bloc descend vers le milieu de l'image
        var y = if (card.symbolRes == 0 && card.quote == null) H * 0.24f else H * 0.06f
        y += goldText(c, card.hebrew, big, y, card.glow)

        y += 56f
        y += text(c, card.title, paint(regular, 54f, IVORY, spacing = 0.45f), y, W * 0.9f)
        card.subtitle?.let { y += 26f + text(c, it, paint(italic, 40f, GOLD_MID), y + 26f, W * 0.9f) }
        card.hebrewLine?.let {
            val p = paint(hebrewFont, 64f, GOLD_MID).apply { fontVariationSettings = "'wght' 700" }
            y += 30f + text(c, it, p, y + 30f, W * 0.9f)
        }
        y += 70f

        // Le bas : la citation, au-dessus du pied de page
        val footer = H - 170f
        val quotePaint = paint(italic, 52f, IVORY_LIGHT)
        val quote = card.quote?.let { "« $it »" }
        val quoteLayout = quote?.let { layout(it, quotePaint, W * 0.80f) }
        val quoteH = quoteLayout?.height?.toFloat() ?: 0f

        if (card.symbolRes != 0) {
            val qTop = footer - 60f - quoteH
            symbol(context, c, card.symbolRes, top = y - 30f, bottom = qTop - 40f)
            quoteLayout?.let { draw(c, it, qTop) }
        } else {
            quoteLayout?.let { draw(c, it, (y + footer) / 2f - quoteH / 2f) }
        }

        card.caption?.let { text(c, it, paint(regular, 36f, IVORY), H - 168f, W * 0.9f) }
        text(c, appName.uppercase(), paint(medium, 30f, GOLD_MID, spacing = 0.22f), H - 112f, W * 0.95f)
        return bmp
    }

    // --- Le ciel ---

    private fun sky(context: Context, c: Canvas) {
        val bg = Paint().apply {
            shader = RadialGradient(
                W / 2f, H * 0.42f, hypot(W.toFloat(), H.toFloat()) * 0.6f,
                intArrayOf(0xFF101233.toInt(), 0xFF090A20.toInt(), 0xFF040510.toInt()), floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        c.drawRect(0f, 0f, W.toFloat(), H.toFloat(), bg)
        // La nébuleuse de l'application (même image, même opacité que StarryBackground), recadrée pour couvrir l'image
        BitmapFactory.decodeResource(context.resources, R.drawable.nebula)?.let { neb ->
            val k = maxOf(W.toFloat() / neb.width, H.toFloat() / neb.height)
            val w = neb.width * k
            val h = neb.height * k
            val left = (W - w) / 2f
            val top = (H - h) / 2f
            c.drawBitmap(neb, null, android.graphics.RectF(left, top, left + w, top + h), Paint(Paint.FILTER_BITMAP_FLAG).apply { alpha = 102 })
            neb.recycle()
        }
        val rnd = Random(3)
        val star = Paint(Paint.ANTI_ALIAS_FLAG)
        repeat(W * H / 9000) {
            val a = rnd.nextInt(90, 231)
            star.color = Color.argb(255, a, a, (a + 15).coerceAtMost(255))
            c.drawCircle(rnd.nextFloat() * W, rnd.nextFloat() * H, listOf(1f, 1f, 1f, 1.5f, 2f).random(rnd), star)
        }
    }

    // --- Les textes (centrés, de droite à gauche si c'est de l'hébreu) ---

    private fun paint(face: Typeface, size: Float, color: Int, spacing: Float = 0f) =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = face
            textSize = size
            this.color = color
            letterSpacing = spacing
            fontFeatureSettings = "lnum"
        }

    private fun layout(s: String, p: TextPaint, width: Float): StaticLayout =
        StaticLayout.Builder.obtain(s, 0, s.length, p, width.toInt())
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(0f, 1.15f)
            .build()

    private fun draw(c: Canvas, l: StaticLayout, top: Float) {
        c.save()
        c.translate((W - l.width) / 2f, top)
        l.draw(c)
        c.restore()
    }

    /** Écrit [s] centré à partir de [top] ; rend sa hauteur. */
    private fun text(c: Canvas, s: String, p: TextPaint, top: Float, width: Float): Float {
        val l = layout(s, p, width)
        draw(c, l, top)
        return l.height.toFloat()
    }

    /** La lettre en or : un halo flou (doré, ou de la couleur [glow]), puis le dégradé or de haut en bas. */
    private fun goldText(c: Canvas, s: String, p: TextPaint, top: Float, glow: Int?): Float {
        val bounds = Rect().also { p.getTextBounds(s, 0, s.length, it) }
        val l = layout(s, p, W.toFloat())
        val glyphTop = top + l.getLineBaseline(0) + bounds.top
        p.shader = null
        p.color = GOLD_MID
        if (glow == null) p.setShadowLayer(36f, 0f, 0f, 0x59F3D98B)
        else p.setShadowLayer(44f, 0f, 0f, (glow and 0x00FFFFFF) or 0xBF000000.toInt())   // 75 % comme dans l'appli
        draw(c, l, top)
        p.clearShadowLayer()
        p.shader = LinearGradient(0f, glyphTop, 0f, glyphTop + bounds.height(), GOLD, GOLD_STOPS, Shader.TileMode.CLAMP)
        draw(c, layout(s, p, W.toFloat()), top)
        return l.getLineBaseline(0) + bounds.bottom.toFloat()   // jusqu'au bas du dessin de la lettre
    }

    /** Le symbole argenté, aussi grand que la place le permet (62 % de la largeur au plus), un peu transparent. */
    private fun symbol(context: Context, c: Canvas, res: Int, top: Float, bottom: Float) {
        val room = bottom - top
        if (room < 120f) return
        val src = BitmapFactory.decodeResource(context.resources, res) ?: return
        var h = room
        var w = src.width * h / src.height
        if (w > W * 0.62f) { w = W * 0.62f; h = src.height * w / src.width }
        val left = (W - w) / 2f
        val y = top + (room - h) / 2f
        c.drawBitmap(src, null, android.graphics.RectF(left, y, left + w, y + h), Paint(Paint.FILTER_BITMAP_FLAG).apply { alpha = 180 })
        src.recycle()
    }
}
