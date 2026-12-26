import CoreText
import SwiftUI
import UIKit

/*
 * フォント（spec 5.8）。
 * - 英語の表示：Allo（可変フォント1つから太さを取り出す。SIL OFL 1.1）
 * - 日本語の表示：まわるサンズ（まる）。Regular 400・Medium 500・Bold 700 の3つ。600 を頼むと Bold で描く（Android と同じ選び方）
 * - まわるサンズはかなと約物の詰め（palt）を効かせる前提で字間を決めてあるので、必ず palt を付ける
 * どちらもライブラリに同梱し、最初に使うときに登録する（Info.plist に書かなくてよい）。
 */
public enum MawaruFonts {
    public static let alloPostScriptName = "AlloVariableFriendly-Regular"

    private static let registered: Void = {
        let names = ["AlloVariable", "MawaruMaruSans-Regular", "MawaruMaruSans-Medium", "MawaruMaruSans-Bold"]
        for name in names {
            guard let url = Bundle.module.url(forResource: name, withExtension: "ttf", subdirectory: "Fonts") else { continue }
            CTFontManagerRegisterFontsForURL(url as CFURL, .process, nil)
        }
    }()

    /// アプリの起動時に一度呼ぶ（呼ばなくても、最初に字を描くときに登録される）
    public static func register() { _ = registered }

    /// 日本語の表示に使う3つの太さのフォント（PostScript 名）。Regular 400・Medium 500・Bold 700
    public struct SansFaces: Sendable {
        public var regular: String
        public var medium: String
        public var bold: String
        public init(regular: String, medium: String, bold: String) {
            self.regular = regular; self.medium = medium; self.bold = bold
        }
        /// キットに同梱のまわるサンズ（まる）
        public static let maru = SansFaces(regular: "MawaruMaruSans-Regular", medium: "MawaruMaruSans-Medium", bold: "MawaruMaruSans-Bold")
    }

    /// 日本語の表示のフォントを差し替える口（例：角ゴシックの Wao Kaku Sans）。
    /// アプリが自分で同梱・登録したフォントの PostScript 名を、最初の画面を描く前（App の init）に入れる。何もしなければまる
    nonisolated(unsafe) public static var sansFaces: SansFaces = .maru

    /// Allo を太さ [weight]（100〜900）で
    public static func allo(size: CGFloat, weight: Int) -> UIFont {
        register()
        // 可変フォントの太さの軸 'wght'
        let wght = 0x7767_6874
        let descriptor = UIFontDescriptor(fontAttributes: [
            .name: alloPostScriptName,
            UIFontDescriptor.AttributeName(rawValue: kCTFontVariationAttribute as String): [wght: weight],
        ])
        return UIFont(descriptor: descriptor, size: size)
    }

    /// まわるサンズ（palt 付き）を太さ [weight] に近いファイルで
    public static func sans(size: CGFloat, weight: Int) -> UIFont {
        register()
        let name = switch weight {
        case ..<450: sansFaces.regular
        case ..<550: sansFaces.medium
        default: sansFaces.bold
        }
        let palt: [UIFontDescriptor.FeatureKey: Any] = [
            UIFontDescriptor.FeatureKey(rawValue: kCTFontOpenTypeFeatureTag as String): "palt",
            UIFontDescriptor.FeatureKey(rawValue: kCTFontOpenTypeFeatureValue as String): 1,
        ]
        let descriptor = UIFontDescriptor(fontAttributes: [.name: name, .featureSettings: [palt]])
        return UIFont(descriptor: descriptor, size: size)
    }

    /// 端末の標準のフォント（キットのフォントを使わないとき）
    public static func system(size: CGFloat, weight: Int) -> UIFont {
        UIFont.systemFont(ofSize: size, weight: uiWeight(weight))
    }

    static func uiWeight(_ w: Int) -> UIFont.Weight {
        switch w {
        case ..<350: .light
        case ..<450: .regular
        case ..<550: .medium
        case ..<650: .semibold
        case ..<750: .bold
        default: .heavy
        }
    }
}
