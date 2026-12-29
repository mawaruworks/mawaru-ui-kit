import MawaruUI
import SwiftUI

@main
struct MawaruKitApp: App {
    init() {
        MawaruFonts.register()
        MawaruNavigationFonts.apply(language: AppSettings.shared.language, kitFonts: AppSettings.shared.kitFonts)
    }

    /// -glassMenuLab で起動すると、次からもアイコンから開くと触り比べの画面になる（-glassMenuLab off で戻す）
    static let showsGlassMenuLab: Bool = {
        let args = ProcessInfo.processInfo.arguments
        if let i = args.firstIndex(of: "-glassMenuLab") {
            let on = !(i + 1 < args.count && args[i + 1] == "off")
            UserDefaults.standard.set(on, forKey: "glassMenuLab")
        }
        return UserDefaults.standard.bool(forKey: "glassMenuLab")
    }()

    var body: some Scene {
        WindowGroup {
            Themed {
                if Self.showsGlassMenuLab { GlassLabRoot() } else { RootView() }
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
