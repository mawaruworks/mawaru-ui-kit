import XCTest

/*
 * 見本アプリの画面をライト・ダーク × 英語・日本語で開いて画面の画像を残す。
 * CI（.github/workflows/ios.yml）が SCREENS_DIR に書いた PNG を成果物として上げる。
 * 段階4で、この画像から文字と背景のコントラストを機械で調べる検査に広げる。
 */
final class ScreensTests: XCTestCase {
    override func setUp() { continueAfterFailure = true }

    func testScreens() {
        for appearance in ["light", "dark"] {
            for language in ["en", "ja"] {
                let app = XCUIApplication()
                app.launchArguments = ["-appearance", appearance, "-language", language]
                app.launch()
                let tag = "\(appearance)-\(language)"
                let tabs = ["Components", "Containers", "Basics", "Motion"]
                for (i, _) in tabs.enumerated() {
                    // ドックのボタンは並び順で押す（名前は言語で変わる）
                    let dock = app.buttons.matching(identifier: "dock-tab-\(i)").firstMatch
                    if dock.waitForExistence(timeout: 5) { dock.tap() }
                    save(app, "\(tag)-tab\(i)")
                }
                // Basics の Text styles と Icons を開く
                app.buttons.matching(identifier: "dock-tab-2").firstMatch.tap()
                for key in ["type", "icons"] {
                    let row = app.buttons.matching(identifier: "row-\(key)").firstMatch
                    if row.waitForExistence(timeout: 5) {
                        row.tap()
                        save(app, "\(tag)-page-\(key)")
                        app.buttons.matching(identifier: "bar-back").firstMatch.tap()
                    }
                }
                app.terminate()
            }
        }
    }

    private func save(_ app: XCUIApplication, _ name: String) {
        sleep(1)
        let shot = app.screenshot()
        let attachment = XCTAttachment(screenshot: shot)
        attachment.name = name
        attachment.lifetime = .keepAlways
        add(attachment)
        if let dir = ProcessInfo.processInfo.environment["SCREENS_DIR"], !dir.isEmpty {
            try? FileManager.default.createDirectory(atPath: dir, withIntermediateDirectories: true)
            try? shot.pngRepresentation.write(to: URL(fileURLWithPath: dir).appendingPathComponent("\(name).png"))
        }
    }
}
