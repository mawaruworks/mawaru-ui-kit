import SwiftUI

/*
 * 一覧の行（Android の ui/Common.kt と同じ決まり）。
 * - 設定アプリのカード：まとまりの外側の角 20・内側の角 4・行の隙間 2
 * - 見出し 16・補足 14。高さは1行 56／2行 72。左右の外の余白 16・内の余白 16
 * - 押したときは iOS の一覧と同じく行の面が fill に変わる（波紋は出さない）
 */

/// まとまりの中の位置で角を決める（先頭は上、最後は下だけ外側の丸さ）
public func groupShape(_ index: Int, _ count: Int) -> UnevenRoundedRectangle {
    let outer = MawaruTokens.Radius.group, inner = MawaruTokens.Radius.groupInner
    let top = index == 0 ? outer : inner
    let bottom = index == count - 1 ? outer : inner
    return UnevenRoundedRectangle(topLeadingRadius: top, bottomLeadingRadius: bottom, bottomTrailingRadius: bottom, topTrailingRadius: top, style: .continuous)
}

/// まとまりの見出し。小さめの文字でカードの上に置く
public struct SectionLabel: View {
    let text: String
    public init(_ text: String) { self.text = text }
    public var body: some View {
        Text(text)
            .mawaruFont(.label)
            .foregroundStyle(Mw.inkSub)
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(.leading, MawaruTokens.Space.l + MawaruTokens.Space.xs)
            .padding(.trailing, MawaruTokens.Space.l)
            .padding(.top, MawaruTokens.Space.l)
            .padding(.bottom, MawaruTokens.Space.s)
            .accessibilityAddTraits(.isHeader)
    }
}

/// まとまりの下の説明（iOS のフッター）
public struct SectionFooter: View {
    let text: String
    public init(_ text: String) { self.text = text }
    public var body: some View {
        Text(text)
            .mawaruFont(.supporting)
            .foregroundStyle(Mw.inkSub)
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(.leading, MawaruTokens.Space.l + MawaruTokens.Space.xs)
            .padding(.trailing, MawaruTokens.Space.l)
            .padding(.top, MawaruTokens.Space.s)
    }
}

/// 行の右：今の値と ›
public struct RowValue: View {
    let value: String?
    let chevron: Bool
    public init(_ value: String? = nil, chevron: Bool = true) { self.value = value; self.chevron = chevron }
    public var body: some View {
        HStack(spacing: MawaruTokens.Space.xs) {
            if let value { Text(value).mawaruFont(.body).foregroundStyle(Mw.inkSub).lineLimit(1) }
            if chevron { MawaruIconView(.chevronRight).foregroundStyle(Mw.inkFaint) }
        }
    }
}

/// 行の左のアイコン（線のまま 24）
public struct RowIcon: View {
    let icon: MawaruIcon
    public init(_ icon: MawaruIcon) { self.icon = icon }
    public var body: some View { MawaruIconView(icon, size: MawaruTokens.Layout.iconButtonIcon) }
}

/// 一覧の行。shape を渡すとカードとして描く。action が nil なら押せない行
public struct PlainRow<Leading: View, Trailing: View>: View {
    let title: String
    let supporting: String?
    let shape: UnevenRoundedRectangle?
    let selected: Bool
    let destructive: Bool
    let inset: Bool
    let action: (() -> Void)?
    let leading: Leading
    let trailing: Trailing
    @Environment(\.isEnabled) private var enabled

    public init(
        _ title: String,
        supporting: String? = nil,
        shape: UnevenRoundedRectangle? = nil,
        selected: Bool = false,
        destructive: Bool = false,
        inset: Bool = true,
        action: (() -> Void)? = nil,
        @ViewBuilder leading: () -> Leading = { EmptyView() },
        @ViewBuilder trailing: () -> Trailing = { EmptyView() }
    ) {
        self.title = title; self.supporting = supporting; self.shape = shape; self.selected = selected
        self.destructive = destructive; self.inset = inset; self.action = action
        self.leading = leading(); self.trailing = trailing()
    }

    private var content: some View {
        HStack(spacing: MawaruTokens.Space.l) {
            leading
            VStack(alignment: .leading, spacing: 0) {
                Text(title).mawaruFont(.body).foregroundStyle(destructive ? Mw.danger : Mw.ink)
                if let supporting { Text(supporting).mawaruFont(.supporting).foregroundStyle(Mw.inkSub) }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            trailing
        }
        .padding(.horizontal, MawaruTokens.Space.l)
        .padding(.vertical, MawaruTokens.Space.s + MawaruTokens.Space.xs)
        .frame(minHeight: supporting != nil ? MawaruTokens.Layout.rowHeightTwoLine : MawaruTokens.Layout.rowHeight)
        .contentShape(Rectangle())
    }

    public var body: some View {
        let clip = shape ?? UnevenRoundedRectangle(topLeadingRadius: MawaruTokens.Radius.row, bottomLeadingRadius: MawaruTokens.Radius.row, bottomTrailingRadius: MawaruTokens.Radius.row, topTrailingRadius: MawaruTokens.Radius.row, style: .continuous)
        Group {
            if let action {
                Button(action: action) { content }
                    .buttonStyle(RowPressStyle(base: background, shape: clip))
            } else {
                content.background(background, in: clip)
            }
        }
        .opacity(enabled ? 1 : 0.38)
        .padding(.horizontal, inset ? MawaruTokens.Space.l : 0)
    }

    private var background: Color {
        if selected { return Mw.fill }
        // 取り返しのつかない操作のカードは、危険の赤を 12% だけ重ねた面（Android と同じ。2026-12-01 Kinari）
        if shape != nil && destructive { return Mw.danger.opacity(0.12) }
        return shape != nil ? Mw.card : .clear
    }
}

/// iOS の一覧と同じ押したときの反応：押している間だけ面が fill になる
public struct RowPressStyle: ButtonStyle {
    let base: Color
    let shape: UnevenRoundedRectangle
    public init(base: Color, shape: UnevenRoundedRectangle) { self.base = base; self.shape = shape }
    public func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .background(configuration.isPressed ? Mw.fill : base, in: shape)
            .animation(configuration.isPressed ? nil : MawaruTokens.Spring.effectsDefault, value: configuration.isPressed)
    }
}
