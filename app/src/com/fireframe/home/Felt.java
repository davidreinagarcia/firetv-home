package com.fireframe.home;

import android.graphics.*;
import android.os.SystemClock;

// The look of Fuck the DealerS: a green casino felt with stepped, pixel art corners, a pixel dollar sign and poker chips.
// It sits inside the purple and gold of the rest of the app, so it reads as one family with its own twist.
final class Felt {
    static final int FELT = 0xff0b4a33, FELT_DARK = 0xff072f21, FELT_LIGHT = 0xff12633f, CASH = 0xff54e06a, CASH_DARK = 0xff1f9a45,
        INK = 0xff170b21, SHADOW = 0xff0b0612;
    static final int[] CHIP = {0xfff2ead6, 0xffe4572e, 0xff7a3fb0};

    private static final String[] DOLLAR = {"...X...", ".XXXXX.", "XX.X.XX", "XX.X...", ".XXXXX.", "...X.XX", "XX.X.XX", ".XXXXX.", "...X..."};
    private static final Path path = new Path();

    // A dollar sign in chunky pixels, centred on cx, cy. px is the size of one pixel.
    static void dollar(Canvas c, Ui ui, float cx, float cy, float px, int color) {
        float x0 = cx - 3.5f * px, y0 = cy - 4.5f * px;
        ui.p.setStyle(Paint.Style.FILL);
        for (int pass = 0; pass < 2; pass++) {
            float o = pass == 0 ? px * .7f : 0;
            for (int r = 0; r < DOLLAR.length; r++)
                for (int k = 0; k < 7; k++) {
                    if (DOLLAR[r].charAt(k) != 'X') continue;
                    ui.p.setColor(pass == 0 ? FELT_DARK : (r < 2 && k < 4) || (k < 2 && r < 4) ? Ui.mix(color, 0xffffffff, .45f) : color);
                    c.drawRect(x0 + k * px + o, y0 + r * px + o, x0 + (k + 1) * px + o, y0 + (r + 1) * px + o, ui.p);
                }
        }
    }

    // A rectangle with the corners cut in two pixel steps.
    static Path stepped(float l, float t, float r, float b, float s) {
        Path p = new Path();
        p.moveTo(l + 2 * s, t); p.lineTo(r - 2 * s, t); p.lineTo(r - 2 * s, t + s); p.lineTo(r - s, t + s); p.lineTo(r - s, t + 2 * s);
        p.lineTo(r, t + 2 * s); p.lineTo(r, b - 2 * s); p.lineTo(r - s, b - 2 * s); p.lineTo(r - s, b - s); p.lineTo(r - 2 * s, b - s);
        p.lineTo(r - 2 * s, b); p.lineTo(l + 2 * s, b); p.lineTo(l + 2 * s, b - s); p.lineTo(l + s, b - s); p.lineTo(l + s, b - 2 * s);
        p.lineTo(l, b - 2 * s); p.lineTo(l, t + 2 * s); p.lineTo(l + s, t + 2 * s); p.lineTo(l + s, t + s); p.lineTo(l + 2 * s, t + s);
        p.close();
        return p;
    }

    // The felt panel: pixel corners, a gold line, a hard shadow, and a weave of faint squares like cloth.
    // A path this big costs the TV's GPU a fresh rasterisation every frame, which made the whole screen crawl,
    // so each size is painted once into a bitmap and the bitmap is what gets drawn.
    private static final java.util.HashMap<Long, Bitmap> PANELS = new java.util.HashMap<>();
    private static final Paint BM = new Paint(Paint.FILTER_BITMAP_FLAG);
    private static final int PAD = 14;

    static void panel(Canvas c, Ui ui, float l, float t, float r, float b) {
        int w = Math.round(r - l), h = Math.round(b - t);
        long key = ((long) w << 32) | h;
        Bitmap bm = PANELS.get(key);
        if (bm == null) {
            bm = Bitmap.createBitmap(w + 2 * PAD, h + 2 * PAD, Bitmap.Config.ARGB_8888);
            paintPanel(new Canvas(bm), ui, PAD, PAD, PAD + w, PAD + h);
            PANELS.put(key, bm);
        }
        c.drawBitmap(bm, l - PAD, t - PAD, BM);
    }

    private static void paintPanel(Canvas c, Ui ui, float l, float t, float r, float b) {
        float s = 8;
        Path shape = stepped(l, t, r, b, s);
        ui.p.setStyle(Paint.Style.FILL);
        ui.p.setColor(SHADOW);
        c.save(); c.translate(9, 9); c.drawPath(shape, ui.p); c.restore();
        ui.p.setColor(FELT);
        c.drawPath(shape, ui.p);
        c.save();
        c.clipPath(shape);
        ui.p.setColor(0x14ffffff);
        for (float y = t; y < b; y += 16) for (float x = l + ((int) ((y - t) / 16) % 2) * 16; x < r; x += 32) c.drawRect(x, y, x + 8, y + 8, ui.p);
        c.restore();
        ui.p.setStyle(Paint.Style.STROKE);
        ui.p.setStrokeWidth(4);
        ui.p.setColor(Chrome.GOLD);
        c.drawPath(shape, ui.p);
        ui.p.setStrokeWidth(2);
        ui.p.setColor(0x80e0b034);
        c.drawPath(stepped(l + 14, t + 14, r - 14, b - 14, 6), ui.p);
        ui.p.setStyle(Paint.Style.FILL);
    }

    // The card on the Game Night screen when this game is selected.
    static void card(Canvas c, Ui ui, float l, float t, float r, float b) {
        panel(c, ui, l, t, r, b);
        long now = SystemClock.uptimeMillis();
        for (int i = 0; i < 4; i++) {                            // pixel dollars drifting up the side
            float ph = ((now / 25f + i * 170) % 680) / 680f;
            dollar(c, ui, r - 46, b - 40 - ph * (b - t - 80), 3.5f, Ui.mix(CASH_DARK, FELT, ph * ph));
        }
    }

    // The row in the game list: felt with the dollar sign where the last S goes.
    static void row(Canvas c, Ui ui, String label, float cx, float cy, float w, float h, float f) {
        boolean focus = f > .5f;
        Chrome.ticket(c, ui, "", cx, cy, w, h, f);
        long now = SystemClock.uptimeMillis();
        float lift = -6 * f, l = cx - w / 2, r = cx + w / 2, t = cy - h / 2 + lift, b = cy + h / 2 + lift;
        float il = l + 12, ir = r - 12, it = t + 12, ib = b - 12;
        c.save();
        c.clipRect(il, it, ir, ib);
        ui.rect(c, il, it, ir, ib, Ui.mix(FELT, FELT_LIGHT, f));
        ui.p.setColor(0x16ffffff);
        for (float y = it; y < ib; y += 12) for (float x = il + ((int) ((y - it) / 12) % 2) * 12; x < ir; x += 24) c.drawRect(x, y, x + 6, y + 6, ui.p);
        for (float x = il; x < ir; x += 18) {                      // a row of green pixels top and bottom, running when selected
            float on = .35f + f * ((float) Math.sin(now / 160.0 - x / 40.0) * .5f + .15f);
            ui.p.setColor(Ui.mix(CASH_DARK, CASH, on));
            c.drawRect(x, it, x + 10, it + 5, ui.p);
            c.drawRect(x, ib - 5, x + 10, ib, ui.p);
        }
        c.restore();
        String name = label.toUpperCase();
        String head = name.endsWith("S") ? name.substring(0, name.length() - 1) : name;
        float fs = 40, px = 4.6f, dw = 7 * px + 6;
        float tw = ui.width(head, fs, Brand.BLOCK) + dw;
        float x0 = cx - tw / 2, base = cy + lift + 14;
        ui.text(c, head, x0 + 3, base + 3, fs, FELT_DARK, Brand.BLOCK, Paint.Align.LEFT);
        ui.text(c, head, x0, base, fs, Ui.mix(Chrome.GOLD2, 0xffffe27a, f), Brand.BLOCK, Paint.Align.LEFT);
        float bob = focus ? (float) Math.sin(now / 140.0) * 3 : 0;
        dollar(c, ui, x0 + tw - dw / 2 + 2, cy + lift - 2 + bob, px, CASH);
    }

    static final int[] HINT_COL = {CASH, 0xffff7a45, 0xffffd34a};   // greater green, lower orange, between yellow
    private static final Paint GP = new Paint(Paint.ANTI_ALIAS_FLAG);

    // A huge symbol for a kind of hint: > for greater, < for lower, a bar on each side for between. s is the half size.
    static void hintGlyph(Canvas c, Ui ui, int type, float cx, float cy, float s, int color) {
        for (int pass = 0; pass < 2; pass++) {
            float o = pass == 0 ? s * .09f : 0;
            GP.setStyle(Paint.Style.STROKE);
            GP.setStrokeCap(Paint.Cap.SQUARE);
            GP.setStrokeJoin(Paint.Join.MITER);
            GP.setColor(pass == 0 ? FELT_DARK : color);
            GP.setStrokeWidth(s * .36f);
            Path p = new Path();
            if (type == 0) { p.moveTo(cx - .45f * s + o, cy - .85f * s + o); p.lineTo(cx + .5f * s + o, cy + o); p.lineTo(cx - .45f * s + o, cy + .85f * s + o); c.drawPath(p, GP); }
            else if (type == 1) { p.moveTo(cx + .45f * s + o, cy - .85f * s + o); p.lineTo(cx - .5f * s + o, cy + o); p.lineTo(cx + .45f * s + o, cy + .85f * s + o); c.drawPath(p, GP); }
            else {
                GP.setStrokeWidth(s * .26f);
                c.drawLine(cx - .9f * s + o, cy - .85f * s + o, cx - .9f * s + o, cy + .85f * s + o, GP);
                c.drawLine(cx + .9f * s + o, cy - .85f * s + o, cx + .9f * s + o, cy + .85f * s + o, GP);
                GP.setStrokeWidth(s * .2f);
                c.drawLine(cx - .5f * s + o, cy + o, cx + .5f * s + o, cy + o, GP);
                GP.setStyle(Paint.Style.FILL);
                p.moveTo(cx - .62f * s + o, cy + o); p.lineTo(cx - .3f * s + o, cy - .26f * s + o); p.lineTo(cx - .3f * s + o, cy + .26f * s + o); p.close();
                p.moveTo(cx + .62f * s + o, cy + o); p.lineTo(cx + .3f * s + o, cy - .26f * s + o); p.lineTo(cx + .3f * s + o, cy + .26f * s + o); p.close();
                c.drawPath(p, GP);
            }
        }
        GP.setStyle(Paint.Style.FILL);
    }

    // A fat arrow, up or down, for higher and lower.
    static void bigArrow(Canvas c, Ui ui, boolean up, float cx, float cy, float s, int color) {
        for (int pass = 0; pass < 2; pass++) {
            float o = pass == 0 ? s * .09f : 0, d = up ? -1 : 1;
            GP.setStyle(Paint.Style.FILL);
            GP.setColor(pass == 0 ? FELT_DARK : color);
            Path p = new Path();
            p.moveTo(cx + o, cy + d * s + o); p.lineTo(cx + .95f * s + o, cy + o); p.lineTo(cx + .42f * s + o, cy + o); p.lineTo(cx + .42f * s + o, cy - d * s + o);
            p.lineTo(cx - .42f * s + o, cy - d * s + o); p.lineTo(cx - .42f * s + o, cy + o); p.lineTo(cx - .95f * s + o, cy + o); p.close();
            c.drawPath(p, GP);
        }
    }

    // A poker chip for the bet, 1 to 3. lit is the one chosen.
    static void chip(Canvas c, Ui ui, float cx, float cy, float r, int mult, boolean lit, float bob) {
        int col = CHIP[mult - 1];
        if (!lit) col = Ui.mix(col, Brand.PANEL, .6f);
        cy += lit ? bob : 0;
        ui.p.setStyle(Paint.Style.FILL);
        ui.p.setColor(SHADOW);
        c.drawCircle(cx + 6, cy + 8, r, ui.p);
        if (lit) { ui.p.setColor(Brand.YELLOW); c.drawCircle(cx, cy, r + 7, ui.p); }
        ui.p.setColor(INK);
        c.drawCircle(cx, cy, r, ui.p);
        ui.p.setColor(col);
        c.drawCircle(cx, cy, r - 4, ui.p);
        ui.p.setColor(lit ? 0xfff2ead6 : Ui.mix(0xfff2ead6, Brand.PANEL, .6f));
        for (int i = 0; i < 8; i++) {                              // the white edge dashes of a real chip
            c.save();
            c.rotate(i * 45, cx, cy);
            c.drawRect(cx - r * .13f, cy - r + 4, cx + r * .13f, cy - r + 4 + r * .22f, ui.p);
            c.restore();
        }
        ui.p.setColor(INK);
        c.drawCircle(cx, cy, r * .62f, ui.p);
        ui.p.setColor(col);
        c.drawCircle(cx, cy, r * .62f - 3, ui.p);
        ui.text(c, "x" + mult, cx, cy + r * .24f, r * .76f, mult == 1 ? INK : 0xfffff8e5, Brand.BLOCK, Paint.Align.CENTER);
    }
}
