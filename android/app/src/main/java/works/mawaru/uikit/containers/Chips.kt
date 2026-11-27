package works.mawaru.uikit.containers

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import works.mawaru.uikit.theme.MawaruIcons
import works.mawaru.uikit.theme.MawaruTokens
import works.mawaru.uikit.theme.Mw

/*
 * チップとバッジ。iOS 26 と Material 3 Expressive を見比べて決めた（spec/README.md の「5.5 基本部品」）。
 *   チップ … iOS には部品がない（絞り込みはボタンを塗って見せる）。中身は M3 の FilterChip / InputChip。
 *            形はボタンとそろえてカプセル、高さ 32。枠線はなし：選んでいない＝灰色の塗り、選んだ＝文字色の塗りに ✓
 *   バッジ … 大きさと置き方は M3（点 6・数字 16、アイコンの右上）。色は赤ではなくアクセントの青（赤は削除だけ）
 */

/** 絞り込みのチップ（押すたびに入・切）。選ぶと左に ✓ が出る（M3 標準の動き） */
@Composable
fun MawaruFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    val c = Mw.colors
    val lead: ImageVector? = if (selected) MawaruIcons.Check else icon
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1) },
        modifier = modifier.height(MawaruTokens.Layout.chipHeight),
        enabled = enabled,
        leadingIcon = lead?.let { { Icon(it, contentDescription = null, modifier = Modifier.size(MawaruTokens.Layout.chipIcon)) } },
        shape = CircleShape,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = c.fill,
            labelColor = c.ink,
            iconColor = c.inkSub,
            selectedContainerColor = c.ink,
            selectedLabelColor = c.panel,
            selectedLeadingIconColor = c.panel,
            disabledContainerColor = c.fill,
            disabledLabelColor = c.inkFaint,
            disabledLeadingIconColor = c.inkFaint,
            disabledSelectedContainerColor = c.fill,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = enabled,
            selected = selected,
            borderColor = Color.Transparent,
            selectedBorderColor = Color.Transparent,
            disabledBorderColor = Color.Transparent,
            disabledSelectedBorderColor = Color.Transparent,
            borderWidth = 0.dp,
            selectedBorderWidth = 0.dp,
        ),
    )
}

/** 入力済みの札（宛先・検索の条件など）。右の × か札そのものを押すと外れる */
@Composable
fun MawaruInputChip(
    label: String,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    val c = Mw.colors
    val removeLabel = stringResource(R.string.chip_remove, label)
    InputChip(
        selected = false,
        onClick = onRemove,
        label = { Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1) },
        modifier = modifier
            .height(MawaruTokens.Layout.chipHeight)
            .semantics { contentDescription = removeLabel },
        leadingIcon = icon?.let { { Icon(it, contentDescription = null, modifier = Modifier.size(MawaruTokens.Layout.chipIcon)) } },
        trailingIcon = { Icon(MawaruIcons.Close, contentDescription = null, modifier = Modifier.size(MawaruTokens.Layout.chipIcon)) },
        shape = CircleShape,
        colors = InputChipDefaults.inputChipColors(
            containerColor = c.fill,
            labelColor = c.ink,
            leadingIconColor = c.inkSub,
            trailingIconColor = c.inkSub,
        ),
        border = null,
    )
}

/**
 * バッジ付きのアイコン。count が null なら点だけ、0 なら何も出さない、100 以上は「99+」。
 * 数字は読み上げ用の説明にも入れる（例：「Inbox, 3 new」）。
 */
@Composable
fun MawaruBadgedIcon(
    icon: ImageVector,
    label: String,
    count: Int?,
    modifier: Modifier = Modifier,
) {
    val c = Mw.colors
    val description = when {
        count == null -> stringResource(R.string.badge_new, label)
        count > 0 -> stringResource(R.string.badge_count, label, count)
        else -> label
    }
    val show = count == null || count > 0
    BadgedBox(
        badge = {
            if (show) {
                Badge(containerColor = c.accent, contentColor = c.panel) {
                    if (count != null) Text(if (count > 99) "99+" else count.toString())
                }
            }
        },
        modifier = modifier.semantics { contentDescription = description },
    ) {
        Icon(icon, contentDescription = null, tint = c.ink)
    }
}
