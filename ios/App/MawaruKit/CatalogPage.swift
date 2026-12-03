import MawaruUI
import SwiftUI

/// 一覧の行から進むページ（iOS 標準の push：横から入り、左端スワイプか ‹ で戻る）。部品を足したら、ここの switch に1つ足す
struct CatalogPage: View {
    let key: String

    var body: some View {
        let row = Catalog.find(key)
        page(intro: row?.supporting ?? "")
            .navigationTitle(row?.title ?? key)
            .background(Mw.frame)
    }

    @ViewBuilder private func page(intro: String) -> some View {
        switch key {
        case "icons": ScrollView { Intro(text: intro); IconsPage() }
        case "type": ScrollView { Intro(text: intro); TypePage() }
        case "k-page": NextPageDemo(intro: intro)
        case _ where ComponentPages.keys.contains(key): ComponentPages.page(key)
        case _ where BasicsPages.keys.contains(key): BasicsPages.page(key)
        default: ComingSoon()
        }
    }
}

/// ページのいちばん上の説明
private struct Intro: View {
    let text: String
    var body: some View {
        Text(text)
            .mawaruFont(.supporting)
            .foregroundStyle(Mw.inkSub)
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(.horizontal, MawaruTokens.Space.xl)
            .padding(.vertical, MawaruTokens.Space.s)
    }
}

/// まだ iOS で作っていないページ（iOS 標準の「中身がない」表示）
private struct ComingSoon: View {
    var body: some View {
        ContentUnavailableView {
            Label { Text(t("ios_coming")).mawaruFont(.heading) } icon: { MawaruIcon.info.image }
        } description: {
            Text(t("ios_coming_row")).mawaruFont(.supporting)
        }
    }
}

/// Basics › Icons：キットのアイコンを全部並べる（Tabler が Android と同じに描けているか）
private struct IconsPage: View {
    private let columns = [GridItem(.adaptive(minimum: 72), spacing: MawaruTokens.Space.s)]
    var body: some View {
        LazyVGrid(columns: columns, spacing: MawaruTokens.Space.s) {
            ForEach(MawaruIcon.allCases, id: \.self) { icon in
                VStack(spacing: MawaruTokens.Space.xs) {
                    MawaruIconView(icon)
                    Text(icon.rawValue).mawaruFont(.caption).foregroundStyle(Mw.inkSub).lineLimit(1).minimumScaleFactor(0.6)
                }
                .frame(maxWidth: .infinity, minHeight: 72)
                .background(Mw.card, in: RoundedRectangle(cornerRadius: MawaruTokens.Radius.row, style: .continuous))
            }
        }
        .padding(.horizontal, MawaruTokens.Space.l)
    }
}

/// Basics › Text styles：文字の段を並べる（行の高さと字の位置）
private struct TypePage: View {
    private let styles: [(String, MawaruTextStyle)] = [
        ("Display 28/36", .display), ("Title 22/28", .title), ("Bar title 18/24", .barTitle),
        ("Heading 16/24", .heading), ("Body 16/24", .body), ("Label 14/20", .label),
        ("Supporting 14/20", .supporting), ("Caption 12/16", .caption),
    ]
    var body: some View {
        VStack(alignment: .leading, spacing: MawaruTokens.Space.l) {
            ForEach(styles, id: \.0) { name, style in
                VStack(alignment: .leading, spacing: MawaruTokens.Space.xs) {
                    Text(name).mawaruFont(.caption).foregroundStyle(Mw.inkSub)
                    Text(t("app_name") + " · Mawaru UI Kit 0123")
                        .mawaruFont(style)
                        .background(Mw.fill.opacity(0.6))
                }
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(.horizontal, MawaruTokens.Space.xl)
    }
}

/// 次のページの見本：標準の List を一段深く
private struct NextPageDemo: View {
    let intro: String
    var body: some View {
        List {
            Section {
                ForEach(0..<12, id: \.self) { i in
                    VStack(alignment: .leading, spacing: 2) {
                        Text(t("place_n", i + 1)).mawaruFont(.body)
                        Text(t("meters_away", (i + 1) * 120)).mawaruFont(.supporting).foregroundStyle(Mw.inkSub)
                    }
                }
            } header: {
                Text(intro).mawaruFont(.supporting).textCase(nil)
            }
            .listRowBackground(Mw.card)
        }
        .scrollContentBackground(.hidden)
    }
}
