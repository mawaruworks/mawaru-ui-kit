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
                        // ドックの下に隠れていたら上へスクロールしてから押す
                        var tries = 0
                        while !row.isHittable && tries < 4 { app.swipeUp(); tries += 1 }
                        tapAnyway(app, row, "\(tag)-\(key)")
                        save(app, "\(tag)-page-\(key)")
                        visible(app, "bar-back").tap()
                    }
                }
                // 器：検索（その場で変形）・シートの中で進む・ドロワー・設定
                app.buttons.matching(identifier: "dock-tab-1").firstMatch.tap()
                visible(app, "bar-search").tap()
                // シミュレーターで初めてキーボードを出したときの案内を閉じる
                let intro = app.buttons["Continue"]
                if intro.waitForExistence(timeout: 2) { intro.tap() }
                app.typeText("sh")
                save(app, "\(tag)-search")
                visible(app, "search-cancel").tap()
                let steps = visible(app, "row-k-steps")
                if steps.exists {
                    tapAnyway(app, steps, "\(tag)-k-steps")
                    save(app, "\(tag)-sheet-steps")
                    visible(app, "sheet-close").tap()
                }
                let drawer = visible(app, "row-k-drawer")
                if drawer.exists {
                    var tries = 0
                    while !drawer.isHittable && tries < 4 { app.swipeUp(); tries += 1 }
                    tapAnyway(app, drawer, "\(tag)-k-drawer")
                    save(app, "\(tag)-drawer")
                    app.coordinate(withNormalizedOffset: CGVector(dx: 0.95, dy: 0.5)).tap()
                }
                visible(app, "bar-settings").tap()
                save(app, "\(tag)-settings")
                app.terminate()
            }
        }
    }

    /// 同じ名前のボタンが隠れたタブにもあるので、いま押せるものを選ぶ（なければ最初のもの）
    private func visible(_ app: XCUIApplication, _ id: String) -> XCUIElement {
        let all = app.buttons.matching(identifier: id)
        _ = all.firstMatch.waitForExistence(timeout: 5)
        for i in 0..<all.count where all.element(boundBy: i).isHittable { return all.element(boundBy: i) }
        return all.firstMatch
    }

    /// 押せないと判定されても座標で押す。そのときは画面の部品の木を書き出して、何が上に重なっているか後で調べられるようにする
    private func tapAnyway(_ app: XCUIApplication, _ element: XCUIElement, _ name: String) {
        if element.isHittable { element.tap(); return }
        if let dir = ProcessInfo.processInfo.environment["SCREENS_DIR"], !dir.isEmpty {
            try? FileManager.default.createDirectory(atPath: dir, withIntermediateDirectories: true)
            try? app.debugDescription.write(toFile: dir + "/not-hittable-\(name).txt", atomically: true, encoding: .utf8)
        }
        element.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.5)).tap()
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
