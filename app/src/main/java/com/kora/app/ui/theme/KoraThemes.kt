package com.kora.app.ui.theme

import androidx.annotation.DrawableRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import com.kora.app.R

/** Una escena de fondo elegible (imagen completa + miniatura para el selector). */
data class SceneOption(val label: String, @DrawableRes val image: Int, @DrawableRes val thumb: Int)

/** Pieza central del Inicio donde flota la burbuja del logo. */
data class StageArt(
    @DrawableRes val drawable: Int,
    /** Ancho / alto de la imagen. */
    val aspect: Float,
    /** Altura (0..1 desde arriba) de la superficie sobre la que flota la burbuja. */
    val topFraction: Float,
)

/**
 * Tema visual completo de la app: colores, fondo, decorados del Inicio, criaturas y
 * opciones de tarjeta. Al cambiar de tema todo se redibuja con el tema nuevo.
 */
data class KoraThemeSpec(
    val key: String,
    val label: String,
    @DrawableRes val preview: Int,
    // Colores
    val night: Color,
    val panel: Color,
    val accent: Color,
    val accentSoft: Color,
    val topBar: List<Color>,
    val primaryButton: Color,
    val primaryShadow: Color,
    val secondaryButton: Color,
    val secondaryShadow: Color,
    /** Tinte de la burbuja del logo. */
    val bubbleTint: Color,
    /** Luces que flotan sobre el fondo (luciérnagas / plancton). */
    val glow: Color,
    // Fondo
    val scenes: List<SceneOption>,
    @DrawableRes val sky: Int?,
    val skyStars: Boolean,
    /** Estrellas que titilan por encima de la escena (cuando el cielo está dibujado en ella). */
    val starsOverScene: Boolean = false,
    @DrawableRes val roots: Int?,
    // Inicio
    val stage: StageArt,
    @DrawableRes val branch: Int,
    val branchAspect: Float,
    /** Punto de la rama (0..1) donde se posan los animales del título. */
    val perchX: Float,
    val perchY: Float,
    @DrawableRes val frontLeft: Int,
    val frontLeftAspect: Float,
    @DrawableRes val frontRight: Int,
    val frontRightAspect: Float,
    // Tarjetas
    val frames: List<String>,
    val backgrounds: List<String>,
    /** Equivalencias para que las tarjetas creadas con el otro tema se vean con este. */
    val frameMap: Map<String, String>,
    val backgroundMap: Map<String, String>,
) {
    val isOcean: Boolean get() = key == "oceano"
    val isDesert: Boolean get() = key == "desierto"
    val isAmazon: Boolean get() = key == "amazonas"

    /**
     * Traduce un borde de otro tema al de este: primero por la tabla de equivalencias y si no,
     * por posición (el 1.º borde de un tema equivale al 1.º del otro, y así).
     */
    fun frame(key: String): String = translate(key, frames, frameMap) { it.frames }
    fun background(key: String): String = translate(key, backgrounds, backgroundMap) { it.backgrounds }

    private fun translate(key: String, own: List<String>, map: Map<String, String>, list: (KoraThemeSpec) -> List<String>): String {
        if (key in own || own.isEmpty()) return key
        map[key]?.let { return it }
        val source = KoraThemes.all.firstOrNull { key in list(it) } ?: return key
        return own[list(source).indexOf(key) % own.size]
    }
}

object KoraThemes {
    val Bosque = KoraThemeSpec(
        key = "bosque",
        label = "Bosque",
        preview = R.drawable.fondo_bosque_3_mini,
        night = Color(0xFF120B1F),
        panel = Color(0xD91A1433),
        accent = Color(0xFFA855F7),
        accentSoft = Color(0xFFD8B4FE),
        topBar = listOf(Color(0xE61A112A), Color(0xE63A1A52), Color(0xC7581C87)),
        primaryButton = Color(0xFF5E8C3A),
        primaryShadow = Color(0xFF34521F),
        secondaryButton = Color(0xFF8A5A3B),
        secondaryShadow = Color(0xFF55361F),
        bubbleTint = Color(0xFFC9B8FF),
        glow = Color(0xFFFFD166),
        scenes = listOf(
            SceneOption("Bosque mágico", R.drawable.fondo_bosque_0, R.drawable.fondo_bosque_0_mini),
            SceneOption("Copas frondosas", R.drawable.fondo_bosque_1, R.drawable.fondo_bosque_1_mini),
            SceneOption("Bosque cálido", R.drawable.fondo_bosque_2, R.drawable.fondo_bosque_2_mini),
            SceneOption("Muro de helechos", R.drawable.fondo_bosque_3, R.drawable.fondo_bosque_3_mini),
        ),
        sky = R.drawable.fondo_cielo,
        skyStars = true,
        roots = R.drawable.fondo_raices,
        stage = StageArt(R.drawable.deco_tronco_1, 800f / 596f, 0.17f),
        branch = R.drawable.fondo_rama,
        branchAspect = 587f / 1000f,
        perchX = 0.62f,
        perchY = 0.50f,
        frontLeft = R.drawable.fondo_hojas_izq,
        frontLeftAspect = 330f / 531f,
        frontRight = R.drawable.fondo_hojas_der,
        frontRightAspect = 321f / 503f,
        frames = listOf("ramitas", "hongos", "helechos", "bellotas", "noche"),
        backgrounds = listOf("hojas", "bosque", "noche", "suelo"),
        frameMap = mapOf("conchas" to "hongos", "olas" to "ramitas", "cactus" to "hongos", "dunas" to "noche"),
        backgroundMap = mapOf("burbujas" to "hojas", "arena" to "suelo", "estrellas" to "noche", "dunas" to "suelo"),
    )

    val Oceano = KoraThemeSpec(
        key = "oceano",
        label = "Océano",
        preview = R.drawable.oc_escena_mini,
        night = Color(0xFF041A2C),
        panel = Color(0xD9082A44),
        accent = Color(0xFF2EC4D6),
        accentSoft = Color(0xFF9BE7F0),
        topBar = listOf(Color(0xE6041A2C), Color(0xE60A3A5C), Color(0xC70E7490)),
        primaryButton = Color(0xFF1E9AA8),
        primaryShadow = Color(0xFF0E5A66),
        secondaryButton = Color(0xFFE0735A),
        secondaryShadow = Color(0xFF9A4433),
        bubbleTint = Color(0xFFA5F3FC),
        glow = Color(0xFFBFF6FF),
        scenes = listOf(SceneOption("Fondo marino", R.drawable.oc_escena, R.drawable.oc_escena_mini)),
        sky = null,
        skyStars = false,
        roots = null,
        stage = StageArt(R.drawable.oc_roca, 800f / 749f, 0.30f),
        branch = R.drawable.oc_rama,
        branchAspect = 544f / 1000f,
        perchX = 0.62f,
        perchY = 0.44f,
        frontLeft = R.drawable.oc_algas_izq,
        frontLeftAspect = 322f / 600f,
        frontRight = R.drawable.oc_algas_der,
        frontRightAspect = 317f / 600f,
        frames = listOf("conchas", "olas"),
        backgrounds = listOf("burbujas", "arena"),
        frameMap = mapOf(
            "ramitas" to "olas", "helechos" to "olas", "noche" to "olas",
            "hongos" to "conchas", "bellotas" to "conchas",
            "cactus" to "conchas", "dunas" to "olas",
        ),
        backgroundMap = mapOf(
            "hojas" to "burbujas", "noche" to "burbujas",
            "bosque" to "arena", "suelo" to "arena",
            "estrellas" to "burbujas", "dunas" to "arena",
        ),
    )

    val Desierto = KoraThemeSpec(
        key = "desierto",
        label = "Desierto",
        preview = R.drawable.de_escena_mini,
        night = Color(0xFF1A1030),
        panel = Color(0xD9241634),
        accent = Color(0xFFF2A65A),
        accentSoft = Color(0xFFFFD8A8),
        topBar = listOf(Color(0xE61A1030), Color(0xE63A2050), Color(0xC78A4A3A)),
        primaryButton = Color(0xFFD9822B),
        primaryShadow = Color(0xFF8A4F16),
        secondaryButton = Color(0xFF7A5BA8),
        secondaryShadow = Color(0xFF4A3570),
        bubbleTint = Color(0xFFFFE0B0),
        glow = Color(0xFFFFD166),
        scenes = listOf(SceneOption("Noche en el desierto", R.drawable.de_escena, R.drawable.de_escena_mini)),
        sky = null,
        skyStars = false,
        starsOverScene = true,
        roots = null,
        stage = StageArt(R.drawable.de_roca, 800f / 391f, 0.14f),
        branch = R.drawable.de_rama,
        branchAspect = 451f / 1000f,
        perchX = 0.68f,
        perchY = 0.52f,
        frontLeft = R.drawable.de_plantas_izq,
        frontLeftAspect = 333f / 600f,
        frontRight = R.drawable.de_plantas_der,
        frontRightAspect = 387f / 600f,
        frames = listOf("cactus", "dunas"),
        backgrounds = listOf("estrellas", "dunas"),
        frameMap = mapOf(
            "ramitas" to "cactus", "hongos" to "cactus", "helechos" to "cactus", "bellotas" to "cactus",
            "noche" to "dunas", "conchas" to "cactus", "olas" to "dunas",
        ),
        backgroundMap = mapOf(
            "hojas" to "estrellas", "noche" to "estrellas", "burbujas" to "estrellas",
            "bosque" to "dunas", "suelo" to "dunas", "arena" to "dunas",
        ),
    )

    val Amazonas = KoraThemeSpec(
        key = "amazonas",
        label = "Amazonas",
        preview = R.drawable.am_escena_mini,
        night = Color(0xFF0B1F14),
        panel = Color(0xD9102A1C),
        accent = Color(0xFF7BD15A),
        accentSoft = Color(0xFFC6F0A8),
        topBar = listOf(Color(0xE60B1F14), Color(0xE6163D24), Color(0xC72F6B2E)),
        primaryButton = Color(0xFF3E9B4F),
        primaryShadow = Color(0xFF1F5A2A),
        secondaryButton = Color(0xFFE0673A),
        secondaryShadow = Color(0xFF93391B),
        bubbleTint = Color(0xFFD6F5B8),
        glow = Color(0xFFFFE27A),
        scenes = listOf(SceneOption("Selva del Amazonas", R.drawable.am_escena, R.drawable.am_escena_mini)),
        sky = null,
        skyStars = false,
        roots = null,
        stage = StageArt(R.drawable.am_roca, 800f / 406f, 0.16f),
        branch = R.drawable.am_rama,
        branchAspect = 504f / 1000f,
        perchX = 0.55f,
        perchY = 0.42f,
        frontLeft = R.drawable.am_plantas_izq,
        frontLeftAspect = 315f / 600f,
        frontRight = R.drawable.am_plantas_der,
        frontRightAspect = 305f / 600f,
        frames = listOf("lianas", "tropical"),
        backgrounds = listOf("tropical", "selva"),
        frameMap = mapOf(
            "ramitas" to "lianas", "helechos" to "tropical", "hongos" to "tropical",
            "bellotas" to "lianas", "noche" to "lianas",
        ),
        backgroundMap = mapOf(
            "hojas" to "tropical", "bosque" to "selva", "suelo" to "selva", "noche" to "tropical",
        ),
    )

    val all = listOf(Bosque, Oceano, Desierto, Amazonas)

    /** Tema en uso; se lee desde Compose, así que al cambiarlo toda la app se redibuja. */
    var current by mutableStateOf(Bosque)

    fun byKey(key: String?): KoraThemeSpec = all.firstOrNull { it.key == key } ?: Bosque
}
