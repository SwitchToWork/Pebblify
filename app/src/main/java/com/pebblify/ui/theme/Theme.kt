package com.pebblify.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.pebblify.R
import com.pebblify.data.settings.AppSettings
import com.pebblify.ui.components.LocalScriptFontFamilies
import com.pebblify.ui.components.ScriptFontFamilies
import com.pebblify.ui.pebble.PebblePalette
import com.pebblify.ui.pebble.Sage
import com.pebblify.ui.pebble.SageDark
import com.pebblify.ui.pebble.SagePitch
import com.pebblify.ui.pebble.ProvidePebblePal
import com.pebblify.ui.pebble.LocalWavyProgress
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.luminance as graphicsLuminance

// Apple Music's signature red. No longer the primary accent, but kept for the
// spots (Replay's rank badge) that want that specific red regardless of theme.
val AccentRed = Color(0xFFFA2D48)

/**
 * The app's colour scheme, in Pebble's roles.
 *
 * Pebble does not ask a screen for "white" or "black" — it asks for a *card*, a
 * *panel*, *ink*, *muted ink* and a *hairline*, and the palette decides what
 * those are. Material's names are close enough to carry that mapping without
 * rewriting every call site: surface is the card, surfaceVariant is the inset
 * panel, outline is the hairline, primary is the accent. So the scheme below is
 * the sage palette stated in Material's vocabulary, and every existing screen —
 * including the ones not yet rewritten by hand — comes out in Pebble's colours
 * the moment it is drawn.
 *
 * A page with a sleeve replaces all of this with the sleeve's own roles (see
 * `ProvidePebblePal` in the Pebble package); the sage values here are what the
 * app wears when there is no artwork to read, which is most of it.
 */
/**
 * The whole palette, mapped into Material's scheme.
 *
 * This app overrode only the accent roles and the surfaces, so everything else a Material
 * component asks for — tertiary, error, errorContainer, surfaceTint, inverseSurface, the
 * surface containers, the outlines — came from Material's defaults. A red that is
 * Material's red rather than Pebble's danger, a tertiary that is Material's purple rather
 * than Pebble's ok: small things individually, and together the reason controls read as
 * another app's on a Pebble page.
 *
 * Ported whole from the app this was modelled on.
 */
private fun com.pebblify.ui.pebble.PebblePal.toColorScheme(): ColorScheme {
    val base = if (dark) darkColorScheme() else lightColorScheme()
    val onColor: (Color) -> Color = { if (it.graphicsLuminance() > 0.55f) Color.Black else Color.White }
    val lerp: (Color, Color, Float) -> Color = { a, b, t ->
        androidx.compose.ui.graphics.lerp(a, b, t)
    }
    return base.copy(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = soft,
        onPrimaryContainer = accentDeep,
        inversePrimary = accentDeep,
        secondary = accent,
        onSecondary = onAccent,
        secondaryContainer = soft,
        onSecondaryContainer = accentDeep,
        tertiary = accentDeep,
        onTertiary = onColor(accentDeep),
        tertiaryContainer = soft,
        onTertiaryContainer = accentDeep,
        background = bg,
        onBackground = ink,
        surface = card,
        onSurface = ink,
        surfaceVariant = panel,
        onSurfaceVariant = muted,
        surfaceTint = accent,
        inverseSurface = ink,
        inverseOnSurface = bg,
        error = danger,
        onError = onColor(danger),
        errorContainer = lerp(danger, card, if (dark) 0.76f else 0.86f),
        onErrorContainer = if (dark) lerp(danger, Color.White, 0.45f) else lerp(danger, Color.Black, 0.35f),
        outline = hair,
        outlineVariant = hair,
        scrim = Color.Black,
        surfaceBright = panel,
        surfaceDim = bg,
        surfaceContainerLowest = bg,
        surfaceContainerLow = card,
        surfaceContainer = card,
        surfaceContainerHigh = panel,
        surfaceContainerHighest = panel,
    )
}

private val DarkColors = darkColorScheme(
    primary = SageDark.accent,
    onPrimary = Color(0xFF151515),
    primaryContainer = SageDark.soft,
    onPrimaryContainer = SageDark.accentDeep,
    secondary = SageDark.accent,
    onSecondary = Color(0xFF151515),
    background = SageDark.bg,
    onBackground = SageDark.ink,
    surface = SageDark.card,
    onSurface = SageDark.ink,
    surfaceVariant = SageDark.panel,
    onSurfaceVariant = SageDark.muted,
    surfaceContainerLowest = SageDark.bg,
    surfaceContainerLow = SageDark.card,
    surfaceContainer = SageDark.card,
    surfaceContainerHigh = SageDark.card,
    surfaceContainerHighest = SageDark.panel,
    outline = SageDark.hair,
    outlineVariant = SageDark.hair,
    error = SageDark.danger,
    onError = Color.White,
)

private val PitchColors = darkColorScheme(
    primary = SagePitch.accent,
    onPrimary = Color(0xFF151515),
    primaryContainer = SagePitch.soft,
    onPrimaryContainer = SagePitch.accentDeep,
    background = Color.Black,
    onBackground = SagePitch.ink,
    surface = SagePitch.card,
    onSurface = SagePitch.ink,
    surfaceVariant = SagePitch.panel,
    onSurfaceVariant = SagePitch.muted,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = SagePitch.card,
    surfaceContainer = SagePitch.card,
    surfaceContainerHigh = SagePitch.card,
    surfaceContainerHighest = SagePitch.panel,
    outline = SagePitch.hair,
    outlineVariant = SagePitch.hair,
    error = SagePitch.danger,
    onError = Color.White,
)

private val LightColors = lightColorScheme(
    primary = Sage.accent,
    onPrimary = Color.White,
    primaryContainer = Sage.soft,
    onPrimaryContainer = Sage.accentDeep,
    secondary = Sage.accent,
    onSecondary = Color.White,
    background = Sage.bg,
    onBackground = Sage.ink,
    surface = Sage.card,
    onSurface = Sage.ink,
    surfaceVariant = Sage.panel,
    onSurfaceVariant = Sage.muted,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Sage.card,
    surfaceContainer = Sage.card,
    surfaceContainerHigh = Sage.card,
    surfaceContainerHighest = Sage.panel,
    outline = Sage.hair,
    outlineVariant = Sage.hair,
    error = Sage.danger,
    onError = Color.White,
)

/**
 * SF Pro Display, the face Apple Music itself is set in. Only the weights the
 * type scale actually asks for are bundled; Compose synthesises nothing, so a
 * missing weight would silently fall back to the nearest one shipped.
 */
val SFProDisplay = FontFamily(
    Font(R.font.sf_pro_display_regular, FontWeight.W400),
    Font(R.font.sf_pro_display_medium, FontWeight.W500),
    Font(R.font.sf_pro_display_semibold, FontWeight.W600),
    Font(R.font.sf_pro_display_bold, FontWeight.W700),
    Font(R.font.sf_pro_display_heavy, FontWeight.W800),
)

/**
 * Pebble's type scale, stated in Material's names.
 *
 * The mapping matters more than the numbers. Pebble's headings are *heavy and
 * tight* — negative tracking, no thin weights — and its body is 15/14 rather
 * than 16, which is what lets a card hold a name and a line of explanation
 * without either of them looking like a paragraph. Numbers get the largest
 * sizes in the scale, because on a page about a number the number is the page.
 *
 * Sizes are declared once, here, and every screen that says
 * `MaterialTheme.typography.titleMedium` gets Pebble's titleMedium. That is the
 * point of doing it in the theme rather than in each screen: two pages written
 * a month apart cannot drift, because neither of them chose a size.
 */
/**
 * Pebble's corner scale, mapped onto Material's five sizes.
 *
 * Without this every Material component — buttons, dialogs, cards, chips, text
 * fields — falls back to Material's own radii, which is why they read as another
 * app's controls sitting on a Pebble page. The two apps this was modelled on both
 * apply it; this one never did.
 */
@Composable
private fun pebbleShapes(): androidx.compose.material3.Shapes = remember {
    androidx.compose.material3.Shapes(
        extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(10.dp),
        small = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
        medium = androidx.compose.foundation.shape.RoundedCornerShape(18.dp),
        large = androidx.compose.foundation.shape.RoundedCornerShape(22.dp),
        extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(28.dp),
    )
}

/** Applies [family] to every style in the scale, so nothing is left on Roboto. */
private fun Typography.withFamily(family: FontFamily) = copy(
    displayLarge = displayLarge.copy(fontFamily = family),
    displayMedium = displayMedium.copy(fontFamily = family),
    displaySmall = displaySmall.copy(fontFamily = family),
    headlineLarge = headlineLarge.copy(fontFamily = family),
    headlineMedium = headlineMedium.copy(fontFamily = family),
    headlineSmall = headlineSmall.copy(fontFamily = family),
    titleLarge = titleLarge.copy(fontFamily = family),
    titleMedium = titleMedium.copy(fontFamily = family),
    titleSmall = titleSmall.copy(fontFamily = family),
    bodyLarge = bodyLarge.copy(fontFamily = family),
    bodyMedium = bodyMedium.copy(fontFamily = family),
    bodySmall = bodySmall.copy(fontFamily = family),
    labelLarge = labelLarge.copy(fontFamily = family),
    labelMedium = labelMedium.copy(fontFamily = family),
    labelSmall = labelSmall.copy(fontFamily = family),
)

private val BitChordTypography = Typography(
    // PebbleTube's scale, ported whole.
    //
    // This app's headings were smaller — displayLarge 34 against 40, headlineMedium 20
    // against 24 — so every page title sat a step down from the same title in the app this
    // was modelled on. The weights and tracking came across with the sizes, because they
    // are what makes two screens built months apart look like one app.
    displayLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 40.sp, letterSpacing = (-1.2).sp, lineHeight = 44.sp),
    displayMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 32.sp, letterSpacing = (-0.7).sp, lineHeight = 36.sp),
    displaySmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 28.sp, letterSpacing = (-0.6).sp, lineHeight = 32.sp),
    headlineLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 28.sp, letterSpacing = (-0.6).sp, lineHeight = 32.sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 24.sp, letterSpacing = (-0.4).sp, lineHeight = 28.sp),
    headlineSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 20.sp, letterSpacing = (-0.2).sp, lineHeight = 25.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 20.sp, letterSpacing = (-0.2).sp, lineHeight = 25.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, letterSpacing = (-0.1).sp, lineHeight = 20.sp),
    titleSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 15.sp, letterSpacing = 0.1.sp, lineHeight = 19.sp),
    bodyLarge = TextStyle(fontWeight = FontWeight.Normal, fontSize = 16.sp, letterSpacing = 0.sp, lineHeight = 21.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.Normal, fontSize = 14.sp, letterSpacing = 0.sp, lineHeight = 19.sp),
    bodySmall = TextStyle(fontWeight = FontWeight.Normal, fontSize = 13.sp, letterSpacing = 0.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 14.sp, letterSpacing = 0.sp, lineHeight = 18.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 13.sp, letterSpacing = 0.2.sp, lineHeight = 17.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 11.sp, letterSpacing = 0.1.sp, lineHeight = 14.sp),
)

/**
 * The app's own theme.
 *
 * The face is the listener's to choose: the default is the one Apple Music
 * sets its text in, and the others — the platform's, a serif, the Classipod
 * face, one of their own — are all here. The faces for Arabic and Urdu are
 * provided alongside, so a song in those scripts is set in a face that can
 * actually set it.
 */
@Composable
fun BitChordTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    /** True for [com.pebblify.data.settings.ThemeMode.PITCH_BLACK]. */
    pitchBlack: Boolean = false,
    /** The accent the whole app is tinted with — see [AccentPreset]. */
    accent: Color? = null,
    content: @Composable () -> Unit,
) {
    val fontChoice by AppSettings.appFont.collectAsStateWithLifecycle()
    val customPath by AppSettings.customFontPath.collectAsStateWithLifecycle()
    val scriptFonts by AppSettings.scriptFonts.collectAsStateWithLifecycle()
    val family = remember(fontChoice, customPath) {
        AppFonts.family(fontChoice, customPath)
    }
    val scriptFamilies = remember(scriptFonts) {
        if (scriptFonts) {
            ScriptFontFamilies(arabic = AppFonts.Arabic, urdu = AppFonts.Urdu)
        } else {
            ScriptFontFamilies()
        }
    }
    // Built once per change, not per recomposition.
    //
    // tinted() lerps half a dozen colours and sage() builds a whole palette;
    // both were being rebuilt on every recomposition of the theme, which is
    // every frame something above it changes. That is a jank source with no
    // visible symptom except the frame budget.
    val fullTint by AppSettings.fullAdaptiveColor.collectAsStateWithLifecycle()
    val pebblePal = remember(darkTheme, pitchBlack, accent, fullTint) {
        // Pitch black goes through the same path as everything else.
        //
        // I special-cased it twice — first letting the accent through, then blocking
        // it — and both were wrong. In the builds where it worked, pitch black simply
        // took the tinted palette like any other mode, with the black ground as its
        // base. Restored to that.
        if (accent == null) {
            PebblePalette.sage(darkTheme || pitchBlack, pitchBlack)
        } else {
            // Full: the room follows the accent as hard as the controls do.
            // That only makes sense when the accent is the playing cover's
            // colour, which is the switch that turns the live colour on.
            PebblePalette.tinted(
                darkTheme || pitchBlack,
                pitchBlack,
                accent,
                full = fullTint,
            )
        }
    }
    val scheme = remember(darkTheme, pitchBlack, accent) {
        // The palette's own scheme, not Material's with a few roles painted over.
        //
        // This is what makes every control on a page the page's colour: the tertiary, the
        // error, the containers, the outlines and the tint all come from Pebble instead of
        // from Material's defaults.
        val base = pebblePal.toColorScheme()
        if (accent == null) {
            base
        } else {
            base.copy(
                primary = accent,
                onPrimary = pebblePal.onAccent,
                primaryContainer = pebblePal.soft,
                onPrimaryContainer = pebblePal.accentDeep,
                secondary = accent,
                onSecondary = pebblePal.onAccent,
                tertiary = accent,
                // The surfaces too.
                //
                // Only the accent roles were being set, so every Material component
                // that draws a panel read surfaceVariant — the base scheme's own
                // colour, which is the olive in this app's dark base. That is the green
                // banner behind the Sign in button: the button was red and the card
                // holding it was sage, from two different palettes on one row.
                background = pebblePal.bg,
                onBackground = pebblePal.ink,
                surface = pebblePal.card,
                onSurface = pebblePal.ink,
                surfaceVariant = pebblePal.panel,
                onSurfaceVariant = pebblePal.muted,
                surfaceContainer = pebblePal.panel,
                surfaceContainerHigh = pebblePal.panel,
                surfaceContainerLow = pebblePal.card,
                outline = pebblePal.hair,
                outlineVariant = pebblePal.hair,
            )
        }
    }
    val wavyProgress by AppSettings.wavyProgress.collectAsStateWithLifecycle()
    CompositionLocalProvider(
        LocalScriptFontFamilies provides scriptFamilies,
        LocalWavyProgress provides wavyProgress,
    ) {
        MaterialTheme(
            // The accent has to reach the Material scheme as well as Pebble's
            // roles. Every switch, slider, button and selected pill reads
            // colorScheme.primary — tinting only the Pebble palette left them
            // sage while the page said otherwise, which is why choosing an
            // accent appeared to do nothing.
            colorScheme = scheme,
            typography = BitChordTypography.withFamily(family),
            // The corner scale, so a Material button is a Pebble pill rather than
            // Material's own radius.
            shapes = pebbleShapes(),
        ) {
            // Pebble's roles, on top of the Material scheme. Every surface that is
            // not about a song — Settings, an empty library, a first run — wears
            // the sage palette; a page with a sleeve replaces it with the
            // sleeve's own (see ProvidePebblePal in the screens).
            ProvidePebblePal(pebblePal, content)
        }
    }
}

/**
 * Draws the status and navigation bar glyphs dark or light.
 *
 * `enableEdgeToEdge()` decides this from the *system* dark-mode setting, which
 * is the wrong input the moment the in-app theme disagrees with it: Light theme
 * on a phone in dark mode left white icons on a white bar, invisible. The bars
 * have to follow the content the app is actually painting. The player supplies
 * its own stable light-icon value and paints contrast behind it; every other
 * surface follows the theme. Hence a parameter rather than reading it here.
 */
@Composable
fun SystemBarIcons(dark: Boolean) {
    val view = LocalView.current
    if (view.isInEditMode) return
    val window = findWindow(view) ?: return
    SideEffect {
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = dark
            isAppearanceLightNavigationBars = dark
        }
    }
}

