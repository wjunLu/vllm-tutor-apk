package com.example.vllmtutor;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.os.Bundle;
import android.view.KeyEvent;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * vLLM 学习助手 —— Android WebView 壳应用
 * 1. 内置离线学习页面（assets/vllm-tutor.html）
 * 2. 启动时原生线程自动从内容源拉取最新 content.json（无需手动）：
 *    下载 → 落盘缓存 → evaluateJavascript 注入页面（页面侧 loadContentPack 热替换数据）
 */
public class MainActivity extends Activity {

    private static final String DEFAULT_CONTENT_URL =
            "https://raw.githubusercontent.com/wjunLu/vllm-tutor-apk/main/content.json";
    private static final String PACK_CACHE = "content.json";
    private static final String URL_CACHE = "content-url.txt";

    private WebView web;
    private boolean autoChecked = false;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);      // localStorage：学习进度保存
        s.setAllowFileAccess(true);
        s.setLoadsImagesAutomatically(true);
        s.setUseWideViewPort(true);
        s.setLoadWithOverviewMode(true);

        web.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                injectCachedPack();
                if (!autoChecked) {
                    autoChecked = true;
                    autoUpdate();
                }
            }
        });
        web.setWebChromeClient(new WebChromeClient());
        web.loadUrl("file:///android_asset/vllm-tutor.html");

        setContentView(web);
    }

    private File packFile() {
        return new File(getCacheDir(), PACK_CACHE);
    }

    private File urlFile() {
        return new File(getCacheDir(), URL_CACHE);
    }

    private String readText(File f) {
        try {
            java.util.Scanner sc = new java.util.Scanner(f, "UTF-8").useDelimiter("\\A");
            return sc.hasNext() ? sc.next() : "";
        } catch (Exception e) {
            return "";
        }
    }

    private void injectCachedPack() {
        String json = readText(packFile());
        if (json.contains("\"cards\"")) {
            runOnUiThread(() -> web.evaluateJavascript(
                    "window.loadContentPack(" + json + ", true)", null));
        }
    }

    /** 原生线程自动检查内容更新（启动后触发一次） */
    private void autoUpdate() {
        final String url = readText(urlFile()).trim().length() > 0
                ? readText(urlFile()).trim() : DEFAULT_CONTENT_URL;
        new Thread(() -> {
            try {
                HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(15000);
                conn.setRequestProperty("Cache-Control", "no-cache");
                int code = conn.getResponseCode();
                if (code != 200) return;
                InputStream in = conn.getInputStream();
                BufferedReader br = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) sb.append(line).append('\n');
                br.close();
                final String json = sb.toString();
                if (!json.contains("\"cards\"")) return;
                // 落盘缓存（下次冷启动即刻可用）
                FileOutputStream fo = new FileOutputStream(packFile());
                fo.write(json.getBytes(StandardCharsets.UTF_8));
                fo.close();
                // 注入页面：静默热替换，有新版本时页面会自行 toast 提示
                runOnUiThread(() -> web.evaluateJavascript(
                        "window.loadContentPack(" + json + ", true)", null));
            } catch (Exception e) {
                // 离线或网络异常：静默忽略，内置内容始终可用
            }
        }).start();
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK && web != null && web.canGoBack()) {
            web.goBack();
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }
}
