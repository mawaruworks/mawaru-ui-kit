import MawaruUI
import Observation
import SwiftUI

/// 見本アプリの設定（⋮ → Settings）。端末に保存する
@Observable
final class AppSettings {
    static let shared = AppSettings()

    enum Appearance: String, CaseIterable { case system, light, dark }

    /// nil なら端末の言語
    var languageChoice: MawaruLanguage? {
        didSet { UserDefaults.standard.set(languageChoice?.rawValue, forKey: "language") }
    }
    var appearance: Appearance {
        didSet { UserDefaults.standard.set(appearance.rawValue, forKey: "appearance") }
    }
    var kitFonts: Bool {
        didSet { UserDefaults.standard.set(kitFonts, forKey: "kitFonts") }
    }

    var language: MawaruLanguage { languageChoice ?? .device }

    var colorScheme: ColorScheme? {
        switch appearance {
        case .system: nil
        case .light: .light
        case .dark: .dark
        }
    }

    private init() {
        let d = UserDefaults.standard
        languageChoice = d.string(forKey: "language").flatMap(MawaruLanguage.init(rawValue:))
        appearance = d.string(forKey: "appearance").flatMap(Appearance.init(rawValue:)) ?? .system
        kitFonts = d.object(forKey: "kitFonts") as? Bool ?? true
    }
}

/// 見本アプリの文言（キーは Android の strings.xml と同じ）。いまの言語で引く
func t(_ key: String, _ args: CVarArg...) -> String {
    let lang = AppSettings.shared.language
    let s = (lang == .ja ? AppStrings.ja[key] : nil) ?? AppStrings.en[key] ?? KitText.get(key, lang)
    return args.isEmpty ? s : String(format: s, locale: lang.locale, arguments: args)
}
