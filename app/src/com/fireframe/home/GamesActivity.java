package com.fireframe.home;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.*;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import java.util.Random;

// Drinking games for the TV. Opens from the app list as "Game Night".
// Every game has a short visual tutorial. It opens by itself the first time a game is started
// and again with the MENU key, from the list or in the middle of a game.
public class GamesActivity extends Activity {
    private GamesView view;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        view = new GamesView(this);
        setContentView(view);
        view.requestFocus();
        // adb shell am start -n com.fireframe.home/.GamesActivity --ei game 14 [--ez tut true]
        int g = getIntent().getIntExtra("game", -1);
        if (g >= 0 && g < Games.NAMES.length) view.open(g, getIntent().getBooleanExtra("tut", false));
    }

    @Override public void onBackPressed() {
        if (!view.back()) super.onBackPressed();
    }

    static final class GamesView extends View {
        private static final int ROWS = 7;
        private final Ui ui;
        private final Random rng = new Random();
        private final SharedPreferences prefs;
        // The list order: Calendario Azteca first, then the rest as they were. `sel` is a game number, `top` and the
        // arrows work on places in this order.
        private static final int[] ORDER = order();
        private static int[] order() {
            int n = Games.NAMES.length, k = 0;
            int[] o = new int[n];
            o[k++] = Games.AZTEC;
            for (int g = 0; g < n; g++) if (g != Games.AZTEC) o[k++] = g;
            return o;
        }
        private static int place(int g) {
            for (int i = 0; i < ORDER.length; i++) if (ORDER[i] == g) return i;
            return 0;
        }
        private int sel = Games.AZTEC, top, players = 6;
        private final float[] glow = new float[Games.NAMES.length];   // how selected each row looks, 0 to 1, eased every frame
        private float scroll;                                           // the list position, chasing `top`
        private long lastMenu;
        private boolean menuMoving;
        private Games.Game game;
        private int gameIndex;
        // tutorial
        private Tutorials.Slide[] tut;
        private int tutPage, tutGame;
        private boolean tutStarts;

        GamesView(Context c) {
            super(c);
            ui = new Ui(c);
            prefs = c.getSharedPreferences("games", Context.MODE_PRIVATE);
            setFocusable(true);
            setFocusableInTouchMode(true);
        }

        void open(int i, boolean tutorial) {
            sel = i; top = Math.max(0, place(i) - ROWS + 1);
            if (tutorial) openTutorial(i, false);
            else begin(i);
        }

        // Make the game. The spicy ones play every card, mild to unhinged, shuffled together.
        private void begin(int i) {
            game = Games.create(i, players, rng);
            gameIndex = i;
        }

        private void start(int i) { begin(i); }

        boolean back() {
            if (tut != null) { closeTutorial(); invalidate(); return true; }
            if (game == null) return false;
            game = null;
            invalidate();
            return true;
        }

        private boolean seen(int i) { return prefs.getBoolean("howto2_" + i, false); }

        private void openTutorial(int i, boolean thenStart) {
            tut = Tutorials.slides(i);
            tutGame = i; tutPage = 0; tutStarts = thenStart;
        }

        private void closeTutorial() {
            prefs.edit().putBoolean("howto2_" + tutGame, true).apply();
            tut = null;
            boolean go = tutStarts;
            tutStarts = false;
            if (go) start(tutGame);
        }

        @Override public boolean onKeyDown(int k, KeyEvent e) {
            long now = SystemClock.uptimeMillis();
            if (tut != null) {
                if (k == KeyEvent.KEYCODE_DPAD_LEFT) tutPage = Math.max(0, tutPage - 1);
                else if (Tutorials.next(k)) {
                    if (tutPage >= tut.length - 1) closeTutorial(); else tutPage++;
                } else return super.onKeyDown(k, e);
                invalidate();
                return true;
            }
            if (k == KeyEvent.KEYCODE_MENU) {
                openTutorial(game != null ? gameIndex : sel, false);
                invalidate();
                return true;
            }
            if (game != null) {
                if (game.key(k, now)) { invalidate(); return true; }
                return super.onKeyDown(k, e);
            }
            switch (k) {
                case KeyEvent.KEYCODE_DPAD_UP: sel = ORDER[(place(sel) + ORDER.length - 1) % ORDER.length]; break;
                case KeyEvent.KEYCODE_DPAD_DOWN: sel = ORDER[(place(sel) + 1) % ORDER.length]; break;
                case KeyEvent.KEYCODE_DPAD_LEFT: players = Math.max(2, players - 1); break;
                case KeyEvent.KEYCODE_DPAD_RIGHT: players = Math.min(12, players + 1); break;
                default:
                    if (Games.ok(k)) {
                        if (!seen(sel)) openTutorial(sel, true);
                        else start(sel);
                        break;
                    }
                    return super.onKeyDown(k, e);
            }
            int at = place(sel);
            if (at < top) top = at;
            if (at >= top + ROWS) top = at - ROWS + 1;
            invalidate();
            return true;
        }

        @Override protected void onDraw(Canvas c) {
            long now = SystemClock.uptimeMillis();
            c.save();
            Ui.fit(c, getWidth(), getHeight());
            if (tut != null) {
                Tutorials.draw(c, ui, Games.NAMES[tutGame], tut, tutPage, now);
                postInvalidateOnAnimation();
            } else if (game != null) {
                game.draw(c, ui, now);
                hint(c, game.hint());
                if (game.animating(now)) postInvalidateOnAnimation();
            } else {
                menu(c);
                if (top == 0 || menuMoving) postInvalidateOnAnimation(); // the flag waves, and the rows glide
            }
            c.restore();
        }

        private void hint(Canvas c, String s) {
            if (s != null && s.length() > 0)
                Chrome.hints(c, ui, s + "      MENU  HOW TO PLAY", Ui.H - Ui.SAFE_Y - 26);
        }

        private void menu(Canvas c) {
            Games.stage(c, ui, "GAME NIGHT", Games.NAMES.length + " GAMES");
            float lx = Ui.SAFE_X + 24, lw = 860;
            // time based easing: each frame closes a fraction of the gap, so it glides at any frame rate
            long tNow = SystemClock.uptimeMillis();
            float dt = lastMenu == 0 ? 16 : Math.min(60, tNow - lastMenu);
            lastMenu = tNow;
            float kg = 1 - (float) Math.exp(-dt / 55f), ks = 1 - (float) Math.exp(-dt / 80f);
            boolean moving = false;
            for (int g = 0; g < glow.length; g++) {
                float d = (g == sel ? 1f : 0f) - glow[g];
                if (Math.abs(d) > .004f) { glow[g] += d * kg; moving = true; } else glow[g] = g == sel ? 1f : 0f;
            }
            float sd = top - scroll;
            if (Math.abs(sd) > .004f) { scroll += sd * ks; moving = true; } else scroll = top;
            menuMoving = moving;
            c.save();
            c.clipRect(0, 232, Ui.W, 948);
            int a0 = Math.max(0, (int) Math.floor(scroll)), a1 = Math.min(ORDER.length - 1, a0 + ROWS);
            for (int at = a0; at <= a1; at++) {
                int i = ORDER[at];
                float y = 296 + (at - scroll) * 98;
                float f = glow[i];
                if (i == Games.AZTEC) Mexico.row(c, ui, Games.NAMES[i], lx + lw / 2, y, lw, 84, f);
                else if (i == Games.DEALERS) Felt.row(c, ui, Games.NAMES[i], lx + lw / 2, y, lw, 84, f);
                else Chrome.ticket(c, ui, Games.NAMES[i], lx + lw / 2, y, lw, 84, f);
                if (!seen(i)) {
                    float lift = -6 * f;
                    ui.rect(c, lx + lw - 96, y - 36 + lift, lx + lw - 20, y - 12 + lift, Ui.mix(Chrome.GOLD, Chrome.INK, f));
                    ui.caps(c, "NEW", lx + lw - 58, y - 18 + lift, 13, Ui.mix(Chrome.PURPLE2, Chrome.GOLD2, f), 3, Paint.Align.CENTER);
                }
            }
            c.restore();
            ui.p.setStyle(Paint.Style.FILL);
            ui.p.setColor(Chrome.GOLD2);
            if (top > 0) { Path p = new Path(); p.moveTo(lx + lw / 2, 206); p.lineTo(lx + lw / 2 + 24, 236); p.lineTo(lx + lw / 2 - 24, 236); p.close(); c.drawPath(p, ui.p); }
            if (top + ROWS < Games.NAMES.length) { Path p = new Path(); p.moveTo(lx + lw / 2, 980); p.lineTo(lx + lw / 2 + 24, 950); p.lineTo(lx + lw / 2 - 24, 950); p.close(); c.drawPath(p, ui.p); }
            // the selected game on a paper card
            float rx = 1050, rr = Ui.W - Ui.SAFE_X - 24;
            boolean felt = sel == Games.DEALERS;
            int muted = felt ? Chrome.GOLD2 : Chrome.MUTED;
            if (felt) {
                Felt.card(c, ui, rx, 250, rr, 900);
                Chrome.image(c, "title/dealers.png", rx + 70, 290, rr - 70, 536, 255);
                ui.caps(c, (place(sel) + 1) + " OF " + Games.NAMES.length, rx + 56, 306, 20, muted, 5, Paint.Align.LEFT);
                ui.wrap(c, Games.BLURBS[sel], rx + 56, 572, rr - rx - 150, 30, 40, Chrome.CREAM, ui.body, Paint.Align.LEFT);
            } else {
                Chrome.card(c, ui, rx, 250, rr, 900);
                Chrome.image(c, "brand/site/crest.png", rr - 250, 280, rr - 40, 620, 255);
                ui.caps(c, (place(sel) + 1) + " OF " + Games.NAMES.length, rx + 46, 316, 20, muted, 5, Paint.Align.LEFT);
                ui.wrap(c, Games.NAMES[sel].toUpperCase(), rx + 46, 392, rr - rx - 330, 52, 62, Chrome.PURPLE, Chrome.SLAB, Paint.Align.LEFT);
                ui.wrap(c, Games.BLURBS[sel], rx + 46, 500, rr - rx - 330, 34, 48, Chrome.INK, ui.body, Paint.Align.LEFT);
            }
            Chrome.rule(c, ui, rx + 46, rr - 46, 700, Chrome.GOLD);
            ui.caps(c, "PLAYERS", rx + 46, 770, 22, muted, 5, Paint.Align.LEFT);
            Chrome.keycap(c, ui, "LEFT", rx + 46, 836, true);
            ui.text(c, String.valueOf(players), rx + 196, 858, 82, felt ? Chrome.CREAM : Chrome.PURPLE, Chrome.SLAB, Paint.Align.CENTER);
            float step = Math.min(84f, (rr - rx - 92f) / players);                       // the pieces that will play
            for (int i = 0; i < players; i++) Tokens.draw(c, i, rx + 46 + step / 2 + i * step, 666, step - 8);
            Chrome.keycap(c, ui, "RIGHT", rx + 306, 836, true);
            ui.caps(c, "HOW TO PLAY", rr - 230, 800, 18, muted, 4, Paint.Align.LEFT);
            Chrome.keycap(c, ui, "MENU", rr - 230, 836, true);
            Chrome.hints(c, ui, "UP DOWN  GAME      LEFT RIGHT  PLAYERS      OK  START", Ui.H - Ui.SAFE_Y - 50);
            ui.caps(c, "21 AND OVER. DRINK RESPONSIBLY AND NEVER DRIVE.", Ui.W / 2f, Ui.H - Ui.SAFE_Y - 6, 14, Chrome.GOLD, 4, Paint.Align.CENTER);
        }
    }
}
