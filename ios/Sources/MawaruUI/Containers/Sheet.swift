import SwiftUI

/*
 * シート（spec 4・7）。器は iOS 標準の .sheet（引っぱって閉じる・段・端の弾み・奥のページが縮む動きは標準のまま）。
 * キットが決めるのは中身の作法：
 * - ヘッダー：左に丸い ×（シートの中で一段進んだら ←）、中央にタイトル（18/24・600）、確定があるページだけ右に丸い ✓（主ボタンの色）
 * - ヘッダーと中身のあいだは 16。つまみは iOS 標準
 * - 面は raised、上の角 38（ヘッダーの丸ボタン 44 と同心）
 * - シートの上に別のシートは出さない。深くするときはシート内ページ（中身が横に送られ、× が ← に、タイトルが縦に入れ替わる）
 * - 高さ：中身の高さ（fit）か、半分と全画面の2段（detents）
 */
public enum MawaruSheetHeight: Equatable {
    /// 中身の高さ（ピッカー・短い選択肢）
    case fit
    /// 半分で開き、引き上げると全画面（長い一覧）
    case halfAndFull
    /// 最初から全画面（作成・編集）
    case full
}

/// シート内ページの積み重ね。push で一段進み、pop で戻る
@Observable
public final class SheetNav<Page: Hashable> {
    public private(set) var stack: [Page]
    /// 最後の動きが進むなら true（横の送りとタイトルの入れ替わりの向き）
    public private(set) var forward = true

    public init(_ root: Page) { stack = [root] }
    public var current: Page { stack[stack.count - 1] }
    public var canGoBack: Bool { stack.count > 1 }

    public func push(_ page: Page) {
        forward = true
        withAnimation(.smooth(duration: 0.35)) { stack.append(page) }
    }

    public func pop() {
        guard canGoBack else { return }
        forward = false
        withAnimation(.smooth(duration: 0.35)) { _ = stack.popLast() }
    }
}

/// キットのシートの中身。ヘッダーとシート内ページの入れ替わりを受け持つ
public struct MawaruSheet<Page: Hashable, Content: View>: View {
    let nav: SheetNav<Page>
    let height: MawaruSheetHeight
    let title: (Page) -> String
    let confirm: ((Page) -> (() -> Void)?)?
    let content: (Page) -> Content
    @Environment(\.dismiss) private var dismiss
    @Environment(\.mawaruLanguage) private var language
    @State private var fitHeight: CGFloat = 300

    public init(
        nav: SheetNav<Page>,
        height: MawaruSheetHeight = .fit,
        title: @escaping (Page) -> String,
        confirm: ((Page) -> (() -> Void)?)? = nil,
        @ViewBuilder content: @escaping (Page) -> Content
    ) {
        self.nav = nav; self.height = height; self.title = title; self.confirm = confirm; self.content = content
    }

    public var body: some View {
        let page = nav.current
        VStack(spacing: 0) {
            header(page)
            ZStack(alignment: .top) {
                content(page)
                    .id(page)
                    .transition(.asymmetric(
                        insertion: .move(edge: nav.forward ? .trailing : .leading).combined(with: .opacity),
                        removal: .move(edge: nav.forward ? .leading : .trailing).combined(with: .opacity)
                    ))
            }
            .frame(maxHeight: height == .fit ? nil : .infinity, alignment: .top)
            .clipped()
        }
        .padding(.bottom, height == .fit ? MawaruTokens.Space.l : 0)
        .background(GeometryReader { g in Color.clear.preference(key: SheetHeightKey.self, value: g.size.height) })
        .onPreferenceChange(SheetHeightKey.self) { h in if h > 0 { fitHeight = h } }
        .frame(maxHeight: height == .fit ? nil : .infinity, alignment: .top)
        .presentationDetents(detents)
        .presentationDragIndicator(.visible)
        .presentationBackground(Mw.raised)
        .presentationCornerRadius(MawaruTokens.Radius.sheet)
        .presentationContentInteraction(.scrolls)
    }

    private var detents: Set<PresentationDetent> {
        switch height {
        case .fit: [.height(fitHeight)]
        case .halfAndFull: [.medium, .large]
        case .full: [.large]
        }
    }

    private func header(_ page: Page) -> some View {
        HStack(spacing: 0) {
            if nav.canGoBack {
                BarIcon(.arrowBack, label: KitText.get("back", language)) { nav.pop() }
                    .accessibilityIdentifier("sheet-back")
            } else {
                BarIcon(.close, label: KitText.get("close", language)) { dismiss() }
                    .accessibilityIdentifier("sheet-close")
            }
            Spacer()
            if let action = confirm?(page) {
                Button(action: action) {
                    MawaruIconView(.check, size: MawaruTokens.Layout.iconButtonIcon)
                        .foregroundStyle(Mw.panel)
                        .frame(width: MawaruTokens.Layout.iconButton, height: MawaruTokens.Layout.iconButton)
                        .background(Circle().fill(Mw.ink))
                }
                .buttonStyle(.plain)
                .accessibilityLabel(KitText.get("done", language))
            } else {
                Color.clear.frame(width: MawaruTokens.Layout.iconButton, height: MawaruTokens.Layout.iconButton)
            }
        }
        .overlay {
            // タイトルは縦に入れ替わる：進むと下から上がってきて古い文字は上へ抜け、戻ると逆
            Text(title(page))
                .mawaruFont(.barTitle)
                .lineLimit(1)
                .id(title(page))
                .transition(.asymmetric(
                    insertion: .move(edge: nav.forward ? .bottom : .top).combined(with: .opacity),
                    removal: .move(edge: nav.forward ? .top : .bottom).combined(with: .opacity)
                ))
                .padding(.horizontal, MawaruTokens.Layout.iconButton + MawaruTokens.Space.s)
                .clipped()
                .accessibilityAddTraits(.isHeader)
        }
        .padding(.horizontal, MawaruTokens.Space.l)
        .padding(.top, MawaruTokens.Space.l + MawaruTokens.Space.xs)
        .padding(.bottom, MawaruTokens.Space.l)
    }
}

private struct SheetHeightKey: PreferenceKey {
    static let defaultValue: CGFloat = 0
    static func reduce(value: inout CGFloat, nextValue: () -> CGFloat) { value = max(value, nextValue()) }
}
