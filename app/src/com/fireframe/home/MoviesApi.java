package com.fireframe.home;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import org.json.JSONObject;

// The TV's side of the bridge on Alexandria (see projects/tv-bridge): browse, search and ask for movies, and read
// what is downloading. The address and the token live in this app's own preferences, set once with adb.
final class MoviesApi {
    private MoviesApi() {}

    interface Done { void got(JSONObject json, String error); }

    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final LruCache<String, Bitmap> POSTERS = new LruCache<>(40);
    private static final java.util.Set<String> LOADING = new java.util.HashSet<>();

    static SharedPreferences prefs(Context c) { return c.getApplicationContext().getSharedPreferences("movies", Context.MODE_PRIVATE); }

    static boolean configured(Context c) {
        SharedPreferences p = prefs(c);
        return !MovieMath.baseUrl(p.getString("url", "")).isEmpty() && p.getString("token", "").length() >= 32;
    }

    static void configure(Context c, String url, String token) {
        prefs(c).edit().putString("url", MovieMath.baseUrl(url)).putString("token", token == null ? "" : token.trim()).apply();
    }

    static void get(Context c, String path, Done cb) { call(c, "GET", path, null, cb); }
    static void post(Context c, String path, String body, Done cb) { call(c, "POST", path, body, cb); }

    private static void call(Context c, String method, String path, String body, Done cb) {
        final SharedPreferences p = prefs(c);
        final String url = MovieMath.baseUrl(p.getString("url", "")), token = p.getString("token", "");
        new Thread(() -> {
            JSONObject out = null;
            String err = null;
            HttpURLConnection h = null;
            try {
                h = (HttpURLConnection) new URL(url + path).openConnection();
                h.setRequestMethod(method);
                h.setConnectTimeout(8000);
                h.setReadTimeout(15000);
                h.setRequestProperty("Authorization", "Bearer " + token);
                h.setRequestProperty("Accept", "application/json");
                if (body != null) {
                    h.setDoOutput(true);
                    h.setRequestProperty("Content-Type", "application/json");
                    try (OutputStream o = h.getOutputStream()) { o.write(body.getBytes("UTF-8")); }
                }
                int code = h.getResponseCode();
                InputStream in = code < 400 ? h.getInputStream() : h.getErrorStream();
                ByteArrayOutputStream buf = new ByteArrayOutputStream();
                if (in != null) { byte[] b = new byte[8192]; int n; while ((n = in.read(b)) > 0) buf.write(b, 0, n); in.close(); }
                String text = buf.toString("UTF-8");
                if (code == 401) err = "The token was refused";
                else if (code == 429) err = "Too many tries, wait a minute";
                else if (code >= 400) err = "The server said " + code;
                else out = new JSONObject(text);
            } catch (Exception e) {
                err = "No connection to Alexandria";
            } finally {
                if (h != null) h.disconnect();
            }
            final JSONObject fo = out;
            final String fe = err;
            MAIN.post(() -> cb.got(fo, fe));
        }, "movies-api").start();
    }

    // A poster from TMDB. It comes back at once if it is in memory, and otherwise null while it loads, then onLoad runs.
    static Bitmap poster(String path, Runnable onLoad) {
        if (path == null || path.isEmpty() || !path.startsWith("/") || path.contains("..")) return null;
        Bitmap b = POSTERS.get(path);
        if (b != null) return b;
        synchronized (LOADING) { if (!LOADING.add(path)) return null; }
        new Thread(() -> {
            Bitmap got = null;
            HttpURLConnection h = null;
            try {
                h = (HttpURLConnection) new URL("https://image.tmdb.org/t/p/w342" + path).openConnection();
                h.setConnectTimeout(8000);
                h.setReadTimeout(15000);
                try (InputStream in = h.getInputStream()) { got = BitmapFactory.decodeStream(in); }
            } catch (Exception e) {
                got = null;
            } finally {
                if (h != null) h.disconnect();
            }
            final Bitmap fg = got;
            synchronized (LOADING) { LOADING.remove(path); }
            if (fg != null) { POSTERS.put(path, fg); MAIN.post(onLoad); }
        }, "movies-poster").start();
        return null;
    }
}
