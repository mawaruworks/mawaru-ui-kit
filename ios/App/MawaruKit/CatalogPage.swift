import MawaruUI
import SwiftUI

/// 一覧の行から進むページ。部品を足したら、ここの switch に1つ足す
struct CatalogPage: View {
    let key: String
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        let row = Catalog.find(key)
        MawaruFrame(title: row?.title ?? key, largeTitle: false) {
            BarIcon(.arrowBack, label: t("back")) { dismiss() }
                .accessibilityIdentifier("bar-back")
        } content: {
            VStack(spacing: 0) {
                if let row {
                    Text(row.supporting)
                        .mawaruFont(.supporting)
                        .foregroundStyle(Mw.inkSub)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .padding(.horizontal, MawaruTokens.Space.l + MawaruTokens.Space.xs)
                        .padding(.vertical, MawaruTokens.Space.l)
                }
                page
            }
            .padding(.bottom, MawaruTokens.Space.xxxl)
        }
        .toolbar(.hidden, for: .navigationBar)
    }

    @ViewBuilder private var page: some View {
        switch key {
        case "icons": IconsPage()
        case "type": TypePage()
        case "k-page": NextPageDemo()
        default: ComingSoon()
        }
    }
}

/// まだ iOS で作っていないページ
private struct ComingSoon: View {
    var body: some View {
        VStack(spacing: MawaruTokens.Space.s) {
            MawaruIconView(.info, size: MawaruTokens.Layout.emptyIcon).foregroundStyle(Mw.inkSub)
            Text(t("ios_coming")).mawaruFont(.heading)
            Text(t("ios_coming_row")).mawaruFont(.supporting).foregroundStyle(Mw.inkSub).multilineTextAlignment(.center)
        }
        .padding(MawaruTokens.Space.xl)
        .frame(maxWidth: .infinity)
        .padding(.top, MawaruTokens.Space.xxl)
    }
}

/// Basics › Icons：キットのアイコンを全部並べる（段階1の確認用。Tabler が Android と同じに描けているか）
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

/// Basics › Text styles：文字の段を並べる（段階1の確認用。行の高さと字の位置）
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
        .padding(.horizontal, MawaruTokens.Space.xxl)
    }
}

/// 次のページの見本：横から入り、左端からのスワイプか ← で戻る（iOS 標準の push）
private struct NextPageDemo: View {
    var body: some View {
        VStack(spacing: 0) {
            ForEach(0..<12, id: \.self) { i in
                PlainRow(t("place_n", i + 1), supporting: t("meters_away", (i + 1) * 120), shape: groupShape(i, 12), action: {})
                    .padding(.bottom, MawaruTokens.Layout.groupGap)
            }
        }
    }
}
