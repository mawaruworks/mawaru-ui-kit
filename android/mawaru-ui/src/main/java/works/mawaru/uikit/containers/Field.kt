package works.mawaru.uikit.containers

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.text.BasicSecureTextField
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.clearText
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import works.mawaru.uikit.theme.MawaruIcons
import works.mawaru.uikit.theme.MawaruTokens
import works.mawaru.uikit.theme.Mw
import works.mawaru.ui.R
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
    // 中で選択の位置を持つ。最初（と外から値が変わったとき）はカーソルを末尾に置く。
    // String のまま渡すと選択が 0 から始まり、名前の変更などで先頭に打ってしまうため
    var held by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
    val field = if (held.text == value) held else TextFieldValue(value, TextRange(value.length))
    SideEffect { if (held != field) held = field }
    FieldColumn(modifier, label, below = error ?: supporting, isError = error != null) {
        BasicTextField(
            value = field,
            onValueChange = { next ->
                held = next
                if (next.text != value) onValueChange(next.text)
            },
            enabled = enabled,
            singleLine = singleLine,
            minLines = if (singleLine) 1 else minLines,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = if (enabled) c.ink else c.inkFaint),
            cursorBrush = SolidColor(c.accent),
            keyboardOptions = keyboardOptions,
            interactionSource = interaction,
            modifier = Modifier
                .fillMaxWidth()
                .keepAboveKeyboard(focused, atEnd = field.selection.end == field.text.length, key = field.text)
                .semantics { if (error != null) error(error) },
            decorationBox = { inner ->
                FieldSurface(
                    singleLine = singleLine,
                    focused = focused,
                    isError = error != null,
                    empty = value.isEmpty(),
                    placeholder = placeholder,
                    clear = if (focused && value.isNotEmpty() && enabled) ({ onValueChange("") }) else null,
                    inner = inner,
                )
            },
        )
    }
}

/**
 * 状態（TextFieldState）で持つ版の入力欄。見た目は上と同じで、用途別の欄（FormFields.kt）の土台。
 * Android の新しい入力欄の仕組みなので、次のものが標準のまま使える：
 *   - 自動入力（パスワード管理・住所・カード・SMS のコード）… [contentType]
 *   - 打った文字の制限（[inputTransformation]：数字だけ・文字数まで など）
 *   - 見た目だけの整形（[outputTransformation]：電話やカード番号の区切り。中身の値には入らない）
 *   - キーボードの右下のボタン（[onKeyboardAction]。省くと Next で次の欄へ、Done で閉じる）
 * [validate] を渡すと、欄を一度離れたあと（または [showErrors] のとき）にエラーを出し、
 * エラーが出たあとは打つたびに確かめ直して、直ったらすぐ消す（M3 のエラーの出し方）。
 * [secure] でパスワードのように伏せ字にする（打った最後の1文字だけ一瞬見える Android 標準の伏せ方）。
 */
@Composable
fun MawaruTextField(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    supporting: String? = null,
    error: String? = null,
    validate: ((String) -> String?)? = null,
    showErrors: Boolean = false,
    lineLimits: TextFieldLineLimits = TextFieldLineLimits.SingleLine,
    enabled: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    onKeyboardAction: KeyboardActionHandler? = null,
    inputTransformation: InputTransformation? = null,
    outputTransformation: OutputTransformation? = null,
    contentType: ContentType? = null,
    secure: Boolean = false,
    revealed: Boolean = false,
    clearable: Boolean = true,
    leading: (@Composable () -> Unit)? = null,
    prefix: String? = null,
    suffix: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    counter: String? = null,
    below: (@Composable () -> Unit)? = null,
    interactionSource: MutableInteractionSource? = null,
) {
    val c = Mw.colors
    val interaction = interactionSource ?: remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    // 一度入って、出たか
    var visited by remember { mutableStateOf(false) }
    var touched by remember { mutableStateOf(false) }
    LaunchedEffect(focused) {
        if (focused) visited = true else if (visited && state.text.isNotEmpty()) touched = true
    }
    val shown = error ?: if (validate != null && (touched || showErrors)) validate(state.text.toString()) else null
    val singleLine = lineLimits == TextFieldLineLimits.SingleLine
    val textStyle = MaterialTheme.typography.bodyLarge.copy(color = if (enabled) c.ink else c.inkFaint)
    val semantics = Modifier
        .fillMaxWidth()
        .keepAboveKeyboard(focused, atEnd = state.selection.end == state.text.length, key = state.text.toString())
        .semantics {
            if (shown != null) error(shown)
            if (contentType != null) this.contentType = contentType
        }
    val decorate: @Composable (@Composable () -> Unit) -> Unit = { inner ->
        FieldSurface(
            singleLine = singleLine,
            focused = focused,
            isError = shown != null,
            empty = state.text.isEmpty(),
            placeholder = placeholder,
            clear = if (clearable && focused && state.text.isNotEmpty() && enabled) ({ state.clearText() }) else null,
            leading = leading,
            prefix = prefix,
            suffix = suffix,
            trailing = trailing,
            inner = inner,
        )
    }
    FieldColumn(modifier, label, below = shown ?: supporting, isError = shown != null, counter = counter, extra = below) {
        if (secure) {
            BasicSecureTextField(
                state = state,
                modifier = semantics,
                enabled = enabled,
                inputTransformation = inputTransformation,
                textStyle = textStyle,
                keyboardOptions = keyboardOptions,
                onKeyboardAction = onKeyboardAction,
                interactionSource = interaction,
                cursorBrush = SolidColor(c.accent),
                decorator = { inner -> decorate(inner) },
                textObfuscationMode = if (revealed) TextObfuscationMode.Visible else TextObfuscationMode.RevealLastTyped,
            )
        } else {
            BasicTextField(
                state = state,
                modifier = semantics,
                enabled = enabled,
                inputTransformation = inputTransformation,
                textStyle = textStyle,
                keyboardOptions = keyboardOptions,
                onKeyboardAction = onKeyboardAction,
                lineLimits = lineLimits,
                interactionSource = interaction,
                cursorBrush = SolidColor(c.accent),
                outputTransformation = outputTransformation,
                decorator = { inner -> decorate(inner) },
            )
        }
    }
}

/**
 * キーボードとのすき間：打っている欄の下の端とキーボードのあいだを、いつも [MawaruTokens.Layout.keyboardGap]（16）あける。
 * 標準はカーソルの行だけを見えるところまで動かすので、複数行の欄は下の端がキーボードにくっついてしまう。
 * 末尾で打っているときだけ（途中を直しているときは標準のままカーソルを追う）、欄の下の部分＋すき間を見える位置まで送る。
 * 外側はキーボードのぶんを空けて（imePadding など）スクロールできること。いちばん下の欄は、下にすき間ぶんのゆとりが要る
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun Modifier.keepAboveKeyboard(focused: Boolean, atEnd: Boolean, key: Any): Modifier {
    val requester = remember { BringIntoViewRequester() }
    var size by remember { mutableStateOf(IntSize.Zero) }
    val density = LocalDensity.current
    val keyboard = WindowInsets.ime.getBottom(density)
    LaunchedEffect(focused, atEnd, key, keyboard, size) {
        if (!focused || !atEnd || keyboard == 0 || size.height == 0) return@LaunchedEffect
        // 標準のカーソル送りが済んでから、すき間ぶんを足して送る
        withFrameNanos { }
        val gap = with(density) { MawaruTokens.Layout.keyboardGap.toPx() }
        val tail = with(density) { MawaruTokens.Layout.fieldHeight.toPx() }
        val h = size.height.toFloat()
        requester.bringIntoView(Rect(0f, (h - tail).coerceAtLeast(0f), size.width.toFloat(), h + gap))
    }
    return this.bringIntoViewRequester(requester).onSizeChanged { size = it }
}

/** 見出し・欄・下の文字（説明かエラー、右に文字数）を縦に並べる */
@Composable
internal fun FieldColumn(
    modifier: Modifier,
    label: String?,
    below: String?,
    isError: Boolean,
    counter: String? = null,
    extra: (@Composable () -> Unit)? = null,
    field: @Composable () -> Unit,
) {
    val c = Mw.colors
    Column(modifier.fillMaxWidth()) {
        if (label != null) {
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                color = c.inkSub,
                modifier = Modifier.padding(start = MawaruTokens.Space.l, bottom = MawaruTokens.Space.s),
            )
        }
        field()
        extra?.invoke()
        if (below != null || counter != null) {
            Row(
                Modifier.fillMaxWidth().padding(start = MawaruTokens.Space.l, end = MawaruTokens.Space.l, top = MawaruTokens.Space.s),
                horizontalArrangement = Arrangement.spacedBy(MawaruTokens.Space.m),
            ) {
                Text(
                    below.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isError) c.danger else c.inkSub,
                    modifier = Modifier.weight(1f),
                )
                if (counter != null) {
                    Text(counter, style = MaterialTheme.typography.bodyMedium, color = c.inkSub)
                }
            }
        }
    }
}

/** 欄の面：灰色の塗りの角丸（1行はピル型）。選択中も枠なし（カーソルで示す）、エラーだけ赤の枠。左右に飾り、打っている間は × */
@Composable
internal fun FieldSurface(
    singleLine: Boolean,
    focused: Boolean,
    isError: Boolean,
    empty: Boolean,
    placeholder: String?,
    clear: (() -> Unit)?,
    leading: (@Composable () -> Unit)? = null,
    prefix: String? = null,
    suffix: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    inner: @Composable () -> Unit,
) {
    val c = Mw.colors
    // 1行は完全なピル型（Radius.field = full）。選択中でも枠は出さない（iOS と同じく、カーソルだけで示す）。枠はエラーの赤だけ
    val shape = RoundedCornerShape(if (singleLine) MawaruTokens.Radius.field else MawaruTokens.Radius.group)
    val borderColor by animateColorAsState(
        if (isError) c.danger else c.field,
        tween(150),
        label = "fieldBorder",
    )
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = MawaruTokens.Layout.fieldHeight)
            .clip(shape)
            .background(c.field)
            .border(MawaruTokens.Layout.fieldBorder, borderColor, shape)
            .padding(start = if (leading != null) MawaruTokens.Space.m else MawaruTokens.Space.l, end = MawaruTokens.Space.xs),
        verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(MawaruTokens.Space.xs),
    ) {
        if (leading != null) {
            Box(Modifier.padding(end = MawaruTokens.Space.xs)) { leading() }
        }
        if (prefix != null) {
            Text(prefix, style = MaterialTheme.typography.bodyLarge, color = c.inkSub)
        }
        Box(
            Modifier
                .weight(1f)
                .padding(vertical = MawaruTokens.Space.m),
        ) {
            if (empty && placeholder != null) {
                Text(placeholder, style = MaterialTheme.typography.bodyLarge, color = c.inkSub, maxLines = if (singleLine) 1 else Int.MAX_VALUE)
            }
            inner()
        }
        if (suffix != null) {
            Text(suffix, style = MaterialTheme.typography.bodyLarge, color = c.inkSub)
        }
        if (clear != null) {
            IconButton(onClick = clear, modifier = Modifier.size(MawaruTokens.Layout.iconButton)) {
                Box(
                    Modifier
                        .size(MawaruTokens.Layout.buttonIcon)
                        .clip(CircleShape)
                        .background(c.inkFaint),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(MawaruIcons.Close, contentDescription = stringResource(R.string.clear), tint = c.field, modifier = Modifier.size(MawaruTokens.Space.m + MawaruTokens.Space.xs))
                }
            }
        }
        if (trailing != null) {
            trailing()
        } else if (clear == null) {
            Box(Modifier.size(MawaruTokens.Space.m))
        }
    }
}
