package works.mawaru.uikit.ui

import works.mawaru.uikit.theme.action
import works.mawaru.uikit.theme.readLabel
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.vector.ImageVector
import works.mawaru.uikit.containers.DockTab
import works.mawaru.uikit.containers.MawaruCheckbox
import works.mawaru.uikit.containers.MawaruRadio
import works.mawaru.uikit.containers.MawaruSwitch
import works.mawaru.uikit.containers.MawaruIconButton
import works.mawaru.uikit.containers.MawaruTooltip
import works.mawaru.uikit.theme.MawaruIcons
import works.mawaru.uikit.containers.LocalPaneRoot
import works.mawaru.uikit.theme.MawaruTokens
import works.mawaru.uikit.theme.Mw
import works.mawaru.ui.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalConfiguration

/** Androidの連続ヘッダーボタン。独自ヘッダーでも同じ幅と間隔を使う。 */
data class HeaderIconGroupMetrics(val buttonWidth: Dp, val gap: Dp)

fun headerIconGroupMetrics(windowWidth: Dp): HeaderIconGroupMetrics {
    val layout = MawaruTokens.Layout
    return if (windowWidth < layout.bpHeaderActions) {
        // 44dpの見た目でも、隣のボタンの中心まで48dpを確保する。
        HeaderIconGroupMetrics(layout.iconButton, layout.headerActionsCompactGap)
    } else {
        HeaderIconGroupMetrics(layout.iconButtonWide, layout.groupGap)
    }
}

@Composable
fun currentHeaderIconGroupMetrics(): HeaderIconGroupMetrics =
    headerIconGroupMetrics(LocalConfiguration.current.screenWidthDp.dp)

/** 上部バーのアイコン：地の上の灰色の丸。連続ボタンだけ幅を窓に合わせる。 */
@Composable
fun BarIcon(icon: ImageVector, label: String, shape: Shape = CircleShape, onClick: () -> Unit) {
    // 2枚並べの右側のいちばん根のページでは「戻る」を出さない（一覧が左に見えているため。containers/Panes.kt）
    if (icon == MawaruIcons.ArrowBack && LocalPaneRoot.current) return
    // 長押しで名前の札（ツールチップ）を出す（Android の標準のふるまい）
    MawaruIconButton(
        icon = icon,
        label = label,
        onClick = onClick,
        shape = shape,
        // 連続ボタンだけ窓幅で切り替える。ひとつだけのときは丸のまま。
        width = if (shape == CircleShape) Dp.Unspecified else currentHeaderIconGroupMetrics().buttonWidth,
        modifier = Modifier.padding(horizontal = if (shape == CircleShape) MawaruTokens.Space.s else 0.dp), // 見た目 44（押せる範囲は標準どおり 48）
    )
}

/**
 * 上部バー・ヘッダーの文字のボタン（Save など）。丸いアイコンボタンと同じ塗りの面で囲む。
 * 高さは丸ボタンと同じ 44、幅は文字に合わせる（左右の余白 16）。部品は M3 標準の FilledTonalButton（押すと標準の波紋）。
 */
@Composable
fun BarTextButton(label: String, enabled: Boolean = true, onClick: () -> Unit) {
    FilledTonalButton(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = Mw.colors.fill,
            contentColor = Mw.colors.ink,
            disabledContainerColor = Mw.colors.fill,
            disabledContentColor = Mw.colors.inkFaint,
        ),
        contentPadding = PaddingValues(horizontal = MawaruTokens.Space.l),
        modifier = Modifier
            .padding(horizontal = MawaruTokens.Space.s)
            .height(MawaruTokens.Layout.iconButton),
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge.action)
    }
}

/**
 * 並んだアイコンボタン：Material 3 Expressive の「つながったボタングループ」。
 * 外側の角だけ丸く・内側は小さく丸める。狭い窓では幅を標準に戻し、押せる間隔を確保する。
 * 中では [BarIcon] に [groupIconShape] を渡して並べる。
 */
@Composable
fun BarIconGroup(content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier.padding(horizontal = MawaruTokens.Space.s),
        horizontalArrangement = Arrangement.spacedBy(currentHeaderIconGroupMetrics().gap),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/** つながったボタングループの、index 番目のボタンの形（左右の外側だけ丸い） */
fun groupIconShape(index: Int, count: Int): Shape {
    val outer = MawaruTokens.Layout.iconButton / 2
    val inner = MawaruTokens.Radius.groupInner
    val start = if (index == 0) outer else inner
    val end = if (index == count - 1) outer else inner
    return RoundedCornerShape(topStart = start, bottomStart = start, topEnd = end, bottomEnd = end)
}

/** タブのトップ画面の見出し（パネルの中に置く。大きすぎない） */
@Composable
fun PanelHeading(title: String, hint: String? = null) {
    Column(Modifier.padding(start = MawaruTokens.Space.l + MawaruTokens.Space.xs, end = MawaruTokens.Space.l, top = MawaruTokens.Space.l, bottom = MawaruTokens.Space.l)) {
        Text(title, style = MaterialTheme.typography.headlineSmall, color = Mw.colors.ink)
        if (hint != null) {
            Text(
                hint,
                style = MaterialTheme.typography.bodyMedium,
                color = Mw.colors.inkSub,
                modifier = Modifier.padding(top = MawaruTokens.Space.xs),
            )
        }
    }
}

/** 一覧のカードの角：まとまりの外側だけ大きく丸め、内側は小さく（設定アプリと同じ） */
fun groupShape(index: Int, count: Int): Shape {
    val outer = MawaruTokens.Radius.group
    val inner = MawaruTokens.Radius.groupInner
    val top = if (index == 0) outer else inner
    val bottom = if (index == count - 1) outer else inner
    return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
}

/**
 * 一覧の行（Material 3 のリスト項目の大きさ）。
 * - 見出し 16・補足 14。高さは1行 56／2行 72。左右の内側の余白 16
 * - shape を渡すとカードとして描く（画面の一覧）。渡さなければ面なし（シート・ドロワーの中）
 */
@Composable
fun PlainRow(
    title: String,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    selected: Boolean = false,
    shape: Shape? = null,
    /** false のとき薄く描き、押しても何もしない（準備中の項目など） */
    enabled: Boolean = true,
    /** true で見出しを赤く（削除・ログアウトなど、取り返しのつかない操作の行だけ） */
    destructive: Boolean = false,
    /** false で左右の外側の余白 16 を取らない（スワイプの行など、外側の器が余白を持つとき） */
    inset: Boolean = true,
    /** true で押せない行でも見出しを太字に（設定の項目名など。押せる行はいつも太字） */
    titleBold: Boolean = false,
    /** null で押せない行（ステッパーなど、行の中の部品だけが押せるとき。行全体に波紋を出さない） */
    onClick: (() -> Unit)?,
) {
    val bg = when {
        selected -> Mw.colors.fill
        // 取り返しのつかない操作のカードは、うっすら赤い面にする（2026-12-01 Kinari）
        shape != null && destructive -> Mw.colors.danger.copy(alpha = DangerFillAlpha)
        shape != null -> Mw.colors.card
        else -> Mw.colors.card.copy(alpha = 0f)
    }
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = if (inset) MawaruTokens.Space.l else 0.dp)
            .clip(shape ?: RoundedCornerShape(MawaruTokens.Radius.row))
            .background(bg)
            .then(if (onClick != null) Modifier.clickable(enabled = enabled, onClick = onClick) else Modifier)
            .alpha(if (enabled) 1f else DisabledAlpha)
            .heightIn(min = if (supporting != null) MawaruTokens.Layout.rowHeightTwoLine else MawaruTokens.Layout.rowHeight)
            .padding(horizontal = MawaruTokens.Space.l, vertical = MawaruTokens.Space.s + MawaruTokens.Space.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MawaruTokens.Space.l),
    ) {
        if (leading != null) leading()
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge.let { if (onClick != null || titleBold) it.action else it }, color = if (destructive) Mw.colors.danger else Mw.colors.ink)
            if (supporting != null) {
                Text(supporting, style = MaterialTheme.typography.bodyMedium, color = Mw.colors.inkSub)
            }
        }
        if (trailing != null) trailing()
    }
}

/** 削除・ログアウトなどのカードの面：危険の赤を 12% だけ重ねる */
private const val DangerFillAlpha = 0.12f

/** 押せない行の薄さ（Material 3 の無効な部品と同じ 38%） */
private const val DisabledAlpha = 0.38f

/* ---------- 一覧の行の部品（Pixel の設定アプリ＋iOS の「値と ›」） ---------- */

/** まとまりの見出し。設定アプリと同じく、小さめの文字でカードの上に置く */
@Composable
fun SectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall.readLabel,
        color = Mw.colors.inkSub,
        modifier = Modifier.padding(
            start = MawaruTokens.Space.l + MawaruTokens.Space.xs,
            end = MawaruTokens.Space.l,
            top = MawaruTokens.Space.l,
            bottom = MawaruTokens.Space.s,
        ),
    )
}

/** まとまりの下の説明（iOS のフッター）。カードの下に小さく置く */
@Composable
fun SectionFooter(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = Mw.colors.inkSub,
        modifier = Modifier.padding(
            start = MawaruTokens.Space.l + MawaruTokens.Space.xs,
            end = MawaruTokens.Space.l,
            top = MawaruTokens.Space.s,
        ),
    )
}

/** 行の左のアイコン（設定アプリと同じく、線のアイコンをそのまま 24 で） */
@Composable
fun RowIcon(icon: ImageVector, tint: Color = Mw.colors.ink) {
    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(MawaruTokens.Layout.iconButtonIcon))
}

/** 行の右：今の値と ›（iOS の設定と同じ。押すと次の画面かシートで選び直す） */
@Composable
fun RowValue(value: String?, chevron: Boolean = true) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MawaruTokens.Space.xs)) {
        if (value != null) Text(value, style = MaterialTheme.typography.bodyLarge, color = Mw.colors.inkSub, maxLines = 1)
        if (chevron) Icon(MawaruIcons.ChevronRight, contentDescription = null, tint = Mw.colors.inkFaint)
    }
}

/** スイッチの行。行のどこを押しても切り替わる（設定アプリと同じ） */
@Composable
fun SwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    supporting: String? = null,
    icon: ImageVector? = null,
    shape: Shape? = null,
    enabled: Boolean = true,
) {
    PlainRow(
        title = title,
        supporting = supporting,
        leading = icon?.let { { RowIcon(it) } },
        trailing = { MawaruSwitch(checked = checked, onCheckedChange = null, enabled = enabled) },
        shape = shape,
        onClick = { if (enabled) onCheckedChange(!checked) },
    )
}

/** 一つ選ぶ行（ラジオ）。行のどこを押しても選べる */
@Composable
fun RadioRow(title: String, selected: Boolean, onClick: () -> Unit, supporting: String? = null, shape: Shape? = null) {
    PlainRow(
        title = title,
        supporting = supporting,
        leading = { MawaruRadio(selected = selected, onClick = null) },
        shape = shape,
        onClick = onClick,
    )
}

/** いくつでも選べる行（チェック）。行のどこを押しても切り替わる */
@Composable
fun CheckRow(title: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit, supporting: String? = null, shape: Shape? = null) {
    PlainRow(
        title = title,
        supporting = supporting,
        leading = { MawaruCheckbox(checked = checked, onCheckedChange = null) },
        shape = shape,
        onClick = { onCheckedChange(!checked) },
    )
}
