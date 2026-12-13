package com.fireframe.home;

import android.graphics.*;
import android.view.KeyEvent;

// How to play, one short picture book per game. Every slide has an animated picture on the left,
// a title and two lines on the right, and a drawing of the Fire TV remote with the keys that
// matter on that slide lit up. Opens by itself the first time a game is started, and again
// with the MENU key (the three lines button) at any moment.
final class Tutorials {
    static final int UP = 1, DOWN = 2, LEFT = 4, RIGHT = 8, OK = 16, BACK = 32, MENU = 64;
    static final int PASS = 0, CARD = 1, POINT = 2, WHEEL = 3, DICE = 4, CLOCK = 5, BOMB = 6, COIN = 7,
        GLASS = 8, BAR = 9, VERSUS = 10, HIGHLOW = 11, WORD = 12, KINGS = 13, TEXT = 14, CHOOSE = 15,
        SLOT = 16, DRUM = 17, BOTTLE = 18, HORSES = 19, AZTEC = 20, DEALER = 21;

    static final class Slide {
        final String title, body, extra;
        final int keys, scene;
        Slide(String title, String body, int keys, int scene, String extra) {
            this.title = title; this.body = body; this.keys = keys; this.scene = scene; this.extra = extra;
        }
    }

    private static Slide s(String t, String b, int keys, int scene) { return new Slide(t, b, keys, scene, ""); }
    private static Slide s(String t, String b, int keys, int scene, String extra) { return new Slide(t, b, keys, scene, extra); }

    // Slides for the game at this menu position (same order as Games.NAMES).
    static Slide[] slides(int game) {
        switch (game) {
            case 0: return new Slide[] {
                s("Pass the remote", "Whoever holds the remote draws a card. Then they hand it to the next person.", OK, PASS),
                s("Draw a card", "Press OK. The card says what to do. Every card has its own rule.", OK, CARD),
                s("Four kings", "Each king goes into the cup. Whoever draws the fourth one drinks the whole cup.", OK, KINGS)};
            case 1: return new Slide[] {
                s("Four guesses in a row", "One player rides the bus. Each round is a new guess about the next card.", OK, CARD),
                s("Colour, then higher or lower", "Round one: red or black. Round two: higher or lower than the last card.", LEFT | RIGHT | UP | DOWN, HIGHLOW),
                s("Inside or outside, then suit", "Round three: between your first two cards or outside. Round four: pick the suit.", LEFT | RIGHT | UP | DOWN, CHOOSE),
                s("Miss and drink", "A wrong guess in round one is one sip, in round two two sips, and so on. Four right and you give out eight.", OK, GLASS)};
            case 2: return new Slide[] {
                s("A card appears", "OK shows a new card. It says something you may or may not have done.", OK, TEXT, "Never have I ever missed a flight."),
                s("Done it? Drink", "Everyone who has done it takes a sip. Be honest, the room knows.", OK, GLASS),
                s("Press OK for the next one", "Fifty cards, shuffled every game.", OK, PASS)};
            case 3: return new Slide[] {
                s("Read the card", "OK shows a question about the group. Most likely to do what?", OK, TEXT, "Most likely to fall asleep first."),
                s("Three, two, one, point", "A countdown runs on screen. On POINT everybody points at one person at once.", OK, POINT),
                s("Most fingers drinks", "Whoever gets pointed at the most takes a sip. A tie means both drink.", OK, GLASS)};
            case 4: return new Slide[] {
                s("Press OK to spin", "The wheel has one slice for every player. It takes a few seconds to slow down.", OK, WHEEL),
                s("The arrow decides", "The slice under the arrow is the one that drinks, gives, or starts a waterfall.", OK, GLASS)};
            case 5: return new Slide[] {
                s("Back to the TV", "One player stands with their back to the screen. Everyone else is a dealer.", OK, DEALER, "stand"),
                s("Dealers see the card", "Only the dealers see it, plus the KIND of hint to give.", OK, DEALER, "card"),
                s("Shout one hint", "Say a hint of that kind. Lie or tell the truth.", OK, DEALER, "hint"),
                s("Bet and guess", "UP and DOWN bet. LEFT and RIGHT pick the number. OK locks it.", UP | DOWN | LEFT | RIGHT | OK, DEALER, "bet"),
                s("Wrong? Now it is true", "The screen says higher or lower. No lies now.", OK, DEALER, "truth"),
                s("Who drinks", "Right: the dealers drink. Wrong twice: you drink.", OK, DEALER, "pay")};
            case 6: return new Slide[] {
                s("Roll the dice", "Press OK and the dice tumble. The total decides what happens.", OK, DICE),
                s("Every total has a rule", "Two gives sips, five makes your right neighbour drink, eleven starts a waterfall.", OK, TEXT, "Seven: Heaven. Point up, last one drinks."),
                s("Become the Three Man", "Roll a three and you are the Three Man. Drink whenever someone else rolls a three.", OK, PASS)};
            case 7: return new Slide[] {
                s("Stop the clock at ten", "Press OK to start the clock. Try to press OK again at exactly ten seconds.", OK, CLOCK),
                s("The numbers disappear", "After three seconds the clock hides. Count in your head.", OK, CLOCK),
                s("Furthest from ten drinks", "When everyone has played, the worst player drinks three sips and the best one gives three.", OK, GLASS)};
            case 8: return new Slide[] {
                s("A bomb with a hidden fuse", "Press OK to light it. Nobody knows how long it will take to go off.", OK, BOMB),
                s("Pass it on", "Press OK to hand the bomb to the next player. The faster it pulses, the closer it is.", OK, PASS),
                s("Holding it at the boom", "Whoever has the remote when it explodes drinks three sips.", OK, GLASS)};
            case 9: return new Slide[] {
                s("A category appears", "For example pizza toppings. Players take turns naming one thing in it.", OK, TEXT, "Pizza toppings"),
                s("Beat the clock", "Name something before the bar runs out. Then press OK for the next player.", OK, BAR),
                s("Stuck? Drink", "Run out of time, repeat an answer, or press DOWN to give up. You drink and a new category starts.", DOWN, GLASS)};
            case 10: return new Slide[] {
                s("Two choices", "OK shows two options. Purple on the left, green on the right.", OK, VERSUS),
                s("On three, point", "Everybody points left or right at the same moment. No changing your mind.", OK, POINT),
                s("Smaller side drinks", "The group with fewer people drinks. A tie means everyone sips.", OK, GLASS)};
            case 11: return new Slide[] {
                s("Choose your card", "On your turn press LEFT for a truth or RIGHT for a dare.", LEFT | RIGHT, CHOOSE),
                s("Do it or drink", "Answer the truth or do the dare. If you refuse, drink three sips.", OK, GLASS),
                s("Press OK to pass on", "The next player gets their turn.", OK, PASS)};
            case 12: return new Slide[] {
                s("One player turns around", "The guesser sits with their back to the TV. Everyone else faces the screen.", OK, PASS),
                s("Describe the word", "Help the guesser find the word on screen without saying it or rhyming with it.", OK, WORD),
                s("Got it or skip", "OK when they guess it. DOWN to skip. Sixty seconds on the clock.", OK | DOWN, WORD),
                s("Score decides", "Fewer than four right and the guesser drinks. Eight or more and the guesser gives out sips.", OK, GLASS)};
            case 13: return new Slide[] {
                s("Call it", "LEFT for heads, RIGHT for tails. Choose before the coin spins.", LEFT | RIGHT, CHOOSE),
                s("Flip", "The coin spins and lands. Right call, give out one sip. Wrong call, drink two.", OK, COIN),
                s("Keep the streak", "Press OK to pass the remote to the next player.", OK, PASS)};
            case 14: return new Slide[] {
                s("Pick a horse", "Four aces are the horses, one per suit. LEFT and RIGHT choose yours, UP and DOWN set the sips you bet.", LEFT | RIGHT | UP | DOWN, HORSES),
                s("Watch the race", "Every card that comes off the deck moves its suit one step. First ace over the line wins.", OK, HORSES),
                s("Side cards push back", "When all four horses have passed a side card it flips and that suit steps back one.", OK, HORSES),
                s("Winners give, losers drink", "Backed the winner? Give out your bet. Backed anything else? Drink your bet.", OK, GLASS)};
            case 15: return new Slide[] {
                s("Pick a colour", "LEFT is red, RIGHT is black, UP is the green zero. OK locks your bet and passes the remote.", LEFT | RIGHT | UP | OK, CHOOSE),
                s("Spin the wheel", "When everyone has bet the wheel spins and slows down. The pointer at the top picks the number.", OK, WHEEL),
                s("Right gives, wrong drinks", "Right colour gives out 1 sip. The zero gives out 5. A wrong bet drinks 1.", OK, GLASS)};
            case 16: return new Slide[] {
                s("Pull the lever", "Press OK. Three reels spin and stop one after the other, left to right.", OK, SLOT),
                s("Match to give", "A pair gives out 2 sips. Three of a kind gives out 5. Three sevens give 7 and everyone else drinks. Λ, Χ and Α lined up across the three reels is the top prize and gives out 10.", OK, SLOT),
                s("No match, you drink", "Nothing lines up and you take 1 sip. Then the remote moves to the next player.", OK, GLASS)};
            case 17: return new Slide[] {
                s("One bullet, six chambers", "A single live round sits in a random chamber of the drum. Nobody knows which.", OK, DRUM),
                s("Pull the trigger", "Press OK. A click means safe, and the next chamber is a little likelier to be the live one.", OK, DRUM),
                s("Bang means drink", "Whoever hits the live round drinks 3 sips. The drum reloads and play goes on.", OK, GLASS)};
            case 18: return new Slide[] {
                s("Get close to 21", "You and the TV dealer each get two cards. Number cards count their number, faces count 10, ace is 1 or 11.", OK, CARD),
                s("Hit or stand", "OK or UP takes another card. DOWN stands. Go over 21 and you bust.", OK | UP | DOWN, HIGHLOW),
                s("Beat the dealer", "The dealer draws to 17. Win and give out 2 sips, a natural 21 gives 3. Lose and drink 2.", OK, GLASS)};
            case 19: return new Slide[] {
                s("Everybody in a circle", "The players sit around the bottle in the order shown on screen.", OK, BOTTLE),
                s("Spin it", "Press OK. The bottle spins and slows to a stop.", OK, BOTTLE),
                s("It points, they drink", "Whoever the neck points at drinks, or takes a dare if the group has one ready.", OK, GLASS)};
            case 22: return new Slide[] {
                s("Read the card", "Press OK. Every card has a heat tag, from one flame to three. A ROOM tag means it is about someone sitting here.", OK, TEXT, "Name the person you would hook up with."),
                s("Say it, or chug", "Answer out loud in front of everyone. If you won't, drink instead.", OK, GLASS)};
            case 21: return new Slide[] {
                s("Rings of cards", "Six cards sit in a row in the middle and the rest of the deck circles them, face down. The middle is worth a shot, the next ring 2 sips, every other ring 1 sip.", OK, AZTEC, "zones"),
                s("Pick any card", "Move round the table with the arrows. OK picks the card that is lit up.", UP | DOWN | LEFT | RIGHT | OK, AZTEC, "pick"),
                s("Red or black", "LEFT calls red, RIGHT calls black, then the card turns over.", LEFT | RIGHT, AZTEC, "flip"),
                s("Miss and drink", "A right call keeps the card face up and passes the turn. A wrong call drinks everything that is face up, plus that card. Then the table closes in on the middle.", OK, GLASS),
                s("The last six", "With only the middle six left, a miss clears what is face up and play goes on. Miss the very last card and the game ends. Guess them all and the six are dealt again.", OK, AZTEC, "six")};
            default: return new Slide[] {
                s("Call the dice", "LEFT is under seven, UP is exactly seven, RIGHT is over seven.", LEFT | UP | RIGHT, CHOOSE),
                s("Roll two dice", "Press OK. Add up the two dice.", OK, DICE),
                s("Right gives, wrong drinks", "Under or over gives out 2 sips. Exactly seven gives out 5. A wrong call drinks 2.", OK, GLASS)};
        }
    }

    // ---------------------------------------------------------------- the page
    static void draw(Canvas c, Ui ui, String gameName, Slide[] list, int page, long now) {
        Slide sl = list[page];
        Games.stage(c, ui, "HOW TO PLAY", gameName.toUpperCase());
        float x0 = Ui.SAFE_X + 24, y0 = 250, x1 = 1070, y1 = 900;
        Chrome.panel(c, ui, x0, y0, x1, y1);
        c.save();
        c.clipRect(x0 + 10, y0 + 10, x1 - 10, y1 - 10);
        scene(c, ui, sl, (x0 + x1) / 2, (y0 + y1) / 2, now);
        c.restore();
        for (int i = 0; i < list.length; i++) {
            float cx = (x0 + x1) / 2 + (i - (list.length - 1) / 2f) * 46;
            Chrome.diamond(c, ui, cx, y1 + 46, i == page ? 12 : 8, i == page ? Chrome.GOLD2 : 0xff5a4a86);
        }
        float tx = 1150;
        ui.caps(c, "STEP " + (page + 1) + " OF " + list.length, tx, 292, 22, Chrome.GOLD2, 6, Paint.Align.LEFT);
        int lines = ui.wrap(c, sl.title.toUpperCase(), tx, 372, 640, 46, 58, Chrome.CREAM, Chrome.SLAB, Paint.Align.LEFT);
        float ry = 372 + (lines - 1) * 58 + 30;
        Chrome.rule(c, ui, tx, tx + 300, ry, Chrome.GOLD);
        ui.wrap(c, sl.body, tx, ry + 62, 520, 33, 48, Chrome.CREAM, ui.body, Paint.Align.LEFT);
        remote(c, ui, 1750, 640, 0.62f, sl.keys, now);
        float kx = tx;
        for (int i = 0; i < 7; i++) {
            if ((sl.keys & (1 << i)) == 0) continue;
            String[] n = {"UP", "DOWN", "LEFT", "RIGHT", "OK", "BACK", "MENU"};
            kx += Chrome.keycap(c, ui, n[i], kx, 930, true) + 12;
        }
        String hint = page == list.length - 1 ? "OK  GOT IT      LEFT  BACK A PAGE" : "OK  NEXT      LEFT RIGHT  PAGES      BACK  SKIP";
        Chrome.hints(c, ui, hint, Ui.H - Ui.SAFE_Y - 26);
    }

    private static String keyNames(int k) {
        StringBuilder b = new StringBuilder();
        String[] n = {"UP", "DOWN", "LEFT", "RIGHT", "OK", "BACK", "MENU"};
        for (int i = 0; i < n.length; i++) if ((k & (1 << i)) != 0) b.append(b.length() == 0 ? "" : "   ").append(n[i]);
        return b.toString();
    }

    // ---------------------------------------------------------------- the remote
    // A drawing of the Fire TV remote. Keys in the mask pulse yellow.
    static void remote(Canvas c, Ui ui, float x, float y, float k, int mask, long now) {
        float pulse = 0.5f + 0.5f * (float) Math.sin(now / 220.0);
        int on = Ui.mix(Brand.GOLD, Brand.YELLOW, pulse);
        ui.p.setStyle(Paint.Style.FILL);
        ui.p.setColor(0xff0d0618);
        c.drawRoundRect(new RectF(x - 90 * k, y, x + 90 * k, y + 470 * k), 44 * k, 44 * k, ui.p);
        ui.p.setStyle(Paint.Style.STROKE);
        ui.p.setStrokeWidth(Math.max(2, 5 * k));
        ui.p.setColor(Brand.SELECTED);
        c.drawRoundRect(new RectF(x - 90 * k, y, x + 90 * k, y + 470 * k), 44 * k, 44 * k, ui.p);
        float cx = x, cy = y + 150 * k, R = 74 * k;
        ui.p.setStyle(Paint.Style.FILL);
        ui.p.setColor(Brand.PANEL);
        c.drawCircle(cx, cy, R, ui.p);
        arrow(c, ui, cx, cy - R * 0.62f, 0, k, (mask & UP) != 0 ? on : Brand.GOLD, (mask & UP) != 0);
        arrow(c, ui, cx, cy + R * 0.62f, 2, k, (mask & DOWN) != 0 ? on : Brand.GOLD, (mask & DOWN) != 0);
        arrow(c, ui, cx - R * 0.62f, cy, 3, k, (mask & LEFT) != 0 ? on : Brand.GOLD, (mask & LEFT) != 0);
        arrow(c, ui, cx + R * 0.62f, cy, 1, k, (mask & RIGHT) != 0 ? on : Brand.GOLD, (mask & RIGHT) != 0);
        ui.p.setStyle(Paint.Style.FILL);
        ui.p.setColor((mask & OK) != 0 ? on : Brand.NAVY);
        c.drawCircle(cx, cy, 27 * k, ui.p);
        ui.p.setStyle(Paint.Style.STROKE);
        ui.p.setStrokeWidth(Math.max(1.5f, 3 * k));
        ui.p.setColor(Brand.GOLD);
        c.drawCircle(cx, cy, 27 * k, ui.p);
        float by = y + 285 * k;
        ui.p.setStyle(Paint.Style.FILL);
        ui.p.setColor((mask & BACK) != 0 ? on : Brand.PANEL);
        c.drawCircle(cx - 40 * k, by, 24 * k, ui.p);
        ui.p.setColor((mask & MENU) != 0 ? on : Brand.PANEL);
        c.drawCircle(cx + 40 * k, by, 24 * k, ui.p);
        ui.p.setStyle(Paint.Style.STROKE);
        ui.p.setStrokeWidth(Math.max(1.5f, 4 * k));
        ui.p.setColor((mask & BACK) != 0 ? Brand.INK : Brand.GOLD);
        Path b = new Path();
        b.moveTo(cx - 34 * k, by - 10 * k); b.lineTo(cx - 46 * k, by); b.lineTo(cx - 34 * k, by + 10 * k);
        c.drawPath(b, ui.p);
        c.drawLine(cx - 46 * k, by, cx - 30 * k, by, ui.p);
        ui.p.setColor((mask & MENU) != 0 ? Brand.INK : Brand.GOLD);
        for (int i = -1; i <= 1; i++) c.drawLine(cx + 28 * k, by + i * 9 * k, cx + 52 * k, by + i * 9 * k, ui.p);
        ui.p.setStyle(Paint.Style.FILL);
        ui.p.setColor(Brand.PANEL);
        for (int i = 0; i < 3; i++) c.drawCircle(cx - 44 * k + i * 44 * k, y + 360 * k, 18 * k, ui.p);
        for (int i = 0; i < 3; i++) c.drawCircle(cx - 44 * k + i * 44 * k, y + 420 * k, 18 * k, ui.p);
    }

    // dir: 0 up, 1 right, 2 down, 3 left
    private static void arrow(Canvas c, Ui ui, float x, float y, int dir, float k, int color, boolean glow) {
        float s = 16 * k;
        ui.p.setStyle(Paint.Style.FILL);
        if (glow) { ui.p.setColor(Ui.mix(Brand.PANEL, color, 0.35f)); c.drawCircle(x, y, 28 * k, ui.p); }
        ui.p.setColor(color);
        Path p = new Path();
        switch (dir) {
            case 0: p.moveTo(x, y - s); p.lineTo(x + s, y + s * 0.7f); p.lineTo(x - s, y + s * 0.7f); break;
            case 2: p.moveTo(x, y + s); p.lineTo(x + s, y - s * 0.7f); p.lineTo(x - s, y - s * 0.7f); break;
            case 1: p.moveTo(x + s, y); p.lineTo(x - s * 0.7f, y + s); p.lineTo(x - s * 0.7f, y - s); break;
            default: p.moveTo(x - s, y); p.lineTo(x + s * 0.7f, y + s); p.lineTo(x + s * 0.7f, y - s);
        }
        p.close();
        c.drawPath(p, ui.p);
    }

    // ---------------------------------------------------------------- pictures
    private static void scene(Canvas c, Ui ui, Slide sl, float cx, float cy, long now) {
        switch (sl.scene) {
            case PASS: scenePass(c, ui, cx, cy, now); break;
            case CARD: sceneCard(c, ui, cx, cy, now); break;
            case POINT: scenePoint(c, ui, cx, cy, now); break;
            case WHEEL: sceneWheel(c, ui, cx, cy, now); break;
            case DICE: sceneDice(c, ui, cx, cy, now); break;
            case CLOCK: sceneClock(c, ui, cx, cy, now); break;
            case BOMB: sceneBomb(c, ui, cx, cy, now); break;
            case COIN: sceneCoin(c, ui, cx, cy, now); break;
            case GLASS: sceneGlass(c, ui, cx, cy, now); break;
            case BAR: sceneBar(c, ui, cx, cy, now); break;
            case VERSUS: sceneVersus(c, ui, cx, cy, now); break;
            case HIGHLOW: sceneHighLow(c, ui, cx, cy, now); break;
            case WORD: sceneWord(c, ui, cx, cy, now); break;
            case KINGS: sceneKings(c, ui, cx, cy, now); break;
            case CHOOSE: sceneChoose(c, ui, cx, cy, now); break;
            case SLOT: sceneSlot(c, ui, cx, cy, now); break;
            case DRUM: sceneDrum(c, ui, cx, cy, now); break;
            case BOTTLE: sceneBottle(c, ui, cx, cy, now); break;
            case HORSES: sceneHorses(c, ui, cx, cy, now); break;
            case AZTEC: sceneAztec(c, ui, cx, cy, now, sl.extra); break;
            case DEALER: sceneDealer(c, ui, cx, cy, now, sl.extra); break;
            default: sceneText(c, ui, cx, cy, sl.extra);
        }
    }

    static final int[] SKIN = {0xffe8b48a, 0xffc98f63, 0xfff0c9a4, 0xffa8704a, 0xffd9a077, 0xffb98056};
    static final int[] SHIRT = {Brand.PURPLE, Brand.GREEN, Brand.YELLOW, Brand.GOLD, 0xff3b6ea8, 0xffc4453a};

    // A simple person, head and shoulders.
    static void person(Canvas c, Ui ui, float x, float y, float r, int i, boolean glow) {
        ui.p.setStyle(Paint.Style.FILL);
        if (glow) { ui.p.setColor(Ui.mix(Brand.PANEL, Brand.YELLOW, 0.55f)); c.drawCircle(x, y + r * 0.2f, r * 1.7f, ui.p); }
        ui.p.setColor(SHIRT[i % SHIRT.length]);
        c.drawArc(new RectF(x - r * 1.1f, y + r * 0.55f, x + r * 1.1f, y + r * 2.6f), 180, 180, true, ui.p);
        ui.p.setColor(SKIN[i % SKIN.length]);
        c.drawCircle(x, y, r * 0.75f, ui.p);
        ui.p.setColor(Brand.INK);
        c.drawCircle(x - r * 0.25f, y - r * 0.08f, r * 0.08f, ui.p);
        c.drawCircle(x + r * 0.25f, y - r * 0.08f, r * 0.08f, ui.p);
    }

    private static float[] ring(int n, int i, float cx, float cy, float rad) {
        double a = -Math.PI / 2 + i * 2 * Math.PI / n;
        return new float[] {cx + (float) Math.cos(a) * rad, cy + (float) Math.sin(a) * rad};
    }

    private static void scenePass(Canvas c, Ui ui, float cx, float cy, long now) {
        int n = 6, at = (int) ((now / 1100) % n);
        float prog = (now % 1100) / 1100f;
        for (int i = 0; i < n; i++) {
            float[] p = ring(n, i, cx, cy, 200);
            person(c, ui, p[0], p[1] - 10, 36, i, i == at);
        }
        float[] a = ring(n, at, cx, cy, 200), b = ring(n, (at + 1) % n, cx, cy, 200);
        float t = Math.min(1f, Math.max(0f, (prog - 0.45f) / 0.5f));
        t = t * t * (3 - 2 * t);
        float rx = a[0] + (b[0] - a[0]) * t, ry = a[1] + (b[1] - a[1]) * t - 6 - 90 * (float) Math.sin(Math.PI * t) * 0.35f;
        remote(c, ui, rx, ry + 20, 0.2f, 0, now);
        ui.caps(c, Tokens.name(at), cx, cy + 12, 34, Brand.PAPER, 6, Paint.Align.CENTER);
    }

    // A small calendario azteca: the row of six, three ovals round it, and a light that wanders over the cards.
    private static void sceneAztec(Canvas c, Ui ui, float cx, float cy, long now, String mode) {
        float ax = 470, ay = 190, sx = ax / AztecLogic.AX, sy = ay / AztecLogic.AY;
        boolean six = mode.equals("six"), flip = mode.equals("flip"), pick = mode.equals("pick"), zones = mode.equals("zones");
        int lit = (int) (now / 700) % 46;
        int[] zone = {AztecCalendar.MARIGOLD, AztecCalendar.TURQ, AztecCalendar.TERRA, AztecCalendar.TERRA};
        for (int r = AztecLogic.RINGS - 1; r >= 0; r--) {
            for (int i = 0; i < AztecLogic.COUNT[r]; i++) {
                if (six && r > 0) continue;
                float w = r == 0 ? 54 : 30, h = r == 0 ? 76 : 42;
                float x = cx + AztecLogic.POS[r][i][0] * AztecLogic.AX * sx, y = cy + AztecLogic.POS[r][i][1] * AztecLogic.AY * sy;
                if (six) { w = 96; h = 134; x = cx + (i - 2.5f) * 118; y = cy; }
                boolean on = pick && (r * 7 + i * 3) % 46 == lit;
                boolean face = flip && r == 0 && i == 2 && (now / 900) % 2 == 1;
                Cards.draw(ui, c, flip && r == 0 && i == 2 ? 13 + 4 : (r * 5 + i) % 52, x - w / 2, y - h / 2, w, h, face);
                if (on || (flip && r == 0 && i == 2) || zones) {
                    ui.p.setStyle(Paint.Style.STROKE);
                    ui.p.setStrokeWidth(zones ? 3 : 4);
                    ui.p.setColor(zones ? zone[r] : Brand.GOLD);
                    c.drawRect(x - w / 2 - 3, y - h / 2 - 3, x + w / 2 + 3, y + h / 2 + 3, ui.p);
                    ui.p.setStyle(Paint.Style.FILL);
                }
            }
        }
        if (zones) {
            String[] name = {"MIDDLE  1 SHOT", "NEXT RING  2 SIPS", "OUTER RINGS  1 SIP"};
            float[] at = {-300, 0, 300};
            for (int k = 0; k < 3; k++) {
                ui.rect(c, cx + at[k] - 130, cy + 236, cx + at[k] - 112, cy + 254, zone[k]);
                ui.caps(c, name[k], cx + at[k] - 100, cy + 253, 20, Brand.PAPER, 3, Paint.Align.LEFT);
            }
        }
    }

    // Fuck the DealerS: six little pictures of how a round goes.
    private static void sceneDealer(Canvas c, Ui ui, float cx, float cy, long now, String mode) {
        Paint p = ui.p;
        float pulse = .5f + .5f * (float) Math.sin(now / 200.0);
        if (mode.equals("card")) {
            int k = (int) (now / 2200) % 3;
            String[] nm = {"GREATER THAN", "LOWER THAN", "BETWEEN"};
            float tw = 560, th = 250, ty = cy - 250;
            ui.rect(c, cx - tw / 2 - 8, ty - 8, cx + tw / 2 + 8, ty + th + 8, Felt.INK);
            ui.rect(c, cx - tw / 2, ty, cx + tw / 2, ty + th, Felt.FELT);
            Cards.draw(ui, c, new int[] {6, 29, 10}[k], cx - tw / 2 + 24, ty + 24, 130, 182, true);
            Felt.hintGlyph(c, ui, k, cx - tw / 2 + 232, ty + 120, 44, Felt.HINT_COL[k]);
            ui.text(c, nm[k], cx - tw / 2 + 300, ty + 134, 40, Felt.HINT_COL[k], Brand.BLOCK, Paint.Align.LEFT);
            ui.caps(c, "ONLY THE DEALERS SEE THIS", cx, ty - 22, 26, Brand.YELLOW, 6, Paint.Align.CENTER);
            for (int m = 0; m < 3; m++) {
                float bx = cx - 310 + m * 310, by = cy + 120;
                ui.rect(c, bx - 140, by - 70, bx + 140, by + 90, m == k ? Ui.mix(Felt.FELT_DARK, Felt.HINT_COL[m], .3f) : Felt.FELT_DARK);
                ui.frame(c, bx - 140, by - 70, bx + 140, by + 90, m == k ? Felt.HINT_COL[m] : 0x55e0b034, m == k ? 5 : 2);
                Felt.hintGlyph(c, ui, m, bx, by - 8, 36, Felt.HINT_COL[m]);
                ui.caps(c, nm[m], bx, by + 74, 18, m == k ? Brand.PAPER : Brand.GOLD, 3, Paint.Align.CENTER);
            }
            p.setStyle(Paint.Style.FILL);
            return;
        }
        if (mode.equals("stand") || mode.equals("card") || mode.equals("hint")) {
            // the TV on top, the guesser in front of it with their back turned, the dealers facing them at the bottom
            float tw = mode.equals("card") ? 300 : 220, th = mode.equals("card") ? 190 : 130;
            float ty = cy - 225;
            ui.rect(c, cx - tw / 2 - 8, ty - 8, cx + tw / 2 + 8, ty + th + 8, Felt.INK);
            ui.rect(c, cx - tw / 2, ty, cx + tw / 2, ty + th, Felt.FELT);
            if (mode.equals("card")) {
                int[] cards = {6, 29, 10};                                  // 7 of spades, 4 of hearts, J of spades
                String[] type = {"GREATER THAN", "LOWER THAN", "BETWEEN"};
                int k = (int) (now / 1900) % 3;
                Cards.draw(ui, c, cards[k], cx - tw / 2 + 24, ty + 20, 104, 146, true);
                ui.text(c, type[k], cx - tw / 2 + 146, ty + 90, 26, Felt.CASH, Brand.BLOCK, Paint.Align.LEFT);
                ui.caps(c, "NO NUMBERS", cx - tw / 2 + 146, ty + 120, 14, Brand.PAPER, 4, Paint.Align.LEFT);
            } else {
                ui.text(c, "?", cx, ty + th * .72f, 100, Felt.CASH, Brand.BLOCK, Paint.Align.CENTER);
            }
            ui.rect(c, cx - 12, ty + th + 8, cx + 12, ty + th + 26, Felt.INK);
            Tokens.draw(c, 0, cx, cy - 20, 130, true, 1f);
            if (!mode.equals("hint")) ui.caps(c, "BACK TO THE TV", cx, cy + 70, 26, Brand.YELLOW, 6, Paint.Align.CENTER);
            for (int i = 0; i < 4; i++) Tokens.draw(c, i + 1, cx - 270 + i * 180, cy + 170, 96, false, 1f);
            ui.caps(c, "THE DEALERS", cx, cy + 252, 28, Brand.GOLD, 6, Paint.Align.CENTER);
            if (mode.equals("hint")) {
                long e = now % 6000;
                String a = "", b = "LESS THAN 5";
                if (e < 2000) { bubble(c, ui, cx - 270, cy + 90, "LESS THAN 3", Brand.PAPER); bubble(c, ui, cx + 90, cy + 90, "LESS THAN 5", Brand.PAPER); }
                else if (e < 4000) bubble(c, ui, cx - 90, cy + 100, "WE SAY: " + b, Felt.CASH);
                else ui.caps(c, "LIE OR TRUTH. YOUR CALL", cx, cy - 262, 30, Ui.mix(Brand.GOLD, Brand.YELLOW, pulse), 5, Paint.Align.CENTER);
            }
        } else if (mode.equals("bet")) {
            int lit = (int) (now / 1200) % 3 + 1;
            for (int m = 1; m <= 3; m++) Felt.chip(c, ui, cx - 170 + (m - 1) * 170, cy - 120, 56, m, m == lit, 4 * (float) Math.sin(now / 200.0));
            ui.caps(c, "THE BET", cx, cy - 210, 28, Felt.CASH, 6, Paint.Align.CENTER);
            ui.text(c, Cards.RANK[(int) (now / 500) % 13], cx, cy + 90, 170, Brand.PAPER, Brand.BLOCK, Paint.Align.CENTER);
            float left = 1f - (now % 4000) / 4000f;
            ui.rect(c, cx - 300, cy + 150, cx + 300, cy + 168, Felt.FELT_DARK);
            ui.rect(c, cx - 300, cy + 150, cx - 300 + 600 * left, cy + 168, left > .5f ? Felt.CASH : left > .2f ? Brand.YELLOW : 0xffe4572e);
            ui.caps(c, "30 SECONDS PER GUESS", cx, cy + 214, 28, Brand.GOLD, 5, Paint.Align.CENTER);
        } else if (mode.equals("truth")) {
            boolean up = (now / 2400) % 2 == 0;
            int tc = up ? Felt.CASH : Felt.HINT_COL[1];
            ui.caps(c, "TRUTH ONLY", cx, cy - 200, 34, 0xffe4572e, 8, Paint.Align.CENTER);
            ui.text(c, up ? "HIGHER" : "LOWER", cx + 70, cy - 60, 130, tc, Brand.BLOCK, Paint.Align.CENTER);
            Felt.bigArrow(c, ui, up, cx - 250, cy - 90 + (up ? -1 : 1) * 8 * (float) Math.sin(now / 240.0), 70, tc);
            for (int i = 0; i < 4; i++) Tokens.draw(c, i + 1, cx - 270 + i * 180, cy + 170, 90, false, 1f);
            ui.caps(c, "DEALERS CANNOT LIE NOW", cx, cy + 246, 28, Brand.GOLD, 5, Paint.Align.CENTER);
        } else {
            String[] a = {"RIGHT FIRST TIME", "RIGHT AFTER THE TRUTH", "MISS BOTH", "THE BET, x1 TO x3"};
            String[] b = {"EVERY DEALER DRINKS 2", "EVERY DEALER DRINKS 1", "THE GUESSER DRINKS THE GAP", "MULTIPLIES ALL OF IT"};
            int[] col = {Felt.CASH, Felt.CASH, Brand.PAPER, Brand.YELLOW};
            int lit = (int) (now / 1500) % 4;
            for (int i = 0; i < 4; i++) {
                float y = cy - 190 + i * 100;
                ui.rect(c, cx - 430, y - 36, cx + 430, y + 52, i == lit ? Felt.FELT_LIGHT : Felt.FELT);
                ui.frame(c, cx - 430, y - 36, cx + 430, y + 52, i == lit ? Brand.YELLOW : 0x66e0b034, 3);
                ui.caps(c, a[i], cx - 406, y + 2, 24, Brand.GOLD, 4, Paint.Align.LEFT);
                ui.caps(c, b[i], cx - 406, y + 40, 30, col[i], 3, Paint.Align.LEFT);
            }
            ui.caps(c, "THEN THE NEXT PLAYER STANDS UP", cx, cy + 254, 26, Brand.PAPER, 5, Paint.Align.CENTER);
        }
        p.setStyle(Paint.Style.FILL);
    }

    // A speech bubble for the dealers' hints.
    private static void bubble(Canvas c, Ui ui, float x, float y, String text, int color) {
        float w = ui.width(text, 34, Brand.BLOCK) + 36;
        ui.rect(c, x, y - 40, x + w, y + 12, Felt.INK);
        ui.rect(c, x + 3, y - 37, x + w - 3, y + 9, 0xff0f2a22);
        ui.text(c, text, x + 18, y, 34, color, Brand.BLOCK, Paint.Align.LEFT);
    }

    private static void sceneCard(Canvas c, Ui ui, float cx, float cy, long now) {
        float t = (now % 3600) / 3600f;
        float sx;
        boolean up;
        if (t < 0.3f) { sx = 1; up = false; }
        else if (t < 0.42f) { sx = 1 - (t - 0.3f) / 0.12f; up = false; }
        else if (t < 0.54f) { sx = (t - 0.42f) / 0.12f; up = true; }
        else { sx = 1; up = true; }
        float w = 300, h = 420;
        float lift = t > 0.28f && t < 0.56f ? -26 : 0;
        c.save();
        c.translate(cx, cy + lift);
        c.scale(Math.max(0.02f, sx), 1);
        Cards.draw(ui, c, 12, -w / 2, -h / 2, w, h, up);
        c.restore();
        ui.caps(c, up ? "FACE UP" : "FACE DOWN", cx, cy + h / 2 + 60, 28, Brand.GOLD, 6, Paint.Align.CENTER);
    }

    private static void scenePoint(Canvas c, Ui ui, float cx, float cy, long now) {
        int n = 6, target = (int) ((now / 3600) % n);
        long e = now % 3600;
        float[] tp = ring(n, target, cx, cy + 10, 200);
        for (int i = 0; i < n; i++) {
            float[] p = ring(n, i, cx, cy + 10, 200);
            person(c, ui, p[0], p[1] - 10, 36, i, i == target && e > 2100);
            if (i != target && e > 2100) {
                float dx = tp[0] - p[0], dy = tp[1] - p[1], len = (float) Math.hypot(dx, dy);
                float ux = dx / len, uy = dy / len;
                float sx = p[0] + ux * 56, sy = p[1] - 10 + uy * 56, ex = tp[0] - ux * 62, ey = tp[1] - 10 - uy * 62;
                ui.p.setStyle(Paint.Style.STROKE);
                ui.p.setStrokeWidth(6);
                ui.p.setColor(Brand.YELLOW);
                c.drawLine(sx, sy, ex, ey, ui.p);
                ui.p.setStyle(Paint.Style.FILL);
                Path h = new Path();
                h.moveTo(ex + ux * 6, ey + uy * 6);
                h.lineTo(ex - ux * 16 - uy * 12, ey - uy * 16 + ux * 12);
                h.lineTo(ex - ux * 16 + uy * 12, ey - uy * 16 - ux * 12);
                h.close();
                c.drawPath(h, ui.p);
            }
        }
        String big = e < 700 ? "3" : e < 1400 ? "2" : e < 2100 ? "1" : "POINT";
        ui.text(c, big, cx, cy + 40, e < 2100 ? 120 : 90, e < 2100 ? Brand.GOLD : Brand.YELLOW, Brand.BLOCK, Paint.Align.CENTER);
    }

    private static void sceneWheel(Canvas c, Ui ui, float cx, float cy, long now) {
        float a = (now % 6000) / 6000f;
        float ang = 720 * (1 - (1 - a) * (1 - a) * (1 - a));
        int n = 6;
        int[] cols = {Brand.PURPLE, Brand.GREEN, Brand.GOLD, Brand.SELECTED};
        float rad = 250;
        RectF oval = new RectF(cx - rad, cy - rad + 20, cx + rad, cy + rad + 20);
        ui.p.setStyle(Paint.Style.FILL);
        for (int i = 0; i < n; i++) {
            ui.p.setColor(cols[i % cols.length]);
            c.drawArc(oval, -90 + ang + i * 60, 60, true, ui.p);
        }
        ui.p.setStyle(Paint.Style.STROKE);
        ui.p.setStrokeWidth(7);
        ui.p.setColor(Brand.PAPER);
        c.drawCircle(cx, cy + 20, rad, ui.p);
        for (int i = 0; i < n; i++) {
            double m = Math.toRadians(-90 + ang + (i + 0.5) * 60);
            ui.text(c, String.valueOf(i + 1), cx + (float) Math.cos(m) * rad * 0.72f, cy + 20 + (float) Math.sin(m) * rad * 0.72f + 18, 54,
                cols[i % cols.length] == Brand.GOLD ? Brand.INK : Brand.PAPER, Brand.BLOCK, Paint.Align.CENTER);
        }
        ui.p.setStyle(Paint.Style.FILL);
        ui.p.setColor(Brand.YELLOW);
        Path tri = new Path();
        tri.moveTo(cx - 26, cy + 20 - rad - 28); tri.lineTo(cx + 26, cy + 20 - rad - 28); tri.lineTo(cx, cy + 20 - rad + 22); tri.close();
        c.drawPath(tri, ui.p);
    }

    static void die(Canvas c, Ui ui, float x, float y, float s, int v) {
        ui.p.setStyle(Paint.Style.FILL);
        ui.p.setColor(Brand.PAPER);
        c.drawRoundRect(new RectF(x - s / 2, y - s / 2, x + s / 2, y + s / 2), s * 0.16f, s * 0.16f, ui.p);
        ui.p.setColor(Brand.INK);
        float d = s * 0.26f, r = s * 0.075f;
        boolean[][] on = {{false, false, false, false, true, false, false, false, false},
            {true, false, false, false, false, false, false, false, true},
            {true, false, false, false, true, false, false, false, true},
            {true, false, true, false, false, false, true, false, true},
            {true, false, true, false, true, false, true, false, true},
            {true, false, true, true, false, true, true, false, true}};
        boolean[] m = on[Math.max(1, Math.min(6, v)) - 1];
        for (int i = 0; i < 9; i++) if (m[i]) c.drawCircle(x + (i % 3 - 1) * d, y + (i / 3 - 1) * d, r, ui.p);
    }

    private static void sceneDice(Canvas c, Ui ui, float cx, float cy, long now) {
        long e = now % 3200;
        boolean rolling = e < 1300;
        int a = rolling ? 1 + (int) ((now / 90) % 6) : 4, b = rolling ? 1 + (int) ((now / 70 + 3) % 6) : 3;
        float wob = rolling ? (float) Math.sin(now / 60.0) * 14 : 0;
        c.save();
        c.rotate(rolling ? (float) Math.sin(now / 80.0) * 12 : 0, cx - 120, cy);
        die(c, ui, cx - 120, cy - 20 + wob, 200, a);
        c.restore();
        c.save();
        c.rotate(rolling ? (float) Math.cos(now / 70.0) * 12 : 0, cx + 120, cy);
        die(c, ui, cx + 120, cy - 20 - wob, 200, b);
        c.restore();
        ui.text(c, rolling ? "ROLLING" : "TOTAL " + (a + b), cx, cy + 230, 70, rolling ? Brand.GOLD : Brand.YELLOW, Brand.BLOCK, Paint.Align.CENTER);
    }

    private static void sceneClock(Canvas c, Ui ui, float cx, float cy, long now) {
        long e = now % 10000;
        String t; int col = Brand.PAPER; String cap;
        if (e < 3200) { t = String.format(java.util.Locale.US, "%.2f", Math.min(3.2, e / 1000.0)); cap = "RUNNING"; }
        else if (e < 7200) { t = "?.??"; cap = "HIDDEN, KEEP COUNTING"; col = Brand.GOLD; }
        else { t = "10.02"; cap = "PRESS OK NOW"; col = Brand.YELLOW; }
        ui.text(c, t, cx, cy + 50, 200, col, Brand.BLOCK, Paint.Align.CENTER);
        ui.caps(c, cap, cx, cy + 140, 30, Brand.GOLD, 6, Paint.Align.CENTER);
        ui.p.setStyle(Paint.Style.STROKE);
        ui.p.setStrokeWidth(10);
        ui.p.setColor(Brand.GOLD);
        c.drawCircle(cx, cy - 190, 70, ui.p);
        float a = (float) Math.toRadians(-90 + (e / 10000f) * 360);
        c.drawLine(cx, cy - 190, cx + (float) Math.cos(a) * 52, cy - 190 + (float) Math.sin(a) * 52, ui.p);
        c.drawLine(cx - 18, cy - 276, cx + 18, cy - 276, ui.p);
    }

    private static void sceneBomb(Canvas c, Ui ui, float cx, float cy, long now) {
        long e = now % 6000;
        float rate = 1.2f + 8f * (e / 6000f) * (e / 6000f);
        float pulse = 0.5f + 0.5f * (float) Math.sin(now / 1000.0 * rate * Math.PI);
        if (e > 5600) {
            float t = (e - 5600) / 400f;
            ui.p.setStyle(Paint.Style.FILL);
            ui.p.setColor(Brand.YELLOW);
            c.drawCircle(cx, cy, 120 + 260 * t, ui.p);
            ui.p.setColor(0xffe4572e);
            c.drawCircle(cx, cy, 80 + 180 * t, ui.p);
            ui.text(c, "BOOM", cx, cy + 36, 110, Brand.INK, Brand.BLOCK, Paint.Align.CENTER);
            return;
        }
        float r = 150 + 16 * pulse;
        ui.p.setStyle(Paint.Style.FILL);
        ui.p.setColor(Ui.mix(Brand.INK, 0xffb3262d, pulse * (e / 6000f)));
        c.drawCircle(cx, cy + 40, r, ui.p);
        ui.p.setColor(0x33ffffff);
        c.drawCircle(cx - 50, cy - 10, 36, ui.p);
        ui.p.setStyle(Paint.Style.STROKE);
        ui.p.setStrokeWidth(12);
        ui.p.setColor(Brand.GOLD);
        Path f = new Path();
        f.moveTo(cx + 40, cy + 40 - r + 8);
        f.quadTo(cx + 90, cy + 40 - r - 50, cx + 140, cy + 40 - r - 30);
        c.drawPath(f, ui.p);
        ui.p.setStyle(Paint.Style.FILL);
        ui.p.setColor(Brand.YELLOW);
        c.drawCircle(cx + 140, cy + 40 - r - 30, 14 + 10 * pulse, ui.p);
        ui.p.setColor(Brand.PAPER);
        c.drawCircle(cx + 140, cy + 40 - r - 30, 6, ui.p);
    }

    private static void sceneCoin(Canvas c, Ui ui, float cx, float cy, long now) {
        long e = now % 3600;
        float t = Math.min(1f, e / 2200f);
        float turns = 5.5f * (1 - (1 - t) * (1 - t));
        float sx = Math.max(0.05f, Math.abs((float) Math.cos(turns * Math.PI)));
        boolean heads = ((int) turns) % 2 == 0;
        float lift = -200 * (float) Math.sin(Math.PI * t);
        ui.p.setStyle(Paint.Style.FILL);
        ui.p.setColor(Brand.GOLD);
        c.drawOval(new RectF(cx - 150 * sx, cy - 150 + lift, cx + 150 * sx, cy + 150 + lift), ui.p);
        ui.p.setStyle(Paint.Style.STROKE);
        ui.p.setStrokeWidth(10);
        ui.p.setColor(Brand.YELLOW);
        c.drawOval(new RectF(cx - 126 * sx, cy - 126 + lift, cx + 126 * sx, cy + 126 + lift), ui.p);
        if (sx > 0.25f) {
            c.save();
            c.scale(sx, 1, cx, cy + lift);
            ui.text(c, heads ? "H" : "T", cx, cy + 50 + lift, 150, Brand.INK, Brand.BLOCK, Paint.Align.CENTER);
            c.restore();
        }
        if (e > 2300) ui.text(c, heads ? "HEADS" : "TAILS", cx, cy + 270, 70, Brand.YELLOW, Brand.BLOCK, Paint.Align.CENTER);
    }

    private static void sceneGlass(Canvas c, Ui ui, float cx, float cy, long now) {
        float t = (now % 3000) / 3000f;
        float level = t < 0.2f ? 1f : Math.max(0.35f, 1f - (t - 0.2f) * 1.1f);
        float top = cy - 170, bot = cy + 190, wTop = 190, wBot = 140;
        Path glass = new Path();
        glass.moveTo(cx - wTop / 2, top); glass.lineTo(cx + wTop / 2, top); glass.lineTo(cx + wBot / 2, bot); glass.lineTo(cx - wBot / 2, bot); glass.close();
        c.save();
        c.clipPath(glass);
        float ly = bot - (bot - top) * level;
        ui.rect(c, cx - 200, ly, cx + 200, bot + 4, 0xffe0a638);
        ui.rect(c, cx - 200, ly, cx + 200, ly + 12, 0xfffff0b8);
        c.restore();
        ui.p.setStyle(Paint.Style.STROKE);
        ui.p.setStrokeWidth(8);
        ui.p.setColor(Brand.PAPER);
        c.drawPath(glass, ui.p);
        ui.caps(c, "SIP", cx, cy + 290, 40, Brand.YELLOW, 10, Paint.Align.CENTER);
    }

    private static void sceneBar(Canvas c, Ui ui, float cx, float cy, long now) {
        float t = (now % 4000) / 4000f;
        ui.text(c, "PIZZA TOPPINGS", cx, cy - 120, 78, Brand.PAPER, Brand.BLOCK, Paint.Align.CENTER);
        float w = 700, h = 44, x = cx - w / 2, y = cy - 20;
        ui.rect(c, x, y, x + w, y + h, Brand.SELECTED);
        ui.rect(c, x, y, x + w * (1 - t), y + h, t > 0.75f ? 0xffe4572e : Brand.YELLOW);
        ui.text(c, String.valueOf(Math.max(0, 6 - (int) (t * 6))), cx, cy + 190, 150, t > 0.75f ? 0xffe4572e : Brand.GOLD, Brand.BLOCK, Paint.Align.CENTER);
        ui.caps(c, "ANSWER BEFORE IT EMPTIES", cx, cy + 250, 26, Brand.GOLD, 5, Paint.Align.CENTER);
    }

    private static void sceneVersus(Canvas c, Ui ui, float cx, float cy, long now) {
        ui.rect(c, cx - 400, cy - 200, cx - 12, cy + 200, Brand.PURPLE);
        ui.rect(c, cx + 12, cy - 200, cx + 400, cy + 200, Brand.GREEN);
        ui.wrap(c, "NEVER USE A PHONE AGAIN", cx - 206, cy - 40, 340, 46, 56, Brand.PAPER, Brand.BLOCK, Paint.Align.CENTER);
        ui.wrap(c, "NEVER WATCH A SCREEN AGAIN", cx + 206, cy - 40, 340, 46, 56, Brand.PAPER, Brand.BLOCK, Paint.Align.CENTER);
        float p = 0.5f + 0.5f * (float) Math.sin(now / 300.0);
        ui.text(c, "OR", cx, cy + 14, 52, Brand.YELLOW, Brand.BLOCK, Paint.Align.CENTER);
        for (int i = 0; i < 3; i++) person(c, ui, cx - 300 + i * 80, cy + 250, 26, i, i == 0 && p > 0.5f);
        for (int i = 0; i < 2; i++) person(c, ui, cx + 250 + i * 80, cy + 250, 26, i + 3, false);
    }

    private static void sceneHighLow(Canvas c, Ui ui, float cx, float cy, long now) {
        long e = now % 3600;
        int phase = (int) (e / 1800);
        Cards.draw(ui, c, 5, cx - 330, cy - 190, 220, 308, true);
        Cards.draw(ui, c, 22, cx + 110, cy - 190, 220, 308, phase == 1);
        float bob = 14 * (float) Math.sin(now / 250.0);
        ui.p.setStyle(Paint.Style.FILL);
        ui.p.setColor(Brand.YELLOW);
        Path up = new Path();
        up.moveTo(cx, cy - 210 - bob); up.lineTo(cx + 44, cy - 150 - bob); up.lineTo(cx - 44, cy - 150 - bob); up.close();
        c.drawPath(up, ui.p);
        ui.p.setColor(Brand.GOLD);
        Path dn = new Path();
        dn.moveTo(cx, cy + 40 + bob); dn.lineTo(cx + 44, cy - 20 + bob); dn.lineTo(cx - 44, cy - 20 + bob); dn.close();
        c.drawPath(dn, ui.p);
        ui.caps(c, "HIGHER OR LOWER", cx, cy + 230, 34, Brand.GOLD, 7, Paint.Align.CENTER);
    }

    private static void sceneWord(Canvas c, Ui ui, float cx, float cy, long now) {
        long e = now % 4800;
        String[] w = {"SURFING", "PENGUIN", "KARAOKE"};
        String word = w[(int) (now / 4800) % 3];
        ui.rect(c, cx - 380, cy - 220, cx + 380, cy + 40, Brand.NAVY);
        ui.frame(c, cx - 380, cy - 220, cx + 380, cy + 40, Brand.GOLD, 6);
        ui.text(c, word, cx, cy - 40, 130, Brand.PAPER, Brand.BLOCK, Paint.Align.CENTER);
        boolean good = e < 2400;
        float pulse = 0.5f + 0.5f * (float) Math.sin(now / 200.0);
        ui.p.setStyle(Paint.Style.FILL);
        ui.p.setColor(good ? Ui.mix(Brand.GREEN, Brand.YELLOW, pulse) : Brand.PANEL);
        c.drawCircle(cx - 150, cy + 190, 70, ui.p);
        ui.p.setColor(!good ? Ui.mix(Brand.PURPLE, Brand.YELLOW, pulse) : Brand.PANEL);
        c.drawCircle(cx + 150, cy + 190, 70, ui.p);
        ui.p.setStyle(Paint.Style.STROKE);
        ui.p.setStrokeWidth(14);
        ui.p.setColor(Brand.PAPER);
        Path ck = new Path();
        ck.moveTo(cx - 182, cy + 190); ck.lineTo(cx - 158, cy + 216); ck.lineTo(cx - 112, cy + 160);
        c.drawPath(ck, ui.p);
        c.drawLine(cx + 122, cy + 162, cx + 178, cy + 218, ui.p);
        c.drawLine(cx + 178, cy + 162, cx + 122, cy + 218, ui.p);
        ui.caps(c, "GOT IT", cx - 150, cy + 300, 24, Brand.GOLD, 5, Paint.Align.CENTER);
        ui.caps(c, "SKIP", cx + 150, cy + 300, 24, Brand.GOLD, 5, Paint.Align.CENTER);
    }

    private static void sceneKings(Canvas c, Ui ui, float cx, float cy, long now) {
        int n = (int) ((now / 1100) % 6);
        int filled = Math.min(4, n);
        for (int i = 0; i < 4; i++) {
            float x = cx - 330 + i * 170;
            ui.rect(c, x, cy - 200, x + 140, cy - 20, i < filled ? Brand.YELLOW : Brand.SELECTED);
            if (i < filled) ui.text(c, "K", x + 70, cy - 70, 120, Brand.INK, Brand.BLOCK, Paint.Align.CENTER);
        }
        ui.caps(c, "KINGS DRAWN", cx, cy + 20, 26, Brand.GOLD, 6, Paint.Align.CENTER);
        if (filled == 4) ui.text(c, "DRINK THE CUP", cx, cy + 190, 84, Brand.YELLOW, Brand.BLOCK, Paint.Align.CENTER);
        else ui.text(c, "KEEP DRAWING", cx, cy + 190, 84, Brand.PAPER, Brand.BLOCK, Paint.Align.CENTER);
    }

    private static void sceneChoose(Canvas c, Ui ui, float cx, float cy, long now) {
        boolean left = (now / 1500) % 2 == 0;
        float pulse = 0.5f + 0.5f * (float) Math.sin(now / 200.0);
        ui.rect(c, cx - 400, cy - 180, cx - 12, cy + 140, left ? Ui.mix(Brand.PURPLE, Brand.YELLOW, pulse * 0.4f) : Brand.PURPLE);
        ui.rect(c, cx + 12, cy - 180, cx + 400, cy + 140, !left ? Ui.mix(Brand.GREEN, Brand.YELLOW, pulse * 0.4f) : Brand.GREEN);
        ui.text(c, "LEFT", cx - 206, cy - 30, 84, Brand.PAPER, Brand.BLOCK, Paint.Align.CENTER);
        ui.text(c, "RIGHT", cx + 206, cy - 30, 84, Brand.PAPER, Brand.BLOCK, Paint.Align.CENTER);
        ui.caps(c, left ? "PRESS LEFT" : "PRESS RIGHT", cx, cy + 230, 36, Brand.YELLOW, 8, Paint.Align.CENTER);
    }

    private static void sceneSlot(Canvas c, Ui ui, float cx, float cy, long now) {
        // 0 chapter name, 1 GT logo, 2 Saint Bernard, 3 Buzz, 4 lucky seven
        String[] art = {null, "slots/gt.png", "slots/bernard.png", "slots/buzz.png", null};
        long e = now % 4800;
        for (int i = 0; i < 3; i++) {
            float x = cx - 270 + i * 190, y = cy - 140;
            ui.rect(c, x, y, x + 170, y + 220, Chrome.PAPER);
            ui.frame(c, x, y, x + 170, y + 220, Chrome.GOLD, 4);
            long stop = 1400 + i * 600;
            int idx = e < stop ? (int) ((now / 70 + i * 2) % 5) : 0;
            float mx = x + 85, my = y + 110;
            if (idx == 0) ui.text(c, new String[] {"\u039b", "\u03a7", "\u0391"}[i], mx, my + 34, 110, Chrome.PURPLE, Chrome.GREEK, Paint.Align.CENTER);
            else if (idx == 4) ui.text(c, "7", mx, my + 36, 100, 0xffb3262d, Chrome.SLAB, Paint.Align.CENTER);
            else Chrome.image(c, art[idx], x + 14, my - 80, x + 156, my + 80, 255);
        }
        ui.text(c, e > 3200 ? "LAMBDA CHI ALPHA" : "SPINNING", cx, cy + 190, e > 3200 ? 46 : 56, e > 3200 ? Brand.YELLOW : Brand.PAPER, Chrome.SLAB, Paint.Align.CENTER);
    }

    private static void sceneDrum(Canvas c, Ui ui, float cx, float cy, long now) {
        int live = 3;
        int at = (int) ((now / 1200) % 6);
        ui.p.setStyle(Paint.Style.FILL);
        ui.p.setColor(Chrome.TECH_GOLD);
        c.drawCircle(cx, cy - 20, 230, ui.p);
        ui.p.setColor(Chrome.PURPLE3);
        c.drawCircle(cx, cy - 20, 210, ui.p);
        for (int i = 0; i < 6; i++) {
            double a = Math.toRadians(-90 + i * 60);
            float hx = cx + (float) Math.cos(a) * 130, hy = cy - 20 + (float) Math.sin(a) * 130;
            ui.p.setColor(Chrome.TECH_GOLD);
            c.drawCircle(hx, hy, 44, ui.p);
            ui.p.setColor(i < at ? 0xff3a2a1a : Chrome.INK);
            c.drawCircle(hx, hy, 36, ui.p);
            if (i == at && at == live) { ui.p.setColor(0xffb3262d); c.drawCircle(hx, hy, 24, ui.p); }
            if (i < at) { ui.p.setColor(Chrome.MUTED); c.drawCircle(hx, hy, 9, ui.p); }
        }
        ui.p.setColor(Chrome.GOLD2);
        c.drawCircle(cx, cy - 20, 26, ui.p);
        ui.text(c, at == live ? "BANG" : "CLICK", cx, cy + 300, 60, at == live ? 0xffff7a6e : Brand.PAPER, Chrome.SLAB, Paint.Align.CENTER);
    }

    private static void sceneBottle(Canvas c, Ui ui, float cx, float cy, long now) {
        int n = 6;
        float t = (now % 5200) / 5200f;
        float ang = 360f * 3 * (1 - (1 - t) * (1 - t) * (1 - t)) + 36f;
        for (int i = 0; i < n; i++) {
            float[] p = ring(n, i, cx, cy - 10, 220);
            person(c, ui, p[0], p[1] - 10, 34, i, t > 0.97f && i == 0);
        }
        c.save();
        c.translate(cx, cy - 10);
        c.rotate(ang);
        ui.p.setStyle(Paint.Style.FILL);
        ui.p.setColor(0xff0f6b3a);
        c.drawRoundRect(new RectF(-34, -10, 34, 100), 18, 18, ui.p);
        Path neck = new Path();
        neck.moveTo(-34, -10); neck.lineTo(-13, -90); neck.lineTo(13, -90); neck.lineTo(34, -10); neck.close();
        c.drawPath(neck, ui.p);
        ui.p.setColor(Chrome.GOLD);
        c.drawRect(-14, -122, 14, -90, ui.p);
        ui.p.setColor(Chrome.PAPER);
        c.drawRect(-34, 20, 34, 72, ui.p);
        c.restore();
    }

    private static void sceneHorses(Canvas c, Ui ui, float cx, float cy, long now) {
        long e = now % 6000;
        int[] pos = new int[4];
        long steps = e / 450;
        int[] order = {1, 0, 1, 2, 3, 1, 0, 2, 1, 3, 0, 1, 2};
        for (int i = 0; i < steps && i < order.length; i++) pos[order[i]]++;
        for (int s = 0; s < 4; s++) {
            float y = cy - 200 + s * 100;
            ui.rect(c, cx - 400, y, cx + 400, y + 84, Chrome.PAPER);
            ui.rect(c, cx + 360, y, cx + 372, y + 84, Chrome.INK);
            ui.suit(c, s, cx - 370, y + 42, 20, s == 1 || s == 2 ? 0xffb3262d : Chrome.INK);
            Cards.draw(ui, c, s * 13, cx - 330 + pos[s] * 56, y + 4, 56, 76, true);
        }
        ui.caps(c, "FIRST OVER THE LINE WINS", cx, cy + 270, 26, Chrome.GOLD2, 6, Paint.Align.CENTER);
    }

    private static void sceneText(Canvas c, Ui ui, float cx, float cy, String text) {
        ui.rect(c, cx - 400, cy - 240, cx + 400, cy + 200, Brand.NAVY);
        ui.frame(c, cx - 400, cy - 240, cx + 400, cy + 200, Brand.GOLD, 6);
        ui.wrap(c, text, cx, cy - 60, 700, 58, 76, Brand.PAPER, ui.bold, Paint.Align.CENTER);
        ui.caps(c, "EXAMPLE CARD", cx, cy + 150, 24, Brand.GOLD, 6, Paint.Align.CENTER);
    }

    static boolean next(int k) {
        return k == KeyEvent.KEYCODE_DPAD_RIGHT || Games.ok(k);
    }
}
