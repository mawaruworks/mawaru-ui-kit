import SwiftUI
import UIKit

/*
 * 自作のタブバー（試作。Kinari 2026-12-24「枠内にある時は、はんぶんだけ Fill になる」）。
 *
 * 標準のタブバーでは、なぞっているあいだのレンズの位置をアプリが知れず、レンズの中だけ絵を変えられない。
 * ここでは線の絵（外）と塗りの絵（中）を重ね、塗りのほうをレンズの形で切り抜く。
 * レンズに半分かかったタブは、かかった部分だけ塗りになる。
 *
 * - 選んでいる印はガラスのレンズ。押すとふくらみ、指でなぞるとついてきて、動かす速さで横に伸びる
 * - 離すと近いタブに吸い付く。ほかのタブを押せば、そこへすべって移る
 * 標準のタブバーにある「スクロールで小さくなる」などはない。
 */

public struct GlassTabItem {
    public var title: String
    /// 外（線）の絵
    public var icon: Image
    /// レンズの中（塗り）の絵
    public var filledIcon: Image

    public init(_ title: String, icon: Image, filledIcon: Image) {
        self.title = title
        self.icon = icon
        self.filledIcon = filledIcon
    }
}

public struct GlassTabBar: View {
    let items: [GlassTabItem]
    @Binding var selection: Int
    /// レンズの中の色
    let tint: Color

    @State private var dragX: CGFloat?
    @State private var pressing = false
    @State private var stretch: CGFloat = 0
    @State private var startedOnLens = false

    private let height: CGFloat = 62
    private let inset: CGFloat = 4

    public init(_ items: [GlassTabItem], selection: Binding<Int>, tint: Color = .accentColor) {
        self.items = items
        _selection = selection
        self.tint = tint
    }

    public var body: some View {
        GeometryReader { proxy in
            let count = max(items.count, 1)
            let slot = (proxy.size.width - inset * 2) / CGFloat(count)
            let restX = inset + slot * CGFloat(selection)
            let x = dragX.map { min(max($0 - slot / 2, inset), proxy.size.width - inset - slot) } ?? restX
            let grow: CGFloat = pressing ? 1.12 : 1
            let lensWidth = slot * grow * (1 + stretch)
            let lensHeight = (height - inset * 2) * grow * (1 - stretch * 0.4)
            // レンズの真ん中（伸び縮みは真ん中を基準）
            let lensMid = x + slot / 2

            ZStack(alignment: .leading) {
                // レンズ：止まっているときはうすい面、押すとガラスになる
                Capsule()
                    .fill(Color.primary.opacity(pressing ? 0 : 0.08))
                    .frame(width: lensWidth, height: lensHeight)
                    .glassEffect(pressing ? .clear : .identity, in: Capsule())
                    .position(x: lensMid, y: height / 2)

                // 外：線の絵。レンズの中は消す（塗りと線が二重にならないように）
                row(slot: slot, inside: false)
                    .mask {
                        ZStack {
                            Rectangle()
                            Capsule()
                                .frame(width: lensWidth, height: lensHeight)
                                .position(x: lensMid, y: height / 2)
                                .blendMode(.destinationOut)
                        }
                        .compositingGroup()
                    }
                // 中：塗りの絵。レンズの形で切り抜くので、半分かかったタブは半分だけ塗りになる
                row(slot: slot, inside: true)
                    .mask {
                        Capsule()
                            .frame(width: lensWidth, height: lensHeight)
                            .position(x: lensMid, y: height / 2)
                    }
            }
            .frame(width: proxy.size.width, height: height)
            .contentShape(Capsule())
            .gesture(
                DragGesture(minimumDistance: 0)
                    .onChanged { v in
                        if !pressing {
                            startedOnLens = abs(v.startLocation.x - (restX + slot / 2)) < slot / 2
                            withAnimation(.spring(response: 0.25, dampingFraction: 0.7)) { pressing = true }
                        }
                        // 印の上から始めたらなぞって動かす。ほかの所は、少し動いたらなぞる、動かなければ離したときにそこへ
                        if startedOnLens || abs(v.translation.width) > 8 {
                            withAnimation(.spring(response: 0.22, dampingFraction: 0.75)) {
                                dragX = v.location.x
                                stretch = min(abs(v.velocity.width) / 3000, 0.22)
                            }
                        }
                    }
                    .onEnded { v in
                        let target = min(max(Int((v.location.x - inset) / slot), 0), count - 1)
                        if target != selection { UISelectionFeedbackGenerator().selectionChanged() }
                        withAnimation(.spring(response: 0.38, dampingFraction: 0.68)) {
                            selection = target
                            dragX = nil
                            pressing = false
                            stretch = 0
                        }
                    }
            )
        }
        .frame(height: height)
        .glassEffect(.regular, in: Capsule())
        .accessibilityElement(children: .ignore)
        .accessibilityRepresentation {
            HStack {
                ForEach(items.indices, id: \.self) { i in
                    Button(items[i].title) { selection = i }
                        .accessibilityAddTraits(i == selection ? [.isSelected] : [])
                }
            }
        }
    }

    private func row(slot: CGFloat, inside: Bool) -> some View {
        HStack(spacing: 0) {
            ForEach(items.indices, id: \.self) { i in
                VStack(spacing: 2) {
                    (inside ? items[i].filledIcon : items[i].icon)
                        .resizable()
                        .scaledToFit()
                        .frame(width: 26, height: 26)
                    Text(items[i].title).font(.system(size: 10, weight: .semibold))
                }
                .foregroundStyle(inside ? tint : Color(uiColor: .label))
                .frame(width: slot, height: height - inset * 2)
            }
        }
        .padding(.horizontal, inset)
        .allowsHitTesting(false)
    }
}
