package com.fireframe.home;

import android.graphics.*;
import android.util.Log;
import android.view.KeyEvent;
import java.util.Random;

// Fuck the DealerS on the TV. The rules are in DealersLogic. The guesser stands in front of the TV with their back to it,
// so everything secret (the card, the type of hint, the truth after a miss) is on this screen for the dealers only.
// A dealer holds the remote and keys in the bet and the guess the guesser says out loud.
final class Dealers implements Games.Game {
    private static final String[] TYPE = {"GREATER THAN", "LOWER THAN", "BETWEEN"};
    private static final String[] EXAMPLE = {"GREATER THAN 4", "LOWER THAN 9", "BETWEEN 3 AND 8"};
    private static final float FLY = 420f, TURN_MS = 3000f;
    private static final int RED = 0xffe4572e, DROP = 0xff1fa9a0;
    private static final float COL0 = 150, COLW = 124, DISPLAY_Y = 716, CW = 84, CH = 118, SLOT = 22;
    private static final float CARD_X = 255, CARD_Y = 292, CARD_W = 250, CARD_H = 350;

    private final DealersLogic g;
    private int sel = 7;
    private long phaseAt, turnAt, revealAt = -100000, flyAt = -100000, animUntil;
    private int flying = -1, loggedPhase = -1;
    private final Path pa = new Path();

    Dealers(int players, Random rng) { g = new DealersLogic(players, rng); }

    // ---------------------------------------------------------------- time

    // Everything that happens by itself: the turn around countdown and the 30 second clock on each guess.
    private void tick(long now) {
        if (g.phase == DealersLogic.TURN && now - turnAt >= TURN_MS) {
            g.deal(); sel = 7; phaseAt = now;
        } else if ((g.phase == DealersLogic.GUESS1 || g.phase == DealersLogic.GUESS2) && now - phaseAt >= DealersLogic.GUESS_MS) {
            lockNow(now);                          // out of time: whatever is on the screen is the guess
        }
        if (g.phase != loggedPhase) { loggedPhase = g.phase; log("phase"); }
    }

    private void log(String why) {
        Log.i("FFDealers", why + " phase " + g.phase + " top " + (g.top < 0 ? 0 : DealersLogic.value(g.top)) + " type " + g.hintType + " mult " + g.mult
            + " sel " + sel + " guesser " + g.guesser + " higher " + g.higher + " sips " + java.util.Arrays.toString(g.sips));
    }

    private void lockNow(long now) {
        boolean first = g.phase == DealersLogic.GUESS1;
        g.lock(sel);
        if (g.phase == DealersLogic.REVEAL) revealAt = now;
        else if (first) { sel = g.higher ? Math.min(13, g.guess1 + 1) : Math.max(1, g.guess1 - 1); phaseAt = now; }
    }

    // ---------------------------------------------------------------- keys

    public boolean key(int k, long now) {
        tick(now);
        boolean r = keyInner(k, now);
        log("key");
        return r;
    }

    private boolean keyInner(int k, long now) {
        switch (g.phase) {
            case DealersLogic.STUDY:
                if (!Games.ok(k)) return false;
                g.begin(); turnAt = now;
                return true;
            case DealersLogic.TURN:
                return Games.ok(k);
            case DealersLogic.GUESS1: case DealersLogic.GUESS2:
                if (k == KeyEvent.KEYCODE_DPAD_LEFT) { sel = Math.max(1, sel - 1); return true; }
                if (k == KeyEvent.KEYCODE_DPAD_RIGHT) { sel = Math.min(13, sel + 1); return true; }
                if (k == KeyEvent.KEYCODE_DPAD_UP) { g.setMult(g.mult + 1); return true; }
                if (k == KeyEvent.KEYCODE_DPAD_DOWN) { g.setMult(g.mult - 1); return true; }
                if (Games.ok(k)) { lockNow(now); animUntil = now + 450; return true; }
                return false;
            case DealersLogic.REVEAL:
                if (!Games.ok(k)) return false;
                if (now - revealAt < 350) return true;
                flying = g.lastCard; flyAt = now;
                g.next();
                animUntil = now + (long) FLY;
                return true;
            default:
                if (!Games.ok(k)) return false;
                g.next();
                flying = -1;
                return true;
        }
    }

    public boolean animating(long now) { return g.phase != DealersLogic.END || now < animUntil; }

    public String hint() {
        switch (g.phase) {
            case DealersLogic.STUDY: return "OK  TURN AROUND";
            case DealersLogic.TURN: return "";
            case DealersLogic.GUESS1: return "LEFT RIGHT  VALUE      UP DOWN  BET      OK  LOCK IT IN";
            case DealersLogic.GUESS2: return "LEFT RIGHT  VALUE      OK  LOCK IT IN";
            case DealersLogic.REVEAL: return "OK  NEXT PLAYER";
            default: return "OK  PLAY AGAIN";
        }
    }

    // ---------------------------------------------------------------- drawing

    public void draw(Canvas c, Ui ui, long now) {
        tick(now);
        String who = Games.who(g.guesser);
        String right;
        switch (g.phase) {
            case DealersLogic.STUDY: right = who + " STEPS UP"; break;
            case DealersLogic.TURN: right = who + " TURNS"; break;
            case DealersLogic.GUESS1: case DealersLogic.GUESS2: right = who + " GUESSES"; break;
            case DealersLogic.REVEAL: right = who + " GUESSED"; break;
            default: right = "DECK EMPTY";
        }
        Games.stage(c, ui, "FUCK THE DEALERS", right);
        if (g.phase == DealersLogic.END) { end(c, ui); return; }
        if (g.phase == DealersLogic.TURN) { turn(c, ui, now); return; }
        table(c, ui, now);
        switch (g.phase) {
            case DealersLogic.STUDY: study(c, ui, now); break;
            case DealersLogic.REVEAL: result(c, ui, now); break;
            default: guess(c, ui, now);
        }
    }

    // The played cards, one column for every value, with how many of each are still in the deck.
    private void table(Canvas c, Ui ui, long now) {
        ui.caps(c, "ON THE TABLE", COL0, DISPLAY_Y - 26, 20, Brand.GOLD, 6, Paint.Align.LEFT);
        boolean picking = g.phase == DealersLogic.GUESS1 || g.phase == DealersLogic.GUESS2;
        for (int i = 0; i < 13; i++) {
            float cx = COL0 + COLW / 2 + i * COLW;
            boolean on = picking && sel == i + 1, gone = g.shown[i] >= 4;
            if (on) {
                float pulse = .5f + .5f * (float) Math.sin(now / 150.0);
                ui.rect(c, cx - 58, DISPLAY_Y - 12, cx + 58, DISPLAY_Y + 252, Ui.mix(Felt.FELT, Brand.GOLD, .2f + .2f * pulse));
                ui.frame(c, cx - 58, DISPLAY_Y - 12, cx + 58, DISPLAY_Y + 252, Brand.YELLOW, 4);
            } else {
                ui.rect(c, cx - 58, DISPLAY_Y - 12, cx + 58, DISPLAY_Y + 252, 0x66072f21);
            }
            for (int s = 0; s < 4; s++) {
                float y = DISPLAY_Y + s * SLOT;
                if (s >= g.shown[i]) { ui.frame(c, cx - CW / 2, y, cx + CW / 2, y + (s == 3 ? CH : 8), 0x30ffffff, 1.5f); continue; }
                int card = g.column[i][s];
                boolean hide = card == g.lastCard && (g.phase == DealersLogic.REVEAL || flying == card && now - flyAt < FLY);
                if (hide) continue;
                Cards.draw(ui, c, card, cx - CW / 2, y, CW, CH, true);
            }
            ui.text(c, Cards.RANK[i], cx, DISPLAY_Y + 222, 34, gone ? RED : on ? Brand.YELLOW : Brand.PAPER, Brand.BLOCK, Paint.Align.CENTER);
            ui.caps(c, gone ? "GONE" : (4 - g.shown[i]) + " LEFT", cx, DISPLAY_Y + 244, 12, gone ? RED : Felt.CASH, 3, Paint.Align.CENTER);
        }
        if (flying >= 0 && now - flyAt < FLY) {                       // the card that was just played flies into its column
            float u = ease((now - flyAt) / FLY);
            int r = flying % 13, slot = 0;
            for (int s = 0; s < g.shown[r]; s++) if (g.column[r][s] == flying) slot = s;
            float tx = COL0 + COLW / 2 + r * COLW - CW / 2, ty = DISPLAY_Y + slot * SLOT;
            Cards.draw(ui, c, flying, CARD_X + (tx - CARD_X) * u, CARD_Y + (ty - CARD_Y) * u, CARD_W + (CW - CARD_W) * u, CARD_H + (CH - CARD_H) * u, true);
        }
    }

    // The guesser walks up, looks at the table, then the remote holder says go.
    private void study(Canvas c, Ui ui, long now) {
        float bob = 5 * (float) Math.sin(now / 280.0);
        Tokens.draw(c, g.guesser, 270, 400 + bob, 230, true, 1f);
        ui.text(c, Games.who(g.guesser), 270, 568, 40, Brand.PAPER, Brand.BLOCK, Paint.Align.CENTER);
        ui.caps(c, "STEPS UP", 270, 610, 22, Brand.GOLD, 6, Paint.Align.CENTER);
        ui.caps(c, "STUDY THE TABLE", 520, 310, 46, Felt.CASH, 7, Paint.Align.LEFT);
        ui.wrap(c, "See what is gone. Then turn your back to the TV.", 520, 372, 540, 36, 48, Brand.PAPER, ui.body, Paint.Align.LEFT);
        Chrome.image(c, "title/dealers.png", 1100, 236, 1790, 500, 255);
        float pulse = .5f + .5f * (float) Math.sin(now / 220.0);
        ui.wrap(c, "DEALERS: PRESS OK WHEN THE GUESSER IS READY", 1445, 580, 700, 30, 42, Ui.mix(Brand.GOLD, Brand.YELLOW, pulse), ui.body, Paint.Align.CENTER);
    }

    // Three, two, one: back to the TV.
    private void turn(Canvas c, Ui ui, long now) {
        int n = Math.max(1, 3 - (int) ((now - turnAt) / 1000));
        float f = ((now - turnAt) % 1000) / 1000f;
        Tokens.draw(c, g.guesser, 960, 330, 170, true, 1f);
        ui.caps(c, "BACK TO THE TV", 960, 520, 64, Brand.YELLOW, 10, Paint.Align.CENTER);
        ui.caps(c, "DO NOT LOOK", 960, 584, 36, Brand.PAPER, 8, Paint.Align.CENTER);
        float s = 330 + 40 * (1 - f);
        ui.text(c, String.valueOf(n), 960, 880, s, Felt.CASH, Brand.BLOCK, Paint.Align.CENTER);
    }

    private void clock(Canvas c, Ui ui, long now) {
        float left = Math.max(0L, DealersLogic.GUESS_MS - (now - phaseAt)) / (float) DealersLogic.GUESS_MS;
        int col = left > .5f ? Felt.CASH : left > .2f ? Brand.YELLOW : RED;
        ui.rect(c, 120, 196, 1800, 208, Felt.FELT_DARK);
        ui.rect(c, 120, 196, 120 + 1680 * left, 208, col);
        ui.text(c, String.valueOf((int) Math.ceil(left * 30)), 1760, 336, 96, col, Brand.BLOCK, Paint.Align.RIGHT);
        ui.caps(c, "SECONDS", 1760, 366, 14, Brand.GOLD, 4, Paint.Align.RIGHT);
    }

    // The card, face up, for the dealers only.
    private void secretCard(Canvas c, Ui ui, long now) {
        Felt.panel(c, ui, 120, 226, 640, 690);
        ui.caps(c, "DEALERS ONLY", 380, 266, 22, Felt.CASH, 7, Paint.Align.CENTER);
        Cards.draw(ui, c, g.top, CARD_X, CARD_Y, CARD_W, CARD_H, true);
    }

    // The right panel while the guesser guesses: what to tell them, the guess, the bet, the clock.
    private void guess(Canvas c, Ui ui, long now) {
        boolean second = g.phase == DealersLogic.GUESS2;
        secretCard(c, ui, now);
        Felt.panel(c, ui, 680, 226, 1800, 690);
        clock(c, ui, now);
        float bob = 7 * (float) Math.sin(now / 240.0);
        int col = second ? (g.higher ? Felt.CASH : Felt.HINT_COL[1]) : Felt.HINT_COL[g.hintType];
        ui.rect(c, 704, 246, 1590, 424, Ui.mix(Felt.FELT_DARK, col, .2f));
        ui.frame(c, 704, 246, 1590, 424, col, 6);
        String word = second ? (g.higher ? "HIGHER" : "LOWER") : TYPE[g.hintType];
        if (second) Felt.bigArrow(c, ui, g.higher, 810, 335 + (g.higher ? -bob : bob) * .8f, 62, col);
        else Felt.hintGlyph(c, ui, g.hintType, 810, 335, 62, col);
        float fs = 150;
        while (fs > 60 && ui.width(word, fs, Brand.BLOCK) > 640) fs -= 4;
        ui.text(c, word, 920, 335 + fs * .36f, fs, col, Brand.BLOCK, Paint.Align.LEFT);
        String ex = second ? word + " THAN " + Cards.RANK[g.guess1 - 1] : EXAMPLE[g.hintType];
        ui.caps(c, second ? "SAY IT LIKE" : "SAY IT LIKE", 740, 470, 22, Brand.GOLD, 5, Paint.Align.LEFT);
        ui.text(c, ex, 740 + ui.capsWidth("SAY IT LIKE", 22, 5) + 26, 478, 44, Brand.PAPER, Brand.BLOCK, Paint.Align.LEFT);
        ui.caps(c, second ? "NO LIES NOW" : "LIE OR NOT", 1760, 470, 26, second ? RED : Brand.YELLOW, 5, Paint.Align.RIGHT);
        // the guess
        ui.rect(c, 740, 492, 1760, 495, 0x66e0b034);
        ui.caps(c, "THE GUESS", 740, 522, 20, Felt.CASH, 6, Paint.Align.LEFT);
        ui.p.setStyle(Paint.Style.FILL);
        ui.p.setColor(sel > 1 ? Brand.YELLOW : Brand.PANEL);
        pa.reset(); pa.moveTo(764 - bob, 586); pa.lineTo(814 - bob, 552); pa.lineTo(814 - bob, 620); pa.close();
        c.drawPath(pa, ui.p);
        ui.p.setColor(sel < 13 ? Brand.YELLOW : Brand.PANEL);
        pa.reset(); pa.moveTo(1116 + bob, 586); pa.lineTo(1066 + bob, 552); pa.lineTo(1066 + bob, 620); pa.close();
        c.drawPath(pa, ui.p);
        ui.text(c, Cards.RANK[sel - 1], 940, 650, 190, Brand.PAPER, Brand.BLOCK, Paint.Align.CENTER);
        if (g.exhausted(sel)) ui.caps(c, "ALL FOUR OUT. 5 EXTRA", 940, 676, 15, RED, 3, Paint.Align.CENTER);
        // the bet
        ui.caps(c, second ? "THE BET (LOCKED)" : "THE BET", 1260, 522, 20, Felt.CASH, 6, Paint.Align.LEFT);
        for (int m = 1; m <= 3; m++) Felt.chip(c, ui, 1330 + (m - 1) * 150, 590, 52, m, m == g.mult, bob * .6f);
        ui.caps(c, second ? "" : "UP AND DOWN TO RAISE", 1480, 664, 14, Brand.GOLD, 3, Paint.Align.CENTER);
    }

    // The guesser turns round and sees who drinks.
    private void result(Canvas c, Ui ui, long now) {
        Felt.panel(c, ui, 120, 226, 640, 690);
        ui.caps(c, "THE CARD WAS", 380, 266, 22, Felt.CASH, 7, Paint.Align.CENTER);
        Cards.draw(ui, c, g.lastCard, CARD_X, CARD_Y, CARD_W, CARD_H, true);
        Felt.panel(c, ui, 680, 226, 1800, 690);
        boolean hit = g.firstTry || g.secondTry;
        String who = Games.who(g.guesser);
        float tx = 740;
        if (hit) {
            String head = "DEALERS DRINK " + g.eachSips + " EACH";
            float fs = 88;
            while (fs > 40 && ui.width(head, fs, Brand.BLOCK) > 820) fs -= 4;
            ui.text(c, head, tx, 330, fs, Felt.CASH, Brand.BLOCK, Paint.Align.LEFT);
            ui.wrap(c, who + (g.firstTry ? " NAILED IT ON THE FIRST TRY." : " GOT IT AFTER THE TRUTH.") + " THE BET WAS x" + g.mult + ".", tx, 382, 900, 30, 40, Chrome.CREAM, ui.body, Paint.Align.LEFT);
            int n = g.players - 1, k = 0;
            float step = Math.min(110f, 1000f / n), size = step - 14, x0 = 1240 - step * (n - 1) / 2f;
            for (int i = 1; i < g.players; i++) {
                int p = (g.guesser + i) % g.players;
                float px = x0 + k * step;
                Tokens.draw(c, p, px, 520, size, false, 1f);
                ui.text(c, "+" + g.eachSips, px, 520 + size / 2 + 40, 34, Brand.PAPER, Brand.BLOCK, Paint.Align.CENTER);
                k++;
            }
        } else {
            String head = who + " DRINKS " + g.guesserSips;
            float fs = 88;
            while (fs > 40 && ui.width(head, fs, Brand.BLOCK) > 740) fs -= 4;
            Tokens.draw(c, g.guesser, tx + 50, 316, 100, true, 1f);
            ui.text(c, head, tx + 124, 336, fs, Brand.PAPER, Brand.BLOCK, Paint.Align.LEFT);
            int val = DealersLogic.value(g.lastCard);
            ui.wrap(c, "THE CARD WAS " + Cards.RANK[val - 1] + (val == 1 || val > 10 ? " (" + val + ")" : "") + ". " + Cards.RANK[g.guess1 - 1] + " AND THEN " + Cards.RANK[g.guess2 - 1]
                + ": THE GAP IS " + (g.guesserSips / g.mult) + ", TIMES THE BET x" + g.mult + ".", tx, 420, 900, 26, 36, Chrome.CREAM, ui.body, Paint.Align.LEFT);
            for (int i = 0; i < Math.min(g.guesserSips, 14); i++) drop(c, ui, tx + 20 + i * 44, 530, 16, DROP);
        }
        if (g.bonusSips > 0) ui.caps(c, "IMPOSSIBLE GUESS. ALL FOUR WERE OUT. " + who + " DRINKS " + g.bonusSips + " MORE", tx, 620, 18, RED, 3, Paint.Align.LEFT);
        float pulse = .5f + .5f * (float) Math.sin(now / 240.0);
        ui.caps(c, "GUESSER: YOU CAN TURN AROUND NOW", tx, 664, 20, Ui.mix(Brand.GOLD, Brand.YELLOW, pulse), 5, Paint.Align.LEFT);
    }

    // The deck is gone: who drank what.
    private void end(Canvas c, Ui ui) {
        int w = g.worst(), max = Math.max(1, g.sips[w]);
        Chrome.image(c, "title/dealers.png", 560, 214, 1360, 394, 255);
        ui.caps(c, Games.who(w) + " DRANK THE MOST: " + g.sips[w] + " SIPS", Ui.W / 2f, 440, 30, Brand.PAPER, 6, Paint.Align.CENTER);
        int per = (g.players + 1) / 2;
        for (int i = 0; i < g.players; i++) {
            int col = i / per, row = i % per;
            float x = 200 + col * 780, y = 480 + row * 78;
            Tokens.draw(c, i, x + 26, y + 18, 56, i == w, 1f);
            ui.caps(c, Games.who(i), x + 70, y + 26, 20, i == w ? Brand.YELLOW : Brand.PAPER, 4, Paint.Align.LEFT);
            float bw = 330f * g.sips[i] / max;
            ui.rect(c, x + 300, y + 2, x + 300 + 330, y + 34, Felt.FELT_DARK);
            if (bw > 0) ui.rect(c, x + 300, y + 2, x + 300 + bw, y + 34, i == w ? Brand.YELLOW : Felt.CASH);
            ui.caps(c, String.valueOf(g.sips[i]), x + 300 + 350, y + 28, 22, Brand.PAPER, 3, Paint.Align.LEFT);
        }
    }

    private void drop(Canvas c, Ui ui, float x, float y, float s, int col) {
        ui.p.setStyle(Paint.Style.FILL);
        ui.p.setColor(col);
        pa.reset();
        pa.moveTo(x, y - s);
        pa.cubicTo(x + s * .9f, y + s * .1f, x + s * .55f, y + s, x, y + s);
        pa.cubicTo(x - s * .55f, y + s, x - s * .9f, y + s * .1f, x, y - s);
        pa.close();
        c.drawPath(pa, ui.p);
    }

    private static float ease(float x) { x = Math.max(0, Math.min(1, x)); return x * x * (3 - 2 * x); }
}
