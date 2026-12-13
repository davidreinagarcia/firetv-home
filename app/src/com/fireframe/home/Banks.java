package com.fireframe.home;

// The spicy question banks. An entry is "TAG|text": the tag is M (mild), S (spicy) or U (unhinged), and an R after
// it ("SR|...") marks a card that puts tension between two people in the room. A game plays the entries at or below
// the level the players picked, so UNHINGED mixes in all three.
final class Banks {
    static final String[] LEVELS = {"MILD", "SPICY", "UNHINGED"};
    static int level = 2; // every card, mild to unhinged, shuffled together

    static int lvl(String e) {
        char t = e.charAt(0);
        return t == 'U' ? 2 : t == 'S' ? 1 : 0;
    }

    static boolean room(String e) {
        return e.indexOf('|') > 1 && e.charAt(1) == 'R';
    }

    static String text(String e) {
        return e.substring(e.indexOf('|') + 1);
    }

    // The old plain lists count as mild.
    static String[] mild(String[] plain) {
        String[] o = new String[plain.length];
        for (int i = 0; i < o.length; i++) o[i] = "M|" + plain[i];
        return o;
    }

    static String[] join(String[]... parts) {
        int n = 0;
        for (String[] p : parts) n += p.length;
        String[] o = new String[n];
        int k = 0;
        for (String[] p : parts) for (String s : p) o[k++] = s;
        return o;
    }

    static String[] pick(String[] all, int level) {
        int n = 0;
        for (String e : all) if (lvl(e) <= level) n++;
        String[] o = new String[n];
        int k = 0;
        for (String e : all) if (lvl(e) <= level) o[k++] = e;
        return o;
    }

    // The banks the games play, at the chosen level.
    static String[] never() { return pick(join(mild(Prompts.NEVER), BankNever.RAW), level); }
    static String[] likely() { return pick(join(mild(Prompts.LIKELY), BankLikely.RAW), level); }
    static String[] rather() { return pick(join(mild(Prompts2.RATHER), BankRather.RAW), level); }
    static String[] truths() { return pick(join(mild(Prompts2.TRUTH), BankTruth.TRUTH), level); }
    static String[] dares() { return pick(join(mild(Prompts2.DARE), BankTruth.DARE), level); }
    static String[] categories() { return pick(join(mild(Prompts2.CATEGORIES), BankWords.CATEGORIES), level); }
    static String[] charades() { return pick(join(mild(Prompts2.CHARADES), BankWords.CHARADES), level); }
    static String[] confess() { return pick(BankConfess.RAW, level); }
}
