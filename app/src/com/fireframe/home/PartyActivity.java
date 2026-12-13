package com.fireframe.home;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.FrameLayout;

// Party mode: full screen colour and motion that follows the music playing on the TV, and
// the same colours sent to a WLED strip. Opens from the app list as "Party Mode".
//   what is playing  -> Android media sessions (Spotify and others), NowPlaying
//   the beat         -> Android Visualizer on the real audio output, BeatDetector
//   the lights       -> WLED UDP realtime, WledLink
// Left and Right change the look, Up and Down switch between album colours and the
// Georgia Tech and Lambda Chi Alpha colours, OK shows or hides the info panel.
public class PartyActivity extends Activity {
    private PartyView view;
    private WebView web;
    private volatile String presetName = "", webFps = "";
    private NowPlaying now;
    private final BeatDetector beat = BeatDetector.get();
    private boolean askedCapture;
    private final WledLink wled = new WledLink();
    private HandlerThread poller;
    private Handler pollHandler;
    private boolean lightsOn;

    private final Runnable poll = new Runnable() {
        public void run() {
            now.poll();
            if (pollHandler != null) pollHandler.postDelayed(this, 1200);
        }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        now = new NowPlaying(this);
        view = new PartyView(this, now, beat, wled);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);
        web = makeWeb();
        if (web != null) root.addView(web, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        root.addView(view, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(root);
        view.web = web != null;
        view.syncMs = getSharedPreferences("party", MODE_PRIVATE).getInt("sync", 0);
        view.styleChanged = new Runnable() { public void run() { showWeb(view.style < PartyView.WEB); } };
        view.nextPreset = new Step() { public void accept(int d) { js("window.nextPreset(" + d + ")"); } };
        view.requestFocus();
        showWeb(view.style < PartyView.WEB);
    }

    // The MilkDrop style: Butterchurn (MIT) in a WebView, fed with the captured audio.
    private WebView makeWeb() {
        try {
            WebView w = new WebView(this);
            w.setBackgroundColor(Color.BLACK);
            w.setFocusable(false);
            w.setFocusableInTouchMode(false);
            WebSettings st = w.getSettings();
            st.setJavaScriptEnabled(true);
            st.setDomStorageEnabled(true);
            st.setMediaPlaybackRequiresUserGesture(false);
            w.addJavascriptInterface(new Bridge(), "FF");
            w.loadUrl("file:///android_asset/party/index.html");
            return w;
        } catch (Throwable t) {
            return null;
        }
    }

    private void js(String code) {
        if (web != null) web.evaluateJavascript(code, null);
    }

    private void showWeb(boolean on) {
        if (web == null) return;
        web.setVisibility(on ? View.VISIBLE : View.INVISIBLE);
        if (on) { web.onResume(); js("window.setMode(" + view.style + ")"); js("window.run(true)"); }
        else { js("window.run(false)"); web.onPause(); }
        view.webFps = webFps;
    }

    final class Bridge {
        private final java.util.ArrayDeque<Snap> q = new java.util.ArrayDeque<Snap>();

        final class Snap { long t; String s; }

        // One line per frame: counters and levels, three colours, the 24 spectrum bands, then the raw waveform.
        private String build() {
            boolean on = beat.live() && now.playing;
            StringBuilder b = new StringBuilder(3000);
            b.append(beat.beats).append(',').append(beat.beatPower).append(',').append(on ? beat.level : 0f).append(',')
                .append(on ? beat.bass : 0f).append(',').append(on ? beat.mid : 0f).append(',').append(on ? beat.high : 0f);
            int[] pal = view.palette();
            for (int i = 0; i < 3; i++) {
                int col = Palette.vivid(pal[i % pal.length]);
                b.append(',').append(Color.red(col) / 255f).append(',').append(Color.green(col) / 255f).append(',').append(Color.blue(col) / 255f);
            }
            for (int i = 0; i < BeatDetector.BANDS; i++) b.append(',').append(on ? beat.bands[i] : 0f);
            byte[] w = new byte[2048];
            synchronized (beat.waveL) {
                System.arraycopy(beat.waveL, 0, w, 0, 1024);
                System.arraycopy(beat.waveR, 0, w, 1024, 1024);
            }
            return b.append('|').append(android.util.Base64.encodeToString(w, android.util.Base64.NO_WRAP)).toString();
        }

        @JavascriptInterface public synchronized String frame() {
            long t = SystemClock.uptimeMillis();
            Snap n = new Snap();
            n.t = t;
            n.s = build();
            q.addLast(n);
            while (q.size() > 1 && t - q.peekFirst().t > 2500) q.removeFirst();
            long want = t - view.syncMs;
            Snap pick = q.peekFirst();
            for (Snap s : q) { if (s.t <= want) pick = s; else break; }
            return pick.s;
        }

        @JavascriptInterface public void preset(String n) { view.preset = n == null ? "" : n; }
        @JavascriptInterface public void fps(String f) { view.webFps = f; }
    }

    @Override protected void onResume() {
        super.onResume();
        if (web != null) { web.onResume(); if (view.style < PartyView.WEB) js("window.run(true)"); }
        poller = new HandlerThread("party-poll");
        poller.start();
        pollHandler = new Handler(poller.getLooper());
        pollHandler.post(poll);
        startBeat();
        startLights();
        // Android 10 and newer give apps no access to the output mix, so listen through
        // playback capture. One confirmation with the remote, once per visit.
        if (Build.VERSION.SDK_INT >= 29 && !askedCapture && !"capture".equals(beat.source)) {
            askedCapture = true;
            view.postDelayed(new Runnable() { public void run() { askForCapture(); } }, 700);
        }
    }

    @Override protected void onPause() {
        super.onPause();
        if (pollHandler != null) pollHandler.removeCallbacksAndMessages(null);
        if (poller != null) poller.quit();
        pollHandler = null;
        if (web != null) { js("window.run(false)"); web.onPause(); }
        beat.stopAll();
        stopService(new android.content.Intent(this, CaptureService.class));
        wled.stop();
        lightsOn = false;
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        if (web != null) { web.destroy(); web = null; }
    }

    private void startBeat() {
        if ("capture".equals(beat.source)) return;
        // Android 10 and newer (every Fire OS 8 TV) hand the Visualizer silence, and it can look
        // alive while it is not. Only playback capture works there, so do not start it.
        if (Build.VERSION.SDK_INT >= 29) { beat.status = "press MENU to let FireFrame hear the music"; return; }
        if (Build.VERSION.SDK_INT >= 23 && checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            beat.status = "needs microphone permission";
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 7);
            return;
        }
        beat.startVisualizer();
    }

    @Override public void onRequestPermissionsResult(int code, String[] perms, int[] results) {
        if (code == 7 && results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) beat.startVisualizer();
        else beat.status = "permission denied";
    }

    // On Android 10 and newer the Visualizer is silent, so ask once to capture playback instead.
    void askForCapture() {
        try {
            android.media.projection.MediaProjectionManager m =
                (android.media.projection.MediaProjectionManager) getSystemService(Context.MEDIA_PROJECTION_SERVICE);
            startActivityForResult(m.createScreenCaptureIntent(), 9);
        } catch (Exception e) {
            beat.status = "capture not available";
        }
    }

    @Override protected void onActivityResult(int req, int result, android.content.Intent data) {
        if (req != 9) return;
        if (result != RESULT_OK || data == null) { beat.status = "capture declined"; return; }
        android.content.Intent i = new android.content.Intent(this, CaptureService.class);
        i.putExtra(CaptureService.EXTRA_CODE, result);
        i.putExtra(CaptureService.EXTRA_DATA, data);
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(i); else startService(i);
    }

    // The strip address comes from, in order: an adb extra (--es wled 192.168.1.50, or "off"),
    // the last address used, or mDNS discovery of any WLED on the network.
    private void startLights() {
        SharedPreferences sp = getSharedPreferences("party", MODE_PRIVATE);
        String extra = getIntent() == null ? null : getIntent().getStringExtra("wled");
        if (extra != null) sp.edit().putString("wled_host", extra).apply();
        String host = sp.getString("wled_host", null);
        if ("off".equals(host)) { wled.status = "off"; return; }
        wled.start(this, "auto".equals(host) ? null : host);
        lightsOn = true;
    }

    @Override protected void onNewIntent(android.content.Intent i) {
        super.onNewIntent(i);
        setIntent(i);
        if (lightsOn) { wled.stop(); }
        startLights();
        if (Build.VERSION.SDK_INT >= 29 && !"capture".equals(beat.source)) {
            view.postDelayed(new Runnable() { public void run() { askForCapture(); } }, 500);
        }
    }

    interface Step { void accept(int d); }

    static final class PartyView extends View {
        static final int STYLES = 9, WEB = 5, ALBUM = 7;
        static final String[] STYLE_NAMES = {"MILKDROP", "TUNNEL", "FRACTAL", "SYNTHWAVE", "SPECTRUM", "RINGS", "BARS", "ALBUM", "STRIPES"};
        final NowPlaying np;
        final BeatDetector bd;
        final WledLink wl;
        final Ui ui;
        final int[] brandPal = {Brand.PURPLE, Brand.YELLOW, Brand.GREEN, Brand.GOLD, Brand.NAVY};
        int style = 4, shift, lastBeats; // opens on SPECTRUM, the one where the beat is easiest to see
        boolean web;
        volatile int syncMs;
        String preset = "", webFps = "";
        Runnable styleChanged;
        Step nextPreset;
        boolean albumColors = true;
        long panelUntil, lastNow, lastShiftAt;
        float phase, energy, levelPeak = 0.02f;

        PartyView(Context c, NowPlaying np, BeatDetector bd, WledLink wl) {
            super(c);
            this.np = np; this.bd = bd; this.wl = wl;
            ui = new Ui(c);
            setFocusable(true);
            setFocusableInTouchMode(true);
            panelUntil = SystemClock.uptimeMillis() + 7000;
        }

        @Override public boolean onKeyDown(int k, KeyEvent e) {
            long t = SystemClock.uptimeMillis();
            switch (k) {
                case KeyEvent.KEYCODE_MENU:
                    if (getContext() instanceof PartyActivity) ((PartyActivity) getContext()).askForCapture();
                    break;
                case KeyEvent.KEYCODE_DPAD_LEFT:
                    do style = (style + STYLES - 1) % STYLES; while (!web && style < WEB);
                    if (styleChanged != null) styleChanged.run();
                    break;
                case KeyEvent.KEYCODE_DPAD_RIGHT:
                    do style = (style + 1) % STYLES; while (!web && style < WEB);
                    if (styleChanged != null) styleChanged.run();
                    break;
                // The sound reaches the TV a moment after it is heard here (HDMI, soundbar, Bluetooth).
                // Rewind and fast forward delay the picture to line it up.
                case KeyEvent.KEYCODE_MEDIA_REWIND: syncMs = Math.max(0, syncMs - 40); saveSync(); break;
                case KeyEvent.KEYCODE_MEDIA_FAST_FORWARD: syncMs = Math.min(1500, syncMs + 40); saveSync(); break;
                case KeyEvent.KEYCODE_DPAD_UP:
                case KeyEvent.KEYCODE_DPAD_DOWN:
                    // In MilkDrop style these pick the next or previous preset, elsewhere they swap the colour set.
                    if (style == 0 && nextPreset != null) nextPreset.accept(k == KeyEvent.KEYCODE_DPAD_UP ? -1 : 1);
                    else albumColors = !albumColors;
                    break;
                default:
                    if (!Games.ok(k) || k == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) return super.onKeyDown(k, e);
                    panelUntil = panelUntil > t ? 0 : t + 600000;
                    invalidate();
                    return true;
            }
            panelUntil = t + 6000;
            invalidate();
            return true;
        }

        void saveSync() {
            getContext().getSharedPreferences("party", Context.MODE_PRIVATE).edit().putInt("sync", syncMs).apply();
        }

        int[] palette() {
            if (albumColors && np.found && np.art != null) return np.colors;
            return brandPal;
        }

        @Override protected void onDraw(Canvas c) {
            long t = SystemClock.uptimeMillis();
            float dt = lastNow == 0 ? 0.016f : Math.min(0.1f, (t - lastNow) / 1000f);
            lastNow = t;
            int[] pal = palette();
            int n = pal.length;
            // Beat: each real beat steps the colour. Without beat data the colour drifts slowly.
            int beats = bd.beats;
            if (bd.live() && beats != lastBeats) { shift++; lastBeats = beats; }
            else if (!bd.live() && t - lastShiftAt > 4000) { shift++; lastShiftAt = t; }
            float pulse;
            if (bd.live() && np.playing) pulse = (float) Math.exp(-(System.currentTimeMillis() - bd.beatAt) / 1000f * 6f);
            else pulse = 0.3f + 0.12f * (float) Math.sin(t / 1000f * 1.3f);
            phase += dt * (0.03f + 0.1f * pulse);
            // How loud it is right now compared with the loudest recent moment, 0 to 1, quick up and slower down.
            float lv = bd.live() ? bd.level : 0f;
            levelPeak = Math.max(lv, levelPeak * 0.998f);
            float target = Math.min(1f, lv / Math.max(levelPeak, 0.02f));
            energy += (target - energy) * (target > energy ? 0.6f : 0.15f);
            lights(pal, pulse);

            c.save();
            Ui.fit(c, getWidth(), getHeight());
            switch (style) {
                case 5: rings(c, pal, pulse); break;
                case 6: bars(c, pal, pulse, t); break;
                case 7: album(c, pal, pulse); break;
                case 8: stripes(c, pal, pulse, t); break;
                default: break; // 0 to 4 are drawn by the WebView underneath
            }
            overlay(c, t);
            c.restore();
            if (style < WEB) postInvalidateDelayed(80); else postInvalidateOnAnimation();
        }

        // The strip uses vivid versions of the three colours currently on screen.
        private void lights(int[] pal, float pulse) {
            int n = pal.length;
            wl.c1 = Palette.vivid(pal[shift % n] == Brand.NAVY ? Brand.YELLOW : pal[shift % n]);
            wl.c2 = Palette.vivid(pal[(shift + 1) % n] == Brand.NAVY ? Brand.PURPLE : pal[(shift + 1) % n]);
            wl.c3 = Palette.vivid(pal[(shift + 2) % n] == Brand.NAVY ? Brand.GREEN : pal[(shift + 2) % n]);
            wl.brightness = 0.22f + 0.78f * Math.min(1f, pulse);
            wl.phase = phase;
        }

        // Each ring follows one slice of the spectrum. Soft sounds barely move it and heavy ones
        // push it a long way (the curve is squared), and a beat kicks the whole set by how hard it hit.
        private final float[] ringV = new float[10];
        private void rings(Canvas c, int[] pal, float pulse) {
            int n = pal.length;
            ui.rect(c, 0, 0, Ui.W, Ui.H, pal[shift % n]);
            ui.p.setStyle(Paint.Style.FILL);
            boolean on = bd.live() && np.playing;
            float e2 = energy * energy;
            float hit = bd.beatPower * bd.beatPower;
            float kick = pulse * (0.15f + 0.85f * hit);
            float base = 100 + 55 * e2;
            for (int i = 9; i >= 1; i--) {
                int b = Math.min(BeatDetector.BANDS - 1, (10 - i) * BeatDetector.BANDS / 10);
                float v = on ? bd.bands[b] : 0.1f;
                ringV[i] += (v - ringV[i]) * (v > ringV[i] ? 0.45f : 0.1f);
                float shaped = ringV[i] * ringV[i] * ringV[i];
                float r = i * base + shaped * 260 + kick * 150;
                ui.p.setColor(pal[(shift + i) % n]);
                c.drawCircle(Ui.W / 2f, Ui.H / 2f, r, ui.p);
            }
            ui.p.setColor(Brand.INK);
            c.drawCircle(Ui.W / 2f, Ui.H / 2f, 40 + 150 * kick + 40 * e2, ui.p);
        }

        private void bars(Canvas c, int[] pal, float pulse, long t) {
            int n = pal.length;
            ui.rect(c, 0, 0, Ui.W, Ui.H, Brand.INK);
            int cnt = BeatDetector.BANDS;
            float gap = 14, w = (Ui.W - 96 - gap * (cnt - 1)) / cnt;
            for (int i = 0; i < cnt; i++) {
                float v;
                if (bd.live() && np.playing) v = bd.bands[i];
                else v = 0.12f + 0.08f * (float) Math.sin(t / 700f + i * 0.5f);
                float h = 90 + v * 760;
                float x = 48 + i * (w + gap);
                ui.rect(c, x, Ui.H - 60 - h, x + w, Ui.H - 60, pal[(shift + i * 3 / cnt) % n]);
            }
            ui.rect(c, 0, 0, Ui.W, 22, pal[shift % n]);
        }

        private void album(Canvas c, int[] pal, float pulse) {
            int n = pal.length;
            ui.rect(c, 0, 0, Ui.W, Ui.H, pal[shift % n]);
            float s = 620 + 36 * pulse, x = 190, y = 230 - 18 * pulse;
            ui.rect(c, x + 34, y + 34, x + s + 34, y + s + 34, pal[(shift + 1) % n]);
            Bitmap art = np.art;
            if (art != null) {
                c.drawBitmap(art, null, new RectF(x, y, x + s, y + s), ui.p);
            } else {
                ui.rect(c, x, y, x + s, y + s, Brand.NAVY);
                ui.text(c, "ΛΧΑ", x + s / 2, y + s / 2 + 70, 190, Brand.PAPER, Brand.BLOCK, Paint.Align.CENTER);
            }
            String title = np.found && np.title.length() > 0 ? np.title : "PARTY MODE";
            int light = isLight(pal[shift % n]) ? Brand.INK : Brand.PAPER;
            ui.wrap(c, title.toUpperCase(), 1000, 480, 800, 104, 112, light, Brand.BLOCK, Paint.Align.LEFT);
            if (np.found && np.artist.length() > 0)
                ui.wrap(c, np.artist, 1004, 700, 800, 46, 60, light, ui.bold, Paint.Align.LEFT);
        }

        private void stripes(Canvas c, int[] pal, float pulse, long t) {
            int n = pal.length;
            ui.rect(c, 0, 0, Ui.W, Ui.H, pal[shift % n]);
            c.save();
            c.rotate(-18, Ui.W / 2f, Ui.H / 2f);
            float band = 200 + 80 * pulse;
            float off = (t / 12f) % (band * n);
            int i = 0;
            for (float x = -1000 - off; x < Ui.W + 1000; x += band, i++)
                ui.rect(c, x, -800, x + band, Ui.H + 800, pal[(shift + i) % n]);
            c.restore();
        }

        private static boolean isLight(int col) {
            return (Color.red(col) * 299 + Color.green(col) * 587 + Color.blue(col) * 114) / 1000 > 150;
        }

        // Track name appears for a few seconds after a change or a key press, and a short
        // status list says honestly which of the three parts is actually working.
        private void overlay(Canvas c, long t) {
            boolean panel = t < panelUntil;
            if (!np.found && !panel) panel = true;
            if (style != ALBUM || !np.found) {
                float y = Ui.H - Ui.SAFE_Y - 170;
                float h = 170, x0 = Ui.SAFE_X;
                ui.rect(c, x0, y, x0 + 960, y + h, 0xe6170b21);
                ui.rect(c, x0, y, x0 + 8, y + h, Brand.YELLOW);
                Bitmap art = np.art;
                float tx = x0 + 34;
                if (np.found && art != null) {
                    c.drawBitmap(art, null, new RectF(x0 + 22, y + 12, x0 + 22 + 146, y + 12 + 146), ui.p);
                    tx = x0 + 196;
                }
                String line1 = np.found ? np.title : "Nothing playing yet";
                String line2 = np.found ? np.artist : "Start a song in Spotify";
                ui.text(c, trimTo(line1, 30), tx, y + 74, 44, Brand.PAPER, ui.bold, Paint.Align.LEFT);
                ui.text(c, trimTo(line2, 40), tx, y + 126, 32, Brand.YELLOW, ui.body, Paint.Align.LEFT);
            }
            if (panel) {
                float x = Ui.W - Ui.SAFE_X, y = Ui.SAFE_Y + 40;
                ui.rect(c, x - 760, y - 36, x, y + 232, 0xe0170b21);
                ui.caps(c, "PARTY MODE  " + STYLE_NAMES[style] + (style == 0 ? "  " + trimTo(preset, 28).toUpperCase() : albumColors ? "  ALBUM COLORS" : "  TECH AND LXA COLORS"),
                    x - 24, y, 24, Brand.PAPER, 4, Paint.Align.RIGHT);
                ui.caps(c, np.access ? (np.found ? "MUSIC  " + np.app : "MUSIC  WAITING FOR A PLAYER") : "MUSIC  ACCESS NOT GRANTED",
                    x - 24, y + 52, 22, np.found ? Brand.YELLOW : Brand.GOLD, 3, Paint.Align.RIGHT);
                ui.caps(c, "BEAT  " + (bd.live() ? "AUDIO " + Math.round(energy * 100) + "%  " + bd.beats + " BEATS" + (style < WEB && webFps.length() > 0 ? "  " + webFps.toUpperCase() : "") + "  SYNC " + syncMs + "MS" : bd.running ? "LISTENING, NO SOUND YET" : "OFF, " + trim(bd.status)),
                    x - 24, y + 100, 22, bd.live() ? Brand.YELLOW : Brand.GOLD, 3, Paint.Align.RIGHT);
                ui.caps(c, "LIGHTS  " + trim(wl.status).toUpperCase(),
                    x - 24, y + 148, 22, wl.reachable ? Brand.YELLOW : Brand.GOLD, 3, Paint.Align.RIGHT);
                ui.caps(c, (style == 0 ? "LEFT RIGHT LOOK   UP DOWN PRESET   REW FF SYNC   MENU HEAR" : "LEFT RIGHT LOOK   UP DOWN COLORS   REW FF SYNC   MENU HEAR"),
                    x - 24, y + 202, 20, Brand.GOLD, 3, Paint.Align.RIGHT);
            }
            if (!np.access) {
                ui.rect(c, Ui.W / 2f - 760, 420, Ui.W / 2f + 760, 640, 0xe0170b21);
                ui.text(c, "Spotify is not connected", Ui.W / 2f, 500, 56, Brand.PAPER, Brand.BLOCK, Paint.Align.CENTER);
                ui.text(c, "On your computer run:  fireframe.sh party <tv ip>", Ui.W / 2f, 570, 34, Brand.GOLD, ui.body, Paint.Align.CENTER);
            }
        }

        private static String trimTo(String s, int n) {
            if (s == null) return "";
            return s.length() > n ? s.substring(0, n - 1) + "\u2026" : s;
        }

        private static String trim(String s) {
            if (s == null) return "";
            return s.length() > 34 ? s.substring(0, 34) : s;
        }
    }
}
