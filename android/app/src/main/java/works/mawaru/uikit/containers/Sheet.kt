package works.mawaru.uikit.containers

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.SeekableTransitionState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.platform.LocalView
import android.os.Build
import android.view.RoundedCorner
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import works.mawaru.uikit.theme.MawaruIcons
import works.mawaru.uikit.theme.MawaruMotion
import works.mawaru.uikit.theme.MawaruTokens
import works.mawaru.uikit.theme.Mw

/**
 * シートの中の「ページ」の積み重ね。シートの上にシートを重ねる代わりに、これで一段深く進む。
 */
class SheetNav<T>(root: T) {
    internal val stack = mutableStateListOf(root)
    internal var forward by mutableStateOf(true)
    val current: T get() = stack.last()
    val canPop: Boolean get() = stack.size > 1
    internal val previous: T? get() = if (canPop) stack[stack.lastIndex - 1] else null

    fun push(page: T) {
        forward = true
        stack.add(page)
    }

    fun pop() {
        if (canPop) {
            forward = false
            stack.removeAt(stack.lastIndex)
        }
    }
}

@Composable
fun <T> rememberSheetNav(root: T): SheetNav<T> = remember { SheetNav(root) }

/**
 * 端末の画面の角の丸さ（Android 12 以降で取れる）から、[inset] だけ内側に置いた面の角丸を出す。
 * 外側の角と同じ中心を持つ丸（同心円）になるので、浮いた面が画面の形になじむ。取れない端末では [fallback]。
 */
@Composable
internal fun rememberConcentricCorner(inset: Dp, fallback: Dp): Dp {
    val view = LocalView.current
    val density = LocalDensity.current
    return remember(view, density, inset, fallback) {
        val px = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            view.rootWindowInsets?.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_LEFT)?.radius ?: 0
        } else 0
        val device = with(density) { px.toDp() }
        if (device - inset > fallback) device - inset else fallback
    }
}

/**
 * ボトムシート。
 * - ヘッダー固定（左：× か ←、中央：タイトル）
 * - 中身はシート内ページとして横に送られ、高さは中身に追従する
 * - 背景は薄いグレーに沈む程度
 * - iOS 寄り：左右と下に少し余白を空けて浮かせ、四隅を端末の角と同心円に。半分の段も使う
 *   （ドラッグ・戻る・動きは Material 標準のまま）
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> MawaruSheet(
    nav: SheetNav<T>,
    title: (T) -> String,
    onDismiss: () -> Unit,
    page: @Composable (T) -> Unit,
) {
    // 半分の段（部分展開）も使う：中身が画面の半分より長いときは半分で止まり、上へ引くか上にスクロールすると広がる（iOS の medium に当たる）
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    // iOS のように画面の端から少し浮かせ、四隅を端末の画面の角と同心円にする
    val inset = MawaruTokens.Layout.sheetInset
    val corner = rememberConcentricCorner(inset, fallback = MawaruTokens.Radius.sheet)
    val scope = rememberCoroutineScope()
    val close: () -> Unit = {
        scope.launch { state.hide() }.invokeOnCompletion { onDismiss() }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(corner),
        modifier = Modifier.padding(start = inset, end = inset, bottom = inset),
        containerColor = Mw.colors.raised,
        contentColor = Mw.colors.ink,
        tonalElevation = 0.dp,
        scrimColor = Mw.colors.scrim,
        dragHandle = { BottomSheetDefaults.DragHandle(color = Mw.colors.inkFaint) },
    ) {
        // シート内ページの動きは「進める・巻き戻せる」状態で持つ。
        // 戻るジェスチャー中は、指の位置に合わせて前のページが途中までのぞく（予測型戻る）。
        val pages = remember { SeekableTransitionState(nav.current) }
        LaunchedEffect(nav.current) {
            if (pages.currentState != nav.current || pages.targetState != nav.current) pages.animateTo(nav.current)
        }
        // 一段進んでいるときだけ、戻る操作をシート内で受ける。根のページではシート自体の戻る動き（標準）に任せる
        PredictiveBackHandler(enabled = nav.canPop) { progress ->
            val prev = nav.previous ?: return@PredictiveBackHandler
            try {
                nav.forward = false
                progress.collect { e -> pages.seekTo(e.progress, prev) }
                nav.pop()
            } catch (e: CancellationException) {
                // 途中でやめた：元のページへ戻す
                nav.forward = true
                pages.animateTo(pages.currentState)
            }
        }

        Column(Modifier.navigationBarsPadding()) {
            // ---- ヘッダー（固定） ----
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(MawaruTokens.Layout.sheetHeaderHeight)
                    .padding(horizontal = MawaruTokens.Space.m),
            ) {
                IconButton(
                    onClick = { if (nav.canPop) nav.pop() else close() },
                    colors = IconButtonDefaults.iconButtonColors(containerColor = Mw.colors.fill),
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(MawaruTokens.Space.xxl + MawaruTokens.Space.s),
                ) {
                    Crossfade(nav.canPop, animationSpec = MawaruMotion.effects(), label = "sheet-nav-icon") { back ->
                        if (back) {
                            Icon(MawaruIcons.ArrowBack, contentDescription = "Back")
                        } else {
                            Icon(MawaruIcons.Close, contentDescription = "Close")
                        }
                    }
                }
                Crossfade(
                    title(nav.current),
                    animationSpec = MawaruMotion.effects(),
                    modifier = Modifier.align(Alignment.Center),
                    label = "sheet-title",
                ) { t ->
                    Text(t, style = MaterialTheme.typography.titleLarge)
                }
            }

            // ---- 中身（シート内ページ） ----
            val axisPx = with(LocalDensity.current) { MawaruTokens.Space.xxl.roundToPx() }
            val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
            rememberTransition(pages, label = "sheet-page").AnimatedContent(
                transitionSpec = {
                    val forward = nav.forward != rtl
                    PlatformTransitions.axisEnter(forward, axisPx) togetherWith
                        PlatformTransitions.axisExit(forward, axisPx) using
                        SizeTransform(clip = false) { _, _ -> MawaruMotion.spatial<IntSize>() }
                },
            ) { p ->
                Column(Modifier.fillMaxWidth().padding(bottom = MawaruTokens.Space.xl)) {
                    page(p)
                }
            }
        }
    }
}

