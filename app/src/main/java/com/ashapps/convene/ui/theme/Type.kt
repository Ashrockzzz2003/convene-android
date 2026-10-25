package com.ashapps.convene.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.ashapps.convene.R

/**
 * Brand face — Archivo Black for lockups and page titles.
 * Plain face — Google Sans variable for readable UI/body so OEM fonts never leak.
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

val ConveneFontFamily = FontFamily(
    googleSans(400),
    googleSans(500),
    googleSans(600),
    googleSans(700),
)

private fun TextStyle.brand() = copy(fontFamily = ConveneBrand)

private fun TextStyle.googleSans() = copy(fontFamily = ConveneFontFamily)

private val MaterialDefaults = Typography()

val ConveneTypography = Typography(
    fontFamily = ConveneFontFamily,
    displayLarge = MaterialDefaults.displayLarge.brand(),
    displayMedium = MaterialDefaults.displayMedium.brand(),
    displaySmall = MaterialDefaults.displaySmall.brand(),
    headlineLarge = MaterialDefaults.headlineLarge.brand(),
    headlineMedium = MaterialDefaults.headlineMedium.brand(),
    headlineSmall = MaterialDefaults.headlineSmall.brand(),
    titleLarge = MaterialDefaults.titleLarge.googleSans(),
    titleMedium = MaterialDefaults.titleMedium.googleSans(),
    titleSmall = MaterialDefaults.titleSmall.googleSans(),
    bodyLarge = MaterialDefaults.bodyLarge.googleSans(),
    bodyMedium = MaterialDefaults.bodyMedium.googleSans(),
    bodySmall = MaterialDefaults.bodySmall.googleSans(),
    labelLarge = MaterialDefaults.labelLarge.googleSans(),
    labelMedium = MaterialDefaults.labelMedium.googleSans(),
    labelSmall = MaterialDefaults.labelSmall.googleSans(),
    displayLargeEmphasized = MaterialDefaults.displayLargeEmphasized.brand(),
    displayMediumEmphasized = MaterialDefaults.displayMediumEmphasized.brand(),
    displaySmallEmphasized = MaterialDefaults.displaySmallEmphasized.brand(),
    headlineLargeEmphasized = MaterialDefaults.headlineLargeEmphasized.brand(),
    headlineMediumEmphasized = MaterialDefaults.headlineMediumEmphasized.brand(),
    headlineSmallEmphasized = MaterialDefaults.headlineSmallEmphasized.brand(),
    titleLargeEmphasized = MaterialDefaults.titleLargeEmphasized.googleSans(),
    titleMediumEmphasized = MaterialDefaults.titleMediumEmphasized.googleSans(),
    titleSmallEmphasized = MaterialDefaults.titleSmallEmphasized.googleSans(),
    bodyLargeEmphasized = MaterialDefaults.bodyLargeEmphasized.googleSans(),
    bodyMediumEmphasized = MaterialDefaults.bodyMediumEmphasized.googleSans(),
    bodySmallEmphasized = MaterialDefaults.bodySmallEmphasized.googleSans(),
    labelLargeEmphasized = MaterialDefaults.labelLargeEmphasized.googleSans(),
    labelMediumEmphasized = MaterialDefaults.labelMediumEmphasized.googleSans(),
    labelSmallEmphasized = MaterialDefaults.labelSmallEmphasized.googleSans(),
)
