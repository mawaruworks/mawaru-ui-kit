import SwiftUI
import UIKit

/*
 * 文字の段（tokens.json の type。Android の MaterialTheme.typography と同じ割り当て）。
 *
 * 行の高さ（spec 5.8「Center＋Trim.Both」）：
 * SwiftUI の lineSpacing は「行と行のあいだ」にだけ足され、1行目の上と最後の行の下には足されない。
 * なので「行の高さ − フォントの高さ」を lineSpacing に渡すと、Android の Center＋Trim.Both と同じになる
 * （1行の箱はフォントの高さのまま、複数行の行送りは決めた行の高さ）。
 * 字の上下の位置はフォント側でそろえてあるので、padding や offset でずらさない。
 */
public struct MawaruTextStyle: Sendable, Hashable {
    public var size: CGFloat
    public var line: CGFloat
    public var weight: Int
    /// true なら明朝体（Android の displaySmall と同じく、目立つ表示だけ）
    public var serif: Bool = false

    public init(size: CGFloat, line: CGFloat, weight: Int, serif: Bool = false) {
        self.size = size; self.line = line; self.weight = weight; self.serif = serif
    }

    private typealias T = MawaruTokens.TypeScale
    /// 1画面に1つの目立つ表示（28/36・700）
    public static let display = MawaruTextStyle(size: T.display.size, line: T.display.line, weight: T.display.weight, serif: true)
    /// タブのトップの見出し・上部バーの大きいタイトル（22/28・600）
    public static let title = MawaruTextStyle(size: T.title.size, line: T.title.line, weight: T.title.weight)
    /// 縮んだページの見出し・シートの見出し・入力画面のタイトル（18/24・600）
    public static let barTitle = MawaruTextStyle(size: T.barTitle.size, line: T.barTitle.line, weight: T.barTitle.weight)
    /// 小見出し（本文の大きさで太字。16/24・600）
    public static let heading = MawaruTextStyle(size: T.body.size, line: T.body.line, weight: T.title.weight)
    /// 本文・一覧の行の見出し（16/24・400）
    public static let body = MawaruTextStyle(size: T.body.size, line: T.body.line, weight: T.body.weight)
    /// ボタン・ラベル・まとまりの見出し（14/20・500）
    public static let label = MawaruTextStyle(size: T.label.size, line: T.label.line, weight: T.label.weight)
    /// 補足の文・一覧の行の説明（14/20・400）
    public static let supporting = MawaruTextStyle(size: T.label.size, line: T.label.line, weight: 400)
    /// 小さい字（12/16・400）
    public static let caption = MawaruTextStyle(size: T.caption.size, line: T.caption.line, weight: T.caption.weight)
    /// 小さい字の太め（12/16・500）
    public static let captionStrong = MawaruTextStyle(size: T.caption.size, line: T.caption.line, weight: T.label.weight)

    public func weight(_ w: Int) -> MawaruTextStyle { var s = self; s.weight = w; return s }
}

public extension MawaruTextStyle {
    /// いまの言語・フォントの設定・文字の大きさの設定で UIFont を作る。
    /// [sansOnly] が true なら英語でもまわるサンズ（英字は Allo と同じ形が入っている。日本語が混ざっても丸い字で出る）
    func uiFont(language: MawaruLanguage, kitFonts: Bool, sansOnly: Bool = false, dynamicType: DynamicTypeSize?) -> UIFont {
        let scale = dynamicType.map { Self.scale(for: $0) } ?? 1
        let pt = size * scale
        if serif {
            let base = UIFont.systemFont(ofSize: pt, weight: MawaruFonts.uiWeight(weight))
            return base.fontDescriptor.withDesign(.serif).map { UIFont(descriptor: $0, size: pt) } ?? base
        }
        if !kitFonts { return MawaruFonts.system(size: pt, weight: weight) }
        return language == .ja || sansOnly ? MawaruFonts.sans(size: pt, weight: weight) : MawaruFonts.allo(size: pt, weight: weight)
    }

    /// 文字の大きさの設定（Dynamic Type）での倍率。本文の段の伸び方に合わせる
    static func scale(for size: DynamicTypeSize) -> CGFloat {
        let traits = UITraitCollection(preferredContentSizeCategory: UIContentSizeCategory(size))
        return UIFontMetrics(forTextStyle: .body).scaledValue(for: 100, compatibleWith: traits) / 100
    }
}

private struct MawaruFontModifier: ViewModifier {
    let style: MawaruTextStyle
    /// false なら文字の大きさの設定で大きくしない（アイコン丸の頭文字など）
    let scales: Bool
    @Environment(\.mawaruLanguage) private var language
    @Environment(\.mawaruKitFonts) private var kitFonts
    @Environment(\.mawaruSansOnly) private var sansOnly
    @Environment(\.dynamicTypeSize) private var dynamicType

    func body(content: Content) -> some View {
        let font = style.uiFont(language: language, kitFonts: kitFonts, sansOnly: sansOnly, dynamicType: scales ? dynamicType : nil)
        let scale = scales ? MawaruTextStyle.scale(for: dynamicType) : 1
        content
            .font(Font(font))
            .lineSpacing(max(0, style.line * scale - font.lineHeight))
    }
}

public extension View {
    /// キットの文字の段で描く（フォント・palt・行の高さの配り方込み）
    func mawaruFont(_ style: MawaruTextStyle, scales: Bool = true) -> some View {
        modifier(MawaruFontModifier(style: style, scales: scales))
    }
}
