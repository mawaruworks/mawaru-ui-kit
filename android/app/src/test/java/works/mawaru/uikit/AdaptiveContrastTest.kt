package works.mawaru.uikit

import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.junit.runner.RunWith

/*
 * 画面の大きさごとの検査（spec 4）。ContrastTest と同じく、描いた画面の文字のコントラストを調べ、
 * build/contrast/ に PNG を残す（CI の成果物 contrast-screens で、6 つの大きさの見た目をまとめて見られる）。
 * 大きさは端末の公開仕様からの概算（dp）。
 */

private fun both(scenes: List<String>): List<Array<Any>> = scenes.flatMap { listOf(arrayOf<Any>(it, false), arrayOf<Any>(it, true)) }

/** スマホの横向き（Pixel 9 Pro を横に）：幅は Expanded、高さは低い → レール、見出しは最初から小さく */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w915dp-h412dp-xxhdpi")
class ContrastLandscapeTest(scene: String, dark: Boolean) : ContrastTest(scene, dark) {
    override val sizeTag = "landscape-"
    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}-{1}")
        fun params(): List<Array<Any>> = both(listOf("home", "b-screen-sizes", "page"))
    }
}

/** Flip の外画面：幅も高さも小さい → 下のバー、見出しは最初から小さく */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h380dp-xxhdpi")
class ContrastFlipCoverTest(scene: String, dark: Boolean) : ContrastTest(scene, dark) {
    override val sizeTag = "flipcover-"
    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}-{1}")
        fun params(): List<Array<Any>> = both(listOf("home", "b-screen-sizes"))
    }
}

/** 縦折りの内側（Pixel 9 Pro Fold・Galaxy Z Fold を開いた状態）：Medium → レール、一覧と中身の2枚 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w790dp-h820dp-xhdpi")
class ContrastFoldTest(scene: String, dark: Boolean) : ContrastTest(scene, dark) {
    override val sizeTag = "fold-"
    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}-{1}")
        fun params(): List<Array<Any>> = both(listOf("home", "b-screen-sizes", "sheet", "dialog", "editor"))
    }
}

/** タブレットの横向き：Large → サイドバー、一覧と中身の2枚 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w1280dp-h800dp-xhdpi")
class ContrastTabletTest(scene: String, dark: Boolean) : ContrastTest(scene, dark) {
    override val sizeTag = "tablet-"
    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}-{1}")
        fun params(): List<Array<Any>> = both(listOf("home", "b-screen-sizes", "sheet"))
    }
}
