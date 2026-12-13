package com.fireframe.home;

import android.graphics.*;
import android.view.KeyEvent;
import java.util.ArrayList;
import java.util.Random;

// Calendario Azteca on the TV: the rules are in AztecLogic, this is the remote and the table.
// The table is drawn as a carved sun stone: a rim of fire serpent teeth, a ring of day signs, a band for each oval of
// cards with a socket under every place, and rays inside. The stone is warm basalt on purpose: the card backs are
// purple and the faces cream, and both have to stand out from it. It is painted once into a bitmap.
final class AztecCalendar implements Games.Game {
    static final int STONE = 0xff24150e, STONE2 = 0xff33201a, STONE3 = 0xff45301f, GROOVE = 0xff120a06,
        MARIGOLD = 0xffe9a820, TURQ = 0xff1fa9a0, TERRA = 0xffd0502e, BONE = 0xffefe6d2;
    static final int[] ZONE = {MARIGOLD, TURQ, TERRA, TERRA};
    static final float FLIP = 380, FADE = 260, SLIDE = 520;

    final int players;
    final AztecLogic g;
    private Bitmap backdrop;
    private final Paint p2 = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rf = new RectF();
    private long flipAt = -100000, moveAt = -100000, animUntil;
    private boolean flipped;
    private final ArrayList<int[]> slides = new ArrayList<>(); // the refill that just happened: {fromRing, fromIdx, toRing, toIdx, card}
    private final ArrayList<int[]> gone = new ArrayList<>();    // cards that were just cleared: {ring, idx, card}

    AztecCalendar(int players, Random rng) {
        this.players = players;
        g = new AztecLogic(rng);
    }

    // ---------------------------------------------------------------- the remote

    public boolean key(int k, long now) {
        switch (g.phase) {
            case AztecLogic.PICK:
                if (k == KeyEvent.KEYCODE_DPAD_LEFT) { g.move(-1, 0); return true; }
                if (k == KeyEvent.KEYCODE_DPAD_RIGHT) { g.move(1, 0); return true; }
                if (k == KeyEvent.KEYCODE_DPAD_UP) { g.move(0, -1); return true; }
                if (k == KeyEvent.KEYCODE_DPAD_DOWN) { g.move(0, 1); return true; }
                if (Games.ok(k)) return g.pick();
                return false;
            case AztecLogic.CALL:
                if (k == KeyEvent.KEYCODE_DPAD_LEFT || k == KeyEvent.KEYCODE_DPAD_RIGHT) {
                    g.call(k == KeyEvent.KEYCODE_DPAD_LEFT ? AztecLogic.RED : AztecLogic.BLACK);
                    flipAt = now;
                    animUntil = now + (long) FLIP + 40;
                    android.util.Log.i("FFAztec", "call phase " + g.phase + " table " + g.cardsOnTable() + " turn " + g.turn);
                    return true;
                }
                if (k == KeyEvent.KEYCODE_DPAD_UP || k == KeyEvent.KEYCODE_DPAD_DOWN) { g.cancel(); return true; }
                return false;
            default:
                if (!Games.ok(k)) return false;
                if (now - flipAt < FLIP) return true; // let the card finish turning
                gone.clear();
                if (g.phase == AztecLogic.WRONG && !g.lastCard)
                    for (int r = 0; r < AztecLogic.RINGS; r++) for (int i = 0; i < AztecLogic.COUNT[r]; i++)
                        if (g.card[r][i] >= 0 && g.open[r][i]) gone.add(new int[] {r, i, g.card[r][i]});
                g.next();
                android.util.Log.i("FFAztec", "phase " + g.phase + " table " + g.cardsOnTable() + " turn " + g.turn);
                slides.clear();
                slides.addAll(g.moves);
                if (!gone.isEmpty() || !slides.isEmpty()) {
                    moveAt = now + (long) FADE;
                    animUntil = moveAt + (long) SLIDE + 12L * slides.size();
                    flipAt = -100000;
                }
                flipped = false;
                return true;
        }
    }

    public boolean animating(long now) { return g.phase <= AztecLogic.CALL || now < animUntil; }

    public String hint() {
        switch (g.phase) {
            case AztecLogic.PICK: return "ARROWS  MOVE      OK  PICK THE CARD";
            case AztecLogic.CALL: return "LEFT  RED      RIGHT  BLACK      UP  BACK";
            case AztecLogic.OVER: return "OK  PLAY AGAIN";
            default: return "OK  CONTINUE";
        }
    }

    int player() { return g.turn % players; }

    // ---------------------------------------------------------------- drawing

    public void draw(Canvas c, Ui ui, long now) {
        if (backdrop == null) backdrop = paintStone(ui);
        c.drawBitmap(backdrop, 0, 0, null);
        Chrome.header(c, ui, "CALENDARIO AZTECA", Games.who(player()));

        boolean turning = (g.phase == AztecLogic.RIGHT || g.phase == AztecLogic.WRONG || g.phase == AztecLogic.OVER) && now - flipAt < FLIP;
        boolean sliding = !slides.isEmpty() && now >= moveAt && now < moveAt + SLIDE + 12L * slides.size();
        boolean waiting = now < moveAt; // the cleared cards are fading before the others slide in

        // the cards that were just cleared fade away
        if (!gone.isEmpty() && now - (moveAt - (long) FADE) < FADE) {
            float a = 1 - (now - (moveAt - (long) FADE)) / FADE;
            for (int[] gd : gone) card(c, ui, gd[2], gd[0], gd[1], true, 1, -5, a, 0, 0);
        }

        for (int r = AztecLogic.RINGS - 1; r >= 0; r--) {
            for (int i = 0; i < AztecLogic.COUNT[r]; i++) {
                int cd = g.card[r][i];
                if (cd < 0) continue;
                boolean cur = r == g.ring && i == g.idx && g.phase <= AztecLogic.CALL;
                boolean shown = g.phase >= AztecLogic.RIGHT && r == g.shownRing && i == g.shownIdx;
                if (cur || shown) continue; // drawn last, on top
                if (waiting || sliding) {
                    int[] mv = null;
                    for (int[] m : slides) if (m[2] == r && m[3] == i) { mv = m; break; }
                    if (mv != null) {
                        if (waiting) continue;
                        int n = slides.indexOf(mv);
                        float u = ease((now - moveAt - 12L * n) / SLIDE);
                        float fx = AztecLogic.POS[mv[0]][mv[1]][0], fy = AztecLogic.POS[mv[0]][mv[1]][1];
                        float tx = AztecLogic.POS[r][i][0], ty = AztecLogic.POS[r][i][1];
                        card(c, ui, cd, r, i, false, 1, -14 * (float) Math.sin(Math.PI * u), 1, (fx + (tx - fx) * u - tx) * AztecLogic.AX, (fy + (ty - fy) * u - ty) * AztecLogic.AY);
                        continue;
                    }
                }
                card(c, ui, cd, r, i, g.open[r][i], 1, g.open[r][i] ? -5 : 0, 1, 0, 0);
            }
        }

        if (g.phase <= AztecLogic.CALL && g.card[g.ring][g.idx] >= 0) {
            // the card under the cursor: lifted, bigger, with a pulsing light in the colour of its zone
            float pulse = .5f + .5f * (float) Math.sin(now / 160.0);
            int zc = ZONE[g.ring];
            float s = g.phase == AztecLogic.CALL ? 1.9f : 1.45f;
            float x = AztecLogic.CX + AztecLogic.POS[g.ring][g.idx][0] * AztecLogic.AX, y = AztecLogic.CY + AztecLogic.POS[g.ring][g.idx][1] * AztecLogic.AY;
            float w = AztecLogic.CW[g.ring] * s, h = AztecLogic.CH[g.ring] * s;
            for (int k = 3; k >= 1; k--) {
                p2.setStyle(Paint.Style.STROKE);
                p2.setStrokeWidth(5 + k * 5);
                p2.setColor(alpha(zc, (.10f + .10f * pulse) / k * 1.6f));
                rf.set(x - w / 2 - k * 4, y - h / 2 - k * 4, x + w / 2 + k * 4, y + h / 2 + k * 4);
                c.drawRoundRect(rf, 10, 10, p2);
            }
            card(c, ui, g.card[g.ring][g.idx], g.ring, g.idx, false, s, -8, 1, 0, 0, true);
            p2.setStyle(Paint.Style.STROKE);
            p2.setStrokeWidth(4);
            p2.setColor(alpha(zc, .7f + .3f * pulse));
            rf.set(x - w / 2 - 2, y - h / 2 - 10, x + w / 2 + 2, y + h / 2 - 6);
            c.drawRoundRect(rf, 9, 9, p2);
            p2.setStyle(Paint.Style.FILL);
        }

        if (g.phase >= AztecLogic.RIGHT && g.card[g.shownRing][g.shownIdx] >= 0) {
            float u = Math.min(1, (now - flipAt) / FLIP);
            if (u < 1) {
                float sx = (float) Math.abs(Math.cos(Math.PI * u));
                boolean face = u >= .5f;
                float pop = 1.9f - .9f * ease(u);
                if (g.phase == AztecLogic.RIGHT) pop = 1.9f - .9f * ease(u);
                cardScaledX(c, ui, g.card[g.shownRing][g.shownIdx], g.shownRing, g.shownIdx, face, pop, sx);
            } else if (g.phase == AztecLogic.RIGHT) {
                card(c, ui, g.card[g.shownRing][g.shownIdx], g.shownRing, g.shownIdx, true, 1.25f, -8, 1, 0, 0, true);
                float x = AztecLogic.CX + AztecLogic.POS[g.shownRing][g.shownIdx][0] * AztecLogic.AX, y = AztecLogic.CY + AztecLogic.POS[g.shownRing][g.shownIdx][1] * AztecLogic.AY;
                p2.setStyle(Paint.Style.STROKE); p2.setStrokeWidth(4); p2.setColor(TURQ);
                float w = AztecLogic.CW[g.shownRing] * 1.25f, h = AztecLogic.CH[g.shownRing] * 1.25f;
                rf.set(x - w / 2 - 3, y - h / 2 - 11, x + w / 2 + 3, y + h / 2 - 5);
                c.drawRoundRect(rf, 9, 9, p2);
                p2.setStyle(Paint.Style.FILL);
            }
        }

        hud(c, ui, now, turning);
    }

    private static float ease(float x) { x = Math.max(0, Math.min(1, x)); return x * x * (3 - 2 * x); }
    private static int alpha(int col, float a) { return (col & 0xffffff) | ((int) (Math.max(0, Math.min(1, a)) * 255) << 24); }

    // One card at its place on a ring, with an optional offset, lift, scale and fade.
    // The turn of a card at a place on a ring, in degrees: its top edge points at the middle of the oval. The middle
    // row stays upright. dx and dy are the offset while it slides.
    static float turn(int r, int i, float dx, float dy) {
        if (r == 0) return 0;
        float px = AztecLogic.POS[r][i][0] * AztecLogic.AX + dx, py = AztecLogic.POS[r][i][1] * AztecLogic.AY + dy;
        return (float) Math.toDegrees(Math.atan2(-px, py));
    }

    private void card(Canvas c, Ui ui, int cd, int r, int i, boolean up, float s, float lift, float a, float dx, float dy) {
        card(c, ui, cd, r, i, up, s, lift, a, dx, dy, false);
    }

    private void card(Canvas c, Ui ui, int cd, int r, int i, boolean up, float s, float lift, float a, float dx, float dy, boolean flat) {
        float x = AztecLogic.CX + AztecLogic.POS[r][i][0] * AztecLogic.AX + dx, y = AztecLogic.CY + AztecLogic.POS[r][i][1] * AztecLogic.AY + dy + lift;
        float w = AztecLogic.CW[r] * s, h = AztecLogic.CH[r] * s;
        float ang = flat ? 0 : turn(r, i, dx, dy);
        if (lift != 0 || s > 1) {
            p2.setStyle(Paint.Style.FILL);
            p2.setColor(alpha(0xff000000, .45f * a));
            rf.set(x - w / 2 + 4, y - h / 2 + 7 - lift, x + w / 2 + 4, y + h / 2 + 7 - lift);
            c.save();
            c.rotate(ang, x + 4, y + 7 - lift);
            c.drawRoundRect(rf, 7, 7, p2);
            c.restore();
        }
        if (a < 1) { c.saveLayerAlpha(x - h, y - h, x + h, y + h, (int) (a * 255)); }
        c.save();
        c.rotate(ang, x, y);
        Cards.draw(ui, c, cd, x - w / 2, y - h / 2, w, h, up);
        c.restore();
        if (a < 1) c.restore();
    }

    private void cardScaledX(Canvas c, Ui ui, int cd, int r, int i, boolean up, float s, float sx) {
        float x = AztecLogic.CX + AztecLogic.POS[r][i][0] * AztecLogic.AX, y = AztecLogic.CY + AztecLogic.POS[r][i][1] * AztecLogic.AY - 8;
        float w = AztecLogic.CW[r] * s, h = AztecLogic.CH[r] * s;
        p2.setStyle(Paint.Style.FILL);
        p2.setColor(0x73000000);
        rf.set(x - w / 2 * sx + 5, y - h / 2 + 12, x + w / 2 * sx + 5, y + h / 2 + 12);
        c.drawRoundRect(rf, 8, 8, p2);
        c.save();
        c.translate(x, y);
        c.scale(Math.max(.03f, sx), 1);
        Cards.draw(ui, c, cd, -w / 2, -h / 2, w, h, up);
        c.restore();
    }

    // ---------------------------------------------------------------- the plaques over the stone

    private void plaque(Canvas c, float l, float t, float r, float b, int edge) {
        p2.setStyle(Paint.Style.FILL);
        p2.setColor(0x99000000);
        rf.set(l + 6, t + 8, r + 6, b + 8);
        c.drawRoundRect(rf, 8, 8, p2);
        p2.setColor(0xf0170d08);
        rf.set(l, t, r, b);
        c.drawRoundRect(rf, 8, 8, p2);
        p2.setStyle(Paint.Style.STROKE);
        p2.setStrokeWidth(3);
        p2.setColor(edge);
        rf.set(l + 5, t + 5, r - 5, b - 5);
        c.drawRoundRect(rf, 5, 5, p2);
        p2.setStyle(Paint.Style.FILL);
    }

    private void hud(Canvas c, Ui ui, long now, boolean turning) {
        // what is on the table, top left
        plaque(c, 104, 186, 372, 306, MARIGOLD);
        ui.caps(c, "ON THE TABLE", 130, 224, 20, BONE, 4, Paint.Align.LEFT);
        ui.text(c, String.valueOf(g.cardsOnTable()), 130, 282, 62, MARIGOLD, Chrome.SLAB, Paint.Align.LEFT);
        ui.caps(c, g.faceUp() + " FACE UP", 358, 282, 20, BONE, 3, Paint.Align.RIGHT);

        // what each ring is worth, top right
        plaque(c, 1480, 186, 1816, 330, MARIGOLD);
        legend(c, ui, 1512, 232, MARIGOLD, 1, 0, "MIDDLE");
        legend(c, ui, 1512, 266, TURQ, 0, 2, "NEXT RING");
        legend(c, ui, 1512, 300, TERRA, 0, 1, "OUTER RINGS");

        // the line at the top of the table
        String top = null;
        int col = BONE;
        switch (g.phase) {
            case AztecLogic.PICK:
                top = g.recycled ? "THE MIDDLE ROW IS DEALT AGAIN" : g.cleared ? "TABLE CLEARED. DEALT AGAIN" : g.finalRound() ? (g.faceDown() == 1 ? "THE LAST CARD. MISS IT AND IT ENDS" : "THE LAST SIX. MISS THE LAST TO END") : "PICK ANY CARD";
                break;
            case AztecLogic.CALL: top = "RED OR BLACK?"; col = MARIGOLD; break;
            case AztecLogic.RIGHT: if (!turning) { top = "RIGHT. THE CARD STAYS UP"; col = TURQ; } break;
            default: break;
        }
        if (top != null) {
            float half = Math.max(250, ui.width(top, 34, Chrome.SLAB) / 2 + 40);
            plaque(c, 960 - half, 184, 960 + half, 246, col);
            ui.text(c, top, Ui.W / 2f, 228, 34, col, Chrome.SLAB, Paint.Align.CENTER);
        }

        if (g.phase == AztecLogic.CALL) {
            call(c, ui, 104, 842, "LEFT", "RED", 0xffd23a35, BONE);
            call(c, ui, 1548, 842, "RIGHT", "BLACK", 0xff15110f, BONE);
        }

        if ((g.phase == AztecLogic.WRONG || g.phase == AztecLogic.OVER) && !turning) result(c, ui);
    }

    private void legend(Canvas c, Ui ui, float x, float y, int col, int shots, int sips, String name) {
        p2.setStyle(Paint.Style.FILL);
        p2.setColor(col);
        rf.set(x - 6, y - 22, x + 10, y - 6);
        c.drawRoundRect(rf, 3, 3, p2);
        ui.caps(c, name, x + 26, y - 5, 16, BONE, 3, Paint.Align.LEFT);
        String v = shots > 0 ? "1 SHOT" : sips + (sips == 1 ? " SIP" : " SIPS");
        ui.text(c, v, 1792, y - 3, 24, col, Chrome.SLAB, Paint.Align.RIGHT);
    }

    private void call(Canvas c, Ui ui, float l, float t, String key, String name, int fill, int ink) {
        plaque(c, l, t, l + 268, t + 88, ink);
        p2.setStyle(Paint.Style.FILL);
        p2.setColor(fill);
        rf.set(l + 12, t + 12, l + 256, t + 76);
        c.drawRoundRect(rf, 5, 5, p2);
        ui.text(c, name, l + 134, t + 60, 44, ink, Chrome.SLAB, Paint.Align.CENTER);
        ui.caps(c, key, l + 134, t - 8, 18, BONE, 4, Paint.Align.CENTER);
    }

    // The big plaque over the middle of the table after a miss.
    private void result(Canvas c, Ui ui) {
        boolean over = g.phase == AztecLogic.OVER;
        float l = 400, t = 340, r = 1520, b = 820;
        plaque(c, l, t, r, b, over ? MARIGOLD : TERRA);
        // the card that was missed, face up
        float cw = 210, ch = 294, cx = l + 56, cy = t + 84;
        p2.setStyle(Paint.Style.FILL);
        p2.setColor(0x80000000);
        rf.set(cx + 8, cy + 10, cx + cw + 8, cy + ch + 10);
        c.drawRoundRect(rf, 9, 9, p2);
        Cards.draw(ui, c, g.card[g.shownRing][g.shownIdx], cx, cy, cw, ch, true);
        ui.caps(c, g.shownRing == 0 ? "THE MIDDLE" : g.shownRing == 1 ? "SECOND RING" : "OUTSIDE", cx + cw / 2, cy + ch + 40, 18, ZONE[g.shownRing], 4, Paint.Align.CENTER);

        float x = cx + cw + 60;
        ui.text(c, over ? "GAME OVER" : "WRONG", x, 450, 86, over ? MARIGOLD : TERRA, Chrome.SLAB, Paint.Align.LEFT);
        ui.caps(c, Games.who(player()) + " DRINKS", x, 510, 30, BONE, 6, Paint.Align.LEFT);
        // the bill: a glass for every shot and a drop for every sip
        float ix = x + 24;
        for (int k = 0; k < g.shots; k++) { shot(c, ix, 600, 54, MARIGOLD); ix += 70; }
        for (int k = 0; k < g.sips; k++) { drop(c, ix + 8, 600, 40, TURQ); ix += 52; }
        ui.text(c, g.owedText(), x, 730, 54, BONE, Chrome.SLAB, Paint.Align.LEFT);
        ui.caps(c, over ? "PRESS OK TO PLAY AGAIN" : "PRESS OK TO CLEAR THE TABLE", x, 785, 20, MARIGOLD, 5, Paint.Align.LEFT);
    }

    // a shot glass, centred on x with its base at y
    private void shot(Canvas c, float x, float y, float s, int col) {
        path.reset();
        path.moveTo(x - s * .36f, y - s * .95f); path.lineTo(x + s * .36f, y - s * .95f);
        path.lineTo(x + s * .26f, y); path.lineTo(x - s * .26f, y); path.close();
        p2.setStyle(Paint.Style.FILL);
        p2.setColor(0xff0b0604);
        c.save(); c.translate(3, 3); c.drawPath(path, p2); c.restore();
        p2.setColor(BONE);
        c.drawPath(path, p2);
        path.reset();
        path.moveTo(x - s * .31f, y - s * .62f); path.lineTo(x + s * .31f, y - s * .62f);
        path.lineTo(x + s * .24f, y - s * .06f); path.lineTo(x - s * .24f, y - s * .06f); path.close();
        p2.setColor(col);
        c.drawPath(path, p2);
    }

    // a drop, centred on x with its point up
    private void drop(Canvas c, float x, float y, float s, int col) {
        path.reset();
        path.moveTo(x, y - s);
        path.cubicTo(x + s * .15f, y - s * .62f, x + s * .5f, y - s * .38f, x + s * .5f, y - s * .14f);
        path.cubicTo(x + s * .5f, y + s * .12f, x + s * .27f, y + s * .3f, x, y + s * .3f);
        path.cubicTo(x - s * .27f, y + s * .3f, x - s * .5f, y + s * .12f, x - s * .5f, y - s * .14f);
        path.cubicTo(x - s * .5f, y - s * .38f, x - s * .15f, y - s * .62f, x, y - s);
        path.close();
        p2.setStyle(Paint.Style.FILL);
        p2.setColor(0xff0b0604);
        c.save(); c.translate(3, 3); c.drawPath(path, p2); c.restore();
        p2.setColor(col);
        c.drawPath(path, p2);
    }

    // ---------------------------------------------------------------- the stone, painted once

    private Bitmap paintStone(Ui ui) {
        Bitmap bm = Bitmap.createBitmap(Ui.W, Ui.H, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bm);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Path pa = new Path();
        float cx = AztecLogic.CX, cy = AztecLogic.CY;
        // basalt with a grain
        c.drawColor(STONE);
        Random rnd = new Random(11);
        for (int i = 0; i < 9000; i++) {
            p.setColor(rnd.nextBoolean() ? 0x16000000 : 0x10ffd9a0);
            c.drawCircle(rnd.nextFloat() * Ui.W, rnd.nextFloat() * Ui.H, .8f + rnd.nextFloat() * 1.6f, p);
        }
        floorTiles(c, p, 84);
        rosette(c, p, 130, 936, 62);
        rosette(c, p, 1790, 936, 62);
        rosette(c, p, 130, 216, 0);   // size 0 draws nothing, the top corners belong to the plaques
        sarape(c, p, 0, 12);
        sarape(c, p, Ui.H - 12, 12);
        // the disc of the stone
        p.setStyle(Paint.Style.FILL);
        p.setColor(STONE2);
        c.drawOval(cx - 868, cy - 376, cx + 868, cy + 376, p);
        for (int i = 0; i < 5000; i++) {
            float ang = rnd.nextFloat() * 6.2832f, rr = (float) Math.sqrt(rnd.nextFloat());
            p.setColor(rnd.nextBoolean() ? 0x14000000 : 0x0cffd9a0);
            c.drawCircle(cx + 860 * rr * (float) Math.cos(ang), cy + 368 * rr * (float) Math.sin(ang), .8f + rnd.nextFloat() * 1.6f, p);
        }
        // rim: a wine red band with a row of papel picado pennants pointing in, in the colours of the fiesta
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(30);
        p.setColor(0xff4a0f1c);
        c.drawOval(cx - 855, cy - 364, cx + 855, cy + 364, p);
        pa.reset();
        pa.addOval(cx - 855, cy - 364, cx + 855, cy + 364, Path.Direction.CW);
        android.graphics.PathMeasure pm = new android.graphics.PathMeasure(pa, true);
        float len = pm.getLength();
        int flags = Math.round(len / 25f);
        float[] pos = new float[2], tan = new float[2];
        int[] fiesta = {0xfff08a1c, 0xffc2185b, 0xff1fa9a0, 0xff1b8a4b, 0xffefe6d2, 0xffe9a820};
        Path flag = new Path();
        p.setStyle(Paint.Style.FILL);
        for (int k = 0; k < flags; k++) {
            pm.getPosTan(len * k / flags, pos, tan);
            float nx = -tan[1], ny = tan[0];           // pointing in
            float bx = pos[0] - nx * 11, by = pos[1] - ny * 11, hw = 9.5f;
            flag.reset();
            flag.moveTo(bx - tan[0] * hw, by - tan[1] * hw);
            flag.lineTo(bx + tan[0] * hw, by + tan[1] * hw);
            flag.lineTo(pos[0] + nx * 11, pos[1] + ny * 11);
            flag.close();
            p.setColor(fiesta[k % fiesta.length]);
            c.drawPath(flag, p);
            // the little cut in each flag, like papel picado
            p.setColor(0xff4a0f1c);
            c.drawCircle(pos[0] - nx * 4, pos[1] - ny * 4, 2f, p);
        }
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(3);
        p.setColor(MARIGOLD);
        c.drawOval(cx - 871, cy - 379, cx + 871, cy + 379, p);
        c.drawOval(cx - 839, cy - 349, cx + 839, cy + 349, p);

        // the ring of twenty day signs, set into the rim
        for (int i = 0; i < 20; i++) {
            double t = -Math.PI / 2 + 2 * Math.PI * (i + .5) / 20;
            float x = cx + 855 * (float) Math.cos(t), y = cy + 364 * (float) Math.sin(t);
            glyph(c, p, pa, x, y, i);
        }

        // the bands under each oval of cards, with the colour of their worth on both edges
        for (int r = 1; r < AztecLogic.RINGS; r++) {
            float hx = AztecLogic.RX[r] * AztecLogic.AX, hy = AztecLogic.RY[r] * AztecLogic.AY, wd = AztecLogic.CH[r] + 14;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(wd);
            p.setColor(STONE3);
            c.drawOval(cx - hx, cy - hy, cx + hx, cy + hy, p);
            p.setStrokeWidth(2.5f);
            p.setColor(alpha(ZONE[r], .8f));
            c.drawOval(cx - hx - wd / 2, cy - hy - wd / 2, cx + hx + wd / 2, cy + hy + wd / 2, p);
            c.drawOval(cx - hx + wd / 2, cy - hy + wd / 2, cx + hx - wd / 2, cy + hy - wd / 2, p);
        }
        // the middle: a sunburst behind the row
        float ix = AztecLogic.RX[1] * AztecLogic.AX - 50, iy = AztecLogic.RY[1] * AztecLogic.AY - 50;
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xff2b1a12);
        c.drawOval(cx - ix, cy - iy, cx + ix, cy + iy, p);
        for (int i = 0; i < 24; i++) {
            double a0 = 2 * Math.PI * i / 24, a1 = 2 * Math.PI * (i + .5) / 24;
            pa.reset();
            pa.moveTo(cx, cy);
            pa.lineTo(cx + ix * 1.6f * (float) Math.cos(a0), cy + iy * 1.6f * (float) Math.sin(a0));
            pa.lineTo(cx + ix * 1.6f * (float) Math.cos(a1), cy + iy * 1.6f * (float) Math.sin(a1));
            pa.close();
            c.save();
            c.clipRect(cx - ix, cy - iy, cx + ix, cy + iy);
            p.setColor(i % 2 == 0 ? 0x30e9a820 : 0x181fa9a0);
            c.drawPath(pa, p);
            c.restore();
        }
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(3);
        p.setColor(alpha(MARIGOLD, .85f));
        c.drawOval(cx - ix, cy - iy, cx + ix, cy + iy, p);
        // a cempasuchil flower at each of the four directions of the stone
        marigold(c, p, cx, cy - 338, 17);
        marigold(c, p, cx, cy + 338, 17);
        marigold(c, p, cx - 836, cy, 17);
        marigold(c, p, cx + 836, cy, 17);

        // a socket under every place
        for (int r = 0; r < AztecLogic.RINGS; r++) {
            for (int i = 0; i < AztecLogic.COUNT[r]; i++) {
                float x = cx + AztecLogic.POS[r][i][0] * AztecLogic.AX, y = cy + AztecLogic.POS[r][i][1] * AztecLogic.AY;
                float w = AztecLogic.CW[r] + 8, h = AztecLogic.CH[r] + 8;
                p.setStyle(Paint.Style.FILL);
                p.setColor(GROOVE);
                c.save();
                c.rotate(turn(r, i, 0, 0), x, y);
                rf.set(x - w / 2, y - h / 2, x + w / 2, y + h / 2);
                c.drawRoundRect(rf, 7, 7, p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(2);
                p.setColor(alpha(ZONE[r], .55f));
                rf.set(x - w / 2 + 1, y - h / 2 + 1, x + w / 2 - 1, y + h / 2 - 1);
                c.drawRoundRect(rf, 7, 7, p);
                p.setColor(0x26ffe3b0);
                c.drawLine(x - w / 2 + 6, y + h / 2 + 1.5f, x + w / 2 - 6, y + h / 2 + 1.5f, p);
                c.restore();
            }
        }
        return bm;
    }

    // Talavera tiles over the whole room, kept dark and low so only the stone and the cards stand out.
    private void floorTiles(Canvas c, Paint p, int tile) {
        for (int j = 0; j * tile < Ui.H; j++) for (int i = 0; i * tile < Ui.W; i++) {
            float x = i * tile, y = j * tile, mx = x + tile / 2f, my = y + tile / 2f;
            boolean even = (i + j) % 2 == 0;
            p.setStyle(Paint.Style.FILL);
            if (even) {
                p.setColor(0x302b5da8);
                for (int k = 0; k < 4; k++) {
                    double a = k * Math.PI / 2 + Math.PI / 4;
                    c.drawCircle(mx + (float) Math.cos(a) * 13, my + (float) Math.sin(a) * 13, 11, p);
                }
                p.setColor(0x401fa9a0);
                c.drawCircle(mx, my, 9, p);
                p.setColor(0x50d0502e);
                c.drawCircle(mx, my, 3.5f, p);
            } else {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(2.4f);
                p.setColor(0x38e9a820);
                Path d = new Path();
                d.moveTo(mx, my - 19); d.lineTo(mx + 19, my); d.lineTo(mx, my + 19); d.lineTo(mx - 19, my); d.close();
                c.drawPath(d, p);
                p.setStyle(Paint.Style.FILL);
                p.setColor(0x302b5da8);
                for (int k = 0; k < 4; k++) c.drawCircle(mx + (k < 2 ? -1 : 1) * 24, my + (k % 2 == 0 ? -1 : 1) * 24, 4, p);
            }
            // the quarter circles in the corners join into flowers where four tiles meet
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2.2f);
            p.setColor(0x242b5da8);
            rf.set(x - 16, y - 16, x + 16, y + 16);
            c.drawArc(rf, 0, 90, false, p);
            rf.set(x + tile - 16, y - 16, x + tile + 16, y + 16);
            c.drawArc(rf, 90, 90, false, p);
            // grout
            p.setColor(0x40000000);
            p.setStrokeWidth(1.6f);
            c.drawLine(x, y, x + tile, y, p);
            c.drawLine(x, y, x, y + tile, p);
        }
        p.setStyle(Paint.Style.FILL);
    }

    // One big tile in a corner: cobalt with a cream eight pointed star, in a ruled frame.
    private void rosette(Canvas c, Paint p, float x, float y, float s) {
        if (s <= 0) return;
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xff0b0604);
        rf.set(x - s + 5, y - s + 7, x + s + 5, y + s + 7);
        c.drawRoundRect(rf, 6, 6, p);
        p.setColor(0xff173564);
        rf.set(x - s, y - s, x + s, y + s);
        c.drawRoundRect(rf, 6, 6, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(3);
        p.setColor(0xffe8dcc3);
        rf.set(x - s + 5, y - s + 5, x + s - 5, y + s - 5);
        c.drawRoundRect(rf, 4, 4, p);
        p.setStrokeWidth(2);
        p.setColor(TURQ);
        rf.set(x - s + 11, y - s + 11, x + s - 11, y + s - 11);
        c.drawRect(rf, p);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xffe8dcc3);
        for (int k = 0; k < 2; k++) {
            c.save();
            c.rotate(k * 45, x, y);
            rf.set(x - s * .5f, y - s * .5f, x + s * .5f, y + s * .5f);
            c.drawRect(rf, p);
            c.restore();
        }
        p.setColor(0xff173564);
        c.drawCircle(x, y, s * .26f, p);
        p.setColor(TERRA);
        c.drawCircle(x, y, s * .15f, p);
        p.setColor(MARIGOLD);
        for (int k = 0; k < 8; k++) {
            double a = k * Math.PI / 4;
            c.drawCircle(x + (float) Math.cos(a) * s * .72f, y + (float) Math.sin(a) * s * .72f, s * .06f, p);
        }
    }

    // A cempasuchil flower seen from above: two rings of petals round a dark heart.
    private void marigold(Canvas c, Paint p, float x, float y, float r) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xff0b0604);
        c.drawCircle(x + 2, y + 3, r + 2, p);
        for (int ring = 0; ring < 2; ring++) {
            int n = ring == 0 ? 14 : 9;
            float d = ring == 0 ? r * .62f : r * .34f, pw = ring == 0 ? r * .5f : r * .34f, ph = ring == 0 ? r * .3f : r * .2f;
            for (int k = 0; k < n; k++) {
                c.save();
                c.rotate(360f * k / n + (ring == 0 ? 0 : 12), x, y);
                p.setColor(ring == 0 ? (k % 2 == 0 ? 0xfff08a1c : 0xffffb02e) : 0xffd9620f);
                rf.set(x + d - pw / 2, y - ph, x + d + pw / 2, y + ph);
                c.drawOval(rf, p);
                c.restore();
            }
        }
        p.setColor(0xff8a2a0a);
        c.drawCircle(x, y, r * .16f, p);
    }

    // A sarape stripe across the whole width: green, white, red, marigold, turquoise.
    private void sarape(Canvas c, Paint p, float y, float h) {
        int[] col = {0xff1b8a4b, 0xffefe6d2, 0xffc41e3a, 0xfff08a1c, 0xff1fa9a0};
        p.setStyle(Paint.Style.FILL);
        float sh = h / col.length;
        for (int k = 0; k < col.length; k++) { p.setColor(col[k]); c.drawRect(0, y + k * sh, Ui.W, y + (k + 1) * sh, p); }
    }

    // A small carved day sign in a square cartouche. Twenty different simple glyphs, chosen by number.
    private void glyph(Canvas c, Paint p, Path pa, float x, float y, int n) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(GROOVE);
        rf.set(x - 15, y - 15, x + 15, y + 15);
        c.drawRoundRect(rf, 4, 4, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2.2f);
        p.setColor(alpha(MARIGOLD, .85f));
        rf.set(x - 14, y - 14, x + 14, y + 14);
        c.drawRoundRect(rf, 4, 4, p);
        p.setStrokeWidth(2.4f);
        p.setColor(n % 3 == 0 ? TURQ : n % 3 == 1 ? BONE : MARIGOLD);
        p.setStrokeCap(Paint.Cap.ROUND);
        switch (n % 10) {
            case 0: c.drawCircle(x, y, 7, p); c.drawCircle(x, y, 2, p); break;
            case 1: c.drawLine(x - 8, y, x + 8, y, p); c.drawLine(x, y - 8, x, y + 8, p); break;
            case 2: pa.reset(); pa.moveTo(x - 9, y + 6); pa.lineTo(x - 3, y - 6); pa.lineTo(x + 3, y + 6); pa.lineTo(x + 9, y - 6); c.drawPath(pa, p); break;
            case 3: for (int k = -1; k <= 1; k++) c.drawCircle(x + k * 7, y, 2, p); break;
            case 4: pa.reset(); pa.moveTo(x, y - 9); pa.lineTo(x + 8, y); pa.lineTo(x, y + 9); pa.lineTo(x - 8, y); pa.close(); c.drawPath(pa, p); break;
            case 5: rf.set(x - 8, y - 8, x + 8, y + 8); c.drawArc(rf, 30, 280, false, p); rf.set(x - 3, y - 3, x + 3, y + 3); c.drawArc(rf, 200, 250, false, p); break;
            case 6: pa.reset(); pa.moveTo(x - 9, y + 7); pa.lineTo(x, y - 8); pa.lineTo(x + 9, y + 7); pa.close(); c.drawPath(pa, p); break;
            case 7: c.drawLine(x - 7, y - 7, x + 7, y + 7, p); c.drawLine(x + 7, y - 7, x - 7, y + 7, p); break;
            case 8: for (int k = -1; k <= 1; k++) c.drawLine(x - 8, y + k * 6, x + 8, y + k * 6, p); break;
            default: c.drawCircle(x - 4, y - 3, 3, p); c.drawCircle(x + 4, y - 3, 3, p); c.drawLine(x - 7, y + 6, x + 7, y + 6, p); break;
        }
        p.setStrokeCap(Paint.Cap.BUTT);
    }
}
