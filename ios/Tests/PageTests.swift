import WebKit
import XCTest
@testable import MrCoinFace

/// Checks inside the page of the running app, for things that can't be seen on the screen.
@MainActor
final class PageTests: XCTestCase {
    private func page() async throws -> WKWebView {
        func find(_ view: UIView) -> WKWebView? {
            (view as? WKWebView) ?? view.subviews.lazy.compactMap(find).first
        }
        for _ in 0..<60 {
            let windows = UIApplication.shared.connectedScenes.compactMap { $0 as? UIWindowScene }.flatMap(\.windows)
            if let view = windows.lazy.compactMap(find).first,
               try await view.evaluateJavaScript("document.querySelector('.menu') !== null") as? Bool == true { return view }
            try await Task.sleep(nanoseconds: 500_000_000)
        }
        throw URLError(.timedOut)
    }

    private func run(_ script: String) async throws -> Any? {
        try await page().callAsyncJavaScript(script, contentWorld: .page)
    }

    func testGameMusicPlaysWithoutATap() async throws {
        for name in ["bgm1", "bgm2", "bgm3"] {
            let time = try await run("""
                const sound = new Audio('assets/\(name).m4a');
                sound.volume = 0.1;
                await sound.play();
                await new Promise((done) => setTimeout(done, 1500));
                const time = sound.currentTime;
                sound.pause();
                return time;
                """) as? Double
            XCTAssertGreaterThan(try XCTUnwrap(time), 0.3, name)
        }
    }

    func testMenuMusicLoopsCleanly() async throws {
        let result = try await run("""
            const context = new AudioContext();
            const file = await (await fetch('assets/menu.m4a')).arrayBuffer();
            const sound = await context.decodeAudioData(file);
            await context.resume();
            await context.close();
            return sound.duration;
            """) as? Double
        XCTAssertEqual(try XCTUnwrap(result), 10.186, accuracy: 0.002)
    }

    func testRobotoLoads() async throws {
        let loaded = try await run("await document.fonts.ready; return document.fonts.check('500 16px Roboto')") as? Bool
        XCTAssertEqual(loaded, true)
    }

    func testRanges() {
        XCTAssertEqual(PageFiles.range("bytes=0-1", of: 10), 0..<2)
        XCTAssertEqual(PageFiles.range("bytes=4-", of: 10), 4..<10)
        XCTAssertEqual(PageFiles.range("bytes=4-99", of: 10), 4..<10)
        XCTAssertNil(PageFiles.range("bytes=10-", of: 10))
        XCTAssertNil(PageFiles.range("bytes=5-2", of: 10))
        XCTAssertNil(PageFiles.range(nil, of: 10))
    }
}
