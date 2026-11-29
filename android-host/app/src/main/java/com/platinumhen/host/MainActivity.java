package com.platinumhen.host;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public final class MainActivity extends Activity {
    private static final String PREFS = "platinumhen";
    private static final String DEFAULT_URL = "http://192.168.1.2:8135/1400/index.html";
    private EditText address;
    private WebView browser;
    private TextView status;
    private int gold = Color.rgb(245, 190, 70);
    private int panel = Color.rgb(24, 31, 45);

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(12, 16, 25));
        getWindow().setNavigationBarColor(Color.rgb(12, 16, 25));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(16), dp(16), dp(8));
        root.setBackgroundColor(Color.rgb(12, 16, 25));

        TextView title = new TextView(this);
        title.setText("PLATINUMHEN");
        title.setTextColor(gold);
        title.setTextSize(25);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("PS4 HOST  •  FIRMWARE 14.02");
        subtitle.setTextColor(Color.LTGRAY);
        subtitle.setTextSize(12);
        root.addView(subtitle);

        address = new EditText(this);
        address.setSingleLine(true);
        address.setTextColor(Color.WHITE);
        address.setHintTextColor(Color.GRAY);
        address.setHint("http://YOUR-PHONE-IP:8135/1400/index.html");
        address.setText(getPreferences().getString("url", DEFAULT_URL));
        address.setSelectAllOnFocus(true);
        root.addView(address, new LinearLayout.LayoutParams(-1, dp(52)));

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        Button connect = button("OPEN HOST");
        connect.setOnClickListener(v -> openAddress());
        actions.addView(connect, weight());
        Button selector = button("FIRMWARE MENU");
        selector.setOnClickListener(v -> {
            address.setText(baseUrl() + "/");
            openAddress();
        });
        actions.addView(selector, weight());
        root.addView(actions);

        LinearLayout tools = new LinearLayout(this);
        tools.setOrientation(LinearLayout.HORIZONTAL);
        Button back = button("BACK");
        back.setOnClickListener(v -> { if (browser.canGoBack()) browser.goBack(); });
        tools.addView(back, weight());
        Button reload = button("RELOAD");
        reload.setOnClickListener(v -> browser.reload());
        tools.addView(reload, weight());
        Button home = button("HOME");
        home.setOnClickListener(v -> {
            address.setText(baseUrl() + "/");
            openAddress();
        });
        tools.addView(home, weight());
        root.addView(tools);

        status = new TextView(this);
        status.setText("Ready • Set your host URL above");
        status.setTextColor(gold);
        status.setTextSize(12);
        status.setPadding(0, dp(8), 0, dp(8));
        root.addView(status);

        browser = new WebView(this);
        browser.setBackgroundColor(Color.BLACK);
        browser.getSettings().setJavaScriptEnabled(true);
        browser.getSettings().setDomStorageEnabled(true);
        browser.getSettings().setAllowFileAccess(false);
        browser.setWebViewClient(new WebViewClient() {
            @Override public void onPageStarted(WebView view, String url, android.graphics.Bitmap icon) {
                status.setText("Loading • " + url);
            }
            @Override public void onPageFinished(WebView view, String url) {
                status.setText("Connected • " + url);
            }
            @Override public void onReceivedError(WebView view, android.webkit.WebResourceRequest request,
                                                   android.webkit.WebResourceError error) {
                if (request.isForMainFrame()) status.setText("Load error • Check host address and Wi-Fi");
            }
        });
        browser.setWebChromeClient(new WebChromeClient());
        root.addView(browser, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
    }

    private SharedPreferences getPreferences() {
        return getSharedPreferences(PREFS, MODE_PRIVATE);
    }

    private String baseUrl() {
        String value = address.getText().toString().trim();
        int slash = value.indexOf('/', value.indexOf("://") + 3);
        return slash > 0 ? value.substring(0, slash) : value;
    }

    private void openAddress() {
        String url = address.getText().toString().trim();
        if (url.isEmpty()) {
            Toast.makeText(this, "Enter your host address first", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!url.startsWith("http://") && !url.startsWith("https://")) url = "http://" + url;
        address.setText(url);
        getPreferences().edit().putString("url", url).apply();
        ((InputMethodManager)getSystemService(Context.INPUT_METHOD_SERVICE))
            .hideSoftInputFromWindow(address.getWindowToken(), 0);
        browser.loadUrl(url);
    }

    private Button button(String label) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextSize(11);
        b.setTextColor(gold);
        b.setAllCaps(false);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(panel));
        return b;
    }

    private LinearLayout.LayoutParams weight() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(48), 1);
        p.setMargins(dp(3), dp(3), dp(3), dp(3));
        return p;
    }

    private int dp(int value) {
        return (int)(value * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override public void onBackPressed() {
        if (browser != null && browser.canGoBack()) browser.goBack();
        else super.onBackPressed();
    }
}
