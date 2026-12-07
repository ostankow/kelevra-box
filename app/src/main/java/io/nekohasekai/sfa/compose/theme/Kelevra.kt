@file:OptIn(ExperimentalTextApi::class)

package io.nekohasekai.sfa.compose.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import io.nekohasekai.sfa.R

/** Палитра Румб ВПН для Android. XML-ресурсы темы используют те же значения. */
typealias KColors = dev.hryn.kelevra.KColors

val KDark = dev.hryn.kelevra.KDark.copy(
    Bg = Color(0xFF081018),
    Surface = Color(0xFF121F29),
    Sunken = Color(0xFF0B1620),
    Border = Color(0xFF2D4251),
    Text = Color(0xFFF3F8FC),
    Dim = Color(0xFFA8BAC4),
    Dim2 = Color(0xFF8096A3),
    Accent = Color(0xFF63FAC9),
    AccentInk = Color(0xFF092B25),
    Ok = Color(0xFF63FAC9),
)

val KLight = dev.hryn.kelevra.KLight.copy(
    Bg = Color(0xFFF2F9FB),
    Surface = Color(0xFFFFFFFF),
    Sunken = Color(0xFFE6F3F4),
    Border = Color(0xFFC6DDE0),
    Text = Color(0xFF142A35),
    Dim = Color(0xFF405E6A),
    Dim2 = Color(0xFF536E78),
    Accent = Color(0xFF086B5B),
    AccentInk = Color(0xFFFFFFFF),
    Ok = Color(0xFF136D5E),
)

val LocalKColors = dev.hryn.kelevra.LocalKColors

/** Скругления и отступы: одни и те же числа на телефоне и на десктопе. */
val KDim = dev.hryn.kelevra.KDim

/** Цвета текущей темы. Пишется как раньше: `K.Bg`, `K.Accent`. */
val K: KColors
    @Composable
    @ReadOnlyComposable
    get() = LocalKColors.current

// Шрифты статичные: свой файл на каждый вес. Раньше был один переменный файл и вес
// задавался осью wght, но у переменного Montserrat вес по умолчанию 100 (Thin), и
// прошивка, которая ось не применяет (HyperOS у пользователя, 11.10.2026), рисовала весь
// текст волосяным — светлая тема «сливалась». Файлы нарезаны из того же переменного
// fontTools-инстансером, глифы те же.
val Montserrat = FontFamily(
    Font(R.font.montserrat_300, FontWeight.Light),
    Font(R.font.montserrat_400, FontWeight.Normal),
    Font(R.font.montserrat_500, FontWeight.Medium),
    Font(R.font.montserrat_600, FontWeight.SemiBold),
    Font(R.font.montserrat_700, FontWeight.Bold),
)

val RobotoMono = FontFamily(Font(R.font.roboto_mono_500, FontWeight.Medium))

val KelevraTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = Montserrat, fontWeight = FontWeight.Bold,
        fontSize = 46.sp, letterSpacing = (-1.2).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = Montserrat, fontWeight = FontWeight.SemiBold,
        fontSize = 21.sp, letterSpacing = (-0.4).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = Montserrat, fontWeight = FontWeight.SemiBold, fontSize = 16.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = Montserrat, fontWeight = FontWeight.Normal, fontSize = 15.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = Montserrat, fontWeight = FontWeight.Normal, fontSize = 14.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = RobotoMono, fontWeight = FontWeight.Medium,
        fontSize = 13.sp, letterSpacing = 1.6.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = RobotoMono, fontWeight = FontWeight.Medium,
        fontSize = 11.sp, letterSpacing = 1.4.sp,
    ),
)
