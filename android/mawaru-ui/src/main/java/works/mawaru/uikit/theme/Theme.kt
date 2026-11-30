package works.mawaru.uikit.theme

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.spring
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import works.mawaru.ui.R
import androidx.compose.ui.unit.sp
import works.mawaru.uikit.theme.MawaruTokens.Spring as S

/*
 * 値は MawaruTokens（tokens/tokens.json から生成）だけを使う。
 * Material 3 の色の役割への割り当て：
 *   background = frame（地）／ surface = panel（中身）／ surfaceContainerLow = raised（シート等）／ surfaceBright = card（一覧のカード）
 *   surfaceContainerHighest = fill（入力欄・押下）／ tertiary = accent ／ error = danger
 */

/** まわる独自の色の役割（Material の役割名だと読みにくいものをここで名前付けする） */
data class MawaruColors(
    val frame: Color,
    val panel: Color,
    val card: Color,
    val raised: Color,
    val fill: Color,
    val track: Color,
    val thumb: Color,
    /** 入力欄・検索欄の塗り（どの面の上でも見分けられる灰色） */
    val field: Color,
    val ink: Color,
    val inkSub: Color,
    val inkFaint: Color,
    val grabber: Color,
    val accent: Color,
    val danger: Color,
    val inverse: Color,
    val onInverse: Color,
    val inverseAccent: Color,
    val scrim: Color,
)

val LocalMawaruColors = staticCompositionLocalOf<MawaruColors> { error("MawaruTheme の外で使われています") }

/**
 * 文字の太さの使い分けを、キットを使うアプリが決める口（[MawaruTheme] の weights）。null ならキットの標準のまま。
 * - action：押せる文字（ボタン・チップ・タブ・メニューの項目・押せる行の見出し・ダイアログの操作）
 * - heading：見出し（大きいタイトル・上部バーやシートのタイトル）
 * - label：読むだけの小さな見出し（一覧のまとまりの見出しなど）
 * weights を渡すと、MaterialTheme の見出しの段（display・headline・titleLarge/Medium）は heading、
 * ラベルの段（titleSmall・label*）は action の太さになる。本文の段（body*）はそのまま
 * 例：Nook は「押せる・強調＝太字 700、読むだけ＝レギュラー 400」なので MawaruWeights(700, 700, 400)。
 */
data class MawaruWeights(val action: FontWeight, val heading: FontWeight, val label: FontWeight)

val LocalMawaruWeights = staticCompositionLocalOf<MawaruWeights?> { null }

/** 押せる文字に付ける。アプリが weights を渡していれば action の太さにする */
val androidx.compose.ui.text.TextStyle.action: androidx.compose.ui.text.TextStyle
    @Composable get() = LocalMawaruWeights.current?.let { copy(fontWeight = it.action) } ?: this

/** 読むだけの小さな見出しに付ける。アプリが weights を渡していれば label の太さにする */
val androidx.compose.ui.text.TextStyle.readLabel: androidx.compose.ui.text.TextStyle
    @Composable get() = LocalMawaruWeights.current?.let { copy(fontWeight = it.label) } ?: this

/** 画面側からは Mw.colors.frame のように使う */
object Mw {
    val colors: MawaruColors
        @Composable get() = LocalMawaruColors.current

    /** 上部バーの小さいタイトル（縮んだページの見出し・シートの見出し・入力画面で共通）。書体は今の書体（Allo かシステム）に合わせる */
    val barTitle: androidx.compose.ui.text.TextStyle
        @Composable get() = androidx.compose.material3.MaterialTheme.typography.titleLarge.copy(
            fontSize = MawaruTokens.Type.barTitleSize,
            lineHeight = MawaruTokens.Type.barTitleLine,
            fontWeight = LocalMawaruWeights.current?.heading ?: androidx.compose.ui.text.font.FontWeight(MawaruTokens.Type.barTitleWeight),
        )
}

private fun mawaruColors(dark: Boolean): MawaruColors {
    val p = if (dark) MawaruTokens.Dark else null
    return if (p != null) MawaruColors(
        frame = p.frame, panel = p.panel, card = p.card, raised = p.raised, fill = p.fill, track = p.track, thumb = p.thumb, field = p.field,
        ink = p.ink, inkSub = p.inkSub, inkFaint = p.inkFaint, grabber = p.grabber,
        accent = p.accent, danger = p.danger, inverse = p.inverse, onInverse = p.onInverse, inverseAccent = p.inverseAccent,
        scrim = MawaruTokens.scrim.copy(alpha = MawaruTokens.scrimOpacityDark),
    ) else MawaruTokens.Light.let { l ->
        MawaruColors(
            frame = l.frame, panel = l.panel, card = l.card, raised = l.raised, fill = l.fill, track = l.track, thumb = l.thumb, field = l.field,
            ink = l.ink, inkSub = l.inkSub, inkFaint = l.inkFaint, grabber = l.grabber,
            accent = l.accent, danger = l.danger, inverse = l.inverse, onInverse = l.onInverse, inverseAccent = l.inverseAccent,
            scrim = MawaruTokens.scrim.copy(alpha = MawaruTokens.scrimOpacityLight),
        )
    }
}

private fun materialScheme(c: MawaruColors, dark: Boolean) =
    (if (dark) darkColorScheme() else lightColorScheme()).copy(
        primary = c.ink, onPrimary = c.panel,
        primaryContainer = c.fill, onPrimaryContainer = c.ink,
        secondary = c.inkSub, onSecondary = c.panel,
        secondaryContainer = c.fill, onSecondaryContainer = c.ink,
        tertiary = c.accent, onTertiary = c.panel,
        error = c.danger, onError = c.panel,
        background = c.frame, onBackground = c.ink,
        surface = c.panel, onSurface = c.ink,
        surfaceVariant = c.fill, onSurfaceVariant = c.inkSub,
        surfaceTint = c.panel,
        surfaceBright = c.card, surfaceDim = c.frame,
        surfaceContainerLowest = c.panel,
        surfaceContainerLow = c.raised,
        surfaceContainer = c.raised,
        surfaceContainerHigh = c.raised,
        surfaceContainerHighest = c.fill,
        inverseSurface = c.inverse, inverseOnSurface = c.onInverse,
        inversePrimary = c.inverseAccent,
        outline = c.inkFaint, outlineVariant = c.fill,
        scrim = MawaruTokens.scrim,
    )

/*
 * 試し：Allo（https://allo.joshpuckett.me 、SIL OFL 1.1）。
 * 英数字だけを持つフォントなので、日本語は OS の標準フォント（Noto Sans CJK）に自動で切り替わる。
 * 太さを変えられる「可変フォント」1つから、使う太さだけを取り出して並べる。丸み（ROND）は 50 で固定版。
 */
@OptIn(ExperimentalTextApi::class)
private fun alloFont(weight: Int) = Font(
    R.font.allo_variable,
    weight = FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

private val AlloFamily = FontFamily(listOf(400, 500, 600, 700).map(::alloFont))

/*
 * 日本語のとき：まわるサンズ（まる。Mawaru Maru Sans、mawaruworks/mawaru-sans、SIL OFL 1.1）。
 * 和文は源柔ゴシック、英数字は Allo（丸み 100）に差し替え済み。まるは太さごとに別のファイルなので、
 * 使う Regular（400）・Medium（500）・Bold（700）だけを、JIS 第1・第2水準の漢字＋かな・記号・欧文に絞って同梱している。
 * 600 を頼んだ文字は、いちばん近い Bold で描かれる（Compose の太さの選び方）。
 */
private val MawaruSansFamily = FontFamily(
    Font(R.font.mawaru_maru_sans_regular, FontWeight.Normal),
    Font(R.font.mawaru_maru_sans_medium, FontWeight.Medium),
    Font(R.font.mawaru_maru_sans_bold, FontWeight.Bold),
)

/**
 * キットのフォントを、Typography を通さずに使うアプリのための入り口（自前の TextStyle を組む画面など）。
 * sans：まわるサンズ（和文は源柔ゴシック、英数字は Allo の丸み 100）。features はかなと約物の詰め
 */
object MawaruFonts {
    val sans: FontFamily get() = MawaruSansFamily
    val allo: FontFamily get() = AlloFamily
    const val sansFeatures = "palt"

    /**
     * 行の高さの配り方。キットの文字はすべてこれ。増えた分は上下に半分ずつ（Center）、
     * 1行目の上と最後の行の下の分は切る（Trim.Both）ので、1行の文字の箱の高さは今までどおり。
     * 自前の TextStyle を組むときも lineHeight を付けるなら必ずこれを一緒に渡す。
     * 付けないと Compose の既定（Proportional）になり、行を高くした分がフォントの上下の比率
     * （まわるサンズは 上 77%：下 23%）で配られて、字が行の真ん中より 1〜2px 下に寄る。
     */
    val lineHeightStyle: LineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both)

    /** まわるサンズで文字の決まりを1つ作る（palt と行の高さの配り方込み）。Typography を通さない画面用 */
    fun sansStyle(size: androidx.compose.ui.unit.TextUnit, line: androidx.compose.ui.unit.TextUnit, weight: FontWeight = FontWeight.Normal): TextStyle =
        TextStyle(fontSize = size, lineHeight = line, fontWeight = weight, letterSpacing = 0.sp, fontFamily = sans, fontFeatureSettings = sansFeatures, lineHeightStyle = lineHeightStyle)
}

// 増えた行の高さは上下に半分ずつ（MawaruFonts.lineHeightStyle）。字が行の真ん中に来る
private fun baseStyle(size: androidx.compose.ui.unit.TextUnit, line: androidx.compose.ui.unit.TextUnit, weight: Int, family: FontFamily, features: String?) =
    TextStyle(fontSize = size, lineHeight = line, fontWeight = FontWeight(weight), letterSpacing = 0.sp, fontFamily = family, fontFeatureSettings = features, lineHeightStyle = MawaruFonts.lineHeightStyle)

// まわるサンズはかなと約物の詰め（palt）を効かせて使う前提で字間を決めてある
private fun mawaruTypography(family: FontFamily, features: String? = null) = with(MawaruTokens.Type) {
    fun style(size: androidx.compose.ui.unit.TextUnit, line: androidx.compose.ui.unit.TextUnit, weight: Int, family: FontFamily) =
        baseStyle(size, line, weight, family, if (family == FontFamily.Serif) null else features)
    Typography(
        displaySmall = style(displaySize, displayLine, displayWeight, FontFamily.Serif),
        headlineSmall = style(titleSize, titleLine, titleWeight, family),
        titleLarge = style(titleSize, titleLine, titleWeight, family),
        // 小見出し（セクション・シートの見出し）も太字。画面の見出しと同じ太さ
        titleMedium = style(bodySize, bodyLine, titleWeight, family),
        titleSmall = style(labelSize, labelLine, labelWeight, family),
        bodyLarge = style(bodySize, bodyLine, bodyWeight, family),
        bodyMedium = style(labelSize, labelLine, 400, family),
        bodySmall = style(captionSize, captionLine, captionWeight, family),
        labelLarge = style(labelSize, labelLine, labelWeight, family),
        labelMedium = style(captionSize, captionLine, labelWeight, family),
        labelSmall = style(captionSize, captionLine, captionWeight, family),
    )
}

private val DefaultTypography = mawaruTypography(FontFamily.Default)
private val AlloTypography = mawaruTypography(AlloFamily)
private val MawaruSansTypography = mawaruTypography(MawaruSansFamily, features = "palt")

private val MawaruShapes = with(MawaruTokens.Radius) {
    Shapes(
        extraSmall = RoundedCornerShape(menu / 2),
        small = RoundedCornerShape(menu),
        medium = RoundedCornerShape(row),
        large = RoundedCornerShape(panel),
        extraLarge = RoundedCornerShape(sheet),
    )
}

/**
 * useAllo：キットのフォントを使う（英語は Allo、日本語はまわるサンズ）。false なら端末の標準フォント
 * customize：キットを使うアプリが色の一部を差し替える口（例：アクセントを利用者の色にする）。何もしなければキットの色のまま
 */
@Composable
fun MawaruTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    useAllo: Boolean = false,
    customize: MawaruColors.() -> MawaruColors = { this },
    weights: MawaruWeights? = null,
    content: @Composable () -> Unit,
) {
    val colors = mawaruColors(darkTheme).customize()
    // 表示の言語が日本語なら、Allo（英数字だけ）の代わりにまわるサンズを使う
    val japanese = LocalConfiguration.current.locales[0].language == "ja"
    val base = when {
        !useAllo -> DefaultTypography
        japanese -> MawaruSansTypography
        else -> AlloTypography
    }
    val typography = if (weights == null) base else base.copy(
        displayLarge = base.displayLarge.copy(fontWeight = weights.heading),
        displayMedium = base.displayMedium.copy(fontWeight = weights.heading),
        displaySmall = base.displaySmall.copy(fontWeight = weights.heading),
        headlineLarge = base.headlineLarge.copy(fontWeight = weights.heading),
        headlineMedium = base.headlineMedium.copy(fontWeight = weights.heading),
        headlineSmall = base.headlineSmall.copy(fontWeight = weights.heading),
        titleLarge = base.titleLarge.copy(fontWeight = weights.heading),
        titleMedium = base.titleMedium.copy(fontWeight = weights.heading),
        // ラベルの段（ボタン・チップ・タブなど、ほとんどが押せる文字）は action の太さに
        titleSmall = base.titleSmall.copy(fontWeight = weights.action),
        labelLarge = base.labelLarge.copy(fontWeight = weights.action),
        labelMedium = base.labelMedium.copy(fontWeight = weights.action),
        labelSmall = base.labelSmall.copy(fontWeight = weights.action),
    )
    CompositionLocalProvider(LocalMawaruColors provides colors, LocalMawaruWeights provides weights) {
        MaterialTheme(
            colorScheme = materialScheme(colors, darkTheme),
            typography = typography,
            shapes = MawaruShapes,
        ) {
            // 色を指定しない文字も、黒固定ではなくテーマの文字色（ダークなら明るい色）にする
            CompositionLocalProvider(LocalContentColor provides colors.ink, content = content)
        }
    }
}

/** Material 3 Expressive のバネ。速さは3段階だけ */
object MawaruMotion {
    fun <T> spatialFast(): FiniteAnimationSpec<T> = spring(S.spatialFastDamping, S.spatialFastStiffness)
    fun <T> spatial(): FiniteAnimationSpec<T> = spring(S.spatialDefaultDamping, S.spatialDefaultStiffness)
    fun <T> spatialSlow(): FiniteAnimationSpec<T> = spring(S.spatialSlowDamping, S.spatialSlowStiffness)
    fun <T> effectsFast(): FiniteAnimationSpec<T> = spring(S.effectsFastDamping, S.effectsFastStiffness)
    fun <T> effects(): FiniteAnimationSpec<T> = spring(S.effectsDefaultDamping, S.effectsDefaultStiffness)
    fun <T> effectsSlow(): FiniteAnimationSpec<T> = spring(S.effectsSlowDamping, S.effectsSlowStiffness)
}
