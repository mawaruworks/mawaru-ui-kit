package works.mawaru.uikit.containers

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.map
import works.mawaru.uikit.theme.MawaruTokens

/*
 * 画面の大きさと折れ方（spec 8「画面の大きさへの対応」）。
 *
 * 骨組みは「端末の種類」ではなく「今のウィンドウの幅と高さ」と「折れ方」で決める。
 * 画面分割・デスクトップ表示・iPad の Stage Manager のように窓の大きさが途中で変わっても、同じ規則で決まる。
 *
 *   幅のクラス（Material 3 と同じ線）：600 未満 Compact / 840 未満 Medium / 1200 未満 Expanded / 1600 未満 Large / それ以上 Extra-large
 *   キットが独自に使う線：
 *     600  … ナビがドック → レール。シートが広い画面の形（中央・奥は縮めない）になる
 *     720  … 一覧と中身を横に2枚並べる（Pixel の設定アプリが Fold の内側で2枚になるのに合わせる。Material の初期値は 840）
 *     1200 … レールがサイドバーになり、ドロワーの中身を常に出す（iPad のサイドバー）
 *   高さ 480 未満（スマホの横向き・Flip の外画面・テーブルトップの半分）は「低い」扱い。大きい見出しを最初から縮めておく
 */

enum class WidthClass { Compact, Medium, Expanded, Large, ExtraLarge }

/** ナビの形：下のドック / 左のレール / 左のサイドバー */
enum class NavKind { Dock, Rail, Sidebar }

/** 折れ方：平ら / テーブルトップ（折れ目が横、半開き） / ブック（折れ目が縦、半開き） */
enum class Posture { Flat, Tabletop, Book }

/**
 * 折れ目。[bounds] はウィンドウの左上からの位置（dp）。
 * 平らに開いた Pixel Fold のように見えない折れ目は bounds の幅が 0 で、[separating] も false。
 */
@Immutable
data class Hinge(
    val bounds: DpRect,
    /** true：折れ目が縦（左右に分かれる）。false：横（上下に分かれる） */
    val vertical: Boolean,
    /** 画面が2つに分かれて見える（半開き、または物理的な隙間がある） */
    val separating: Boolean,
    /** 半開き（テーブルトップ・ブック） */
    val halfOpened: Boolean,
    /** 折れ目の部分が物理的に隠れる（2画面の端末など） */
    val occludes: Boolean,
)

@Immutable
data class MawaruWindow(
    val width: Dp,
    val height: Dp,
    val hinge: Hinge? = null,
) {
    private val L get() = MawaruTokens.Layout

    val widthClass: WidthClass
        get() = when {
            width < L.bpMedium -> WidthClass.Compact
            width < L.bpExpanded -> WidthClass.Medium
            width < L.bpLarge -> WidthClass.Expanded
            width < L.bpExtraLarge -> WidthClass.Large
            else -> WidthClass.ExtraLarge
        }

    /** スマホの幅（600 未満）。シートの iOS 寄りの形と、奥のもの（重ねたときの下のシート・ドロワーの後ろのページ）が縮む動きはこのときだけ */
    val compact: Boolean get() = width < L.bpMedium

    /** 高さが低い（480 未満） */
    val low: Boolean get() = height < L.bpLowHeight

    val nav: NavKind
        get() = when {
            width >= L.bpLarge -> NavKind.Sidebar
            width >= L.bpMedium -> NavKind.Rail
            else -> NavKind.Dock
        }

    val posture: Posture
        get() {
            val h = hinge
            return when {
                h == null || !h.halfOpened -> Posture.Flat
                h.vertical -> Posture.Book
                else -> Posture.Tabletop
            }
        }

    /** 避けなければいけない折れ目（半開き、または物理的に隠れる）。平らな Pixel Fold では null */
    val avoid: Hinge? get() = hinge?.takeIf { it.separating || it.occludes }

    /** 一覧と中身を横に2枚並べるか（720 以上、または縦の折れ目で画面が分かれているとき） */
    val twoPane: Boolean get() = width >= L.bpTwoPane || (avoid?.vertical == true)

    /** テーブルトップのときの折れ目（上が「見る」、下が「触る」） */
    val tabletop: Hinge? get() = avoid?.takeIf { !it.vertical }

    /** ブックのときの縦の折れ目 */
    val book: Hinge? get() = avoid?.takeIf { it.vertical }
}

/** いまの窓。アプリのいちばん外（MainActivity）で [ProvideMawaruWindow] が入れる */
val LocalMawaruWindow = compositionLocalOf { MawaruWindow(412.dp, 915.dp) }

/**
 * 窓の大きさと折れ方を測って、中身に配る。
 * [hinge] を渡すとそれを使う（プレビューと検査で、折れ目のある端末を作るため）。渡さなければ端末の WindowManager から読む。
 */
@Composable
fun ProvideMawaruWindow(
    hinge: Hinge? = null,
    fakeHinge: Boolean = false,
    content: @Composable () -> Unit,
) {
    val real = if (fakeHinge) null else rememberHinge()
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val win = MawaruWindow(maxWidth, maxHeight, if (fakeHinge) hinge else real)
        CompositionLocalProvider(LocalMawaruWindow provides win) { content() }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/** 端末の折れ目（Jetpack WindowManager の FoldingFeature）。折りたためない端末では null */
@Composable
private fun rememberHinge(): Hinge? {
    val activity = LocalContext.current.findActivity()
    val density = LocalDensity.current
    val flow: Flow<Hinge?> = remember(activity, density) {
        if (activity == null) return@remember emptyFlow()
        runCatching {
            WindowInfoTracker.getOrCreate(activity).windowLayoutInfo(activity).map { info ->
                val f = info.displayFeatures.filterIsInstance<FoldingFeature>().firstOrNull() ?: return@map null
                val b = f.bounds
                with(density) {
                    Hinge(
                        bounds = DpRect(b.left.toDp(), b.top.toDp(), b.right.toDp(), b.bottom.toDp()),
                        vertical = f.orientation == FoldingFeature.Orientation.VERTICAL,
                        separating = f.isSeparating,
                        halfOpened = f.state == FoldingFeature.State.HALF_OPENED,
                        occludes = f.occlusionType == FoldingFeature.OcclusionType.FULL,
                    )
                }
            }.catch { emit(null) }
        }.getOrElse { emptyFlow() }
    }
    val hinge by flow.collectAsState(initial = null)
    return hinge
}
