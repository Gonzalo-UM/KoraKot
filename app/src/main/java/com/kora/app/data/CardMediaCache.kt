package com.kora.app.data

import android.content.Context
import org.json.JSONObject
import java.io.File

/**
 * Guarda en el teléfono la imagen y el audio de cada tarjeta (los campos pesados),
 * junto con la fecha de modificación del documento. Así solo se descargan de nuevo
 * cuando la tarjeta cambió, y la lista de tarjetas viaja liviana.
 */
class CardMediaCache(context: Context) {

    private val dir = File(context.filesDir, "cards-media").apply { mkdirs() }

    data class Media(val image: String, val audioUrl: String)

    /** Lo guardado para [cardId], solo si corresponde a [updateTime]. */
    fun get(cardId: String, updateTime: String): Media? = runCatching {
        val file = File(dir, "$cardId.json")
        if (!file.exists()) return null
        val json = JSONObject(file.readText())
        if (json.optString("updateTime") != updateTime) return null
        Media(json.optString("image"), json.optString("audioUrl"))
    }.getOrNull()

    fun put(cardId: String, updateTime: String, media: Media) {
        runCatching {
            File(dir, "$cardId.json").writeText(
                JSONObject()
                    .put("updateTime", updateTime)
                    .put("image", media.image)
                    .put("audioUrl", media.audioUrl)
                    .toString(),
            )
        }
    }

    fun remove(cardId: String) {
        File(dir, "$cardId.json").delete()
    }
}
