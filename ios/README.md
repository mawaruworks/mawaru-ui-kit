# MAWARU UI Kit — iOS（SwiftUI）

Android 版（`android/`）と同じ分類ツリーの見本を持つ iOS 版。**骨組みと部品は iOS 26 の標準（Liquid Glass）をそのまま使い、自前の器はほぼ作らない**（2026-11-30 Kinari の方針）。iOS 26 以上。

```
ios/
  Package.swift            ライブラリ MawaruUI（Swift Package。キットを使うアプリはこれを読み込む）
  Sources/MawaruUI/
    MawaruTokens.swift     生成（node scripts/build-tokens.mjs）。色・角・余白・文字の段・寸法・バネ・影
    Generated/             生成（node scripts/build-ios.mjs）。Tabler のアイコンと部品の文言（Android と同じ元から）
    Theme/                 フォント・文字の段・色（Mw）・アイコン
    Native/                標準の部品にキットを渡すつなぎ（アイコンを画像に・バーの文字をキットのフォントに）と、唯一の自前の器の取り消し札
    Resources/Fonts/       Allo・まわるサンズ（まる）
  App/
    project.yml            見本アプリの Xcode プロジェクトの設計図（XcodeGen）
    ios-strings.json       iOS だけの文言・言い方を変える文言（Android の文言の上に重なる）
    MawaruKit/             見本アプリ（4つのタブ・分類ツリー・設定）
    MawaruKitUITests/      画面をライト・ダーク × 英語・日本語で撮るテスト
```

## 決まり
- 値は `tokens/tokens.json` だけを編集する。アイコンと文言は Android 版の `*Icons.kt` と `strings.xml` から作るので、Android に足せば iOS にも入る
- 骨組みは iOS 標準：TabView（検索タブつき、スクロールで小さくなる）、NavigationStack（大きいタイトル・ツールバー）、`.searchable`、List、`.sheet`＋ツールバーのガラスの ×／✓（`Button(role: .close / .confirm)`）、Menu、`.alert`、`.confirmationDialog`、Toggle・Picker など。面・ガラス・動き・触覚は OS に任せ、自前で似せない
- キットから持ち込むのは色（Mw）・フォント（`.mawaruFont`、バーの文字は `MawaruNavigationFonts`）・アイコン（標準の部品には `MawaruIcon.image`）だけ
- iOS に標準がないものは基本作らない：ドロワー・浮かぶドックは出さない（iPad は将来サイドバー）。例外は取り消し札（`UndoCenter`、ガラスの面）
- 文字は `.mawaruFont(.body)` のように段で指定する。行の高さは lineSpacing で行と行のあいだにだけ足す（spec 5.8 の Center＋Trim.Both と同じ）。padding で字の位置をずらさない
- タブの絵は、ラベルに線の絵、`.mawaruTabSelectedImages([...], selection:)` に塗りの絵を渡す。標準のタブバーがレンズの中に塗り、外に線を描くので、なぞっているあいだレンズにかかった部分だけ塗りになる（2026-12-24 Kinari）。選んでいるかで絵を1枚ずつ差し替えると、これが出ない
- メニューは標準（ボタンから開く `Menu`、長押しの `.contextMenu`）。ボタンがそのままメニューに広がる iOS 26 の動きを残すため。字は標準の字（まわるのフォントにはできない）、アイコンはまわるのものを渡す。自作のガラスのメニュー（`.glassContextMenu`）は、チャットの吹き出しの長押し（絵文字の帯つき）だけに使い、字は標準と同じシステムの字・ふつうの太さ（Kinari 2026-12-24）。画面の外側に `.glassMenuHost()` が要る
- アイコンは `MawaruIconView(.search)`（標準の部品に渡すときは `MawaruIcon.search.image`）。SF Symbols は使わない（検索タブなど OS が自分で出すものは除く）

## 手元（Mac）で動かす
```
brew install xcodegen
cd ios/App && xcodegen && open MawaruKit.xcodeproj
```
Xcode で Signing の Team に自分の Apple ID を選び、iPhone をつないで ▶。

## CI
`.github/workflows/ios.yml`（macOS 26・Xcode 26）：生成ファイルがそろっているか → ライブラリのテスト → 見本アプリのビルドと画面の撮影。画面は枝 `ci/ios-screens` にも置く（`git fetch --depth 1 origin ci/ios-screens`）。
