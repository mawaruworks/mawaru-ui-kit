import SwiftUI

/*
 * 影は2段だけ（spec 5.9）。どちらも「ふちの近くの濃い層」と「広くぼかした薄い層」を真下へずらして重ねる。
 * - float：ずっと出ているもの（FAB・浮かぶドック）
 * - overlay：操作で一時的に出るもの（メニュー・FAB メニュー・ポップアップ）
 * カード・一覧の行・シート・ダイアログには付けない。ダークは同じ形で濃くする。
 * 値は tokens.json の shadow（SwiftUI の radius は CSS のぼかしの半分に換算済み）。
 */
public enum MawaruShadow: Sendable {
    case float, overlay

    var layers: [(y: CGFloat, radius: CGFloat, light: Double, dark: Double)] {
        switch self {
        case .float: MawaruTokens.Shadow.float
        case .overlay: MawaruTokens.Shadow.overlay
        }
    }
}

private struct MawaruShadowModifier: ViewModifier {
    let kind: MawaruShadow
    @Environment(\.colorScheme) private var scheme

    func body(content: Content) -> some View {
        let l = kind.layers
        let dark = scheme == .dark
        content
            .shadow(color: .black.opacity(dark ? l[0].dark : l[0].light), radius: l[0].radius, x: 0, y: l[0].y)
            .shadow(color: .black.opacity(dark ? l[1].dark : l[1].light), radius: l[1].radius, x: 0, y: l[1].y)
    }
}

public extension View {
    /// キットの影（2段のどちらか）を付ける。形のある面（背景を塗ったもの）に付ける
    func mawaruShadow(_ kind: MawaruShadow) -> some View { modifier(MawaruShadowModifier(kind: kind)) }
}
