package com.fireframe.home;

// Ride the Bus rules as plain functions. Cards are 0 to 51 as in Cards (rank 0 is the ace, low).
final class BusRules {
    static final int RED = 0, BLACK = 1;
    static final int HIGHER = 0, LOWER = 1;
    static final int INSIDE = 0, OUTSIDE = 1;

    // Round 1: guess the colour.
    static boolean color(int guess, int card) {
        return guess == (Cards.red(card) ? RED : BLACK);
    }

    // Round 2: higher or lower than the previous card. A tie is a miss.
    static boolean higherLower(int guess, int prev, int card) {
        int a = Cards.rank(prev), b = Cards.rank(card);
        if (a == b) return false;
        return guess == (b > a ? HIGHER : LOWER);
    }

    // Round 3: strictly between the first two cards, or strictly outside. Touching either is a miss.
    static boolean insideOutside(int guess, int c1, int c2, int card) {
        int lo = Math.min(Cards.rank(c1), Cards.rank(c2));
        int hi = Math.max(Cards.rank(c1), Cards.rank(c2));
        int r = Cards.rank(card);
        if (r == lo || r == hi) return false;
        boolean inside = r > lo && r < hi;
        return guess == (inside ? INSIDE : OUTSIDE);
    }

    // Round 4: guess the suit.
    static boolean suit(int guess, int card) {
        return guess == Cards.suit(card);
    }
}
