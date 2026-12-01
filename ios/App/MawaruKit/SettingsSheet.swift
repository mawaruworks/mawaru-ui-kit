import MawaruUI
import SwiftUI

/// 設定：言語・見た目・フォント。iOS 標準のシート＋Form（選択肢は inline の Picker、切り替えは Toggle、閉じるはガラスの ×）
struct SettingsSheet: View {
    @Environment(\.dismiss) private var dismiss
    private var settings: AppSettings { AppSettings.shared }

    var body: some View {
        NavigationStack {
            Form {
                Section {
                    Picker(selection: Binding(get: { settings.languageChoice }, set: { settings.languageChoice = $0 })) {
                        Text(t("language_system")).tag(MawaruLanguage?.none)
                        Text("English").tag(MawaruLanguage?.some(.en))
                        Text("日本語").tag(MawaruLanguage?.some(.ja))
                    } label: {
                        Text(t("language"))
                    }
                    .pickerStyle(.inline)
                } footer: {
                    Text(t("language_footer"))
                }

                Section {
                    Picker(selection: Binding(get: { settings.appearance }, set: { settings.appearance = $0 })) {
                        Text(t("appearance_system")).tag(AppSettings.Appearance.system)
                        Text(t("appearance_light")).tag(AppSettings.Appearance.light)
                        Text(t("appearance_dark")).tag(AppSettings.Appearance.dark)
                    } label: {
                        Text(t("appearance"))
                    }
                    .pickerStyle(.inline)
                }

                Section {
                    Toggle(isOn: Binding(get: { settings.kitFonts }, set: { settings.kitFonts = $0 })) {
                        Text(t("kit_fonts"))
                        Text(t("kit_fonts_row"))
                    }
                }
            }
            .navigationTitle(t("settings"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(role: .close) { dismiss() }
                        .accessibilityIdentifier("sheet-close")
                }
            }
        }
        .presentationDetents([.medium, .large])
    }
}
