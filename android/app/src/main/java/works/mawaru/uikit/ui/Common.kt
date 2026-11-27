package works.mawaru.uikit.ui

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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.vector.ImageVector
import works.mawaru.uikit.containers.DockTab
import works.mawaru.uikit.theme.MawaruIcons
import works.mawaru.uikit.theme.MawaruTokens
import works.mawaru.uikit.theme.Mw

val CatalogTabs = listOf(
    DockTab("Containers", MawaruIcons.Layers, MawaruIcons.LayersFilled, "Search containers"),
    DockTab("Structure", MawaruIcons.Dashboard, MawaruIcons.DashboardFilled, "Note on structure"),
    DockTab("Motion", MawaruIcons.Animation, MawaruIcons.AnimationFilled, "Note on motion"),
    DockTab("Components", MawaruIcons.Widgets, MawaruIcons.WidgetsFilled, "Note on components"),
)

/** 上部バーのアイコン：設定アプリの戻るボタンと同じ、地の上の灰色の丸（40dp） */
@Composable
fun BarIcon(icon: ImageVector, label: String, shape: Shape = CircleShape, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        shape = shape,
        colors = IconButtonDefaults.iconButtonColors(
            containerColor = Mw.colors.fill,
            contentColor = Mw.colors.inkSub,
        ),
        modifier = Modifier
            .padding(horizontal = if (shape == CircleShape) MawaruTokens.Space.s else 0.dp)
            .size(MawaruTokens.Layout.iconButton), // 見た目 44（押せる範囲は標準どおり 48）
    ) {
        Icon(icon, contentDescription = label, modifier = Modifier.size(MawaruTokens.Layout.iconButtonIcon))
    }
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
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

/**
 * 並んだアイコンボタン：Material 3 Expressive の「つながったボタングループ」。
 * 丸を2つ離して置くのではなく、2 の隙間でくっつけ、外側の角だけ丸く・内側は小さく丸める。
 * 中では [BarIcon] に [groupIconShape] を渡して並べる。
 */
@Composable
fun BarIconGroup(content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier.padding(horizontal = MawaruTokens.Space.s),
        horizontalArrangement = Arrangement.spacedBy(MawaruTokens.Layout.groupGap),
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
    onClick: () -> Unit,
) {
    val bg = when {
        selected -> Mw.colors.fill
        shape != null -> Mw.colors.card
        else -> Mw.colors.card.copy(alpha = 0f)
    }
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = MawaruTokens.Space.l)
            .clip(shape ?: RoundedCornerShape(MawaruTokens.Radius.row))
            .background(bg)
            .clickable(onClick = onClick)
            .heightIn(min = if (supporting != null) MawaruTokens.Layout.rowHeightTwoLine else MawaruTokens.Layout.rowHeight)
            .padding(horizontal = MawaruTokens.Space.l, vertical = MawaruTokens.Space.s + MawaruTokens.Space.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MawaruTokens.Space.l),
    ) {
        if (leading != null) leading()
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = Mw.colors.ink)
            if (supporting != null) {
                Text(supporting, style = MaterialTheme.typography.bodyMedium, color = Mw.colors.inkSub)
            }
        }
        if (trailing != null) trailing()
    }
}
