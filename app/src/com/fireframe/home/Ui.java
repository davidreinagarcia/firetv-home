package com.fireframe.home;

import android.content.Context;
import android.graphics.*;

// Small drawing helpers shared by the games and Party mode.
// Everything is laid out on a 1920 by 1080 canvas. Amazon asks apps to keep important
// content inside the inner 90 percent of the screen (overscan), so SAFE_X and SAFE_Y
// are the 5 percent margins.
final class Ui {
    static final int W = 1920, H = 1080, SAFE_X = 96, SAFE_Y = 54;
    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    final Typeface block, body, bold;
    private final Path path = new Path();

    Ui(Context c) {
        Chrome.init(c);
        block = Brand.BLOCK;
        body = font(c, "fonts/Inter-Medium.ttf");
        bold = font(c, "fonts/Inter-SemiBold.ttf");
    }

    private static Typeface font(Context c, String asset) {
        try { return Typeface.createFromAsset(c.getAssets(), asset); }
        catch (Exception e) { return Typeface.DEFAULT; }
    }

    // Fits a view of any size to the 1920 by 1080 canvas, centred.
    static float fit(Canvas c, int w, int h) {
        float s = Math.min(w / (float) W, h / (float) H);
        c.translate((w - W * s) / 2f, (h - H * s) / 2f);
        c.scale(s, s);
        return s;
    }

    void rect(Canvas c, float l, float t, float r, float b, int color) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        c.drawRect(l, t, r, b, p);
    }

    void frame(Canvas c, float l, float t, float r, float b, int color, float width) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(width);
        p.setColor(color);
        c.drawRect(l + width / 2, t + width / 2, r - width / 2, b - width / 2, p);
        p.setStyle(Paint.Style.FILL);
    }

    float text(Canvas c, String s, float x, float y, float size, int color, Typeface tf, Paint.Align a) {
        p.setStyle(Paint.Style.FILL);
        p.setTypeface(tf);
        p.setTextSize(size);
        p.setColor(color);
        p.setTextAlign(a);
        c.drawText(s, x, y, p);
        return p.measureText(s);
    }

    // Letter spaced small caps, used for captions and key hints.
    void caps(Canvas c, String s, float x, float y, float size, int color, float spacing, Paint.Align a) {
        size *= 1.18f;
        p.setStyle(Paint.Style.FILL);
        p.setTypeface(Chrome.COND);
        p.setTextSize(size);
        p.setColor(color);
        p.setTextAlign(Paint.Align.LEFT);
        float total = 0;
        for (int i = 0; i < s.length(); i++) total += p.measureText(s, i, i + 1) + spacing;
        total -= spacing;
        float cx = a == Paint.Align.CENTER ? x - total / 2 : a == Paint.Align.RIGHT ? x - total : x;
        for (int i = 0; i < s.length(); i++) {
            c.drawText(s, i, i + 1, cx, y, p);
            cx += p.measureText(s, i, i + 1) + spacing;
        }
    }

    // Width of a letter spaced caps line, the same way caps() lays it out.
    float capsWidth(String s, float size, float spacing) {
        p.setTypeface(Chrome.COND);
        p.setTextSize(size * 1.18f);
        float total = 0;
        for (int i = 0; i < s.length(); i++) total += p.measureText(s, i, i + 1) + spacing;
        return total - spacing;
    }

    // Word wrapped text. Returns the number of lines drawn.
    int wrap(Canvas c, String s, float x, float y, float maxW, float size, float lineH, int color, Typeface tf, Paint.Align a) {
        p.setTypeface(tf);
        p.setTextSize(size);
        String[] words = s.split(" ");
        StringBuilder line = new StringBuilder();
        int n = 0;
        for (String w : words) {
            String t = line.length() == 0 ? w : line + " " + w;
            if (p.measureText(t) > maxW && line.length() > 0) {
                text(c, line.toString(), x, y + n * lineH, size, color, tf, a);
                n++;
                line = new StringBuilder(w);
            } else line = new StringBuilder(t);
        }
        if (line.length() > 0) { text(c, line.toString(), x, y + n * lineH, size, color, tf, a); n++; }
        return n;
    }

    float width(String s, float size, Typeface tf) {
        p.setTypeface(tf);
        p.setTextSize(size);
        return p.measureText(s);
    }

    // Suits drawn as shapes so they never depend on a font having the glyphs.
    // 0 spades, 1 hearts, 2 diamonds, 3 clubs.
    void suit(Canvas c, int suit, float cx, float cy, float s, int color) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        switch (suit) {
            case 2:
                path.reset();
                path.moveTo(cx, cy - s); path.lineTo(cx + s * 0.7f, cy);
                path.lineTo(cx, cy + s); path.lineTo(cx - s * 0.7f, cy); path.close();
                c.drawPath(path, p);
                break;
            case 1:
                heart(c, cx, cy, s, false);
                break;
            case 0:
                heart(c, cx, cy, s, true);
                path.reset();
                path.moveTo(cx, cy); path.lineTo(cx - s * 0.35f, cy + s); path.lineTo(cx + s * 0.35f, cy + s); path.close();
                c.drawPath(path, p);
                break;
            default:
                c.drawCircle(cx, cy - s * 0.45f, s * 0.42f, p);
                c.drawCircle(cx - s * 0.48f, cy + s * 0.18f, s * 0.42f, p);
                c.drawCircle(cx + s * 0.48f, cy + s * 0.18f, s * 0.42f, p);
                path.reset();
                path.moveTo(cx, cy); path.lineTo(cx - s * 0.35f, cy + s); path.lineTo(cx + s * 0.35f, cy + s); path.close();
                c.drawPath(path, p);
        }
    }

    // A heart pointing down, or up when flipped (the spade body).
    private void heart(Canvas c, float cx, float cy, float s, boolean flip) {
        float d = flip ? -1 : 1;
        float lobeY = cy - d * s * 0.28f;
        c.drawCircle(cx - s * 0.42f, lobeY, s * 0.46f, p);
        c.drawCircle(cx + s * 0.42f, lobeY, s * 0.46f, p);
        path.reset();
        path.moveTo(cx - s * 0.86f, lobeY + d * s * 0.12f);
        path.lineTo(cx + s * 0.86f, lobeY + d * s * 0.12f);
        path.lineTo(cx, cy + d * s * 0.95f);
        path.close();
        c.drawPath(path, p);
    }

    static int mix(int a, int b, float t) {
        t = Math.max(0, Math.min(1, t));
        int r = (int) (Color.red(a) + (Color.red(b) - Color.red(a)) * t);
        int g = (int) (Color.green(a) + (Color.green(b) - Color.green(a)) * t);
        int bl = (int) (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * t);
        return Color.rgb(r, g, bl);
    }
}
