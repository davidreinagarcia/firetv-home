package com.fireframe.home;

import android.app.Activity;
import android.content.Context;
import android.graphics.*;
import android.os.Bundle;
import android.os.SystemClock;
import android.text.InputType;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

// Movies: browse what is on, search by typing or by voice, open a movie and ask Alexandria for it. Jellyseerr does the
// asking and Radarr the downloading (profile "TV 1080p 8GB": 1080p, English audio, Spanish too when there is a dual
// release, never over 8 GB). The home screen shows the download as it goes.
public class MoviesActivity extends Activity {
    private MoviesView view;
    private EditText edit;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        // adb shell am start -n com.fireframe.home/.MoviesActivity --es url tv.example.com --es token <token>
        if (getIntent().hasExtra("token")) MoviesApi.configure(this, getIntent().getStringExtra("url") != null ? getIntent().getStringExtra("url") : "https://tvapi.queenalexandria.online", getIntent().getStringExtra("token"));
        FrameLayout root = new FrameLayout(this);
        view = new MoviesView(this);
        root.addView(view, new FrameLayout.LayoutParams(-1, -1));
        edit = new EditText(this);
        edit.setSingleLine(true);
        edit.setInputType(InputType.TYPE_CLASS_TEXT);
        edit.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        edit.setHint("Type or say a movie");
        edit.setTextColor(0xfffff8e5);
        edit.setHintTextColor(0x99e3c36a);
        edit.setTextSize(30);
        edit.setBackgroundColor(0xf0241342);
        edit.setPadding(40, 24, 40, 24);
        edit.setVisibility(View.GONE);
        edit.setOnEditorActionListener((v, action, ev) -> {
            if (action == EditorInfo.IME_ACTION_SEARCH || (ev != null && ev.getKeyCode() == KeyEvent.KEYCODE_ENTER)) {
                String q = edit.getText().toString().trim();
                closeKeyboard();
                if (q.length() >= 2) view.search(q);
                return true;
            }
            return false;
        });
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(1100, -2, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        lp.topMargin = 150;
        root.addView(edit, lp);
        setContentView(root);
        view.requestFocus();
        view.host = this;
    }

    void openKeyboard() {
        edit.setText("");
        edit.setVisibility(View.VISIBLE);
        edit.requestFocus();
        InputMethodManager im = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        edit.postDelayed(() -> im.showSoftInput(edit, InputMethodManager.SHOW_FORCED), 150);
    }

    void closeKeyboard() {
        InputMethodManager im = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        im.hideSoftInputFromWindow(edit.getWindowToken(), 0);
        edit.setVisibility(View.GONE);
        view.requestFocus();
    }

    @Override public void onBackPressed() {
        if (edit.getVisibility() == View.VISIBLE) { closeKeyboard(); return; }
        if (!view.back()) super.onBackPressed();
    }

    static final class Movie {
        int id, status, runtime;
        String title = "", year = "", poster, overview = "", tagline = "", genres = "";
        double rating;
        boolean detailed;
    }

    static final class MoviesView extends View {
        private static final String[] TABS = {"TRENDING", "POPULAR", "UPCOMING", "SEARCH"};
        private static final String[] PATHS = {"/v1/discover?kind=trending", "/v1/discover?kind=popular", "/v1/discover?kind=upcoming", null};
        private static final int COLS = 8;
        private static final float PW = 170, PH = 255, GAP = 20, PITCH = PH + 62, TOP = 306, BOTTOM = 944;

        MoviesActivity host;
        private final Ui ui;
        private final Paint pp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        @SuppressWarnings("unchecked")
        private final List<Movie>[] lists = new List[4];
        private final boolean[] loaded = new boolean[4], loading = new boolean[4];
        private String error, query = "";
        private int tab, sel;
        private boolean inTabs = true, detail, asking;
        private String note = "";
        private float scroll, glow = 1;
        private long last;

        MoviesView(Context c) {
            super(c);
            ui = new Ui(c);
            for (int i = 0; i < 4; i++) lists[i] = new ArrayList<>();
            setFocusable(true);
            setFocusableInTouchMode(true);
            if (MoviesApi.configured(c)) loadTab(0);
        }

        private void again() { postInvalidateOnAnimation(); }

        // ---- data ----

        private void loadTab(int t) {
            if (PATHS[t] == null || loaded[t] || loading[t] || !MoviesApi.configured(getContext())) return;
            loading[t] = true;
            error = null;
            MoviesApi.get(getContext(), PATHS[t], (json, err) -> {
                loading[t] = false;
                if (json == null) { error = err; again(); return; }
                lists[t] = parse(json.optJSONArray("results"));
                loaded[t] = true;
                if (t == tab) sel = 0;
                again();
            });
            again();
        }

        void search(String q) {
            query = q;
            tab = 3;
            loading[3] = true;
            loaded[3] = false;
            lists[3] = new ArrayList<>();
            error = null;
            sel = 0;
            inTabs = false;
            MoviesApi.get(getContext(), "/v1/search?q=" + java.net.URLEncoder.encode(q), (json, err) -> {
                loading[3] = false;
                if (json == null) { error = err; again(); return; }
                lists[3] = parse(json.optJSONArray("results"));
                loaded[3] = true;
                again();
            });
            again();
        }

        private List<Movie> parse(JSONArray a) {
            List<Movie> out = new ArrayList<>();
            if (a != null) for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.optJSONObject(i);
                if (o == null) continue;
                Movie m = new Movie();
                m.id = o.optInt("id");
                m.title = o.optString("title");
                m.year = o.optString("year");
                m.poster = o.isNull("poster") ? null : o.optString("poster", null);
                m.overview = o.optString("overview");
                m.rating = o.optDouble("rating", 0);
                m.status = o.optInt("status");
                if (m.id > 0 && !m.title.isEmpty()) out.add(m);
            }
            return out;
        }

        private Movie current() {
            List<Movie> l = lists[tab];
            return sel >= 0 && sel < l.size() ? l.get(sel) : null;
        }

        private void openDetail() {
            final Movie m = current();
            if (m == null) return;
            detail = true;
            note = "";
            if (!m.detailed) MoviesApi.get(getContext(), "/v1/movie/" + m.id, (json, err) -> {
                if (json != null) {
                    m.tagline = json.optString("tagline");
                    m.runtime = json.optInt("runtime");
                    if (!json.optString("overview").isEmpty()) m.overview = json.optString("overview");
                    JSONArray g = json.optJSONArray("genres");
                    StringBuilder s = new StringBuilder();
                    if (g != null) for (int i = 0; i < g.length(); i++) s.append(i > 0 ? "   " : "").append(g.optString(i).toUpperCase());
                    m.genres = s.toString();
                    m.status = json.optInt("status", m.status);
                    m.detailed = true;
                }
                again();
            });
            again();
        }

        private void ask() {
            final Movie m = current();
            if (m == null || asking) return;
            if (m.status == 5) { note = "IT IS ALREADY IN YOUR LIBRARY"; again(); return; }
            asking = true;
            note = "ASKING ALEXANDRIA...";
            MoviesApi.post(getContext(), "/v1/request", "{\"tmdbId\":" + m.id + "}", (json, err) -> {
                asking = false;
                if (json == null) note = err == null ? "SOMETHING WENT WRONG" : err.toUpperCase();
                else {
                    String r = json.optString("result");
                    if (r.equals("requested")) { note = "REQUESTED. WATCH THE TOP OF THE HOME SCREEN"; m.status = 2; }
                    else if (r.equals("available")) { note = "IT IS ALREADY IN YOUR LIBRARY"; m.status = 5; }
                    else note = "IT IS ALREADY ON ITS WAY";
                }
                again();
            });
            again();
        }

        boolean back() {
            if (detail) { detail = false; again(); return true; }
            return false;
        }

        // ---- keys ----

        @Override public boolean onKeyDown(int k, KeyEvent e) {
            if (!MoviesApi.configured(getContext())) return super.onKeyDown(k, e);
            boolean ok = k == KeyEvent.KEYCODE_DPAD_CENTER || k == KeyEvent.KEYCODE_ENTER || k == KeyEvent.KEYCODE_NUMPAD_ENTER;
            if (detail) {
                if (ok) { ask(); return true; }
                return super.onKeyDown(k, e);
            }
            int n = lists[tab].size();
            switch (k) {
                case KeyEvent.KEYCODE_DPAD_LEFT:
                    if (inTabs) { tab = (tab + 3) % 4; sel = 0; loadTab(tab); }
                    else if (sel % COLS > 0) sel--;
                    break;
                case KeyEvent.KEYCODE_DPAD_RIGHT:
                    if (inTabs) { tab = (tab + 1) % 4; sel = 0; loadTab(tab); }
                    else if (sel % COLS < COLS - 1 && sel + 1 < n) sel++;
                    break;
                case KeyEvent.KEYCODE_DPAD_UP:
                    if (!inTabs) { if (sel >= COLS) sel -= COLS; else inTabs = true; }
                    break;
                case KeyEvent.KEYCODE_DPAD_DOWN:
                    if (inTabs) { if (n > 0) inTabs = false; }
                    else if (sel + COLS < n) sel += COLS;
                    else if (sel / COLS < (n - 1) / COLS) sel = n - 1;
                    break;
                default:
                    if (ok) {
                        if (inTabs) { if (tab == 3 && host != null) host.openKeyboard(); else if (n > 0) inTabs = false; }
                        else openDetail();
                        break;
                    }
                    return super.onKeyDown(k, e);
            }
            again();
            return true;
        }

        // ---- drawing ----

        @Override protected void onDraw(Canvas c) {
            long now = SystemClock.uptimeMillis();
            float dt = last == 0 ? 16 : Math.min(60, now - last);
            last = now;
            c.save();
            Ui.fit(c, getWidth(), getHeight());
            Games.stage(c, ui, "MOVIES", detail ? null : TABS[tab]);
            boolean moving = false;
            if (!MoviesApi.configured(getContext())) setup(c);
            else if (detail) detail(c, now);
            else moving = grid(c, now, dt);
            c.restore();
            if (moving || loading[tab] || asking || (detail && current() != null && !current().detailed)) postInvalidateOnAnimation();
            else last = 0;
        }

        private void setup(Canvas c) {
            ui.text(c, "NOT CONNECTED TO ALEXANDRIA YET", Ui.W / 2f, 470, 78, Brand.PAPER, Brand.BLOCK, Paint.Align.CENTER);
            ui.wrap(c, "Run this once from a computer on your network, with the TV's address and the token:", Ui.W / 2f, 580, 1300, 34, 48, Brand.GOLD, ui.body, Paint.Align.CENTER);
            ui.wrap(c, "adb shell am start -n com.fireframe.home/.MoviesActivity --es token YOUR_TOKEN", Ui.W / 2f, 700, 1500, 30, 42, Brand.PAPER, ui.body, Paint.Align.CENTER);
        }

        private boolean grid(Canvas c, long now, float dt) {
            // the tabs
            float tw = 330, tx = (Ui.W - TABS.length * tw) / 2f;
            for (int i = 0; i < TABS.length; i++) {
                boolean on = i == tab;
                Chrome.ticket(c, ui, TABS[i], tx + i * tw + tw / 2, 238, tw - 24, 56, on ? 1f : 0f);
            }
            List<Movie> l = lists[tab];
            boolean moving = false;
            float want = Math.max(0, (sel / COLS) - 0);
            float rowsShown = (BOTTOM - TOP) / PITCH;
            float target = Math.max(0, Math.min(sel / COLS - (rowsShown - 1.05f), Math.max(0, (l.size() - 1) / COLS)));
            if (sel / COLS < scroll) target = sel / COLS;
            target = Math.max(0, target);
            float k = 1 - (float) Math.exp(-dt / 90f);
            if (Math.abs(target - scroll) > .004f) { scroll += (target - scroll) * k; moving = true; } else scroll = target;
            if (l.isEmpty()) {
                String msg = error != null ? error.toUpperCase() : loading[tab] ? "LOADING..." : tab == 3 ? (query.isEmpty() ? "PRESS OK TO TYPE OR SAY A MOVIE" : "NOTHING FOUND FOR " + query.toUpperCase()) : "NOTHING HERE";
                ui.text(c, msg, Ui.W / 2f, 620, 64, Brand.GOLD, Brand.BLOCK, Paint.Align.CENTER);
                if (tab == 3 && !query.isEmpty() && l.isEmpty() && !loading[3]) ui.caps(c, "OK TO SEARCH AGAIN", Ui.W / 2f, 690, 26, Brand.PAPER, 6, Paint.Align.CENTER);
            }
            if (tab == 3 && !query.isEmpty() && !l.isEmpty()) ui.caps(c, "RESULTS FOR  " + query.toUpperCase(), Ui.W - Ui.SAFE_X - 40, 292, 22, Brand.GOLD, 5, Paint.Align.RIGHT);
            float x0 = (Ui.W - (COLS * PW + (COLS - 1) * GAP)) / 2f;
            c.save();
            c.clipRect(0, TOP - 14, Ui.W, BOTTOM + 8);
            int r0 = (int) Math.floor(scroll), r1 = Math.min((l.size() - 1) / COLS, r0 + 3);
            for (int r = r0; r <= r1; r++) for (int col = 0; col < COLS; col++) {
                int i = r * COLS + col;
                if (i >= l.size()) break;
                float x = x0 + col * (PW + GAP), y = TOP + (r - scroll) * PITCH;
                boolean on = i == sel && !inTabs;
                poster(c, l.get(i), x, y, on);
            }
            c.restore();
            Chrome.hints(c, ui, inTabs ? "LEFT RIGHT  TAB      DOWN  MOVIES      OK  " + (tab == 3 ? "SEARCH" : "OPEN") : "ARROWS  MOVE      OK  OPEN      UP  TABS", Ui.H - Ui.SAFE_Y - 26);
            return moving;
        }

        private void poster(Canvas c, Movie m, float x, float y, boolean on) {
            c.save();
            if (on) { c.translate(x + PW / 2, y + PH / 2); c.scale(1.07f, 1.07f); c.translate(-(x + PW / 2), -(y + PH / 2)); }
            // paper under the poster, a hard offset shadow like the rest of the theme
            ui.rect(c, x + 8, y + 8, x + PW + 8, y + PH + 8, on ? Chrome.GOLD : 0x66000000);
            Bitmap bm = MoviesApi.poster(m.poster, this::again);
            if (bm == null) {
                ui.rect(c, x, y, x + PW, y + PH, Chrome.PURPLE2);
                ui.wrap(c, m.title.toUpperCase(), x + PW / 2, y + PH / 2 - 20, PW - 30, 24, 30, Chrome.GOLD2, Brand.BLOCK, Paint.Align.CENTER);
            } else {
                pp.setAlpha(on ? 255 : 215);
                c.drawBitmap(bm, null, new RectF(x, y, x + PW, y + PH), pp);
            }
            ui.frame(c, x, y, x + PW, y + PH, on ? Chrome.GOLD2 : Chrome.INK, on ? 6 : 2);
            if (m.status > 1) {
                String t = m.status == 5 ? "IN LIBRARY" : m.status == 2 ? "REQUESTED" : "ON ITS WAY";
                int col = m.status == 5 ? 0xff2f9e5f : m.status == 2 ? Chrome.PURPLE : Chrome.GOLD;
                float bw = ui.capsWidth(t, 15, 3) + 22;
                ui.rect(c, x, y + 12, x + bw, y + 40, col);
                ui.caps(c, t, x + bw / 2, y + 32, 15, m.status == 3 || m.status == 4 ? Chrome.INK : 0xffffffff, 3, Paint.Align.CENTER);
            }
            c.restore();
            String name = fit(m.title, PW + 14, 20, ui.bold);
            ui.text(c, name, x + PW / 2, y + PH + 28, 20, on ? Brand.PAPER : 0xffcfc6e6, ui.bold, Paint.Align.CENTER);
            String sub = m.year + (m.rating > 0 ? "   " + String.format(java.util.Locale.US, "%.1f", m.rating) : "");
            ui.caps(c, sub, x + PW / 2, y + PH + 52, 16, Chrome.GOLD2, 4, Paint.Align.CENTER);
        }

        private String fit(String s, float w, float size, Typeface tf) {
            if (ui.width(s, size, tf) <= w) return s;
            while (s.length() > 3 && ui.width(s + "...", size, tf) > w) s = s.substring(0, s.length() - 1);
            return s.trim() + "...";
        }

        private void detail(Canvas c, long now) {
            Movie m = current();
            if (m == null) { detail = false; return; }
            float px = 190, py = 250, pw = 400, ph = 600;
            ui.rect(c, px + 12, py + 12, px + pw + 12, py + ph + 12, Chrome.GOLD);
            Bitmap bm = MoviesApi.poster(m.poster, this::again);
            if (bm == null) ui.rect(c, px, py, px + pw, py + ph, Chrome.PURPLE2);
            else c.drawBitmap(bm, null, new RectF(px, py, px + pw, py + ph), pp);
            ui.frame(c, px, py, px + pw, py + ph, Chrome.GOLD2, 5);
            float x = 680, w = 1060;
            // the title first, at a size that keeps even a long name to two lines
            int lines = ui.wrap(c, m.title.toUpperCase(), x, 322, w, 64, 70, Brand.PAPER, Chrome.SLAB, Paint.Align.LEFT);
            float y = 322 + Math.max(0, lines - 1) * 70 + 50;
            String meta = m.year + (m.runtime > 0 ? "   " + MovieMath.runtime(m.runtime) : "") + (m.rating > 0 ? "   " + String.format(java.util.Locale.US, "%.1f OF 10", m.rating) : "");
            ui.caps(c, meta, x, y, 28, Chrome.GOLD2, 6, Paint.Align.LEFT);
            float oy = y + 20;
            if (!m.genres.isEmpty()) { ui.caps(c, m.genres, x, y + 44, 22, Brand.PAPER, 5, Paint.Align.LEFT); oy = y + 92; }
            if (!m.tagline.isEmpty()) { ui.text(c, fit(m.tagline, w, 30, ui.body), x, oy, 30, Chrome.GOLD2, ui.body, Paint.Align.LEFT); oy += 52; }
            // the synopsis gets whatever room is left above the rules line, and is cut to fit it
            float rulesY = 770, bodyLine = 40;
            int room = Math.max(1, (int) ((rulesY - 36 - oy) / bodyLine) + 1);
            int cap = room * 54 - 3;
            String ov = m.overview.length() > cap ? m.overview.substring(0, Math.max(0, cap - 3)).trim() + "..." : m.overview;
            ui.wrap(c, ov, x, oy, w, 28, bodyLine, 0xffe9e2f5, ui.body, Paint.Align.LEFT);
            // the rules, so nobody wonders what they are asking for
            ui.caps(c, "1080P   ENGLISH AUDIO   SPANISH TOO WHEN THERE IS A DUAL RELEASE   UNDER 8 GB", x, rulesY, 19, Chrome.GOLD2, 4, Paint.Align.LEFT);
            boolean have = m.status == 5;
            String label = have ? "IN YOUR LIBRARY" : m.status == 2 || m.status == 3 || m.status == 4 ? "ALREADY ASKED FOR" : "REQUEST THIS MOVIE";
            Chrome.ticket(c, ui, label, x + 270, 856, 540, 76, !have && !asking ? 1f : .35f);
            // what happened after the button, under it where it always fits
            if (!note.isEmpty()) ui.caps(c, note, x, 948, 22, note.startsWith("REQUESTED") ? 0xff7fe0a8 : Brand.PAPER, 4, Paint.Align.LEFT);
            Chrome.hints(c, ui, "OK  REQUEST      BACK  MOVIES", Ui.H - Ui.SAFE_Y - 26);
        }
    }
}
