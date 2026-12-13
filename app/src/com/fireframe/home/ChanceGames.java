package com.fireframe.home;

import android.graphics.*;
import android.view.KeyEvent;
import java.util.Locale;
import java.util.Random;

// Games of chance for the TV: nobody needs skill, the remote only places a bet or pulls a lever.
// Derby (the horse race), Roulette, Slot Machine, Russian Roulette, Blackjack, Spin the Bottle, Lucky Seven.
final class ChanceGames {
    private static final int RED = 0xffb3262d, GREEN = 0xff0f6b3a;
    private static final Path path = new Path();

    private ChanceGames() {}

    static String sipWord(int n) { return n == 1 ? "1 SIP" : n + " SIPS"; }

    static boolean isLeft(int k) { return k == KeyEvent.KEYCODE_DPAD_LEFT; }
    static boolean isRight(int k) { return k == KeyEvent.KEYCODE_DPAD_RIGHT; }
    static boolean isUp(int k) { return k == KeyEvent.KEYCODE_DPAD_UP; }
    static boolean isDown(int k) { return k == KeyEvent.KEYCODE_DPAD_DOWN; }

    // A paper plate with a result line and a smaller line under it, used by most games.
    static void verdict(Canvas c, Ui ui, String big, String small, boolean good) { verdict(c, ui, big, small, good, 300, Ui.W - 300, 770, 940); }

    static void verdict(Canvas c, Ui ui, String big, String small, boolean good, float l, float r, float t, float b) {
        Chrome.card(c, ui, l, t, r, b);
        float cx = (l + r) / 2, h = b - t;
        ui.text(c, big, cx, t + h * 0.52f, Math.min(66, h * 0.4f), good ? Chrome.PURPLE : Chrome.INK, Chrome.SLAB, Paint.Align.CENTER);
        if (small != null) ui.caps(c, small, cx, t + h * 0.82f, 24, Chrome.MUTED, 4, Paint.Align.CENTER);
    }

    // ================================================================ Derby
    // Four aces race along the track. The first card from the deck of the suit of a horse moves it one
    // step. Each time every horse has passed a side card that card turns over and that suit steps back.
    static final class Derby implements Games.Game {
        static final int STEPS = 7, SETBACKS = 6;
        final int players;
        final Random rng;
        final int[] suit, bet;
        final int[] pos = new int[4];
        final boolean[] flipped = new boolean[SETBACKS];
        final int[] side = new int[SETBACKS];
        final int[] deck = new int[48];
        int deckAt, turn, state, winner = -1; // 0 betting, 1 racing, 2 result
        long stepAt;
        String lastNote = "";
        int lastSuit = -1;

        Derby(int players, Random rng) {
            this.players = players; this.rng = rng;
            suit = new int[players]; bet = new int[players];
            reset();
        }

        void reset() {
            int n = 0;
            for (int s = 0; s < 4; s++) for (int r = 1; r < 13; r++) deck[n++] = s * 13 + r;
            for (int i = 47; i > 0; i--) { int j = rng.nextInt(i + 1); int t = deck[i]; deck[i] = deck[j]; deck[j] = t; }
            // the side cards come off the top of the shuffled deck, so they can never come up twice
            for (int i = 0; i < SETBACKS; i++) { side[i] = deck[i]; flipped[i] = false; }
            deckAt = SETBACKS;
            for (int i = 0; i < 4; i++) pos[i] = 0;
            for (int i = 0; i < players; i++) { suit[i] = i % 4; bet[i] = 1; }
            turn = 0; state = 0; winner = -1; lastSuit = -1; lastNote = "";
        }

        public boolean key(int k, long now) {
            if (state == 0) {
                if (isLeft(k)) suit[turn] = (suit[turn] + 3) % 4;
                else if (isRight(k)) suit[turn] = (suit[turn] + 1) % 4;
                else if (isUp(k)) bet[turn] = Math.min(5, bet[turn] + 1);
                else if (isDown(k)) bet[turn] = Math.max(1, bet[turn] - 1);
                else if (Games.ok(k)) {
                    if (turn == players - 1) { state = 1; stepAt = now + 900; } else turn++;
                } else return false;
                return true;
            }
            if (state == 2 && Games.ok(k)) { reset(); return true; }
            return state == 1;
        }

        void tick(long now) {
            if (state != 1 || now < stepAt) return;
            stepAt = now + 650;
            int card = deck[deckAt++ % 48];
            int s = Cards.suit(card);
            pos[s]++;
            lastSuit = s;
            lastNote = "";
            if (pos[s] >= STEPS) { winner = s; state = 2; return; }
            int min = STEPS;
            for (int i = 0; i < 4; i++) min = Math.min(min, pos[i]);
            for (int i = 0; i < SETBACKS; i++) {
                if (!flipped[i] && min >= i + 1) {
                    flipped[i] = true;
                    int back = Cards.suit(side[i]);
                    pos[back] = Math.max(0, pos[back] - 1);
                    lastNote = "BACK";
                    lastSuit = back;
                    break;
                }
            }
        }

        public void draw(Canvas c, Ui ui, long now) {
            tick(now);
            Games.stage(c, ui, "DERBY", state == 0 ? Games.who(turn) + " PLACES A BET" : state == 1 ? "THEY ARE OFF" : "PHOTO FINISH");
            float x0 = 330, laneH = 104, cell = 176, top = 212;
            for (int s = 0; s < 4; s++) {
                float y = top + s * laneH;
                boolean mine = state == 0 && suit[turn] == s;
                Chrome.card(c, ui, x0 - 150, y, x0 + cell * (STEPS + 1) + 6, y + laneH - 14, mine ? Chrome.GOLD2 : Chrome.PAPER, 6);
                ui.suit(c, s, x0 - 96, y + 42, 24, Cards.red(s * 13) ? RED : Chrome.INK);
                for (int i = 1; i <= STEPS; i++) {
                    float lx = x0 + i * cell - cell / 2f;
                    ui.rect(c, lx + cell / 2f - 1.5f, y + 18, lx + cell / 2f + 1.5f, y + laneH - 32, i == STEPS ? Chrome.INK : 0x33000000);
                }
                float hx = x0 + pos[s] * cell + 14;
                float hop = lastSuit == s && state == 1 ? 8 * (float) Math.sin(Math.min(1f, (now - (stepAt - 650)) / 300f) * Math.PI) : 0;
                Cards.draw(ui, c, s * 13, hx, y + 10 - hop, 58, 82, true);
                if (winner == s) ui.text(c, "WINNER", x0 + 50, y + 62, 34, Chrome.PURPLE, Chrome.SLAB, Paint.Align.LEFT);
            }
            float fx = x0 + STEPS * cell + 70;
            for (int i = 0; i < 8; i++) ui.rect(c, fx + (i % 2) * 18, top + 10 + i * 50, fx + 18 + (i % 2) * 18, top + 34 + i * 50, i % 2 == 0 ? Chrome.INK : Chrome.PAPER);
            float sy = top + 4 * laneH + 18;
            for (int i = 0; i < SETBACKS; i++) {
                float cx = x0 + (i + 1) * cell - 30;
                Cards.draw(ui, c, side[i], cx, sy, 60, 84, flipped[i]);
                if (flipped[i]) ui.caps(c, "BACK", cx + 30, sy + 108, 15, Chrome.GOLD2, 2, Paint.Align.CENTER);
            }
            ui.caps(c, "SIDE CARDS", x0 - 150 + 20, sy + 46, 16, Chrome.GOLD2, 4, Paint.Align.LEFT);
            ui.caps(c, "ALL HORSES PAST ONE,", x0 - 150 + 20, sy + 70, 13, Chrome.CREAM, 2, Paint.Align.LEFT);
            ui.caps(c, "THAT SUIT STEPS BACK", x0 - 150 + 20, sy + 92, 13, Chrome.CREAM, 2, Paint.Align.LEFT);
            if (state == 0) betPanel(c, ui);
            else if (state == 1) {
                int[] tot = new int[4], cnt = new int[4];
                for (int i = 0; i < players; i++) { tot[suit[i]] += bet[i]; cnt[suit[i]]++; }
                StringBuilder sb = new StringBuilder();
                for (int s = 0; s < 4; s++) if (cnt[s] > 0) sb.append(Cards.SUIT[s].toUpperCase(Locale.US)).append(" ").append(cnt[s]).append(cnt[s] == 1 ? " PLAYER   " : " PLAYERS   ");
                ui.caps(c, sb.toString().trim(), Ui.W / 2f, 900, 22, Chrome.CREAM, 4, Paint.Align.CENTER);
            } else result(c, ui);
        }

        static final int GOLDTXT = Chrome.GOLD2;

        void betPanel(Canvas c, Ui ui) {
            Chrome.panel(c, ui, 280, 800, Ui.W - 280, 930);
            ui.text(c, Games.who(turn), 330, 880, 46, Chrome.CREAM, Chrome.SLAB, Paint.Align.LEFT);
            ui.caps(c, "BACKS", 700, 856, 20, Chrome.GOLD2, 5, Paint.Align.LEFT);
            ui.suit(c, suit[turn], 860, 868, 24, Cards.red(suit[turn] * 13) ? 0xffff7a6e : Chrome.CREAM);
            ui.caps(c, "SIPS ON IT", 1060, 856, 20, Chrome.GOLD2, 5, Paint.Align.LEFT);
            ui.text(c, String.valueOf(bet[turn]), 1290, 892, 62, Chrome.GOLD2, Chrome.SLAB, Paint.Align.LEFT);
        }

        void result(Canvas c, Ui ui) {
            StringBuilder win = new StringBuilder(), lose = new StringBuilder();
            for (int i = 0; i < players; i++) {
                if (suit[i] == winner) win.append(i + 1).append(" (").append(bet[i]).append(")  ");
                else lose.append(i + 1).append(" (").append(bet[i]).append(")  ");
            }
            Chrome.card(c, ui, 280, 800, Ui.W - 280, 940);
            ui.text(c, Cards.SUIT[winner].toUpperCase(Locale.US) + " WINS", 330, 880, 52, Chrome.PURPLE, Chrome.SLAB, Paint.Align.LEFT);
            ui.caps(c, win.length() == 0 ? "NOBODY BACKED IT" : "GIVE OUT THEIR BET  " + win.toString().trim(), 330, 916, 18, Chrome.INK, 3, Paint.Align.LEFT);
            if (lose.length() > 0) ui.caps(c, "DRINK THEIR BET  " + lose.toString().trim(), 900, 880, 18, Chrome.MUTED, 3, Paint.Align.LEFT);
        }

        public String hint() { return state == 0 ? "LEFT RIGHT  HORSE      UP DOWN  SIPS      OK  LOCK IT IN" : state == 2 ? "OK  NEW RACE" : ""; }
        public boolean animating(long now) { return state == 1; }
    }

    // ================================================================ Roulette
    static final class Roulette implements Games.Game {
        static final int[] ORDER = {0, 32, 15, 19, 4, 21, 2, 25, 17, 34, 6, 27, 13, 36, 11, 30, 8, 23, 10, 5, 24, 16, 33, 1, 20, 14, 31, 9, 22, 18, 29, 7, 28, 12, 35, 3, 26};
        static final boolean[] REDS = new boolean[37];
        static {
            int[] r = {1, 3, 5, 7, 9, 12, 14, 16, 18, 19, 21, 23, 25, 27, 30, 32, 34, 36};
            for (int v : r) REDS[v] = true;
        }
        final int players;
        final Random rng;
        final int[] pick; // 0 red 1 black 2 green
        int turn, state, result; // 0 betting 1 spin 2 result
        long spinAt;
        float endAngle;
        static final long SPIN_MS = 4800;

        Roulette(int players, Random rng) { this.players = players; this.rng = rng; pick = new int[players]; }

        static int color(int n) { return n == 0 ? 2 : REDS[n] ? 0 : 1; }

        public boolean key(int k, long now) {
            if (state == 0) {
                if (isLeft(k)) { pick[turn] = 0; }
                else if (isRight(k)) { pick[turn] = 1; }
                else if (isUp(k)) { pick[turn] = 2; }
                else if (Games.ok(k)) {
                    if (turn == players - 1) {
                        state = 1; spinAt = now;
                        int idx = rng.nextInt(37);
                        result = ORDER[idx];
                        endAngle = 360 * 6 - idx * (360f / 37);
                    } else { turn++; pick[turn] = 0; }
                } else return false;
                return true;
            }
            if (state == 2 && Games.ok(k)) { state = 0; turn = 0; for (int i = 0; i < players; i++) pick[i] = 0; return true; }
            return state == 1;
        }

        public void draw(Canvas c, Ui ui, long now) {
            if (state == 1 && now - spinAt >= SPIN_MS) state = 2;
            Games.stage(c, ui, "ROULETTE", state == 0 ? Games.who(turn) + " BETS" : state == 1 ? "NO MORE BETS" : "THE BALL LANDS");
            float t = state == 0 ? 0 : Math.min(1f, (now - spinAt) / (float) SPIN_MS);
            float ang = state == 0 ? 0 : endAngle * (1 - (1 - t) * (1 - t) * (1 - t));
            wheel(c, ui, 620, 600, 340, ang);
            if (state == 0) {
                float x = 1180;
                Chrome.panel(c, ui, x, 280, x + 600, 860);
                ui.text(c, Games.who(turn), x + 40, 360, 54, Chrome.CREAM, Chrome.SLAB, Paint.Align.LEFT);
                ui.caps(c, "PICK A COLOUR", x + 40, 410, 24, Chrome.GOLD2, 6, Paint.Align.LEFT);
                chip(c, ui, "RED", x + 40, 450, 520, pick[turn] == 0, RED, "LEFT");
                chip(c, ui, "BLACK", x + 40, 570, 520, pick[turn] == 1, Chrome.INK, "RIGHT");
                chip(c, ui, "ZERO", x + 40, 690, 520, pick[turn] == 2, GREEN, "UP");
                ui.caps(c, "RIGHT GIVES 1 SIP. ZERO GIVES 5. WRONG DRINKS 1.", x + 300, 826, 17, Chrome.CREAM, 2, Paint.Align.CENTER);
            } else if (state == 2) {
                int col = color(result);
                String name = col == 0 ? "RED" : col == 1 ? "BLACK" : "GREEN";
                float x = 1180;
                Chrome.card(c, ui, x, 280, x + 600, 860);
                ui.text(c, String.valueOf(result), x + 300, 560, 220, col == 0 ? RED : col == 1 ? Chrome.INK : GREEN, Chrome.SLAB, Paint.Align.CENTER);
                ui.text(c, name, x + 300, 640, 62, Chrome.PURPLE, Chrome.SLAB, Paint.Align.CENTER);
                StringBuilder w = new StringBuilder(), l = new StringBuilder();
                for (int i = 0; i < players; i++) { if (pick[i] == col) w.append(i + 1).append(' '); else l.append(i + 1).append(' '); }
                ui.caps(c, "GIVE " + (col == 2 ? "5" : "1") + "  " + (w.length() == 0 ? "NOBODY" : w.toString().trim()), x + 300, 730, 24, Chrome.INK, 4, Paint.Align.CENTER);
                ui.caps(c, "DRINK 1  " + (l.length() == 0 ? "NOBODY" : l.toString().trim()), x + 300, 780, 24, Chrome.MUTED, 4, Paint.Align.CENTER);
            }
        }

        void chip(Canvas c, Ui ui, String label, float x, float y, float w, boolean on, int col, String key) {
            Chrome.ticket(c, ui, label, x + w / 2, y + 48, w, 96, on);
            ui.p.setStyle(Paint.Style.FILL);
            ui.p.setColor(col);
            c.drawCircle(x + 48, y + 48 + (on ? -6 : 0), 20, ui.p);
        }

        void wheel(Canvas c, Ui ui, float cx, float cy, float r, float angle) {
            float seg = 360f / 37;
            ui.p.setStyle(Paint.Style.FILL);
            ui.p.setColor(0xff0b0612);
            c.drawCircle(cx + 10, cy + 10, r + 24, ui.p);
            ui.p.setColor(Chrome.INK);
            c.drawCircle(cx, cy, r + 24, ui.p);
            ui.p.setColor(Chrome.GOLD);
            c.drawCircle(cx, cy, r + 14, ui.p);
            RectF o = new RectF(cx - r, cy - r, cx + r, cy + r);
            for (int i = 0; i < 37; i++) {
                int n = ORDER[i];
                ui.p.setColor(n == 0 ? GREEN : REDS[n] ? RED : Chrome.INK);
                c.drawArc(o, -90 - seg / 2 + angle + i * seg, seg + 0.6f, true, ui.p);
            }
            ui.p.setColor(Chrome.PAPER2);
            c.drawCircle(cx, cy, r * 0.58f, ui.p);
            ui.p.setColor(Chrome.PURPLE);
            c.drawCircle(cx, cy, r * 0.5f, ui.p);
            Chrome.image(c, "brand/site/gt.png", cx - r * 0.34f, cy - r * 0.22f, cx + r * 0.34f, cy + r * 0.22f, 255);
            for (int i = 0; i < 37; i++) {
                double a = Math.toRadians(-90 + angle + i * seg);
                float tx = cx + (float) Math.cos(a) * r * 0.82f, ty = cy + (float) Math.sin(a) * r * 0.82f;
                c.save();
                c.rotate((float) Math.toDegrees(a) + 90, tx, ty);
                ui.text(c, String.valueOf(ORDER[i]), tx, ty + 9, 24, Chrome.CREAM, Chrome.COND, Paint.Align.CENTER);
                c.restore();
            }
            // the ball sits at the top where the pointer is
            ui.p.setColor(Chrome.CREAM);
            c.drawCircle(cx, cy - r * 0.93f, 11, ui.p);
            path.reset();
            path.moveTo(cx - 24, cy - r - 54); path.lineTo(cx + 24, cy - r - 54); path.lineTo(cx, cy - r - 8); path.close();
            ui.p.setColor(Chrome.GOLD2);
            c.drawPath(path, ui.p);
        }

        public String hint() { return state == 0 ? "LEFT  RED      RIGHT  BLACK      UP  ZERO      OK  LOCK IT IN" : state == 2 ? "OK  NEXT SPIN" : ""; }
        public boolean animating(long now) { return state == 1; }
    }

    // ================================================================ Slot machine
    static final class Slots implements Games.Game {
        // 0 is a Greek letter, a different one on each reel: Λ on the first, Χ on the second, Α on the third, so
        // the only way to spell the chapter is the line ΛΧΑ across all three. Then the real GT logo, a Saint Bernard, Buzz and the lucky 7.
        static final String[] LETTER = {"Λ", "Χ", "Α"};
        static final String[] ART = {null, "slots/gt.png", "slots/bernard.png", "slots/buzz.png", null};
        static final int LXA = 0, SEVEN = 4;
        final int players;
        final Random rng;
        final int[] fin = new int[3];
        int turn = -1, state; // 0 idle 1 spinning 2 result
        long pullAt;
        static final long[] STOP = {1300, 2000, 2700};

        Slots(int players, Random rng) { this.players = players; this.rng = rng; }

        public boolean key(int k, long now) {
            if (!Games.ok(k) || state == 1) return state == 1;
            turn = (turn + 1) % players;
            for (int i = 0; i < 3; i++) fin[i] = rng.nextInt(5);
            // nudge one in four spins toward a near miss so a pair shows up often
            if (rng.nextInt(4) == 0) fin[1] = fin[0];
            // and one in twelve is three chapter names, so the top prize really turns up in a night
            if (rng.nextInt(12) == 0) { fin[0] = LXA; fin[1] = LXA; fin[2] = LXA; }
            pullAt = now; state = 1;
            return true;
        }

        public void draw(Canvas c, Ui ui, long now) {
            if (state == 1 && now - pullAt >= STOP[2] + 250) state = 2;
            Games.stage(c, ui, "SLOT MACHINE", turn < 0 ? null : Games.who(turn));
            float cx = Ui.W / 2f;
            Chrome.card(c, ui, cx - 560, 250, cx + 560, 840, Chrome.PAPER, 12);
            ui.rect(c, cx - 500, 300, cx + 500, 640, Chrome.INK);
            for (int i = 0; i < 3; i++) {
                float rx = cx - 480 + i * 330;
                reel(c, ui, rx, 316, 300, 308, i, now);
            }
            ui.rect(c, cx - 500, 462, cx + 500, 468, Chrome.GOLD);
            ui.rect(c, cx - 500, 476, cx + 500, 482, Chrome.GOLD);
            // lever
            float lx = cx + 640, pull = state == 1 ? Math.min(1f, (now - pullAt) / 250f) * (1 - Math.min(1f, Math.max(0f, (now - pullAt - 250) / 400f))) : 0;
            ui.rect(c, lx - 8, 330 + pull * 150, lx + 8, 640, Chrome.INK2);
            ui.p.setStyle(Paint.Style.FILL);
            ui.p.setColor(RED);
            c.drawCircle(lx, 330 + pull * 150, 38, ui.p);
            ui.p.setColor(0x55ffffff);
            c.drawCircle(lx - 12, 318 + pull * 150, 10, ui.p);
            if (state == 0) ui.text(c, turn < 0 ? "PULL THE LEVER" : "PULL AGAIN", cx, 750, 58, Chrome.PURPLE, Chrome.SLAB, Paint.Align.CENTER);
            else if (state == 1) ui.text(c, "...", cx, 750, 70, Chrome.PURPLE, Chrome.SLAB, Paint.Align.CENTER);
            else {
                boolean three = fin[0] == fin[1] && fin[1] == fin[2];
                // Λ, Χ and Α are different letters, so two of them side by side are not a pair
                boolean pair = (fin[0] == fin[1] && fin[0] != LXA) || (fin[1] == fin[2] && fin[1] != LXA) || (fin[0] == fin[2] && fin[0] != LXA);
                boolean lxa = three && fin[0] == LXA;
                boolean sevens = three && fin[0] == SEVEN;
                String big = lxa ? "LAMBDA CHI ALPHA" : sevens ? "TRIPLE SEVEN" : three ? "JACKPOT" : pair ? "A PAIR" : "NOTHING";
                String small = lxa ? Games.who(turn) + " GIVES OUT 10 SIPS"
                    : sevens ? Games.who(turn) + " GIVES 7. EVERYONE ELSE DRINKS 2."
                    : three ? Games.who(turn) + " GIVES OUT 5 SIPS" : pair ? Games.who(turn) + " GIVES OUT 2 SIPS" : Games.who(turn) + " DRINKS 1 SIP";
                ui.text(c, big, cx, 722, lxa ? 52 : 62, three ? Chrome.PURPLE : Chrome.INK, Chrome.SLAB, Paint.Align.CENTER);
                ui.caps(c, small, cx, 790, 26, Chrome.MUTED, 4, Paint.Align.CENTER);
            }
        }

        // One symbol centred on (cx, cy). The chapter name is a single line in one colour.
        void symbol(Canvas c, Ui ui, int idx, int reel, float cx, float cy, float w) {
            if (idx == LXA) {
                ui.text(c, LETTER[reel], cx, cy + 66, 220, Chrome.PURPLE, Chrome.GREEK, Paint.Align.CENTER);
                ui.rect(c, cx - 70, cy + 90, cx + 70, cy + 93, Chrome.GOLD);
            } else if (idx == SEVEN) {
                ui.text(c, "7", cx, cy + 70, 200, RED, Chrome.SLAB, Paint.Align.CENTER);
            } else if (idx == 1) {
                Chrome.image(c, ART[idx], cx - 138, cy - 92, cx + 138, cy + 92, 255);
            } else {
                Chrome.image(c, ART[idx], cx - 138, cy - 104, cx + 138, cy + 104, 255);
            }
        }

        void reel(Canvas c, Ui ui, float x, float y, float w, float h, int i, long now) {
            c.save();
            c.clipRect(x, y, x + w, y + h);
            ui.rect(c, x, y, x + w, y + h, Chrome.PAPER);
            float row = 232;
            float pos;
            long e = now - pullAt;
            if (state == 0 && turn < 0) pos = 0;
            else if (state != 1 || e >= STOP[i]) pos = fin[i];
            else pos = (now / 55f + i * 1.7f) % 5;
            int base = (int) Math.floor(pos);
            float frac = pos - base;
            for (int k = -1; k <= 2; k++) {
                int idx = ((base + k) % 5 + 5) % 5;
                float yy = y + h / 2 + (k - frac) * row;
                symbol(c, ui, idx, i, x + w / 2, yy, w);
            }
            ui.p.setStyle(Paint.Style.FILL);
            ui.p.setShader(new LinearGradient(0, y, 0, y + h, new int[] {0x66000000, 0, 0, 0x66000000}, new float[] {0, 0.22f, 0.78f, 1}, Shader.TileMode.CLAMP));
            c.drawRect(x, y, x + w, y + h, ui.p);
            ui.p.setShader(null);
            c.restore();
            ui.frame(c, x, y, x + w, y + h, Chrome.GOLD, 4);
        }

        public String hint() { return state == 1 ? "" : "OK  PULL THE LEVER"; }
        public boolean animating(long now) { return state == 1; }
    }

    // ================================================================ Russian Roulette
    // One live round in a six shot drum. Players pull the trigger in turn. Whoever gets it drinks.
    static final class Revolver implements Games.Game {
        final int players;
        final Random rng;
        int live, at, turn = -1, state; // 0 ready, 1 clicking, 2 bang
        long pullAt;
        final boolean[] fired = new boolean[6];

        Revolver(int players, Random rng) { this.players = players; this.rng = rng; load(); }

        void load() { live = rng.nextInt(6); at = 0; state = 0; for (int i = 0; i < 6; i++) fired[i] = false; }

        public boolean key(int k, long now) {
            if (!Games.ok(k)) return false;
            if (state == 2) { if (now - pullAt < 900) return true; load(); return true; }
            if (state == 1 && now - pullAt < 500) return true;
            turn = (turn + 1) % players;
            pullAt = now;
            fired[at] = true;
            state = at == live ? 2 : 1;
            if (state == 1) at++;
            return true;
        }

        public void draw(Canvas c, Ui ui, long now) {
            Games.stage(c, ui, "RUSSIAN ROULETTE", turn < 0 ? null : Games.who(turn));
            float cx = Ui.W / 2f - 220, cy = 590, r = 270;
            float spin = state == 0 ? 0 : (at - (state == 2 ? 0 : 1)) * 60f + 60f * Math.min(1f, (now - pullAt) / 380f);
            drum(c, ui, cx, cy, r, state == 0 ? 0 : -(at + (state == 2 ? 0 : 0)) * 60f + (state == 1 ? 60f * (1 - Math.min(1f, (now - pullAt) / 380f)) : 0));
            int left = 6 - at;
            float x = 1180;
            Chrome.card(c, ui, x, 330, x + 560, 800);
            if (state == 2) {
                float flash = Math.max(0f, 1f - (now - pullAt) / 400f);
                ui.text(c, "BANG", x + 280, 520, 150, RED, Chrome.SLAB, Paint.Align.CENTER);
                ui.caps(c, Games.who(turn) + " DRINKS 3 SIPS", x + 280, 600, 28, Chrome.INK, 5, Paint.Align.CENTER);
                ui.caps(c, "THE DRUM IS RELOADED", x + 280, 660, 20, Chrome.MUTED, 4, Paint.Align.CENTER);
                if (flash > 0) ui.rect(c, 0, 0, Ui.W, Ui.H, ((int) (flash * 200) << 24) | 0xffe3c36a & 0xffffff);
            } else if (state == 1) {
                ui.text(c, "CLICK", x + 280, 520, 130, Chrome.PURPLE, Chrome.SLAB, Paint.Align.CENTER);
                ui.caps(c, Games.who(turn) + " IS SAFE", x + 280, 596, 28, Chrome.INK, 5, Paint.Align.CENTER);
                ui.caps(c, "CHANCE OF A BANG NEXT  1 IN " + left, x + 280, 656, 20, Chrome.MUTED, 4, Paint.Align.CENTER);
            } else {
                ui.text(c, "1 IN 6", x + 280, 520, 120, Chrome.PURPLE, Chrome.SLAB, Paint.Align.CENTER);
                ui.caps(c, "ONE ROUND IN THE DRUM", x + 280, 596, 26, Chrome.INK, 5, Paint.Align.CENTER);
                ui.caps(c, "EVERY CLICK MAKES THE NEXT ONE LIKELIER", x + 280, 650, 18, Chrome.MUTED, 3, Paint.Align.CENTER);
            }
        }

        void drum(Canvas c, Ui ui, float cx, float cy, float r, float angle) {
            ui.p.setStyle(Paint.Style.FILL);
            ui.p.setColor(0xff0b0612);
            c.drawCircle(cx + 10, cy + 10, r, ui.p);
            ui.p.setColor(Chrome.INK2);
            c.drawCircle(cx, cy, r, ui.p);
            ui.p.setColor(Chrome.TECH_GOLD);
            c.drawCircle(cx, cy, r - 14, ui.p);
            ui.p.setColor(Chrome.PURPLE3);
            c.drawCircle(cx, cy, r - 30, ui.p);
            for (int i = 0; i < 6; i++) {
                double a = Math.toRadians(-90 + angle + i * 60);
                float hx = cx + (float) Math.cos(a) * r * 0.6f, hy = cy + (float) Math.sin(a) * r * 0.6f;
                ui.p.setColor(Chrome.TECH_GOLD);
                c.drawCircle(hx, hy, 58, ui.p);
                ui.p.setColor(fired[i] ? 0xff3a2a1a : Chrome.INK);
                c.drawCircle(hx, hy, 48, ui.p);
                if (fired[i] && state == 2 && i == live) { ui.p.setColor(RED); c.drawCircle(hx, hy, 30, ui.p); }
                else if (fired[i]) { ui.p.setColor(Chrome.MUTED); c.drawCircle(hx, hy, 12, ui.p); }
            }
            ui.p.setColor(Chrome.GOLD2);
            c.drawCircle(cx, cy, 34, ui.p);
            Chrome.diamond(c, ui, cx, cy - r - 24, 18, Chrome.GOLD2);
        }

        public String hint() { return state == 2 ? "OK  RELOAD" : "OK  PULL THE TRIGGER"; }
        public boolean animating(long now) { return state != 0 && now - pullAt < 1000; }
    }

    // ================================================================ Blackjack
    static final class Blackjack implements Games.Game {
        final int players;
        final Cards cards;
        final int[] hand = new int[12], dealer = new int[12];
        int hn, dn, turn = -1, state; // 0 ready, 1 player, 2 result
        boolean busted, natural;
        int outcome; // 1 win, 0 push, -1 loss

        Blackjack(int players, Random rng) { this.players = players; cards = new Cards(rng); }

        static int value(int[] h, int n) {
            int sum = 0, aces = 0;
            for (int i = 0; i < n; i++) {
                int r = Cards.rank(h[i]);
                if (r == 0) { aces++; sum += 11; } else sum += Math.min(10, r + 1);
            }
            while (sum > 21 && aces > 0) { sum -= 10; aces--; }
            return sum;
        }

        void deal() {
            hn = 0; dn = 0; busted = false; natural = false;
            hand[hn++] = cards.draw(); dealer[dn++] = cards.draw(); hand[hn++] = cards.draw(); dealer[dn++] = cards.draw();
            state = 1;
            if (value(hand, hn) == 21) { natural = true; finish(); }
        }

        void finish() {
            while (value(dealer, dn) < 17) dealer[dn++] = cards.draw();
            int p = value(hand, hn), d = value(dealer, dn);
            if (busted) outcome = -1;
            else if (natural && !(d == 21 && dn == 2)) outcome = 1;
            else if (d > 21 || p > d) outcome = 1;
            else if (p == d) outcome = 0;
            else outcome = -1;
            state = 2;
        }

        public boolean key(int k, long now) {
            if (state == 1) {
                if (Games.ok(k) || isUp(k)) {
                    hand[hn++] = cards.draw();
                    if (value(hand, hn) > 21) { busted = true; finish(); }
                    return true;
                }
                if (isDown(k)) { finish(); return true; }
                return false;
            }
            if (!Games.ok(k)) return false;
            turn = (turn + 1) % players;
            deal();
            return true;
        }

        public void draw(Canvas c, Ui ui, long now) {
            Games.stage(c, ui, "BLACKJACK", turn < 0 ? null : Games.who(turn));
            if (turn < 0) {
                ui.text(c, "BEAT THE DEALER TO 21", Ui.W / 2f, 560, 84, Chrome.CREAM, Chrome.SLAB, Paint.Align.CENTER);
                ui.caps(c, "PRESS OK TO DEAL THE FIRST PLAYER", Ui.W / 2f, 640, 28, Chrome.GOLD2, 6, Paint.Align.CENTER);
                return;
            }
            boolean hide = state == 1;
            ui.caps(c, "DEALER" + (hide ? "" : "  " + value(dealer, dn)), 330, 250, 28, Chrome.GOLD2, 6, Paint.Align.LEFT);
            for (int i = 0; i < dn; i++) Cards.draw(ui, c, dealer[i], 330 + i * 110, 270, 150, 210, !(hide && i == 1));
            ui.caps(c, Games.who(turn) + "  " + value(hand, hn), 330, 560, 28, Chrome.GOLD2, 6, Paint.Align.LEFT);
            for (int i = 0; i < hn; i++) Cards.draw(ui, c, hand[i], 330 + i * 110, 580, 150, 210, true);
            if (state == 2) {
                String big = natural && outcome == 1 ? "BLACKJACK" : busted ? "BUST" : outcome == 1 ? "YOU WIN" : outcome == 0 ? "PUSH" : "DEALER WINS";
                String small = outcome == 1 ? Games.who(turn) + " GIVES OUT " + (natural ? "3" : "2") + " SIPS" : outcome == 0 ? "NOBODY DRINKS" : Games.who(turn) + " DRINKS 2 SIPS";
                Chrome.card(c, ui, 1250, 400, 1760, 660);
                ui.text(c, big, 1505, 520, big.length() > 9 ? 54 : 66, outcome == 1 ? Chrome.PURPLE : Chrome.INK, Chrome.SLAB, Paint.Align.CENTER);
                ui.caps(c, small, 1505, 590, 22, Chrome.MUTED, 4, Paint.Align.CENTER);
            }
        }

        public String hint() { return state == 1 ? "OK  HIT      DOWN  STAND" : state == 2 ? "OK  NEXT PLAYER" : "OK  DEAL"; }
        public boolean animating(long now) { return false; }
    }

    // ================================================================ Spin the Bottle
    static final class Bottle implements Games.Game {
        final int players;
        final Random rng;
        float angle, endAngle;
        int target = -1, state; // 0 idle 1 spin 2 result
        long spinAt;
        static final long MS = 5000;

        Bottle(int players, Random rng) { this.players = players; this.rng = rng; }

        public boolean key(int k, long now) {
            if (!Games.ok(k)) return false;
            if (state == 1) return true;
            target = rng.nextInt(players);
            float turns = 360f * (4 + rng.nextInt(3));
            float want = target * 360f / players + (rng.nextFloat() - 0.5f) * (360f / players) * 0.5f;
            from = angle;
            endAngle = from + turns + ((want - from) % 360f + 360f) % 360f;
            spinAt = now; state = 1;
            return true;
        }

        float from;

        public void draw(Canvas c, Ui ui, long now) {
            if (state == 1 && now - spinAt >= MS) { state = 2; angle = endAngle % 360f; }
            Games.stage(c, ui, "SPIN THE BOTTLE", state == 2 ? Games.who(target) : null);
            float cx = 640, cy = 580;
            float cur = state == 1 ? from + (endAngle - from) * ease(Math.min(1f, (now - spinAt) / (float) MS)) : angle;
            float R = 290;
            ui.p.setStyle(Paint.Style.FILL);
            ui.p.setColor(Chrome.PURPLE3);
            c.drawCircle(cx, cy, R + 40, ui.p);
            ui.p.setStyle(Paint.Style.STROKE);
            ui.p.setStrokeWidth(4);
            ui.p.setColor(Chrome.GOLD);
            c.drawCircle(cx, cy, R + 40, ui.p);
            for (int i = 0; i < players; i++) {
                double a = Math.toRadians(-90 + i * 360.0 / players);
                float px = cx + (float) Math.cos(a) * R, py = cy + (float) Math.sin(a) * R;
                Tutorials.person(c, ui, px, py - 20, 34, i, state == 2 && i == target);
                ui.caps(c, String.valueOf(i + 1), px, py + 78, 22, Chrome.CREAM, 2, Paint.Align.CENTER);
            }
            c.save();
            c.translate(cx, cy);
            c.rotate(cur);
            bottle(c, ui);
            c.restore();
            float px = 1360;
            if (state == 0) { Chrome.card(c, ui, 1100, 420, 1760, 640); ui.text(c, "SPIN IT", px, 540, 64, Chrome.PURPLE, Chrome.SLAB, Paint.Align.CENTER); ui.caps(c, "WHOEVER IT POINTS AT DRINKS", px, 596, 20, Chrome.MUTED, 4, Paint.Align.CENTER); }
            if (state == 1) { Chrome.card(c, ui, 1100, 420, 1760, 640); ui.text(c, "...", px, 560, 90, Chrome.PURPLE, Chrome.SLAB, Paint.Align.CENTER); }
            if (state == 2) {
                Chrome.card(c, ui, 1100, 420, 1760, 640, Chrome.GOLD2, 10);
                ui.text(c, Games.who(target), px, 520, 58, Chrome.INK, Chrome.SLAB, Paint.Align.CENTER);
                ui.text(c, "DRINKS", px, 584, 46, Chrome.PURPLE, Chrome.SLAB, Paint.Align.CENTER);
                ui.caps(c, "OR TAKES A DARE", px, 618, 16, Chrome.INK, 4, Paint.Align.CENTER);
            }
        }

        static float ease(float t) { return 1 - (1 - t) * (1 - t) * (1 - t) * (1 - t); }

        void bottle(Canvas c, Ui ui) {
            // points up at angle 0. A body, a shoulder and a neck, flat colours like a print.
            ui.p.setStyle(Paint.Style.FILL);
            ui.p.setColor(0xff0b0612);
            c.drawRoundRect(new RectF(-52 + 7, -20 + 7, 52 + 7, 150 + 7), 26, 26, ui.p);
            ui.p.setColor(GREEN);
            c.drawRoundRect(new RectF(-52, -20, 52, 150), 26, 26, ui.p);
            path.reset();
            path.moveTo(-52, -20); path.lineTo(-20, -140); path.lineTo(20, -140); path.lineTo(52, -20); path.close();
            c.drawPath(path, ui.p);
            ui.p.setColor(Chrome.GOLD);
            c.drawRect(-22, -190, 22, -140, ui.p);
            ui.p.setColor(Chrome.PAPER);
            c.drawRect(-52, 30, 52, 110, ui.p);
            ui.text(c, "Λ", 0, 92, 62, Chrome.PURPLE, Chrome.SLAB, Paint.Align.CENTER);
            ui.p.setColor(0x55ffffff);
            c.drawRect(-38, 40, -30, 140, ui.p);
        }

        public String hint() { return state == 1 ? "" : "OK  SPIN"; }
        public boolean animating(long now) { return state == 1; }
    }

    // ================================================================ Lucky Seven
    static final class Seven implements Games.Game {
        final int players;
        final Random rng;
        int turn, pick = 1, a = 1, b = 1, state; // pick 0 under, 1 seven, 2 over; state 0 bet 1 roll 2 result
        long rollAt;
        static final long MS = 1300;

        Seven(int players, Random rng) { this.players = players; this.rng = rng; }

        public boolean key(int k, long now) {
            if (state == 0) {
                if (isLeft(k)) pick = 0; else if (isUp(k)) pick = 1; else if (isRight(k)) pick = 2;
                else if (Games.ok(k)) { a = 1 + rng.nextInt(6); b = 1 + rng.nextInt(6); rollAt = now; state = 1; }
                else return false;
                return true;
            }
            if (state == 2 && Games.ok(k)) { turn = (turn + 1) % players; state = 0; pick = 1; return true; }
            return state == 1;
        }

        public void draw(Canvas c, Ui ui, long now) {
            if (state == 1 && now - rollAt >= MS) state = 2;
            Games.stage(c, ui, "LUCKY SEVEN", Games.who(turn));
            boolean rolling = state == 1;
            int da = rolling ? 1 + (int) ((now / 70) % 6) : a, db = rolling ? 1 + (int) ((now / 55 + 2) % 6) : b;
            float w = rolling ? (float) Math.sin(now / 40.0) * 14 : 0;
            Chrome.card(c, ui, 250, 250, 1020, 760, Chrome.PAPER2, 12);
            Tutorials.die(c, ui, 500, 440 + w, 230, state == 0 ? 3 : da);
            Tutorials.die(c, ui, 780, 440 - w, 230, state == 0 ? 4 : db);
            if (state == 2) ui.text(c, String.valueOf(a + b), 635, 690, 110, Chrome.PURPLE, Chrome.SLAB, Paint.Align.CENTER);
            float x = 1120;
            ui.caps(c, "CALL IT", x, 300, 26, Chrome.GOLD2, 6, Paint.Align.LEFT);
            Chrome.ticket(c, ui, "UNDER 7", x + 280, 400, 560, 100, pick == 0);
            Chrome.ticket(c, ui, "SEVEN", x + 280, 530, 560, 100, pick == 1);
            Chrome.ticket(c, ui, "OVER 7", x + 280, 660, 560, 100, pick == 2);
            ui.caps(c, "RIGHT GIVES 2.  SEVEN GIVES 5.  WRONG DRINKS 2.", x + 280, 744, 17, Chrome.CREAM, 2, Paint.Align.CENTER);
            if (state == 2) {
                int s = a + b;
                boolean win = (pick == 0 && s < 7) || (pick == 1 && s == 7) || (pick == 2 && s > 7);
                verdict(c, ui, win ? (pick == 1 ? "LUCKY SEVEN" : "YOU CALLED IT") : "MISSED", win ? Games.who(turn) + " GIVES OUT " + sipWord(pick == 1 ? 5 : 2) : Games.who(turn) + " DRINKS 2 SIPS", win, 250, 1020, 790, 930);
            }
        }

        public String hint() { return state == 0 ? "LEFT  UNDER      UP  SEVEN      RIGHT  OVER      OK  ROLL" : state == 2 ? "OK  NEXT PLAYER" : ""; }
        public boolean animating(long now) { return state == 1; }
    }
}
