import MawaruUI
import SwiftUI

@main
struct MawaruKitApp: App {
    init() { MawaruFonts.register() }

    var body: some Scene {
        WindowGroup {
            Themed { RootView() }
        }
    }
}

/// 設定（言語・見た目・フォント）をキットのテーマに渡す
struct Themed<Content: View>: View {
    @ViewBuilder var content: Content
    private var settings: AppSettings { AppSettings.shared }

    var body: some View {
        content
            .mawaruTheme(language: settings.language, kitFonts: settings.kitFonts)
            .preferredColorScheme(settings.colorScheme)
    }
}
