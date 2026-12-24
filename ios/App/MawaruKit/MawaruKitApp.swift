import MawaruUI
import SwiftUI

@main
struct MawaruKitApp: App {
    init() {
        MawaruFonts.register()
        MawaruNavigationFonts.apply(language: AppSettings.shared.language, kitFonts: AppSettings.shared.kitFonts)
    }

    var body: some Scene {
        WindowGroup {
            Themed {
                if ProcessInfo.processInfo.arguments.contains("-glassMenuLab") { GlassMenuLab() } else { RootView() }
            }
        }
    }
}

/// 設定（言語・見た目・フォント）をキットのテーマと、標準のバーの文字に渡す
struct Themed<Content: View>: View {
    @ViewBuilder var content: Content
    private var settings: AppSettings { AppSettings.shared }

    var body: some View {
        content
            .mawaruTheme(language: settings.language, kitFonts: settings.kitFonts)
            .preferredColorScheme(settings.colorScheme)
            .onChange(of: "\(settings.language.rawValue)-\(settings.kitFonts)") {
                MawaruNavigationFonts.apply(language: settings.language, kitFonts: settings.kitFonts)
            }
    }
}
