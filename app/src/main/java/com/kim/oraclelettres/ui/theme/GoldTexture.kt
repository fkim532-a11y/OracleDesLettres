package com.kim.oraclelettres.ui.theme

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode

/**
 * Brosse « feuille d'or » (20/11, grande lettre de la révélation) : l'image gold_leaf posée sur le texte,
 * agrandie sans déformation pour le couvrir, centrée.
 * Image : photo de feuille d'or (Gemini) préparée par oracle_lettres_pour_claude/outils/preparer_or.py.
 */
class GoldTextureBrush(private val image: ImageBitmap) : ShaderBrush() {
    override fun createShader(size: Size): Shader {
        val shader = ImageShader(image, TileMode.Clamp, TileMode.Clamp)
        val scale = maxOf(size.width / image.width, size.height / image.height)
        shader.setLocalMatrix(android.graphics.Matrix().apply {
            setScale(scale, scale)
            postTranslate((size.width - image.width * scale) / 2f, (size.height - image.height * scale) / 2f)
        })
        return shader
    }
}
