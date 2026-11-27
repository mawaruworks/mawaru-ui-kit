package works.mawaru.uikit.containers

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import works.mawaru.uikit.theme.MawaruIcons
import works.mawaru.uikit.theme.MawaruTokens
import works.mawaru.uikit.theme.Mw
import works.mawaru.uikit.R
import androidx.compose.ui.res.stringResource

/**
 * 入力欄。iOS 26 と Material 3 を見比べたいいとこ取り（spec/README.md の「基本部品」）。
 *   - 面：カードの色で塗った角丸の欄（iOS の欄に近い）。M3 の下線や、文字の中に浮かぶ見出しは使わない
 *   - 見出し：欄の上に小さく置く（打ち始めても動かない）
 *   - 打っている間だけ、右に × の消すボタン（iOS）
 *   - 選択中：文字色の 2dp の枠（M3 の「今ここに打っている」が分かる印）。エラーなら赤の枠と、欄の下に赤い文字（M3）
 *   - カーソルはアクセントの色。文字の選択・つまみ・キーボードは Android 標準のまま
 * singleLine = false で複数行（最低 [minLines] 行ぶんの高さ）。
 */
@Composable
fun MawaruTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    supporting: String? = null,
    error: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    enabled: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
) {
    val c = Mw.colors
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shape = RoundedCornerShape(if (singleLine) MawaruTokens.Radius.field else MawaruTokens.Radius.group)
    val borderColor = when {
        error != null -> c.danger
        focused -> c.ink
        else -> c.card
    }
    Column(modifier.fillMaxWidth()) {
        if (label != null) {
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                color = c.inkSub,
                modifier = Modifier.padding(start = MawaruTokens.Space.l, bottom = MawaruTokens.Space.s),
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = singleLine,
            minLines = if (singleLine) 1 else minLines,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = if (enabled) c.ink else c.inkFaint),
            cursorBrush = SolidColor(c.accent),
            keyboardOptions = keyboardOptions,
            interactionSource = interaction,
            modifier = Modifier
                .fillMaxWidth()
                .semantics { if (error != null) error(error) },
            decorationBox = { inner ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = MawaruTokens.Layout.fieldHeight)
                        .clip(shape)
                        .background(c.card)
                        .border(MawaruTokens.Layout.fieldBorder, borderColor, shape)
                        .padding(start = MawaruTokens.Space.l, end = MawaruTokens.Space.xs),
                    verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(MawaruTokens.Space.xs),
                ) {
                    Box(
                        Modifier
                            .weight(1f)
                            .padding(vertical = MawaruTokens.Space.m),
                    ) {
                        if (value.isEmpty() && placeholder != null) {
                            Text(placeholder, style = MaterialTheme.typography.bodyLarge, color = c.inkSub)
                        }
                        inner()
                    }
                    if (focused && value.isNotEmpty() && enabled) {
                        IconButton(onClick = { onValueChange("") }, modifier = Modifier.size(MawaruTokens.Layout.iconButton)) {
                            Box(
                                Modifier
                                    .size(MawaruTokens.Layout.buttonIcon)
                                    .clip(CircleShape)
                                    .background(c.inkFaint),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(MawaruIcons.Close, contentDescription = stringResource(R.string.clear), tint = c.card, modifier = Modifier.size(MawaruTokens.Space.m + MawaruTokens.Space.xs))
                            }
                        }
                    } else {
                        Box(Modifier.size(MawaruTokens.Space.m))
                    }
                }
            },
        )
        val below = error ?: supporting
        if (below != null) {
            Text(
                below,
                style = MaterialTheme.typography.bodyMedium,
                color = if (error != null) c.danger else c.inkSub,
                modifier = Modifier.padding(start = MawaruTokens.Space.l, top = MawaruTokens.Space.s),
            )
        }
    }
}
