package works.mawaru.uikit.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/*
 * ピッカー用のアイコン（Tabler Icons 3.53.0 の outline、MawaruIcons と同じ描き方・同じ線の太さ）。
 * MawaruIcons.Selector のように、MawaruIcons の仲間として使える。
 * 基本部品のスレッドと同じファイルを触らないよう、別のファイルに置いている。
 */

private fun pickerLine(name: String, path: String): ImageVector =
    ImageVector.Builder(
        name = "Mawaru.$name",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).addPath(
        pathData = addPathNodes(path),
        fill = null,
        stroke = SolidColor(Color.Black),
        strokeLineWidth = MawaruIcons.STROKE,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
    ).build()

private val selector by lazy { pickerLine("Selector", "M8 9l4 -4l4 4 M16 15l-4 4l-4 -4") }
private val calendar by lazy { pickerLine("Calendar", "M4 7a2 2 0 0 1 2 -2h12a2 2 0 0 1 2 2v12a2 2 0 0 1 -2 2h-12a2 2 0 0 1 -2 -2v-12 M16 3v4 M8 3v4 M4 11h16") }
private val clock by lazy { pickerLine("Clock", "M3 12a9 9 0 1 0 18 0a9 9 0 0 0 -18 0 M12 7v5l3 3") }
private val minus by lazy { pickerLine("Minus", "M5 12l14 0") }
private val keyboard by lazy { pickerLine("Keyboard", "M2 8a2 2 0 0 1 2 -2h16a2 2 0 0 1 2 2v8a2 2 0 0 1 -2 2h-16a2 2 0 0 1 -2 -2l0 -8 M6 10l0 .01 M10 10l0 .01 M14 10l0 .01 M18 10l0 .01 M6 14l0 .01 M18 14l0 .01 M10 14l4 .01") }
private val world by lazy { pickerLine("World", "M3 12a9 9 0 1 0 18 0a9 9 0 0 0 -18 0 M3.6 9h16.8 M3.6 15h16.8 M11.5 3a17 17 0 0 0 0 18 M12.5 3a17 17 0 0 1 0 18") }

/** 上下の山形（iOS のポップアップボタンの ⇅）。「押すとメニューで選び直せる値」の印 */
val MawaruIcons.Selector: ImageVector get() = selector
val MawaruIcons.Calendar: ImageVector get() = calendar
val MawaruIcons.Clock: ImageVector get() = clock
val MawaruIcons.Minus: ImageVector get() = minus
val MawaruIcons.Keyboard: ImageVector get() = keyboard
val MawaruIcons.World: ImageVector get() = world
