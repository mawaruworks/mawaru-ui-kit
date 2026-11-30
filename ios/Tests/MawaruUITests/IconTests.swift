import SwiftUI
import XCTest
@testable import MawaruUI

final class IconTests: XCTestCase {
    /// どのアイコンも 24 の枠の中に形ができる（線のデータを読み違えると空か、枠から大きくはみ出す）
    func testAllIconsParse() {
        for icon in MawaruIcon.allCases {
            let box = SVGPath.parse(icon.pathData).boundingRect
            XCTAssertFalse(box.isEmpty && box.width == 0 && box.height == 0, "\(icon) が空")
            XCTAssertTrue(CGRect(x: -2, y: -2, width: 28, height: 28).contains(box), "\(icon) が枠の外 \(box)")
        }
    }

    func testArcCircle() {
        // Tabler の丸（M3 12a9 9 0 1 0 18 0a9 9 0 0 0 -18 0）は 3..21 の円
        let box = SVGPath.parse("M3 12a9 9 0 1 0 18 0a9 9 0 0 0 -18 0").boundingRect
        XCTAssertEqual(box.minX, 3, accuracy: 0.05)
        XCTAssertEqual(box.maxX, 21, accuracy: 0.05)
        XCTAssertEqual(box.minY, 3, accuracy: 0.05)
        XCTAssertEqual(box.maxY, 21, accuracy: 0.05)
    }
}

final class ContrastTests: XCTestCase {
    /// 文字色と面の色の組み合わせが、ライト・ダークとも読める濃さ（本文 4.5 以上）
    func testTextOnSurfaces() {
        let inks: [(String, Color)] = [("ink", Mw.ink), ("inkSub", Mw.inkSub)]
        let surfaces: [(String, Color)] = [("frame", Mw.frame), ("panel", Mw.panel), ("card", Mw.card), ("raised", Mw.raised), ("fill", Mw.fill), ("field", Mw.field)]
        for style in [UIUserInterfaceStyle.light, .dark] {
            let traits = UITraitCollection(userInterfaceStyle: style)
            for (iname, ink) in inks {
                for (sname, surface) in surfaces {
                    let ratio = contrast(UIColor(ink).resolvedColor(with: traits), UIColor(surface).resolvedColor(with: traits))
                    XCTAssertGreaterThanOrEqual(ratio, 4.5, "\(style == .dark ? "dark" : "light") \(iname) on \(sname) = \(ratio)")
                }
            }
        }
    }

    private func contrast(_ a: UIColor, _ b: UIColor) -> CGFloat {
        func lum(_ c: UIColor) -> CGFloat {
            var r: CGFloat = 0, g: CGFloat = 0, bl: CGFloat = 0, al: CGFloat = 0
            c.getRed(&r, green: &g, blue: &bl, alpha: &al)
            func ch(_ v: CGFloat) -> CGFloat { v <= 0.03928 ? v / 12.92 : pow((v + 0.055) / 1.055, 2.4) }
            return 0.2126 * ch(r) + 0.7152 * ch(g) + 0.0722 * ch(bl)
        }
        let la = lum(a), lb = lum(b)
        return (max(la, lb) + 0.05) / (min(la, lb) + 0.05)
    }
}
