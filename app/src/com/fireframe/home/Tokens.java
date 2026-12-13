package com.fireframe.home;

import android.graphics.*;

// The player pieces. Every player is a character, so "THE HAT DRINKS 3" can't be mixed up with a sip count.
// Twelve of them, one for each seat. Each has its own medallion colour, so a piece is known by its picture, its colour and its name.
final class Tokens {
    static final String[] NAME = {"THE HAT", "THE BATTLESHIP", "THE DOG", "THE RACECAR", "THE BOOT", "THE THIMBLE",
        "THE IRON", "THE WHEELBARROW", "THE HORSE", "THE MONEY BAG", "THE TELEPHONE", "THE ALARM CLOCK"};
    static final int[] COLOR = {0xffffcb50, 0xff6fc3f0, 0xffff8fb3, 0xffa6e05a, 0xffff9a4a, 0xff5fe0d0,
        0xffc9a3ff, 0xffff7a6b, 0xfffff1c9, 0xff9ae6b4, 0xffffd1a3, 0xffe8e0a0};

    static int count() { return NAME.length; }
    static String name(int p) { return NAME[Math.floorMod(p, NAME.length)]; }
    static int color(int p) { return COLOR[Math.floorMod(p, COLOR.length)]; }

    // Which piece is named in this line of text, or -1.
    static int in(String s) {
        if (s == null) return -1;
        for (int i = 0; i < NAME.length; i++) if (s.contains(NAME[i])) return i;
        return -1;
    }

    private static final Paint FILL = new Paint(Paint.ANTI_ALIAS_FLAG), RING = new Paint(Paint.ANTI_ALIAS_FLAG), IMG = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private static final RectF R = new RectF();
    static { RING.setStyle(Paint.Style.STROKE); }

    // The piece on a round medallion in its own colour. size is the diameter. lit draws a gold ring, dim fades it for players who aren't up.
    static void draw(Canvas c, int p, float cx, float cy, float size, boolean lit, float alpha) {
        float r = size / 2;
        int a = Math.round(255 * alpha);
        FILL.setStyle(Paint.Style.FILL);
        FILL.setColor(color(p));
        FILL.setAlpha(a);
        c.drawCircle(cx, cy, r, FILL);
        RING.setStrokeWidth(Math.max(2f, size * .055f));
        RING.setColor(lit ? Brand.YELLOW : 0xff170b21);
        RING.setAlpha(a);
        c.drawCircle(cx, cy, r - RING.getStrokeWidth() / 2, RING);
        if (lit) {
            RING.setColor(0xff170b21);
            RING.setStrokeWidth(Math.max(1.5f, size * .03f));
            c.drawCircle(cx, cy, r + RING.getStrokeWidth() / 2, RING);
        }
        Bitmap b = Chrome.bmp(String.format("tokens/t%02d.png", Math.floorMod(p, NAME.length)));
        if (b == null) return;
        float s = size * .78f / 2;
        R.set(cx - s, cy - s + size * .02f, cx + s, cy + s + size * .02f);
        IMG.setAlpha(a);
        c.drawBitmap(b, null, R, IMG);
    }

    static void draw(Canvas c, int p, float cx, float cy, float size) { draw(c, p, cx, cy, size, false, 1f); }
}
