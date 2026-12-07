import MawaruUI
import SwiftUI
import UIKit

/*
 * Basics タブの各ページ。行の並びは Android 版と同じだが、中身は iOS の決まり（HIG）をそのまま見せる：
 * システムの色・素材・Liquid Glass・なめらかな角・サイズクラス。Android 版の色や影に合わせない（2026-12-07 Kinari）。
 */
enum BasicsPages {
    static let keys: Set<String> = ["layers", "large-title", "tab-bar", "screen-sizes", "colors", "shape", "shadows"]

    @ViewBuilder static func page(_ key: String) -> some View {
        switch key {
        case "layers": LayersPage()
        case "large-title": LargeTitlePage()
        case "tab-bar": TabBarPage()
        case "screen-sizes": ScreenSizesPage()
        case "colors": ColorsPage()
        case "shape": ShapePage()
        default: ShadowsPage()
        }
    }
}


// MARK: - 共通の小さな部品

/// 決まりごと・説明の1行
private struct RuleText: View {
    let text: String
    var body: some View {
        Text(text).mawaruFont(.body).foregroundStyle(Color.primary)
    }
}

/// 名前と説明の2行（左寄せ）
private struct TwoLines: View {
    let title: String
    var supporting: String? = nil
    var body: some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(title).mawaruFont(.body).foregroundStyle(Color.primary)
            if let supporting {
                Text(supporting).mawaruFont(.supporting).foregroundStyle(Color.secondary)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}

/// 右に置く値（薄い字）
private struct ValueText: View {
    let text: String
    var body: some View {
        Text(text).mawaruFont(.supporting).foregroundStyle(Color.secondary).monospacedDigit()
    }
}

/// 色の見本の四角。カードと同じ色でも形がわかるよう、細い線で縁どる（見本のためだけ）
private struct Swatch: View {
    let color: Color
    var body: some View {
        let shape = RoundedRectangle(cornerRadius: 10, style: .continuous)
        shape.fill(color)
            .overlay(shape.strokeBorder(Color(.tertiaryLabel).opacity(0.4), lineWidth: 1))
            .frame(width: 40, height: 40)
    }
}

private func pt(_ v: CGFloat) -> String { t("pt_value", Int(v.rounded())) }

// MARK: - Screen layout

/// 重なり：地 → カード → 浮いた面、浮いた面の後ろは薄く沈む
/// 重なり：グループの地 → 行 → 素材 → ガラス（iOS の層）
private struct LayersPage: View {
    private let materials: [(String, Material)] = [
        ("ultraThin", .ultraThinMaterial), ("thin", .thinMaterial), ("regular", .regularMaterial),
        ("thick", .thickMaterial), ("ultraThick", .ultraThickMaterial),
    ]

    var body: some View {
        Form {
            Section {
                layer(Color(.systemGroupedBackground), "ios_layer_bg", "ios_layer_bg_desc")
                layer(Color(.secondarySystemGroupedBackground), "ios_layer_row", "ios_layer_row_desc")
                HStack(spacing: MawaruTokens.Space.l) {
                    RoundedRectangle(cornerRadius: 10, style: .continuous).fill(.regularMaterial).frame(width: 40, height: 40)
                        .background(ColorfulBackdrop().clipShape(RoundedRectangle(cornerRadius: 10, style: .continuous)))
                    TwoLines(title: t("ios_layer_material"), supporting: t("ios_layer_material_desc"))
                }
                HStack(spacing: MawaruTokens.Space.l) {
                    Color.clear.frame(width: 40, height: 40).glassEffect(.regular, in: .circle)
                        .background(ColorfulBackdrop().clipShape(Circle()))
                    TwoLines(title: t("ios_layer_glass"), supporting: t("ios_layer_glass_desc"))
                }
            } footer: { Text(t("layers_footer")) }
            Section {
                ZStack {
                    ColorfulBackdrop()
                    VStack(spacing: MawaruTokens.Space.s) {
                        ForEach(materials, id: \.0) { name, material in
                            Text(name).mawaruFont(.label)
                                .frame(maxWidth: .infinity, minHeight: 40)
                                .background(material, in: RoundedRectangle(cornerRadius: 12, style: .continuous))
                        }
                    }
                    .padding(MawaruTokens.Space.l)
                }
                .listRowInsets(EdgeInsets())
            } header: { header("ios_materials") }
        }
    }

    private func layer(_ color: Color, _ name: String, _ desc: String) -> some View {
        HStack(spacing: MawaruTokens.Space.l) {
            Swatch(color: color)
            TwoLines(title: t(name), supporting: t(desc))
        }
    }
}

/// 素材やガラスの後ろに敷く、色のついた絵（ぼけ方・透け方が見えるように）
private struct ColorfulBackdrop: View {
    var body: some View {
        LinearGradient(colors: [.blue, .purple, .pink, .orange], startPoint: .topLeading, endPoint: .bottomTrailing)
            .overlay {
                HStack(spacing: 10) {
                    ForEach(0..<12, id: \.self) { _ in Capsule().fill(.white.opacity(0.35)).frame(width: 6) }
                }
                .rotationEffect(.degrees(20))
            }
            .clipped()
    }
}

/// 大きい見出し：長い List をスクロールして、見出しがバーへ入るのを見る（iOS 標準のナビゲーションバー）
private struct LargeTitlePage: View {
    var body: some View {
        List {
            Section {
                RuleText(text: t("large_title_rule1"))
                RuleText(text: t("large_title_rule2"))
                RuleText(text: t("large_title_rule3"))
            } header: {
                Text(t("large_title_intro")).mawaruFont(.supporting).textCase(nil)
            }
            Section {
                ForEach(1...20, id: \.self) { i in
                    Text(t("row_n", i)).mawaruFont(.body).foregroundStyle(Color.primary)
                }
            }
        }
        .navigationBarTitleDisplayMode(.large)
    }
}

/// タブバー：決まりと、全画面で開く見本の TabView（iOS 標準）
private struct TabBarPage: View {
    @State private var trying = false

    var body: some View {
        Form {
            Section {
                RuleText(text: t("tab_bar_rule1"))
                RuleText(text: t("tab_bar_rule2"))
                RuleText(text: t("tab_bar_rule3"))
            } header: {
                Text(t("tab_bar_intro")).mawaruFont(.supporting).textCase(nil)
            }
            Section {
                Button(t("tab_bar_try")) { trying = true }
                    .mawaruFont(.body)
                    .accessibilityIdentifier("tab-bar-try")
            }
        }
        .fullScreenCover(isPresented: $trying) { SampleTabs() }
    }
}

/// 見本のタブバー：4つのタブ。右上の × で閉じる
private struct SampleTabs: View {
    @Environment(\.dismiss) private var dismiss
    @State private var tab = 0
    private let tabs: [(String, MawaruIcon)] = [
        ("tab_home", .layers), ("tab_inbox", .inbox), ("tab_alerts", .bell), ("tab_profile", .user),
    ]

    var body: some View {
        TabView(selection: $tab) {
            ForEach(tabs.indices, id: \.self) { i in
                Tab(value: i) {
                    NavigationStack {
                        List {
                            Section {
                                ForEach(1...24, id: \.self) { n in
                                    Text(t("row_n", n)).mawaruFont(.body).foregroundStyle(Color.primary)
                                }
                            } header: {
                                Text(t("tab_bar_selected", t(tabs[i].0))).mawaruFont(.label)
                            }
                        }
                        .navigationTitle(t(tabs[i].0))
                        .toolbar {
                            ToolbarItem(placement: .topBarTrailing) {
                                Button(role: .close) { dismiss() }.accessibilityIdentifier("sheet-close")
                            }
                        }
                    }
                } label: {
                    Label { Text(t(tabs[i].0)) } icon: { tabs[i].1.image }
                }
            }
        }
        .tabBarMinimizeBehavior(.onScrollDown)
    }
}

/// 画面の大きさ：いまの窓の幅・高さ・サイズクラスと、骨組みが変わる幅
/// 画面の大きさ：いまの窓の幅・高さ・サイズクラス（iOS は端末ではなくサイズクラスで組み立てを変える）
private struct ScreenSizesPage: View {
    @Environment(\.horizontalSizeClass) private var hClass
    @Environment(\.verticalSizeClass) private var vClass
    @State private var size: CGSize = .zero

    private func className(_ c: UserInterfaceSizeClass?) -> String {
        c == .regular ? t("class_regular") : t("class_compact")
    }

    var body: some View {
        Form {
            Section {
                row(t("ios_device"), UIDevice.current.userInterfaceIdiom == .pad ? "iPad" : "iPhone")
                row(t("screen_width"), pt(size.width))
                row(t("screen_height"), pt(size.height))
                row(t("screen_size_class"), "\(className(hClass)) / \(className(vClass))")
            } header: {
                VStack(alignment: .leading, spacing: MawaruTokens.Space.s) {
                    Text(t("screen_sizes_intro")).mawaruFont(.supporting).textCase(nil)
                    header("screen_now")
                }
            }
            Section {
                RuleText(text: t("screen_rule1"))
                RuleText(text: t("screen_rule2"))
            } header: { header("screen_rules") }
        }
        // 窓全体の大きさ（安全領域を足し戻す）
        .background(GeometryReader { proxy in
            Color.clear.onAppear { size = full(proxy) }
                .onChange(of: proxy.size) { size = full(proxy) }
        })
    }

    private func full(_ p: GeometryProxy) -> CGSize {
        CGSize(width: p.size.width + p.safeAreaInsets.leading + p.safeAreaInsets.trailing,
               height: p.size.height + p.safeAreaInsets.top + p.safeAreaInsets.bottom)
    }

    private func row(_ label: String, _ value: String) -> some View {
        LabeledContent(label, value: value)
    }
}

// MARK: - Look

/// 色：iOS のシステムの色（ライト・ダーク・コントラストで自動で変わる）
private struct ColorsPage: View {
    @Environment(\.colorScheme) private var scheme
    @Environment(\.colorSchemeContrast) private var contrast

    var body: some View {
        Form {
            group("ios_colors_labels", [
                ("label", Color(.label), "ios_color_label"), ("secondaryLabel", Color(.secondaryLabel), "ios_color_secondary"),
                ("tertiaryLabel", Color(.tertiaryLabel), "ios_color_tertiary"), ("quaternaryLabel", Color(.quaternaryLabel), "ios_color_quaternary"),
            ])
            group("ios_colors_backgrounds", [
                ("systemGroupedBackground", Color(.systemGroupedBackground), "ios_color_grouped"),
                ("secondarySystemGroupedBackground", Color(.secondarySystemGroupedBackground), "ios_color_grouped2"),
                ("tertiarySystemGroupedBackground", Color(.tertiarySystemGroupedBackground), "ios_color_grouped3"),
                ("systemFill", Color(.systemFill), "ios_color_fill"), ("separator", Color(.separator), "ios_color_separator"),
            ])
            group("ios_colors_system", [
                ("systemBlue", .blue, "ios_color_blue"), ("systemRed", .red, "ios_color_red"),
                ("systemGreen", .green, "ios_color_green"), ("systemOrange", .orange, "ios_color_orange"),
            ], footer: "colors_footer")
        }
    }

    private func group(_ label: String, _ items: [(String, Color, String)], footer: String? = nil) -> some View {
        Section {
            ForEach(items, id: \.0) { name, color, use in
                HStack(spacing: MawaruTokens.Space.l) {
                    Swatch(color: color)
                    VStack(alignment: .leading, spacing: 2) {
                        Text(name).mawaruFont(.body).lineLimit(1).minimumScaleFactor(0.7)
                        Text(t(use)).mawaruFont(.supporting).foregroundStyle(.secondary)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                    ValueText(text: hex(color))
                }
            }
        } header: { header(label) } footer: {
            if let footer { Text(t(footer)) }
        }
    }

    private func hex(_ c: Color) -> String {
        let traits = UITraitCollection(traitsFrom: [
            UITraitCollection(userInterfaceStyle: scheme == .dark ? .dark : .light),
            UITraitCollection(accessibilityContrast: contrast == .increased ? .high : .normal),
        ])
        let ui = UIColor(c).resolvedColor(with: traits)
        var r: CGFloat = 0, g: CGFloat = 0, b: CGFloat = 0, a: CGFloat = 0
        ui.getRed(&r, green: &g, blue: &b, alpha: &a)
        let base = String(format: "#%02X%02X%02X", Int((r * 255).rounded()), Int((g * 255).rounded()), Int((b * 255).rounded()))
        return a < 0.999 ? "\(base) \(Int((a * 100).rounded()))%" : base
    }
}

/// 角：なめらかな角（continuous）と円弧の違い、形の中の形、標準のボタンの形
private struct ShapePage: View {
    var body: some View {
        Form {
            Section {
                HStack(spacing: MawaruTokens.Space.xl) {
                    corner(.continuous, "ios_corner_continuous")
                    corner(.circular, "ios_corner_circular")
                }
                .frame(maxWidth: .infinity)
                .padding(.vertical, MawaruTokens.Space.s)
            } header: { header("ios_corner_compare") }
            Section {
                // 外 28・すき間 8 → 内 20
                RoundedRectangle(cornerRadius: 28, style: .continuous)
                    .fill(Color(.tertiarySystemFill))
                    .frame(height: 120)
                    .overlay {
                        RoundedRectangle(cornerRadius: 20, style: .continuous)
                            .fill(Color(.systemFill))
                            .padding(8)
                    }
                    .padding(.vertical, MawaruTokens.Space.xs)
            } header: { header("ios_concentric") } footer: { Text(t("shape_footer")) }
            Section {
                HStack(spacing: MawaruTokens.Space.m) {
                    Button(t("ios_shape_capsule")) {}.buttonBorderShape(.capsule)
                    Button(t("ios_shape_rounded")) {}.buttonBorderShape(.roundedRectangle)
                    Button {} label: { MawaruIcon.add.image }.buttonBorderShape(.circle).accessibilityLabel(t("ios_shape_circle"))
                }
                .buttonStyle(.glass)
                .controlSize(.large)
                .frame(maxWidth: .infinity)
            } header: { header("ios_button_shapes") }
        }
    }

    private func corner(_ style: RoundedCornerStyle, _ name: String) -> some View {
        VStack(spacing: MawaruTokens.Space.s) {
            RoundedRectangle(cornerRadius: 36, style: style)
                .stroke(Color.accentColor, lineWidth: 2)
                .frame(width: 110, height: 110)
            Text(t(name)).mawaruFont(.supporting).foregroundStyle(.secondary)
        }
    }
}

/// Liquid Glass：ふつう・透明・色つき・押すと反応・くっつくガラス
private struct ShadowsPage: View {
    @State private var merged = false

    var body: some View {
        Form {
            Section {
                ZStack {
                    ColorfulBackdrop()
                    VStack(spacing: MawaruTokens.Space.l) {
                        HStack(spacing: MawaruTokens.Space.l) {
                            sample(t("ios_glass_regular"), .regular)
                            sample(t("ios_glass_clear"), .clear)
                        }
                        HStack(spacing: MawaruTokens.Space.l) {
                            sample(t("ios_glass_tint"), .regular.tint(.blue))
                            sample(t("ios_glass_interactive"), .regular.interactive())
                        }
                    }
                    .padding(MawaruTokens.Space.l)
                }
                .listRowInsets(EdgeInsets())
                TwoLines(title: t("ios_glass_regular"), supporting: t("ios_glass_regular_desc"))
                TwoLines(title: t("ios_glass_clear"), supporting: t("ios_glass_clear_desc"))
                TwoLines(title: t("ios_glass_tint"), supporting: t("ios_glass_tint_desc"))
                TwoLines(title: t("ios_glass_interactive"), supporting: t("ios_glass_interactive_desc"))
            }
            Section {
                ZStack {
                    ColorfulBackdrop()
                    GlassEffectContainer(spacing: 24) {
                        HStack(spacing: merged ? 0 : 40) {
                            Color.clear.frame(width: 64, height: 64).glassEffect(.regular.interactive(), in: .circle)
                            Color.clear.frame(width: 64, height: 64).glassEffect(.regular.interactive(), in: .circle)
                        }
                    }
                    .padding(.vertical, MawaruTokens.Space.xl)
                }
                .listRowInsets(EdgeInsets())
                .onTapGesture { withAnimation(.bouncy) { merged.toggle() } }
                TwoLines(title: t("ios_glass_merge"), supporting: t("ios_glass_merge_desc"))
            } footer: { Text(t("ios_glass_footer")) }
        }
    }

    private func sample(_ name: String, _ glass: Glass) -> some View {
        Text(name).mawaruFont(.label)
            .frame(maxWidth: .infinity, minHeight: 64)
            .glassEffect(glass, in: RoundedRectangle(cornerRadius: 20, style: .continuous))
    }
}
