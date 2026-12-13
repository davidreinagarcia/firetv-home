package com.fireframe.home;

import android.graphics.*;
import android.view.KeyEvent;
import java.util.Random;

// The drinking games. Each one is played with the Fire TV remote only: the D-pad and OK.
final class Games {
    static final String[] NAMES = {"King's Cup", "Ride the Bus", "Never Have I Ever", "Most Likely To", "Wheel of Sips",
        "Fuck the DealerS", "Three Man", "Perfect Ten", "Time Bomb", "Categories", "Would You Rather", "Truth or Dare",
        "Back to the TV", "Heads or Tails", "Derby", "Roulette", "Slot Machine", "Russian Roulette", "Blackjack",
        "Spin the Bottle", "Lucky Seven", "Calendario Azteca", "Confess or Chug"};
    static final String[] BLURBS = {
        "Draw a card, follow the rule. The fourth King drinks the cup.",
        "Four guesses in a row. Miss one and you drink.",
        "Fifty things you may or may not have done.",
        "Count to three, then everybody points.",
        "Spin it. Somebody drinks.",
        "Back to the TV. Dealers bluff, you guess.",
        "Roll two dice. Every total has its own rule.",
        "Stop the clock at exactly ten seconds.",
        "Pass the bomb. Someone holds it when it blows.",
        "Name one before the bar runs out.",
        "Two options. The smaller group drinks.",
        "Answer a truth or do a dare, or drink.",
        "Guess the word your friends describe.",
        "Call the coin. Right, give. Wrong, drink.",
        "Four aces race. Bet sips on your horse.",
        "Red, black or zero. Watch the wheel.",
        "Pull the lever. Match three and give.",
        "One bullet, six chambers. Pull and pray.",
        "Beat the TV dealer to 21.",
        "Spin it. Wherever it points drinks.",
        "Under, over or exactly seven.",
        "Red or black, one card at a time. Miss and drink what is face up.",
        "Say it out loud, or drink. Anything goes."};

    static final int DEALERS = 5; // Fuck the DealerS: its row and card in the menu get the felt and the pixel dollar
    static final int AZTEC = 21; // the Mexican one: its row in the list gets the flag

    interface Game {
        boolean key(int code, long now);
        void draw(Canvas c, Ui ui, long now);
        String hint();
        boolean animating(long now);
    }

    static Game create(int index, int players, Random rng) {
        switch (index) {
            case 0: return new Kings(players, rng);
            case 1: return new Bus(players, rng);
            case 2: return new Deck("NEVER HAVE I EVER", Banks.never(), players, rng, false, "IF YOU HAVE, DRINK");
            case 3: return new Deck("MOST LIKELY TO", Banks.likely(), players, rng, true, "");
            case 4: return new Wheel(players, rng);
            case 5: return new Dealers(players, rng);
            case 6: return new MoreGames.Three(players, rng);
            case 7: return new MoreGames.Ten(players);
            case 8: return new MoreGames.Bomb(players, rng);
            case 9: return new MoreGames.Categories(players, rng);
            case 10: return new MoreGames.Rather(rng);
            case 11: return new MoreGames.TruthDare(players, rng);
            case 12: return new MoreGames.BackToTv(players, rng);
            case 13: return new MoreGames.Coin(players, rng);
            case 14: return new ChanceGames.Derby(players, rng);
            case 15: return new ChanceGames.Roulette(players, rng);
            case 16: return new ChanceGames.Slots(players, rng);
            case 17: return new ChanceGames.Revolver(players, rng);
            case 18: return new ChanceGames.Blackjack(players, rng);
            case 19: return new ChanceGames.Bottle(players, rng);
            case 20: return new ChanceGames.Seven(players, rng);
            case 22: return new Deck("CONFESS OR CHUG", Banks.confess(), players, rng, false, "SAY IT OUT LOUD OR CHUG");
            default: return new AztecCalendar(players, rng);
        }
    }

    static final int[] LEVEL_COL = {0xff3fae5a, 0xfff28c28, 0xffd7263d};

    // One little flame, point up, centred on x, with its base at y.
    private static void flame(Canvas c, Ui ui, float x, float y, float h, int col) {
        Path p = new Path();
        p.moveTo(x, y - h);
        p.cubicTo(x + h * .15f, y - h * .62f, x + h * .46f, y - h * .5f, x + h * .42f, y - h * .2f);
        p.cubicTo(x + h * .4f, y + h * .08f, x + h * .18f, y + h * .12f, x, y + h * .12f);
        p.cubicTo(x - h * .18f, y + h * .12f, x - h * .4f, y + h * .08f, x - h * .42f, y - h * .2f);
        p.cubicTo(x - h * .4f, y - h * .42f, x - h * .22f, y - h * .45f, x - h * .12f, y - h * .62f);
        p.cubicTo(x - h * .06f, y - h * .74f, x - h * .02f, y - h * .86f, x, y - h);
        p.close();
        ui.p.setStyle(Paint.Style.FILL);
        ui.p.setColor(col);
        c.drawPath(p, ui.p);
    }

    // The level tag of a card, top left: one, two or three flames and the level, in the colour of the heat. A card
    // that sets people in the room against each other also wears a ROOM tag.
    static void chip(Canvas c, Ui ui, String entry, float x, float y) {
        int l = Banks.lvl(entry);
        String t = Banks.LEVELS[l];
        float tw = ui.capsWidth(t, 24, 6), fw = 30 * (l + 1) + 6;
        float w = fw + tw + 44;
        ui.rect(c, x, y - 22, x + w, y + 30, 0xff1b0e2b);
        ui.frame(c, x, y - 22, x + w, y + 30, LEVEL_COL[l], 4);
        for (int i = 0; i <= l; i++) flame(c, ui, x + 26 + i * 30, y + 22, 40, LEVEL_COL[l]);
        ui.caps(c, t, x + fw + 24, y + 12, 24, Brand.PAPER, 6, Paint.Align.LEFT);
        if (Banks.room(entry)) {
            float w2 = ui.capsWidth("ROOM", 24, 6) + 36, x2 = x + w + 14;
            ui.rect(c, x2, y - 22, x2 + w2, y + 30, Brand.PAPER);
            ui.caps(c, "ROOM", x2 + w2 / 2, y + 12, 24, Brand.INK, 6, Paint.Align.CENTER);
        }
    }

    static boolean ok(int k) {
        return k == KeyEvent.KEYCODE_DPAD_CENTER || k == KeyEvent.KEYCODE_ENTER || k == KeyEvent.KEYCODE_NUMPAD_ENTER
            || k == KeyEvent.KEYCODE_BUTTON_A || k == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE;
    }

    // Shared screen furniture: navy field, gold rules, game title top left.
    static void stage(Canvas c, Ui ui, String title, String right) {
        Chrome.background(c, ui);
        Chrome.header(c, ui, title, right);
        int piece = Tokens.in(right);                      // whose turn it is, with their piece beside the name
        if (piece >= 0) {
            float w = ui.capsWidth(right, 30, 5);
            Tokens.draw(c, piece, Ui.W - Ui.SAFE_X - 24 - w - 52, Ui.SAFE_Y + 62, 76, true, 1f);
        }
    }

    static String who(int turn) { return Tokens.name(turn); }

    // ---------------------------------------------------------------- King's Cup
    static final class Kings implements Game {
        final int players;
        final Cards cards;
        int card = -1, turn = -1, kings;
        boolean over;

        Kings(int players, Random rng) { this.players = players; cards = new Cards(rng); }

        public boolean key(int k, long now) {
            if (!ok(k)) return false;
            if (over) { cards.shuffle(); card = -1; turn = -1; kings = 0; over = false; return true; }
            card = cards.draw();
            turn = (turn + 1) % players;
            if (Cards.rank(card) == 12 && ++kings == 4) over = true;
            return true;
        }

        public void draw(Canvas c, Ui ui, long now) {
            stage(c, ui, "KING'S CUP", card < 0 ? null : who(turn));
            if (card < 0) {
                Cards.draw(ui, c, 0, 330, 250, 400, 560, false);
                ui.text(c, "PRESS OK TO DRAW", 860, 520, 78, Brand.PAPER, Brand.BLOCK, Paint.Align.LEFT);
                ui.wrap(c, "Pass the remote around. Whoever draws follows the card.", 860, 610, 800, 40, 56, Brand.GOLD, ui.body, Paint.Align.LEFT);
                return;
            }
            Cards.draw(ui, c, card, 330, 250, 400, 560, true);
            int r = Cards.rank(card);
            String title = over ? "FOURTH KING" : Prompts.KING_TITLE[r].toUpperCase();
            String rule = over ? "Drink the whole King's Cup. Then press OK to start over." : Prompts.KING_RULE[r];
            ui.text(c, title, 860, 440, 118, over ? Brand.YELLOW : Brand.PAPER, Brand.BLOCK, Paint.Align.LEFT);
            ui.rect(c, 862, 468, 1100, 474, Brand.GOLD);
            ui.wrap(c, rule, 860, 560, 860, 46, 64, Brand.PAPER, ui.body, Paint.Align.LEFT);
            ui.caps(c, "KINGS DRAWN", 860, 880, 28, Brand.GOLD, 5, Paint.Align.LEFT);
            for (int i = 0; i < 4; i++) {
                float x = 860 + i * 70;
                ui.rect(c, x, 900, x + 52, 952, i < kings ? Brand.YELLOW : Brand.PANEL);
            }
            ui.caps(c, cards.left() + " CARDS LEFT", Ui.W - Ui.SAFE_X - 24, 950, 28, Brand.GOLD, 5, Paint.Align.RIGHT);
        }

        public String hint() { return over ? "OK  PLAY AGAIN" : "OK  DRAW A CARD"; }
        public boolean animating(long now) { return false; }
    }

    // ---------------------------------------------------------------- Ride the Bus
    static final class Bus implements Game {
        final int players;
        final Cards cards;
        final int[] shown = new int[4];
        int round, turn, sips;
        boolean resolved, won;
        String message = "";

        Bus(int players, Random rng) { this.players = players; cards = new Cards(rng); start(); }

        void start() {
            round = 0; resolved = false; won = false; message = "";
            java.util.Arrays.fill(shown, -1);
        }

        public boolean key(int k, long now) {
            if (resolved) {
                if (!ok(k)) return false;
                turn = (turn + 1) % players;
                start();
                return true;
            }
            int guess = -1;
            switch (round) {
                case 0:
                    if (k == KeyEvent.KEYCODE_DPAD_LEFT) guess = BusRules.RED;
                    else if (k == KeyEvent.KEYCODE_DPAD_RIGHT) guess = BusRules.BLACK;
                    break;
                case 1:
                    if (k == KeyEvent.KEYCODE_DPAD_UP) guess = BusRules.HIGHER;
                    else if (k == KeyEvent.KEYCODE_DPAD_DOWN) guess = BusRules.LOWER;
                    break;
                case 2:
                    if (k == KeyEvent.KEYCODE_DPAD_LEFT) guess = BusRules.INSIDE;
                    else if (k == KeyEvent.KEYCODE_DPAD_RIGHT) guess = BusRules.OUTSIDE;
                    break;
                default:
                    if (k == KeyEvent.KEYCODE_DPAD_UP) guess = 0;
                    else if (k == KeyEvent.KEYCODE_DPAD_RIGHT) guess = 1;
                    else if (k == KeyEvent.KEYCODE_DPAD_DOWN) guess = 2;
                    else if (k == KeyEvent.KEYCODE_DPAD_LEFT) guess = 3;
            }
            if (guess < 0) return false;
            int card = cards.draw();
            shown[round] = card;
            boolean right;
            switch (round) {
                case 0: right = BusRules.color(guess, card); break;
                case 1: right = BusRules.higherLower(guess, shown[0], card); break;
                case 2: right = BusRules.insideOutside(guess, shown[0], shown[1], card); break;
                default: right = BusRules.suit(guess, card);
            }
            if (!right) {
                sips = round + 1;
                message = who(turn) + " drinks " + sips + (sips == 1 ? " sip" : " sips");
                resolved = true;
            } else if (round == 3) {
                message = who(turn) + " is off the bus. Give out 8 sips.";
                resolved = true; won = true;
            } else round++;
            return true;
        }

        public void draw(Canvas c, Ui ui, long now) {
            stage(c, ui, "RIDE THE BUS", who(turn));
            for (int i = 0; i < 4; i++) {
                float x = 250 + i * 340, y = 250, w = 250, h = 350;
                if (i == round && !resolved) ui.frame(c, x - 14, y - 14, x + w + 14, y + h + 14, Brand.YELLOW, 6);
                Cards.draw(ui, c, shown[i] < 0 ? 0 : shown[i], x, y, w, h, shown[i] >= 0);
                ui.caps(c, "ROUND " + (i + 1), x + w / 2, y + h + 52, 26, i <= round ? Brand.GOLD : Ui.mix(Brand.NAVY, Brand.GOLD, 0.45f), 5, Paint.Align.CENTER);
            }
            if (resolved) {
                ui.text(c, message.toUpperCase(), Ui.W / 2f, 830, 74, won ? Brand.YELLOW : Brand.PAPER, Brand.BLOCK, Paint.Align.CENTER);
                return;
            }
            String[] q = {"RED OR BLACK", "HIGHER OR LOWER", "INSIDE OR OUTSIDE", "WHICH SUIT"};
            ui.text(c, q[round], Ui.W / 2f, 830, 74, Brand.PAPER, Brand.BLOCK, Paint.Align.CENTER);
        }

        public String hint() {
            if (resolved) return "OK  NEXT PLAYER";
            switch (round) {
                case 0: return "LEFT  RED      RIGHT  BLACK";
                case 1: return "UP  HIGHER      DOWN  LOWER";
                case 2: return "LEFT  INSIDE      RIGHT  OUTSIDE";
                default: return "UP  SPADES      RIGHT  HEARTS      DOWN  DIAMONDS      LEFT  CLUBS";
            }
        }
        public boolean animating(long now) { return false; }
    }

    // ---------------------------------------------------------------- Never Have I Ever and Most Likely To
    static final class Deck implements Game {
        final String title;
        final String[] items;
        final int[] order;
        final int players;
        final boolean countdown;
        final String caption;
        int pos = -1, turn = -1;
        long countFrom;

        Deck(String title, String[] items, int players, Random rng, boolean countdown, String caption) {
            this.title = title; this.items = items; this.players = players; this.countdown = countdown; this.caption = caption;
            order = new int[items.length];
            for (int i = 0; i < order.length; i++) order[i] = i;
            for (int i = order.length - 1; i > 0; i--) {
                int j = rng.nextInt(i + 1);
                int t = order[i]; order[i] = order[j]; order[j] = t;
            }
        }

        public boolean key(int k, long now) {
            if (!ok(k)) return false;
            if (countdown && countFrom != 0 && now - countFrom < 3000) return true;
            pos = (pos + 1) % items.length;
            turn = (turn + 1) % players;
            countFrom = countdown ? now : 0;
            return true;
        }

        public void draw(Canvas c, Ui ui, long now) {
            stage(c, ui, title, pos < 0 ? null : who(turn));
            ui.rect(c, 240, 250, Ui.W - 240, 850, Brand.PANEL);
            ui.frame(c, 240, 250, Ui.W - 240, 850, Brand.GOLD, 6);
            if (pos < 0) {
                ui.text(c, "Press OK for the first card", Ui.W / 2f, 560, 80, Brand.PAPER, Brand.BLOCK, Paint.Align.CENTER);
                return;
            }
            String raw = items[order[pos]];
            String t = Banks.text(raw);
            chip(c, ui, raw, 280, 296);
            if (countdown) {
                long e = now - countFrom;
                ui.wrap(c, t, Ui.W / 2f, 460, 1300, 74, 100, Brand.PAPER, ui.bold, Paint.Align.CENTER);
                String big = e < 1000 ? "3" : e < 2000 ? "2" : e < 3000 ? "1" : "POINT";
                ui.text(c, big, Ui.W / 2f, 790, e < 3000 ? 150 : 120, e < 3000 ? Brand.GOLD : Brand.YELLOW, Brand.BLOCK, Paint.Align.CENTER);
            } else {
                boolean longer = t.length() > 62;
                ui.wrap(c, t, Ui.W / 2f, longer ? 480 : 520, 1360, longer ? 68 : 82, longer ? 90 : 112, Brand.PAPER, ui.bold, Paint.Align.CENTER);
                ui.caps(c, caption, Ui.W / 2f, 790, 34, Brand.GOLD, 6, Paint.Align.CENTER);
            }
            ui.caps(c, (pos + 1) + " OF " + items.length, Ui.W - 280, 826, 24, Brand.GOLD, 5, Paint.Align.RIGHT);
        }

        public String hint() {
            if (countdown && countFrom != 0) return "OK  NEXT CARD";
            return "OK  NEXT CARD";
        }
        public boolean animating(long now) { return countdown && countFrom != 0 && now - countFrom < 3100; }
    }

    // ---------------------------------------------------------------- Wheel of Sips
    static final class Wheel implements Game {
        final int players;
        final Random rng;
        float angle, from, to;
        long spinStart;
        static final long SPIN_MS = 4800;
        boolean spinning, done;
        int winner, amount, kind;

        Wheel(int players, Random rng) { this.players = players; this.rng = rng; }

        public boolean key(int k, long now) {
            if (!ok(k) || spinning) return false;
            from = angle % 360f;
            to = from + 360f * (4 + rng.nextInt(3)) + rng.nextFloat() * 360f;
            spinStart = now; spinning = true; done = false;
            return true;
        }

        public void draw(Canvas c, Ui ui, long now) {
            if (spinning) {
                float t = Math.min(1f, (now - spinStart) / (float) SPIN_MS);
                float e = 1f - (float) Math.pow(1f - t, 3);
                angle = from + (to - from) * e;
                if (t >= 1f) {
                    spinning = false; done = true;
                    float seg = 360f / players;
                    float a = ((-angle % 360f) + 360f) % 360f;
                    winner = Math.min(players - 1, (int) (a / seg));
                    amount = 1 + rng.nextInt(5);
                    int r = rng.nextInt(100);
                    kind = r < 70 ? 0 : r < 92 ? 1 : 2;
                }
            }
            stage(c, ui, "WHEEL OF SIPS", null);
            float cx = 560, cy = 590, rad = 340;
            float seg = 360f / players;
            int[] cols = {Brand.PURPLE, Brand.GREEN, Brand.GOLD, Brand.SELECTED};
            RectF oval = new RectF(cx - rad, cy - rad, cx + rad, cy + rad);
            ui.p.setStyle(Paint.Style.FILL);
            for (int i = 0; i < players; i++) {
                int col = cols[i % cols.length];
                if (players % cols.length == 1 && i == players - 1) col = Brand.PANEL;
                ui.p.setColor(col);
                c.drawArc(oval, -90 + angle + i * seg, seg, true, ui.p);
            }
            ui.p.setStyle(Paint.Style.STROKE);
            ui.p.setStrokeWidth(8);
            ui.p.setColor(Brand.PAPER);
            c.drawCircle(cx, cy, rad, ui.p);
            ui.p.setStyle(Paint.Style.FILL);
            for (int i = 0; i < players; i++) {
                double mid = Math.toRadians(-90 + angle + (i + 0.5) * seg);
                float tx = cx + (float) Math.cos(mid) * rad * 0.74f, ty = cy + (float) Math.sin(mid) * rad * 0.74f;
                int col = cols[i % cols.length];
                ui.text(c, String.valueOf(i + 1), tx, ty + 24, 70, col == Brand.GOLD ? Brand.INK : Brand.PAPER, Brand.BLOCK, Paint.Align.CENTER);
            }
            ui.p.setColor(Brand.NAVY);
            c.drawCircle(cx, cy, 46, ui.p);
            ui.p.setColor(Brand.YELLOW);
            Path tri = new Path();
            tri.moveTo(cx - 34, cy - rad - 34); tri.lineTo(cx + 34, cy - rad - 34); tri.lineTo(cx, cy - rad + 30); tri.close();
            c.drawPath(tri, ui.p);

            float rx = 1060;
            if (spinning) {
                ui.text(c, "SPINNING", rx, 560, 118, Brand.PAPER, Brand.BLOCK, Paint.Align.LEFT);
            } else if (done) {
                ui.caps(c, who(winner), rx, 440, 40, Brand.GOLD, 8, Paint.Align.LEFT);
                String sips = amount + (amount == 1 ? " SIP" : " SIPS");
                String head = kind == 0 ? "DRINKS " + sips : kind == 1 ? "GIVES OUT " + sips : "STARTS A WATERFALL";
                ui.wrap(c, head, rx, 560, 760, 108, 120, Brand.PAPER, Brand.BLOCK, Paint.Align.LEFT);
            } else {
                ui.text(c, "SPIN IT", rx, 560, 118, Brand.PAPER, Brand.BLOCK, Paint.Align.LEFT);
                ui.wrap(c, "One spin, one player. Press OK.", rx, 640, 700, 40, 56, Brand.GOLD, ui.body, Paint.Align.LEFT);
            }
        }

        public String hint() { return spinning ? "" : "OK  SPIN"; }
        public boolean animating(long now) { return spinning; }
    }
}
