// tokens/tokens.json から Web(CSS) / Android(Kotlin) / iOS(Swift) のトークンを書き出す。
// 使い方: node scripts/build-tokens.mjs
import { readFileSync, writeFileSync, mkdirSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

/** layout のうち、長さではなく割合の値（単位を付けない） */
const RATIO = new Set(["drawerPush", "backdropScale"]);

const root = join(dirname(fileURLToPath(import.meta.url)), "..");
const t = JSON.parse(readFileSync(join(root, "tokens/tokens.json"), "utf8"));
const clean = (o) => Object.entries(o).filter(([k]) => !k.startsWith("$"));
const kebab = (s) => s.replace(/[A-Z]/g, (m) => "-" + m.toLowerCase());
const cap = (s) => s[0].toUpperCase() + s.slice(1);
const header = "生成ファイル。直接編集せず tokens/tokens.json を編集して node scripts/build-tokens.mjs を実行する。";
const write = (p, s) => { mkdirSync(dirname(join(root, p)), { recursive: true }); writeFileSync(join(root, p), s); console.log("wrote", p); };

// ---------- Web ----------
{
  const L = [`/* ${header} */`, ":root {", "  color-scheme: light dark;"];
  for (const [k, v] of clean(t.color)) L.push(`  --mw-${kebab(k)}: light-dark(${v.light}, ${v.dark});`);
  L.push(`  --mw-scrim: ${t.scrim.color};`);
  L.push(`  --mw-scrim-opacity: ${t.scrim.opacity.light};`);
  for (const [k, v] of clean(t.radius)) L.push(`  --mw-radius-${k}: ${v}px;`);
  for (const [k, v] of clean(t.space)) L.push(`  --mw-space-${k}: ${v}px;`);
  for (const [k, v] of clean(t.type)) L.push(`  --mw-type-${k}: ${v.weight} ${v.size}px/${v.line}px var(--mw-font);`);
  for (const [k, v] of clean(t.layout)) L.push(`  --mw-${kebab(k)}: ${RATIO.has(k) ? v : v + "px"};`);
  const shadows = (mode) => clean(t.shadow).map(([k, v]) =>
    `--mw-shadow-${k}: ${v.layers.map((l) => `0 ${l.y}px ${l.blur}px ${l.spread}px rgb(0 0 0 / ${l.opacity[mode]})`).join(", ")};`).join(" ");
  for (const [k, v] of clean(t.shadow)) L.push(`  --mw-shadow-${k}: ${v.layers.map((l) => `0 ${l.y}px ${l.blur}px ${l.spread}px rgb(0 0 0 / ${l.opacity.light})`).join(", ")};`);
  L.push(`  --mw-font: "Noto Sans JP", system-ui, sans-serif;`, "}");
  L.push(`@media (prefers-color-scheme: dark) { :root { --mw-scrim-opacity: ${t.scrim.opacity.dark}; ${shadows("dark")} } }`);
  L.push(`:root[data-theme=light] { color-scheme: light; --mw-scrim-opacity: ${t.scrim.opacity.light}; ${shadows("light")} }`);
  L.push(`:root[data-theme=dark] { color-scheme: dark; --mw-scrim-opacity: ${t.scrim.opacity.dark}; ${shadows("dark")} }`);
  write("web/tokens.css", L.join("\n") + "\n");
  // JS 側（バネ）
  write("web/tokens.motion.js", `// ${header}\nexport const motion = ${JSON.stringify(t.motion, (k, v) => (k.startsWith("$") ? undefined : v), 2)};\n`);
}

// ---------- Android ----------
{
  const hex = (h) => "0xFF" + h.slice(1).toUpperCase();
  const L = [`// ${header}`, "package works.mawaru.uikit.theme", "",
    "import androidx.compose.ui.graphics.Color", "import androidx.compose.ui.unit.Dp", "import androidx.compose.ui.unit.dp", "import androidx.compose.ui.unit.sp", "",
    "object MawaruTokens {"];
  L.push("    object Light {");
  for (const [k, v] of clean(t.color)) L.push(`        val ${k} = Color(${hex(v.light)})`);
  L.push("    }", "    object Dark {");
  for (const [k, v] of clean(t.color)) L.push(`        val ${k} = Color(${hex(v.dark)})`);
  L.push("    }");
  L.push(`    val scrim = Color(${hex(t.scrim.color)})`);
  L.push(`    const val scrimOpacityLight = ${t.scrim.opacity.light}f`, `    const val scrimOpacityDark = ${t.scrim.opacity.dark}f`);
  L.push("    object Radius {");
  for (const [k, v] of clean(t.radius)) L.push(`        val ${k} = ${v}.dp`);
  L.push("    }", "    object Space {");
  for (const [k, v] of clean(t.space)) L.push(`        val ${k} = ${v}.dp`);
  L.push("    }", "    object Type {");
  for (const [k, v] of clean(t.type)) L.push(`        val ${k}Size = ${v.size}.sp`, `        val ${k}Line = ${v.line}.sp`, `        const val ${k}Weight = ${v.weight}`);
  L.push("    }", "    object Spring {");
  for (const [g, set] of clean(t.motion)) for (const [s, v] of clean(set)) {
    const n = g + cap(s);
    L.push(`        const val ${n}Damping = ${v.damping.toFixed(1)}f`, `        const val ${n}Stiffness = ${v.stiffness}f`);
  }
  L.push("    }", "    object Layout {");
  for (const [k, v] of clean(t.layout)) L.push(RATIO.has(k) ? `        const val ${k} = ${v}f` : `        val ${k} = ${v}.dp`);
  L.push("    }", "    /** 影の層（y・blur・spread は dp、不透明度はライトとダーク）。描くのは theme/Shadow.kt の mawaruShadow */", "    object Shadow {");
  for (const [k, v] of clean(t.shadow)) L.push(`        val ${k} = listOf(${v.layers.map((l) => `ShadowLayer(${l.y}.dp, ${l.blur}.dp, ${l.spread}.dp, ${l.opacity.light}f, ${l.opacity.dark}f)`).join(", ")})`);
  L.push("    }", "}", "", "data class ShadowLayer(val y: Dp, val blur: Dp, val spread: Dp, val light: Float, val dark: Float)");
  write("android/mawaru-ui/src/main/java/works/mawaru/uikit/theme/MawaruTokens.kt", L.join("\n") + "\n");
}

// ---------- iOS ----------
{
  const rgb = (h) => { const n = parseInt(h.slice(1), 16); return [(n >> 16) & 255, (n >> 8) & 255, n & 255].map((x) => (x / 255).toFixed(3)).join(", "); };
  const L = [`// ${header}`, "import SwiftUI", "", "public enum MawaruTokens {", "    public enum Color {"];
  for (const [k, v] of clean(t.color)) L.push(`        public static let ${k} = SwiftUI.Color(light: (${rgb(v.light)}), dark: (${rgb(v.dark)}))`);
  L.push("    }");
  L.push(`    public static let scrimOpacityLight: Double = ${t.scrim.opacity.light}`, `    public static let scrimOpacityDark: Double = ${t.scrim.opacity.dark}`);
  L.push("    public enum Radius {");
  for (const [k, v] of clean(t.radius)) L.push(`        public static let ${k}: CGFloat = ${v}`);
  L.push("    }", "    public enum Space {");
  for (const [k, v] of clean(t.space)) L.push(`        public static let ${k}: CGFloat = ${v}`);
  L.push("    }", "    public enum Spring {");
  for (const [g, set] of clean(t.motion)) for (const [s, v] of clean(set)) {
    // SwiftUI の spring(response:dampingFraction:) に換算（質量1: response = 2π/√k）
    const response = (2 * Math.PI / Math.sqrt(v.stiffness)).toFixed(3);
    L.push(`        public static let ${g}${cap(s)} = Animation.spring(response: ${response}, dampingFraction: ${v.damping})`);
  }
  L.push("    }", "    /// 文字の段（字の大きさ・行の高さ・太さ）。行の高さは lineSpacing で行と行のあいだにだけ足す（spec 5.8 の Center＋Trim.Both と同じ）", "    public enum TypeScale {");
  for (const [k, v] of clean(t.type)) L.push(`        public static let ${k} = (size: CGFloat(${v.size}), line: CGFloat(${v.line}), weight: ${v.weight})`);
  L.push("    }", "    public enum Layout {");
  for (const [k, v] of clean(t.layout)) L.push(`        public static let ${k}: CGFloat = ${v}`);
  L.push("    }", "    /// 影の層。SwiftUI の .shadow(radius:) は CSS のぼかしの半分なので blur / 2 にしてある", "    public enum Shadow {");
  for (const [k, v] of clean(t.shadow)) L.push(`        public static let ${k}: [(y: CGFloat, radius: CGFloat, light: Double, dark: Double)] = [${v.layers.map((l) => `(${l.y}, ${l.blur / 2}, ${l.opacity.light}, ${l.opacity.dark})`).join(", ")}]`);
  L.push("    }", "}", "",
    "extension SwiftUI.Color {",
    "    init(light: (Double, Double, Double), dark: (Double, Double, Double)) {",
    "        self.init(UIColor { $0.userInterfaceStyle == .dark",
    "            ? UIColor(red: dark.0, green: dark.1, blue: dark.2, alpha: 1)",
    "            : UIColor(red: light.0, green: light.1, blue: light.2, alpha: 1) })",
    "    }", "}");
  write("ios/Sources/MawaruUI/MawaruTokens.swift", L.join("\n") + "\n");
}
