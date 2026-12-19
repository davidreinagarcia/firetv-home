package com.fireframe.home;

import android.graphics.*;
import android.os.SystemClock;
import android.view.View;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;

// The download card at the top of the home screen. When Radarr is fetching a movie it shows the poster, painted
// from grey to colour as the download goes, the title, a gold bar and the time left. It asks the movie bridge
// every few seconds and draws nothing at all while there is nothing to show. Over the banner, under the menus.
final class DownloadBar extends View {
    private static final float L = 480, T = 26, R = 990, B = 174;   // where it sits in the 1920 by 1080 canvas
    private static final long CYCLE = 7000;

    private static final class Item {
        String kind, state, title, poster, eta, quality, fitted;
        int tmdb, year;
        float progress, shown;
        long size, left;
        boolean dual;
        float fitW;
    }

    private final HomeScreen home;
    private final Ui ui;
    private final Paint gray = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG), color = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF box = new RectF(), area = new RectF();
    private List<Item> items = new ArrayList<>();
    private float appear;           // 0 hidden, 1 fully there, eased
    private long last, cycleFrom;
    private boolean asking, ticking;

    DownloadBar(HomeScreen home) {
        super(home.ctx);
        this.home = home;
        ui = new Ui(home.ctx);
        ColorMatrix cm = new ColorMatrix();
        cm.setSaturation(0);
        ColorMatrix dim = new ColorMatrix(new float[] {.5f, 0, 0, 0, 0, 0, .5f, 0, 0, 0, 0, 0, .5f, 0, 0, 0, 0, 0, 1, 0});
        cm.postConcat(dim);
        gray.setColorFilter(new ColorMatrixColorFilter(cm));
    }

    // ---- asking the server ----

    private final Runnable poll = new Runnable() {
        @Override public void run() {
            if (!home.serverOn("srv_movies") || !MoviesApi.configured(home.ctx)) { postDelayed(this, 30000); return; }
            if (!canShow() || asking) { postDelayed(this, 4000); return; }
            asking = true;
            MoviesApi.get(home.ctx, "/v1/activity", (json, err) -> {
                asking = false;
                if (json != null) take(json.optJSONArray("items"));
                postDelayed(poll, nextPollMs());
            });
        }
    };

    // Quick while something is downloading, so the bar follows it; lazy when there is nothing to watch.
    private long nextPollMs() {
        if (items.isEmpty()) return 10000;
        for (Item it : items) if (it.state.equals("downloading")) return 3000;
        return 5000;
    }

    private boolean canShow() {
        return home.ctx instanceof android.app.Activity && home.hasWindowFocus() && home.layers.isEmpty()
            && home.move.moving == null && home.campus() && getWindowVisibility() == VISIBLE;
    }

    void pollSoon() {
        removeCallbacks(poll);
        postDelayed(poll, 700);
    }

    private void take(JSONArray a) {
        List<Item> now = new ArrayList<>();
        long t = SystemClock.uptimeMillis();
        if (a != null) for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (o == null) continue;
            Item it = new Item();
            it.kind = o.optString("kind");
            it.state = o.optString("state");
            it.tmdb = o.optInt("tmdb");
            it.title = o.optString("title");
            it.year = o.optInt("year");
            it.poster = o.isNull("poster") ? null : o.optString("poster", null);
            it.progress = (float) o.optDouble("progress", 0);
            it.size = o.optLong("size");
            it.left = o.optLong("left");
            it.eta = o.isNull("eta") ? null : o.optString("eta", null);
            it.quality = o.optString("quality");
            it.dual = o.optBoolean("dual");
            for (Item old : items) if (old.tmdb == it.tmdb) { it.shown = old.shown; it.fitted = old.fitted; it.fitW = old.fitW; }
            now.add(it);
        }
        // "Ready" stays until something new comes in (a request being searched, a download) and goes then. The bridge
        // already drops it after ten hours.
        boolean busy = false;
        for (Item it : now) if (!it.kind.equals("done")) busy = true;
        if (busy) for (int i = now.size() - 1; i >= 0; i--) if (now.get(i).kind.equals("done")) now.remove(i);
        boolean wasEmpty = items.isEmpty();
        items = now;
        if (wasEmpty && !now.isEmpty()) cycleFrom = t;
        tick();
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        postDelayed(poll, 6000);
    }

    @Override protected void onDetachedFromWindow() {
        removeCallbacks(poll);
        super.onDetachedFromWindow();
    }

    @Override public void onWindowFocusChanged(boolean focus) {
        super.onWindowFocusChanged(focus);
        if (focus) pollSoon();
    }

    // ---- drawing ----

    private void tick() {
        if (ticking) return;
        ticking = true;
        postDelayed(() -> { ticking = false; invalidateArea(); }, 40);
    }

    private void invalidateArea() {
        float sc = Math.min(getWidth() / 1920f, getHeight() / 1080f);
        float ox = (getWidth() - 1920 * sc) / 2f, oy = (getHeight() - 1080 * sc) / 2f;
        postInvalidateOnAnimation((int) (ox + (L - 20) * sc), (int) (oy + (T - 30) * sc), (int) (ox + (R + 30) * sc), (int) (oy + (B + 30) * sc));
    }

    @Override protected void onDraw(Canvas c) {
        long now = SystemClock.uptimeMillis();
        float dt = last == 0 ? 16 : Math.min(80, now - last);
        last = now;
        boolean want = !items.isEmpty() && canShow();
        float k = 1 - (float) Math.exp(-dt / 140f);
        appear += ((want ? 1f : 0f) - appear) * k;
        if (Math.abs((want ? 1f : 0f) - appear) < .01f) appear = want ? 1f : 0f;
        if (appear <= 0f || items.isEmpty()) { last = 0; return; }
        int n = items.size();
        int idx = (int) (((now - cycleFrom) / CYCLE) % n);
        Item it = items.get(Math.min(idx, n - 1));
        float kp = 1 - (float) Math.exp(-dt / 450f);
        it.shown += (it.progress - it.shown) * kp;
        c.save();
        Ui.fit(c, getWidth(), getHeight());
        float a = appear * appear * (3 - 2 * appear);
        c.translate(0, -(1 - a) * 46);
        c.clipRect(L - 20, T - 40, R + 30, B + 30);
        draw(c, it, n, idx, now);
        c.restore();
        tick();
    }

    private void draw(Canvas c, Item it, int n, int idx, long now) {
        boolean done = it.state.equals("done"), search = it.state.equals("searching");
        Chrome.card(c, ui, L, T, R, B, Chrome.PAPER, 7);
        ui.frame(c, L + 5, T + 5, R - 5, B - 5, done ? Chrome.GOLD : Chrome.PURPLE, done ? 3 : 2);
        // the poster, grey first, then colour from the bottom as the download goes
        float pw = 76, ph = 114, px = L + 20, py = T + 17;
        box.set(px, py, px + pw, py + ph);
        Bitmap bm = MoviesApi.poster(it.poster, this::tick);
        float p = done ? 1f : search ? 0f : Math.max(0f, Math.min(1f, it.shown));
        if (bm == null) {
            ui.rect(c, px, py, px + pw, py + ph, Chrome.PURPLE2);
            ui.text(c, it.title.isEmpty() ? "" : it.title.substring(0, 1).toUpperCase(), px + pw / 2, py + 66, 46, Chrome.GOLD2, Chrome.SLAB, Paint.Align.CENTER);
        } else {
            c.drawBitmap(bm, null, box, gray);
            if (p > 0f) {
                c.save();
                c.clipRect(px, py + ph * (1 - p), px + pw, py + ph);
                c.drawBitmap(bm, null, box, color);
                c.restore();
                if (!done && p < 1f) ui.rect(c, px, py + ph * (1 - p) - 1, px + pw, py + ph * (1 - p) + 1, Chrome.GOLD2);
            }
        }
        ui.frame(c, px, py, px + pw, py + ph, done ? Chrome.GOLD : Chrome.INK, 2);
        float x0 = px + pw + 22, x1 = R - 24, w = x1 - x0;
        // eyebrow, with a small diamond that breathes
        float pulse = done ? 1f : .55f + .45f * (float) Math.sin(now / 380.0);
        ui.p.setStyle(Paint.Style.FILL);
        ui.p.setColor(Ui.mix(Chrome.PAPER, done ? 0xff2f9e5f : Chrome.GOLD, pulse));
        Path d = new Path();
        d.moveTo(x0 + 6, T + 24); d.lineTo(x0 + 12, T + 30); d.lineTo(x0 + 6, T + 36); d.lineTo(x0, T + 30); d.close();
        c.drawPath(d, ui.p);
        ui.caps(c, MovieMath.eyebrow(it.state, it.quality, it.dual), x0 + 22, T + 36, 17, done ? 0xff1f7a47 : Chrome.MUTED, 4, Paint.Align.LEFT);
        if (n > 1) {
            for (int i = 0; i < n; i++) {
                ui.p.setColor(i == idx ? Chrome.PURPLE : Chrome.PAPER3);
                c.drawCircle(x1 - (n - 1 - i) * 16 - 4, T + 29, 4.5f, ui.p);
            }
        }
        // the title, shortened to fit
        String head = it.title + (it.year > 0 ? "  " + it.year : "");
        if (it.fitted == null || it.fitW != w) { it.fitted = fit(head, w, 28); it.fitW = w; }
        ui.text(c, it.fitted, x0, T + 76, 28, Chrome.INK, Chrome.SLAB, Paint.Align.LEFT);
        // the bar
        float by = T + 88, bh = 10;
        ui.rect(c, x0, by, x1, by + bh, Chrome.PAPER3);
        if (search) {
            float seg = w * .28f, pos = (now % 1700) / 1700f * (w + seg) - seg;
            c.save();
            c.clipRect(x0, by, x1, by + bh);
            ui.rect(c, x0 + pos, by, x0 + pos + seg, by + bh, Chrome.GOLD);
            c.restore();
        } else {
            float fw = w * (done ? 1f : Math.max(0f, Math.min(1f, it.shown)));
            ui.rect(c, x0, by, x0 + fw, by + bh, done ? 0xff2f9e5f : Chrome.GOLD);
            ui.rect(c, x0, by, x0 + fw, by + 3, done ? 0xff5cc98a : Chrome.GOLD2);
        }
        ui.frame(c, x0, by, x1, by + bh, Chrome.INK, 1.5f);
        // under it: the big percentage on the left, the time and the size on the right
        float my = T + 126;
        if (done) {
            ui.text(c, "READY", x0, my, 30, 0xff1f7a47, Chrome.SLAB, Paint.Align.LEFT);
            ui.caps(c, "OPEN JELLYFIN TO WATCH", x1, my - 2, 16, Chrome.MUTED, 4, Paint.Align.RIGHT);
        } else if (search) {
            ui.caps(c, "THIS CAN TAKE A MINUTE", x0, my - 2, 16, Chrome.MUTED, 4, Paint.Align.LEFT);
        } else {
            ui.text(c, MovieMath.percent(it.shown) + "%", x0, my, 30, Chrome.PURPLE, Chrome.SLAB, Paint.Align.LEFT);
            String eta = MovieMath.eta(it.eta);
            String sz = it.size > 0 ? MovieMath.gb(it.size - it.left) + " OF " + MovieMath.gb(it.size) : "";
            String right = eta.isEmpty() ? sz : sz.isEmpty() ? eta : eta + "   " + sz;
            ui.caps(c, right, x1, my - 2, 16, Chrome.MUTED, 4, Paint.Align.RIGHT);
        }
    }

    private String fit(String s, float w, float size) {
        if (ui.width(s, size, Chrome.SLAB) <= w) return s;
        while (s.length() > 3 && ui.width(s + "...", size, Chrome.SLAB) > w) s = s.substring(0, s.length() - 1);
        return s.trim() + "...";
    }
}
