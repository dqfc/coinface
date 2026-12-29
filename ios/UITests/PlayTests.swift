import XCTest

/// Uses every screen with real taps, including real ads.
final class PlayTests: XCTestCase {
    private let app = XCUIApplication()

    override func setUp() {
        continueAfterFailure = false
        app.launch()
    }

    private func button(_ name: String) -> XCUIElement { app.webViews.buttons[name].firstMatch }

    private func tap(_ name: String, timeout: TimeInterval = 20) {
        XCTAssertTrue(button(name).waitForExistence(timeout: timeout), "No \(name) button")
        button(name).tap()
    }

    private func picture(_ name: String) {
        let shot = XCTAttachment(screenshot: XCUIScreen.main.screenshot())
        shot.name = name
        shot.lifetime = .keepAlways
        add(shot)
    }

    private func closeAd(_ name: String) {
        XCTAssertTrue(button("Close ad").waitForExistence(timeout: 30), "No ad")
        picture(name)
        button("Close ad").tap()
    }

    func testScreens() {
        XCTAssertTrue(button("Play").waitForExistence(timeout: 30))
        sleep(1)
        picture("menu")
        tap("Badog"); sleep(1); picture("badog"); tap("Back")
        tap("COIN"); sleep(1); picture("coin"); tap("Back")
        tap("Privacy policy"); sleep(1); picture("privacy"); tap("Back")
        tap("Settings"); sleep(1); picture("settings")
        tap("Music: on"); tap("Music: off"); tap("Back")
        XCTAssertTrue(button("Play").waitForExistence(timeout: 5))
    }

    func testAdUnlocksAnIconAndIsRemembered() {
        tap("Shop")
        sleep(1)
        picture("shop")
        tap("Watch ad 0/1")

        // The ad's button opens the browser, and the ad is still there afterwards.
        let link = app.webViews.links["Get now"].firstMatch
        XCTAssertTrue(link.waitForExistence(timeout: 30))
        link.tap()
        XCTAssertTrue(XCUIApplication(bundleIdentifier: "com.apple.mobilesafari").wait(for: .runningForeground, timeout: 20))
        app.activate()
        closeAd("ad")

        XCTAssertTrue(app.webViews.staticTexts["Mr.DoorFace unlocked!"].waitForExistence(timeout: 5))
        XCTAssertFalse(button("Watch ad 0/1").exists)
        XCUIDevice.shared.press(.home)
        sleep(2)
        app.terminate()
        app.launch()
        tap("Shop")
        XCTAssertTrue(button("Watch ad 0/2").waitForExistence(timeout: 10))
        XCTAssertFalse(button("Watch ad 0/1").exists, "The unlocked icon was forgotten")
        picture("shop-after-restart")
    }

    func testFlyingSharingAndTheAdAfterTheFourthCrash() {
        for round in 1...4 {
            tap("Play")
            XCTAssertTrue(button("Back").waitForExistence(timeout: 5))
            app.webViews.firstMatch.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.6)).tap()
            if round == 1 { picture("fly") }
            if round == 4 { closeAd("ad-after-crash") }
            XCTAssertTrue(button("Share").waitForExistence(timeout: 20))
            if round == 1 {
                picture("score")
                tap("Share")
                let sheet = app.otherElements["ActivityListView"].firstMatch
                XCTAssertTrue(sheet.waitForExistence(timeout: 20), "The share menu didn't open")
                picture("share")
                app.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.05)).tap()
                XCTAssertTrue(sheet.waitForNonExistence(timeout: 10))
            }
            tap("Back")
        }
        XCTAssertTrue(button("Play").waitForExistence(timeout: 5))
    }
}
