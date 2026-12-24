import SwiftUI
import UIKit

/*
 * 取り消し札（spec 4）。iOS に標準の部品がないので、キットで唯一の自前の器として残す。
 * 見た目は自前で描かず、iOS 26 のガラス（glassEffect）の面に乗せる。
 * - 削除などの直後に下から出て、4 秒で消える。下へはらっても消える
 * - 右に「元に戻す」などの操作を1つ置ける。読み上げでは出た瞬間に文言を読む
 * 置き場所は NavigationStack の外側（タブバーの上に出る）。
 */
@Observable
@MainActor
public final class UndoCenter {
    public struct Item: Identifiable, Equatable {
        public let id = UUID()
        public let message: String
        public let actionLabel: String?
        let action: (() -> Void)?
        public static func == (a: Item, b: Item) -> Bool { a.id == b.id }
    }

    public private(set) var item: Item?
    private var hideTask: Task<Void, Never>?

    public init() {}

    /// 札を出す。action を渡すと右にその操作（ふつうは「元に戻す」）
    public func show(_ message: String, actionLabel: String? = nil, action: (() -> Void)? = nil) {
        hideTask?.cancel()
        withAnimation(.smooth) {
            item = Item(message: message, actionLabel: actionLabel, action: action)
        }
        UIAccessibility.post(notification: .announcement, argument: message)
        hideTask = Task { [weak self] in
            try? await Task.sleep(for: .seconds(4))
            guard !Task.isCancelled else { return }
            self?.hide()
        }
    }

    public func hide() {
        hideTask?.cancel()
        withAnimation(.smooth) { item = nil }
    }

    func perform() {
        item?.action?()
        hide()
    }
}

private struct UndoHost: ViewModifier {
    let center: UndoCenter
    let above: CGFloat

    func body(content: Content) -> some View {
        content.overlay(alignment: .bottom) {
            if let item = center.item {
                HStack(spacing: MawaruTokens.Space.s) {
                    Text(item.message)
                        .mawaruFont(.supporting)
                        .frame(maxWidth: .infinity, alignment: .leading)
                    if let label = item.actionLabel {
                        Button(label) { center.perform() }
                            .mawaruFont(.label)
                            .buttonStyle(.borderless)
                            .accessibilityIdentifier("undo-action")
                    }
                }
                .padding(.horizontal, MawaruTokens.Space.xl)
                .frame(minHeight: 48)
                .glassEffect(.regular.interactive(), in: .capsule)
                .frame(maxWidth: MawaruTokens.Layout.undoMaxWidth)
                .padding(.horizontal, MawaruTokens.Space.l)
                .padding(.bottom, MawaruTokens.Space.s + above)
                .gesture(DragGesture().onEnded { v in
                    if v.predictedEndTranslation.height > 40 { center.hide() }
                })
                .transition(.move(edge: .bottom).combined(with: .opacity))
                .id(item.id)
                .accessibilityElement(children: .contain)
            }
        }
    }
}

public extension View {
    /// 取り消し札を出す場所。above は下にあるもの（タブバーなど）の高さで、札はその上に出る
    /// （Android 版はタブの高さ＋余白の分だけ上に出す。Kinari 2026-12-24「Kotlinと違う」）
    func mawaruUndoHost(_ center: UndoCenter, above: CGFloat = 0) -> some View { modifier(UndoHost(center: center, above: above)) }
}
