package com.fireframe.home;

import java.util.ArrayList;
import java.util.Random;

// Calendario Azteca, the rules only. No Android classes, so the plain Java tests can run it.
// The rules are the house rules published at caigo.mx/juegos/calendario-azteca:
//   a fixed row of 6 cards in the middle and the rest of the deck face down in concentric ovals round it;
//   the middle row is worth 1 shot, the second oval 2 sips, the third oval and outwards 1 sip each;
//   on your turn you pick any face down card, call red or black and turn it over;
//   right: it stays face up and the turn passes; wrong: you drink everything that is face up plus that card,
//   then all of them leave the table and the holes in the inner rings are filled from the rings outside them;
//   the game ends when only the 6 middle cards are left and somebody misses; if all 6 are guessed they are
//   replaced from the discard pile and play goes on until somebody misses.
final class AztecLogic {
    static final int RINGS = 4;                       // ring 0 is the straight row of six, rings 1 to 3 are ovals
    static final int[] COUNT = {6, 10, 16, 20};       // 52 cards in all
    // The layout. Positions are in "table units": x from -1 to 1 across the outer oval and y from -1 to 1 down it, and
    // the drawing code multiplies by AX and AY (pixels on the 1920 by 1080 canvas) and adds the table centre CX, CY.
    // The numbers were found by trying a grid so that no two cards touch and everything sits inside the safe area
    // (a test checks it).
    static final float[] RX = {0, .56f, .76f, 1f}, RY = {0, .48f, .74f, 1f}; // each oval as a fraction of the outer one
    static final float ROW_STEP = .145f;              // distance between the cards of the middle row, in x units
    static final float AX = 790, AY = 300;            // half width and half height of the outer oval, in pixels
    static final float CX = 960, CY = 575;            // the middle of the table
    static final float[] CW = {92, 52, 50, 48}, CH = {128, 72, 70, 68}; // card sizes on each ring, in pixels

    static final int PICK = 0, CALL = 1, RIGHT = 2, WRONG = 3, OVER = 4;
    static final int RED = 0, BLACK = 1;

    // what a card on each ring is worth when somebody has to drink
    static int shotsOf(int ring) { return ring == 0 ? 1 : 0; }
    static int sipsOf(int ring) { return ring == 0 ? 0 : ring == 1 ? 2 : 1; }

    static final float[][][] POS = new float[RINGS][][];
    static {
        POS[0] = new float[COUNT[0]][];
        for (int i = 0; i < COUNT[0]; i++) POS[0][i] = new float[] {(i - (COUNT[0] - 1) / 2f) * ROW_STEP, 0};
        for (int r = 1; r < RINGS; r++) {
            // spread the cards evenly along the length of the oval, not evenly in angle, so the sides are not crowded
            int steps = 4000, n = COUNT[r];
            double[] len = new double[steps + 1];
            double px = 0, py = -RY[r] * AY; // the top of the oval, where the walk starts
            for (int s = 1; s <= steps; s++) {
                double t = -Math.PI / 2 + 2 * Math.PI * s / steps;
                double x = RX[r] * AX * Math.cos(t), y = RY[r] * AY * Math.sin(t);
                len[s] = len[s - 1] + Math.hypot(x - px, y - py);
                px = x; py = y;
            }
            POS[r] = new float[n][];
            int s = 0;
            for (int i = 0; i < n; i++) {
                double target = (i + .5) / n * len[steps];
                while (s < steps && len[s] < target) s++;
                double t = -Math.PI / 2 + 2 * Math.PI * s / steps;
                POS[r][i] = new float[] {(float) (RX[r] * Math.cos(t)), (float) (RY[r] * Math.sin(t))};
            }
        }
    }

    final Random rng;
    final int[][] card = new int[RINGS][];            // card id (0 to 51, see Cards) or -1 for an empty place
    final boolean[][] open = new boolean[RINGS][];    // face up, kept because it was guessed
    final ArrayList<Integer> discard = new ArrayList<>();
    final ArrayList<int[]> moves = new ArrayList<>(); // the last refill: {fromRing, fromIdx, toRing, toIdx, card}
    int ring, idx;                                    // the cursor
    int phase = PICK, turn;
    int called;                                       // RED or BLACK
    int shownRing, shownIdx;                          // the card that was just turned over
    boolean right;                                    // was the last call right
    int shots, sips;                                  // what the loser has to drink
    boolean lastRound;                                // only the middle row was left when the card was turned
    boolean lastCard;                                 // and the card turned was the last face down card of it: missing that one ends the game
    boolean recycled;                                 // the middle row was just replaced from the discard pile
    boolean cleared;                                  // the table ran out of face down cards and was reset

    AztecLogic(Random rng) {
        this.rng = rng;
        for (int r = 0; r < RINGS; r++) { card[r] = new int[COUNT[r]]; open[r] = new boolean[COUNT[r]]; }
        deal();
    }

    final void deal() {
        int[] deck = new int[52];
        for (int i = 0; i < 52; i++) deck[i] = i;
        for (int i = 51; i > 0; i--) { int j = rng.nextInt(i + 1); int t = deck[i]; deck[i] = deck[j]; deck[j] = t; }
        int k = 0;
        for (int r = 0; r < RINGS; r++) for (int i = 0; i < COUNT[r]; i++) { card[r][i] = deck[k++]; open[r][i] = false; }
        discard.clear();
        moves.clear();
        phase = PICK; ring = 0; idx = 0;
        shots = 0; sips = 0; lastRound = false; lastCard = false; recycled = false; cleared = false;
    }

    boolean selectable(int r, int i) { return card[r][i] >= 0 && !open[r][i]; }

    int cardsOnTable() {
        int n = 0;
        for (int r = 0; r < RINGS; r++) for (int i = 0; i < COUNT[r]; i++) if (card[r][i] >= 0) n++;
        return n;
    }

    int faceUp() {
        int n = 0;
        for (int r = 0; r < RINGS; r++) for (int i = 0; i < COUNT[r]; i++) if (card[r][i] >= 0 && open[r][i]) n++;
        return n;
    }

    int faceDown() {
        int n = 0;
        for (int r = 0; r < RINGS; r++) for (int i = 0; i < COUNT[r]; i++) if (selectable(r, i)) n++;
        return n;
    }

    // Only the middle row is left: from here a miss clears what is face up and play goes on until the last card is missed.
    boolean finalRound() {
        for (int r = 1; r < RINGS; r++) for (int i = 0; i < COUNT[r]; i++) if (card[r][i] >= 0) return false;
        return true;
    }

    // What is owed right now, counting every face up card (and, once it is turned, the card that was missed).
    void owed() {
        shots = 0; sips = 0;
        for (int r = 0; r < RINGS; r++) for (int i = 0; i < COUNT[r]; i++)
            if (card[r][i] >= 0 && open[r][i]) { shots += shotsOf(r); sips += sipsOf(r); }
    }

    // ---- the cursor ----

    // Moves the cursor to the nearest face down card in a direction (dx, dy are -1, 0 or 1). Returns false if
    // there is nothing to move to.
    boolean move(int dx, int dy) {
        float cx = POS[ring][idx][0] * AX, cy = POS[ring][idx][1] * AY;
        int bestR = -1, bestI = -1, wrapR = -1, wrapI = -1;
        float best = Float.MAX_VALUE, wrap = Float.MAX_VALUE;
        for (int r = 0; r < RINGS; r++) for (int i = 0; i < COUNT[r]; i++) {
            if (!selectable(r, i) || (r == ring && i == idx)) continue;
            float ex = POS[r][i][0] * AX - cx, ey = POS[r][i][1] * AY - cy;
            float along = ex * dx + ey * dy, across = Math.abs(ex * dy - ey * dx);
            if (along > 8) {
                float score = along + 1.6f * across;
                if (score < best) { best = score; bestR = r; bestI = i; }
            } else if (along < -8) {
                float score = 1.6f * across + along * .5f; // a long way the other side, in line with where we were
                if (score < wrap) { wrap = score; wrapR = r; wrapI = i; }
            }
        }
        if (bestR < 0) { bestR = wrapR; bestI = wrapI; }
        if (bestR < 0) return false;
        ring = bestR; idx = bestI;
        return true;
    }

    // Puts the cursor on a face down card, the nearest to where it was, if the one it is on is gone.
    void settle() {
        if (selectable(ring, idx)) return;
        float cx = POS[ring][idx][0] * AX, cy = POS[ring][idx][1] * AY, best = Float.MAX_VALUE;
        int br = -1, bi = -1;
        for (int r = 0; r < RINGS; r++) for (int i = 0; i < COUNT[r]; i++) {
            if (!selectable(r, i)) continue;
            float d = (float) Math.hypot(POS[r][i][0] * AX - cx, POS[r][i][1] * AY - cy);
            if (d < best) { best = d; br = r; bi = i; }
        }
        if (br >= 0) { ring = br; idx = bi; }
    }

    // ---- the turn ----

    // OK on the highlighted card: now the player calls its colour.
    boolean pick() {
        if (phase != PICK || !selectable(ring, idx)) return false;
        phase = CALL;
        return true;
    }

    void cancel() { if (phase == CALL) phase = PICK; }

    // The call. Turns the card over and works out what happens.
    void call(int color) {
        if (phase != CALL) return;
        called = color;
        shownRing = ring; shownIdx = idx;
        int c = card[ring][idx];
        right = Cards.red(c) == (color == RED);
        lastRound = finalRound();
        lastCard = lastRound && faceDown() == 1;
        open[ring][idx] = true;
        if (right) { phase = RIGHT; return; }
        owed();
        phase = lastCard ? OVER : WRONG;   // missing the last card of the middle row ends the game right away
    }

    // OK after the result. Passes the turn, or clears what was missed and refills the table.
    void next() {
        moves.clear();
        recycled = false; cleared = false;
        if (phase == RIGHT) {
            turn++;
            phase = PICK;
            checkEmpty();
            settle();
        } else if (phase == WRONG) {
            if (lastCard) { phase = OVER; return; }
            clearOpen();
            if (!lastRound) refill();   // with only the middle row left nothing is left to fill it from
            turn++;
            phase = PICK;
            settle();
        } else if (phase == OVER) {
            deal();
            turn++;
        }
    }

    // Every card is face up: in the last round they are guessed and the middle row is replaced from the discard
    // pile, otherwise the table is simply cleared and refilled.
    private void checkEmpty() {
        for (int r = 0; r < RINGS; r++) for (int i = 0; i < COUNT[r]; i++) if (selectable(r, i)) return;
        boolean last = finalRound();
        clearOpen();
        if (last) { refillMiddle(); recycled = true; }
        else { refill(); cleared = true; }
    }

    private void clearOpen() {
        for (int r = 0; r < RINGS; r++) for (int i = 0; i < COUNT[r]; i++)
            if (card[r][i] >= 0 && open[r][i]) { discard.add(card[r][i]); card[r][i] = -1; open[r][i] = false; }
    }

    // Holes in an inner ring are filled with the nearest card of the next ring out, so the table closes in
    // on the middle. Holes on the outside stay empty.
    private void refill() {
        for (int r = 0; r < RINGS - 1; r++) {
            for (int i = 0; i < COUNT[r]; i++) {
                if (card[r][i] >= 0) continue;
                int fr = -1, fi = -1;
                for (int s = r + 1; s < RINGS && fr < 0; s++) {
                    float best = Float.MAX_VALUE;
                    for (int j = 0; j < COUNT[s]; j++) {
                        if (card[s][j] < 0) continue;
                        float d = (float) Math.hypot((POS[s][j][0] - POS[r][i][0]) * AX, (POS[s][j][1] - POS[r][i][1]) * AY);
                        if (d < best) { best = d; fr = s; fi = j; }
                    }
                }
                if (fr < 0) continue;
                moves.add(new int[] {fr, fi, r, i, card[fr][fi]});
                card[r][i] = card[fr][fi];
                card[fr][fi] = -1;
            }
        }
        if (finalRound()) { int have = 0; for (int i = 0; i < COUNT[0]; i++) if (card[0][i] >= 0) have++; if (have < COUNT[0]) refillMiddle(); }
    }

    // Deals the empty places of the middle row from the shuffled discard pile.
    private void refillMiddle() {
        for (int i = discard.size() - 1; i > 0; i--) { int j = rng.nextInt(i + 1); int t = discard.get(i); discard.set(i, discard.get(j)); discard.set(j, t); }
        for (int i = 0; i < COUNT[0] && !discard.isEmpty(); i++)
            if (card[0][i] < 0) { card[0][i] = discard.remove(discard.size() - 1); open[0][i] = false; recycled = true; }
    }

    String owedText() {
        String s = "";
        if (shots > 0) s = shots + (shots == 1 ? " SHOT" : " SHOTS");
        if (sips > 0) s += (s.isEmpty() ? "" : " AND ") + sips + (sips == 1 ? " SIP" : " SIPS");
        return s.isEmpty() ? "NOTHING" : s;
    }
}
