@file:OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)

package com.kora.app.ui.theme

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.kora.app.R

// Baloo 2 y Nunito (mismas fuentes que la app web). Son TTFs variables:
// se registran con pesos concretos para que los títulos salgan bien gruesos.
val FredokaOne = FontFamily(
    Font(R.font.baloo2, weight = FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
    Font(R.font.baloo2, weight = FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
    Font(R.font.baloo2, weight = FontWeight.ExtraBold, variationSettings = FontVariation.Settings(FontVariation.weight(800))),
)

// Los pesos van corridos en 1 respecto de Baloo a propósito: Android ignora el peso de una fuente si es
// idéntico al último que aplicó a otra, y la letra "Sencilla" salía finita en los títulos.
val Nunito = FontFamily(
    Font(R.font.nunito, weight = FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(401))),
    Font(R.font.nunito, weight = FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(601))),
    Font(R.font.nunito, weight = FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(701))),
)
