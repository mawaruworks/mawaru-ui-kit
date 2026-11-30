package works.mawaru.uikit.containers

import works.mawaru.uikit.theme.action
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Badge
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
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import works.mawaru.uikit.theme.MawaruIcons
import works.mawaru.uikit.theme.MawaruTokens
import works.mawaru.uikit.theme.Mw
import works.mawaru.ui.R
import androidx.compose.ui.res.stringResource

/*
 * チップとバッジ。iOS 26 と Material 3 Expressive を見比べて決めた（spec/README.md の「5.5 基本部品」）。
 *   チップ … iOS には部品がない（絞り込みはボタンを塗って見せる）。中身は M3 の FilterChip / InputChip。
 *            形はボタンとそろえてカプセル、高さ 32。枠線はなし：選んでいない＝灰色の塗り、選んだ＝文字色の塗りに ✓
 *   バッジ … 大きさは M3（点 6・数字 16）、置き方は iOS（アイコンの右上の外にほぼ出す）。色は赤ではなくアクセントの青（赤は削除だけ）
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
        label = { Text(label, style = MaterialTheme.typography.labelLarge.action, maxLines = 1) },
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
        label = { Text(label, style = MaterialTheme.typography.labelLarge.action, maxLines = 1) },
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
 * 数字は読み上げ用の説明にも入れる（例：「Mail, 3 new」）。
 *
 * 置き方は iOS に寄せる：M3 の BadgedBox はアイコンに深く重なって読みにくいので使わない。
 * 数字のバッジは左端がアイコンの右端から 6 内側、下端がアイコンの上端から 8 下（ほとんど外の右上に乗る）。
 * 点はアイコンの右上の角に中心を置く。はみ出した分も大きさに含めるので、並べたときに隣とぶつからず、アイコンの高さもそろう。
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
    val dot = count == null
    Layout(
        content = {
            Icon(icon, contentDescription = null, tint = c.ink)
            if (show) {
                Badge(containerColor = c.accent, contentColor = c.panel) {
                    if (count != null) Text(if (count > 99) "99+" else count.toString())
                }
            }
        },
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = description
        },
    ) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val iconP = measurables[0].measure(loose)
        val badgeP = measurables.getOrNull(1)?.measure(loose)
        // バッジの左上（アイコンの左上を原点に）
        val bx: Int
        val by: Int
        if (badgeP == null) {
            bx = 0; by = 0
        } else if (dot) {
            bx = iconP.width - badgeP.width / 2
            by = -badgeP.height / 2
        } else {
            bx = iconP.width - MawaruTokens.Layout.badgeInset.roundToPx()
            by = MawaruTokens.Layout.badgeDrop.roundToPx() - badgeP.height
        }
        // 上のはみ出し分は、バッジの有無にかかわらず数字のバッジ（高さ 16）の分を空けておく（並べたときにアイコンの高さがそろう）
        val top = maxOf(16.dp.roundToPx() - MawaruTokens.Layout.badgeDrop.roundToPx(), -by)
        val w = maxOf(iconP.width, if (badgeP != null) bx + badgeP.width else 0)
        val h = top + iconP.height
        layout(w, h) {
            iconP.place(0, top)
            badgeP?.place(bx, top + by)
        }
    }
}
