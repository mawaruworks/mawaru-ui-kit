import XCTest

/*
 * 見本アプリの画面をライト・ダーク × 英語・日本語で開いて画面の画像を残す。
 * CI（.github/workflows/ios.yml）が SCREENS_DIR に書いた PNG を、枝 ci/ios-screens に置く。
 * 骨組みは iOS 標準（TabView・NavigationStack・List・シート）なので、タブバーやナビゲーションバーの標準の要素で操作する。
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
                let tabBar = app.tabBars.firstMatch
                _ = tabBar.waitForExistence(timeout: 10)
                save(app, "\(tag)-tab0")
                for i in 1..<4 {
                    tabBar.buttons.element(boundBy: i).tap()
                    save(app, "\(tag)-tab\(i)")
                }
                // Motion タブの下の方（触覚・動きを減らす）
                app.swipeUp(); app.swipeUp()
                save(app, "\(tag)-tab3-end")
                // 下へスクロールするとタブバーが小さくなる（選んでいるタブだけ）ので、上へ戻して広げる
                app.swipeDown(); app.swipeDown()
                // Basics のページを開く（左上の ‹ で戻る）
                tap(tabBar, 2, app)
                for key in ["layers", "large-title", "screen-sizes", "colors", "type", "icons", "shape", "shadows"] {
                    if open(app, "row-\(key)") {
                        save(app, "\(tag)-page-\(key)")
                        app.navigationBars.buttons.element(boundBy: 0).tap()
                    }
                }
                // タブバーの見本（全画面で開き、× で閉じる）
                if open(app, "row-tab-bar") {
                    save(app, "\(tag)-page-tab-bar")
                    let tryIt = app.buttons["tab-bar-try"].firstMatch
                    if tryIt.waitForExistence(timeout: 3) {
                        tryIt.tap()
                        save(app, "\(tag)-page-tab-bar-sample")
                        closeSheet(app)
                    }
                    app.navigationBars.buttons.element(boundBy: 0).tap()
                }
                // 部品のページ（標準の部品をそのまま）
                tap(tabBar, 0, app)
                for key in ["buttons", "switches", "pickers", "forms", "swipe-rows", "empty"] {
                    if open(app, "row-\(key)") {
                        save(app, "\(tag)-comp-\(key)")
                        app.navigationBars.buttons.element(boundBy: 0).tap()
                    }
                }
                app.swipeDown(); app.swipeDown(); app.swipeDown()
                // 器：シートの中で進む・高さが変わるシート・確認
                tap(tabBar, 1, app)
                if open(app, "row-k-steps") {
                    save(app, "\(tag)-sheet-steps")
                    closeSheet(app)
                }
                if open(app, "row-k-detent") {
                    save(app, "\(tag)-sheet-detent")
                    closeSheet(app)
                }
                if open(app, "row-k-dialog") {
                    save(app, "\(tag)-dialog")
                    app.alerts.buttons.element(boundBy: 1).tap()
                    save(app, "\(tag)-undo")
                }
                // 設定
                let settings = app.buttons["bar-settings"].firstMatch
                if settings.waitForExistence(timeout: 5) {
                    settings.tap()
                    save(app, "\(tag)-settings")
                    closeSheet(app)
                }
                // 検索タブ
                let search = tabBar.buttons.element(boundBy: tabBar.buttons.count - 1)
                search.tap()
                let field = app.searchFields.firstMatch
                if field.waitForExistence(timeout: 5) {
                    field.tap()
                    let intro = app.buttons["Continue"]
                    if intro.waitForExistence(timeout: 2) { intro.tap() }
                    app.typeText("sh")
                    save(app, "\(tag)-search")
                }
                app.terminate()
            }
        }
    }

    /// タブを押す。タブバーが小さくなっていてボタンがないときは、上へスクロールして広げてから
    private func tap(_ tabBar: XCUIElement, _ i: Int, _ app: XCUIApplication) {
        var tries = 0
        // 小さくなったタブバーは選んでいるタブと検索だけになる。4つのタブ＋検索がそろうまで上へ戻す
        while tabBar.buttons.count < 5 && tries < 4 { app.swipeDown(); tries += 1 }
        tabBar.buttons.element(boundBy: i).tap()
    }

    /// シートを閉じる：ガラスの × を待って押す。読み上げの情報が遅れて × が見つからないときは下へはらって閉じる
    private func closeSheet(_ app: XCUIApplication) {
        let close = app.buttons["sheet-close"].firstMatch
        if close.waitForExistence(timeout: 5) { close.tap() } else { app.swipeDown(velocity: .fast) }
        sleep(1)
    }

    /// その id の行を、見えるまでスクロールしてから押す
    private func open(_ app: XCUIApplication, _ id: String) -> Bool {
        let row = app.descendants(matching: .any).matching(identifier: id).firstMatch
        // List は画面の外の行をまだ作らないので、見つかるまで上へスクロールする
        var tries = 0
        while !(row.exists && row.isHittable) && tries < 6 {
            if tries == 0 { _ = row.waitForExistence(timeout: 3) } else { app.swipeUp() }
            tries += 1
        }
        guard row.exists else { return false }
        row.tap()
        return true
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
