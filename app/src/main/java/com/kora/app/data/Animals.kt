package com.kora.app.data

import androidx.annotation.DrawableRes
import com.kora.app.R

/**
 * Ilustraciones de animales exportadas del Figma "Animales – estilo ilustración nocturna".
 * Son stickers PNG con fondo transparente, recortados al contorno (res/drawable-nodpi/animal_*.png).
 */
data class KoraAnimal(
    val id: String,
    val name: String,
    val group: String,
    @DrawableRes val drawable: Int,
)

object KoraAnimals {
    val all: List<KoraAnimal> = listOf(
        KoraAnimal("morpho_azul", "Morpho azul", "Mariposas", R.drawable.animal_morpho_azul),
        KoraAnimal("monarca", "Monarca", "Mariposas", R.drawable.animal_monarca),
        KoraAnimal("polilla_azul", "Polilla azul", "Mariposas", R.drawable.animal_polilla_azul),
        KoraAnimal("buho", "Búho", "Búhos", R.drawable.animal_buho),
        KoraAnimal("buho_real", "Búho real", "Búhos", R.drawable.animal_buho_real),
        KoraAnimal("buho_nival", "Búho nival", "Búhos", R.drawable.animal_buho_nival),
        KoraAnimal("buho_cornudo", "Búho cornudo americano", "Búhos", R.drawable.animal_buho_cornudo),
        KoraAnimal("buho_blakiston", "Búho pescador de Blakiston", "Búhos", R.drawable.animal_buho_blakiston),
        KoraAnimal("lechuza_comun", "Lechuza común", "Búhos", R.drawable.animal_lechuza_comun),
        KoraAnimal("carabo_comun", "Cárabo común", "Búhos", R.drawable.animal_carabo_comun),
        KoraAnimal("buho_tucuquere", "Búho tucúquere", "Búhos", R.drawable.animal_buho_tucuquere),
        KoraAnimal("buho_bebe", "Búho bebé", "Búhos", R.drawable.animal_buho_bebe),
        KoraAnimal("pudu", "Pudú", "Mamíferos", R.drawable.animal_pudu),
        KoraAnimal("gatita_de_pie", "Gatita de pie", "Mamíferos", R.drawable.animal_gatita_de_pie),
        KoraAnimal("gatita_durmiendo", "Gatita durmiendo", "Mamíferos", R.drawable.animal_gatita_durmiendo),
    )

    fun byId(id: String): KoraAnimal? = all.firstOrNull { it.id == id }
}
