# MAWARU UI Kit — iOS（SwiftUI）

Android 版（`android/`）と同じ構成の iOS 版。作り方と段階の案：https://claude.ai/artifact/DbFdbVNYRYC7ArLzAKhdpS

```
ios/
  Package.swift            ライブラリ MawaruUI（Swift Package。キットを使うアプリはこれを読み込む）
  Sources/MawaruUI/
    MawaruTokens.swift     生成（node scripts/build-tokens.mjs）。色・角・余白・文字の段・寸法・バネ・影
    Generated/             生成（node scripts/build-ios.mjs）。Tabler のアイコンと部品の文言（Android と同じ元から）
    Theme/                 フォント・文字の段・色（Mw）・アイコン・影・触覚
    Containers/            器（面の2層・ドック・…）
    Components/            部品（一覧の行・…）
    Resources/Fonts/       Allo・まわるサンズ（まる）
  App/
    project.yml            見本アプリの Xcode プロジェクトの設計図（XcodeGen）
    ios-strings.json       iOS だけの文言・言い方を変える文言（Android の文言の上に重なる）
    MawaruKit/             見本アプリ（4つのタブ・分類ツリー・設定）
    MawaruKitUITests/      画面をライト・ダーク × 英語・日本語で撮るテスト
```

## 決まり
- 値は `tokens/tokens.json` だけを編集する。アイコンと文言は Android 版の `*Icons.kt` と `strings.xml` から作るので、Android に足せば iOS にも入る
- 見た目（色・角・余白・文字・アイコン・キット独自の部品）はキットのまま。動き・戻る・シート・メニュー・アラート・標準の操作部品・触覚は iOS 標準（Android 版が M3 標準に合わせたのと同じ考え方）
- 文字は `.mawaruFont(.body)` のように段で指定する。行の高さは lineSpacing で行と行のあいだにだけ足す（spec 5.8 の Center＋Trim.Both と同じ）。padding で字の位置をずらさない
- アイコンは `MawaruIconView(.search)`。SF Symbols は使わない

## 手元（Mac）で動かす
```
brew install xcodegen
cd ios/App && xcodegen && open MawaruKit.xcodeproj
```
Xcode で Signing の Team に自分の Apple ID を選び、iPhone をつないで ▶。

## CI
`.github/workflows/ios.yml`：生成ファイルがそろっているか → ライブラリのテスト → 見本アプリのビルドと画面の撮影（成果物 `ios-screens`）。
