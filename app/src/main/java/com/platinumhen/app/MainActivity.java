package com.platinumhen.app;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.JavascriptInterface;
import android.widget.Toast;
import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Enumeration;
import java.util.Locale;

public class MainActivity extends Activity {
    private WebView webView;
    private ServerSocket serverSocket;
    private Thread serverThread;
    private volatile boolean running = false;
    private final int port = 8135;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(0xff090d18);
        getWindow().setNavigationBarColor(0xff090d18);
        webView = new WebView(this);
        webView.setBackgroundColor(0xff090d18);
        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(true);
        webView.addJavascriptInterface(new Bridge(), "PlatinumHen");
        webView.setWebViewClient(new WebViewClient());
        setContentView(webView);
        webView.loadUrl("file:///android_asset/app.html");
    }

    private class Bridge {
        @JavascriptInterface public void start() { runOnUiThread(() -> startHost()); }
        @JavascriptInterface public void stop() { runOnUiThread(() -> stopHost()); }
        @JavascriptInterface public String status() { return running ? "RUNNING" : "STOPPED"; }
        @JavascriptInterface public String address() { return getLanAddress(); }
        @JavascriptInterface public int port() { return port; }
    }

    private void startHost() {
        if (running) { refresh(); return; }
        try {
            serverSocket = new ServerSocket(port, 50, InetAddress.getByName("0.0.0.0"));
            running = true;
            serverThread = new Thread(() -> {
                while (running) {
                    try {
                        Socket client = serverSocket.accept();
                        new Thread(() -> serve(client), "PlatinumHen-client").start();
                    } catch (Exception e) {
                        if (running) e.printStackTrace();
                    }
                }
            }, "PlatinumHen-server");
            serverThread.start();
            Toast.makeText(this, "PlatinumHen host started", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            running = false;
            Toast.makeText(this, "Could not start server: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
        refresh();
    }

    private void stopHost() {
        running = false;
        try { if (serverSocket != null) serverSocket.close(); } catch (Exception ignored) {}
        Toast.makeText(this, "PlatinumHen host stopped", Toast.LENGTH_SHORT).show();
        refresh();
    }

    private void serve(Socket socket) {
        try (Socket s = socket) {
            s.setSoTimeout(10000);
            BufferedReader reader = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
            String first = reader.readLine();
            if (first == null) return;
            String[] parts = first.split(" ");
            String method = parts.length > 0 ? parts[0] : "GET";
            String path = parts.length > 1 ? parts[1] : "/";
            String line;
            while ((line = reader.readLine()) != null && !line.isEmpty()) {}
            if (!method.equals("GET") && !method.equals("HEAD")) {
                writeResponse(s, 405, "text/plain", "Method Not Allowed".getBytes(StandardCharsets.UTF_8), method.equals("HEAD"));
                return;
            }
            path = URLDecoder.decode(path.split("\\?", 2)[0], "UTF-8");
            while (path.startsWith("/")) path = path.substring(1);
            if (path.isEmpty()) path = "index.html";
            if (path.contains("..") || path.indexOf('\\') >= 0) {
                writeResponse(s, 400, "text/plain", "Bad Request".getBytes(StandardCharsets.UTF_8), method.equals("HEAD"));
                return;
            }
            byte[] body;
            try (InputStream in = getAssets().open("www/" + path)) {
                body = readAll(in);
            } catch (Exception missing) {
                writeResponse(s, 404, "text/plain", "Not Found".getBytes(StandardCharsets.UTF_8), method.equals("HEAD"));
                return;
            }
            writeResponse(s, 200, mime(path), body, method.equals("HEAD"));
        } catch (Exception ignored) {}
    }

    private byte[] readAll(InputStream in) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[16384];
        int n;
        while ((n = in.read(buffer)) > 0) out.write(buffer, 0, n);
        return out.toByteArray();
    }

    private void writeResponse(Socket s, int code, String type, byte[] body, boolean head) throws Exception {
        OutputStream out = s.getOutputStream();
        String reason = code == 200 ? "OK" : code == 404 ? "Not Found" : code == 405 ? "Method Not Allowed" : "Bad Request";
        String headers = "HTTP/1.1 " + code + " " + reason + "\r\n" +
                "Content-Type: " + type + "; charset=utf-8\r\n" +
                "Content-Length: " + body.length + "\r\n" +
                "Cache-Control: " + (type.startsWith("image/") ? "public, max-age=604800" : "no-cache, must-revalidate") + "\r\n" +
                "Connection: close\r\n" +
                "X-Content-Type-Options: nosniff\r\n\r\n";
        out.write(headers.getBytes(StandardCharsets.UTF_8));
        if (!head) out.write(body);
        out.flush();
    }

    private String mime(String path) {
        String p = path.toLowerCase(Locale.ROOT);
        if (p.endsWith(".html") || p.endsWith(".htm")) return "text/html";
        if (p.endsWith(".js")) return "text/javascript";
        if (p.endsWith(".css")) return "text/css";
        if (p.endsWith(".json")) return "application/json";
        if (p.endsWith(".manifest") || p.endsWith(".appcache")) return "text/cache-manifest";
        if (p.endsWith(".wasm")) return "application/wasm";
        if (p.endsWith(".svg")) return "image/svg+xml";
        if (p.endsWith(".png")) return "image/png";
        if (p.endsWith(".jpg") || p.endsWith(".jpeg")) return "image/jpeg";
        if (p.endsWith(".webp")) return "image/webp";
        if (p.endsWith(".gif")) return "image/gif";
        if (p.endsWith(".ico")) return "image/x-icon";
        if (p.endsWith(".bin") || p.endsWith(".elf")) return "application/octet-stream";
        if (p.endsWith(".txt")) return "text/plain";
        if (p.endsWith(".woff2")) return "font/woff2";
        return "application/octet-stream";
    }

    private String getLanAddress() {
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces.hasMoreElements()) {
                NetworkInterface ni = interfaces.nextElement();
                if (!ni.isUp() || ni.isLoopback()) continue;
                Enumeration<InetAddress> addresses = ni.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    InetAddress a = addresses.nextElement();
                    if (a instanceof Inet4Address && !a.isLoopbackAddress() && !a.isLinkLocalAddress()) {
                        String host = a.getHostAddress();
                        if (host.startsWith("192.168.") || host.startsWith("10.") || host.matches("172\\.(1[6-9]|2[0-9]|3[01])\\..*")) return host;
                    }
                }
            }
        } catch (Exception ignored) {}
        return "Connect phone to the same Wi-Fi as your PS4";
    }

    private void refresh() {
        if (webView != null) webView.evaluateJavascript("window.updateHostState && window.updateHostState()", null);
    }

    @Override protected void onDestroy() {
        stopHost();
        super.onDestroy();
    }
}
