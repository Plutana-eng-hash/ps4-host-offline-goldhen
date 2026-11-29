package com.platinumhen.app;

import android.app.Activity;
import android.os.Bundle;
import android.util.Log;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.JavascriptInterface;
import android.widget.Toast;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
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
                        Thread worker = new Thread(() -> serve(client), "PlatinumHen-client");
                        worker.setDaemon(true);
                        worker.start();
                    } catch (Exception e) {
                        if (running) Log.e("PlatinumHen", "Accept failed", e);
                    }
                }
            }, "PlatinumHen-server");
            serverThread.setDaemon(true);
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
        refresh();
    }

    private String readLine(InputStream in) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        int previous = -1;
        while (out.size() < 8192) {
            int b = in.read();
            if (b < 0) break;
            if (previous == 13 && b == 10) {
                byte[] bytes = out.toByteArray();
                return new String(bytes, 0, Math.max(0, bytes.length - 1), StandardCharsets.ISO_8859_1);
            }
            out.write(b);
            previous = b;
        }
        return out.toString(StandardCharsets.ISO_8859_1.name());
    }

    private void serve(Socket socket) {
        try (Socket s = socket) {
            s.setSoTimeout(15000);
            InputStream in = s.getInputStream();
            String request = readLine(in);
            if (request == null || request.isEmpty()) return;
            String[] parts = request.split(" ");
            String method = parts.length > 0 ? parts[0] : "GET";
            String target = parts.length > 1 ? parts[1] : "/";
            int contentLength = 0;
            String header;
            while ((header = readLine(in)) != null && !header.isEmpty()) {
                int colon = header.indexOf(':');
                if (colon > 0 && header.substring(0, colon).trim().equalsIgnoreCase("Content-Length")) {
                    try { contentLength = Math.min(65536, Integer.parseInt(header.substring(colon + 1).trim())); }
                    catch (NumberFormatException ignored) {}
                }
            }
            String rawPath = target.split("\\?", 2)[0];
            String path = URLDecoder.decode(rawPath, "UTF-8");
            if (path.contains("..") || path.indexOf('\\') >= 0) {
                writeResponse(s, 400, "text/plain", "Bad Request".getBytes(StandardCharsets.UTF_8), false);
                return;
            }
            if (method.equals("POST")) {
                byte[] body = new byte[Math.max(0, contentLength)];
                int offset = 0;
                while (offset < body.length) {
                    int n = in.read(body, offset, body.length - offset);
                    if (n < 0) break;
                    offset += n;
                }
                if (path.equals("/event") || path.equals("/log")) {
                    Log.i("PlatinumHen", path + ": " + new String(body, 0, offset, StandardCharsets.UTF_8));
                    writeResponse(s, 204, "text/plain", new byte[0], false);
                } else {
                    writeResponse(s, 404, "text/plain", "Not Found".getBytes(StandardCharsets.UTF_8), false);
                }
                return;
            }
            if (!method.equals("GET") && !method.equals("HEAD")) {
                writeResponse(s, 405, "text/plain", "Method Not Allowed".getBytes(StandardCharsets.UTF_8), false);
                return;
            }
            if (path.equals("/health")) {
                writeResponse(s, 200, "text/plain", "ok".getBytes(StandardCharsets.UTF_8), method.equals("HEAD"));
                return;
            }
            while (path.startsWith("/")) path = path.substring(1);
            if (path.isEmpty()) path = "index.html";
            byte[] body;
            try (InputStream asset = getAssets().open("www/" + path)) {
                body = readAll(asset);
            } catch (Exception missing) {
                writeResponse(s, 404, "text/plain", "Not Found".getBytes(StandardCharsets.UTF_8), method.equals("HEAD"));
                return;
            }
            writeResponse(s, 200, mime(path), body, method.equals("HEAD"));
        } catch (Exception ignored) {}
    }

    private byte[] readAll(InputStream in) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[32768];
        int n;
        while ((n = in.read(buffer)) > 0) out.write(buffer, 0, n);
        return out.toByteArray();
    }

    private void writeResponse(Socket s, int code, String type, byte[] body, boolean head) throws Exception {
        OutputStream out = s.getOutputStream();
        String reason = code == 200 ? "OK" : code == 204 ? "No Content" : code == 404 ? "Not Found" : code == 405 ? "Method Not Allowed" : "Bad Request";
        boolean textual = type.startsWith("text/") || type.contains("javascript") || type.contains("json") || type.contains("xml");
        String contentType = textual ? type + "; charset=utf-8" : type;
        String cache = type.startsWith("image/") ? "public, max-age=604800" : "no-cache, must-revalidate";
        String headers = "HTTP/1.1 " + code + " " + reason + "\r\n" +
                "Content-Type: " + contentType + "\r\n" +
                "Content-Length: " + body.length + "\r\n" +
                "Cache-Control: " + cache + "\r\n" +
                "Connection: close\r\n" +
                "X-Content-Type-Options: nosniff\r\n\r\n";
        out.write(headers.getBytes(StandardCharsets.ISO_8859_1));
        if (!head && code != 204) out.write(body);
        out.flush();
    }

    private String mime(String path) {
        String p = path.toLowerCase(Locale.ROOT);
        if (p.endsWith(".html") || p.endsWith(".htm")) return "text/html";
        if (p.endsWith(".js") || p.endsWith(".mjs")) return "text/javascript";
        if (p.endsWith(".css")) return "text/css";
        if (p.endsWith(".json") || p.endsWith(".webmanifest")) return "application/json";
        if (p.endsWith(".manifest") || p.endsWith(".appcache")) return "text/cache-manifest";
        if (p.endsWith(".wasm")) return "application/wasm";
        if (p.endsWith(".svg")) return "image/svg+xml";
        if (p.endsWith(".png")) return "image/png";
        if (p.endsWith(".jpg") || p.endsWith(".jpeg")) return "image/jpeg";
        if (p.endsWith(".webp")) return "image/webp";
        if (p.endsWith(".gif")) return "image/gif";
        if (p.endsWith(".ico")) return "image/x-icon";
        if (p.endsWith(".bin") || p.endsWith(".elf")) return "application/octet-stream";
        if (p.endsWith(".txt") || p.endsWith(".md")) return "text/plain";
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
        running = false;
        try { if (serverSocket != null) serverSocket.close(); } catch (Exception ignored) {}
        super.onDestroy();
    }
}
