package works.mawaru.uikit.containers

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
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
import androidx.compose.foundation.shape.AbsoluteRoundedCornerShape
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
 * 端末ごとの画面の角の丸さ（Android 12 以降の RoundedCorner）から、[inset] だけ内側に置いた面の角丸を出す。
 * 外側の角と同じ中心を持つ丸（同心円）になるので、浮いたシートの下の角が画面の角にぴったり沿う。
 * 左下・右下は別々に読む（左右で丸さが違う端末もあるため）。取れない端末（Android 11 以前・角が四角い画面）では [fallback]。
 */
@Composable
internal fun deviceBottomCorners(inset: Dp, fallback: Dp): Pair<Dp, Dp> {
    val view = LocalView.current
    val density = LocalDensity.current
    fun read(position: Int): Dp {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return fallback
        val px = view.rootWindowInsets?.getRoundedCorner(position)?.radius ?: return fallback
        if (px <= 0) return fallback
        return (with(density) { px.toDp() } - inset).coerceAtLeast(0.dp)
    }
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        read(RoundedCorner.POSITION_BOTTOM_LEFT) to read(RoundedCorner.POSITION_BOTTOM_RIGHT)
    } else {
        fallback to fallback
    }
}

/**
 * ボトムシート。
 * - ヘッダー固定（左：× か ←、中央：タイトル）
 * - 中身はシート内ページとして横に送られ、高さは中身に追従する
 * - 背景は薄いグレーに沈む程度
 * - iOS 寄り：左右と下に少し余白を空けて浮かせ、下の角を端末ごとの画面の角と同心円に。半分の段も使う
 *   （ドラッグ・戻る・動きは Material 標準のまま）
 */
/** 浮いたシートの形：左右と下を [inset] だけ内側に切り抜いた角丸（大きさは変えずに見た目だけ縮める） */
private data class FloatingSheetShape(
    val inset: Float,
    val top: Float,
    val bottomLeft: Float,
    val bottomRight: Float,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Rounded(
            RoundRect(
                left = inset,
                top = 0f,
                right = size.width - inset,
                bottom = size.height - inset,
                topLeftCornerRadius = CornerRadius(top),
                topRightCornerRadius = CornerRadius(top),
                bottomRightCornerRadius = CornerRadius(bottomRight.coerceAtLeast(0f)),
                bottomLeftCornerRadius = CornerRadius(bottomLeft.coerceAtLeast(0f)),
            ),
        )
}

/** シートのヘッダーの丸いボタン（iOS 26 のシートの丸ボタンに当たる。押したときは標準の波紋） */
@Composable
private fun SheetCircleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    container: Color = Mw.colors.fill,
    content: Color = Mw.colors.ink,
    icon: @Composable () -> Unit,
) {
    IconButton(
        onClick = onClick,
        colors = IconButtonDefaults.iconButtonColors(containerColor = container, contentColor = content),
        modifier = modifier.size(MawaruTokens.Layout.iconButton),
        content = icon,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> MawaruSheet(
    nav: SheetNav<T>,
    title: (T) -> String,
    onDismiss: () -> Unit,
    /** そのページの確定（右上の ✓）。押すと実行してからシートを閉じる。null なら出さない */
    confirm: (T) -> (() -> Unit)? = { null },
    /**
     * true：iOS の medium / large のように「半分」と「全画面」の2段を持つ（中身は画面の高さまで広がる）。
     * 半分では浮いていて、引き上げるにつれて左右と下の余白が縮み、全画面では画面の端にくっつく。
     * false：中身の高さのシート（短い中身向け）。
     */
    detents: Boolean = false,
    page: @Composable (T) -> Unit,
) {
    // 半分の段（部分展開）も使う：中身が画面の半分より長いときは半分で止まり、上へ引くか上にスクロールすると広がる（iOS の medium に当たる）
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    // iOS のように画面の端から少し浮かせる。下の角は端末ごとの画面の角と同心円、上の角はキットのシートの丸さ
    val inset = MawaruTokens.Layout.sheetInset
    val (bottomLeft, bottomRight) = deviceBottomCorners(inset, fallback = MawaruTokens.Radius.sheet)
    // 段のあるシート：今どれだけ全画面に近いか（0＝半分、1＝全画面）。シートの位置（標準の SheetState）から出す
    val density = LocalDensity.current
    val windowHeight = LocalWindowInfo.current.containerSize.height.toFloat()
    val statusTop = WindowInsets.statusBars.getTop(density).toFloat()
    val attach by remember(detents, windowHeight, statusTop) {
        derivedStateOf {
            if (!detents) return@derivedStateOf 0f
            val offset = runCatching { state.requireOffset() }.getOrNull() ?: return@derivedStateOf 0f
            val half = windowHeight / 2f
            ((half - offset) / (half - statusTop).coerceAtLeast(1f)).coerceIn(0f, 1f)
        }
    }
    val scope = rememberCoroutineScope()
    val close: () -> Unit = {
        scope.launch { state.hide() }.invokeOnCompletion { onDismiss() }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        // 左右は画面の物理的な左下・右下に合わせる（右から左の言語でも入れ替えない）
        shape = if (detents) {
            // 段のあるシート：形（切り抜き）だけで余白を縮める。シートの大きさは変えないので、標準のドラッグの段はずれない
            with(density) {
                val gap = inset.toPx() * (1f - attach)
                FloatingSheetShape(
                    inset = gap,
                    top = MawaruTokens.Radius.sheet.toPx(),
                    // 下の角：余白が縮むほど画面の角に近づく（常に画面の角と同心円）
                    bottomLeft = (bottomLeft + inset).toPx() - inset.toPx() * (1f - attach),
                    bottomRight = (bottomRight + inset).toPx() - inset.toPx() * (1f - attach),
                )
            }
        } else {
            AbsoluteRoundedCornerShape(
                topLeft = MawaruTokens.Radius.sheet,
                topRight = MawaruTokens.Radius.sheet,
                bottomLeft = bottomLeft,
                bottomRight = bottomRight,
            )
        },
        modifier = if (detents) Modifier else Modifier.padding(start = inset, end = inset, bottom = inset),
        containerColor = Mw.colors.raised,
        contentColor = Mw.colors.ink,
        tonalElevation = 0.dp,
        scrimColor = Mw.colors.scrim,
        // つまみ：標準の DragHandle（読み上げの「展開・折りたたみ」操作付き）を iOS の大きさ（36×5、上から 5）にして、
        // 標準の上下の余白（各 22）を詰めてヘッダーに重ねる
        dragHandle = {
            val vPad = with(LocalDensity.current) { 22.dp.roundToPx() }
            val top = with(LocalDensity.current) { 5.dp.roundToPx() }
            // 読み上げで選べるよう、つまみの帯は高さ 12 だけ残す（その下にヘッダーのボタンが来る）
            val area = with(LocalDensity.current) { 12.dp.roundToPx() }
            Box(
                Modifier.layout { m, c ->
                    val p = m.measure(c)
                    layout(p.width, area) { p.place(0, top - vPad) }
                },
            ) {
                BottomSheetDefaults.DragHandle(width = 36.dp, height = 5.dp, color = Mw.colors.inkFaint)
            }
        },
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

        // 段のあるシートは、切り抜いた余白のぶん中身も内側へ寄せる（横だけ。高さは変えない）
        val sideGap = if (detents) inset * (1f - attach) else 0.dp
        Column(
            Modifier
                .then(if (detents) Modifier.fillMaxHeight() else Modifier)
                .padding(horizontal = sideGap)
                .navigationBarsPadding(),
        ) {
            // ---- ヘッダー（固定）：iOS 26 のシートと同じ並べ方 ----
            // 左：丸い × か ‹、中央：タイトル、右：丸い ✓（そのページに確定があるときだけ）
            val onConfirm = confirm(nav.current)
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(
                        start = MawaruTokens.Space.l,
                        end = MawaruTokens.Space.l,
                        top = MawaruTokens.Space.xs,
                        bottom = MawaruTokens.Space.s,
                    )
                    .height(MawaruTokens.Layout.iconButton),
            ) {
                SheetCircleButton(
                    onClick = { if (nav.canPop) nav.pop() else close() },
                    modifier = Modifier.align(Alignment.CenterStart),
                ) {
                    Crossfade(nav.canPop, animationSpec = MawaruMotion.effects(), label = "sheet-nav-icon") { back ->
                        if (back) {
                            Icon(MawaruIcons.ChevronLeft, contentDescription = "Back", modifier = Modifier.size(MawaruTokens.Layout.iconButtonIcon))
                        } else {
                            Icon(MawaruIcons.Close, contentDescription = "Close", modifier = Modifier.size(MawaruTokens.Layout.iconButtonIcon))
                        }
                    }
                }
                Crossfade(
                    title(nav.current),
                    animationSpec = MawaruMotion.effects(),
                    modifier = Modifier
                        .align(Alignment.Center)
                        // 左右の丸ボタンに重ならない幅に収める
                        .padding(horizontal = MawaruTokens.Layout.iconButton + MawaruTokens.Space.s),
                    label = "sheet-title",
                ) { t ->
                    Text(
                        t,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                androidx.compose.animation.AnimatedVisibility(
                    visible = onConfirm != null,
                    enter = fadeIn(MawaruMotion.effects()) + scaleIn(MawaruMotion.spatial(), initialScale = 0.8f),
                    exit = fadeOut(MawaruMotion.effectsFast()) + scaleOut(MawaruMotion.spatial(), targetScale = 0.8f),
                    modifier = Modifier.align(Alignment.CenterEnd),
                ) {
                    // 確定は主ボタンの色（文字色の面）で目立たせる（iOS の色付きの ✓ に当たる）
                    SheetCircleButton(
                        onClick = {
                            onConfirm?.invoke()
                            close() // 確定したら閉じる（標準の閉じる動き）
                        },
                        container = Mw.colors.ink,
                        content = Mw.colors.panel,
                    ) {
                        Icon(MawaruIcons.Check, contentDescription = "Done", modifier = Modifier.size(MawaruTokens.Layout.iconButtonIcon))
                    }
                }
            }

            // ---- 中身（シート内ページ） ----
            val axisPx = with(LocalDensity.current) { MawaruTokens.Space.xxl.roundToPx() }
            val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
            rememberTransition(pages, label = "sheet-page").AnimatedContent(
                modifier = if (detents) Modifier.weight(1f) else Modifier,
                transitionSpec = {
                    val forward = nav.forward != rtl
                    PlatformTransitions.axisEnter(forward, axisPx) togetherWith
                        PlatformTransitions.axisExit(forward, axisPx) using
                        SizeTransform(clip = false) { _, _ -> MawaruMotion.spatial<IntSize>() }
                },
            ) { p ->
                Column(
                    Modifier
                        .fillMaxWidth()
                        .then(if (detents) Modifier.fillMaxHeight() else Modifier.padding(bottom = MawaruTokens.Space.xl)),
                ) {
                    page(p)
                }
            }
        }
    }
}

