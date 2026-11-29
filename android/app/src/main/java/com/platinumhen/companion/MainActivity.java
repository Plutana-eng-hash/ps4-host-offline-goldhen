package com.platinumhen.companion;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Enumeration;
import java.util.Locale;

public final class MainActivity extends Activity {
    private static final int PORT = 8135;
    private WebView webView;
    private volatile boolean running;
    private volatile ServerSocket serverSocket;
    private Thread serverThread;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        webView = new WebView(this);
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        webView.addJavascriptInterface(new HostBridge(), "NativeHost");
        webView.setWebViewClient(new WebViewClient());
        webView.setWebChromeClient(new WebChromeClient());
        setContentView(webView);
        webView.loadUrl("file:///android_asset/index.html");
        startHostServer();
    }

    private synchronized void startHostServer() {
        if (running) return;
        running = true;
        serverThread = new Thread(() -> {
            try {
                ServerSocket socket = new ServerSocket(PORT, 24, InetAddress.getByName("0.0.0.0"));
                serverSocket = socket;
                while (running) {
                    Socket client = socket.accept();
                    Thread worker = new Thread(() -> serve(client), "PlatinumHen-HTTP-client");
                    worker.setDaemon(true);
                    worker.start();
                }
            } catch (IOException error) {
                running = false;
            } finally {
                serverSocket = null;
            }
        }, "PlatinumHen-HTTP-server");
        serverThread.setDaemon(true);
        serverThread.start();
    }

    private void serve(Socket client) {
        try (Socket connection = client;
             BufferedInputStream input = new BufferedInputStream(connection.getInputStream());
             BufferedOutputStream output = new BufferedOutputStream(connection.getOutputStream())) {
            String requestLine = readLine(input);
            if (requestLine == null) return;
            String[] parts = requestLine.split(" ");
            if (parts.length < 2) {
                writeResponse(output, 400, "text/plain; charset=utf-8", "Bad request".getBytes(StandardCharsets.UTF_8));
                return;
            }
            String method = parts[0].toUpperCase(Locale.ROOT);
            String path;
            try {
                path = new URI(parts[1]).getPath();
            } catch (Exception ignored) {
                path = "/";
            }
            String line;
            while ((line = readLine(input)) != null && !line.isEmpty()) { /* consume headers */ }
            if (!"GET".equals(method) && !"HEAD".equals(method)) {
                writeResponse(output, 405, "text/plain; charset=utf-8", "Method not allowed".getBytes(StandardCharsets.UTF_8));
                return;
            }
            if ("/health".equals(path)) {
                byte[] body = "PlatinumHen host online".getBytes(StandardCharsets.UTF_8);
                writeResponse(output, 200, "text/plain; charset=utf-8", "HEAD".equals(method) ? new byte[0] : body);
                return;
            }
            if (path == null || path.equals("/")) path = "/index.html";
            if (path.contains("..") || path.contains("\\") || path.startsWith("//")) {
                writeResponse(output, 403, "text/plain; charset=utf-8", "Forbidden".getBytes(StandardCharsets.UTF_8));
                return;
            }
            String assetPath = "host" + path;
            if (path.endsWith("/")) assetPath += "index.html";
            byte[] body;
            try (InputStream stream = getAssets().open(assetPath)) {
                body = readAll(stream);
            } catch (IOException missing) {
                writeResponse(output, 404, "text/plain; charset=utf-8", "Not found".getBytes(StandardCharsets.UTF_8));
                return;
            }
            String type = mimeType(path);
            writeResponse(output, 200, type, "HEAD".equals(method) ? new byte[0] : body);
        } catch (IOException ignored) {
            // A browser may close a connection while navigating; this is harmless.
        }
    }

    private static String readLine(BufferedInputStream input) throws IOException {
        ByteArrayOutputStream line = new ByteArrayOutputStream();
        int value;
        while ((value = input.read()) != -1) {
            if (value == '\n') break;
            if (value != '\r' && line.size() < 8192) line.write(value);
        }
        if (value == -1 && line.size() == 0) return null;
        return line.toString("UTF-8");
    }

    private static byte[] readAll(InputStream stream) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int count;
        while ((count = stream.read(buffer)) != -1) output.write(buffer, 0, count);
        return output.toByteArray();
    }

    private static String mimeType(String path) {
        String lower = path.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".html") || lower.endsWith(".htm")) return "text/html; charset=utf-8";
        if (lower.endsWith(".js")) return "application/javascript; charset=utf-8";
        if (lower.endsWith(".css")) return "text/css; charset=utf-8";
        if (lower.endsWith(".json")) return "application/json; charset=utf-8";
        if (lower.endsWith(".svg")) return "image/svg+xml";
        if (lower.endsWith(".png")) return "image/png";
        if (lower.endsWith(".ico")) return "image/x-icon";
        if (lower.endsWith(".txt")) return "text/plain; charset=utf-8";
        return "application/octet-stream";
    }

    private static void writeResponse(BufferedOutputStream output, int code, String type, byte[] body) throws IOException {
        String label = code == 200 ? "OK" : code == 400 ? "Bad Request" : code == 403 ? "Forbidden" : code == 404 ? "Not Found" : code == 405 ? "Method Not Allowed" : "Error";
        String headers = "HTTP/1.1 " + code + " " + label + "\r\n"
                + "Content-Type: " + type + "\r\n"
                + "Content-Length: " + body.length + "\r\n"
                + "Connection: close\r\n"
                + "X-Content-Type-Options: nosniff\r\n\r\n";
        output.write(headers.getBytes(StandardCharsets.US_ASCII));
        output.write(body);
        output.flush();
    }

    private String hostUrl() {
        String address = localIpv4();
        return address == null ? "Network address unavailable" : "http://" + address + ":" + PORT;
    }

    private static String localIpv4() {
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            for (NetworkInterface network : Collections.list(interfaces)) {
                if (!network.isUp() || network.isLoopback()) continue;
                for (InetAddress address : Collections.list(network.getInetAddresses())) {
                    if (!address.isLoopbackAddress() && address.getHostAddress().indexOf(':') < 0) return address.getHostAddress();
                }
            }
        } catch (Exception ignored) { }
        return null;
    }

    public final class HostBridge {
        @JavascriptInterface public String getHostUrl() { return hostUrl(); }
        @JavascriptInterface public String getHostStatus() { return running ? "RUNNING" : "STOPPED"; }
        @JavascriptInterface public void restartHost() {
            stopHostServer();
            startHostServer();
        }
    }

    private synchronized void stopHostServer() {
        running = false;
        ServerSocket socket = serverSocket;
        if (socket != null) {
            try { socket.close(); } catch (IOException ignored) { }
        }
        serverSocket = null;
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) webView.goBack();
        else super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        stopHostServer();
        if (webView != null) {
            webView.removeJavascriptInterface("NativeHost");
            webView.destroy();
        }
        super.onDestroy();
    }
}
