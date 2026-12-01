import MawaruUI
import SwiftUI

/// ⋮ → Settings：言語・見た目・フォント。段階2でキットのシートのヘッダー（つまみ・丸い ×・中央のタイトル）にする
struct SettingsSheet: View {
    @Environment(\.dismiss) private var dismiss
    private var settings: AppSettings { AppSettings.shared }

    var body: some View {
        ScrollView {
            VStack(spacing: 0) {
                HStack {
                    BarIcon(.close, label: t("close")) { dismiss() }
                    Spacer()
                }
                .overlay { Text(t("settings")).mawaruFont(.barTitle) }
                .padding(.horizontal, MawaruTokens.Space.l)
                .padding(.top, MawaruTokens.Space.l)

                SectionLabel(t("language"))
                choice(t("language_system"), settings.languageChoice == nil, 0, 3) { settings.languageChoice = nil }
                choice("English", settings.languageChoice == .en, 1, 3) { settings.languageChoice = .en }
                choice("日本語", settings.languageChoice == .ja, 2, 3) { settings.languageChoice = .ja }
                SectionFooter(t("language_footer"))

                SectionLabel(t("appearance"))
                choice(t("appearance_system"), settings.appearance == .system, 0, 3) { settings.appearance = .system }
                choice(t("appearance_light"), settings.appearance == .light, 1, 3) { settings.appearance = .light }
                choice(t("appearance_dark"), settings.appearance == .dark, 2, 3) { settings.appearance = .dark }

                SectionLabel(t("kit_fonts"))
                PlainRow(t("kit_fonts"), supporting: t("kit_fonts_row"), shape: groupShape(0, 1)) {
                    EmptyView()
                } trailing: {
                    Toggle("", isOn: Binding(get: { settings.kitFonts }, set: { settings.kitFonts = $0 }))
                        .labelsHidden()
                        .tint(Mw.ink)
                }
            }
            .padding(.bottom, MawaruTokens.Space.xxxl)
        }
        .background(Mw.raised)
        .presentationDetents([.medium, .large])
        .presentationDragIndicator(.visible)
        .presentationBackground(Mw.raised)
        .presentationCornerRadius(MawaruTokens.Radius.sheet)
    }

    private func choice(_ title: String, _ on: Bool, _ i: Int, _ n: Int, _ pick: @escaping () -> Void) -> some View {
        PlainRow(title, shape: groupShape(i, n), action: pick) {
            EmptyView()
        } trailing: {
            if on { MawaruIconView(.check).foregroundStyle(Mw.ink) }
        }
        .padding(.bottom, MawaruTokens.Layout.groupGap)
        .accessibilityAddTraits(on ? .isSelected : [])
    }
}
