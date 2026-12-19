
package com.example.webviewapp;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebChromeClient;
import android.webkit.ValueCallback;
import android.webkit.JavascriptInterface;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {

    private WebView webView;
    private ValueCallback<Uri[]> fileCallback;

    private static final int FILE_CHOOSER_REQUEST = 1001;
    private static final int SAVE_FILE_REQUEST = 1002;

    private String pendingSaveContent;
    private String pendingSaveFileName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        webView = new WebView(this);
        setContentView(webView);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setAllowContentAccess(true);

        webView.addJavascriptInterface(
                new WebAppInterface(),
                "AndroidBridge"
        );

        webView.setWebViewClient(new WebViewClient());

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(
                    WebView view,
                    ValueCallback<Uri[]> callback,
                    FileChooserParams params) {

                if (fileCallback != null) {
                    fileCallback.onReceiveValue(null);
                }

                fileCallback = callback;

                Intent intent = params.createIntent();

                try {
                    startActivityForResult(intent, FILE_CHOOSER_REQUEST);
                } catch (Exception e) {
                    fileCallback.onReceiveValue(null);
                    fileCallback = null;
                    return false;
                }

                return true;
            }
        });

        webView.loadUrl("file:///android_asset/html/index.html");
    }

    private class WebAppInterface {

        @JavascriptInterface
        public void saveProject(String content, String fileName) {

            runOnUiThread(() -> {

                pendingSaveContent = content;
                pendingSaveFileName = fileName;

                Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType("application/json");
                intent.putExtra(Intent.EXTRA_TITLE, fileName);

                try {
                    startActivityForResult(intent, SAVE_FILE_REQUEST);
                } catch (Exception e) {
                    pendingSaveContent = null;
                    pendingSaveFileName = null;

                    Toast.makeText(
                            MainActivity.this,
                            "امکان ذخیره فایل وجود ندارد",
                            Toast.LENGTH_LONG
                    ).show();
                }
            });
        }
    }

    @Override
    protected void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data) {

        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == FILE_CHOOSER_REQUEST) {

            Uri[] results = null;

            if (resultCode == RESULT_OK && data != null
                    && data.getData() != null) {
                results = new Uri[]{data.getData()};
            }

            if (fileCallback != null) {
                fileCallback.onReceiveValue(results);
                fileCallback = null;
            }
        }

        if (requestCode == SAVE_FILE_REQUEST) {

            if (resultCode == RESULT_OK
                    && data != null
                    && data.getData() != null) {

                Uri uri = data.getData();

                try (OutputStream output =
                             getContentResolver().openOutputStream(uri)) {

                    if (output == null) {
                        throw new Exception("Output stream unavailable");
                    }

                    output.write(
                            pendingSaveContent.getBytes(
                                    StandardCharsets.UTF_8
                            )
                    );

                    Toast.makeText(
                            this,
                            "پروژه با موفقیت ذخیره شد",
                            Toast.LENGTH_LONG
                    ).show();

                } catch (Exception e) {

                    Toast.makeText(
                            this,
                            "خطا در ذخیره پروژه",
                            Toast.LENGTH_LONG
                    ).show();
                }
            }

            pendingSaveContent = null;
            pendingSaveFileName = null;
        }
    }
}
