package com.fireframe.home;

// Checks for the parts of FireFrame that are plain Java. Run them with ./test.sh
public class Tests {
    static int failed;

    static void check(String what, boolean ok) {
        if (!ok) { failed++; System.out.println("FAIL  " + what); }
    }

    public static void main(String[] args) {
        // Ride the Bus (cards are 0 to 51: rank 0 is the ace, suits spades, hearts, diamonds, clubs)
        int ace = 0, four = 3, nine = 8, kingS = 12, fiveH = 13 + 4, nineD = 26 + 8, kingC = 39 + 12;
        check("hearts are red", Cards.red(fiveH) && Cards.red(nineD) && !Cards.red(ace) && !Cards.red(kingC));
        check("color guess", BusRules.color(BusRules.RED, fiveH) && !BusRules.color(BusRules.RED, kingC) && BusRules.color(BusRules.BLACK, kingS));
        check("higher or lower", BusRules.higherLower(BusRules.HIGHER, four, nine) && BusRules.higherLower(BusRules.LOWER, nine, four));
        check("a tie misses higher and lower", !BusRules.higherLower(BusRules.HIGHER, nine, nineD) && !BusRules.higherLower(BusRules.LOWER, nine, nineD));
        check("ace is low", BusRules.higherLower(BusRules.HIGHER, ace, four) && !BusRules.higherLower(BusRules.LOWER, ace, four));
        check("inside", BusRules.insideOutside(BusRules.INSIDE, four, kingS, nine) && !BusRules.insideOutside(BusRules.OUTSIDE, four, kingS, nine));
        check("outside", BusRules.insideOutside(BusRules.OUTSIDE, four, nine, kingS) && BusRules.insideOutside(BusRules.OUTSIDE, nine, four, ace));
        int fourH = 13 + 3;
        check("touching either boundary misses both guesses", !BusRules.insideOutside(BusRules.INSIDE, four, kingS, kingC) && !BusRules.insideOutside(BusRules.OUTSIDE, four, kingS, kingC)
            && !BusRules.insideOutside(BusRules.INSIDE, four, kingS, fourH) && !BusRules.insideOutside(BusRules.OUTSIDE, four, kingS, fourH));
        check("suit guess", BusRules.suit(1, fiveH) && !BusRules.suit(0, fiveH) && BusRules.suit(3, kingC));


        // Calendario Azteca
        {
            AztecLogic z = new AztecLogic(new java.util.Random(7));
            boolean[] seen = new boolean[52]; int cnt = 0; boolean dup = false;
            for (int r = 0; r < AztecLogic.RINGS; r++) for (int i = 0; i < AztecLogic.COUNT[r]; i++) { int cd = z.card[r][i]; if (cd < 0 || seen[cd]) dup = true; else { seen[cd] = true; cnt++; } }
            check("azteca deals all 52 cards once", cnt == 52 && !dup && z.cardsOnTable() == 52);
            check("azteca ring sizes add up to 52", AztecLogic.COUNT[0] + AztecLogic.COUNT[1] + AztecLogic.COUNT[2] + AztecLogic.COUNT[3] == 52);
            check("azteca values", AztecLogic.shotsOf(0) == 1 && AztecLogic.sipsOf(0) == 0 && AztecLogic.sipsOf(1) == 2 && AztecLogic.sipsOf(2) == 1 && AztecLogic.sipsOf(3) == 1 && AztecLogic.shotsOf(2) == 0);
            // no two cards touch and all of them are inside the safe area
            boolean clash = false, outside = false;
            for (int ra = 0; ra < 4; ra++) for (int ia = 0; ia < AztecLogic.COUNT[ra]; ia++) {
                float xa = AztecLogic.POS[ra][ia][0] * AztecLogic.AX, ya = AztecLogic.POS[ra][ia][1] * AztecLogic.AY;
                if (AztecLogic.CY + ya - AztecLogic.CH[ra] / 2 < 232 || AztecLogic.CY + ya + AztecLogic.CH[ra] / 2 > 920
                    || AztecLogic.CX + xa - AztecLogic.CW[ra] / 2 < 110 || AztecLogic.CX + xa + AztecLogic.CW[ra] / 2 > 1810) outside = true;
                for (int rb = ra; rb < 4; rb++) for (int ib = (rb == ra ? ia + 1 : 0); ib < AztecLogic.COUNT[rb]; ib++) {
                    float xb = AztecLogic.POS[rb][ib][0] * AztecLogic.AX, yb = AztecLogic.POS[rb][ib][1] * AztecLogic.AY;
                    float gx = Math.abs(xa - xb) - (AztecLogic.CW[ra] + AztecLogic.CW[rb]) / 2, gy = Math.abs(ya - yb) - (AztecLogic.CH[ra] + AztecLogic.CH[rb]) / 2;
                    if (gx < 6 && gy < 6) clash = true;
                }
            }
            check("azteca cards never touch", !clash);
            check("azteca cards stay inside the safe area", !outside);
            // the cursor can reach every card
            boolean[][] reach = new boolean[AztecLogic.RINGS][20];
            java.util.ArrayDeque<int[]> q = new java.util.ArrayDeque<>();
            z.ring = 0; z.idx = 0; q.add(new int[] {0, 0}); reach[0][0] = true; int[][] dirs = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
            int reached = 1;
            while (!q.isEmpty()) {
                int[] cur = q.poll();
                for (int[] d : dirs) { z.ring = cur[0]; z.idx = cur[1]; if (z.move(d[0], d[1]) && !reach[z.ring][z.idx]) { reach[z.ring][z.idx] = true; reached++; q.add(new int[] {z.ring, z.idx}); } }
            }
            if (reached != 52) for (int r = 0; r < 4; r++) for (int i = 0; i < AztecLogic.COUNT[r]; i++) if (!reach[r][i]) System.out.println("unreachable " + r + "," + i + " at " + AztecLogic.POS[r][i][0] + "," + AztecLogic.POS[r][i][1]);
            check("azteca cursor reaches every card", reached == 52);
            // a right guess keeps the card up and passes the turn; the colour is the card's colour
            z = new AztecLogic(new java.util.Random(7));
            z.ring = 1; z.idx = 3; int cd = z.card[1][3];
            check("azteca pick then call", z.pick() && z.phase == AztecLogic.CALL);
            z.call(Cards.red(cd) ? AztecLogic.RED : AztecLogic.BLACK);
            check("azteca right call stays open", z.right && z.phase == AztecLogic.RIGHT && z.open[1][3] && z.faceUp() == 1);
            z.next();
            check("azteca turn passes", z.turn == 1 && z.phase == AztecLogic.PICK && !z.selectable(1, 3));
            // miss: pays the open cards plus the missed one. Open a middle card (1 shot) and a ring 1 card (2 sips), miss on ring 2 (1 sip).
            z.ring = 0; z.idx = 2; int c0 = z.card[0][2]; z.pick(); z.call(Cards.red(c0) ? AztecLogic.RED : AztecLogic.BLACK); z.next();
            z.ring = 2; z.idx = 5; int c2 = z.card[2][5]; z.pick(); z.call(Cards.red(c2) ? AztecLogic.BLACK : AztecLogic.RED);
            check("azteca wrong call", !z.right && z.phase == AztecLogic.WRONG);
            check("azteca penalty adds up", z.shots == 1 && z.sips == 2 + 1 && z.owedText().equals("1 SHOT AND 3 SIPS"));
            z.next();
            check("azteca table closes in", z.phase == AztecLogic.PICK && z.faceUp() == 0 && z.cardsOnTable() == 52 - 3 && z.discard.size() == 3);
            boolean middleFull = true; for (int i = 0; i < 6; i++) if (z.card[0][i] < 0) middleFull = false;
            boolean ring1Full = true; for (int i = 0; i < 10; i++) if (z.card[1][i] < 0) ring1Full = false;
            check("azteca inner rings are refilled, holes stay outside", middleFull && ring1Full && z.moves.size() >= 3);
            int outerHoles = 0; for (int i = 0; i < 20; i++) if (z.card[3][i] < 0) outerHoles++;
            check("azteca outer holes stay empty", outerHoles >= 1);
            // the last six: a miss only ends the game when it is the very last card
            AztecLogic f = new AztecLogic(new java.util.Random(3));
            for (int r = 1; r < AztecLogic.RINGS; r++) for (int i = 0; i < AztecLogic.COUNT[r]; i++) { f.discard.add(f.card[r][i]); f.card[r][i] = -1; }
            f.ring = 0; f.idx = 0; f.phase = AztecLogic.PICK;
            int misses = 0; boolean sizeOk = true;
            while (f.phase != AztecLogic.OVER && misses < 10) {
                f.settle(); int before = f.cardsOnTable();
                f.pick();
                f.call(Cards.red(f.card[f.ring][f.idx]) ? AztecLogic.BLACK : AztecLogic.RED);
                misses++;
                if (f.phase == AztecLogic.OVER) break;
                f.next();
                if (f.cardsOnTable() != before - 1) sizeOk = false;
            }
            check("azteca last six: five misses go on, the sixth ends it", f.phase == AztecLogic.OVER && misses == 6 && sizeOk);
            AztecLogic h = new AztecLogic(new java.util.Random(4));
            for (int r = 1; r < AztecLogic.RINGS; r++) for (int i = 0; i < AztecLogic.COUNT[r]; i++) { h.discard.add(h.card[r][i]); h.card[r][i] = -1; }
            h.ring = 0; h.idx = 0; h.phase = AztecLogic.PICK;
            for (int k = 0; k < 6; k++) { h.settle(); h.pick(); h.call(Cards.red(h.card[h.ring][h.idx]) ? AztecLogic.RED : AztecLogic.BLACK); h.next(); }
            check("azteca last six: guessing all six deals the middle again", h.phase == AztecLogic.PICK && h.recycled && h.cardsOnTable() == 6 && h.faceUp() == 0);
            // play a whole game with a random player: it must end, with nothing lost
            for (int seed = 0; seed < 40; seed++) {
                java.util.Random rr = new java.util.Random(seed);
                AztecLogic y = new AztecLogic(rr);
                int guard = 0; boolean ended = false;
                while (guard++ < 20000) {
                    if (y.phase == AztecLogic.PICK) { y.settle(); y.pick(); }
                    else if (y.phase == AztecLogic.CALL) y.call(rr.nextBoolean() ? AztecLogic.RED : AztecLogic.BLACK);
                    else if (y.phase == AztecLogic.OVER) { ended = true; break; }
                    else y.next();
                    int total = y.cardsOnTable() + y.discard.size();
                    if (total != 52) { check("azteca keeps 52 cards (seed " + seed + ")", false); break; }
                }
                check("azteca game ends (seed " + seed + ")", ended);
                if (ended) check("azteca only ends on the last card of the last round", y.lastRound && y.lastCard);
            }
        }

        // Version.newer
        check("1.10.0 is newer than 1.9.2", Version.newer("1.10.0", "1.9.2"));
        check("1.9.2 is not newer than 1.10.0", !Version.newer("1.9.2", "1.10.0"));
        check("1.1.4 is not newer than itself", !Version.newer("1.1.4", "1.1.4"));
        check("1.2 equals 1.2.0", !Version.newer("1.2", "1.2.0") && !Version.newer("1.2.0", "1.2"));
        check("2.0.0 is newer than 1.9.9", Version.newer("2.0.0", "1.9.9"));
        check("1.1.5 is newer than 1.1.4", Version.newer("1.1.5", "1.1.4"));
        check("1.2.0-beta counts as 1.2.0", !Version.newer("1.2.0-beta", "1.2.0"));
        check("rubbish is not newer", !Version.newer("abc", "1.0.0"));

        // Wmo
        check("code 0 is Clear", Wmo.describe(0).equals("Clear"));
        check("code 3 is Cloudy", Wmo.describe(3).equals("Cloudy"));
        check("code 63 is Rain", Wmo.describe(63).equals("Rain"));
        check("code 73 is Snow", Wmo.describe(73).equals("Snow"));
        check("code 81 is Showers", Wmo.describe(81).equals("Showers"));
        check("code 95 is Thunderstorm", Wmo.describe(95).equals("Thunderstorm"));
        check("unknown code is empty", Wmo.describe(-1).isEmpty() && Wmo.describe(1234).isEmpty());
        check("0 C is 32 F", Wmo.toFahrenheit(0) == 32);
        check("100 C is 212 F", Wmo.toFahrenheit(100) == 212);

        // Every weather name the app can show has a German text.
        for (int code = 0; code < 100; code++) {
            String name = Wmo.describe(code);
            check("German text for " + name, name.isEmpty() || L.DE.containsKey(name));
        }

        // L.t
        L.lang = "en";
        check("English stays English", L.t("Apps").equals("Apps") && L.t("Settings").equals("Settings"));
        L.lang = "de";
        check("German settings", L.t("Settings").equals("Einstellungen"));
        check("Unknown text stays as it is", L.t("No such text").equals("No such text"));
        check("Format strings keep %s", String.format(L.t("Weather: %s"), "Berlin").equals("Wetter: Berlin"));

        // Crash guard (CrashMath.tooMany): 3 crashes within 5 minutes switches safe mode on
        long min = 60 * 1000, now = 100 * min;
        check("3 crashes in 1 minute is too many", CrashMath.tooMany(new long[] {now - 50_000, now - 30_000, now - 10_000}, now));
        check("2 crashes is not too many", !CrashMath.tooMany(new long[] {now - 30_000, now - 10_000}, now));
        check("3 crashes spread over 10 minutes is not too many",
                !CrashMath.tooMany(new long[] {now - 9 * min, now - 4 * min, now}, now));
        check("crashes older than 5 minutes are ignored",
                !CrashMath.tooMany(new long[] {now - 20 * min, now - 10 * min, now - 6 * min, now - 1 * min}, now));
        check("no crashes is not too many", !CrashMath.tooMany(new long[0], now));

        // Pictures of the day
        check("1920x1080 is a wallpaper", Pictures.suitable(1920, 1080));
        check("a small logo is not", !Pictures.suitable(400, 400));
        check("a portrait picture is not", !Pictures.suitable(1500, 2000));
        check("a thumbnail is not", !Pictures.suitable(640, 360));
        check("widen swaps the width in a thumbnail address",
                Pictures.widen("https://upload.wikimedia.org/x/thumb/a/b/Name.jpg/640px-Name.jpg", 1920)
                        .equals("https://upload.wikimedia.org/x/thumb/a/b/Name.jpg/1920px-Name.jpg"));

        // DealersLogic (Fuck the DealerS)
        {
            DealersLogic a = new DealersLogic(5, new java.util.Random(1));
            check("dealers: a game starts with the guesser studying the table", a.phase == DealersLogic.STUDY && a.cardsLeft() == 52);
            check("dealers: every card has a possible type of hint", java.util.stream.IntStream.rangeClosed(1, 13).allMatch(v ->
                DealersLogic.valid(DealersLogic.GREATER, v) || DealersLogic.valid(DealersLogic.LOWER, v) || DealersLogic.valid(DealersLogic.BETWEEN, v))
                && !DealersLogic.valid(DealersLogic.GREATER, 1) && !DealersLogic.valid(DealersLogic.LOWER, 13));
            a.begin(); check("dealers: the guesser turns round", a.phase == DealersLogic.TURN);
            a.deck[0] = 6;                                     // a 7
            a.deal();
            check("dealers: the card is dealt with a hint type that fits it", a.phase == DealersLogic.GUESS1 && a.actual() == 7 && DealersLogic.valid(a.hintType, 7));
            int g0 = a.guesser;
            a.lock(7);
            check("dealers: right first time, every dealer drinks 2 and the guesser nothing", a.firstTry && a.eachSips == 2
                && a.sips[g0] == 0 && a.sips[(g0 + 1) % 5] == 2 && a.sips[(g0 + 4) % 5] == 2 && a.phase == DealersLogic.REVEAL);
            a.next();
            check("dealers: the next player steps up", a.guesser == (g0 + 1) % 5 && a.phase == DealersLogic.STUDY && a.mult == 1 && a.guess1 == 0);
            // a bet of x3 and a second chance
            DealersLogic b = new DealersLogic(4, new java.util.Random(2));
            b.begin(); b.deck[0] = 10; b.deal();               // a jack, 11
            b.setMult(5);
            check("dealers: the bet stops at x3", b.mult == 3);
            b.setMult(0);
            check("dealers: the bet starts at x1", b.mult == 1);
            b.setMult(3);
            int bg = b.guesser;
            b.lock(4);
            check("dealers: a miss switches to higher or lower, and it is the truth", b.phase == DealersLogic.GUESS2 && b.higher && b.sips[(bg + 1) % 4] == 0);
            b.setMult(1);
            check("dealers: the bet cannot change after the first guess", b.mult == 3);
            b.lock(11);
            check("dealers: right second time, every dealer drinks 1 times the bet", b.secondTry && b.eachSips == 3 && b.sips[(bg + 2) % 4] == 3 && b.sips[bg] == 0);
            // miss both, the gap times the bet
            DealersLogic c = new DealersLogic(4, new java.util.Random(3));
            c.begin(); c.deck[0] = 12; c.deal();               // a king, 13
            int cg = c.guesser;
            c.setMult(2); c.lock(1);
            c.lock(3);
            check("dealers: miss both, the guesser drinks the gap times the bet", c.miss && c.guesserSips == 20 && c.sips[cg] == 20 && c.sips[(cg + 1) % 4] == 0);
            check("dealers: the card is laid out by value", c.shown[12] == 1 && c.column[12][0] == 12 && c.lastCard == 12 && c.cardsLeft() == 51);
            // lower guess gives the truth lower
            DealersLogic d = new DealersLogic(3, new java.util.Random(4));
            d.begin(); d.deck[0] = 1; d.deal();                // a 2
            d.lock(9);
            check("dealers: lower is the truth when the card is lower", !d.higher);
            // the dumbass rule
            DealersLogic e = new DealersLogic(3, new java.util.Random(5));
            e.shown[4] = 4;                                    // all four fives are out
            e.begin(); e.deck[0] = 11; e.deal();               // a queen
            int eg = e.guesser;
            e.lock(5);
            check("dealers: guessing a value with all four out costs 5", e.bonusSips == 5 && e.sips[eg] == 5 && e.phase == DealersLogic.GUESS2);
            // whole games: 52 rounds, the stand up rotates, every card laid out once, drinks add up
            for (int seed = 0; seed < 60; seed++) {
                java.util.Random rr = new java.util.Random(seed);
                int n = 2 + seed % 11;
                DealersLogic r = new DealersLogic(n, rr);
                boolean ok = true; int rounds = 0, expectSips = 0;
                while (r.phase != DealersLogic.END && rounds < 300) {
                    if (r.phase == DealersLogic.STUDY) { int before = r.guesser; r.begin(); if (r.guesser != before) ok = false; }
                    else if (r.phase == DealersLogic.TURN) { r.deal(); if (!DealersLogic.valid(r.hintType, r.actual())) ok = false; }
                    else if (r.phase == DealersLogic.GUESS1 || r.phase == DealersLogic.GUESS2) {
                        if (r.phase == DealersLogic.GUESS1) r.setMult(1 + rr.nextInt(3));
                        r.lock(1 + rr.nextInt(13));
                    } else {
                        expectSips += r.eachSips * r.dealers() + r.guesserSips + r.bonusSips;
                        int who = r.guesser;
                        r.next(); rounds++;
                        if (r.phase == DealersLogic.STUDY && r.guesser != (who + 1) % n) ok = false;
                    }
                }
                int total = 0, shownTotal = 0;
                for (int p : r.sips) total += p;
                for (int v = 0; v < 13; v++) { shownTotal += r.shown[v]; if (r.shown[v] > 4) ok = false; }
                check("dealers: a whole game follows the rules (seed " + seed + ")", ok && rounds == 52 && shownTotal == 52 && total == expectSips && r.phase == DealersLogic.END);
            }
        }

        // CsvList (the hidden apps)
        check("a listed item is in the list", CsvList.has("a,b,c", "b"));
        check("part of an item is not in the list", !CsvList.has("a,b,c", "ab") && !CsvList.has("a,b,c", "a,b"));
        check("nothing is in the empty list", !CsvList.has("", "a") && !CsvList.has("a", ""));
        check("add to the empty list", CsvList.add("", "a").equals("a"));
        check("add to the end", CsvList.add("a,b", "c").equals("a,b,c"));
        check("add twice is once", CsvList.add("a,b", "a").equals("a,b"));
        check("add nothing changes nothing", CsvList.add("a", "").equals("a"));
        check("remove from the middle", CsvList.remove("a,b,c", "b").equals("a,c"));
        check("remove the only item", CsvList.remove("a", "a").isEmpty());
        check("remove what isn't there", CsvList.remove("a,b", "z").equals("a,b"));
        check("remove from the empty list", CsvList.remove("", "a").isEmpty());
        check("remove drops empty items", CsvList.remove("a,,b", "a").equals("b"));
        check("add then remove is empty", CsvList.remove(CsvList.add("", "x"), "x").isEmpty());

        // NightMath (the night schedule)
        check("23:00 is night from 22 to 6", NightMath.inWindow(23, 22, 6));
        check("0:00 and 3:00 are night from 22 to 6", NightMath.inWindow(0, 22, 6) && NightMath.inWindow(3, 22, 6));
        check("22:00 is the first night hour", NightMath.inWindow(22, 22, 6));
        check("6:00 is already day", !NightMath.inWindow(6, 22, 6));
        check("noon and 21:00 are day", !NightMath.inWindow(12, 22, 6) && !NightMath.inWindow(21, 22, 6));
        check("the other choices: 20 to 8", NightMath.inWindow(20, 20, 8) && NightMath.inWindow(7, 20, 8) && !NightMath.inWindow(8, 20, 8) && !NightMath.inWindow(19, 20, 8));
        check("a window inside one day", NightMath.inWindow(13, 12, 14) && !NightMath.inWindow(14, 12, 14) && !NightMath.inWindow(11, 12, 14));
        check("every hour is day or night, never both ends open",
                java.util.stream.IntStream.range(0, 24).filter(h -> NightMath.inWindow(h, 22, 6)).count() == 8);

        // MovieMath (the movie screens)
        check("eta in minutes", MovieMath.eta("00:12:34").equals("12 MIN LEFT"));
        check("eta in hours", MovieMath.eta("01:05:00").equals("1H 05M LEFT"));
        check("eta with days", MovieMath.eta("1.02:00:00").equals("26H 00M LEFT"));
        check("eta in seconds", MovieMath.eta("00:00:30").equals("30 SEC LEFT") && MovieMath.eta("00:00:02").equals("ALMOST DONE"));
        check("eta of nothing", MovieMath.eta(null).isEmpty() && MovieMath.eta("soon").isEmpty());
        check("sizes", MovieMath.gb(6442450944L).equals("6.0 GB") && MovieMath.gb(524288000L).equals("500 MB") && MovieMath.gb(0).equals("0 GB"));
        check("runtime", MovieMath.runtime(155).equals("2H 35M") && MovieMath.runtime(120).equals("2H 00M") && MovieMath.runtime(45).equals("45M") && MovieMath.runtime(0).isEmpty());
        check("percent clamps", MovieMath.percent(.426f) == 43 && MovieMath.percent(-1) == 0 && MovieMath.percent(7) == 100);
        check("base url", MovieMath.baseUrl("tv.example.com/").equals("https://tv.example.com") && MovieMath.baseUrl(" http://a.b ").equals("http://a.b") && MovieMath.baseUrl("").isEmpty());
        check("eyebrow", MovieMath.eyebrow("downloading", "Bluray-1080p", true).equals("DOWNLOADING   1080P   ES+EN") && MovieMath.eyebrow("searching", "", false).equals("LOOKING FOR A GOOD COPY") && MovieMath.eyebrow("done", "", false).equals("READY TO WATCH"));

        // Banks (the spicy questions)
        String[][] all = {BankNever.RAW, BankLikely.RAW, BankRather.RAW, BankTruth.TRUTH, BankTruth.DARE, BankWords.CATEGORIES, BankWords.CHARADES, BankConfess.RAW};
        boolean tagsOk = true, noDash = true, noDupes = true, rather2 = true;
        java.util.HashSet<String> seen = new java.util.HashSet<>();
        for (String[] bank : all) {
            for (String e : bank) {
                int bar = e.indexOf('|');
                if (bar < 1 || bar > 2 || "MSU".indexOf(e.charAt(0)) < 0 || (bar == 2 && e.charAt(1) != 'R')) tagsOk = false;
                if (e.indexOf('\u2014') >= 0 || e.indexOf('\u2013') >= 0 || e.contains(" - ") || e.contains("--")) noDash = false;
                if (!seen.add(e.toLowerCase())) { noDupes = false; System.out.println("duplicate: " + e); }
            }
        }
        for (String e : BankRather.RAW) if (Banks.text(e).split("\\|").length != 2) { rather2 = false; System.out.println("rather needs two options: " + e); }
        check("every bank entry has a valid tag", tagsOk);
        check("no dashes in the banks", noDash);
        check("no duplicate cards in the banks", noDupes);
        check("every would you rather has exactly two options", rather2);
        check("tag levels parse", Banks.lvl("M|x") == 0 && Banks.lvl("S|x") == 1 && Banks.lvl("U|x") == 2 && Banks.lvl("UR|x") == 2);
        check("the room tag parses", Banks.room("SR|x") && !Banks.room("S|x") && Banks.text("SR|hello").equals("hello"));
        for (int lv = 0; lv < 3; lv++) {
            int ok = 0;
            for (String[] bank : all) for (String e : Banks.pick(bank, lv)) if (Banks.lvl(e) <= lv) ok++;
            int want = 0;
            for (String[] bank : all) for (String e : bank) if (Banks.lvl(e) <= lv) want++;
            check("level " + lv + " keeps only its own cards", ok == want);
        }
        Banks.level = 0;
        check("mild keeps the old cards and some new ones", Banks.never().length > Prompts.NEVER.length && Banks.never().length < Banks.pick(Banks.join(Banks.mild(Prompts.NEVER), BankNever.RAW), 2).length);
        Banks.level = 2;
        check("unhinged has plenty to play", Banks.never().length >= 200 && Banks.likely().length >= 180 && Banks.rather().length >= 120 && Banks.confess().length >= 100);
        Banks.level = 0;
        check("confess or chug has a mild level too", Banks.confess().length >= 5);

        if (failed > 0) { System.out.println(failed + " failed"); System.exit(1); }
        System.out.println("All checks passed");
    }
}
