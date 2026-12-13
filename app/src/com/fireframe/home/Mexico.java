package com.fireframe.home;

import android.graphics.*;
import android.os.SystemClock;

// The Calendario Azteca row in the Game Night list, dressed as the flag of Mexico so it stands out from the others:
// the whole row is the green, white and red tricolour with cloth shading that ripples while it is selected, a plaque
// with the name in the middle, a seal with the eagle on the cactus on one side and an Aztec sun on the other, and a
// stepped fret (greca) along the top and bottom edges.
final class Mexico {
    private Mexico() {}

    static final int GREEN = 0xff006847, WHITE = 0xfff3ece0, RED = 0xffce1126, MARIGOLD = 0xffe9a820, BROWN = 0xff6b4423,
        INK = 0xff1a0f0a, CREAM = 0xfff6efe0, NOPAL = 0xff2e7d32;
    private static final Path pa = new Path();
    private static final RectF rf = new RectF();

    static void row(Canvas c, Ui ui, String label, float cx, float cy, float w, float h, float f) {
        boolean focus = f > .5f;
        Chrome.ticket(c, ui, "", cx, cy, w, h, f);
        long now = SystemClock.uptimeMillis();
        float lift = -6 * f, l = cx - w / 2, r = cx + w / 2, t = cy - h / 2 + lift, b = cy + h / 2 + lift;
        Paint p = ui.p;
        float il = l + 12, ir = r - 12, it = t + 12, ib = b - 12;       // the field inside the ticket's own border

        // the flag: three bands of equal width
        c.save();
        c.clipRect(il, it, ir, ib);
        float third = (ir - il) / 3;
        p.setStyle(Paint.Style.FILL);
        p.setColor(GREEN); c.drawRect(il, it, il + third, ib, p);
        p.setColor(WHITE); c.drawRect(il + third, it, il + 2 * third, ib, p);
        p.setColor(RED); c.drawRect(il + 2 * third, it, ir, ib, p);
        // cloth: soft dark and light folds sliding along it, stronger and faster when selected
        float ph = now / (focus ? 380f : 900f), amp = .12f + .14f * f;
        for (float x = il; x < ir; x += 10) {
            float s = (float) Math.sin(ph + (x - il) * .035f) + .5f * (float) Math.sin(ph * 1.7f + (x - il) * .09f);
            p.setColor(s > 0 ? ((int) (s * amp * 150) << 24) | 0xffffff : ((int) (-s * amp * 255) << 24));
            c.drawRect(x, it, x + 10, ib, p);
        }
        if (f < .99f) { p.setColor(((int) (0x5c * (1 - f)) << 24) | 0x140a10); c.drawRect(il, it, ir, ib, p); } // not selected: the colours sit back a little
        c.restore();

        // the stepped fret along the top and bottom edges, gold on dark
        fret(c, p, il, ir, it, focus);
        fret(c, p, il, ir, ib - 9, focus);

        // the name in varsity lettering straight on the flag: gold with a dark outline reads on all three colours
        String name = label.toUpperCase();
        float size = 33;
        while (size > 20 && ui.width(name, size, Chrome.SLAB) > third + 70) size -= 1;
        float base = (it + ib) / 2 + size * .36f;
        p.setTypeface(Chrome.SLAB);
        p.setTextSize(size);
        p.setTextAlign(Paint.Align.CENTER);
        p.setLetterSpacing(.03f);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setStyle(Paint.Style.FILL_AND_STROKE);
        p.setStrokeWidth(size * .2f);
        p.setColor(INK);
        for (int k = 3; k >= 0; k--) c.drawText(name, cx + k, base + k, p);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xff7a4a10);
        for (int k = 3; k >= 1; k--) c.drawText(name, cx + k, base + k, p);
        p.setColor(Ui.mix(MARIGOLD, 0xfff6c24a, f));
        c.drawText(name, cx, base, p);
        p.setLetterSpacing(0);
        p.setStrokeWidth(1);
        p.setTextAlign(Paint.Align.LEFT);

        // a seal with the eagle on the green, an Aztec sun on the red
        seal(c, p, il + third / 2, (it + ib) / 2, 25, focus);
        sun(c, p, ir - third / 2 - 24, (it + ib) / 2, 25, now, focus);
    }

    private static void seal(Canvas c, Paint p, float x, float y, float r, boolean focus) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x80000000); c.drawCircle(x + 2, y + 3, r, p);
        p.setColor(focus ? CREAM : WHITE); c.drawCircle(x, y, r, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.5f); p.setColor(MARIGOLD); c.drawCircle(x, y, r - 3, p);
        float k = r / 27f;
        // a wreath of oak and laurel
        p.setStrokeWidth(3 * k);
        p.setColor(NOPAL);
        rf.set(x - 17 * k, y - 16 * k, x + 17 * k, y + 18 * k);
        c.drawArc(rf, 25, 135, false, p);
        p.setColor(0xffb5651d);
        c.drawArc(rf, 200, 135, false, p);
        p.setStyle(Paint.Style.FILL);
        // the eagle, standing on the nopal with a snake in its beak
        p.setColor(BROWN);
        c.drawOval(x - 8 * k, y - 11 * k, x + 7 * k, y + 3 * k, p);             // body
        c.drawCircle(x + 7 * k, y - 12 * k, 4.2f * k, p);                          // head
        pa.reset(); pa.moveTo(x - 7 * k, y - 8 * k); pa.lineTo(x - 15 * k, y - 15 * k); pa.lineTo(x - 11 * k, y - 3 * k); pa.close(); c.drawPath(pa, p); // wing
        pa.reset(); pa.moveTo(x - 6 * k, y + 1 * k); pa.lineTo(x - 11 * k, y + 8 * k); pa.lineTo(x - 2 * k, y + 3 * k); pa.close(); c.drawPath(pa, p);   // tail
        p.setColor(MARIGOLD);
        pa.reset(); pa.moveTo(x + 10.5f * k, y - 13 * k); pa.lineTo(x + 15 * k, y - 11 * k); pa.lineTo(x + 10.5f * k, y - 9.5f * k); pa.close(); c.drawPath(pa, p); // beak
        p.setColor(NOPAL);
        c.drawOval(x - 9 * k, y + 3 * k, x + 9 * k, y + 10 * k, p);              // the nopal
        p.setColor(RED);
        c.drawCircle(x + 7 * k, y + 5 * k, 2f * k, p);                           // a prickly pear fruit
    }

    // An Aztec sun: a disc with a ring of rays and a face of two eyes and a mouth.
    private static void sun(Canvas c, Paint p, float x, float y, float r, long now, boolean focus) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x80000000); c.drawCircle(x + 2, y + 3, r, p);
        p.setColor(INK); c.drawCircle(x, y, r, p);
        float k = r / 27f, spin = focus ? now / 2400f : 0;
        p.setColor(MARIGOLD);
        for (int i = 0; i < 12; i++) {
            double a = spin + i * Math.PI / 6;
            float ca = (float) Math.cos(a), sa = (float) Math.sin(a);
            pa.reset();
            pa.moveTo(x + 13 * k * ca - 3.2f * k * sa, y + 13 * k * sa + 3.2f * k * ca);
            pa.lineTo(x + 24 * k * ca, y + 24 * k * sa);
            pa.lineTo(x + 13 * k * ca + 3.2f * k * sa, y + 13 * k * sa - 3.2f * k * ca);
            pa.close();
            c.drawPath(pa, p);
        }
        c.drawCircle(x, y, 11.5f * k, p);
        p.setColor(INK);
        c.drawCircle(x - 4 * k, y - 3 * k, 1.9f * k, p);
        c.drawCircle(x + 4 * k, y - 3 * k, 1.9f * k, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.8f * k);
        rf.set(x - 5 * k, y - 1 * k, x + 5 * k, y + 7 * k);
        c.drawArc(rf, 20, 140, false, p);
        p.setStyle(Paint.Style.FILL);
    }

    // One strip of stepped fret, a meander of right angles, running along an edge.
    private static void fret(Canvas c, Paint p, float x0, float x1, float y, boolean focus) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(INK);
        c.drawRect(x0, y, x1, y + 9, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2);
        p.setColor(focus ? MARIGOLD : 0xffb98a22);
        pa.reset();
        boolean up = true;
        float x = x0 + 2;
        pa.moveTo(x, y + 7);
        while (x < x1 - 14) {
            float a = up ? y + 2 : y + 7, bb = up ? y + 7 : y + 2;
            pa.lineTo(x, a);
            pa.lineTo(x + 7, a);
            pa.lineTo(x + 7, bb);
            pa.lineTo(x + 14, bb);
            x += 14;
            up = !up;
        }
        c.drawPath(pa, p);
        p.setStyle(Paint.Style.FILL);
    }
}
