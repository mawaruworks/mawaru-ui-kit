# MAWARU UI Kit

作業を始める前に `HANDOFF.md`（経緯・決めたこと・次にやること）と `spec/README.md`（共通ルール）を読む。
指の操作・小窓（PiP）・ビューア・キーボード・振動に触るときは、先に `spec/patterns/README.md`（決まり帳の目次）から合う項目を選んで読む。直したことは同じ項目に書き足す。

- 色・余白・角丸・動きの値は `tokens/tokens.json` だけを編集し、`node scripts/build-tokens.mjs` で各プラットフォーム用のコードを生成する。生成されたファイルは直接編集しない
- 画面側では Material の部品を直接使わず、`android/mawaru-ui/.../containers/` の共通の器を通す
- 部品（containers/・theme/・フォント・部品の文言）はライブラリ `android/mawaru-ui/` に置く。見本アプリ（`android/app/`）と、キットを submodule で参照するアプリ（Nook）の両方がこれを使うので、公開している関数の名前や引数を変えるときは使う側が壊れないか気をつける
- iOS 版は `ios/`（ios/README.md）。アイコンと文言は Android 版から `node scripts/build-ios.mjs` で作る。ビルドは GitHub Actions の `.github/workflows/ios.yml`
- Android のビルドは GitHub Actions（`.github/workflows/android-apk.yml`）で確認する。APK は Releases の `android-latest` に置かれる
- 説明はユーザーに合わせて日本語で、専門用語はかみくだく
