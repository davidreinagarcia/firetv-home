package com.fireframe.home;

import android.graphics.*;
import android.view.KeyEvent;
import java.util.Random;

// The rest of the drinking games. Same rules as Games: the Fire TV remote only.
final class MoreGames {
    private static final int RED = 0xffe4572e;

    static int[] shuffled(int n, Random rng) {
        int[] o = new int[n];
        for (int i = 0; i < n; i++) o[i] = i;
        for (int i = n - 1; i > 0; i--) {
            int j = rng.nextInt(i + 1);
            int t = o[i]; o[i] = o[j]; o[j] = t;
        }
        return o;
    }

    // ---------------------------------------------------------------- Guess the Card
    // One face down card. Guess its rank in three tries, with higher and lower hints.
    static final class Guess implements Games.Game {
        final int players;
        final Cards cards;
        int target, turn, guess = 6, tries;
        boolean resolved, won;
        String hint = "";

        Guess(int players, Random rng) { this.players = players; cards = new Cards(rng); target = cards.draw(); }

        public boolean key(int k, long now) {
            if (resolved) {
                if (!Games.ok(k)) return false;
                turn = (turn + 1) % players;
                target = cards.draw(); tries = 0; guess = 6; hint = ""; resolved = false; won = false;
                return true;
            }
            switch (k) {
                case KeyEvent.KEYCODE_DPAD_UP: case KeyEvent.KEYCODE_DPAD_RIGHT: guess = Math.min(12, guess + 1); return true;
                case KeyEvent.KEYCODE_DPAD_DOWN: case KeyEvent.KEYCODE_DPAD_LEFT: guess = Math.max(0, guess - 1); return true;
                default:
                    if (!Games.ok(k)) return false;
            }
            tries++;
            int r = Cards.rank(target);
            if (guess == r) { resolved = true; won = true; }
            else if (tries >= 3) { resolved = true; }
            else hint = guess < r ? "HIGHER" : "LOWER";
            return true;
        }

        public void draw(Canvas c, Ui ui, long now) {
            Games.stage(c, ui, "FUCK THE DEALER", Games.who(turn));
            Cards.draw(ui, c, target, 330, 250, 400, 560, resolved);
            float x = 900;
            if (resolved) {
                int sips = 4 - tries;
                ui.text(c, won ? "NAILED IT" : "MISSED", x, 440, 118, won ? Brand.YELLOW : Brand.PAPER, Brand.BLOCK, Paint.Align.LEFT);
                String m = won ? Games.who(turn) + " gives out " + sips + (sips == 1 ? " sip." : " sips.")
                    : Games.who(turn) + " drinks 3 sips. The card was a " + Cards.RANK[Cards.rank(target)] + ".";
                ui.wrap(c, m, x, 540, 860, 48, 66, Brand.PAPER, ui.body, Paint.Align.LEFT);
                return;
            }
            ui.caps(c, "YOUR GUESS", x, 310, 28, Brand.GOLD, 6, Paint.Align.LEFT);
            ui.text(c, Cards.RANK[guess], x + 150, 650, 260, Brand.PAPER, Brand.BLOCK, Paint.Align.CENTER);
            ui.p.setStyle(Paint.Style.FILL);
            ui.p.setColor(Brand.YELLOW);
            Path up = new Path();
            up.moveTo(x + 150, 350); up.lineTo(x + 210, 415); up.lineTo(x + 90, 415); up.close();
            c.drawPath(up, ui.p);
            ui.p.setColor(Brand.GOLD);
            Path dn = new Path();
            dn.moveTo(x + 150, 830); dn.lineTo(x + 210, 765); dn.lineTo(x + 90, 765); dn.close();
            c.drawPath(dn, ui.p);
            if (hint.length() > 0) ui.text(c, hint, x + 380, 520, 96, hint.equals("HIGHER") ? Brand.YELLOW : Brand.PAPER, Brand.BLOCK, Paint.Align.LEFT);
            ui.caps(c, "TRIES", x + 380, 640, 26, Brand.GOLD, 6, Paint.Align.LEFT);
            for (int i = 0; i < 3; i++) ui.rect(c, x + 380 + i * 70, 664, x + 430 + i * 70, 714, i < tries ? RED : Brand.PANEL);
        }

        public String hint() { return resolved ? "OK  NEXT PLAYER" : "UP DOWN  CHANGE RANK      OK  LOCK IT IN"; }
        public boolean animating(long now) { return false; }
    }

    // ---------------------------------------------------------------- Three Man
    static final class Three implements Games.Game {
        final int players;
        final Random rng;
        int turn = -1, a = 1, b = 1, threeMan = -1;
        boolean rolled, hitsThreeMan;
        long rollAt;
        static final long ROLL_MS = 1000;

        Three(int players, Random rng) { this.players = players; this.rng = rng; }

        public boolean key(int k, long now) {
            if (!Games.ok(k)) return false;
            if (rolled && now - rollAt < ROLL_MS) return true;
            turn = (turn + 1) % players;
            a = 1 + rng.nextInt(6); b = 1 + rng.nextInt(6);
            rollAt = now; rolled = true;
            hitsThreeMan = a + b == 3 && threeMan >= 0 && threeMan != turn;
            oldThree = threeMan;
            if (a + b == 3) threeMan = turn;
            return true;
        }

        public void draw(Canvas c, Ui ui, long now) {
            Games.stage(c, ui, "THREE MAN", rolled ? Games.who(turn) : null);
            if (!rolled) {
                Tutorials.die(c, ui, 700, 440, 220, 4);
                Tutorials.die(c, ui, 960, 440, 220, 2);
                ui.text(c, "PRESS OK TO ROLL", Ui.W / 2f, 760, 90, Brand.PAPER, Brand.BLOCK, Paint.Align.CENTER);
                return;
            }
            long e = now - rollAt;
            boolean rolling = e < ROLL_MS;
            int da = rolling ? 1 + (int) ((now / 70) % 6) : a, db = rolling ? 1 + (int) ((now / 55 + 2) % 6) : b;
            float w = rolling ? (float) Math.sin(now / 40.0) * 12 : 0;
            Tutorials.die(c, ui, 420, 440 + w, 220, da);
            Tutorials.die(c, ui, 690, 440 - w, 220, db);
            if (rolling) return;
            int sum = a + b;
            ui.text(c, String.valueOf(sum), 555, 790, 110, Brand.YELLOW, Brand.BLOCK, Paint.Align.CENTER);
            ui.text(c, Prompts2.THREE_TITLE[sum].toUpperCase(), 900, 400, 100, Brand.PAPER, Brand.BLOCK, Paint.Align.LEFT);
            ui.rect(c, 902, 428, 1120, 434, Brand.GOLD);
            ui.wrap(c, Prompts2.THREE_RULE[sum], 900, 510, 900, 44, 62, Brand.PAPER, ui.body, Paint.Align.LEFT);
            int y = 760;
            if (a == b) {
                ui.wrap(c, "DOUBLES: give out " + (a * 2 > 6 ? 6 : a * 2) + " extra sips.", 900, y, 900, 42, 58, Brand.YELLOW, ui.bold, Paint.Align.LEFT);
                y += 70;
            }
            if (hitsThreeMan) ui.wrap(c, "A three came up. " + Games.who(prevThree()) + " the old Three Man drinks.", 900, y, 900, 42, 58, Brand.YELLOW, ui.bold, Paint.Align.LEFT);
            if (threeMan >= 0) ui.caps(c, "THREE MAN  " + Games.who(threeMan), Ui.W - Ui.SAFE_X - 24, Ui.H - Ui.SAFE_Y - 70, 26, Brand.GOLD, 5, Paint.Align.RIGHT);
        }

        int oldThree = -1;
        private int prevThree() { return oldThree; }

        public String hint() { return "OK  ROLL"; }
        public boolean animating(long now) { return rolled && now - rollAt < ROLL_MS + 50; }
    }

    // ---------------------------------------------------------------- Perfect Ten
    static final class Ten implements Games.Game {
        final int players;
        final double[] diff;
        final double[] secs;
        int turn, state; // 0 ready, 1 running, 2 result, 3 round summary
        long start;

        Ten(int players) { this.players = players; diff = new double[players]; secs = new double[players]; }

        public boolean key(int k, long now) {
            if (!Games.ok(k)) return false;
            switch (state) {
                case 0: start = now; state = 1; break;
                case 1:
                    secs[turn] = (now - start) / 1000.0;
                    diff[turn] = Math.abs(secs[turn] - 10.0);
                    state = 2;
                    break;
                case 2:
                    if (turn == players - 1) state = 3; else { turn++; state = 0; }
                    break;
                default:
                    turn = 0; state = 0;
            }
            return true;
        }

        static String fmt(double v) { return String.format(java.util.Locale.US, "%.2f", v); }

        public void draw(Canvas c, Ui ui, long now) {
            Games.stage(c, ui, "PERFECT TEN", state == 3 ? "ROUND OVER" : Games.who(turn));
            if (state == 3) { summary(c, ui); return; }
            double e = state == 1 ? (now - start) / 1000.0 : 0;
            String big; int col = Brand.PAPER; String cap;
            if (state == 0) { big = "0.00"; cap = "PRESS OK TO START THE CLOCK"; col = Brand.GOLD; }
            else if (state == 1) {
                if (e < 3.0) { big = fmt(e); cap = "RUNNING"; }
                else { big = "?.??"; cap = "KEEP COUNTING. OK AT TEN."; col = Brand.GOLD; }
            } else {
                big = fmt(secs[turn]);
                col = diff[turn] < 0.15 ? Brand.YELLOW : Brand.PAPER;
                cap = (secs[turn] >= 10 ? "OVER BY " : "UNDER BY ") + fmt(diff[turn]) + " SECONDS";
            }
            ui.text(c, big, Ui.W / 2f, 600, 330, col, Brand.BLOCK, Paint.Align.CENTER);
            ui.caps(c, cap, Ui.W / 2f, 700, 34, Brand.GOLD, 7, Paint.Align.CENTER);
            ui.caps(c, "TARGET  10.00", Ui.W / 2f, 300, 30, Brand.GOLD, 8, Paint.Align.CENTER);
        }

        private void summary(Canvas c, Ui ui) {
            int best = 0, worst = 0;
            for (int i = 1; i < players; i++) { if (diff[i] < diff[best]) best = i; if (diff[i] > diff[worst]) worst = i; }
            ui.text(c, Games.who(worst) + " DRINKS 3", Ui.SAFE_X + 24, 330, 80, Brand.PAPER, Brand.BLOCK, Paint.Align.LEFT);
            ui.text(c, Games.who(best) + " GIVES OUT 3", Ui.SAFE_X + 24, 420, 60, Brand.YELLOW, Brand.BLOCK, Paint.Align.LEFT);
            for (int i = 0; i < players; i++) {
                float x = Ui.SAFE_X + 24 + (i / 6) * 760, y = 520 + (i % 6) * 62;
                int col = i == best ? Brand.YELLOW : i == worst ? RED : Brand.PAPER;
                ui.text(c, Games.who(i), x, y, 38, col, ui.bold, Paint.Align.LEFT);
                ui.text(c, fmt(secs[i]) + "  (" + fmt(diff[i]) + " off)", x + 280, y, 38, col, ui.body, Paint.Align.LEFT);
            }
        }

        public String hint() { return state == 0 ? "OK  START" : state == 1 ? "OK  STOP" : state == 2 ? "OK  NEXT PLAYER" : "OK  NEW ROUND"; }
        public boolean animating(long now) { return state == 1; }
    }

    // ---------------------------------------------------------------- Time Bomb
    static final class Bomb implements Games.Game {
        final int players;
        final Random rng;
        int turn, state; // 0 waiting, 1 ticking, 2 exploded
        long lit, fuse, boomAt, passAt;

        Bomb(int players, Random rng) { this.players = players; this.rng = rng; }

        public boolean key(int k, long now) {
            if (!Games.ok(k)) return false;
            if (state == 0) { state = 1; lit = now; fuse = 9000 + rng.nextInt(28000); passAt = now; }
            else if (state == 1) {
                if (now - lit >= fuse) { state = 2; boomAt = now; return true; }
                turn = (turn + 1) % players; passAt = now;
            } else if (state == 2) {
                if (now - boomAt < 1200) return true;
                state = 0; turn = (turn + 1) % players;
            }
            return true;
        }

        public void draw(Canvas c, Ui ui, long now) {
            if (state == 1 && now - lit >= fuse) { state = 2; boomAt = now; }
            Games.stage(c, ui, "TIME BOMB", Games.who(turn));
            float cx = Ui.W / 2f, cy = 600;
            if (state == 2) {
                float t = Math.min(1f, (now - boomAt) / 700f);
                ui.p.setStyle(Paint.Style.FILL);
                ui.p.setColor(Brand.YELLOW);
                c.drawCircle(cx, cy, 120 + 480 * t, ui.p);
                ui.p.setColor(RED);
                c.drawCircle(cx, cy, 80 + 330 * t, ui.p);
                if (t >= 0.5f) {
                    ui.text(c, "BOOM", cx, cy + 30, 190, Brand.INK, Brand.BLOCK, Paint.Align.CENTER);
                }
                if (now - boomAt > 900) {
                    ui.rect(c, 0, 840, Ui.W, 960, Brand.INK);
                    ui.text(c, Games.who(turn) + " DRINKS 3 SIPS", cx, 925, 80, Brand.PAPER, Brand.BLOCK, Paint.Align.CENTER);
                }
                return;
            }
            if (state == 0) {
                drawBomb(c, ui, cx, cy, 1f, 0f, false);
                ui.text(c, "PRESS OK TO LIGHT THE FUSE", cx, 940, 60, Brand.PAPER, Brand.BLOCK, Paint.Align.CENTER);
                return;
            }
            float prog = Math.min(1f, (now - lit) / (float) fuse);
            float rate = 1.4f + 9f * prog * prog;
            float pulse = 0.5f + 0.5f * (float) Math.sin((now - lit) / 1000.0 * rate * Math.PI * 2);
            drawBomb(c, ui, cx, cy, 1f + 0.06f * pulse, pulse * prog, true);
            float bump = Math.max(0f, 1f - (now - passAt) / 350f);
            ui.text(c, Games.who(turn) + " HOLDS IT", cx, 940, 60 + 14 * bump, Brand.PAPER, Brand.BLOCK, Paint.Align.CENTER);
        }

        private void drawBomb(Canvas c, Ui ui, float cx, float cy, float s, float heat, boolean lit) {
            float r = 190 * s;
            ui.p.setStyle(Paint.Style.FILL);
            ui.p.setColor(Ui.mix(Brand.INK, RED, heat));
            c.drawCircle(cx, cy, r, ui.p);
            ui.p.setColor(0x26ffffff);
            c.drawCircle(cx - r * 0.35f, cy - r * 0.35f, r * 0.25f, ui.p);
            ui.rect(c, cx - 36, cy - r - 34, cx + 36, cy - r + 14, Brand.GOLD);
            ui.p.setStyle(Paint.Style.STROKE);
            ui.p.setStrokeWidth(12);
            ui.p.setColor(Brand.GOLD);
            Path f = new Path();
            f.moveTo(cx, cy - r - 30);
            f.quadTo(cx + 60, cy - r - 90, cx + 120, cy - r - 60);
            c.drawPath(f, ui.p);
            ui.p.setStyle(Paint.Style.FILL);
            if (lit) {
                ui.p.setColor(Brand.YELLOW);
                c.drawCircle(cx + 120, cy - r - 60, 18 + 10 * heat, ui.p);
                ui.p.setColor(Brand.PAPER);
                c.drawCircle(cx + 120, cy - r - 60, 7, ui.p);
            }
        }

        public String hint() { return state == 0 ? "OK  LIGHT IT" : state == 1 ? "OK  PASS IT ON" : "OK  NEW BOMB"; }
        public boolean animating(long now) { return state != 0; }
    }

    // ---------------------------------------------------------------- Categories
    static final class Categories implements Games.Game {
        final int players;
        final int[] order;
        int cat, turn = -1, answers, state; // 0 ready, 1 playing, 2 failed
        long turnStart;
        boolean timedOut;

        final String[] bank = Banks.categories();

        Categories(int players, Random rng) { this.players = players; order = shuffled(bank.length, rng); }

        long limit() { return Math.max(3500, 6000 - 250L * answers); }

        public boolean key(int k, long now) {
            tick(now);
            if (state == 1 && k == KeyEvent.KEYCODE_DPAD_DOWN) { state = 2; timedOut = false; return true; }
            if (!Games.ok(k)) return false;
            switch (state) {
                case 0:
                    turn = (turn + 1) % players; state = 1; turnStart = now; break;
                case 1:
                    answers++; turn = (turn + 1) % players; turnStart = now; break;
                default:
                    cat = (cat + 1) % order.length; answers = 0; state = 0;
            }
            return true;
        }

        void tick(long now) {
            if (state == 1 && now - turnStart > limit()) { state = 2; timedOut = true; }
        }

        public void draw(Canvas c, Ui ui, long now) {
            tick(now);
            Games.stage(c, ui, "CATEGORIES", state == 0 ? null : Games.who(turn));
            ui.rect(c, 240, 250, Ui.W - 240, 640, Brand.PANEL);
            ui.frame(c, 240, 250, Ui.W - 240, 640, Brand.GOLD, 6);
            ui.caps(c, "CATEGORY", Ui.W / 2f, 320, 28, Brand.GOLD, 8, Paint.Align.CENTER);
            Games.chip(c, ui, bank[order[cat]], 280, 296);
            ui.wrap(c, Banks.text(bank[order[cat]]).toUpperCase(), Ui.W / 2f, 500, 1300, 120, 130, Brand.PAPER, Brand.BLOCK, Paint.Align.CENTER);
            if (state == 0) {
                ui.text(c, "PRESS OK, THEN NAME ONE", Ui.W / 2f, 800, 70, Brand.PAPER, Brand.BLOCK, Paint.Align.CENTER);
            } else if (state == 1) {
                float left = Math.max(0, 1f - (now - turnStart) / (float) limit());
                ui.rect(c, 240, 700, Ui.W - 240, 746, Brand.SELECTED);
                ui.rect(c, 240, 700, 240 + (Ui.W - 480) * left, 746, left < 0.3f ? RED : Brand.YELLOW);
                ui.text(c, Games.who(turn) + ", GO", Ui.W / 2f, 850, 80, Brand.PAPER, Brand.BLOCK, Paint.Align.CENTER);
                ui.caps(c, answers + " ANSWERS SO FAR", Ui.W / 2f, 920, 26, Brand.GOLD, 6, Paint.Align.CENTER);
            } else {
                ui.text(c, (timedOut ? "TIME UP" : "GAVE UP") + ", " + Games.who(turn) + " DRINKS", Ui.W / 2f, 800, 76, Brand.YELLOW, Brand.BLOCK, Paint.Align.CENTER);
                ui.caps(c, answers + " ANSWERS BEFORE IT BROKE", Ui.W / 2f, 880, 26, Brand.GOLD, 6, Paint.Align.CENTER);
            }
        }

        public String hint() { return state == 0 ? "OK  START" : state == 1 ? "OK  NEXT PLAYER      DOWN  GIVE UP" : "OK  NEW CATEGORY"; }
        public boolean animating(long now) { return state == 1; }
    }

    // ---------------------------------------------------------------- Would You Rather
    static final class Rather implements Games.Game {
        final int[] order;
        int pos = -1;
        long countFrom;

        final String[] bank = Banks.rather();

        Rather(Random rng) { order = shuffled(bank.length, rng); }

        public boolean key(int k, long now) {
            if (!Games.ok(k)) return false;
            if (countFrom != 0 && now - countFrom < 3000) return true;
            pos = (pos + 1) % order.length;
            countFrom = now;
            return true;
        }

        public void draw(Canvas c, Ui ui, long now) {
            Games.stage(c, ui, "WOULD YOU RATHER", pos < 0 ? null : (pos + 1) + " OF " + order.length);
            if (pos < 0) {
                ui.text(c, "Press OK for the first question", Ui.W / 2f, 560, 80, Brand.PAPER, Brand.BLOCK, Paint.Align.CENTER);
                return;
            }
            String[] two = Banks.text(bank[order[pos]]).split("\\|");
            ui.rect(c, Ui.SAFE_X + 24, 230, Ui.W / 2f - 12, 800, Brand.PURPLE);
            ui.rect(c, Ui.W / 2f + 12, 230, Ui.W - Ui.SAFE_X - 24, 800, Brand.GREEN);
            ui.wrap(c, two[0].toUpperCase(), (Ui.SAFE_X + 24 + Ui.W / 2f - 12) / 2, 470, 720, 70, 86, Brand.PAPER, Brand.BLOCK, Paint.Align.CENTER);
            ui.wrap(c, two[1].toUpperCase(), (Ui.W / 2f + 12 + Ui.W - Ui.SAFE_X - 24) / 2, 470, 720, 70, 86, Brand.PAPER, Brand.BLOCK, Paint.Align.CENTER);
            Games.chip(c, ui, bank[order[pos]], Ui.SAFE_X + 54, 270);
            ui.p.setStyle(Paint.Style.FILL);
            ui.p.setColor(Brand.INK);
            c.drawCircle(Ui.W / 2f, 515, 62, ui.p);
            ui.text(c, "OR", Ui.W / 2f, 538, 60, Brand.YELLOW, Brand.BLOCK, Paint.Align.CENTER);
            long e = now - countFrom;
            String big = e < 1000 ? "3" : e < 2000 ? "2" : e < 3000 ? "1" : "POINT LEFT OR RIGHT";
            ui.text(c, big, Ui.W / 2f, 920, e < 3000 ? 110 : 66, e < 3000 ? Brand.GOLD : Brand.YELLOW, Brand.BLOCK, Paint.Align.CENTER);
            if (e >= 3000) ui.caps(c, "THE SMALLER GROUP DRINKS", Ui.W / 2f, 970, 26, Brand.GOLD, 6, Paint.Align.CENTER);
        }

        public String hint() { return "OK  NEXT QUESTION"; }
        public boolean animating(long now) { return countFrom != 0 && now - countFrom < 3100; }
    }

    // ---------------------------------------------------------------- Truth or Dare
    static final class TruthDare implements Games.Game {
        final int players;
        final String[] truthBank = Banks.truths(), dareBank = Banks.dares();
        final int[] truths, dares;
        int tp, dp, turn, state; // 0 choose, 1 shown
        boolean truth;

        TruthDare(int players, Random rng) {
            this.players = players;
            truths = shuffled(truthBank.length, rng);
            dares = shuffled(dareBank.length, rng);
        }

        public boolean key(int k, long now) {
            if (state == 0) {
                if (k == KeyEvent.KEYCODE_DPAD_LEFT) { truth = true; state = 1; return true; }
                if (k == KeyEvent.KEYCODE_DPAD_RIGHT) { truth = false; state = 1; return true; }
                return false;
            }
            if (!Games.ok(k)) return false;
            if (truth) tp = (tp + 1) % truths.length; else dp = (dp + 1) % dares.length;
            turn = (turn + 1) % players;
            state = 0;
            return true;
        }

        public void draw(Canvas c, Ui ui, long now) {
            Games.stage(c, ui, "TRUTH OR DARE", Games.who(turn));
            if (state == 0) {
                ui.rect(c, Ui.SAFE_X + 24, 260, Ui.W / 2f - 12, 820, Brand.PURPLE);
                ui.rect(c, Ui.W / 2f + 12, 260, Ui.W - Ui.SAFE_X - 24, 820, Brand.GREEN);
                ui.text(c, "TRUTH", (Ui.SAFE_X + 24 + Ui.W / 2f - 12) / 2, 580, 150, Brand.PAPER, Brand.BLOCK, Paint.Align.CENTER);
                ui.text(c, "DARE", (Ui.W / 2f + 12 + Ui.W - Ui.SAFE_X - 24) / 2, 580, 150, Brand.PAPER, Brand.BLOCK, Paint.Align.CENTER);
                ui.caps(c, "LEFT", (Ui.SAFE_X + 24 + Ui.W / 2f - 12) / 2, 680, 30, Brand.YELLOW, 8, Paint.Align.CENTER);
                ui.caps(c, "RIGHT", (Ui.W / 2f + 12 + Ui.W - Ui.SAFE_X - 24) / 2, 680, 30, Brand.YELLOW, 8, Paint.Align.CENTER);
                return;
            }
            String raw = truth ? truthBank[truths[tp]] : dareBank[dares[dp]];
            String t = Banks.text(raw);
            ui.rect(c, 240, 250, Ui.W - 240, 850, Brand.PANEL);
            ui.frame(c, 240, 250, Ui.W - 240, 850, truth ? Brand.PURPLE : Brand.GREEN, 10);
            ui.caps(c, truth ? "TRUTH" : "DARE", Ui.W / 2f, 340, 34, Brand.YELLOW, 10, Paint.Align.CENTER);
            Games.chip(c, ui, raw, 280, 296);
            ui.wrap(c, t, Ui.W / 2f, 520, 1300, 78, 106, Brand.PAPER, ui.bold, Paint.Align.CENTER);
            ui.caps(c, "DO IT OR DRINK 3 SIPS", Ui.W / 2f, 790, 30, Brand.GOLD, 7, Paint.Align.CENTER);
        }

        public String hint() { return state == 0 ? "LEFT  TRUTH      RIGHT  DARE" : "OK  NEXT PLAYER"; }
        public boolean animating(long now) { return false; }
    }

    // ---------------------------------------------------------------- Back to the TV
    // The guesser sits with their back to the screen. Everyone else describes the word.
    static final class BackToTv implements Games.Game {
        final int players;
        final int[] order;
        int pos, turn = -1, right, skipped, state; // 0 ready, 1 playing, 2 summary
        long start;
        static final long LIMIT = 60000;

        final String[] bank = Banks.charades();

        BackToTv(int players, Random rng) { this.players = players; order = shuffled(bank.length, rng); }

        public boolean key(int k, long now) {
            tick(now);
            if (state == 1 && k == KeyEvent.KEYCODE_DPAD_DOWN) { skipped++; pos = (pos + 1) % order.length; return true; }
            if (!Games.ok(k)) return false;
            switch (state) {
                case 0: turn = (turn + 1) % players; right = 0; skipped = 0; start = now; state = 1; break;
                case 1: right++; pos = (pos + 1) % order.length; break;
                default: state = 0;
            }
            return true;
        }

        void tick(long now) { if (state == 1 && now - start >= LIMIT) state = 2; }

        public void draw(Canvas c, Ui ui, long now) {
            tick(now);
            Games.stage(c, ui, "BACK TO THE TV", state == 0 && turn < 0 ? null : Games.who(state == 0 ? (turn + 1) % players : turn));
            if (state == 0) {
                ui.text(c, "GUESSER, TURN AROUND", Ui.W / 2f, 520, 110, Brand.PAPER, Brand.BLOCK, Paint.Align.CENTER);
                ui.wrap(c, "Back to the screen. Everyone else describes the word. When ready, press OK.", Ui.W / 2f, 640, 1200, 42, 60, Brand.GOLD, ui.body, Paint.Align.CENTER);
                return;
            }
            if (state == 2) {
                String res = right >= 8 ? Games.who(turn) + " GIVES OUT 3 SIPS" : right < 4 ? Games.who(turn) + " DRINKS 3 SIPS" : "NO DRINKS THIS ROUND";
                ui.text(c, right + " RIGHT", Ui.W / 2f, 470, 210, Brand.YELLOW, Brand.BLOCK, Paint.Align.CENTER);
                ui.caps(c, skipped + " SKIPPED", Ui.W / 2f, 560, 32, Brand.GOLD, 8, Paint.Align.CENTER);
                ui.text(c, res, Ui.W / 2f, 740, 80, Brand.PAPER, Brand.BLOCK, Paint.Align.CENTER);
                return;
            }
            float left = Math.max(0f, 1f - (now - start) / (float) LIMIT);
            ui.rect(c, Ui.SAFE_X + 24, 200, Ui.W - Ui.SAFE_X - 24, 232, Brand.SELECTED);
            ui.rect(c, Ui.SAFE_X + 24, 200, Ui.SAFE_X + 24 + (Ui.W - 2 * Ui.SAFE_X - 48) * left, 232, left < 0.25f ? RED : Brand.YELLOW);
            Games.chip(c, ui, bank[order[pos]], Ui.SAFE_X + 54, 296);
            ui.wrap(c, Banks.text(bank[order[pos]]).toUpperCase(), Ui.W / 2f, 600, 1500, 120, 150, Brand.PAPER, Brand.BLOCK, Paint.Align.CENTER);
            ui.caps(c, "DESCRIBE IT. DO NOT SAY IT.", Ui.W / 2f, 720, 30, Brand.GOLD, 8, Paint.Align.CENTER);
            ui.text(c, String.valueOf(right), Ui.SAFE_X + 80, 930, 100, Brand.YELLOW, Brand.BLOCK, Paint.Align.LEFT);
            ui.caps(c, "RIGHT", Ui.SAFE_X + 170, 930, 26, Brand.GOLD, 6, Paint.Align.LEFT);
        }

        public String hint() { return state == 0 ? "OK  START THE CLOCK" : state == 1 ? "OK  GOT IT      DOWN  SKIP" : "OK  NEXT GUESSER"; }
        public boolean animating(long now) { return state == 1; }
    }

    // ---------------------------------------------------------------- Heads or Tails
    static final class Coin implements Games.Game {
        final int players;
        final Random rng;
        int turn, call = -1, streak; // call 0 heads, 1 tails
        boolean heads, flipping, landed;
        long flipAt;
        static final long FLIP_MS = 1900;

        Coin(int players, Random rng) { this.players = players; this.rng = rng; }

        public boolean key(int k, long now) {
            if (flipping) return true;
            if (landed) {
                if (!Games.ok(k)) return false;
                turn = (turn + 1) % players; call = -1; landed = false;
                return true;
            }
            if (k == KeyEvent.KEYCODE_DPAD_LEFT) call = 0;
            else if (k == KeyEvent.KEYCODE_DPAD_RIGHT) call = 1;
            else return false;
            heads = rng.nextBoolean(); flipping = true; flipAt = now;
            return true;
        }

        public void draw(Canvas c, Ui ui, long now) {
            if (flipping && now - flipAt >= FLIP_MS) {
                flipping = false; landed = true;
                streak = (call == 0) == heads ? streak + 1 : 0;
            }
            Games.stage(c, ui, "HEADS OR TAILS", Games.who(turn));
            float cx = Ui.W / 2f, cy = 560;
            if (call < 0) {
                ui.p.setStyle(Paint.Style.FILL);
                ui.p.setColor(Brand.GOLD);
                c.drawCircle(cx, cy, 170, ui.p);
                ui.text(c, "?", cx, cy + 66, 200, Brand.INK, Brand.BLOCK, Paint.Align.CENTER);
                ui.text(c, "LEFT  HEADS", Ui.SAFE_X + 220, 930, 56, Brand.PAPER, Brand.BLOCK, Paint.Align.LEFT);
                ui.text(c, "TAILS  RIGHT", Ui.W - Ui.SAFE_X - 220, 930, 56, Brand.PAPER, Brand.BLOCK, Paint.Align.RIGHT);
                return;
            }
            float t = flipping ? Math.min(1f, (now - flipAt) / (float) FLIP_MS) : 1f;
            // the coin ends on the right face: an even number of half turns shows heads
            float shown = (heads ? 6f : 7f) * (1 - (1 - t) * (1 - t));
            float sx = Math.max(0.05f, Math.abs((float) Math.cos(shown * Math.PI)));
            boolean face = ((int) (shown + 1e-3f)) % 2 == 0;
            float lift = flipping ? -260 * (float) Math.sin(Math.PI * t) : 0;
            ui.p.setStyle(Paint.Style.FILL);
            ui.p.setColor(Brand.GOLD);
            c.drawOval(new RectF(cx - 170 * sx, cy - 170 + lift, cx + 170 * sx, cy + 170 + lift), ui.p);
            ui.p.setStyle(Paint.Style.STROKE);
            ui.p.setStrokeWidth(12);
            ui.p.setColor(Brand.YELLOW);
            c.drawOval(new RectF(cx - 142 * sx, cy - 142 + lift, cx + 142 * sx, cy + 142 + lift), ui.p);
            if (sx > 0.25f) {
                c.save();
                c.scale(sx, 1, cx, cy + lift);
                ui.text(c, face ? "H" : "T", cx, cy + 60 + lift, 170, Brand.INK, Brand.BLOCK, Paint.Align.CENTER);
                c.restore();
            }
            ui.caps(c, "CALLED  " + (call == 0 ? "HEADS" : "TAILS"), cx, 270, 34, Brand.GOLD, 8, Paint.Align.CENTER);
            if (landed) {
                boolean ok = (call == 0) == heads;
                ui.text(c, (heads ? "HEADS" : "TAILS") + ", " + (ok ? "RIGHT" : "WRONG"), cx, 880, 90, ok ? Brand.YELLOW : Brand.PAPER, Brand.BLOCK, Paint.Align.CENTER);
                ui.caps(c, ok ? "GIVE OUT 1 SIP" : "DRINK 2 SIPS", cx, 940, 34, Brand.GOLD, 8, Paint.Align.CENTER);
                if (streak > 1) ui.caps(c, "STREAK  " + streak, Ui.W - Ui.SAFE_X - 24, 230, 28, Brand.YELLOW, 6, Paint.Align.RIGHT);
            }
        }

        public String hint() { return flipping ? "" : landed ? "OK  NEXT PLAYER" : "LEFT  HEADS      RIGHT  TAILS"; }
        public boolean animating(long now) { return flipping; }
    }
}
