package com.ps4goldhen.host;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.res.AssetManager;
import android.os.Build;
import android.os.IBinder;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.URLDecoder;
import java.util.Locale;

import fi.iki.elonen.NanoHTTPD;

public class HostService extends Service {
    private static final String CHANNEL = "ps4_goldhen_host";
    private static final int NOTIFICATION_ID = 8135;
    private LocalServer server;

    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannel();
        startForeground(NOTIFICATION_ID, notification());
        try {
            File root = new File(getFilesDir(), "www");
            if (!new File(root, "1400/index.html").isFile()) copyAssets("www", root);
            server = new LocalServer(root);
            server.start(NanoHTTPD.SOCKET_READ_TIMEOUT, false);
        } catch (Exception e) {
            stopSelf();
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && "STOP".equals(intent.getAction())) {
            stopSelf();
            return START_NOT_STICKY;
        }
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        if (server != null) server.stop();
        stopForeground(true);
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) { return null; }

    private Notification notification() {
        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, CHANNEL)
                : new Notification.Builder(this);
        return builder.setContentTitle("PS4 GoldHEN Host")
                .setContentText("Local web server is running on port 8135")
                .setSmallIcon(android.R.drawable.stat_sys_upload_done)
                .setOngoing(true)
                .build();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(CHANNEL, "PS4 host server", NotificationManager.IMPORTANCE_LOW);
            getSystemService(NotificationManager.class).createNotificationChannel(channel);
        }
    }

    private void copyAssets(String assetPath, File destination) throws Exception {
        AssetManager assets = getAssets();
        String[] children = assets.list(assetPath);
        if (children != null && children.length > 0) {
            if (!destination.exists() && !destination.mkdirs()) throw new IllegalStateException("Cannot create " + destination);
            for (String child : children) copyAssets(assetPath + "/" + child, new File(destination, child));
        } else {
            File parent = destination.getParentFile();
            if (parent != null && !parent.exists() && !parent.mkdirs()) throw new IllegalStateException("Cannot create " + parent);
            try (InputStream in = assets.open(assetPath); FileOutputStream out = new FileOutputStream(destination)) {
                byte[] buffer = new byte[8192];
                int count;
                while ((count = in.read(buffer)) != -1) out.write(buffer, 0, count);
            }
        }
    }

    private static class LocalServer extends NanoHTTPD {
        private final File root;
        LocalServer(File root) { super("0.0.0.0", 8135); this.root = root; }

        @Override
        public Response serve(IHTTPSession session) {
            if (!Method.GET.equals(session.getMethod()) && !Method.HEAD.equals(session.getMethod())) {
                return newFixedLengthResponse(Response.Status.METHOD_NOT_ALLOWED, "text/plain", "Method not allowed");
            }
            try {
                String path = URLDecoder.decode(session.getUri(), "UTF-8");
                if (path == null || path.equals("/")) path = "/index.html";
                if (path.contains("\\") || path.contains("..")) return newFixedLengthResponse(Response.Status.FORBIDDEN, "text/plain", "Forbidden");
                File file = new File(root, path.startsWith("/") ? path.substring(1) : path).getCanonicalFile();
                if (!file.getPath().startsWith(root.getCanonicalPath() + File.separator) || !file.isFile()) {
                    return newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "Not found");
                }
                String mime = mimeType(file.getName());
                if (Method.HEAD.equals(session.getMethod())) return newFixedLengthResponse(Response.Status.OK, mime, "");
                return newFixedLengthResponse(Response.Status.OK, mime, new java.io.FileInputStream(file), file.length());
            } catch (Exception e) {
                return newFixedLengthResponse(Response.Status.INTERNAL_ERROR, "text/plain", "Server error");
            }
        }

        private String mimeType(String name) {
            String lower = name.toLowerCase(Locale.ROOT);
            if (lower.endsWith(".html") || lower.endsWith(".htm")) return "text/html; charset=utf-8";
            if (lower.endsWith(".js")) return "application/javascript";
            if (lower.endsWith(".css")) return "text/css";
            if (lower.endsWith(".json")) return "application/json";
            if (lower.endsWith(".manifest")) return "text/cache-manifest";
            if (lower.endsWith(".png")) return "image/png";
            if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) return "image/jpeg";
            if (lower.endsWith(".svg")) return "image/svg+xml";
            if (lower.endsWith(".ico")) return "image/x-icon";
            if (lower.endsWith(".woff")) return "font/woff";
            if (lower.endsWith(".woff2")) return "font/woff2";
            if (lower.endsWith(".wasm")) return "application/wasm";
            return "application/octet-stream";
        }
    }
}
