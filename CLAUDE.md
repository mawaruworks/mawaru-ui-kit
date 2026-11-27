# MAWARU UI Kit

作業を始める前に `HANDOFF.md`（経緯・決めたこと・次にやること）と `spec/README.md`（共通ルール）を読む。

- 色・余白・角丸・動きの値は `tokens/tokens.json` だけを編集し、`node scripts/build-tokens.mjs` で各プラットフォーム用のコードを生成する。生成されたファイルは直接編集しない
- 画面側では Material の部品を直接使わず、`android/.../containers/` の共通の器を通す
- Android のビルドは GitHub Actions（`.github/workflows/android-apk.yml`）で確認する。APK は Releases の `android-latest` に置かれる
- 説明はユーザーに合わせて日本語で、専門用語はかみくだく
