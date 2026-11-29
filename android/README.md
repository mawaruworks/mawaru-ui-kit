# MAWARU UI Kit — Android（Jetpack Compose）

## 開き方
Android Studio で `android/` フォルダを Open → ▶ Run。

## 構成
`mawaru-ui/` が部品のライブラリ、`app/` はそれを使う見本アプリです。

```
mawaru-ui/              部品のライブラリ（ほかのアプリはここを参照する）
theme/MawaruTokens.kt   tokens.json から自動生成（直接編集しない）
theme/Theme.kt          Material 3 の色・文字・角丸をまわる用に上書き、MawaruMotion（バネ）
containers/Frame.kt     面の2層構造（frame + panel）と上部バー
containers/Sheet.kt     ボトムシート（シート内ページ・固定ヘッダー）
containers/Drawer.kt    画面ごと押し出すドロワー
containers/Dock.kt      入力欄＋タブの下部ドック、状態の札、青い点
containers/Overlays.kt  ダイアログ・メニュー・取り消し札
app/.../ui/             見本アプリの画面
```
`theme/`・`containers/`・`ui/Common.kt`（一覧の行・上部バーのボタン）・`ui/Pickers.kt`（選ぶ部品）は `mawaru-ui/src/main/java/works/mawaru/uikit/` の下にあります。

## ほかのアプリから使う
キットのリポジトリを git submodule として入れ、`settings.gradle.kts` にライブラリだけを足します（Nook の native/ がこの形）。

```kotlin
// settings.gradle.kts（submodule を mawaru-ui-kit/ に置いた場合）
include(":mawaru-ui")
project(":mawaru-ui").projectDir = file("mawaru-ui-kit/android/mawaru-ui")
```
```kotlin
// アプリの build.gradle.kts
dependencies { implementation(project(":mawaru-ui")) }
```
- ルートの `build.gradle.kts` に `id("com.android.library") version "…" apply false` が要ります。AGP 9（Kotlin 内蔵）でも AGP 8 でも動きます
- 色を差し替えるときは `MawaruTheme(customize = { copy(accent = 利用者の色) })`
- 文字は `MaterialTheme.typography` から `.copy()` して使う。自前の TextStyle を組むなら `MawaruFonts.sansStyle(…)` か、lineHeight と一緒に `lineHeightStyle = MawaruFonts.lineHeightStyle` を渡す（付けないと日本語が 1px ほど下がって見える。詳しくは spec 5.8）
- キットを直したら、使う側は submodule を進めるだけ（Dependabot に任せられる）

ルールは [../spec/README.md](../spec/README.md)。
