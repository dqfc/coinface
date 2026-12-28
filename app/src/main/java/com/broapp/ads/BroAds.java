package com.broapp.ads;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import org.json.JSONException;
import org.json.JSONObject;

/** Bro Ads: fullscreen ads for Bro app. Call {@link #show} on the main thread. minSdk 24. */
public final class BroAds {
    public static final String ANY = "any";
    public static final String IMAGE = "image";
    public static final String VIDEO = "video";

    /** Every show() ends with exactly one onClosed or onFailed. All calls are on the main thread. */
    public interface Listener {
        default void onShown() {}
        default void onClicked() {}
        /** The user closed the ad. Continue the app, and grant any reward, here. */
        default void onClosed() {}
        /** No ad was shown, or it broke. Continue the app here too. */
        default void onFailed(String reason) {}
    }

    private static final String HOST = "https://bro-app-ads.adsmopaiv.workers.dev";
    private static boolean showing;
    private static Listener listener;

    private BroAds() {}

    public static void show(Activity activity, Listener l) {
        show(activity, ANY, l);
    }

    public static void show(Activity activity, String type, Listener l) {
        Listener target = l != null ? l : new Listener() {};
        if (showing) {
            target.onFailed("an ad is already showing");
            return;
        }
        showing = true;
        listener = target;
        try {
            activity.startActivity(new Intent(activity, AdActivity.class).putExtra("type", type));
        } catch (RuntimeException e) {
            finished(e.toString());
        }
    }

    /** reason == null means the ad was closed normally. */
    private static void finished(String reason) {
        Listener l = listener;
        listener = null;
        showing = false;
        if (l == null) return;
        if (reason == null) l.onClosed();
        else l.onFailed(reason);
    }

    /** Declared in AndroidManifest.xml. Do not start it yourself; use {@link #show}. */
    public static final class AdActivity extends Activity {
        private final Handler main = new Handler(Looper.getMainLooper());
        private WebView web;
        private boolean closeable;
        private boolean done;

        @SuppressLint("SetJavaScriptEnabled")
        @Override
        protected void onCreate(Bundle state) {
            super.onCreate(state);
            if (listener == null) { // recreated after the process was killed
                done = true;
                showing = false;
                finish();
                return;
            }
            if (Build.VERSION.SDK_INT >= 28) {
                WindowManager.LayoutParams p = getWindow().getAttributes();
                p.layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
                getWindow().setAttributes(p);
            }
            try {
                web = new WebView(this);
            } catch (RuntimeException e) { // WebView missing or updating
                end("WebView unavailable: " + e);
                return;
            }
            web.setBackgroundColor(Color.BLACK);
            web.getSettings().setJavaScriptEnabled(true);
            web.getSettings().setDomStorageEnabled(true);
            web.getSettings().setMediaPlaybackRequiresUserGesture(false);
            web.getSettings().setAllowFileAccess(false);
            web.addJavascriptInterface(new Bridge(), "BroAdsBridge");
            web.setWebViewClient(new Client());
            setContentView(web);
            hideBars();
            if (Build.VERSION.SDK_INT >= 33) {
                getOnBackInvokedDispatcher().registerOnBackInvokedCallback(0, this::back);
            }
            main.postDelayed(() -> end("timed out"), 12000);
            String type = getIntent().getStringExtra("type");
            web.loadUrl(HOST + "/ad?type=" + Uri.encode(type == null ? ANY : type));
        }

        private void hideBars() {
            if (Build.VERSION.SDK_INT >= 30) {
                getWindow().setDecorFitsSystemWindows(false);
                WindowInsetsController c = getWindow().getInsetsController();
                if (c != null) {
                    c.setSystemBarsBehavior(
                            WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                    c.hide(WindowInsets.Type.systemBars());
                }
            } else {
                getWindow().getDecorView().setSystemUiVisibility(
                        View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                                | View.SYSTEM_UI_FLAG_FULLSCREEN
                                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
            }
        }

        private void end(String reason) {
            if (done) return;
            done = true;
            main.removeCallbacksAndMessages(null);
            finish();
            finished(reason);
        }

        /** Back does nothing until the X is visible, then it closes the ad. */
        private void back() {
            if (closeable) end(null);
        }

        @SuppressLint("MissingSuperCall")
        @Override
        public void onBackPressed() {
            back();
        }

        private void onEvent(String raw) {
            if (done) return;
            try {
                JSONObject m = new JSONObject(raw);
                switch (m.getString("event")) {
                    case "shown":
                        main.removeCallbacksAndMessages(null);
                        if (listener != null) listener.onShown();
                        break;
                    case "closeable":
                        closeable = true;
                        break;
                    case "clicked":
                        open(m.getString("url"));
                        if (listener != null) listener.onClicked();
                        break;
                    case "closed":
                        end(null);
                        break;
                    case "failed":
                        end(m.optString("reason", "unknown"));
                        break;
                    default:
                        break;
                }
            } catch (JSONException ignored) {
                // Not one of our messages.
            }
        }

        private void open(String url) {
            if (!url.startsWith("https://")) return;
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
            } catch (RuntimeException ignored) {
                // No browser installed.
            }
        }

        @Override
        public void onWindowFocusChanged(boolean hasFocus) {
            super.onWindowFocusChanged(hasFocus);
            if (hasFocus && web != null) hideBars();
        }

        @Override
        protected void onPause() {
            if (web != null) {
                web.evaluateJavascript("window.BroAdsPlayer&&BroAdsPlayer.pause()", null);
                web.onPause();
            }
            super.onPause();
        }

        @Override
        protected void onResume() {
            super.onResume();
            if (web != null) {
                web.onResume();
                web.evaluateJavascript("window.BroAdsPlayer&&BroAdsPlayer.resume()", null);
            }
        }

        @Override
        protected void onDestroy() {
            if (isFinishing()) end(null); // finished by something other than the ad
            main.removeCallbacksAndMessages(null);
            if (web != null) {
                web.destroy();
                web = null;
            }
            super.onDestroy();
        }

        private final class Bridge {
            @JavascriptInterface
            public void postMessage(String raw) {
                main.post(() -> onEvent(raw));
            }
        }

        private final class Client extends WebViewClient {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                return !r.getUrl().toString().startsWith(HOST + "/"); // stay on the ad page
            }

            @Override
            public void onReceivedError(WebView v, WebResourceRequest r, WebResourceError e) {
                if (r.isForMainFrame()) end("could not load the ad");
            }

            @Override
            public void onReceivedHttpError(WebView v, WebResourceRequest r, WebResourceResponse e) {
                if (r.isForMainFrame()) end("ad server returned " + e.getStatusCode());
            }

            @Override
            public boolean onRenderProcessGone(WebView v, RenderProcessGoneDetail d) {
                end("WebView renderer stopped");
                return true;
            }
        }
    }
}
