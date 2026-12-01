// iOS 版で使う生成ファイルを書き出す（Android 版と同じ元から作るので、両方が必ずそろう）。
//   1. アイコン：android/mawaru-ui/.../theme/*Icons.kt の Tabler の線のデータ → ios/Sources/MawaruUI/Generated/MawaruIcon.swift
//   2. 文言：android の strings.xml（英語・日本語）→ ライブラリの分は MawaruUI、見本アプリの分は App に
//      iOS だけの文言・言い方を変える文言は ios/App/ios-strings.json に書く（Android の文言の上に重なる）
// 使い方: node scripts/build-ios.mjs
import { readFileSync, writeFileSync, mkdirSync, readdirSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const root = join(dirname(fileURLToPath(import.meta.url)), "..");
const header = "// 生成ファイル。直接編集せず node scripts/build-ios.mjs を実行する（元は Android 版のアイコンと strings.xml）。";
const write = (p, s) => { mkdirSync(dirname(join(root, p)), { recursive: true }); writeFileSync(join(root, p), s); console.log("wrote", p); };
const lowerFirst = (s) => s[0].toLowerCase() + s.slice(1);
const swiftString = (s) => JSON.stringify(s); // JSON の文字列は Swift の文字列としてもそのまま使える（\u{...} を除く）

// ---------- 1. アイコン ----------
{
  const dir = "android/mawaru-ui/src/main/java/works/mawaru/uikit/theme";
  const icons = [];
  for (const f of readdirSync(join(root, dir)).filter((f) => f.endsWith("Icons.kt")).sort()) {
    const src = readFileSync(join(root, dir, f), "utf8");
    const re = /\b(line|solid|formLine|pickerLine)\("([A-Za-z0-9]+)",\s*"([^"]+)"(,\s*autoMirror\s*=\s*true)?\)/g;
    for (const m of src.matchAll(re)) icons.push({ name: m[2], filled: m[1] === "solid", path: m[3], mirror: !!m[4] });
  }
  const seen = new Set();
  const list = icons.filter((i) => !seen.has(i.name) && seen.add(i.name)).sort((a, b) => a.name.localeCompare(b.name));
  const L = [header, "import Foundation", "",
    "/// Tabler Icons 3.53.0（MIT）。Android 版の MawaruIcons と同じ線のデータ。24 の座標で、線の太さは MawaruIconView.stroke（1.75）",
    "public enum MawaruIcon: String, CaseIterable, Sendable {"];
  for (const i of list) L.push(`    case ${lowerFirst(i.name)}`);
  L.push("", "    /// SVG のパスのデータ", "    public var pathData: String {", "        switch self {");
  for (const i of list) L.push(`        case .${lowerFirst(i.name)}: ${swiftString(i.path)}`);
  L.push("        }", "    }", "", "    /// true なら塗りで描く（選んでいるタブの字形）。false なら線", "    public var isFilled: Bool {", "        switch self {");
  const filled = list.filter((i) => i.filled);
  if (filled.length) L.push(`        case ${filled.map((i) => "." + lowerFirst(i.name)).join(", ")}: true`);
  L.push("        default: false", "        }", "    }", "", "    /// 右から左に書く言語で左右を反転するもの（矢印など）", "    public var autoMirror: Bool {", "        switch self {");
  const mirrored = list.filter((i) => i.mirror);
  if (mirrored.length) L.push(`        case ${mirrored.map((i) => "." + lowerFirst(i.name)).join(", ")}: true`);
  L.push("        default: false", "        }", "    }", "}", "");
  write("ios/Sources/MawaruUI/Generated/MawaruIcon.swift", L.join("\n"));
}

// ---------- 2. 文言 ----------
function readStrings(p) {
  const out = {};
  let xml;
  try { xml = readFileSync(join(root, p), "utf8"); } catch { return out; }
  const unescape = (s) => s
    .replace(/<!\[CDATA\[([\s\S]*?)\]\]>/g, "$1")
    .replace(/\\'/g, "'").replace(/\\"/g, '"').replace(/\\n/g, "\n").replace(/\\@/g, "@").replace(/\\\?/g, "?")
    .replace(/&lt;/g, "<").replace(/&gt;/g, ">").replace(/&quot;/g, '"').replace(/&apos;/g, "'").replace(/&amp;/g, "&");
  for (const m of xml.matchAll(/<string\s+name="([^"]+)"[^>]*>([\s\S]*?)<\/string>/g)) {
    let v = unescape(m[2].trim().replace(/^"([\s\S]*)"$/, "$1"));
    // Android の %1$s・%1$d を Swift の String(format:) の形 %1$@・%1$ld に
    v = v.replace(/%(\d+\$)?s/g, (_, n) => `%${n ?? ""}@`);
    // %d は Swift の Int（64 ビット）を受けるので %ld に
    v = v.replace(/%(\d+\$)?d/g, (_, n) => `%${n ?? ""}ld`);
    out[m[1]] = v;
  }
  return out;
}

function stringsFile(target, typeName, base, overrides) {
  const extra = overrides ? JSON.parse(readFileSync(join(root, overrides), "utf8")) : { en: {}, ja: {} };
  const en = { ...readStrings(`${base}/values/strings.xml`), ...extra.en };
  const ja = { ...readStrings(`${base}/values-ja/strings.xml`), ...extra.ja };
  const L = [header, "", `/// 英語（既定）と日本語の文言。キーは Android の strings.xml の name と同じ`, `public enum ${typeName} {`, "    public static let en: [String: String] = ["];
  for (const [k, v] of Object.entries(en).sort()) L.push(`        ${swiftString(k)}: ${swiftString(v)},`);
  L.push("    ]", "    public static let ja: [String: String] = [");
  for (const [k, v] of Object.entries(ja).sort()) L.push(`        ${swiftString(k)}: ${swiftString(v)},`);
  L.push("    ]", "}", "");
  write(target, L.join("\n"));
}
stringsFile("ios/Sources/MawaruUI/Generated/KitStrings.swift", "KitStrings", "android/mawaru-ui/src/main/res");
stringsFile("ios/App/MawaruKit/Generated/AppStrings.swift", "AppStrings", "android/app/src/main/res", "ios/App/ios-strings.json");
