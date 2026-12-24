import MawaruUI
import SwiftUI

/*
 * Motion タブ（Android 版と同じく、ページに進まずその場で試す一覧）。
 * 動きは iOS 標準のアニメーション（.smooth・.snappy・.bouncy・.default）。キットの Spring の値には合わせない（2026-12-07 Kinari）。
 * 画面と画面のあいだは iOS 標準の遷移（push・シートの中の push・タブ）なので、実物を開く。
 * 触覚は iOS 標準の sensoryFeedback。
 */
struct MotionList: View {
    let onDemo: (ContainerDemo) -> Void
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var disclosed = false

    var body: some View {
        List {
            Section {
                SlideRow(key: "m-smooth", title: t("ios_anim_smooth"), supporting: t("ios_anim_smooth_row"), animation: .smooth)
                SlideRow(key: "m-snappy", title: t("ios_anim_snappy"), supporting: t("ios_anim_snappy_row"), animation: .snappy)
                SlideRow(key: "m-bouncy", title: t("ios_anim_bouncy"), supporting: t("ios_anim_bouncy_row"), animation: .bouncy)
                SlideRow(key: "m-default", title: t("ios_anim_default"), supporting: t("ios_anim_default_row"), animation: .default)
            } header: {
                VStack(alignment: .leading, spacing: MawaruTokens.Space.s) {
                    Text(t("motion_intro")).mawaruFont(.supporting).textCase(nil)
                    Text(t("ios_motion_presets")).mawaruFont(.label)
                }
            }

            Section {
                DisclosureGroup(isExpanded: $disclosed) {
                    ForEach(1...3, id: \.self) { i in Text(t("row_n", i)).mawaruFont(.body) }
                } label: {
                    Lines(title: t("ios_disclosure"), supporting: t("ios_disclosure_row"))
                }
                .accessibilityIdentifier("row-m-open-close")
            } header: { header("motion_open_close") }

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

            Section {
                HapticRow(key: "m-success", title: t("ios_haptic_success"), supporting: t("ios_haptic_success_row"), feedback: .success)
                HapticRow(key: "m-warning", title: t("ios_haptic_warning"), supporting: t("ios_haptic_warning_row"), feedback: .warning)
                HapticRow(key: "m-error", title: t("ios_haptic_error"), supporting: t("ios_haptic_error_row"), feedback: .error)
                HapticRow(key: "m-selection", title: t("ios_haptic_selection"), supporting: t("ios_haptic_selection_row"), feedback: .selection)
                HapticRow(key: "m-light", title: t("ios_haptic_light"), supporting: t("ios_haptic_impact_row"), feedback: .impact(weight: .light))
                HapticRow(key: "m-medium", title: t("ios_haptic_medium"), supporting: t("ios_haptic_impact_row"), feedback: .impact(weight: .medium))
                HapticRow(key: "m-heavy", title: t("ios_haptic_heavy"), supporting: t("ios_haptic_impact_row"), feedback: .impact(weight: .heavy))
            } header: { header("motion_touch") } footer: {
                Text(t("haptics_footer"))
            }

            Section {
                Lines(title: t(reduceMotion ? "reduce_on" : "reduce_off"), supporting: t("reduce_row"))
                    .accessibilityIdentifier("row-m-reduce")
            } header: { header("motion_reduce") }
        }
    }
}

/// 名前と説明の2行
private struct Lines: View {
    let title: String
    let supporting: String
    var body: some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(title).mawaruFont(.body).foregroundStyle(Color.primary)
            Text(supporting).mawaruFont(.supporting).foregroundStyle(Color.secondary)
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
                .fill(.tint)
                .frame(width: 20, height: 20)
                .frame(maxWidth: .infinity, alignment: right ? .trailing : .leading)
                .padding(4)
                .background(Color(.tertiarySystemFill), in: Capsule())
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
