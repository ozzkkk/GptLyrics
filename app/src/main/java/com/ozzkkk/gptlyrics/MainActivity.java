package com.ozzkkk.gptlyrics;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.TextUtils;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import org.json.JSONObject;

public class MainActivity extends Activity {
    private static final String TRACK_ACTION = "com.ozzkkk.gptlyrics.TRACK_CHANGED";
    private WebView webView;
    private boolean receiverRegistered = false;

    private final BroadcastReceiver trackReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            String title = intent.getStringExtra("title");
            String artist = intent.getStringExtra("artist");
            String packageName = intent.getStringExtra("packageName");
            long position = intent.getLongExtra("position", 0L);
            boolean playing = intent.getBooleanExtra("playing", false);
            sendTrackToWeb(title, artist, packageName, position, playing);
        }
    };

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        webView = new WebView(this);
        setContentView(webView);

        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(true);
        webView.setWebViewClient(new WebViewClient() {
            @Override public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                sendBroadcast(new Intent("com.ozzkkk.gptlyrics.REQUEST_TRACK"));
            }
        });
        webView.setWebChromeClient(new WebChromeClient());
        webView.addJavascriptInterface(new AndroidBridge(), "GptLyricsAndroid");
        webView.loadUrl("https://ozzkkk.github.io/GptLyrics/");

        if (!isNotificationAccessEnabled()) {
            new AlertDialog.Builder(this)
                .setTitle("Müzik algılama izni")
                .setMessage("YouTube Music'te çalan şarkıyı algılamak için GptLyrics'e Bildirim erişimi izni vermelisin. Bu izin olmadan otomatik şarkı algılama çalışmaz.")
                .setNegativeButton("Daha sonra", (dialog, which) -> dialog.dismiss())
                .setPositiveButton("İzin ayarlarını aç", (dialog, which) ->
                    startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)))
                .show();
        }
    }

    @Override protected void onStart() {
        super.onStart();
        if (!receiverRegistered) {
            IntentFilter filter = new IntentFilter(TRACK_ACTION);
            if (Build.VERSION.SDK_INT >= 33) registerReceiver(trackReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
            else registerReceiver(trackReceiver, filter);
            receiverRegistered = true;
        }
    }

    @Override protected void onStop() {
        if (receiverRegistered) {
            unregisterReceiver(trackReceiver);
            receiverRegistered = false;
        }
        super.onStop();
    }

    private boolean isNotificationAccessEnabled() {
        String enabled = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
        if (enabled == null) return false;
        ComponentName component = new ComponentName(this, MusicSessionListener.class);
        return enabled.contains(component.flattenToString());
    }

    private void sendTrackToWeb(String title, String artist, String packageName, long position, boolean playing) {
        if (webView == null || title == null || title.trim().isEmpty()) return;
        final String js = "window.GptLyricsAndroidTrack && window.GptLyricsAndroidTrack(" +
            JSONObject.quote(title) + "," + JSONObject.quote(artist == null ? "" : artist) + "," +
            JSONObject.quote(packageName == null ? "" : packageName) + "," + position + "," + playing + ");";
        runOnUiThread(() -> webView.evaluateJavascript(js, null));
    }

    private class AndroidBridge {
        @JavascriptInterface public String getPlatform() { return "android"; }
    }

    @Override public void onBackPressed() {
        if (webView != null && webView.canGoBack()) webView.goBack();
        else super.onBackPressed();
    }
}
