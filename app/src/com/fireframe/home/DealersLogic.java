package com.fireframe.home;

import java.util.Random;

// The rules of Fuck the DealerS, with no Android classes so they can be tested.
//
// One player (the guesser) stands in front of the TV with their back to it. Everyone else is the dealers.
// A random card is shown on the TV with only the TYPE of a first hint: greater than, lower than or between.
// The dealers see the card and the type, agree on ONE hint and tell it to the guesser. They may lie.
// The guesser reads their faces and the remote holder keys in a bet (x1 to x3) and the guess.
//   First guess right: every dealer drinks 2, times the bet.
//   First guess wrong: the screen switches to higher or lower, and now the dealers must tell the truth.
//   Second guess right: every dealer drinks 1, times the bet.
//   Both wrong: the guesser drinks the gap, times the bet.
// Then the card goes face up on the table, the next player stands up, and it goes on until the deck is gone.
// The "dumbass rule": a guess at a value with all four cards already out costs the guesser 5 more.
final class DealersLogic {
    static final int STUDY = 0, TURN = 1, GUESS1 = 2, GUESS2 = 3, REVEAL = 4, END = 5;
    static final int GREATER = 0, LOWER = 1, BETWEEN = 2;
    static final int FIRST_EACH = 2, SECOND_EACH = 1, IMPOSSIBLE = 5, MAX_MULT = 3;
    static final long GUESS_MS = 30000;

    final int players;
    final Random rng;
    final int[] deck = new int[52];
    int pos, guesser, phase;
    int top = -1, hintType, mult = 1;
    int guess1, guess2;
    boolean higher;                    // the truth after a wrong first guess: the card is higher than guess1
    final int[] shown = new int[13];   // face up cards by rank 0 to 12
    final int[][] column = new int[13][4];
    final int[] sips;                  // everything each player has drunk this game

    // what happened in the last round
    int eachSips, guesserSips, bonusSips, lastCard = -1;
    boolean firstTry, secondTry, miss;

    DealersLogic(int players, Random rng) {
        this.players = Math.max(2, players);
        this.rng = rng;
        sips = new int[this.players];
        reset();
    }

    final void reset() {
        for (int i = 0; i < 52; i++) deck[i] = i;
        for (int i = 51; i > 0; i--) { int j = rng.nextInt(i + 1); int t = deck[i]; deck[i] = deck[j]; deck[j] = t; }
        pos = 0; lastCard = -1; top = -1;
        java.util.Arrays.fill(shown, 0);
        java.util.Arrays.fill(sips, 0);
        guesser = rng.nextInt(players);
        clearRound();
        phase = STUDY;
    }

    private void clearRound() {
        mult = 1; guess1 = 0; guess2 = 0; eachSips = 0; guesserSips = 0; bonusSips = 0;
        firstTry = secondTry = miss = false;
    }

    static int value(int card) { return card % 13 + 1; }
    int actual() { return value(top); }
    boolean exhausted(int value) { return shown[value - 1] >= 4; }
    int cardsLeft() { return 52 - pos; }
    int left(int p) { return (p + 1) % players; }
    int dealers() { return players - 1; }

    // Which hint types can be told truthfully about this value, so a card is never given an empty one.
    static boolean valid(int type, int v) {
        switch (type) {
            case GREATER: return v >= 3;
            case LOWER: return v <= 11;
            default: return true;
        }
    }

    // The guesser has studied the table and turns around.
    void begin() { if (phase == STUDY) phase = TURN; }

    // The card goes up on the TV, with its type of hint.
    void deal() {
        if (phase != TURN) return;
        top = deck[pos];
        int v = actual(), t;
        do { t = rng.nextInt(3); } while (!valid(t, v));
        hintType = t;
        clearRound();
        phase = GUESS1;
    }

    // The bet: x1 to x3, only before the first guess.
    void setMult(int m) { if (phase == GUESS1) mult = Math.max(1, Math.min(MAX_MULT, m)); }

    // The remote holder keys in what the guesser said (1 to 13).
    void lock(int v) {
        if (phase != GUESS1 && phase != GUESS2) return;
        v = Math.max(1, Math.min(13, v));
        if (exhausted(v)) { bonusSips += IMPOSSIBLE; sips[guesser] += IMPOSSIBLE; }
        int a = actual();
        if (phase == GUESS1) {
            guess1 = v;
            if (v == a) { firstTry = true; payDealers(FIRST_EACH * mult); reveal(); }
            else { higher = a > v; phase = GUESS2; }
        } else {
            guess2 = v;
            if (v == a) { secondTry = true; payDealers(SECOND_EACH * mult); }
            else { miss = true; guesserSips = Math.abs(v - a) * mult; sips[guesser] += guesserSips; }
            reveal();
        }
    }

    private void payDealers(int each) {
        eachSips = each;
        for (int p = 0; p < players; p++) if (p != guesser) sips[p] += each;
    }

    private void reveal() {
        int r = top % 13;
        column[r][shown[r]++] = top;
        lastCard = top;
        pos++;
        phase = REVEAL;
    }

    // OK after the result: the next player steps up, or the game is over.
    void next() {
        if (phase == END) { reset(); return; }
        if (phase != REVEAL) return;
        if (pos >= 52) { phase = END; return; }
        guesser = left(guesser);
        clearRound();
        phase = STUDY;
    }

    int worst() {
        int w = 0;
        for (int i = 1; i < players; i++) if (sips[i] > sips[w]) w = i;
        return w;
    }
}
