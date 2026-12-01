// 色の組み合わせの検査：文字の色と面の色のコントラスト（WCAG）が足りなければ失敗する。
// ライト・ダークの両方で調べる。使い方: node scripts/check-contrast.mjs
import { readFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const root = join(dirname(fileURLToPath(import.meta.url)), "..");
const c = JSON.parse(readFileSync(join(root, "tokens/tokens.json"), "utf8")).color;

const lum = (hex) => {
  const n = parseInt(hex.slice(1), 16);
  const ch = [(n >> 16) & 255, (n >> 8) & 255, n & 255].map((v) => {
    v /= 255;
    return v <= 0.03928 ? v / 12.92 : ((v + 0.055) / 1.055) ** 2.4;
  });
  return 0.2126 * ch[0] + 0.7152 * ch[1] + 0.0722 * ch[2];
};
const ratio = (a, b) => {
  const [x, y] = [lum(a), lum(b)].sort((p, q) => q - p);
  return (x + 0.05) / (y + 0.05);
};

// [文字, 面, 最低限の比]。4.5 = 普通の文字、3 = 大きい文字・アイコン・無効でない部品
const surfaces = ["frame", "panel", "card", "raised", "fill"];
const rules = [
  ...surfaces.flatMap((s) => [["ink", s, 4.5], ["inkSub", s, 4.5]]),
  ...["frame", "panel", "card", "raised"].map((s) => ["accent", s, 3]),
  ...["frame", "panel", "card", "raised"].map((s) => ["danger", s, 4.5]), // 「削除」など文字で使う
  ["onInverse", "inverse", 4.5],
  ["inverseAccent", "inverse", 4.5],
  ["panel", "ink", 4.5], // 主ボタン（黒地に白）・選んだチップ
  ["panel", "accent", 4.5], // バッジの数字（青地に白）
  ["ink", "thumb", 4.5], // 切り替えタブの選んだところの文字
  ["inkSub", "panel", 3], // 空の状態の大きいアイコン
  ["ink", "track", 4.5], // 行のスワイプの、境目の手前の操作名（灰色の面に文字色）
  ["panel", "danger", 4.5], // 行のスワイプで出る「削除」（赤地に白）
  ["ink", "field", 4.5], // 入力欄の文字
  ["inkSub", "field", 4.5], // 入力欄の見出しの代わりの薄い字・虫めがね
  ["accent", "field", 3], // 入力欄の選択中の枠（アクセントの細い枠と塗りの見分け）
  ["danger", "field", 3], // 入力欄のエラーの枠
  ["ink", "track", 3], // スライダー：つまみ（文字色）と溝の見分け
  // 浮かぶドック：選んでいないアイコン（inkSub on fill）・印の上のアイコン（panel on ink）・操作ボタン（ink on card）は上で検査ずみ
  ["ink", "fill", 3], // 浮かぶドック：選んだタブの丸い印とカプセルの見分け
];

let failed = 0;
for (const mode of ["light", "dark"]) {
  for (const [fg, bg, min] of rules) {
    const r = ratio(c[fg][mode], c[bg][mode]);
    const ok = r >= min;
    if (!ok) failed++;
    console.log(`${ok ? "ok  " : "FAIL"} ${mode.padEnd(5)} ${fg} on ${bg}: ${r.toFixed(2)} (>= ${min})`);
  }
}
// 浮かぶドックのカプセル（fill）が中身の地（panel）に埋もれないか。影も枠線もないので塗りの差だけで見せる
for (const mode of ["light", "dark"]) {
  const r = ratio(c.fill[mode], c.panel[mode]);
  const ok = r >= 1.08;
  if (!ok) failed++;
  console.log(`${ok ? "ok  " : "FAIL"} ${mode.padEnd(5)} fill (floating dock) vs panel: ${r.toFixed(2)} (>= 1.08)`);
}
// 入力欄の塗りが、置かれる面（地・シート・カード）に埋もれないか（枠線を使わないので、塗りの差だけで見分ける）
for (const mode of ["light", "dark"]) {
  for (const bg of ["frame", "panel", "raised"]) {
    const r = ratio(c.field[mode], c[bg][mode]);
    const ok = r >= 1.08;
    if (!ok) failed++;
    console.log(`${ok ? "ok  " : "FAIL"} ${mode.padEnd(5)} field vs ${bg}: ${r.toFixed(2)} (>= 1.08)`);
  }
}
if (failed) {
  console.error(`\n${failed} 件の組み合わせでコントラストが足りません。tokens/tokens.json を直してください。`);
  process.exit(1);
}
