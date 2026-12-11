package com.kora.app.ui.components

import androidx.annotation.DrawableRes
import com.kora.app.R

/**
 * Decorados en estilo sticker (generados con Figma AI, frames 40:2 a 40:6 del Figma de animales).
 * Cada lista tiene varios diseños: para cambiar uno, cambia el índice en las vals de abajo.
 */
object KoraDecor {
    data class Option(
        val name: String,
        @DrawableRes val drawable: Int,
        /** Ancho / alto de la imagen (ya recortada al contorno). */
        val aspect: Float,
        /** Solo escenarios: altura (0..1 desde arriba) del centro de la superficie donde se para la mascota. */
        val topFraction: Float = 0f,
        /** Solo estrellas: versión difuminada para el cielo (queda detrás del difuminado). */
        @DrawableRes val blurred: Int = drawable,
    )

    val stages = listOf(
        Option("Tronco con hongos naranjas", R.drawable.deco_tronco_1, 800f / 596f, topFraction = 0.17f),
        Option("Tronco con hongos mágicos", R.drawable.deco_tronco_2, 800f / 571f, topFraction = 0.17f),
        Option("Roca con musgo y hongos", R.drawable.deco_tronco_3, 800f / 415f, topFraction = 0.22f),
    )

    val stars = listOf(
        Option("Estrella dorada", R.drawable.deco_estrella_1, 256f / 258f, blurred = R.drawable.deco_estrella_1_blur),
        Option("Destello", R.drawable.deco_estrella_2, 256f / 279f, blurred = R.drawable.deco_estrella_2_blur),
    )

    // ---- Diseños en uso ----
    val stage = stages[0]
    val star = stars[0]
    val sparkle = stars[1]
}
