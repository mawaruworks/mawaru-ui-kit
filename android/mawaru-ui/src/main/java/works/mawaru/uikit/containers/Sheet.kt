package works.mawaru.uikit.containers

import kotlin.math.atan2
import kotlin.math.sqrt
import kotlin.math.tan
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SheetState
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.platform.LocalViewConfiguration
import kotlinx.coroutines.Job
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import kotlin.math.abs
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imeAnimationTarget
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.platform.LocalWindowInfo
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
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
import works.mawaru.ui.R
import androidx.compose.ui.res.stringResource

/**
 * シートの中の「ページ」の積み重ね。同じ用事を一段深く進むときは、シートを重ねずにこれを使う。
 * 別の短い用事（日付を選ぶ、操作を選ぶなど）を挟むときだけ、[MawaruSheet] の上に [MawaruSheet] を重ねてよい（1枚まで）。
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

    /** 中身の側からシートを閉じる（標準の閉じる動きのあとに onDismiss）。一覧から選んだらすぐ閉じるピッカーなどで使う */
    internal var closeRequested by mutableStateOf(false)
    fun close() {
        closeRequested = true
    }
}

/**
 * 段のあるシート（detents = true）の中身に渡す下の余白：ナビゲーションバーの高さ＋xl。
 * 一覧の contentPadding に渡すと、一覧はバーの裏まで描かれ、最後の項目までスクロールで届く。
 */
@Composable
fun sheetBottomPadding(): PaddingValues =
    PaddingValues(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + MawaruTokens.Space.xl)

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
/**
 * 浮いたシートの形：左右と下を [inset] だけ内側に切り抜く（大きさは変えずに見た目だけ縮める）。
 * - 上の角：丸ボタンと同心円の円弧
 * - 下の角：画面の角に沿わせるため、円ではなく徐々に曲がる「なめらかな角」（曲がり始めがゆるく、途中から円弧）。
 *   スマホの画面の角は円ではなくこの形なので、同じ大きさの円より画面の角にきれいに沿う
 */
private data class SheetShape(
    val inset: Float,
    val top: Float,
    val bottomLeft: Float,
    val bottomRight: Float,
    /** 端末の本当の画面の外形。あれば下の角はこれを内側へ [offset] ずらした線（本当の同心）で描く */
    val display: DisplayCorners? = null,
    /** この形の左端・下端が、画面の左端・下端からどれだけ内側にあるか（シートを止めた位置で） */
    val pad: Float = 0f,
    /** 画面の角からシートの角までの距離（浮かせた余白） */
    val offset: Float = 0f,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val l = inset
        val r = size.width - inset
        val b = size.height - inset
        val t = 0f
        // 余白 0（画面の端にくっついている）ときは、上の角だけ丸い単純な形にする（Android 標準のシートと同じ）。
        // 下の角は丸い画面ならガラスの角で切れ、四角い画面なら四角のまま。
        // 画面の外形をなぞった細かい線の形を返すと、当たり判定（指が形の中か）の計算が失敗して空になり、
        // シートの中身（一覧・ボタン）にだけ指が届かなくなる（Pixel 9 Pro 実機、2026-11-28）
        if (inset < 0.5f && offset < 0.5f && pad < 0.5f) {
            val c = CornerRadius(top)
            return Outline.Rounded(RoundRect(0f, 0f, size.width, size.height, topLeftCornerRadius = c, topRightCornerRadius = c))
        }
        val path = Path()
        // 左上の円弧の終わりから時計回り
        path.moveTo(l, t + top)
        path.arcTo(Rect(l, t, l + 2 * top, t + 2 * top), 180f, 90f, false)
        path.lineTo(r - top, t)
        path.arcTo(Rect(r - 2 * top, t, r, t + 2 * top), 270f, 90f, false)
        if (display != null) {
            // 画面の外形の角を、そのまま内側へずらした線でなぞる（形がどんな曲線でも同心になる）
            val dx = pad
            val dy = display.height - pad - size.height
            // 念のため、シートの左右の辺と、上の角より下の範囲に収める（形の外へ線がはみ出さないように）
            fun trace(points: List<Offset>) = points.forEach {
                path.lineTo((it.x - dx).coerceIn(l, r), (it.y - dy).coerceIn(t + top, b))
            }
            trace(display.bottomRight.inset(offset)) // 右下
            trace(display.bottomLeft.inset(offset)) // 左下
        } else {
            smoothCorner(path, r, b, bottomRight, rotation = 1) // 右下
            smoothCorner(path, l, b, bottomLeft, rotation = 2) // 左下
        }
        path.close()
        return Outline.Generic(path)
    }
}

/** なめらかさ（0＝円、1＝最もゆるい）。iOS の連続した角と同じくらい */
internal const val CORNER_SMOOTHING = 0.6f

/**
 * なめらかな角を1つ描く（右上の角の形を [rotation]×90° 回して使う）。[cx],[cy] は角の頂点、[radius] は円弧部分の半径。
 * 形の求め方は Figma の「角のスムージング」と同じ（ゆるい曲線 → 円弧 → ゆるい曲線）。
 */
internal fun smoothCorner(path: Path, cx: Float, cy: Float, radius: Float, rotation: Int, smoothing: Float = CORNER_SMOOTHING) {
    val rr = radius.coerceAtLeast(0f)
    fun pt(x: Float, y: Float): Offset = when (rotation) {
        1 -> Offset(cx - y, cy + x) // 右下：右上の形を時計回りに90°
        2 -> Offset(cx - x, cy - y) // 左下：180°
        3 -> Offset(cx + y, cy - x) // 左上：270°
        else -> Offset(cx + x, cy + y)
    }
    if (rr <= 0.5f) {
        val o = pt(0f, 0f); path.lineTo(o.x, o.y); return
    }
    val xi = smoothing.coerceIn(0f, 1f)
    val p = (1 + xi) * rr
    val arcMeasure = 90f * (1 - xi)
    val arcSection = (sin(Math.toRadians(arcMeasure / 2.0)) * rr * sqrt(2.0)).toFloat()
    val alpha = (90f - arcMeasure) / 2f
    val p3p4 = (rr * tan(Math.toRadians(alpha / 2.0))).toFloat()
    val beta = 45f * xi
    val c = (p3p4 * cos(Math.toRadians(beta.toDouble()))).toFloat()
    val d = (c * tan(Math.toRadians(beta.toDouble()))).toFloat()
    val bb = (p - arcSection - c - d) / 3f
    val aa = 2f * bb
    // 右上の角の局所座標（頂点が原点、上の辺は y=0 の x<0、右の辺は x=0 の y>0、円の中心は (-r, r)）
    val start = pt(-p, 0f)
    path.lineTo(start.x, start.y)
    val c1 = pt(-p + aa, 0f)
    val c2 = pt(-p + aa + bb, 0f)
    val p1 = Offset(-p + aa + bb + c, d)
    val e1 = pt(p1.x, p1.y)
    path.cubicTo(c1.x, c1.y, c2.x, c2.y, e1.x, e1.y)
    // 円弧（3次曲線で近似）
    val p2 = Offset(-d, p - aa - bb - c)
    val ccx = -rr
    val ccy = rr
    val t1 = atan2(p1.y - ccy, p1.x - ccx)
    val t2 = atan2(p2.y - ccy, p2.x - ccx)
    val k = (4.0 / 3.0 * tan((t2 - t1) / 4.0)).toFloat()
    val a1 = pt(p1.x - k * rr * sin(t1), p1.y + k * rr * cos(t1))
    val a2 = pt(p2.x + k * rr * sin(t2), p2.y - k * rr * cos(t2))
    val e2 = pt(p2.x, p2.y)
    path.cubicTo(a1.x, a1.y, a2.x, a2.y, e2.x, e2.y)
    val c3 = pt(0f, p - aa - bb)
    val c4 = pt(0f, p - aa)
    val e3 = pt(0f, p)
    path.cubicTo(c3.x, c3.y, c4.x, c4.y, e3.x, e3.y)
}

/**
 * シートのヘッダー（[MawaruSheet] の上に付いているものと同じ）。左に丸い × か ←、中央にタイトル、右に任意の丸ボタン。
 * [MawaruSheet] を使わない器（アプリ独自のリサイズシートなど）でも、キットと同じ見出しを付けたいときに使う。
 * 上 4・左右 16・下 12 の余白込み。[back] で × と ← が入れ替わり、[forward] はタイトルの入れ替わる向き（進む＝下から上）。
 */
@Composable
fun MawaruSheetHeader(
    title: String,
    onNav: () -> Unit,
    modifier: Modifier = Modifier,
    back: Boolean = false,
    forward: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
) {
    Box(
        modifier
            .fillMaxWidth()
            .padding(
                start = MawaruTokens.Space.l,
                end = MawaruTokens.Space.l,
                top = MawaruTokens.Space.xs,
                // ヘッダーと中身のあいだ：Android のアプリのページと同じく、ボタンの下 12 で中身が切れる（Nook 2026-12-26）
                bottom = MawaruTokens.Space.m,
            )
            .height(MawaruTokens.Layout.iconButton),
    ) {
        SheetCircleButton(onClick = onNav, modifier = Modifier.align(Alignment.CenterStart)) {
            Crossfade(back, animationSpec = MawaruMotion.effects(), label = "sheet-nav-icon") { isBack ->
                if (isBack) {
                    Icon(MawaruIcons.ArrowBack, contentDescription = stringResource(R.string.back), modifier = Modifier.size(MawaruTokens.Layout.iconButtonIcon))
                } else {
                    Icon(MawaruIcons.Close, contentDescription = stringResource(R.string.close), modifier = Modifier.size(MawaruTokens.Layout.iconButtonIcon))
                }
            }
        }
        // タイトルは縦に入れ替わる：進むと新しい文字が下から上がってきて古い文字は上へ抜ける。戻るときは逆
        AnimatedContent(
            targetState = title,
            transitionSpec = {
                val dir = if (forward) 1 else -1
                (slideInVertically(MawaruMotion.spatial()) { h -> dir * h * 3 / 5 } + fadeIn(MawaruMotion.effects())) togetherWith
                    (slideOutVertically(MawaruMotion.spatial()) { h -> -dir * h * 3 / 5 } + fadeOut(MawaruMotion.effectsFast())) using
                    SizeTransform(clip = false)
            },
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.Center)
                // 左右の丸ボタンに重ならない幅に収める
                .padding(horizontal = MawaruTokens.Layout.iconButton + MawaruTokens.Space.s),
            label = "sheet-title",
        ) { t ->
            Text(t, style = Mw.barTitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        androidx.compose.animation.AnimatedVisibility(
            visible = trailing != null,
            enter = fadeIn(MawaruMotion.effects()) + scaleIn(MawaruMotion.spatial(), initialScale = 0.8f),
            exit = fadeOut(MawaruMotion.effectsFast()) + scaleOut(MawaruMotion.spatial(), targetScale = 0.8f),
            modifier = Modifier.align(Alignment.CenterEnd),
        ) {
            // 消える動きのあいだも、さっきまでのボタンを描く
            val last = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(trailing) }
            if (trailing != null) last.value = trailing
            last.value?.invoke()
        }
    }
}

/** シートのヘッダーの丸いボタン（iOS 26 のシートの丸ボタンに当たる。押したときは標準の波紋） */
@Composable
internal fun SheetCircleButton(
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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
    /**
     * 段のないシートで、中身が画面の半分より長いときに半分で止めるか。
     * false：いつも中身の高さで開き、引き伸ばしの段を持たない（日付・時刻などのピッカー。高さはちょうど中身ぶん）
     */
    halfStep: Boolean = true,
    /**
     * そのページの右上に、✓ の代わりに置く丸いボタン（編集の鉛筆など。押しても閉じない）。
     * 使う側の色（テーマカラー）で描きたいときもこれを使う。null なら [confirm] の ✓（または何もなし）
     */
    trailing: (T) -> (@Composable () -> Unit)? = { null },
    page: @Composable (T) -> Unit,
) {
    // 半分の段（部分展開）も使う：中身が画面の半分より長いときは半分で止まり、上へ引くか上にスクロールすると広がる（iOS の medium に当たる）
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = !detents && !halfStep)
    // iOS のように画面の端から少し浮かせる。下の角は端末ごとの画面の角と同心円、上の角はキットのシートの丸さ
    val inset = MawaruTokens.Layout.sheetInset
    val (bottomLeft, bottomRight) = deviceBottomCorners(inset, fallback = MawaruTokens.Radius.sheet)
    // 画面の外形そのもの（取れる端末だけ）。取れれば下の角はこちらで描く
    val display = rememberDisplayCorners()
    // 段のあるシート：今どれだけ全画面に近いか（0＝半分、1＝全画面）。シートの位置（標準の SheetState）から出す
    val density = LocalDensity.current
    val windowHeight = LocalWindowInfo.current.containerSize.height.toFloat()
    // 画面の大きさ（spec 8）：幅 600 以上では iOS 寄りの形（下の角を画面の角に沿わせる・重ねたとき下のシートを縮める）をやめ、
    // 幅は最大 640 で中央（Material 標準の上限）、角は上下とも 38 の浮いたカードにする
    val win = LocalMawaruWindow.current
    val wide = !win.compact
    // テーブルトップでは下半分（折れ目より下）の中だけで開く。ブックでは右半分に出す（折れ目をまたがない）
    val tabletopTop = win.tabletop?.bounds?.bottom
    val bookStart = win.book?.bounds?.right
    // 段のあるシートの上の空き：ステータスバーの高さ＋のぞき分。全画面でもここで止まる（iOS と同じ）。テーブルトップでは折れ目の下
    val topGap = with(density) {
        maxOf(
            (WindowInsets.statusBars.getTop(density) + MawaruTokens.Layout.backdropPeek.roundToPx()).toFloat(),
            tabletopTop?.toPx() ?: 0f,
        )
    }
    val attach by remember(detents, windowHeight, topGap) {
        derivedStateOf {
            if (!detents) return@derivedStateOf 0f
            // シートの位置は上の空きを除いた範囲で測られる：全画面＝0、半分＝その範囲の半分
            val offset = runCatching { state.requireOffset() }.getOrNull() ?: return@derivedStateOf 0f
            val half = ((windowHeight - topGap) / 2f).coerceAtLeast(1f)
            ((half - offset) / half).coerceIn(0f, 1f)
        }
    }
    // シートの重なり（iOS 26 と同じ）：1枚目を出しても後ろのページは縮めない。シートの上にシートを重ねたときだけ、
    // 上のシートの出具合（指に追従）に合わせて、下のシートが縮んで奥へ下がる
    val backdrop = LocalBackdrop.current
    var sheetHeight by remember { mutableIntStateOf(0) }
    // シートが動ける範囲の高さ（標準のシートの位置はこの範囲の上端から測られる）
    val range by rememberUpdatedState(windowHeight - if (detents) topGap else with(density) { tabletopTop?.toPx() ?: 0f })
    val layer = remember(state) {
        SheetLayer {
            val offset = runCatching { state.requireOffset() }.getOrNull()
            // 最初に止まる段で見えている高さ：半分の段があれば範囲の半分まで、なければ中身の高さ
            val rest = if (detents || halfStep) minOf(sheetHeight.toFloat(), range / 2f) else sheetHeight.toFloat()
            if (offset == null || rest <= 0f) 0f else ((range - offset) / rest).coerceIn(0f, 1f)
        }
    }
    DisposableEffect(backdrop, layer) {
        backdrop.push(layer)
        onDispose { backdrop.remove(layer) }
    }
    val scope = rememberCoroutineScope()
    // 指を離したときの行き先と着地（iOS 式の慣性。下の SheetRelease）。取れないときは標準の動きのまま
    val minFlingPx = with(density) { SheetMinFling.toPx() }
    val dismiss by rememberUpdatedState(onDismiss)
    val release = remember(state) {
        // 中の状態はシートが表示されてから作られるので、ここでは取り出し方があるかだけ見る
        if (!SheetDragAvailable) null else SheetRelease(state, minFlingPx) { scope.launch { dismiss() } }
    }
    val maxFling = LocalViewConfiguration.current.maximumFlingVelocity
    // シートを直接つかんだ動き：指に合わせて動かし、離したら iOS 式に着地。
    // 段つきドラッグの状態は標準のシートが途中で作り直すことがあるので、つかむたびに今のものを取り出す
    val dragToRelease = if (release != null) {
        Modifier.pointerInput(release, maxFling) {
            val tracker = VelocityTracker()
            var settling: Job? = null
            detectVerticalDragGestures(
                onDragStart = {
                    settling?.cancel()
                    tracker.resetTracking()
                },
                onVerticalDrag = { change, dy ->
                    tracker.addPointerInputChange(change)
                    release.drag?.let { d -> runCatching { d.dispatchRawDelta(dy) } }
                    change.consume()
                },
                onDragEnd = {
                    val v = tracker.calculateVelocity(Velocity(maxFling, maxFling)).y
                    settling = scope.launch { release.fling(v) }
                },
                onDragCancel = { settling = scope.launch { release.fling(0f) } },
            )
        }
    } else Modifier
    val close: () -> Unit = {
        scope.launch { state.hide() }.invokeOnCompletion { onDismiss() }
    }
    LaunchedEffect(nav.closeRequested) {
        if (nav.closeRequested) {
            nav.closeRequested = false
            close()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        // 左右は画面の物理的な左下・右下に合わせる（右から左の言語でも入れ替えない）
        shape = with(density) {
            // 段のあるシートは、形（切り抜き）だけで余白を縮める。シートの大きさは変えないので、標準のドラッグの段はずれない
            val shrink = if (detents) inset.toPx() * (1f - attach) else 0f
            // 段のないシートは余白を modifier で取るので、形の切り抜きはなし。下の角は画面の角と同心円
            val floating = if (detents) shrink else inset.toPx()
            SheetShape(
                inset = if (detents) shrink else 0f,
                top = MawaruTokens.Radius.sheet.toPx(),
                // 広い画面では画面の角から離れているので、下の角も上と同じ 38
                bottomLeft = if (wide) MawaruTokens.Radius.sheet.toPx() else (bottomLeft + inset).toPx() - floating,
                bottomRight = if (wide) MawaruTokens.Radius.sheet.toPx() else (bottomRight + inset).toPx() - floating,
                display = if (wide) null else display,
                pad = if (detents) 0f else inset.toPx(),
                offset = floating,
            )
        },
        // 段のあるシートは iOS と同じく一番上までは行かず、ステータスバーの下に少し隙間を残して止まる
        // （シートを重ねたとき、奥へ下がった下のシートの頭がここにのぞく）。シートが動ける範囲の上端を「ステータスバー＋のぞき分」まで下げる
        modifier = (if (detents) Modifier.padding(top = with(density) { topGap.toDp() }) else Modifier.padding(start = inset, end = inset, bottom = inset))
            .then(if (!detents && tabletopTop != null) Modifier.padding(top = tabletopTop) else Modifier)
            .then(if (bookStart != null) Modifier.padding(start = bookStart) else Modifier)
            .then(
                if (wide) Modifier
                else Modifier.recedeSheet({ backdrop.coverOf(layer) }, top = { runCatching { state.requireOffset() }.getOrDefault(0f) }),
            )
            .onSizeChanged { sheetHeight = it.height },
        // 段のあるシートは上の空きを外側で取っているので、標準がシートの中に足すステータスバー分の余白は入れない
        // （入れると全画面でつまみの上が大きく空く）。下はナビゲーションバー分を中身の Column で取る
        contentWindowInsets = if (detents) { { WindowInsets(0) } } else { { BottomSheetDefaults.windowInsets } },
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
                dragToRelease.layout { m, c ->
                    val p = m.measure(c)
                    layout(p.width, area) { p.place(0, top - vPad) }
                },
            ) {
                BottomSheetDefaults.DragHandle(width = 36.dp, height = 5.dp, color = Mw.colors.grabber)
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

        // 段のあるシートでキーボードが出たら、iOS の medium → large と同じく全画面の段へ上げる。
        // 半分の段のままだと、上の検索欄や入力欄がキーボードの下に隠れる。キーボードが出始めた時点で動かし、
        // キーボードと一緒に上がる（閉じても全画面のまま。iOS と同じ）
        if (detents) {
            val keyboardComing = WindowInsets.imeAnimationTarget.getBottom(density) > 0
            LaunchedEffect(keyboardComing) {
                if (keyboardComing && state.currentValue != SheetValue.Expanded) runCatching { state.expand() }
            }
        }

        // 段のあるシートは、切り抜いた余白のぶん中身も内側へ寄せる（横だけ。高さは変えない）
        val sideGap = if (detents) inset * (1f - attach) else 0.dp
        Column(
            Modifier
                .then(if (detents) Modifier.fillMaxHeight() else Modifier)
                // シートを直接つかんだ動き（ヘッダーや、スクロールしない中身）は、離したときに iOS 式の慣性で段へ着地させる
                .then(dragToRelease)
                .padding(horizontal = sideGap)
                // 段のあるシートは中身をナビゲーションバー（ジェスチャーの帯）の裏まで広げる。下の余白は一覧が
                // sheetBottomPadding() で取るので、最後の項目までスクロールで届き、途中で切れて見えない（iOS と同じ）
                .then(if (detents) Modifier else Modifier.navigationBarsPadding())
                // 段のあるシートは中身の余白を標準に任せていない（contentWindowInsets が 0）ので、キーボードのぶんは
                // ここで空ける。一覧の最後や下の方の入力欄も、キーボードの上までスクロールで届く
                .then(if (detents) Modifier.windowInsetsPadding(WindowInsets.ime.only(WindowInsetsSides.Bottom)) else Modifier),
        ) {
            // ---- ヘッダー（固定）：iOS 26 のシートと同じ並べ方（MawaruSheetHeader） ----
            val onConfirm = confirm(nav.current)
            val customTrailing = trailing(nav.current)
            MawaruSheetHeader(
                title = title(nav.current),
                onNav = { if (nav.canPop) nav.pop() else close() },
                back = nav.canPop,
                forward = nav.forward,
                trailing = when {
                    customTrailing != null -> customTrailing
                    onConfirm != null -> {
                        {
                            // 確定は主ボタンの色（文字色の面）で目立たせる（iOS の色付きの ✓ に当たる）
                            SheetCircleButton(
                                onClick = {
                                    onConfirm.invoke()
                                    close() // 確定したら閉じる（標準の閉じる動き）
                                },
                                container = Mw.colors.ink,
                                content = Mw.colors.panel,
                            ) {
                                Icon(MawaruIcons.Check, contentDescription = stringResource(R.string.done), modifier = Modifier.size(MawaruTokens.Layout.iconButtonIcon))
                            }
                        }
                    }
                    else -> null
                },
            )

            // ---- 中身（シート内ページ） ----
            // 中のスクロールとシートの引っぱりの切り分け（下の SheetScrollSplit）
            val split = remember(state) {
                SheetScrollSplit(
                    atTop = { state.currentValue == SheetValue.Expanded && state.targetValue == SheetValue.Expanded },
                    release = release,
                )
            }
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
                        .then(if (detents) Modifier.fillMaxHeight() else Modifier.padding(bottom = MawaruTokens.Space.xl))
                        // 指を置くたびに「この動きはどちらのものか」を決め直す
                        .pointerInput(split) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                split.reset()
                            }
                        }
                        .nestedScroll(split),
                ) {
                    // シートの中では端の伸び（バウンス）を一切出さない（Kinari 2026-11-28）。中身はふつうにスクロールし、端では止まるだけ
                    CompositionLocalProvider(LocalOverscrollFactory provides null) { page(p) }
                }
            }
        }
    }
}


/**
 * シートの中のスクロールとシートの引っぱりを、1回の指の動きごとに切り分ける（iOS と同じ考え方）。
 * - 中身が一番上にあるときに下へ引き始めた → シートを動かす（下がる・閉じる）
 * - 中身をスクロールし始めた → その指の動きは最後まで中身のもの。途中で一番上に着いても、シートは引っぱらない
 *   （勢いで一番上に着いたときも、シートは下がらない）
 * - 端の伸び（バウンス）は出さない（中身の側で切っている）
 * 指を置くたびに [reset] で決め直す。
 */
@OptIn(ExperimentalMaterial3Api::class)
private class SheetScrollSplit(
    private val atTop: () -> Boolean,
    private val release: SheetRelease?,
) : NestedScrollConnection {
    private enum class Owner { None, Content, Sheet }
    private var owner = Owner.None

    fun reset() {
        owner = Owner.None
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (source != NestedScrollSource.UserInput) return Offset.Zero
        if (owner == Owner.None) {
            owner = when {
                consumed.y != 0f -> Owner.Content
                available.y > 0f -> Owner.Sheet
                else -> Owner.None
            }
        }
        // 中身の動きの途中で一番上に着いた：余った下向きの分はここで止めて、シートへ渡さない
        return if (owner == Owner.Content && available.y > 0f) Offset(0f, available.y) else Offset.Zero
    }

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
        // 中身の勢いが一番上で余っても、全開のシートは下げない
        if (owner == Owner.Content && available.y > 0f && atTop()) return Velocity(0f, available.y)
        val r = release ?: return Velocity.Zero // 取れないときは標準の動き（シート側）に任せる
        // 中身から上へ引き上げて離したときは、標準のシートが先に（外側の受け渡しで）段へ動かし始めている。
        // ここで勢い 0 で決め直すと、上へ払ったのに元の段（半分）へ戻されてしまうので任せる
        if (r.standardAnimating()) return Velocity.Zero
        // 中身の動き：シートが段に止まっていれば余った勢いは捨てる。途中なら勢いなしで近い段へ
        if (owner == Owner.Content) {
            if (!r.atAnchor()) r.fling(0f)
            return Velocity(0f, available.y)
        }
        // シートを引っぱった動き：離した勢いのまま iOS 式に着地させる（標準の「隣の段まで」の代わり）
        if (available.y == 0f && r.atAnchor()) return Velocity.Zero
        r.fling(available.y)
        return Velocity(0f, available.y)
    }
}

/** 段の決め方で「払った」とみなす速さ（Material 標準のシートと同じ 125dp/秒） */
private val SheetMinFling = 125.dp

/**
 * 離した速さから「このまま滑ったらどこまで行くか」を見積もる時間（秒）。
 * iOS のスクロールの標準の減速（1ms ごとに 0.998 倍）で止まるまでに進む距離＝速さ × 0.998 / (1 − 0.998) / 1000
 */
private const val SheetProjection = 0.998f / (1f - 0.998f) / 1000f

/**
 * 標準のシート（SheetState）が中に持っている「段つきドラッグ」の状態への窓口。
 * Material 3 の内部のもの（公開されていない）なので、名前で探した3つの操作だけを使う：
 * 今の位置、段の位置、指の動きぶん動かす（標準のシート自身も、中のスクロールからはこれで動かしている）。
 * 取れなければ null（標準の動きのまま）
 */
@OptIn(ExperimentalMaterial3Api::class)
private class SheetDrag(private val target: Any) {
    val offset: Float get() = Offset.invoke(target) as Float
    fun position(value: SheetValue): Float = PositionOf.invoke(Anchors.invoke(target), value) as Float
    fun dispatchRawDelta(delta: Float): Float = RawDelta.invoke(target, delta) as Float
    /** 標準のシートが自分で段へ動かしている途中か */
    val isAnimationRunning: Boolean get() = Running?.invoke(target) as? Boolean ?: false

    /** 今ある段（全画面・半分・閉じる）を位置つきで順に渡す */
    fun forEachAnchor(block: (SheetValue, Float) -> Unit) {
        for (v in SheetValue.entries) {
            val p = position(v)
            if (!p.isNaN()) block(v, p)
        }
    }

    companion object {
        private fun method(c: Class<*>, name: String, vararg args: Class<*>) =
            c.getMethod(name, *args).apply { isAccessible = true }

        @OptIn(ExperimentalMaterial3Api::class)
        private val Getter = runCatching {
            SheetState::class.java.declaredMethods.first {
                it.name.startsWith("getAnchoredDraggableState") && it.parameterCount == 0
            }.apply { isAccessible = true }
        }.getOrNull()
        private val StateClass = Getter?.returnType
        private val Offset = method(StateClass!!, "getOffset")
        private val Anchors = method(StateClass!!, "getAnchors")
        private val PositionOf = method(Anchors.returnType, "positionOf", Any::class.java)
        private val RawDelta = method(StateClass!!, "dispatchRawDelta", Float::class.javaPrimitiveType!!)
        private val Running = runCatching { method(StateClass!!, "isAnimationRunning") }.getOrNull()

        /** 名前で探せたか（Material の更新で変わったら false になり、標準の動きのまま） */
        val available: Boolean = runCatching { Getter != null && Offset != null }.getOrDefault(false)

        @OptIn(ExperimentalMaterial3Api::class)
        fun of(sheet: SheetState): SheetDrag? = runCatching { Getter!!.invoke(sheet)?.let { SheetDrag(it) } }.getOrNull()
    }
}

/** companion の初期化で失敗しても落ちないように確かめる */
private val SheetDragAvailable: Boolean = runCatching { SheetDrag.available }.getOrDefault(false)

/**
 * 指を離したときのシートの動き（iOS 式の慣性）。
 * - 行き先：払った（[minFlingPx] 以上）ら、その向きの次の段へ。離した速さから見積もった着地点がさらに先の段まで届いたときだけ、
 *   段を飛ばす（全画面から下へ払うとふつうは半分、かなり強く払ったときだけ一気に閉じる）。払っていなければ見積もりに近い段
 * - 着地：離した勢いをそのまま受け取るばね（揺れ戻しなし）。上端・下端は突き抜けない
 * 標準のシートの段（全画面・半分・閉じる）はそのまま使い、決め方と着地の動きだけを差し替える。
 * 着いたら標準の expand / partialExpand / hide を呼んで、シートの「今の段」も合わせる（その位置にいるので動きはない）。
 */
@OptIn(ExperimentalMaterial3Api::class)
private class SheetRelease(
    private val sheet: SheetState,
    private val minFlingPx: Float,
    private val onHidden: () -> Unit,
) {
    /** 今の段つきドラッグの状態（シートが表示されてから作られるので毎回取り出す） */
    val drag: SheetDrag? get() = SheetDrag.of(sheet)

    // 離したとき：その勢いのまま段へ着地させる
    suspend fun fling(velocity: Float) {
        val d = drag ?: return
        val from = runCatching { d.offset }.getOrNull() ?: return
        if (from.isNaN()) return
        val (value, target) = pick(d, from, velocity) ?: return
        var lo = Float.MAX_VALUE
        var hi = -Float.MAX_VALUE
        d.forEachAnchor { _, p -> lo = minOf(lo, p); hi = maxOf(hi, p) }
        if (from != target) {
            animate(from, target, velocity, spring(MawaruTokens.Spring.settleSheetDamping, MawaruTokens.Spring.settleSheetStiffness)) { v, _ ->
                d.dispatchRawDelta(v.coerceIn(lo, hi) - d.offset)
            }
        }
        when (value) {
            SheetValue.Expanded -> sheet.expand()
            SheetValue.PartiallyExpanded -> sheet.partialExpand()
            SheetValue.Hidden -> {
                runCatching { sheet.hide() }
                onHidden()
            }
        }
    }

    /** 標準のシートが段へ動かしている途中か（取れなければ false） */
    fun standardAnimating(): Boolean = runCatching { drag?.isAnimationRunning == true }.getOrDefault(false)

    fun atAnchor(): Boolean {
        val d = drag ?: return true
        val o = runCatching { d.offset }.getOrNull() ?: return true
        if (o.isNaN()) return true
        var on = false
        d.forEachAnchor { _, p -> if (abs(p - o) < 0.5f) on = true }
        return on
    }

    private fun pick(d: SheetDrag, from: Float, velocity: Float): Pair<SheetValue, Float>? {
        val projected = from + velocity * SheetProjection
        val all = mutableListOf<Pair<SheetValue, Float>>()
        d.forEachAnchor { value, p -> all += value to p }
        if (all.isEmpty()) return null
        val nearest = all.minBy { abs(it.second - projected) }
        if (abs(velocity) < minFlingPx) return nearest
        // 払ったとき：払った向きの次の段へ。その先の段へ飛ばすのは、見積もりがその段まで届いたときだけ
        // （全画面から下へ払うとふつうは半分で止まり、かなり強く払ったときだけ一気に閉じる）
        val down = velocity > 0f
        val ahead = all.filter { if (down) it.second > from + 0.5f else it.second < from - 0.5f }
            .sortedBy { abs(it.second - from) }
        if (ahead.isEmpty()) return nearest
        var target = ahead.first()
        for (next in ahead.drop(1)) {
            val reaches = if (down) projected >= next.second else projected <= next.second
            if (reaches) target = next else break
        }
        return target
    }
}
