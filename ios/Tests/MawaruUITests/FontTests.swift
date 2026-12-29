import XCTest
import UIKit
@testable import MawaruUI

/// 書体の選び方：英語は Allo、日本語と sansOnly はまわるサンズ
final class FontTests: XCTestCase {
    override func setUp() { MawaruFonts.register() }

    func testEnglishIsAlloByDefault() {
        let f = MawaruTextStyle.body.uiFont(language: .en, kitFonts: true, dynamicType: nil)
        XCTAssertFalse(f.fontName.hasPrefix("MawaruMaruSans"), f.fontName)
    }

    func testJapaneseIsSans() {
        let f = MawaruTextStyle.body.uiFont(language: .ja, kitFonts: true, dynamicType: nil)
        XCTAssertTrue(f.fontName.hasPrefix("MawaruMaruSans"), f.fontName)
    }

    func testSansOnlyMakesEnglishSans() {
        let f = MawaruTextStyle.body.uiFont(language: .en, kitFonts: true, sansOnly: true, dynamicType: nil)
        XCTAssertTrue(f.fontName.hasPrefix("MawaruMaruSans"), f.fontName)
    }

    func testSystemFontsWinOverSansOnly() {
        let f = MawaruTextStyle.body.uiFont(language: .en, kitFonts: false, sansOnly: true, dynamicType: nil)
        XCTAssertFalse(f.fontName.hasPrefix("MawaruMaruSans"), f.fontName)
    }
}
