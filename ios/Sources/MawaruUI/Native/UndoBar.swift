import SwiftUI
import UIKit

/*
 * 取り消し札（spec 5.5）。iOS に標準の部品がないので、キットで唯一の自前の器として残す。
 * 見た目は自前で描かず、iOS 26 のガラス（glassEffect）の面に乗せる。決めごとは Android 版の MawaruUndoBar と同じ：
 * - 幅は中身（文字と操作）の分だけで、まん中に置く。高さ 44 のカプセル
 * - 右に操作を1つ置ける（「戻す」など）。操作はカプセルの端から 4 内側の小さなカプセル（角は同心円 22 / 18）
 * - 文言の中の {name} は名前に置きかわり、長いときは名前の部分だけ「…」で切る（「を消しました」はいつも見える）
 * - 操作なしは 4 秒、操作付きは 8 秒で消える。指で触れているあいだは止まり、下へはらうと消える
 * - 次のが来たら入れ替わる。読み上げでは出た瞬間に文言を読む
 * 置き場所は NavigationStack の外側（タブバーの上に出る）。
 */
@Observable
@MainActor
public final class UndoCenter {
    public struct Item: Identifiable, Equatable {
        public let id = UUID()
        public let message: String
        public let name: String?
        public let actionLabel: String?
        public let actionIcon: MawaruIcon?
        public let actionIconAtEnd: Bool
        public let duration: Duration
        let action: (() -> Void)?
        public static func == (a: Item, b: Item) -> Bool { a.id == b.id }

        /// 読み上げ・置きかえ後の文言
        public var text: String { name.map { message.replacingOccurrences(of: UndoCenter.nameToken, with: $0) } ?? message }
    }

    public static let nameToken = "{name}"
    public static let plainDuration: Duration = .seconds(4)
    public static let actionDuration: Duration = .seconds(8)

    public private(set) var item: Item?
    private var hideTask: Task<Void, Never>?
    private var remaining: Duration = .zero
    private var startedAt: ContinuousClock.Instant?

    public init() {}

    /// 札を出す（出ているものとは入れ替わる）。
    /// - message: 文言。`{name}` を入れると name に置きかわり、長いときは名前の部分だけ切る
    /// - actionIcon: 操作に付けるアイコン（戻すは .undo を文字の前、よそへ移るのは .openOutside を文字の後ろ＝actionIconAtEnd）
    /// - duration: nil なら操作なし 4 秒・操作付き 8 秒
    public func show(
        _ message: String,
        name: String? = nil,
        actionLabel: String? = nil,
        actionIcon: MawaruIcon? = nil,
        actionIconAtEnd: Bool = false,
        duration: Duration? = nil,
        action: (() -> Void)? = nil
    ) {
        let next = Item(
            message: message, name: name, actionLabel: actionLabel, actionIcon: actionIcon,
            actionIconAtEnd: actionIconAtEnd,
            duration: duration ?? (actionLabel != nil ? Self.actionDuration : Self.plainDuration),
            action: action
        )
        withAnimation(.smooth) { item = next }
        UIAccessibility.post(notification: .announcement, argument: next.text)
        remaining = next.duration
        startTimer()
    }

    public func hide() {
        hideTask?.cancel()
        withAnimation(.smooth) { item = nil }
    }

    func perform() {
        let action = item?.action
        hide()
        action?()
    }

    /// 触れているあいだは止める
    func hold() {
        guard hideTask != nil, let startedAt else { return }
        hideTask?.cancel()
        hideTask = nil
        remaining -= ContinuousClock.now - startedAt
        self.startedAt = nil
    }

    /// 指を離したら続きから（短すぎるときは 1.5 秒は残す）
    func release() {
        guard item != nil, hideTask == nil else { return }
        remaining = max(remaining, .milliseconds(1500))
        startTimer()
    }

    private func startTimer() {
        hideTask?.cancel()
        startedAt = .now
        let wait = remaining
        hideTask = Task { [weak self] in
            try? await Task.sleep(for: wait)
            guard !Task.isCancelled else { return }
            self?.hide()
        }
    }
}

private struct UndoHost: ViewModifier {
    let center: UndoCenter
    let above: CGFloat
    let tint: Color?
    @State private var drag: CGFloat = 0
    @State private var touching = false

    func body(content: Content) -> some View {
        content.overlay(alignment: .bottom) {
            if let item = center.item {
                bar(item)
                    .frame(maxWidth: MawaruTokens.Layout.undoMaxWidth)
                    .padding(.horizontal, MawaruTokens.Space.l)
                    .padding(.bottom, MawaruTokens.Space.s + above)
                    .offset(y: drag)
                    .simultaneousGesture(
                        DragGesture(minimumDistance: 0)
                            .onChanged { v in
                                if !touching { touching = true; center.hold() }
                                drag = max(0, v.translation.height)
                            }
                            .onEnded { v in
                                touching = false
                                if v.predictedEndTranslation.height > 40 {
                                    center.hide()
                                    drag = 0
                                } else {
                                    withAnimation(.smooth) { drag = 0 }
                                    center.release()
                                }
                            }
                    )
                    .transition(.move(edge: .bottom).combined(with: .opacity))
                    .id(item.id)
            }
        }
    }

    private func bar(_ item: UndoCenter.Item) -> some View {
        HStack(spacing: MawaruTokens.Space.s) {
            message(item)
                .mawaruFont(.supporting)
                .lineLimit(item.name == nil ? 2 : 1)
            if let label = item.actionLabel {
                Button { center.perform() } label: {
                    HStack(spacing: MawaruTokens.Space.xs) {
                        if let icon = item.actionIcon, !item.actionIconAtEnd { MawaruIconView(icon, size: 18) }
                        Text(label).mawaruFont(.label).fixedSize()
                        if let icon = item.actionIcon, item.actionIconAtEnd { MawaruIconView(icon, size: 18) }
                    }
                    .padding(.horizontal, MawaruTokens.Space.m)
                    .frame(minHeight: 36)
                    .contentShape(.capsule)
                }
                .buttonStyle(.borderless)
                .foregroundStyle(tint ?? Color.accentColor)
                .accessibilityIdentifier("undo-action")
            }
        }
        .padding(.leading, 20)
        .padding(.trailing, item.actionLabel != nil ? 4 : 20)
        .frame(minHeight: 44)
        .fixedSize(horizontal: false, vertical: true)
        .glassEffect(.regular.interactive(), in: .capsule)
        .accessibilityElement(children: .contain)
    }

    @ViewBuilder
    private func message(_ item: UndoCenter.Item) -> some View {
        if let name = item.name, let range = item.message.range(of: UndoCenter.nameToken) {
            HStack(spacing: 0) {
                let before = String(item.message[..<range.lowerBound])
                let after = String(item.message[range.upperBound...])
                if !before.isEmpty { Text(before).fixedSize() }
                Text(name).truncationMode(.tail)
                if !after.isEmpty { Text(after).fixedSize() }
            }
            .accessibilityElement(children: .combine)
        } else {
            Text(item.message)
        }
    }
}

public extension View {
    /// 取り消し札を出す場所。above は下にあるもの（タブバーなど）の高さで、札はその上に出る
    /// （Android 版はタブの高さ＋余白の分だけ上に出す。Kinari 2026-12-24「Kotlinと違う」）。
    /// tint は操作（「戻す」）の色。アプリのテーマカラーを、ガラスの上で読める濃さにして渡す
    func mawaruUndoHost(_ center: UndoCenter, above: CGFloat = 0, tint: Color? = nil) -> some View {
        modifier(UndoHost(center: center, above: above, tint: tint))
    }
}
