import MawaruUI
import SwiftUI
import UIKit

/*
 * Basics タブの各ページ（Android の ui/BasicsPages.kt と同じ中身）。
 * 器は iOS 標準の Form・List・TabView。値はキットのトークン（MawaruTokens）から読むので、tokens.json を変えるとここも変わる。
 * Android だけの話（dp・elevation・折りたたみ）は iOS の言い方に置きかえた（ios/App/ios-strings.json）。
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
        Text(text).mawaruFont(.body).foregroundStyle(Mw.ink)
    }
}

/// 名前と説明の2行（左寄せ）
private struct TwoLines: View {
    let title: String
    var supporting: String? = nil
    var body: some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(title).mawaruFont(.body).foregroundStyle(Mw.ink)
            if let supporting {
                Text(supporting).mawaruFont(.supporting).foregroundStyle(Mw.inkSub)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}

/// 右に置く値（薄い字）
private struct ValueText: View {
    let text: String
    var body: some View {
        Text(text).mawaruFont(.supporting).foregroundStyle(Mw.inkSub).monospacedDigit()
    }
}

/// 色の見本の四角。カードと同じ色でも形がわかるよう、細い線で縁どる（見本のためだけ）
private struct Swatch: View {
    let color: Color
    var body: some View {
        let shape = RoundedRectangle(cornerRadius: MawaruTokens.Radius.menuItem, style: .continuous)
        shape.fill(color)
            .overlay(shape.strokeBorder(Mw.inkFaint.opacity(0.4), lineWidth: 1))
            .frame(width: 40, height: 40)
    }
}

private func pt(_ v: CGFloat) -> String { t("pt_value", Int(v.rounded())) }

// MARK: - Screen layout

/// 重なり：地 → カード → 浮いた面、浮いた面の後ろは薄く沈む
private struct LayersPage: View {
    @Environment(\.colorScheme) private var scheme

    var body: some View {
        KitForm {
            Section { diagram.listRowInsets(EdgeInsets()) }
                .listRowBackground(Color.clear)
            Section {
                layer(Mw.frame, "layer_ground", "layer_ground_desc")
                layer(Mw.card, "layer_card", "layer_card_desc")
                layer(Mw.raised, "layer_raised", "layer_raised_desc")
                layer(Mw.scrim, "layer_dim", "layer_dim_desc")
            } header: { header("basics_layers") } footer: {
                Text(t("layers_footer")).mawaruFont(.supporting)
            }
            .listRowBackground(Mw.card)
        }
    }

    private func layer(_ color: Color, _ name: String, _ desc: String) -> some View {
        HStack(spacing: MawaruTokens.Space.l) {
            Swatch(color: color)
            TwoLines(title: t(name), supporting: t(desc))
        }
    }

    /// 小さな画面の図：地の上にカードが並び、下からシートが重なる
    private var diagram: some View {
        let outer = RoundedRectangle(cornerRadius: MawaruTokens.Radius.sheet, style: .continuous)
        return ZStack(alignment: .bottom) {
            VStack(alignment: .leading, spacing: 0) {
                HStack {
                    Circle().fill(Mw.fill).frame(width: 24, height: 24)
                    Spacer()
                    Circle().fill(Mw.fill).frame(width: 24, height: 24)
                }
                Capsule().fill(Mw.fill).frame(width: 120, height: 14).padding(.top, MawaruTokens.Space.m)
                VStack(spacing: MawaruTokens.Layout.groupGap) {
                    ForEach(0..<3, id: \.self) { _ in
                        RoundedRectangle(cornerRadius: MawaruTokens.Radius.groupInner, style: .continuous)
                            .fill(Mw.card).frame(height: 28)
                    }
                }
                .clipShape(RoundedRectangle(cornerRadius: MawaruTokens.Radius.group, style: .continuous))
                .padding(.top, MawaruTokens.Space.m)
                Spacer(minLength: 0)
            }
            .padding(MawaruTokens.Space.l)
            Mw.scrim
            UnevenRoundedRectangle(
                topLeadingRadius: MawaruTokens.Radius.sheet - 6, bottomLeadingRadius: MawaruTokens.Radius.sheet - 6,
                bottomTrailingRadius: MawaruTokens.Radius.sheet - 6, topTrailingRadius: MawaruTokens.Radius.sheet - 6,
                style: .continuous
            )
            .fill(Mw.raised)
            .frame(height: 92)
            .overlay(alignment: .top) {
                Capsule().fill(Mw.grabber).frame(width: 36, height: 5).padding(.top, 6)
            }
            .padding(6)
        }
        .frame(height: 260)
        .background(Mw.frame)
        .clipShape(outer)
        .overlay(outer.strokeBorder(Mw.inkFaint.opacity(0.4), lineWidth: 1))
        .accessibilityHidden(true)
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
            .listRowBackground(Mw.card)
            Section {
                ForEach(1...20, id: \.self) { i in
                    Text(t("row_n", i)).mawaruFont(.body).foregroundStyle(Mw.ink)
                }
            }
            .listRowBackground(Mw.card)
        }
        .scrollContentBackground(.hidden)
        .navigationBarTitleDisplayMode(.large)
    }
}

/// タブバー：決まりと、全画面で開く見本の TabView（iOS 標準）
private struct TabBarPage: View {
    @State private var trying = false

    var body: some View {
        KitForm {
            Section {
                RuleText(text: t("tab_bar_rule1"))
                RuleText(text: t("tab_bar_rule2"))
                RuleText(text: t("tab_bar_rule3"))
            } header: {
                Text(t("tab_bar_intro")).mawaruFont(.supporting).textCase(nil)
            }
            .listRowBackground(Mw.card)
            Section {
                Button(t("tab_bar_try")) { trying = true }
                    .mawaruFont(.body)
                    .accessibilityIdentifier("tab-bar-try")
            }
            .listRowBackground(Mw.card)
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
                                    Text(t("row_n", n)).mawaruFont(.body).foregroundStyle(Mw.ink)
                                }
                            } header: {
                                Text(t("tab_bar_selected", t(tabs[i].0))).mawaruFont(.label)
                            }
                            .listRowBackground(Mw.card)
                        }
                        .scrollContentBackground(.hidden)
                        .background(Mw.frame)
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
private struct ScreenSizesPage: View {
    @Environment(\.horizontalSizeClass) private var hClass
    @Environment(\.verticalSizeClass) private var vClass
    @State private var size: CGSize = .zero

    private func className(_ c: UserInterfaceSizeClass?) -> String {
        c == .regular ? t("class_regular") : t("class_compact")
    }

    /// キットの幅のクラス（Android と同じ区切り）
    private func widthClass(_ w: CGFloat) -> String {
        let L = MawaruTokens.Layout.self
        switch w {
        case ..<L.bpMedium: return t("class_compact")
        case ..<L.bpExpanded: return t("class_medium")
        case ..<L.bpLarge: return t("class_expanded")
        case ..<L.bpExtraLarge: return t("class_large")
        default: return t("class_extra_large")
        }
    }

    var body: some View {
        let w = size.width, h = size.height
        let low = h > 0 && h < MawaruTokens.Layout.bpLowHeight
        KitForm {
            Section {
                row(t("screen_width"), "\(pt(w)) · \(widthClass(w))")
                row(t("screen_height"), low ? t("height_low", Int(h.rounded())) : pt(h))
                row(t("screen_size_class"), "\(className(hClass)) / \(className(vClass))")
                row(t("screen_nav"), hClass == .regular ? t("nav_sidebar") : t("nav_dock"))
                row(t("screen_panes"), w >= MawaruTokens.Layout.bpTwoPane ? t("panes_two") : t("panes_one"))
            } header: {
                VStack(alignment: .leading, spacing: MawaruTokens.Space.s) {
                    Text(t("screen_sizes_intro")).mawaruFont(.supporting).textCase(nil)
                    header("screen_now")
                }
            }
            .listRowBackground(Mw.card)
            Section { BreakpointBar(width: w) } header: { header("screen_breakpoints") }
                .listRowBackground(Mw.card)
            Section {
                RuleText(text: t("screen_rule1"))
                RuleText(text: t("screen_rule2"))
                RuleText(text: t("screen_rule3"))
            } header: { header("screen_rules") }
            .listRowBackground(Mw.card)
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
        HStack {
            Text(label).mawaruFont(.body).foregroundStyle(Mw.ink)
            Spacer()
            ValueText(text: value).multilineTextAlignment(.trailing)
        }
    }
}

/// 骨組みが変わる幅の帯（600・720 pt）と、いまの窓の幅の位置
private struct BreakpointBar: View {
    let width: CGFloat

    var body: some View {
        let L = MawaruTokens.Layout.self
        let marks: [CGFloat] = [0, L.bpMedium, L.bpTwoPane, L.bpExtraLarge]
        let names = [t("nav_dock"), t("nav_sidebar"), t("panes_two")]
        let at = max(0, min(names.count - 1, (marks.lastIndex { width >= $0 } ?? 0)))
        let total = marks.last!
        VStack(alignment: .leading, spacing: MawaruTokens.Space.s) {
            GeometryReader { geo in
                let gap = MawaruTokens.Layout.groupGap
                let usable = geo.size.width - gap * CGFloat(names.count - 1)
                VStack(alignment: .leading, spacing: MawaruTokens.Space.s) {
                    HStack(spacing: gap) {
                        ForEach(0..<names.count, id: \.self) { i in
                            Rectangle()
                                .fill(i == at ? Mw.ink : Mw.track)
                                .frame(width: usable * (marks[i + 1] - marks[i]) / total)
                        }
                    }
                    .frame(height: MawaruTokens.Layout.chipHeight)
                    .clipShape(Capsule())
                    HStack(spacing: gap) {
                        ForEach(0..<names.count, id: \.self) { i in
                            Text("\(Int(marks[i]))").mawaruFont(.caption).foregroundStyle(Mw.inkSub)
                                .frame(width: usable * (marks[i + 1] - marks[i]) / total, alignment: .leading)
                        }
                    }
                }
            }
            .frame(height: MawaruTokens.Layout.chipHeight + MawaruTokens.Space.s + 16)
            Text("\(pt(width)) → \(names[at])").mawaruFont(.body).foregroundStyle(Mw.ink)
        }
        .padding(.vertical, MawaruTokens.Space.xs)
    }
}

// MARK: - Look

/// 色：トークンの色を、いまの見た目（ライト・ダーク）の値で並べる
private struct ColorsPage: View {
    @Environment(\.colorScheme) private var scheme

    var body: some View {
        KitForm {
            group("colors_surfaces", [("frame", Mw.frame, "color_frame"), ("card", Mw.card, "color_card"),
                                      ("raised", Mw.raised, "color_raised"), ("fill", Mw.fill, "color_fill"),
                                      ("track", Mw.track, "color_track")])
            group("colors_text", [("ink", Mw.ink, "color_ink"), ("inkSub", Mw.inkSub, "color_ink_sub"),
                                  ("inkFaint", Mw.inkFaint, "color_ink_faint")])
            group("colors_signals", [("accent", Mw.accent, "color_accent"), ("danger", Mw.danger, "color_danger"),
                                     ("inverse", Mw.inverse, "color_inverse")], footer: "colors_footer")
        }
    }

    private func group(_ label: String, _ items: [(String, Color, String)], footer: String? = nil) -> some View {
        Section {
            ForEach(items, id: \.0) { name, color, use in
                HStack(spacing: MawaruTokens.Space.l) {
                    Swatch(color: color)
                    TwoLines(title: name, supporting: t(use))
                    ValueText(text: hex(color))
                }
            }
        } header: { header(label) } footer: {
            if let footer { Text(t(footer)).mawaruFont(.supporting) }
        }
        .listRowBackground(Mw.card)
    }

    private func hex(_ c: Color) -> String {
        let ui = UIColor(c).resolvedColor(with: UITraitCollection(userInterfaceStyle: scheme == .dark ? .dark : .light))
        var r: CGFloat = 0, g: CGFloat = 0, b: CGFloat = 0, a: CGFloat = 0
        ui.getRed(&r, green: &g, blue: &b, alpha: &a)
        return String(format: "#%02X%02X%02X", Int((r * 255).rounded()), Int((g * 255).rounded()), Int((b * 255).rounded()))
    }
}

/// 形：角丸の段と余白の段
private struct ShapePage: View {
    var body: some View {
        let r = MawaruTokens.Radius.self
        let corners: [(String, CGFloat, Bool)] = [
            ("corner_sheet", r.sheet, false), ("corner_dialog", r.dialog, false), ("corner_panel", r.panel, false),
            ("corner_group", r.group, false), ("corner_menu_item", r.menuItem, false), ("corner_inner", r.groupInner, false),
            ("corner_capsule", 24, true),
        ]
        let s = MawaruTokens.Space.self
        let spaces: [(String, CGFloat)] = [("xs", s.xs), ("s", s.s), ("m", s.m), ("l", s.l), ("xl", s.xl), ("xxl", s.xxl), ("xxxl", s.xxxl)]
        KitForm {
            Section {
                ForEach(corners, id: \.0) { name, radius, capsule in
                    HStack(spacing: MawaruTokens.Space.l) {
                        UnevenRoundedRectangle(
                            topLeadingRadius: radius, bottomLeadingRadius: capsule ? radius : 0,
                            bottomTrailingRadius: 0, topTrailingRadius: capsule ? radius : 0, style: .continuous
                        )
                        .fill(Mw.track)
                        .frame(width: 72, height: 48)
                        TwoLines(title: t(name))
                        ValueText(text: capsule ? t("capsule") : pt(radius))
                    }
                }
            } header: { header("corners") }
            .listRowBackground(Mw.card)
            Section {
                ForEach(spaces, id: \.0) { name, v in
                    HStack(spacing: MawaruTokens.Space.l) {
                        RoundedRectangle(cornerRadius: 2).fill(Mw.ink)
                            .frame(width: v, height: 24)
                            .frame(width: 56, alignment: .leading)
                        TwoLines(title: name)
                        ValueText(text: pt(v))
                    }
                }
            } header: { header("spacing") } footer: {
                Text(t("shape_footer")).mawaruFont(.supporting)
            }
            .listRowBackground(Mw.card)
        }
    }
}

/// 影：iOS のガラスとキットの2つの影を並べる
private struct ShadowsPage: View {
    var body: some View {
        KitForm {
            Section {
                Text(t("shadows_intro")).mawaruFont(.supporting).foregroundStyle(Mw.inkSub)
            }
            .listRowBackground(Mw.card)
            pair("shadow_float", "shadow_float_use", MawaruTokens.Shadow.float, AnyShape(Circle()),
                 CGSize(width: MawaruTokens.Layout.floatingDockAction, height: MawaruTokens.Layout.floatingDockAction))
            pair("shadow_overlay", "shadow_overlay_use", MawaruTokens.Shadow.overlay,
                 AnyShape(RoundedRectangle(cornerRadius: MawaruTokens.Radius.menu, style: .continuous)), CGSize(width: 120, height: 84))
            Section {
                RuleText(text: t("shadow_rule1"))
                RuleText(text: t("shadow_rule2"))
                RuleText(text: t("shadow_rule3"))
            }
            .listRowBackground(Mw.card)
        }
    }

    private func pair(_ title: String, _ use: String, _ layers: [(y: CGFloat, radius: CGFloat, light: Double, dark: Double)],
                      _ shape: AnyShape, _ size: CGSize) -> some View {
        Section {
            HStack {
                Spacer()
                VStack(spacing: MawaruTokens.Space.l) {
                    Color.clear.frame(width: size.width, height: size.height).glassEffect(.regular, in: shape)
                    Text(t("shadow_ios_glass")).mawaruFont(.label).foregroundStyle(Mw.inkSub)
                }
                Spacer()
                VStack(spacing: MawaruTokens.Space.l) {
                    shape.fill(Mw.raised).frame(width: size.width, height: size.height).modifier(KitShadow(layers: layers))
                    Text(t("shadow_kit")).mawaruFont(.label).foregroundStyle(Mw.inkSub)
                }
                Spacer()
            }
            .padding(.vertical, MawaruTokens.Space.xl)
        } header: { header(title) } footer: {
            Text(t(use)).mawaruFont(.supporting)
        }
        .listRowBackground(Mw.frame)
    }
}

/// キットの影（2層、真下）。値は tokens.json の shadow
private struct KitShadow: ViewModifier {
    let layers: [(y: CGFloat, radius: CGFloat, light: Double, dark: Double)]
    @Environment(\.colorScheme) private var scheme

    func body(content: Content) -> some View {
        layers.reduce(AnyView(content)) { view, l in
            AnyView(view.shadow(color: .black.opacity(scheme == .dark ? l.dark : l.light), radius: l.radius, x: 0, y: l.y))
        }
    }
}
