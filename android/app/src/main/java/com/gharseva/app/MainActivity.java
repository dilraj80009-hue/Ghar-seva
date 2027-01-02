package com.gharseva.app;

import android.app.Activity;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.pm.PackageManager;
import android.os.Build;
import android.webkit.JavascriptInterface;
import com.google.firebase.messaging.FirebaseMessaging;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

public class MainActivity extends Activity {
    private static final String HOST = "dilraj80009-hue.github.io";
    private static final int PICK_FILE = 1;
    private String home;
    private long lastBack;
    private ValueCallback<Uri[]> fileResult;
    private WebView web;
    private volatile String pushToken = "";

    // Website yahan se is phone ka notification pata leti hai
    private class Bridge {
        @JavascriptInterface
        public String pushToken() { return pushToken; }
    }

    private void setUpNotifications() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel("orders", "ऑर्डर", NotificationManager.IMPORTANCE_HIGH);
            channel.enableVibration(true);
            getSystemService(NotificationManager.class).createNotificationChannel(channel);
        }
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 2);
        }
        FirebaseMessaging.getInstance().getToken().addOnCompleteListener(task -> {
            if (task.isSuccessful() && task.getResult() != null) pushToken = task.getResult();
        });
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        home = "https://" + HOST + "/Ghar-seva/" + getString(R.string.start_page);
        getWindow().setStatusBarColor(0xFF0F172A);
        web = new WebView(this);
        setContentView(web);
        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setSupportZoom(false);
        // Website ko pata chale ki Google login ke baad app mein lautna hai
        settings.setUserAgentString(settings.getUserAgentString() + " GharSevaApp/2");
        settings.setMediaPlaybackRequiresUserGesture(false);
        web.setOverScrollMode(WebView.OVER_SCROLL_NEVER);
        web.addJavascriptInterface(new Bridge(), "GharSeva");
        setUpNotifications();
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback, FileChooserParams params) {
                if (fileResult != null) fileResult.onReceiveValue(null);
                fileResult = callback;
                try {
                    startActivityForResult(params.createIntent(), PICK_FILE);
                } catch (Exception e) {
                    fileResult = null;
                    return false;
                }
                return true;
            }
        });
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri url = request.getUrl();
                if ("https".equals(url.getScheme()) && HOST.equals(url.getHost())) return false;
                // Call, WhatsApp aur bahar ke link phone ke apps mein khulenge
                try { startActivity(new Intent(Intent.ACTION_VIEW, url)); } catch (Exception ignored) { }
                return true;
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (!request.isForMainFrame()) return;
                String page = "<meta name='viewport' content='width=device-width'><body style='font-family:sans-serif;text-align:center;padding:80px 20px'>"
                        + "<h2>इंटरनेट नहीं है</h2><p>नेटवर्क चालू करके दोबारा कोशिश करें।</p>"
                        + "<a href='" + home + "' style='background:#ea580c;color:#fff;padding:12px 24px;border-radius:12px;text-decoration:none'>दोबारा खोलें</a>";
                view.loadDataWithBaseURL(null, page, "text/html", "utf-8", null);
            }
        });
        boolean restored = state != null && web.restoreState(state) != null;
        if (!openLogin(getIntent()) && !restored) web.loadUrl(home);
    }

    // Google login ke baad browser yahin wapas bhejta hai
    private boolean openLogin(Intent intent) {
        Uri data = intent == null ? null : intent.getData();
        if (data == null || !"login".equals(data.getHost()) || !getPackageName().equals(data.getScheme())) return false;
        String query = data.getEncodedQuery();
        web.loadUrl(home + (query == null ? "" : "?" + query));
        intent.setData(null);
        return true;
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        openLogin(intent);
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != PICK_FILE || fileResult == null) return;
        fileResult.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(result, data));
        fileResult = null;
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        web.saveState(state);
    }

    @Override
    public void onBackPressed() {
        // Pehle page ko poochho: koi screen ya popup band karna hai?
        web.evaluateJavascript("window.appBack ? window.appBack() : false", result -> {
            if ("true".equals(result)) return;
            if (web.canGoBack() && !String.valueOf(web.getUrl()).startsWith(home)) web.goBack();
            else if (System.currentTimeMillis() - lastBack < 2000) finish();
            else {
                lastBack = System.currentTimeMillis();
                Toast.makeText(this, "बाहर निकलने के लिए फिर से back करें", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
