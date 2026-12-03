import MawaruUI
import SwiftUI

/*
 * Motion タブ（Android の ui/MotionTab.kt と同じく、ページに進まずその場で試す一覧）。
 * 行をタップすると、キットの動きのトークン（MawaruTokens.Spring）で動く。
 * 画面と画面のあいだは iOS 標準の遷移（push・シートの中の push・タブ）なので、実物を開く。
 * 触覚は iOS 標準の sensoryFeedback。
 */
struct MotionList: View {
    let onDemo: (ContainerDemo) -> Void
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    var body: some View {
        let S = MawaruTokens.Spring.self
        List {
            Section {
                SlideRow(key: "m-fast", title: t("speed_fast"), supporting: t("spring_spec", 1400, "0.9"), animation: S.spatialFast)
                SlideRow(key: "m-default", title: t("speed_default"), supporting: t("spring_spec", 700, "0.9"), animation: S.spatialDefault)
                SlideRow(key: "m-slow", title: t("speed_slow"), supporting: t("spring_spec", 300, "0.9"), animation: S.spatialSlow)
            } header: {
                VStack(alignment: .leading, spacing: MawaruTokens.Space.s) {
                    Text(t("motion_intro")).mawaruFont(.supporting).textCase(nil)
                    Text(t("motion_speed")).mawaruFont(.label)
                }
            }
            .listRowBackground(Mw.card)

            Section {
                SlideRow(key: "m-springy", title: t("feel_springy"), supporting: t("feel_springy_row"), animation: S.spatialDefault)
                FadeRow()
            } header: { header("motion_feel") }
            .listRowBackground(Mw.card)

            Section { OpenCloseRow() } header: { header("motion_open_close") }
                .listRowBackground(Mw.card)

            Section {
                NavigationLink(value: "k-page") {
                    Lines(title: t("entry_page"), supporting: t("next_page_row"))
                }
                .accessibilityIdentifier("row-m-page")
                Button { onDemo(.steps) } label: {
                    Lines(title: t("entry_steps"), supporting: t("steps_row"))
                }
                .accessibilityIdentifier("row-m-steps")
                Lines(title: t("switching_tabs"), supporting: t("switching_tabs_row"))
            } header: { header("motion_between") }
            .listRowBackground(Mw.card)

            Section {
                HapticRow(key: "m-confirm", title: t("haptic_confirm"), supporting: t("haptic_confirm_row"), feedback: .success)
                HapticRow(key: "m-long-press", title: t("haptic_long_press"), supporting: t("haptic_long_press_row"), feedback: .impact(weight: .medium))
                HapticRow(key: "m-fine-tick", title: t("haptic_fine_tick"), supporting: t("haptic_fine_tick_row"), feedback: .selection)
            } header: { header("motion_touch") } footer: {
                Text(t("haptics_footer")).mawaruFont(.supporting)
            }
            .listRowBackground(Mw.card)

            Section {
                Lines(title: t(reduceMotion ? "reduce_on" : "reduce_off"), supporting: t("reduce_row"))
                    .accessibilityIdentifier("row-m-reduce")
            } header: { header("motion_reduce") }
            .listRowBackground(Mw.card)
        }
        .scrollContentBackground(.hidden)
        .background(Mw.frame)
    }
}

/// 名前と説明の2行
private struct Lines: View {
    let title: String
    let supporting: String
    var body: some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(title).mawaruFont(.body).foregroundStyle(Mw.ink)
            Text(supporting).mawaruFont(.supporting).foregroundStyle(Mw.inkSub)
        }
        .multilineTextAlignment(.leading)
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(.vertical, 2)
    }
}

/// 見本の行：上に名前と値、下に動く見本。行のどこを押しても動く
private struct DemoRow<Demo: View>: View {
    let key: String
    let title: String
    let supporting: String
    let action: () -> Void
    @ViewBuilder var demo: Demo

    var body: some View {
        Button(action: action) {
            VStack(alignment: .leading, spacing: MawaruTokens.Space.m) {
                Lines(title: title, supporting: supporting)
                demo
            }
            .padding(.vertical, MawaruTokens.Space.xs)
        }
        .accessibilityIdentifier("row-\(key)")
    }
}

/// 溝の上の丸が、押すたびに端から端へ動く
private struct SlideRow: View {
    let key: String
    let title: String
    let supporting: String
    let animation: Animation
    @State private var right = false

    var body: some View {
        DemoRow(key: key, title: title, supporting: supporting, action: { withAnimation(animation) { right.toggle() } }) {
            Circle()
                .fill(Mw.ink)
                .frame(width: 20, height: 20)
                .frame(maxWidth: .infinity, alignment: right ? .trailing : .leading)
                .padding(4)
                .background(Mw.track.opacity(0.5), in: Capsule())
        }
    }
}

/// 色と透明度：帯が濃くなったり薄くなったりする（弾まない）
private struct FadeRow: View {
    @State private var on = true
    var body: some View {
        DemoRow(key: "m-smooth", title: t("feel_smooth"), supporting: t("feel_smooth_row"),
                action: { withAnimation(MawaruTokens.Spring.effectsDefault) { on.toggle() } }) {
            Capsule().fill(on ? Mw.ink : Mw.track).frame(height: 28)
        }
    }
}

/// 開くときは Default、閉じるときは Fast
private struct OpenCloseRow: View {
    @State private var open = false
    var body: some View {
        DemoRow(key: "m-open-close", title: t("open_close"), supporting: t("open_close_row"), action: {
            withAnimation(open ? MawaruTokens.Spring.spatialFast : MawaruTokens.Spring.spatialDefault) { open.toggle() }
        }) {
            RoundedRectangle(cornerRadius: MawaruTokens.Radius.menuItem, style: .continuous)
                .fill(Mw.track)
                .frame(height: open ? 96 : 0)
        }
    }
}

/// 押すと iOS 標準の触覚が鳴る
private struct HapticRow: View {
    let key: String
    let title: String
    let supporting: String
    let feedback: SensoryFeedback
    @State private var count = 0

    var body: some View {
        Button { count += 1 } label: { Lines(title: title, supporting: supporting) }
            .sensoryFeedback(feedback, trigger: count)
            .accessibilityIdentifier("row-\(key)")
    }
}
