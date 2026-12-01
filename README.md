# MAWARU UI Kit

まわるワークスの UI キット。**1つの決まりを、Web / Android / iOS で実装する。**

```
tokens/    色・文字・余白・角丸・動き（ここだけを編集する）
spec/      器や骨格のルール（プラットフォーム共通）
scripts/   tokens.json から各プラットフォーム用のコードを書き出す
web/       Web 版（見本ページを兼ねる）
android/   Android 版（Jetpack Compose）
ios/       iOS 版（SwiftUI・作っているところ。ios/README.md）
```

## トークンを変えたら
```
node scripts/build-tokens.mjs
```
`web/tokens.css`、`android/.../MawaruTokens.kt`、`ios/.../MawaruTokens.swift` が書き換わります。
iOS のアイコンと文言は `node scripts/build-ios.mjs`（Android の `*Icons.kt` と `strings.xml` から作る）。

## Android の APK
main に push すると GitHub Actions がビルドし、Releases の「Android 最新ビルド」に `mawaru-ui-kit.apk` を置きます。
スマホでそのファイルを開けばインストールできます（初回は「提供元不明のアプリ」を許可）。

## いまの段階
- 共通ルール：[spec/README.md](spec/README.md)（面の2層構造、遷移の優先順位、器）
- Web / Android：画面の器の見本
