package com.fireframe.home;

import android.graphics.*;
import android.view.View;

// Screen printed in the same 1920 by 1080 coordinates as the launcher.
final class Brand extends View {
    static final String KEY = "north_avenue";
    // Mostly Lambda Chi purple, green and gold now, with Tech gold. Navy is gone from the screen.
    // NAVY keeps its name but is the deep purple band behind the lettering.
    static final int NAVY = 0xff3b1853, GOLD = 0xffe0b034, PAPER = 0xfffff8e5,
        INK = 0xff170b21, PANEL = 0xff2b1640, SELECTED = 0xff0c6a43,
        PURPLE = 0xff6a2d86, GREEN = 0xff00874f, YELLOW = 0xffffcb50,
        SHADOW = 0x40000000;
    // The site's own tokens live in Chrome (PAPER, INK, PURPLE, GOLD, TECH_GOLD, ...) with the fonts and the shared widgets.
    static Typeface BLOCK = Typeface.create("sans-serif-condensed", Typeface.BOLD); // Chrome.init swaps in Barlow Condensed
    private final Ui ui;

    Brand(HomeScreen s) {
        super(s.ctx);
        ui = new Ui(s.ctx);
    }

    @Override protected void onDraw(Canvas c) {
        c.save();
        Ui.fit(c, getWidth(), getHeight());
        Chrome.background(c, ui);
        Chrome.card(c, ui, 120, 196, 1800, 630, Chrome.PAPER, 8);
        ui.rect(c, 134, 210, 1786, 218, Chrome.TECH_GOLD);
        ui.rect(c, 134, 218, 1786, 222, Color.WHITE);
        tower(c);
        Chrome.image(c, "brand/site/gt-paper.png", 174, 248, 654, 552, 255);

        layout(ui);
        ui.caps(c, "NORTH AVENUE", 700, 310, 25, Chrome.INK, 6, Paint.Align.LEFT);
        ui.caps(c, "EST. 1885", 1404, 310, 25, Chrome.INK, 4, Paint.Align.RIGHT);
        ui.rect(c, 700, 336, 1404, 340, Chrome.TECH_GOLD);
        ui.rect(c, 700, 345, 1404, 347, Chrome.TECH_GOLD);
        for (int i = 0; i < TITLE.length(); i++) {
            if (TITLE.charAt(i) == ' ' || (i == T_AT && tGone)) continue; // Buzz has the T
            letter(c, ui, TITLE.charAt(i), LX[i], lbase, lsize, i >= T_AT);
        }
        Chrome.rule(c, ui, 700, 1404, 474, Chrome.GOLD);
        ui.caps(c, "ATLANTA, GA", 700, 524, 23, Chrome.MUTED, 5, Paint.Align.LEFT);
        ui.caps(c, "BETA KAPPA", 1404, 524, 23, Chrome.PURPLE, 5, Paint.Align.RIGHT);

        ui.rect(c, 1436, 244, 1438, 592, Chrome.TECH_GOLD);
        chapterShield(c);
        Chrome.image(c, "brand/site/lca-wordmark-paper.png", 1495, 576, 1727, 610, 255);
        Chrome.rule(c, ui, 120, 1800, 655, Chrome.GOLD2);
        ui.rect(c, 120, 1016, 1800, 1019, Chrome.GOLD);
        ui.rect(c, 120, 1023, 1800, 1025, Chrome.GOLD);
        c.restore();
    }


    // ---- The name: block letters with a hard extrusion, like lettering on a varsity jacket ----
    static final String TITLE = "GEORGIA TECH";
    static final int T_AT = 8; // index of the T in TECH, the one Buzz walks off with
    static final float[] LX = new float[TITLE.length()];
    static float lsize, lbase, tW, tCap;
    static volatile boolean tGone;

    // Set the line to the available measure (also on a fallback face) and remember where each letter sits.
    static void layout(Ui ui) {
        if (lsize > 0) return;
        float track = 5, raw = 0;
        for (int i = 0; i < TITLE.length(); i++) raw += ui.width(TITLE.substring(i, i + 1), 100, Chrome.SLAB);
        lsize = Math.min(100, 100 * (690 - track * (TITLE.length() - 1)) / raw);
        float x = 700;
        for (int i = 0; i < TITLE.length(); i++) {
            LX[i] = x;
            x += ui.width(TITLE.substring(i, i + 1), lsize, Chrome.SLAB) + track;
        }
        lbase = 408 + lsize * .34f;
        tW = ui.width("T", lsize, Chrome.SLAB);
        Rect r = new Rect();
        ui.p.setTypeface(Chrome.SLAB);
        ui.p.setTextSize(lsize);
        ui.p.getTextBounds("T", 0, 1, r);
        tCap = r.height();
    }

    // One letter: ink outline round the whole solid, a flat extrusion down and to the right, the face on top.
    // GEORGIA is purple with a gold extrusion, TECH is gold with a purple one.
    static void letter(Canvas c, Ui ui, char ch, float x, float base, float size, boolean tech) {
        Paint p = ui.p;
        String s = String.valueOf(ch);
        float depth = Math.max(3, size * 0.052f), outline = Math.max(2f, size * 0.042f);
        int face = tech ? Chrome.GOLD : Chrome.PURPLE, side = tech ? Chrome.PURPLE2 : Chrome.GOLD2;
        p.setTypeface(Chrome.SLAB);
        p.setTextSize(size);
        p.setTextAlign(Paint.Align.LEFT);
        p.setStrokeJoin(Paint.Join.ROUND);
        // the thin ink line round the whole solid, extrusion included
        p.setStyle(Paint.Style.FILL_AND_STROKE);
        p.setStrokeWidth(outline);
        p.setColor(Chrome.INK);
        for (float k = depth; k >= 0; k -= 1) c.drawText(s, x + k, base + k, p);
        p.setStyle(Paint.Style.FILL);
        p.setColor(side);
        for (float k = depth; k >= 1; k -= 1) c.drawText(s, x + k, base + k, p);
        p.setColor(face);
        c.drawText(s, x, base, p);
        p.setStrokeWidth(1);
    }

    private void chapterShield(Canvas c) {
        Path shield = new Path();
        shield.moveTo(1473, 234);
        shield.lineTo(1749, 234);
        shield.lineTo(1749, 503);
        shield.lineTo(1611, 560);
        shield.lineTo(1473, 503);
        shield.close();
        Paint p = ui.p;
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xff0b0612);
        shield.offset(8, 8);
        c.drawPath(shield, p);
        shield.offset(-8, -8);
        p.setColor(Chrome.PAPER2);
        c.drawPath(shield, p);
        p.setColor(Chrome.INK);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(5);
        c.drawPath(shield, p);
        p.setStyle(Paint.Style.FILL);
        Chrome.image(c, "brand/site/crest.png", 1505, 245, 1717, 525, 255);
    }

    private void tower(Canvas c) {
        int gold = (Chrome.TECH_GOLD & 0xffffff) | 0x24000000;
        c.save();
        c.translate(1200, 0);
        Path roof = new Path();
        roof.moveTo(-49, 321);
        roof.lineTo(-23, 288);
        roof.lineTo(0, 232);
        roof.lineTo(23, 288);
        roof.lineTo(49, 321);
        roof.close();
        ui.p.setStyle(Paint.Style.FILL);
        ui.p.setColor(gold);
        c.drawPath(roof, ui.p);
        ui.rect(c, -54, 321, 54, 330, gold);
        ui.rect(c, -44, 330, 44, 388, gold);
        ui.p.setColor(Chrome.PAPER);
        for (int x = -26; x <= 26; x += 26)
            c.drawRoundRect(x - 7, 343, x + 7, 378, 7, 7, ui.p);
        ui.rect(c, -57, 388, 57, 400, gold);
        ui.rect(c, -49, 400, 49, 542, gold);
        ui.rect(c, -66, 542, 66, 566, gold);
        ui.rect(c, -97, 566, 97, 588, gold);
        ui.rect(c, -144, 588, 144, 616, gold);
        c.restore();
    }
}
