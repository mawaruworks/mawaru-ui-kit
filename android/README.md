# MAWARU UI Kit — Android（Jetpack Compose）

## 開き方
Android Studio で `android/` フォルダを Open → ▶ Run。

## 構成
```
theme/MawaruTokens.kt   tokens.json から自動生成（直接編集しない）
theme/Theme.kt          Material 3 の色・文字・角丸をまわる用に上書き、MawaruMotion（バネ）
containers/Frame.kt     面の2層構造（frame + panel）と上部バー
containers/Sheet.kt     ボトムシート（シート内ページ・固定ヘッダー）
containers/Drawer.kt    画面ごと押し出すドロワー
containers/Dock.kt      入力欄＋タブの下部ドック、状態の札、青い点
containers/Overlays.kt  ダイアログ・メニュー・取り消し札
ui/                     見本アプリの画面
```

ルールは [../spec/README.md](../spec/README.md)。
