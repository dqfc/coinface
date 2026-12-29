import SwiftUI
import WebKit

/// The game is the same page as on Windows, with the look of the Android app. It is inside the app, so only ads need the internet.
@main
struct CoinFaceApp: App {
    var body: some Scene {
        WindowGroup {
            GameView()
                .ignoresSafeArea()
                .statusBarHidden()
                .preferredColorScheme(.light)
        }
    }
}

struct GameView: UIViewRepresentable {
    static let home = URL(string: "app://coinface/index.html")!

    func makeCoordinator() -> Coordinator { Coordinator() }

    func makeUIView(context: Context) -> WKWebView {
        let configuration = WKWebViewConfiguration()
        configuration.setURLSchemeHandler(PageFiles(), forURLScheme: "app")
        configuration.userContentController.add(context.coordinator, name: "share")
        configuration.allowsInlineMediaPlayback = true
        configuration.mediaTypesRequiringUserActionForPlayback = []

        let view = WKWebView(frame: .zero, configuration: configuration)
        view.uiDelegate = context.coordinator
        view.navigationDelegate = context.coordinator
        view.allowsLinkPreview = false
        view.isOpaque = false // no white flash before the page is ready
        view.backgroundColor = UIColor(named: "Launch")
        view.scrollView.contentInsetAdjustmentBehavior = .never
        view.scrollView.bounces = false
        view.load(URLRequest(url: Self.home))
        return view
    }

    func updateUIView(_ view: WKWebView, context: Context) {}

    final class Coordinator: NSObject, WKUIDelegate, WKNavigationDelegate, WKScriptMessageHandler {
        /// Links open in the player's browser, never inside the game.
        private func openOutside(_ url: URL?) {
            if let url, url.scheme == "https" { UIApplication.shared.open(url) }
        }

        func webView(_ webView: WKWebView, createWebViewWith configuration: WKWebViewConfiguration,
                     for action: WKNavigationAction, windowFeatures: WKWindowFeatures) -> WKWebView? {
            openOutside(action.request.url)
            return nil
        }

        func webView(_ webView: WKWebView, decidePolicyFor action: WKNavigationAction,
                     decisionHandler: @escaping (WKNavigationActionPolicy) -> Void) {
            // Frames are ads, and links to a new window go to createWebViewWith.
            guard action.targetFrame?.isMainFrame == true, action.request.url?.scheme != "app" else {
                return decisionHandler(.allow)
            }
            openOutside(action.request.url)
            decisionHandler(.cancel)
        }

        /// iOS may stop the page to free memory. Without this the player would come back to an empty screen.
        func webViewWebContentProcessDidTerminate(_ webView: WKWebView) {
            webView.load(URLRequest(url: GameView.home))
        }

        func userContentController(_ controller: WKUserContentController, didReceive message: WKScriptMessage) {
            guard message.frameInfo.isMainFrame, let text = message.body as? String, let view = message.webView,
                  let screen = view.window?.rootViewController, screen.presentedViewController == nil else { return }
            let sheet = UIActivityViewController(activityItems: [text], applicationActivities: nil)
            // The iPad shows it as a bubble, which has to point at something.
            sheet.popoverPresentationController?.sourceView = view
            sheet.popoverPresentationController?.sourceRect = CGRect(x: view.bounds.midX, y: view.bounds.midY, width: 0, height: 0)
            screen.present(sheet, animated: true)
        }
    }
}

/// Serves the files in the app's "web" folder as app://coinface/...
final class PageFiles: NSObject, WKURLSchemeHandler {
    private static let types = [
        "html": "text/html; charset=utf-8", "js": "text/javascript; charset=utf-8", "css": "text/css; charset=utf-8",
        "png": "image/png", "jpg": "image/jpeg", "woff2": "font/woff2", "m4a": "audio/mp4",
    ]
    private let root = Bundle.main.resourceURL!.appendingPathComponent("web").standardizedFileURL

    func webView(_ webView: WKWebView, start task: WKURLSchemeTask) {
        let url = task.request.url!
        let file = root.appendingPathComponent(url.path).standardizedFileURL
        guard file.path.hasPrefix(root.path + "/"), let data = try? Data(contentsOf: file, options: .mappedIfSafe) else {
            return task.didFailWithError(URLError(.fileDoesNotExist))
        }
        var headers = [
            "Content-Type": Self.types[file.pathExtension] ?? "application/octet-stream",
            "Accept-Ranges": "bytes",
        ]
        var status = 200
        var body = data
        // Music only plays if the player can ask for one part of the file at a time.
        if let range = Self.range(task.request.value(forHTTPHeaderField: "Range"), of: data.count) {
            status = 206
            body = data.subdata(in: range)
            headers["Content-Range"] = "bytes \(range.lowerBound)-\(range.upperBound - 1)/\(data.count)"
        }
        headers["Content-Length"] = String(body.count)
        task.didReceive(HTTPURLResponse(url: url, statusCode: status, httpVersion: "HTTP/1.1", headerFields: headers)!)
        task.didReceive(body)
        task.didFinish()
    }

    func webView(_ webView: WKWebView, stop task: WKURLSchemeTask) {}

    /// Reads "bytes=start-end", where the end may be missing. Returns nil for anything else, which sends the whole file.
    static func range(_ header: String?, of size: Int) -> Range<Int>? {
        guard let header, header.hasPrefix("bytes=") else { return nil }
        let ends = header.dropFirst(6).split(separator: "-", omittingEmptySubsequences: false)
        guard ends.count == 2, let start = Int(ends[0]), start >= 0, start < size else { return nil }
        let end = min(Int(ends[1]) ?? size - 1, size - 1)
        return end >= start ? start..<(end + 1) : nil
    }
}
