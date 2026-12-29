import SwiftUI

/*
 * 色は MawaruTokens（tokens/tokens.json から生成）だけを使う。ライト・ダークは UIColor が自動で切り替える。
 * 画面側からは Mw.ink のように使う（Android の Mw.colors.ink と同じ名前）。
 */
public enum Mw {
    public typealias C = MawaruTokens.Color
    /// 地（ステータスバー・上部バーの面）
    public static let frame = C.frame
    /// 中身の面（上の角が丸い白いパネル）
    public static let panel = C.panel
    /// 一覧のカード
    public static let card = C.card
    /// シート・メニューなど浮いて重なる面
    public static let raised = C.raised
    /// 押した面・切り替えタブの溝・チップ
    public static let fill = C.fill
    /// スイッチ・スライダーの切の溝
    public static let track = C.track
    /// 切り替えタブの札
    public static let thumb = C.thumb
    /// 入力欄・検索欄の塗り
    public static let field = C.field
    public static let ink = C.ink
    public static let inkSub = C.inkSub
    public static let inkFaint = C.inkFaint
    /// シートのつまみ
    public static let grabber = C.grabber
    /// 青は「何かが起きた瞬間」だけ
    public static let accent = C.accent
    /// 赤は削除だけ
    public static let danger = C.danger
    public static let inverse = C.inverse
    public static let onInverse = C.onInverse
    public static let inverseAccent = C.inverseAccent
    /// 背景の沈み（黒 16%、ダークは 48%）。黒く覆わない
    public static let scrim = Color(UIColor { $0.userInterfaceStyle == .dark
        ? UIColor.black.withAlphaComponent(MawaruTokens.scrimOpacityDark)
        : UIColor.black.withAlphaComponent(MawaruTokens.scrimOpacityLight) })
}

/// 表示の言語。日本語ならまわるサンズ、英語なら Allo（[mawaruTheme] の sansOnly で英語もまわるサンズにできる）
public enum MawaruLanguage: String, CaseIterable, Sendable {
    case en, ja

    /// 端末の言語から
    public static var device: MawaruLanguage {
        Locale.preferredLanguages.first?.hasPrefix("ja") == true ? .ja : .en
    }

    public var locale: Locale { Locale(identifier: rawValue) }
}

private struct LanguageKey: EnvironmentKey { static let defaultValue = MawaruLanguage.device }
private struct KitFontsKey: EnvironmentKey { static let defaultValue = true }
private struct SansOnlyKey: EnvironmentKey { static let defaultValue = false }

public extension EnvironmentValues {
    /// 表示の言語（キットの文言とフォントの切り替えに使う）
    var mawaruLanguage: MawaruLanguage {
        get { self[LanguageKey.self] }
        set { self[LanguageKey.self] = newValue }
    }
    /// true ならキットのフォント（Allo・まわるサンズ）、false なら端末の標準フォント
    var mawaruKitFonts: Bool {
        get { self[KitFontsKey.self] }
        set { self[KitFontsKey.self] = newValue }
    }
    /// true なら英語でもまわるサンズ（言語で書体を変えない）。false なら英語は Allo
    var mawaruSansOnly: Bool {
        get { self[SansOnlyKey.self] }
        set { self[SansOnlyKey.self] = newValue }
    }
}

public extension View {
    /// キットのテーマをかける。言語・フォントと字の段（本文）をそろえる。
    /// 色は iOS 標準のまま（強調は青、スイッチは緑、地と行はシステムの色）。iOS では Android 版の色に合わせない（2026-12-07 Kinari）
    /// 文字の色は上から一律にかけない（標準のボタンの白い字・削除の赤など、OS が部品ごとに決める色を消してしまうため）
    /// sansOnly が true なら英語でもまわるサンズ（文言の言語は language のまま）
    func mawaruTheme(language: MawaruLanguage = .device, kitFonts: Bool = true, sansOnly: Bool = false) -> some View {
        MawaruFonts.register()
        return self
            .environment(\.mawaruLanguage, language)
            .environment(\.mawaruKitFonts, kitFonts)
            .environment(\.mawaruSansOnly, sansOnly)
            .environment(\.locale, language.locale)
            .mawaruFont(.body)
    }
}

/// キットの部品の文言（Android の mawaru-ui の strings.xml と同じ）
public enum KitText {
    public static func get(_ key: String, _ language: MawaruLanguage) -> String {
        (language == .ja ? KitStrings.ja[key] : nil) ?? KitStrings.en[key] ?? key
    }
}
