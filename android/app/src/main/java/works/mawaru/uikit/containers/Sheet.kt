package works.mawaru.uikit.containers

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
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
 * ボトムシート。
 * - ヘッダー固定（左：× か ←、中央：タイトル）
 * - 中身はシート内ページとして横に送られ、高さは中身に追従する
 * - 背景は薄いグレーに沈む程度
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> MawaruSheet(
    nav: SheetNav<T>,
    title: (T) -> String,
    onDismiss: () -> Unit,
    page: @Composable (T) -> Unit,
) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val close: () -> Unit = {
        scope.launch { state.hide() }.invokeOnCompletion { onDismiss() }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(
            topStart = MawaruTokens.Radius.sheet,
            topEnd = MawaruTokens.Radius.sheet,
        ),
        containerColor = Mw.colors.raised,
        contentColor = Mw.colors.ink,
        tonalElevation = 0.dp,
        scrimColor = Mw.colors.scrim,
        dragHandle = { BottomSheetDefaults.DragHandle(color = Mw.colors.inkFaint) },
    ) {
        // シート内で一段進んでいるときは、戻る操作で一段戻る
        BackHandler(enabled = nav.canPop) { nav.pop() }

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
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        } else {
                            Icon(Icons.Filled.Close, contentDescription = "Close")
                        }
                    }
                }
                Crossfade(
                    title(nav.current),
                    animationSpec = MawaruMotion.effects(),
                    modifier = Modifier.align(Alignment.Center),
                    label = "sheet-title",
                ) { t ->
                    Text(t, style = MaterialTheme.typography.titleMedium)
                }
            }

            // ---- 中身（シート内ページ） ----
            AnimatedContent(
                targetState = nav.current,
                transitionSpec = {
                    val dir = if (nav.forward) 1 else -1
                    (slideInHorizontally(MawaruMotion.spatial<IntOffset>()) { it / 3 * dir } +
                        fadeIn(MawaruMotion.effects())) togetherWith
                        (slideOutHorizontally(MawaruMotion.spatial<IntOffset>()) { -it / 3 * dir } +
                            fadeOut(MawaruMotion.effectsFast())) using
                        SizeTransform(clip = false) { _, _ -> MawaruMotion.spatial<IntSize>() }
                },
                label = "sheet-page",
            ) { p ->
                Column(Modifier.fillMaxWidth().padding(bottom = MawaruTokens.Space.xl)) {
                    page(p)
                }
            }
        }
    }
}

