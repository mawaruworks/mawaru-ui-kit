import SwiftUI

/*
 * ドロワー（spec 4・7）：ページの上に重なって左から出る（Claude アプリと同じ）。iOS には標準がないので自前。
 * - 幅 360（画面が狭ければ右に 52 残す）。右の上下の角は丸く、左は画面の端にくっつく
 * - 後ろのページは開き具合に合わせて奥へ下がる（0.92 倍まで縮んで角が丸くなる。中心を軸に）。幕は最大 25%
 * - 指に 1:1 で追従して開閉し、離した位置と速さで開くか閉じるかが決まる（iOS のシートと同じ考え方）
 * - 閉じているときもタブのトップでは左端からのスワイプで開く（ページでは左端スワイプは戻るなので開かない）
 * - 幕のタップ・左へのスワイプで閉じる。読み上げでは「閉じる」の操作がある
 */
public struct MawaruDrawer<Drawer: View, Content: View>: View {
    @Binding var isOpen: Bool
    /// false なら左端スワイプで開かない（ページに入っているとき）
    let edgeSwipe: Bool
    let drawer: Drawer
    let content: Content

    @State private var drag: CGFloat = 0
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    public init(isOpen: Binding<Bool>, edgeSwipe: Bool = true, @ViewBuilder drawer: () -> Drawer, @ViewBuilder content: () -> Content) {
        self._isOpen = isOpen
        self.edgeSwipe = edgeSwipe
        self.drawer = drawer()
        self.content = content()
    }

    private static var corner: CGFloat { MawaruTokens.Radius.sheet }

    public var body: some View {
        GeometryReader { geo in
            let width = min(MawaruTokens.Layout.drawerWidth, geo.size.width - 52)
            let base: CGFloat = isOpen ? width : 0
            let x = min(max(base + drag, 0), width)
            let fraction = width > 0 ? x / width : 0
            ZStack(alignment: .leading) {
                content
                    .scaleEffect(1 - (1 - 0.92) * fraction)
                    .mask {
                        // 安全領域（上のステータスバー・下のホームバー）まで中身を見せたまま角を丸める
                        RoundedRectangle(cornerRadius: Self.corner * fraction, style: .continuous).ignoresSafeArea()
                    }
                    .background(Color.black.ignoresSafeArea())
                    .allowsHitTesting(!isOpen)
                    .accessibilityHidden(isOpen)

                // 幕は開いている（または指で動かしている）ときだけ置く。透明でも置いたままだと、読み上げやテストから見て画面全体を覆ってしまう
                if isOpen || drag != 0 {
                    Color.black.opacity(0.25 * fraction)
                        .ignoresSafeArea()
                        .onTapGesture { close() }
                        .accessibilityHidden(true)
                        .transition(.opacity)
                }

                drawer
                    .frame(width: width)
                    .frame(maxHeight: .infinity, alignment: .top)
                    .background(
                        UnevenRoundedRectangle(bottomTrailingRadius: Self.corner, topTrailingRadius: Self.corner, style: .continuous)
                            .fill(Mw.frame)
                            .ignoresSafeArea()
                    )
                    .offset(x: x - width)
                    .accessibilityHidden(!isOpen)
                    .accessibilityAction(.escape) { close() }

                // 閉じているとき、左端から開くための細い帯
                if edgeSwipe && !isOpen {
                    Color.clear
                        .frame(width: 20)
                        .contentShape(Rectangle())
                        .gesture(dragGesture(width: width))
                        .accessibilityHidden(true)
                }
            }
            .gesture(isOpen ? dragGesture(width: width) : nil)
            .animation(reduceMotion ? nil : MawaruTokens.Spring.spatialDefault, value: isOpen)
        }
    }

    private func dragGesture(width: CGFloat) -> some Gesture {
        DragGesture(minimumDistance: 8)
            .onChanged { v in drag = v.translation.width }
            .onEnded { v in
                let base: CGFloat = isOpen ? width : 0
                let end = base + v.predictedEndTranslation.width
                withAnimation(reduceMotion ? nil : MawaruTokens.Spring.spatialDefault) {
                    isOpen = end > width / 2
                    drag = 0
                }
            }
    }

    private func close() { isOpen = false }
}
