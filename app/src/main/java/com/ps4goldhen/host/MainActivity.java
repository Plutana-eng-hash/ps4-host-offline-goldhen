package com.ps4goldhen.host;

import android.app.Activity;
import android.content.Intent;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.Bundle;
import android.text.format.Formatter;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.content.Context;
import android.content.ClipboardManager;
import android.content.ClipData;

public class MainActivity extends Activity {
    private TextView status;
    private TextView address;
    private String url;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildScreen();
        refreshAddress();
    }

    private void buildScreen() {
        int pad = (int) (22 * getResources().getDisplayMetrics().density);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(pad, pad, pad, pad);
        root.setBackgroundColor(0xFF101820);

        TextView title = new TextView(this);
        title.setText("PS4 GoldHEN Host");
        title.setTextColor(0xFFFFFFFF);
        title.setTextSize(26);
        title.setGravity(Gravity.CENTER);
        root.addView(title, matchWrap());

        TextView subtitle = new TextView(this);
        subtitle.setText("Offline-ready local host • PS4 firmware 14.00–14.02");
        subtitle.setTextColor(0xFFB8C7D9);
        subtitle.setTextSize(14);
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(0, pad / 2, 0, pad);
        root.addView(subtitle, matchWrap());

        status = new TextView(this);
        status.setText("Server is stopped");
        status.setTextColor(0xFFFFD166);
        status.setTextSize(17);
        status.setGravity(Gravity.CENTER);
        status.setPadding(0, pad, 0, pad);
        root.addView(status, matchWrap());

        address = new TextView(this);
        address.setTextColor(0xFFFFFFFF);
        address.setTextSize(16);
        address.setGravity(Gravity.CENTER);
        address.setTextIsSelectable(true);
        root.addView(address, matchWrap());

        Button start = new Button(this);
        start.setText("START HOST");
        start.setOnClickListener(v -> {
            Intent intent = new Intent(this, HostService.class);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(intent);
            else startService(intent);
            status.setText("Starting server…");
            status.setTextColor(0xFF06D6A0);
        });
        root.addView(start, matchWrap());

        Button stop = new Button(this);
        stop.setText("STOP HOST");
        stop.setOnClickListener(v -> {
            stopService(new Intent(this, HostService.class));
            status.setText("Server is stopped");
            status.setTextColor(0xFFFFD166);
        });
        root.addView(stop, matchWrap());

        Button copy = new Button(this);
        copy.setText("COPY PS4 URL");
        copy.setOnClickListener(v -> {
            ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            clipboard.setPrimaryClip(ClipData.newPlainText("PS4 GoldHEN host", url));
            status.setText("URL copied. Open it in the PS4 browser.");
        });
        root.addView(copy, matchWrap());

        TextView help = new TextView(this);
        help.setText("1. Connect this phone and your PS4 to the same Wi-Fi.\n2. Tap START HOST.\n3. On the PS4, open the URL shown above.\n4. Keep this app running while using the host.\n\nThis app serves the host files over your local network; it does not modify your PS4 firmware.");
        help.setTextColor(0xFFB8C7D9);
        help.setTextSize(14);
        help.setPadding(0, pad, 0, 0);
        root.addView(help, matchWrap());

        setContentView(root);
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
    }

    private void refreshAddress() {
        String ip = "0.0.0.0";
        try {
            WifiManager wifi = (WifiManager) getApplicationContext().getSystemService(WIFI_SERVICE);
            int addressInt = wifi.getConnectionInfo().getIpAddress();
            if (addressInt != 0) ip = Formatter.formatIpAddress(addressInt);
        } catch (Exception ignored) { }
        url = "http://" + ip + ":8135/1400/index.html";
        address.setText("PS4 URL\n" + url + "\n\nHost home: http://" + ip + ":8135/");
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshAddress();
    }
}
