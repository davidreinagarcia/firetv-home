package com.fireframe.home;

import android.content.Context;
import android.graphics.*;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

// The look of gtlambdachi.org carried onto the TV: printed paper, ink rules, purple and gold, the
// rush ticket button with its side notches, the shield, diamond dividers and hard offset shadows.
// Everything draws on the same 1920 by 1080 canvas as Ui. Fonts are the site's own (Graduate for
// headlines, Barlow Condensed for labels, all OFL, see app/assets/fonts).
final class Chrome {
    // The site's tokens (varsity.css). Tech gold is the Georgia Tech metallic gold of its logo.
    static final int PAPER = 0xfff5f1e6, PAPER2 = 0xffebe4d1, PAPER3 = 0xffe2d9c0,
        INK = 0xff14201b, INK2 = 0xff1d2c26, MUTED = 0xff5d625b,
        PURPLE = 0xff3c206e, PURPLE2 = 0xff2d1853, PURPLE3 = 0xff241342,
        GOLD = 0xffc9a23a, GOLD2 = 0xffe3c36a, TECH_GOLD = 0xffb3a369, CREAM = 0xfffff8e5;

    static Typeface GREEK = Typeface.SERIF, SLAB = Typeface.SERIF, COND = Typeface.DEFAULT_BOLD, COND_M = Typeface.DEFAULT_BOLD, TEXT = Typeface.DEFAULT;
    private static Context app;
    private static final Map<String, Bitmap> cache = new HashMap<>();
    private static BitmapShader pattern;
    private static final Paint bp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private static final Paint sp = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Path path = new Path();

    private Chrome() {}

    static void init(Context c) {
        if (app != null) return;
        app = c.getApplicationContext();
        SLAB = font("fonts/Graduate-Regular.ttf", Typeface.SERIF);
        GREEK = font("fonts/Cardo-Bold.ttf", Typeface.SERIF); // heavy Roman capitals, like the letters on the chapter polos
        COND = font("fonts/BarlowCondensed-SemiBold.ttf", Typeface.DEFAULT_BOLD);
        COND_M = font("fonts/BarlowCondensed-Medium.ttf", Typeface.DEFAULT_BOLD);
        TEXT = font("fonts/Figtree.ttf", Typeface.DEFAULT);
        Brand.BLOCK = COND;
    }

    private static Typeface font(String asset, Typeface fallback) {
        try { return Typeface.createFromAsset(app.getAssets(), asset); }
        catch (Exception e) { return fallback; }
    }

    // ---------------------------------------------------------------- pictures
    static Bitmap bmp(String asset) {
        Bitmap b = cache.get(asset);
        if (b != null || cache.containsKey(asset)) return b;
        try (InputStream in = app.getAssets().open(asset)) { b = BitmapFactory.decodeStream(in); }
        catch (Exception e) { b = null; }
        cache.put(asset, b);
        return b;
    }

    // Fits the picture inside the box, keeping its shape.
    static void image(Canvas c, String asset, float l, float t, float r, float b, int alpha) {
        Bitmap m = bmp(asset);
        if (m == null) return;
        float s = Math.min((r - l) / m.getWidth(), (b - t) / m.getHeight());
        float w = m.getWidth() * s, h = m.getHeight() * s;
        float x = l + ((r - l) - w) / 2, y = t + ((b - t) - h) / 2;
        bp.setAlpha(alpha);
        c.drawBitmap(m, null, new RectF(x, y, x + w, y + h), bp);
        bp.setAlpha(255);
    }

    // Fills the box with the picture, cropping the overflow like a photo in a frame.
    static void cover(Canvas c, String asset, float l, float t, float r, float b, int alpha) {
        Bitmap m = bmp(asset);
        if (m == null) return;
        float s = Math.max((r - l) / m.getWidth(), (b - t) / m.getHeight());
        float w = m.getWidth() * s, h = m.getHeight() * s;
        float x = l + ((r - l) - w) / 2, y = t + ((b - t) - h) / 2;
        c.save();
        c.clipRect(l, t, r, b);
        bp.setAlpha(alpha);
        c.drawBitmap(m, null, new RectF(x, y, x + w, y + h), bp);
        bp.setAlpha(255);
        c.restore();
    }

    // ---------------------------------------------------------------- the page
    // Deep purple ground with the faint crest pattern, the printed margin rules and the striped tabs.
    static void background(Canvas c, Ui ui) {
        ui.rect(c, 0, 0, Ui.W, Ui.H, PURPLE2);
        Bitmap pat = bmp("brand/site/pattern.png");
        if (pat != null) {
            if (pattern == null) pattern = new BitmapShader(pat, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT);
            sp.setShader(pattern);
            sp.setAlpha(26);
            c.save();
            c.scale(1.2f, 1.2f);
            c.drawRect(0, 0, Ui.W / 1.2f, Ui.H / 1.2f, sp);
            c.restore();
            sp.setShader(null);
            sp.setAlpha(255);
        }
        margins(c, ui);
    }

    // Two ink rules down each edge, with the purple and gold tab sitting on them.
    static void margins(Canvas c, Ui ui) {
        int rule = 0x99000000;
        ui.rect(c, 20, 0, 21.5f, Ui.H, rule);
        ui.rect(c, 26, 0, 27.5f, Ui.H, rule);
        ui.rect(c, Ui.W - 21.5f, 0, Ui.W - 20, Ui.H, rule);
        ui.rect(c, Ui.W - 27.5f, 0, Ui.W - 26, Ui.H, rule);
        tab(c, ui, 0, 580);
        tab(c, ui, Ui.W - 24, 580);
    }

    private static void tab(Canvas c, Ui ui, float x, float y) {
        ui.rect(c, x, y, x + 24, y + 76, PURPLE);
        ui.rect(c, x, y + 76 * 0.28f, x + 24, y + 76 * 0.62f, GOLD);
    }

    // Header: the GT logo, the title in Graduate, a label on the right and the double gold rule.
    static void header(Canvas c, Ui ui, String title, String right) {
        float x = Ui.SAFE_X + 24;
        image(c, "brand/site/gt.png", x, Ui.SAFE_Y + 10, x + 112, Ui.SAFE_Y + 80, 255);
        float tx = x + 140;
        ui.text(c, title.toUpperCase(Locale.US), tx, Ui.SAFE_Y + 78, titleSize(ui, title, 1380 - 140), CREAM, SLAB, Paint.Align.LEFT);
        if (right != null) ui.caps(c, right, Ui.W - Ui.SAFE_X - 24, Ui.SAFE_Y + 76, 30, GOLD2, 5, Paint.Align.RIGHT);
        float y = Ui.SAFE_Y + 112;
        ui.rect(c, x, y, Ui.W - Ui.SAFE_X - 24, y + 3, GOLD);
        ui.rect(c, x, y + 8, Ui.W - Ui.SAFE_X - 24, y + 10, GOLD);
        diamond(c, ui, Ui.W / 2f, y + 5, 9, GOLD2);
        ui.rect(c, Ui.W / 2f - 80, y - 4, Ui.W / 2f - 18, y + 14, PURPLE2);
        ui.rect(c, Ui.W / 2f + 18, y - 4, Ui.W / 2f + 80, y + 14, PURPLE2);
    }

    private static float titleSize(Ui ui, String t, float maxW) {
        float s = 64;
        while (s > 34 && ui.width(t.toUpperCase(Locale.US), s, SLAB) > maxW) s -= 2;
        return s;
    }

    static void diamond(Canvas c, Ui ui, float cx, float cy, float r, int color) {
        path.reset();
        path.moveTo(cx, cy - r); path.lineTo(cx + r, cy); path.lineTo(cx, cy + r); path.lineTo(cx - r, cy); path.close();
        ui.p.setStyle(Paint.Style.FILL);
        ui.p.setColor(color);
        c.drawPath(path, ui.p);
    }

    // A thin gold rule with a diamond in the middle, for dividing a panel.
    static void rule(Canvas c, Ui ui, float x0, float x1, float y, int color) {
        float m = (x0 + x1) / 2;
        ui.rect(c, x0, y - 1, m - 22, y + 1, color);
        ui.rect(c, m + 22, y - 1, x1, y + 1, color);
        diamond(c, ui, m, y, 8, color);
    }

    // ---------------------------------------------------------------- panels and buttons
    // A paper card with the site's hard shadow and a gold keyline.
    static void card(Canvas c, Ui ui, float l, float t, float r, float b) { card(c, ui, l, t, r, b, PAPER, 10); }

    static void card(Canvas c, Ui ui, float l, float t, float r, float b, int fill, float shadow) {
        ui.rect(c, l + shadow, t + shadow, r + shadow, b + shadow, 0xff0b0612);
        ui.rect(c, l, t, r, b, INK);
        ui.rect(c, l + 4, t + 4, r - 4, b - 4, fill);
        ui.frame(c, l + 12, t + 12, r - 12, b - 12, GOLD, 2.5f);
    }

    // Dark card on the purple, same hard shadow, for panels that hold light text.
    static void panel(Canvas c, Ui ui, float l, float t, float r, float b) {
        ui.rect(c, l + 8, t + 8, r + 8, b + 8, 0xff0b0612);
        ui.rect(c, l, t, r, b, PURPLE3);
        ui.frame(c, l, t, r, b, GOLD, 3);
        ui.frame(c, l + 9, t + 9, r - 9, b - 9, 0x66c9a23a, 1.5f);
    }

    // The rush ticket: purple body, gold keyline inside, a round notch in each side.
    // focus 0 rests, 1 is the selected one: it lifts and turns gold.
    static void ticket(Canvas c, Ui ui, String label, float cx, float cy, float w, float h, boolean focus) {
        ticket(c, ui, label, cx, cy, w, h, focus ? 1f : 0f);
    }

    // f is how selected it is, 0 to 1, so the lift and the colours can glide instead of jumping.
    static void ticket(Canvas c, Ui ui, String label, float cx, float cy, float w, float h, float f) {
        f = Math.max(0f, Math.min(1f, f));
        float lift = -6 * f;
        float l = cx - w / 2, t = cy - h / 2 + lift, r = cx + w / 2, b = cy + h / 2 + lift;
        int fill = Ui.mix(PURPLE, GOLD2, f), line = Ui.mix(GOLD, INK, f), txt = Ui.mix(GOLD2, INK, f);
        ticketShape(w, h, l, t);
        ui.p.setStyle(Paint.Style.FILL);
        c.save();
        c.translate(5 + 2 * f, 5 + 8 * f);
        ui.p.setColor(0xff0b0612);
        c.drawPath(path, ui.p);
        c.restore();
        ui.p.setColor(INK);
        c.save();
        c.translate(-1.5f, -1.5f);
        c.restore();
        ui.p.setColor(fill);
        c.drawPath(path, ui.p);
        ui.p.setStyle(Paint.Style.STROKE);
        ui.p.setStrokeWidth(2.5f);
        ui.p.setColor(line);
        c.save();
        c.clipPath(path);
        c.drawRoundRect(new RectF(l + 9, t + 9, r - 9, b - 9), 4, 4, ui.p);
        c.restore();
        // perforation after the stub
        float px = l + h * 0.82f;
        ui.p.setStyle(Paint.Style.FILL);
        ui.p.setColor(line);
        for (float y = t + 16; y < b - 14; y += 11) c.drawCircle(px, y, 1.7f, ui.p);
        float size = h * 0.36f;
        while (size > 18 && ui.width(label.toUpperCase(Locale.US), size, SLAB) > w - h * 1.1f - 20) size -= 2;
        ui.text(c, label.toUpperCase(Locale.US), px + (r - px) / 2, cy + lift + size * 0.34f, size, txt, SLAB, Paint.Align.CENTER);
    }

    // The ticket outline costs a Path.op, far too slow to redo on every frame on the TV's CPU,
    // so each size is built once at the origin and then only copied and moved.
    private static final HashMap<Long, Path> TICKET_SHAPES = new HashMap<>();

    private static void ticketShape(float w, float h, float l, float t) {
        long key = ((long) Math.round(w * 4) << 32) | (Math.round(h * 4) & 0xffffffffL);
        Path shape = TICKET_SHAPES.get(key);
        if (shape == null) {
            float n = Math.min(14, h * 0.17f);
            shape = new Path();
            shape.addRoundRect(new RectF(0, 0, w, h), 6, 6, Path.Direction.CW);
            Path hole = new Path();
            hole.addCircle(0, h / 2, n, Path.Direction.CW);
            hole.addCircle(w, h / 2, n, Path.Direction.CW);
            shape.op(hole, Path.Op.DIFFERENCE);
            TICKET_SHAPES.put(key, shape);
        }
        path.set(shape);
        path.offset(l, t);
    }

    // ---------------------------------------------------------------- the remote, as keycaps
    // Draws one key and returns how wide it was.
    static float keycap(Canvas c, Ui ui, String key, float x, float cy, boolean draw) {
        float h = 40, pad = 14;
        boolean arrow = key.equals("UP") || key.equals("DOWN") || key.equals("LEFT") || key.equals("RIGHT");
        boolean round = key.equals("OK");
        float w = arrow ? h : round ? h + 12 : ui.width(key, 24, COND) + pad * 2;
        if (!draw) return w;
        float t = cy - h / 2;
        ui.rect(c, x + 3, t + 4, x + w + 3, t + h + 4, 0xff0b0612);
        ui.p.setStyle(Paint.Style.FILL);
        ui.p.setColor(round ? GOLD2 : INK);
        c.drawRoundRect(new RectF(x, t, x + w, t + h), round ? h / 2 : 8, round ? h / 2 : 8, ui.p);
        ui.p.setStyle(Paint.Style.STROKE);
        ui.p.setStrokeWidth(2.2f);
        ui.p.setColor(GOLD);
        c.drawRoundRect(new RectF(x + 1, t + 1, x + w - 1, t + h - 1), round ? h / 2 : 8, round ? h / 2 : 8, ui.p);
        ui.p.setStyle(Paint.Style.FILL);
        float mx = x + w / 2;
        if (arrow) {
            ui.p.setColor(GOLD2);
            path.reset();
            float s = 9;
            switch (key) {
                case "UP": path.moveTo(mx, cy - s); path.lineTo(mx + s, cy + s * 0.7f); path.lineTo(mx - s, cy + s * 0.7f); break;
                case "DOWN": path.moveTo(mx, cy + s); path.lineTo(mx + s, cy - s * 0.7f); path.lineTo(mx - s, cy - s * 0.7f); break;
                case "LEFT": path.moveTo(mx - s, cy); path.lineTo(mx + s * 0.7f, cy + s); path.lineTo(mx + s * 0.7f, cy - s); break;
                default: path.moveTo(mx + s, cy); path.lineTo(mx - s * 0.7f, cy + s); path.lineTo(mx - s * 0.7f, cy - s);
            }
            path.close();
            c.drawPath(path, ui.p);
        } else {
            ui.text(c, key, mx, cy + 8, 24, round ? INK : GOLD2, COND, Paint.Align.CENTER);
        }
        return w;
    }

    static boolean isKey(String s) {
        switch (s) {
            case "OK": case "UP": case "DOWN": case "LEFT": case "RIGHT": case "BACK": case "MENU": case "REW": case "FF": case "PLAY": return true;
            default: return false;
        }
    }

    // The bottom line of every screen. The text is groups split by six spaces, each group being
    // the key names, two spaces, then what they do, e.g. "UP DOWN  GAME      OK  START".
    static void hints(Canvas c, Ui ui, String s, float cy) {
        if (s == null || s.length() == 0) return;
        float total = hintsRow(c, ui, s, 0, cy, false);
        hintsRow(c, ui, s, Ui.W / 2f - total / 2, cy, true);
    }

    private static float hintsRow(Canvas c, Ui ui, String s, float x0, float cy, boolean draw) {
        float x = x0;
        String[] groups = s.trim().split("\\s{4,}");
        for (int g = 0; g < groups.length; g++) {
            String grp = groups[g];
            String keys = grp, label = "";
            int sep = grp.indexOf("  ");
            if (sep > 0) { keys = grp.substring(0, sep); label = grp.substring(sep).trim(); }
            for (String k : keys.trim().split(" +")) {
                if (isKey(k)) x += keycap(c, ui, k, x, cy, draw) + 8;
                else { if (draw) ui.caps(c, k, x, cy + 8, 22, GOLD2, 3, Paint.Align.LEFT); x += ui.capsWidth(k, 22, 3) + 8; }
            }
            if (label.length() > 0) {
                x += 6;
                if (draw) ui.caps(c, label, x, cy + 9, 24, CREAM, 4, Paint.Align.LEFT);
                x += ui.capsWidth(label, 24, 4);
            }
            if (g < groups.length - 1) {
                x += 30;
                if (draw) diamond(c, ui, x, cy, 5, GOLD);
                x += 30;
            }
        }
        return x - x0;
    }

    // The brand shield from the site header: ink outline, paper centre, pointed bottom.
    static void shield(Canvas c, Ui ui, float cx, float top, float w, float h, String logo) {
        Path o = new Path(), in = new Path();
        float l = cx - w / 2, r = cx + w / 2, k = h * 0.8f;
        o.moveTo(l, top); o.lineTo(r, top); o.lineTo(r, top + k); o.lineTo(cx, top + h); o.lineTo(l, top + k); o.close();
        float d = 4;
        in.moveTo(l + d, top + d); in.lineTo(r - d, top + d); in.lineTo(r - d, top + k - d * 0.4f); in.lineTo(cx, top + h - d * 1.6f); in.lineTo(l + d, top + k - d * 0.4f); in.close();
        ui.p.setStyle(Paint.Style.FILL);
        c.save();
        c.translate(0, 8);
        ui.p.setColor(0x66000000);
        c.drawPath(o, ui.p);
        c.restore();
        ui.p.setColor(INK);
        c.drawPath(o, ui.p);
        ui.p.setColor(PAPER2);
        c.drawPath(in, ui.p);
        if (logo != null) image(c, logo, l + w * 0.12f, top + h * 0.1f, r - w * 0.12f, top + k - h * 0.05f, 255);
    }

    // Unlabelled ticket for Android views whose children supply the artwork.
    static void tileFace(Canvas c, Ui ui, float w, float h, boolean focused, boolean goldFace) {
        tileFace(c, ui, w, h, focused ? 1f : 0f, goldFace);
    }

    // f is how focused the tile is, 0 to 1, so it can fade in with the icon lifting.
    static void tileFace(Canvas c, Ui ui, float w, float h, float f, boolean goldFace) {
        float l = 6, t = 4, r = w - 8, b = h - 8;
        float side = Math.min(11, h * .09f);
        ticketShape(r - l, b - t, l, t);
        Paint p = ui.p;
        p.setStyle(Paint.Style.FILL);
        c.save();
        c.translate(3 + 4 * f, 3 + 5 * f);
        p.setColor(0xff0b0612);
        c.drawPath(path, p);
        c.restore();
        p.setColor(Ui.mix(PURPLE, GOLD2, f));
        c.drawPath(path, p);
        c.save();
        c.clipPath(path);
        if (f > .01f && !goldFace) ui.rect(c, l + side, t + side, r - side, b - side, Ui.mix(PURPLE, PURPLE3, f));
        int ink = Ui.mix(GOLD, INK, f);
        ui.frame(c, l + 6, t + 6, r - 6, b - 6, ink, 2 + f);
        if (f > .5f && h > 140) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(goldFace ? INK : GOLD2);
            for (float y = t + 18; y < b - 14; y += 10) c.drawCircle(l + 19, y, 1.6f, p);
        }
        c.restore();
    }
}
