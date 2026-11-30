import SwiftUI
import UIKit

/*
 * 確認と取り消し（spec 4）。
 * - 確認ダイアログ・入力ダイアログ・操作の選択肢は iOS 標準（.alert / .confirmationDialog）。削除は destructive（赤）
 * - 取り消し札：削除の直後に下から出る。反転色（inverse）の角 16 の札に文言と「元に戻す」（inverseAccent）。
 *   4 秒で自動で消え、下へはらっても消える。Android の Snackbar と同じ役目を iOS に合う形で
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
        withAnimation(MawaruTokens.Spring.spatialDefault) {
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
        withAnimation(MawaruTokens.Spring.spatialFast) { item = nil }
    }

    func perform() {
        item?.action?()
        hide()
    }
}

private struct UndoHost: ViewModifier {
    let center: UndoCenter
    @State private var drag: CGFloat = 0

    func body(content: Content) -> some View {
        content.overlay(alignment: .bottom) {
            if let item = center.item {
                HStack(spacing: MawaruTokens.Space.s) {
                    Text(item.message)
                        .mawaruFont(.supporting)
                        .foregroundStyle(Mw.onInverse)
                        .frame(maxWidth: .infinity, alignment: .leading)
                    if let label = item.actionLabel {
                        Button(label) { center.perform() }
                            .mawaruFont(.label)
                            .foregroundStyle(Mw.inverseAccent)
                            .buttonStyle(.plain)
                            .padding(.horizontal, MawaruTokens.Space.s)
                            .frame(minHeight: MawaruTokens.Layout.iconButton)
                    }
                }
                .padding(.leading, MawaruTokens.Space.l)
                .padding(.trailing, MawaruTokens.Space.s)
                .frame(minHeight: 48)
                .background(RoundedRectangle(cornerRadius: MawaruTokens.Radius.toast, style: .continuous).fill(Mw.inverse))
                .frame(maxWidth: MawaruTokens.Layout.undoMaxWidth)
                .padding(.horizontal, MawaruTokens.Space.l)
                .padding(.bottom, MawaruTokens.Space.s)
                .offset(y: max(0, drag))
                .gesture(DragGesture()
                    .onChanged { drag = $0.translation.height }
                    .onEnded { v in
                        if v.predictedEndTranslation.height > 40 { center.hide() }
                        withAnimation(MawaruTokens.Spring.spatialFast) { drag = 0 }
                    })
                .transition(.move(edge: .bottom).combined(with: .opacity))
                .id(item.id)
                .accessibilityElement(children: .combine)
            }
        }
    }
}

public extension View {
    /// 取り消し札を出す場所（ふつうは画面のいちばん外、ドックの上）
    func mawaruUndoHost(_ center: UndoCenter) -> some View { modifier(UndoHost(center: center)) }
}

public extension MawaruIcon {
    /// iOS 標準のメニューなど、画像しか置けないところに渡す形（色は文字色に合わせて変わる）
    func uiImage(size: CGFloat = 24) -> UIImage {
        let path = SVGPathCache.path(for: self).cgPath
        let scale = size / 24
        let renderer = UIGraphicsImageRenderer(size: CGSize(width: size, height: size))
        let image = renderer.image { ctx in
            let c = ctx.cgContext
            c.scaleBy(x: scale, y: scale)
            c.addPath(path)
            c.setStrokeColor(UIColor.black.cgColor)
            c.setFillColor(UIColor.black.cgColor)
            if isFilled {
                c.fillPath()
            } else {
                c.setLineWidth(MawaruIconView.stroke)
                c.setLineCap(.round)
                c.setLineJoin(.round)
                c.strokePath()
            }
        }
        return image.withRenderingMode(.alwaysTemplate)
    }

    /// SwiftUI の Image として（標準のメニューの項目の Label などに）
    var image: Image { Image(uiImage: uiImage()) }
}
