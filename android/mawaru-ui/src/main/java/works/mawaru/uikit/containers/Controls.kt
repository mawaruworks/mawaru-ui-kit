package works.mawaru.uikit.containers

import works.mawaru.uikit.theme.action
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import works.mawaru.uikit.theme.MawaruTokens
import works.mawaru.uikit.theme.Mw

/*
 * 基本の操作部品：ボタン・スイッチ・チェック・ラジオ。
 * iOS 26 と Material 3 Expressive を見比べて、いいとこ取りで決めた（spec/README.md の「基本部品」）。
 *   形と大きさ … どちらもカプセル形で一致。高さはキットの丸いアイコンボタンと同じ 44 を基本に、小 32・大 52（iOS の大きいボタンに近い）
 *   色        … 主ボタンは文字色（ink）の塗り。副は灰色の塗り（iOS の gray ボタン＝M3 の tonal）。削除は赤の塗り
 *   押した反応 … Android 標準の波紋のまま（中身は M3 の Button 系）
 *   左右の余白 … M3 Expressive の推奨 16（小は 12）
 */

enum class ButtonKind { Primary, Secondary, Plain, Destructive }

enum class ButtonSize(val height: Dp, val padding: Dp) {
    Small(MawaruTokens.Layout.buttonSmall, MawaruTokens.Space.m),
    Medium(MawaruTokens.Layout.buttonMedium, MawaruTokens.Space.l),
    Large(MawaruTokens.Layout.buttonLarge, MawaruTokens.Space.l),
}

/**
 * ボタン。幅は文字に合わせる。横いっぱいにしたいときは modifier に fillMaxWidth() を渡す。
 * アイコンは文字の左（Android の並び）。
 * loading = true のあいだはアイコンの位置にくるくるを出し、押しても何もしない（iOS の「処理中のボタン」。色は変えない）。
 */
@Composable
fun MawaruButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: ButtonKind = ButtonKind.Primary,
    size: ButtonSize = ButtonSize.Medium,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    val c = Mw.colors
    val onClick: () -> Unit = if (loading) ({}) else onClick
    val padding = PaddingValues(horizontal = size.padding)
    val m = modifier.height(size.height)
    val content: @Composable () -> Unit = {
        if (loading) {
            MawaruSpinner(small = true, color = LocalContentColor.current)
            Spacer(Modifier.width(MawaruTokens.Space.s))
        } else if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(MawaruTokens.Layout.buttonIcon))
            Spacer(Modifier.width(MawaruTokens.Space.s))
        }
        Text(
            label,
            style = (if (size == ButtonSize.Large) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelLarge).action,
            maxLines = 1,
        )
    }
    when (kind) {
        ButtonKind.Primary, ButtonKind.Destructive -> Button(
            onClick = onClick,
            enabled = enabled,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (kind == ButtonKind.Destructive) c.danger else c.ink,
                contentColor = c.panel,
                disabledContainerColor = c.fill,
                disabledContentColor = c.inkFaint,
            ),
            contentPadding = padding,
            modifier = m,
        ) { content() }
        ButtonKind.Secondary -> FilledTonalButton(
            onClick = onClick,
            enabled = enabled,
            shape = CircleShape,
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = c.fill,
                contentColor = c.ink,
                disabledContainerColor = c.fill,
                disabledContentColor = c.inkFaint,
            ),
            contentPadding = padding,
            modifier = m,
        ) { content() }
        ButtonKind.Plain -> TextButton(
            onClick = onClick,
            enabled = enabled,
            shape = CircleShape,
            colors = ButtonDefaults.textButtonColors(contentColor = c.ink, disabledContentColor = c.inkFaint),
            contentPadding = padding,
            modifier = m,
        ) { content() }
    }
}

/**
 * 丸いアイコンボタン（アイコンだけのボタン）。上部バーの [works.mawaru.uikit.ui.BarIcon] もこれで描く。
 *   Secondary … 灰色の塗り（fill）に薄い文字色のアイコン。ふだんはこれ（設定アプリの戻るボタンと同じ）
 *   Primary   … 主ボタンと同じ文字色（ink）の塗り。確定の ✓ など、その場でいちばん大事な1つだけ（シートの ✓ と同じ）
 *   Plain     … 塗りなし。ツールバーの中など、まわりにすでに面があるところ
 *   Floating  … カードの色（ライトは白）の塗りに、薄くぼけた影。写真や一覧の上に浮かせて置くボタン（右下の「広げる」など）
 * 大きさは [ButtonSize] と同じ段（小 32・中 44・大 52）。長押しで名前の札（ツールチップ）が出る。
 * loading = true のあいだはアイコンの代わりにくるくるを出し、押しても何もしない。
 */
enum class IconButtonKind { Secondary, Primary, Plain, Floating }

@Composable
fun MawaruIconButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: IconButtonKind = IconButtonKind.Secondary,
    size: ButtonSize = ButtonSize.Medium,
    shape: Shape = CircleShape,
    enabled: Boolean = true,
    loading: Boolean = false,
    width: Dp = Dp.Unspecified,
) {
    val c = Mw.colors
    val (container, content) = when (kind) {
        IconButtonKind.Secondary -> c.fill to c.inkSub
        IconButtonKind.Primary -> c.ink to c.panel
        IconButtonKind.Plain -> Color.Transparent to c.inkSub
        IconButtonKind.Floating -> c.card to c.ink
    }
    // modifier は外側（札の器）に付ける。Box の中で align などを渡したときに、ちゃんと効くように
    MawaruTooltip(label, modifier) {
        IconButton(
            onClick = if (loading) ({}) else onClick,
            enabled = enabled,
            shape = shape,
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = container,
                contentColor = content,
                disabledContainerColor = if (kind == IconButtonKind.Plain) Color.Transparent else c.fill,
                disabledContentColor = c.inkFaint,
            ),
            modifier = Modifier
                .then(if (kind == IconButtonKind.Floating) Modifier.dropShadow(shape, floatingShadow()) else Modifier)
                .size(width = if (width == Dp.Unspecified) size.height else width, height = size.height),
        ) {
            if (loading) {
                MawaruSpinner(small = true, color = content)
            } else {
                Icon(
                    icon,
                    contentDescription = label,
                    modifier = Modifier.size(if (size == ButtonSize.Small) MawaruTokens.Layout.buttonIcon else MawaruTokens.Layout.iconButtonIcon),
                )
            }
        }
    }
}

/**
 * スイッチ。動き（押すとつまみが大きくなる・指で引っぱれる）は Android 標準の Switch のまま。
 * 見た目だけ iOS 寄りにする：つまみの中のアイコンなし、枠線なし、切れているときは灰色の溝。
 * 入っているときは主ボタンと同じ文字色（ink）の溝に、カードの色のつまみ。
 */
@Composable
fun MawaruSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val c = Mw.colors
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        enabled = enabled,
        modifier = modifier,
        colors = SwitchDefaults.colors(
            checkedThumbColor = c.card,
            checkedTrackColor = c.ink,
            checkedBorderColor = c.ink,
            uncheckedThumbColor = c.inkSub,
            uncheckedTrackColor = c.track,
            uncheckedBorderColor = c.track,
            disabledCheckedThumbColor = c.card,
            disabledCheckedTrackColor = c.inkFaint,
            disabledCheckedBorderColor = c.inkFaint,
            disabledUncheckedThumbColor = c.inkFaint,
            disabledUncheckedTrackColor = c.fill,
            disabledUncheckedBorderColor = c.fill,
        ),
    )
}

/** チェックボックス（いくつでも選べる）。形と動きは Android 標準、色だけキットに合わせる */
@Composable
fun MawaruCheckbox(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val c = Mw.colors
    Checkbox(
        checked = checked,
        onCheckedChange = onCheckedChange,
        enabled = enabled,
        modifier = modifier,
        colors = CheckboxDefaults.colors(
            checkedColor = c.ink,
            uncheckedColor = c.inkSub,
            checkmarkColor = c.card,
            disabledCheckedColor = c.inkFaint,
            disabledUncheckedColor = c.inkFaint,
        ),
    )
}

/** ラジオボタン（一つだけ選ぶ）。形と動きは Android 標準、色だけキットに合わせる */
@Composable
fun MawaruRadio(
    selected: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val c = Mw.colors
    RadioButton(
        selected = selected,
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        colors = RadioButtonDefaults.colors(
            selectedColor = c.ink,
            unselectedColor = c.inkSub,
            disabledSelectedColor = c.inkFaint,
            disabledUnselectedColor = c.inkFaint,
        ),
    )
}

/** 浮かせるボタンの影：メニューと同じ考え方の、小さめで薄くぼけた影。暗い画面では濃くして見えるようにする。 */
@Composable
private fun floatingShadow(): androidx.compose.ui.graphics.shadow.Shadow {
    val dark = Mw.colors.raised.luminance() < 0.5f
    return androidx.compose.ui.graphics.shadow.Shadow(
        radius = 12.dp,
        color = Color.Black,
        offset = androidx.compose.ui.unit.DpOffset(0.dp, 3.dp),
        alpha = if (dark) 0.5f else 0.16f,
    )
}
