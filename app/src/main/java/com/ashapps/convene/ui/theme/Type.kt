package com.ashapps.convene.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.ashapps.convene.R

/**
 * Brand face — heavy display for Convene lockups and big titles.
 * Plain face — Google Sans variable for readable UI/body.
 */
private val ConveneBrand = FontFamily(
    Font(R.font.archivo_black, weight = FontWeight.Normal),
    Font(R.font.archivo_black, weight = FontWeight.Medium),
    Font(R.font.archivo_black, weight = FontWeight.SemiBold),
    Font(R.font.archivo_black, weight = FontWeight.Bold),
    Font(R.font.archivo_black, weight = FontWeight.ExtraBold),
    Font(R.font.archivo_black, weight = FontWeight.Black),
)

private fun googleSans(weight: Int) = Font(
    resId = R.font.google_sans,
    weight = FontWeight(weight),
    variationSettings = FontVariation.Settings(
        FontVariation.weight(weight),
    ),
)

private val ConvenePlain = FontFamily(
    googleSans(400),
    googleSans(500),
    googleSans(600),
    googleSans(700),
)

private fun TextStyle.brand() = copy(fontFamily = ConveneBrand)

private val MaterialDefaults = Typography()

val ConveneTypography = Typography(
    fontFamily = ConvenePlain,
    displayLarge = MaterialDefaults.displayLarge.brand(),
    displayMedium = MaterialDefaults.displayMedium.brand(),
    displaySmall = MaterialDefaults.displaySmall.brand(),
    headlineLarge = MaterialDefaults.headlineLarge.brand(),
    headlineMedium = MaterialDefaults.headlineMedium.brand(),
    headlineSmall = MaterialDefaults.headlineSmall.brand(),
    displayLargeEmphasized = MaterialDefaults.displayLargeEmphasized.brand(),
    displayMediumEmphasized = MaterialDefaults.displayMediumEmphasized.brand(),
    displaySmallEmphasized = MaterialDefaults.displaySmallEmphasized.brand(),
    headlineLargeEmphasized = MaterialDefaults.headlineLargeEmphasized.brand(),
    headlineMediumEmphasized = MaterialDefaults.headlineMediumEmphasized.brand(),
    headlineSmallEmphasized = MaterialDefaults.headlineSmallEmphasized.brand(),
)
