package io.github.dearonski.deadline.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import io.github.dearonski.deadline.R

val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
)

private fun inter(size: Int, lineHeight: Int, weight: FontWeight = FontWeight.Normal) = TextStyle(
    fontFamily = Inter,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
)

val DeadlineTypography = Typography(
    headlineLarge = inter(30, 36, FontWeight.SemiBold),
    headlineMedium = inter(26, 32, FontWeight.SemiBold),
    titleLarge = inter(22, 28, FontWeight.SemiBold),
    titleMedium = inter(18, 24),
    bodyLarge = inter(17, 24),
    bodyMedium = inter(15, 21),
    bodySmall = inter(13, 18),
    labelLarge = inter(16, 20, FontWeight.Medium),
    labelMedium = inter(14, 18),
    labelSmall = inter(12, 16, FontWeight.Medium),
)
