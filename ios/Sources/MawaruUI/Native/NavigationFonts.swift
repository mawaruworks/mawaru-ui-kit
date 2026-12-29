import SwiftUI
import UIKit

/*
 * iOS 標準のナビゲーションバー・タブバーの文字だけをキットのフォントにする。
 * 面・ガラス（Liquid Glass）・動き・大きいタイトルの縮み方は OS のまま触らない。
 * 文字の大きさは iOS 標準と同じく「文字の大きさの設定」（Dynamic Type）で伸びる。
 * 外観（appearance）は新しく作られるバーにだけ効くので、言語やフォントの設定を変えたら
 * 呼ぶ側でバーを作り直す（見本アプリは TabView に .id を付けている）。
 */
public enum MawaruNavigationFonts {
    @MainActor
    /// sansOnly が true なら英語でもまわるサンズ（[mawaruTheme] の sansOnly と同じにする）
    public static func apply(language: MawaruLanguage, kitFonts: Bool, sansOnly: Bool = false) {
        func font(_ style: MawaruTextStyle, _ text: UIFont.TextStyle) -> UIFont {
            UIFontMetrics(forTextStyle: text).scaledFont(for: style.uiFont(language: language, kitFonts: kitFonts, sansOnly: sansOnly, dynamicType: nil))
        }
        // 大きいタイトルは Android の大きいタイトルと同じ 28・700、縮んだタイトルは barTitle（18・600）
        let large = font(MawaruTextStyle(size: 28, line: 36, weight: 700), .largeTitle)
        let inline = font(.barTitle, .headline)
        let tab = font(MawaruTextStyle(size: 10, line: 12, weight: 500), .caption2)

        let bar = UINavigationBar.appearance()
        bar.largeTitleTextAttributes = [.font: large]
        bar.titleTextAttributes = [.font: inline]
        UITabBarItem.appearance().setTitleTextAttributes([.font: tab], for: .normal)
        UIBarButtonItem.appearance().setTitleTextAttributes([.font: font(.body, .body)], for: .normal)
    }
}
