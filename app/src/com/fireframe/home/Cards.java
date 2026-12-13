package com.fireframe.home;

import android.graphics.*;
import java.util.Random;

// A shuffled 52 card deck, plus card drawing. Pure logic where possible so it can be tested.
// The deck art (app/assets/cards, see DESIGN_NOTES.md "The deck"): spades are the Ramblin' Wreck,
// hearts the Lambda Chi lion with the rose, diamonds the hornet, clubs the Saint Bernard. Hearts and
// diamonds are printed in red ink, spades and clubs in black ink, so red or black reads at a glance.
final class Cards {
    static final String[] RANK = {"A", "2", "3", "4", "5", "6", "7", "8", "9", "10", "J", "Q", "K"};
    static final String[] SUIT = {"Spades", "Hearts", "Diamonds", "Clubs"};
    private final int[] deck = new int[52];
    private int top;
    private final Random rng;

    Cards(Random rng) { this.rng = rng; shuffle(); }

    final void shuffle() {
        for (int i = 0; i < 52; i++) deck[i] = i;
        for (int i = 51; i > 0; i--) {
            int j = rng.nextInt(i + 1);
            int t = deck[i]; deck[i] = deck[j]; deck[j] = t;
        }
        top = 0;
    }

    int left() { return 52 - top; }

    // Draws the next card. Reshuffles when the deck runs out.
    int draw() {
        if (top >= 52) shuffle();
        return deck[top++];
    }

    // Card = suit * 13 + rank, rank 0 is the ace (low) and 12 the king.
    static int rank(int card) { return card % 13; }
    static int suit(int card) { return card / 13; }
    static boolean red(int card) { int s = suit(card); return s == 1 || s == 2; }

    static final int RED = 0xffb3262d;

    static void draw(Ui ui, Canvas c, int card, float x, float y, float w, float h, boolean faceUp) {
        Face.draw(ui, c, card, x, y, w, h, faceUp);
    }

    // The drawing side. A nested class so the plain Java tests can use the logic above without
    // touching Android graphics. Each bitmap is decoded once, the first time it is needed, and every
    // Path, Rect and Paint is made once: nothing is allocated while a card is drawn.
    private static final class Face {
        private static final String[] NAME = {"spades", "hearts", "diamonds", "clubs"};
        private static final String[] COURT = {"j", "q", "k"};
        private static boolean loaded;
        // Each picture comes in a few sizes made ahead, biggest first (the numbers are the long side in
        // pixels): the TV draws bitmaps with plain bilinear filtering, so shrinking a big picture a lot
        // on screen would shimmer. Slots: backs 0 to 2, pips 3 to 14, aces 15 to 22, courts 23 to 46.
        private static final int BACK = 0, PIP = 3, ACE = 15, COURT_AT = 23;
        private static final int[] BACK_D = {560, 364, 182}, PIP_D = {120, 64, 36}, ACE_D = {300, 140}, COURT_D = {400, 160};
        private static final String[] file = new String[47];
        private static final Bitmap[] bm = new Bitmap[47];
        private static final boolean[] tried = new boolean[47];
        private static final Path[] glyph = new Path[4];
        private static final Paint bp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private static final RectF dst = new RectF();
        private static final Rect src = new Rect();

        // Pip layouts for 2 to 10: column (-1 left, 0 centre, 1 right) and row (0 top to 1 bottom).
        private static final float[][] PIPS = {
            {0, 0, 0, 1},
            {0, 0, 0, .5f, 0, 1},
            {-1, 0, 1, 0, -1, 1, 1, 1},
            {-1, 0, 1, 0, 0, .5f, -1, 1, 1, 1},
            {-1, 0, 1, 0, -1, .5f, 1, .5f, -1, 1, 1, 1},
            {-1, 0, 1, 0, -1, .5f, 1, .5f, -1, 1, 1, 1, 0, .25f},
            {-1, 0, 1, 0, -1, .5f, 1, .5f, -1, 1, 1, 1, 0, .25f, 0, .75f},
            {-1, 0, 1, 0, -1, 1 / 3f, 1, 1 / 3f, -1, 2 / 3f, 1, 2 / 3f, -1, 1, 1, 1, 0, .5f},
            {-1, 0, 1, 0, -1, 1 / 3f, 1, 1 / 3f, -1, 2 / 3f, 1, 2 / 3f, -1, 1, 1, 1, 0, 1 / 6f, 0, 5 / 6f},
        };

        private static void load() {
            if (loaded) return;
            loaded = true;
            file[BACK] = "cards/back.png";
            file[BACK + 1] = "cards/back_m.png";
            file[BACK + 2] = "cards/back_s.png";
            for (int s = 0; s < 4; s++) {
                String n = NAME[s];
                file[PIP + s * 3] = "cards/pip_" + n + ".png";
                file[PIP + s * 3 + 1] = "cards/pip_" + n + "_m.png";
                file[PIP + s * 3 + 2] = "cards/pip_" + n + "_s.png";
                file[ACE + s * 2] = "cards/ace_" + n + ".png";
                file[ACE + s * 2 + 1] = "cards/ace_" + n + "_s.png";
                for (int k = 0; k < 3; k++) {
                    file[COURT_AT + (s * 3 + k) * 2] = "cards/" + n + "_" + COURT[k] + ".png";
                    file[COURT_AT + (s * 3 + k) * 2 + 1] = "cards/" + n + "_" + COURT[k] + "_s.png";
                }
                glyph[s] = new Path();
            }
            // Classic suit shapes for the corner indices, in a box from -1 to 1.
            Path p = glyph[0];
            p.moveTo(0, -1);
            p.cubicTo(.38f, -.52f, .95f, -.24f, .95f, .2f);
            p.cubicTo(.95f, .55f, .68f, .72f, .43f, .72f);
            p.cubicTo(.25f, .72f, .1f, .62f, .05f, .5f);
            p.cubicTo(.08f, .76f, .2f, .92f, .4f, 1);
            p.lineTo(-.4f, 1);
            p.cubicTo(-.2f, .92f, -.08f, .76f, -.05f, .5f);
            p.cubicTo(-.1f, .62f, -.25f, .72f, -.43f, .72f);
            p.cubicTo(-.68f, .72f, -.95f, .55f, -.95f, .2f);
            p.cubicTo(-.95f, -.24f, -.38f, -.52f, 0, -1);
            p.close();
            p = glyph[1];
            p.moveTo(0, .98f);
            p.cubicTo(-.38f, .58f, -1, .2f, -1, -.36f);
            p.cubicTo(-1, -.76f, -.72f, -.98f, -.46f, -.98f);
            p.cubicTo(-.22f, -.98f, -.05f, -.82f, 0, -.6f);
            p.cubicTo(.05f, -.82f, .22f, -.98f, .46f, -.98f);
            p.cubicTo(.72f, -.98f, 1, -.76f, 1, -.36f);
            p.cubicTo(1, .2f, .38f, .58f, 0, .98f);
            p.close();
            p = glyph[2];
            p.moveTo(0, -1);
            p.quadTo(.32f, -.38f, .78f, 0);
            p.quadTo(.32f, .38f, 0, 1);
            p.quadTo(-.32f, .38f, -.78f, 0);
            p.quadTo(-.32f, -.38f, 0, -1);
            p.close();
            p = glyph[3];
            p.addCircle(0, -.52f, .43f, Path.Direction.CW);
            p.addCircle(-.5f, .16f, .43f, Path.Direction.CW);
            p.addCircle(.5f, .16f, .43f, Path.Direction.CW);
            p.addCircle(0, 0, .28f, Path.Direction.CW);
            p.moveTo(-.07f, .15f);
            p.cubicTo(-.07f, .62f, -.2f, .9f, -.4f, 1);
            p.lineTo(.4f, 1);
            p.cubicTo(.2f, .9f, .07f, .62f, .07f, .15f);
            p.close();
        }

        private static Bitmap slot(int id) {
            if (!tried[id]) {
                tried[id] = true;
                bm[id] = Chrome.bmp(file[id]);
            }
            return bm[id];
        }

        // The smallest of the sizes that is still at least as big as needed (else the biggest), decoded
        // on first use. If that file is missing, any other size of the same picture will do.
        private static Bitmap pick(int base, int[] dims, float need) {
            int best = 0;
            for (int i = 0; i < dims.length; i++) if (dims[i] >= need * 0.92f) best = i;
            Bitmap b = slot(base + best);
            for (int i = 0; b == null && i < dims.length; i++) b = slot(base + i);
            return b;
        }

        static void draw(Ui ui, Canvas c, int card, float x, float y, float w, float h, boolean faceUp) {
            load();
            float r = w * 0.06f;
            if (!faceUp) {
                Bitmap b = pick(BACK, BACK_D, h);
                if (b != null) { fit(c, b, x, y, x + w, y + h, true); return; }
                oldBack(ui, c, x, y, w, h, r);
                return;
            }
            int s = suit(card), k = rank(card);
            int ink = red(card) ? RED : Chrome.INK;
            Paint p = ui.p;
            p.setStyle(Paint.Style.FILL);
            p.setColor(Chrome.PAPER);
            c.drawRoundRect(x, y, x + w, y + h, r, r, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(1f, w * 0.006f));
            p.setColor(0x5514201b);
            float e = p.getStrokeWidth() / 2;
            c.drawRoundRect(x + e, y + e, x + w - e, y + h - e, r - e, r - e, p);
            p.setStyle(Paint.Style.FILL);

            boolean court = k >= 10 && pick(COURT_AT + (s * 3 + k - 10) * 2, COURT_D, w * 0.8f) != null;
            if (w < 110 && !court) { small(ui, c, s, k, ink, x, y, w, h); return; }

            if (court) {
                // Narrow court cards (Derby, side cards, tutorial pictures) get the same double ended portrait, with a bigger index.
                boolean sm = w < 110;
                courtFace(ui, c, s, k, ink, x, y, w, h, sm);
                if (sm) {
                    smallCourtIndex(ui, c, s, k, ink, x, y, w, h);
                    c.save();
                    c.rotate(180, x + w / 2, y + h / 2);
                    smallCourtIndex(ui, c, s, k, ink, x, y, w, h);
                    c.restore();
                    return;
                }
            } else {
                // A fine gold rule inside the edge, like a printed deck.
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(Math.max(1f, w * 0.005f));
                p.setColor(Chrome.TECH_GOLD);
                float in = w * 0.035f;
                c.drawRoundRect(x + in, y + in, x + w - in, y + h - in, r * .6f, r * .6f, p);
                p.setStyle(Paint.Style.FILL);
                if (k == 0) aceFace(ui, c, s, ink, x, y, w, h);
                else if (k < 10) pips(ui, c, s, k, ink, x, y, w, h);
                else courtFallback(ui, c, s, ink, x, y, w, h);
            }
            index(ui, c, s, k, ink, x, y, w, h);
            c.save();
            c.rotate(180, x + w / 2, y + h / 2);
            index(ui, c, s, k, ink, x, y, w, h);
            c.restore();
        }

        // Rank in Graduate (the chapter's varsity face) over the classic suit shape.
        private static void index(Ui ui, Canvas c, int s, int k, int ink, float x, float y, float w, float h) {
            float cx = x + w * 0.125f;
            float size = w * 0.2f;
            Paint p = ui.p;
            p.setTextScaleX(k == 9 ? 0.72f : 1f);
            ui.text(c, RANK[k], cx, y + h * 0.04f + size * 0.78f, size, ink, Chrome.SLAB, Paint.Align.CENTER);
            p.setTextScaleX(1f);
            suitGlyph(c, p, s, cx, y + h * 0.04f + size * 1.18f, w * 0.068f, ink);
        }

        private static void suitGlyph(Canvas c, Paint p, int s, float cx, float cy, float half, int color) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(color);
            c.save();
            c.translate(cx, cy);
            c.scale(half, half);
            c.drawPath(glyph[s], p);
            c.restore();
        }

        // Cards narrower than 110 (Derby horses, side cards, tutorial pictures): a big index and one emblem.
        private static void small(Ui ui, Canvas c, int s, int k, int ink, float x, float y, float w, float h) {
            Paint p = ui.p;
            float size = w * 0.44f;
            float cx = x + w * 0.25f;
            p.setTextScaleX(k == 9 ? 0.7f : 1f);
            ui.text(c, RANK[k], cx, y + h * 0.05f + size * 0.78f, size, ink, Chrome.SLAB, Paint.Align.CENTER);
            p.setTextScaleX(1f);
            suitGlyph(c, p, s, cx, y + h * 0.05f + size * 1.22f, w * 0.12f, ink);
            Bitmap art = k >= 10 ? pick(COURT_AT + (s * 3 + k - 10) * 2, COURT_D, w * 0.6f) : null;
            if (art != null) {
                // The top of the court portrait, framed in the lower right.
                float l = x + w * 0.42f, t = y + h * 0.36f, rr = x + w * 0.94f, b = y + h * 0.95f;
                src.set(art.getWidth() / 8, 0, art.getWidth() * 7 / 8, (int) (art.getWidth() * 0.75f * (b - t) / (rr - l)));
                dst.set(l, t, rr, b);
                c.drawBitmap(art, src, dst, bp);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(Math.max(1f, w * 0.02f));
                p.setColor(ink);
                c.drawRect(dst, p);
                p.setStyle(Paint.Style.FILL);
                return;
            }
            Bitmap em = pick(PIP + s * 3, PIP_D, w * 0.55f);
            if (em != null) fit(c, em, x + w * 0.4f, y + h * 0.4f, x + w * 0.95f, y + h * 0.95f, false);
            else ui.suit(c, s, x + w * 0.68f, y + h * 0.68f, w * 0.2f, ink);
        }

        private static void pips(Ui ui, Canvas c, int s, int k, int ink, float x, float y, float w, float h) {
            float[] lay = PIPS[k - 1];
            float top = y + h * 0.215f, bottom = y + h * 0.785f;
            // Columns sit clear of the corner index; the crowded 9 and 10 use slightly smaller pips.
            float sc = k >= 8 ? 0.9f : 1f;
            float bw = w * 0.2f * sc, bh = h * 0.14f * sc;
            Bitmap em = pick(PIP + s * 3, PIP_D, Math.max(bw, bh));
            for (int i = 0; i < lay.length; i += 2) {
                float px = x + w * (0.5f + lay[i] * 0.175f);
                float py = top + (bottom - top) * lay[i + 1];
                boolean flip = lay[i + 1] > 0.5f;
                if (em == null) {
                    c.save();
                    if (flip) c.rotate(180, px, py);
                    ui.suit(c, s, px, py, w * 0.075f, ink);
                    c.restore();
                    continue;
                }
                c.save();
                if (flip) c.rotate(180, px, py);
                fit(c, em, px - bw / 2, py - bh / 2, px + bw / 2, py + bh / 2, false);
                c.restore();
            }
        }

        // The ace: the suit's engraving in an oval cartouche with a gold double ring.
        private static void aceFace(Ui ui, Canvas c, int s, int ink, float x, float y, float w, float h) {
            Paint p = ui.p;
            float cx = x + w / 2, cy = y + h / 2;
            float rx = w * 0.36f, ry = h * 0.3f;
            dst.set(cx - rx, cy - ry, cx + rx, cy + ry);
            p.setStyle(Paint.Style.FILL);
            p.setColor(Chrome.PAPER2);
            c.drawOval(dst, p);
            p.setStyle(Paint.Style.STROKE);
            p.setColor(Chrome.GOLD);
            p.setStrokeWidth(w * 0.012f);
            c.drawOval(dst, p);
            dst.inset(w * 0.022f, w * 0.022f);
            p.setStrokeWidth(Math.max(1f, w * 0.004f));
            c.drawOval(dst, p);
            p.setStyle(Paint.Style.FILL);
            // Four small suit shapes on the ring, top, bottom, left and right.
            float g = w * 0.03f;
            suitGlyph(c, p, s, cx, cy - ry, g, ink);
            suitGlyph(c, p, s, cx, cy + ry, g, ink);
            suitGlyph(c, p, s, cx - rx, cy, g, ink);
            suitGlyph(c, p, s, cx + rx, cy, g, ink);
            Bitmap art = pick(ACE + s * 2, ACE_D, rx * 1.7f);
            if (art != null) fit(c, art, cx - rx * 0.84f, cy - ry * 0.8f, cx + rx * 0.84f, cy + ry * 0.8f, false);
            else ui.suit(c, s, cx, cy, w * 0.22f, ink);
        }

        // J, Q, K: the double ended portrait in a ruled panel, the indices sit in paper notches.
        private static void courtFace(Ui ui, Canvas c, int s, int k, int ink, float x, float y, float w, float h, boolean sm) {
            Paint p = ui.p;
            Bitmap art = pick(COURT_AT + (s * 3 + k - 10) * 2, COURT_D, w * 0.8f);
            float l = x + w * 0.1f, t = y + h * 0.05f, rr = x + w * 0.9f, b = y + h * 0.95f;
            float mid = (t + b) / 2;
            // Top half, then the same picture turned over for the bottom half.
            float half = mid - t;
            int aw = art.getWidth(), ah = art.getHeight();
            int sh = Math.min(ah, (int) (aw * half / (rr - l)));
            src.set(0, 0, aw, sh);
            dst.set(l, t, rr, mid);
            c.drawBitmap(art, src, dst, bp);
            c.save();
            c.rotate(180, x + w / 2, y + h / 2);
            c.drawBitmap(art, src, dst, bp);
            c.restore();
            // Frame: ink rule outside, gold rule inside, ink band across the middle.
            p.setStyle(Paint.Style.STROKE);
            p.setColor(ink);
            p.setStrokeWidth(Math.max(1f, w * 0.011f));
            c.drawRect(l, t, rr, b, p);
            p.setColor(Chrome.GOLD);
            p.setStrokeWidth(Math.max(1f, w * 0.004f));
            float g = w * 0.018f;
            c.drawRect(l + g, t + g, rr - g, b - g, p);
            p.setStyle(Paint.Style.FILL);
            float bandH = Math.max(2f, w * 0.014f);
            ui.rect(c, l, mid - bandH / 2, rr, mid + bandH / 2, ink);
            ui.rect(c, l, mid - bandH / 2 - Math.max(1f, w * 0.004f) - w * 0.006f, rr, mid - bandH / 2 - w * 0.006f, Chrome.GOLD);
            ui.rect(c, l, mid + bandH / 2 + w * 0.006f, rr, mid + bandH / 2 + w * 0.006f + Math.max(1f, w * 0.004f), Chrome.GOLD);
            // Suit shape on a paper medallion at the centre of the band.
            float mr = w * 0.055f;
            p.setColor(Chrome.PAPER);
            c.drawCircle(x + w / 2, mid, mr, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(1f, w * 0.008f));
            p.setColor(ink);
            c.drawCircle(x + w / 2, mid, mr, p);
            p.setStyle(Paint.Style.FILL);
            suitGlyph(c, p, s, x + w / 2, mid, mr * 0.6f, ink);
            // Paper notches behind the two indices.
            notch(ui, c, ink, x, y, w, h, l, t, sm);
            c.save();
            c.rotate(180, x + w / 2, y + h / 2);
            notch(ui, c, ink, x, y, w, h, l, t, sm);
            c.restore();
        }

        // The index of a narrow court card: a larger letter with the suit under it, in a bigger paper notch.
        private static void smallCourtIndex(Ui ui, Canvas c, int s, int k, int ink, float x, float y, float w, float h) {
            float cx = x + w * 0.185f, size = w * 0.23f;
            Paint p = ui.p;
            p.setTextScaleX(1f);
            ui.text(c, RANK[k], cx, y + h * 0.05f + size * 0.8f, size, ink, Chrome.SLAB, Paint.Align.CENTER);
            suitGlyph(c, p, s, cx, y + h * 0.05f + size * 1.3f, w * 0.06f, ink);
        }

        private static void notch(Ui ui, Canvas c, int ink, float x, float y, float w, float h, float l, float t, boolean sm) {
            float nr = x + w * (sm ? 0.30f : 0.235f), nb = y + h * (sm ? 0.33f : 0.278f);
            ui.rect(c, l - w * 0.02f, t - w * 0.02f, nr, nb, Chrome.PAPER);
            Paint p = ui.p;
            p.setStyle(Paint.Style.STROKE);
            p.setColor(ink);
            p.setStrokeWidth(Math.max(1f, w * 0.011f));
            float hw = p.getStrokeWidth() / 2;
            c.drawLine(l, nb, nr + hw, nb, p);
            c.drawLine(nr, t, nr, nb + hw, p);
            p.setStyle(Paint.Style.FILL);
        }

        // Without the court picture: a framed panel with the suit emblem and a large letter.
        private static void courtFallback(Ui ui, Canvas c, int s, int ink, float x, float y, float w, float h) {
            Paint p = ui.p;
            p.setStyle(Paint.Style.STROKE);
            p.setColor(ink);
            p.setStrokeWidth(Math.max(1f, w * 0.011f));
            c.drawRect(x + w * 0.25f, y + h * 0.18f, x + w * 0.75f, y + h * 0.82f, p);
            p.setStyle(Paint.Style.FILL);
            Bitmap em = pick(PIP + s * 3, PIP_D, w * 0.4f);
            if (em != null) fit(c, em, x + w * 0.3f, y + h * 0.3f, x + w * 0.7f, y + h * 0.7f, false);
            else ui.suit(c, s, x + w / 2, y + h / 2, w * 0.15f, ink);
        }

        // Draws a picture inside the box, keeping its shape (or stretched to the box when fill is set).
        private static void fit(Canvas c, Bitmap m, float l, float t, float r, float b, boolean fill) {
            float bw = r - l, bh = b - t;
            if (!fill && m.getWidth() * bh != m.getHeight() * bw) {
                float sc = Math.min(bw / m.getWidth(), bh / m.getHeight());
                float dw = m.getWidth() * sc, dh = m.getHeight() * sc;
                l += (bw - dw) / 2; t += (bh - dh) / 2; r = l + dw; b = t + dh;
            }
            dst.set(l, t, r, b);
            c.drawBitmap(m, null, dst, bp);
        }

        // The old back, in case the picture is missing.
        private static void oldBack(Ui ui, Canvas c, float x, float y, float w, float h, float r) {
            Paint p = ui.p;
            p.setStyle(Paint.Style.FILL);
            p.setColor(Brand.PURPLE);
            c.drawRoundRect(x, y, x + w, y + h, r, r, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(w * 0.03f);
            p.setColor(Brand.YELLOW);
            c.drawRoundRect(x + w * .07f, y + w * .07f, x + w * .93f, y + h - w * .07f, r, r, p);
            p.setStyle(Paint.Style.FILL);
            ui.text(c, "ΛΧΑ", x + w / 2, y + h / 2 + w * 0.12f, w * 0.34f, Brand.PAPER, Brand.BLOCK, Paint.Align.CENTER);
        }
    }
}
