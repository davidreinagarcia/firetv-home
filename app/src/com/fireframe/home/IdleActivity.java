package com.fireframe.home;

import android.app.Activity;
import android.graphics.*;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;

// The idle screen: twenty minutes of Lambda Chi Alpha and Georgia Tech pageantry that wraps round into
// itself without a seam. Ten scenes of two minutes each, every one a pure function of the time, so the
// show is the same wherever it is entered. A wipe in the chapter's colors covers each change of scene,
// including the one from the last scene back to the first. Any key ends it.
public class IdleActivity extends Activity {
    static final int W = 1920, H = 1080, SCENES = 10;
    static final float SCENE = 120f, WIPE = 1.4f, LOOP = SCENE * SCENES;
    static final String LXA = "ΛΧΑ";
    static final int VIOLET = 0xffa56bd6, MINT = 0xff35d69a, DEEP = 0xff2a1236;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        // offset: start this many seconds into the show (for checking scenes), scene: start at that scene
        float off = getIntent().getFloatExtra("offset", 0f) + getIntent().getIntExtra("scene", 0) * SCENE;
        Show v = new Show(this, off);
        v.setSystemUiVisibility(View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_FULLSCREEN
            | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
        setContentView(v);
    }

    @Override public boolean dispatchKeyEvent(KeyEvent e) {
        if (e.getAction() == KeyEvent.ACTION_UP) finish();
        return true;
    }

    static final class Show extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path(), clip = new Path();
        private final Typeface block, serif = Typeface.create("serif", Typeface.BOLD);
        private final long t0 = SystemClock.uptimeMillis();
        private final float offset;
        private final int[] order = new int[14];
        private final Paint dotGrid = new Paint();
        private final float[][] pts = new float[4][2 * 9000];
        private final int[] ptn = new int[4];

        Show(android.content.Context a, float offset) {
            super(a);
            Chrome.init(a); // fonts and pictures; the screensaver can start before any other screen has
            block = Brand.BLOCK;
            this.offset = offset;
            for (int i = 0; i < order.length; i++) order[i] = i;
            for (int i = 0; i < order.length; i++)
                for (int j = i + 1; j < order.length; j++)
                    if (hash(order[j], 1) < hash(order[i], 1)) { int x = order[i]; order[i] = order[j]; order[j] = x; }
            Bitmap tile = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888);
            Canvas tc = new Canvas(tile);
            Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
            tp.setColor(Brand.PANEL);
            tc.drawCircle(8, 8, 2.4f, tp);
            dotGrid.setShader(new BitmapShader(tile, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT));
        }

        // ---- small helpers ----

        static float frac(float x) { return x - (float) Math.floor(x); }
        static float mod(float x, float m) { return x - m * (float) Math.floor(x / m); }
        static float clamp(float x, float a, float b) { return x < a ? a : x > b ? b : x; }
        static float ease(float x) { x = clamp(x, 0, 1); return x * x * (3 - 2 * x); }
        static float sin(double a) { return (float) Math.sin(a); }
        static float cos(double a) { return (float) Math.cos(a); }
        static int alpha(int c, float a) { return (c & 0xffffff) | ((int) (clamp(a, 0, 1) * 255) << 24); }

        static float hash(int n, int salt) {
            int h = n * 374761393 + salt * 668265263;
            h = (h ^ (h >>> 13)) * 1274126177;
            h ^= h >>> 16;
            return (h & 0xffff) / 65535f;
        }

        private void box(Canvas c, int col, float l, float t, float r, float b) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(col);
            c.drawRect(l, t, r, b, p);
        }

        private void txt(Canvas c, String s, float x, float y, float size, Typeface tf, int fill, int stroke, float sw,
                         Paint.Align al, float spacing) {
            p.setTypeface(tf);
            p.setTextSize(size);
            p.setTextAlign(al);
            p.setLetterSpacing(spacing);
            if (stroke != 0 && sw > 0) {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(sw);
                p.setStrokeJoin(Paint.Join.ROUND);
                p.setColor(stroke);
                c.drawText(s, x, y, p);
            }
            p.setStyle(Paint.Style.FILL);
            p.setColor(fill);
            c.drawText(s, x, y, p);
            p.setLetterSpacing(0);
            p.setTextAlign(Paint.Align.LEFT);
        }

        private void ring(Canvas c, float x, float y, float r, float w, int col) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(w);
            p.setColor(col);
            c.drawCircle(x, y, r, p);
            p.setStyle(Paint.Style.FILL);
        }

        private void disc(Canvas c, float x, float y, float r, int col) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(col);
            c.drawCircle(x, y, r, p);
        }

        // ---- the show ----

        @Override protected void onDraw(Canvas c) {
            float g = mod((SystemClock.uptimeMillis() - t0) / 1000f + offset, LOOP);
            int i = (int) (g / SCENE);
            float t = g - i * SCENE;
            c.save();
            c.scale(getWidth() / (float) W, getHeight() / (float) H);
            if (t < WIPE) {
                // The old scene is still on the right of a slanted edge that sweeps across, the new one on the left.
                float u = t / WIPE;
                float e = -500 + u * (W + 1000);
                clip.reset();
                clip.moveTo(-1500, 0); clip.lineTo(e + 260, 0); clip.lineTo(e - 260, H); clip.lineTo(-1500, H); clip.close();
                c.save();
                c.clipPath(clip);
                scene(c, i, t);
                c.restore();
                clip.reset();
                clip.moveTo(e + 260, 0); clip.lineTo(W + 1500, 0); clip.lineTo(W + 1500, H); clip.lineTo(e - 260, H); clip.close();
                c.save();
                c.clipPath(clip);
                scene(c, (i + SCENES - 1) % SCENES, SCENE + t);
                c.restore();
                int[] cols = {Brand.GOLD, Brand.PAPER, Brand.PURPLE, Brand.GREEN};
                float[] ws = {44, 8, 84, 40};
                float at = e;
                for (int k = 0; k < cols.length; k++) {
                    p.setStyle(Paint.Style.FILL);
                    p.setColor(cols[k]);
                    path.reset();
                    path.moveTo(at + 260 - ws[k], 0); path.lineTo(at + 260, 0); path.lineTo(at - 260, H); path.lineTo(at - 260 - ws[k], H); path.close();
                    c.drawPath(path, p);
                    at -= ws[k];
                }
            } else scene(c, i, t);
            c.restore();
            postInvalidateOnAnimation();
        }

        private void scene(Canvas c, int i, float t) {
            switch (i) {
                case 0: marquee(c, t); break;
                case 1: title(c, t); break;
                case 2: sunburst(c, t); break;
                case 3: crest(c, t); break;
                case 4: fireworks(c, t); break;
                case 5: gtLogo(c, t); break;
                case 6: tunnel(c, t); break;
                case 7: buzz(c, t); break;
                case 8: lockup(c, t); break;
                default: pennants(c, t); break;
            }
        }

        // ---- 0: tilted rows of lettering sliding past each other ----

        private void marquee(Canvas c, float t) {
            box(c, Brand.INK, 0, 0, W, H);
            c.save();
            c.rotate(-8, 960, 540);
            c.scale(1.35f, 1.35f, 960, 540);
            for (int i = 0; i < 9; i++) {
                float y = -150 + i * 150;
                boolean tech = i % 2 == 0;
                int band = tech ? (i % 4 == 0 ? Brand.INK : Brand.NAVY) : (i % 4 == 1 ? Brand.PURPLE : Brand.GREEN);
                box(c, band, -500, y, 2500, y + 150);
                box(c, tech ? Brand.GOLD : Brand.YELLOW, -500, y, 2500, y + 5);
                String word = tech ? (i % 4 == 0 ? "GEORGIA TECH" : "RAMBLIN' WRECK") : (i % 4 == 1 ? LXA : "LAMBDA CHI ALPHA");
                boolean greek = word.equals(LXA);
                Typeface tf = greek ? serif : block;
                float size = greek ? 128 : 118;
                String unit = word + "   •   ";
                p.setTypeface(tf);
                p.setTextSize(size);
                p.setLetterSpacing(.02f);
                float uw = p.measureText(unit);
                p.setLetterSpacing(0);
                float off = mod(t * (60 + 22 * i) * (tech ? 1 : -1), uw);
                for (float x = -400 + off - uw; x < 2500; x += uw)
                    txt(c, unit, x, y + 112, size, tf, tech ? Brand.PAPER : Brand.YELLOW, tech ? Brand.GOLD : Brand.INK, 7, Paint.Align.LEFT, .02f);
            }
            c.restore();
        }

        // ---- 1: pennants streaming across at three depths ----

        private void tri(Canvas c, float len, int col, float k) {
            c.save();
            c.scale(k, k, len * .3f, 0);
            path.reset();
            path.moveTo(0, -len * .27f); path.lineTo(len, 0); path.lineTo(0, len * .27f); path.close();
            p.setStyle(Paint.Style.FILL);
            p.setColor(col);
            c.drawPath(path, p);
            c.restore();
        }

        private void pennant(Canvas c, float len, boolean lxa) {
            if (lxa) {
                tri(c, len, Brand.YELLOW, 1); tri(c, len, Brand.GREEN, .93f); tri(c, len, Brand.YELLOW, .8f); tri(c, len, Brand.PURPLE, .75f);
                txt(c, LXA, len * .1f, len * .06f, len * .15f, serif, Brand.PAPER, 0, 0, Paint.Align.LEFT, 0);
            } else {
                tri(c, len, Brand.GOLD, 1); tri(c, len, Brand.INK, .92f); tri(c, len, Brand.NAVY, .85f);
                txt(c, "GT", len * .07f, len * .085f, len * .24f, block, Brand.PAPER, 0, 0, Paint.Align.LEFT, .02f);
            }
        }

        private void pennants(Canvas c, float t) {
            box(c, Brand.NAVY, 0, 0, W, H);
            c.save();
            c.rotate(-20, 960, 540);
            float so = mod(t * 50, 480);
            for (float x = -900 + so; x < 2800; x += 480) box(c, Brand.PANEL, x, -900, x + 150, 2000);
            c.restore();
            box(c, Brand.INK, 0, 900, W, H);
            box(c, Brand.GOLD, 0, 896, W, 906);
            for (int n = 0; n < order.length; n++) {
                int i = order[n];
                float d = hash(i, 1);
                float len = 200 + 560 * d, spd = 110 + 330 * d, span = W + 2 * len + 200;
                float x = -len - 100 + mod(t * spd + hash(i, 2) * span, span);
                float y = 120 + hash(i, 3) * 800 + 70 * sin(t * (.5 + d) + i * 1.7);
                c.save();
                c.translate(x, y);
                c.rotate(10 * sin(t * .8 + i));
                c.scale(1, 1 + .06f * sin(t * 5 + i));
                pennant(c, len, i % 2 == 0);
                c.restore();
            }
            int[] cc = {Brand.GOLD, Brand.PAPER, Brand.YELLOW, VIOLET, MINT};
            for (int i = 0; i < 40; i++) {
                float x = mod(hash(i, 5) * W + 40 * sin(t * .8 + i), W);
                float y = mod(hash(i, 6) * (H + 60) + t * (90 + hash(i, 7) * 160), H + 60) - 30;
                float s = 9 + 9 * hash(i, 8);
                box(c, cc[i % cc.length], x, y, x + s, y + s * (.5f + hash(i, 9)));
            }
        }

        // ---- 2: rotating rays, rings and the crest ----

        private void sunburst(Canvas c, float t) {
            box(c, Brand.INK, 0, 0, W, H);
            c.save();
            c.translate(960, 540);
            c.rotate(t * 6);
            p.setStyle(Paint.Style.FILL);
            for (int k = 0; k < 24; k += 2) {
                double a0 = Math.toRadians(k * 15), a1 = Math.toRadians(k * 15 + 15);
                path.reset();
                path.moveTo(0, 0); path.lineTo(cos(a0) * 1700, sin(a0) * 1700); path.lineTo(cos(a1) * 1700, sin(a1) * 1700); path.close();
                p.setColor(k % 4 == 0 ? Brand.NAVY : Brand.PANEL);
                c.drawPath(path, p);
            }
            c.restore();
            int[] rc = {Brand.GOLD, VIOLET, MINT, Brand.PAPER, Brand.YELLOW};
            for (int j = 0; j < 5; j++) {
                float u = frac(t * .45f + j / 5f);
                ring(c, 960, 540, 260 + u * 1250, 8 + u * 26, alpha(rc[j], 1 - u));
            }
            for (int j = 0; j < 12; j++) {
                float a = t * .5f + j * (float) Math.PI / 6;
                disc(c, 960 + cos(a) * 420, 540 + sin(a) * 300, 14, rc[j % 5]);
            }
            float pulse = (float) Math.exp(-7 * frac(t * 2));
            float r = 250 * (1 + .05f * pulse);
            disc(c, 960, 540, r, Brand.PURPLE);
            ring(c, 960, 540, r, 16, Brand.YELLOW);
            ring(c, 960, 540, r - 26, 10, Brand.GREEN);
            txt(c, LXA, 960, 540 + 70, 220 * (1 + .04f * pulse), serif, Brand.PAPER, 0, 0, Paint.Align.CENTER, 0);
            txt(c, "EST. 1909", 960, 540 + 150, 36, block, Brand.YELLOW, 0, 0, Paint.Align.CENTER, .3f);
            float bob = 6 * sin(t * 1.4);
            box(c, Brand.PURPLE, 0, 60 + bob, W, 190 + bob);
            box(c, Brand.YELLOW, 0, 60 + bob, W, 68 + bob);
            box(c, Brand.YELLOW, 0, 182 + bob, W, 190 + bob);
            txt(c, "LAMBDA CHI ALPHA", 960, 160 + bob, 110, block, Brand.YELLOW, Brand.INK, 6, Paint.Align.CENTER, .08f);
            box(c, Brand.NAVY, 0, 890 - bob, W, 1020 - bob);
            box(c, Brand.GOLD, 0, 890 - bob, W, 898 - bob);
            box(c, Brand.GOLD, 0, 1012 - bob, W, 1020 - bob);
            txt(c, "GEORGIA TECH", 960, 998 - bob, 112, block, Brand.PAPER, Brand.GOLD, 6, Paint.Align.CENTER, .08f);
        }

        // ---- 3: fireworks over a night skyline ----

        private void fireworks(Canvas c, float t) {
            box(c, Brand.INK, 0, 0, W, H);
            for (int i = 0; i < 80; i++) {
                float tw = .35f + .65f * (.5f + .5f * sin(t * (1 + hash(i, 3) * 2) + i));
                disc(c, hash(i, 1) * W, hash(i, 2) * 700, 1.5f + 2 * hash(i, 4), alpha(Brand.PAPER, tw));
            }
            float tt = t + 6;
            int last = (int) (tt / .85f);
            for (int n = Math.max(0, last - 4); n <= last; n++) burst(c, n, tt - n * .85f);
            // skyline, flat shapes with lit windows
            p.setStyle(Paint.Style.FILL);
            p.setColor(Brand.NAVY);
            for (int k = 0; k < 24; k++) {
                float x = k * 84, h = 120 + 260 * hash(k, 11);
                c.drawRect(x, H - h, x + 80, H, p);
                for (int w = 0; w < 12; w++)
                    if (hash(k * 20 + w, 12) > .45f && (hash(k * 20 + w, 13) + t * .05f) % 1f > .2f) {
                        p.setColor(Brand.GOLD);
                        c.drawRect(x + 10 + (w % 3) * 22, H - h + 18 + (w / 3) * 40, x + 22 + (w % 3) * 22, H - h + 34 + (w / 3) * 40, p);
                        p.setColor(Brand.NAVY);
                    }
            }
            box(c, Brand.PANEL, 1480, H - 560, 1580, H);
            path.reset();
            path.moveTo(1470, H - 560); path.lineTo(1530, H - 700); path.lineTo(1590, H - 560); path.close();
            p.setColor(Brand.PANEL);
            c.drawPath(path, p);
            box(c, Brand.GOLD, 1508, H - 520, 1552, H - 480);
            box(c, Brand.INK, 0, H - 40, W, H);
        }

        private void burst(Canvas c, int n, float tau) {
            final float rise = .95f, life = 2.6f;
            float ox = 260 + hash(n, 1) * 1400, ty = 190 + hash(n, 2) * 300;
            boolean word = n % 4 == 3;
            if (word) ox = clamp(ox, 560, 1360);
            int[][] sets = {{Brand.GOLD, Brand.PAPER}, {VIOLET, Brand.YELLOW}, {MINT, Brand.PAPER}};
            int[] cs = sets[n % 3];
            if (tau < rise) {
                float u = tau / rise, e = 1 - (1 - u) * (1 - u);
                float y = (H - 160) + (ty - (H - 160)) * e;
                for (int k = 0; k < 7; k++) {
                    float ue = 1 - (1 - Math.max(0, u - k * .012f)) * (1 - Math.max(0, u - k * .012f));
                    disc(c, ox + 6 * sin(k + tau * 20), (H - 160) + (ty - (H - 160)) * ue, 9 - k, alpha(Brand.GOLD, 1 - k / 8f));
                }
                return;
            }
            float te = tau - rise;
            if (te > life) return;
            if (word) {
                float a = te < .15f ? te / .15f : clamp(1 - (te - 1.2f) / 1.1f, 0, 1);
                boolean greek = n % 8 == 3;
                txt(c, greek ? LXA : "GEORGIA TECH", ox, ty + (greek ? 70 : 40), (greek ? 190 : 100) * (.92f + te * .05f), greek ? serif : block,
                    alpha(cs[0], a), alpha(Brand.INK, a), 8, Paint.Align.CENTER, greek ? 0 : .04f);
            }
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            for (int pass = 0; pass < 3; pass++) {
                float tp = te - pass * .07f;
                if (tp < 0) continue;
                for (int ci = 0; ci < 2; ci++) {
                    int m = 0;
                    for (int j = ci; j < 60; j += 2) {
                        float a = j * 6.2832f / 60 + hash(n, 40) * 6;
                        float v = (j % 4 < 2 ? 430 : 250) * (.85f + .3f * hash(n * 100 + j, 3));
                        float d = v * (1 - (float) Math.exp(-2.2 * tp)) / 2.2f;
                        pts[0][m++] = ox + cos(a) * d;
                        pts[0][m++] = ty + sin(a) * d + 190 * tp * tp;
                    }
                    p.setColor(alpha(cs[ci], (1 - te / life) * (1 - pass * .3f)));
                    p.setStrokeWidth(Math.max(2, (14 - 4 * pass) * (1 - te / life)));
                    c.drawPoints(pts[0], 0, m, p);
                }
            }
            p.setStrokeCap(Paint.Cap.BUTT);
            p.setStyle(Paint.Style.FILL);
        }


        // ---- 1, 3, 5, 7, 8: the real marks, shown big and slow ----

        private final RectF rf = new RectF();
        private final Paint bp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Paint patPaint = new Paint();

        // A picture of the given height centered on a point.
        private void pic(Canvas c, String asset, float cx, float cy, float h, float a) {
            Bitmap m = Chrome.bmp(asset);
            if (m == null) return;
            float w = h * m.getWidth() / m.getHeight();
            rf.set(cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2);
            bp.setAlpha((int) (clamp(a, 0, 1) * 255));
            c.drawBitmap(m, null, rf, bp);
            bp.setAlpha(255);
        }

        // Varsity lettering: an ink outline round the whole solid, a flat extrusion down and right, the face on top.
        // Each string is drawn once into a bitmap, because scaling live text of this size re-rasterizes it every frame.
        private final java.util.HashMap<String, Bitmap> lettering = new java.util.HashMap<>();
        private final java.util.HashMap<String, Float> letteringW = new java.util.HashMap<>();

        private void extrude(Canvas c, String s, float x, float base, float size, Typeface tf, int face, int side, Paint.Align al, float spacing) {
            extrude(c, s, x, base, size, tf, face, side, al, spacing, 1f);
        }

        private void extrude(Canvas c, String s, float x, float base, float size, Typeface tf, int face, int side, Paint.Align al, float spacing, float a) {
            if (a <= 0) return;
            String key = s + "|" + size + "|" + face + "|" + side + "|" + spacing;
            float depth = Math.max(3, size * .06f), line = Math.max(2f, size * .045f), pad = size * .12f;
            Bitmap b = lettering.get(key);
            if (b == null) {
                p.setTypeface(tf);
                p.setTextSize(size);
                p.setLetterSpacing(spacing);
                p.setTextAlign(Paint.Align.LEFT);
                float w = p.measureText(s);
                b = Bitmap.createBitmap((int) (w + 2 * pad + depth) + 2, (int) (size * 1.45f + depth) + 2, Bitmap.Config.ARGB_8888);
                Canvas bc = new Canvas(b);
                float bx = pad, by = size * 1.05f;
                p.setStrokeJoin(Paint.Join.ROUND);
                p.setStyle(Paint.Style.FILL_AND_STROKE);
                p.setStrokeWidth(line);
                p.setColor(Chrome.INK);
                for (float k = depth; k >= 0; k -= 1) bc.drawText(s, bx + k, by + k, p);
                p.setStyle(Paint.Style.FILL);
                p.setColor(side);
                for (float k = depth; k >= 1; k -= 1) bc.drawText(s, bx + k, by + k, p);
                p.setColor(face);
                bc.drawText(s, bx, by, p);
                p.setStrokeWidth(1);
                p.setLetterSpacing(0);
                lettering.put(key, b);
                letteringW.put(key, w);
            }
            float w = letteringW.get(key);
            float left = (al == Paint.Align.CENTER ? x - w / 2 : x) - pad, top = base - size * 1.05f;
            bp.setAlpha((int) (clamp(a, 0, 1) * 255));
            c.drawBitmap(b, left, top, bp);
            bp.setAlpha(255);
        }

        // Specks of gold drifting up through the scene.
        private void dust(Canvas c, float t, int n, int col) {
            for (int i = 0; i < n; i++) {
                float x = mod(hash(i, 21) * W + 30 * sin(t * .4 + i), W);
                float y = H + 20 - mod(t * (30 + hash(i, 22) * 70) + hash(i, 23) * (H + 40), H + 40);
                float tw = .5f + .5f * sin(t * 2 + i);
                disc(c, x, y, 2 + 3.5f * hash(i, 24), alpha(col, .12f + .5f * hash(i, 25) * tw));
            }
        }

        // A slanted band of light sweeping across now and then.
        private void glint(Canvas c, float t, float every, float dur, float strength) {
            float u = mod(t, every) / dur;
            if (u >= 1) return;
            float e = -400 + ease(u) * (W + 800);
            path.reset();
            path.moveTo(e + 120, 0); path.lineTo(e + 260, 0); path.lineTo(e + 20, H); path.lineTo(e - 120, H); path.close();
            p.setStyle(Paint.Style.FILL);
            p.setColor(alpha(Brand.PAPER, strength));
            c.drawPath(path, p);
        }

        private void rays(Canvas c, float cx, float cy, float t, int n, float speed, int col, float a) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(alpha(col, a));
            float step = 360f / n;
            for (int i = 0; i < n; i += 2) {
                float a0 = (float) Math.toRadians(i * step + t * speed), a1 = (float) Math.toRadians((i + 1) * step + t * speed);
                path.reset();
                path.moveTo(cx, cy);
                path.lineTo(cx + 2400 * cos(a0), cy + 2400 * sin(a0));
                path.lineTo(cx + 2400 * cos(a1), cy + 2400 * sin(a1));
                path.close();
                c.drawPath(path, p);
            }
        }

        private void title(Canvas c, float t) {
            box(c, Brand.INK, 0, 0, W, H);
            rays(c, 960, 540, t, 28, 2.5f, Brand.PURPLE, .16f);
            float k = 1 + .07f * t / SCENE;
            c.save();
            c.scale(k, k, 960, 540);
            float w1 = 1580 * ease((t - .9f) / 1.3f);
            box(c, Chrome.GOLD, 960 - w1 / 2, 226, 960 + w1 / 2, 232);
            box(c, Chrome.GOLD, 960 - w1 / 2, 242, 960 + w1 / 2, 246);
            box(c, Chrome.GOLD, 960 - w1 / 2, 858, 960 + w1 / 2, 864);
            box(c, Chrome.GOLD, 960 - w1 / 2, 848, 960 + w1 / 2, 852);
            float a = ease((t - 2.4f) / 1.2f);
            txt(c, "NORTH AVENUE   ATLANTA", 960, 208, 34, block, alpha(Chrome.GOLD, a), 0, 0, Paint.Align.CENTER, .45f);
            txt(c, "EST. 1885", 960, 912, 34, block, alpha(Chrome.GOLD, a), 0, 0, Paint.Align.CENTER, .45f);
            float x1 = -1500 * (1 - ease((t - 1.1f) / 1.2f)), x2 = 1500 * (1 - ease((t - 1.5f) / 1.2f));
            extrude(c, "GEORGIA", 960 + x1, 560, 270, Chrome.SLAB, Chrome.PURPLE, Chrome.GOLD2, Paint.Align.CENTER, .05f);
            extrude(c, "TECH", 960 + x2, 820, 270, Chrome.SLAB, Chrome.GOLD, Chrome.PURPLE2, Paint.Align.CENTER, .05f);
            c.restore();
            glint(c, t + 3, 9, 2.4f, .13f);
            dust(c, t, 46, Chrome.GOLD);
        }

        private void crest(Canvas c, float t) {
            box(c, Brand.INK, 0, 0, W, H);
            rays(c, 960, 540, t, 24, -3f, Brand.PURPLE, .22f);
            ring(c, 960, 540, 520, 4, alpha(Brand.GOLD, .55f));
            ring(c, 960, 540, 548, 2, alpha(Brand.GREEN, .7f));
            for (int i = 0; i < 12; i++) {
                float an = (float) Math.toRadians(i * 30 + t * 6);
                disc(c, 960 + 548 * cos(an), 540 + 548 * sin(an), i % 3 == 0 ? 9 : 5, i % 3 == 0 ? Brand.GOLD : alpha(Brand.PAPER, .8f));
            }
            float dy = 7 * sin(t * .8f), pop = .94f + .06f * ease(t / 2.2f);
            c.save();
            c.translate(960, 540 + dy);
            c.scale(pop, pop);
            // the shield the crest sits on, cream with a gold edge
            path.reset();
            path.moveTo(-318, -375); path.lineTo(318, -375); path.lineTo(318, 105); path.lineTo(0, 375); path.lineTo(-318, 105); path.close();
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xff0b0612);
            c.save(); c.translate(14, 14); c.drawPath(path, p); c.restore();
            p.setColor(Chrome.PAPER2);
            c.drawPath(path, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(9);
            p.setColor(Chrome.INK);
            c.drawPath(path, p);
            p.setStrokeWidth(3);
            p.setColor(Chrome.GOLD);
            c.save(); c.scale(.95f, .95f); c.drawPath(path, p); c.restore();
            p.setStyle(Paint.Style.FILL);
            pic(c, "brand/site/crest.png", 0, -10, 640, 1);
            c.restore();
            float a = ease((t - 1.6f) / 1.2f);
            box(c, alpha(Brand.INK, .9f * a), 560, 950, 1360, 1030);
            txt(c, "LAMBDA CHI ALPHA", 960, 1006, 54, block, alpha(Brand.GOLD, a), 0, 0, Paint.Align.CENTER, .4f);
            txt(c, "BETA KAPPA", 330, 560, 64, block, alpha(Brand.PAPER, a), 0, 0, Paint.Align.CENTER, .35f);
            txt(c, "EST. 1909", 1590, 560, 64, block, alpha(Brand.PAPER, a), 0, 0, Paint.Align.CENTER, .35f);
            box(c, Brand.GOLD, 330 - 150 * a, 590, 330 + 150 * a, 594);
            box(c, Brand.GOLD, 1590 - 150 * a, 590, 1590 + 150 * a, 594);
            glint(c, t + 5, 11, 2.2f, .10f);
            dust(c, t, 40, Brand.GOLD);
        }

        private void gtLogo(Canvas c, float t) {
            box(c, Brand.INK, 0, 0, W, H);
            // two spotlights sweeping from the bottom corners
            for (int s = 0; s < 2; s++) {
                float ax = s == 0 ? 120 : 1800, sw = sin(t * .5f + s * 2.1f);
                float tx = 960 + (s == 0 ? -1 : 1) * 380 + sw * 420;
                for (int L = 0; L < 3; L++) {
                    float half = 250 - L * 80;
                    path.reset();
                    path.moveTo(ax - 14, H + 20); path.lineTo(ax + 14, H + 20);
                    path.lineTo(tx + half, -80); path.lineTo(tx - half, -80); path.close();
                    p.setStyle(Paint.Style.FILL);
                    p.setColor(alpha(Brand.PAPER, .035f));
                    c.drawPath(path, p);
                }
            }
            float pulse = 1 + .018f * sin(t * 1.3f), a = ease(t / 1.6f);
            ring(c, 960, 430, 420, 3, alpha(Brand.GOLD, .5f * a));
            ring(c, 960, 430, 448, 1.5f, alpha(Brand.GOLD, .35f * a));
            pic(c, "brand/site/gt.png", 960, 430, 470 * pulse, a);
            float r = ease((t - 1.8f) / 1.2f);
            extrude(c, "GO JACKETS", 960, 940 + 80 * (1 - r), 120, Chrome.SLAB, Chrome.GOLD, Chrome.PURPLE2, Paint.Align.CENTER, .08f, r);
            glint(c, t + 2, 8, 2.0f, .12f);
            dust(c, t, 36, Brand.GOLD);
        }

        private void buzz(Canvas c, float t) {
            // night sky in bands, stars and a moon
            box(c, Brand.INK, 0, 0, W, H);
            box(c, 0xff160a24, 0, 340, W, H);
            box(c, 0xff1d0f2e, 0, 560, W, H);
            box(c, 0xff261338, 0, 760, W, H);
            for (int i = 0; i < 70; i++) {
                float tw = .3f + .7f * (.5f + .5f * sin(t * (1 + hash(i, 3) * 2) + i));
                disc(c, hash(i, 1) * W, hash(i, 2) * 520, 1.4f + 2 * hash(i, 4), alpha(Brand.PAPER, tw));
            }
            disc(c, 1530, 210, 92, alpha(Chrome.GOLD, .9f));
            disc(c, 1498, 190, 92, 0xff160a24);
            // two layers of skyline sliding by at different speeds
            for (int layer = 0; layer < 2; layer++) {
                float spd = layer == 0 ? 26 : 70, bw = layer == 0 ? 96 : 130, pos = t * spd;
                int first = (int) Math.floor(pos / bw);
                p.setStyle(Paint.Style.FILL);
                p.setColor(layer == 0 ? 0xff2a1640 : 0xff1a0d2a);
                for (int i = 0; i < W / bw + 3; i++) {
                    int n = first + i;
                    float x = n * bw - pos, h = (layer == 0 ? 220 : 130) + (layer == 0 ? 260 : 200) * hash(n, 31 + layer);
                    c.drawRect(x, H - h, x + bw - 6, H, p);
                }
            }
            // Buzz crosses, one way then the other, bobbing
            float period = 12f, fly = 9f;
            int pass = (int) (t / period);
            float u = mod(t, period) / fly;
            if (u < 1) {
                boolean right = pass % 2 == 0;
                float x = -260 + (W + 520) * u, y = 440 + 120 * sin(t * 1.5f) + 50 * sin(t * 3.1f);
                if (!right) x = W - x;
                float dir = right ? 1 : -1;
                // trail of sparks and a few speed lines
                for (int i = 0; i < 16; i++) {
                    float tx = x - dir * (60 + i * 38), ty = y + 20 * sin(t * 4 + i) + (i % 3 - 1) * 24;
                    disc(c, tx, ty, 9 - i * .45f, alpha(i % 2 == 0 ? Chrome.GOLD : Brand.PAPER, .55f - i * .03f));
                }
                for (int i = 0; i < 5; i++) {
                    float ly = y - 120 + i * 60;
                    box(c, alpha(Brand.PAPER, .22f), x - dir * 700, ly, x - dir * 260, ly + 3);
                }
                c.save();
                c.translate(x, y);
                c.rotate(dir * (5 + 4 * sin(t * 3)));
                if (right) c.scale(-1, 1);
                pic(c, "home/buzz.png", 0, 0, 380, 1);
                c.restore();
            }
            box(c, Brand.INK, 0, H - 26, W, H);
            box(c, Brand.GOLD, 0, H - 30, W, H - 26);
            txt(c, "YELLOW JACKETS", 960, 1030, 30, block, alpha(Brand.GOLD, .75f), 0, 0, Paint.Align.CENTER, .6f);
            dust(c, t, 18, Brand.GOLD);
        }

        private void lockup(Canvas c, float t) {
            box(c, Brand.INK, 0, 0, W, H);
            Bitmap pat = Chrome.bmp("brand/site/pattern.png");
            if (pat != null) {
                if (patPaint.getShader() == null) patPaint.setShader(new BitmapShader(pat, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT));
                patPaint.setAlpha(34);
                c.save();
                c.translate(mod(t * 14, 360), mod(t * 9, 360));
                c.drawRect(-360, -360, W + 360, H + 360, patPaint);
                c.restore();
            }
            float k = 1 + .05f * t / SCENE;
            c.save();
            c.scale(k, k, 960, 540);
            float a = ease(t / 1.8f), h = 440 * ease((t - .6f) / 1.4f);
            box(c, Brand.GOLD, 957, 540 - h / 2, 963, 540 + h / 2);
            pic(c, "brand/site/gt.png", 520 - 40 * (1 - a), 480, 430, a);
            float b = ease((t - .5f) / 1.8f);
            extrude(c, "ΛΧΑ", 1390 + 40 * (1 - b), 590, 300, Chrome.GREEK, Chrome.PURPLE, Chrome.GOLD, Paint.Align.CENTER, .02f);
            float c2 = ease((t - 2f) / 1.4f);
            txt(c, "GEORGIA TECH", 520, 760, 58, block, alpha(Brand.PAPER, c2), 0, 0, Paint.Align.CENTER, .3f);
            txt(c, "LAMBDA CHI ALPHA", 1390, 760, 58, block, alpha(Brand.PAPER, c2), 0, 0, Paint.Align.CENTER, .3f);
            box(c, Brand.GOLD, 520 - 170 * c2, 790, 520 + 170 * c2, 794);
            box(c, Brand.GOLD, 1390 - 170 * c2, 790, 1390 + 170 * c2, 794);
            txt(c, "BETA KAPPA   ATLANTA   EST. 1909", 960, 960, 34, block, alpha(Brand.GOLD, c2), 0, 0, Paint.Align.CENTER, .5f);
            c.restore();
            glint(c, t + 6, 10, 2.2f, .10f);
            dust(c, t, 30, Brand.GOLD);
        }

        // ---- 6: flying down a tunnel of squares ----

        private void tunnel(Canvas c, float t) {
            box(c, Brand.INK, 0, 0, W, H);
            int[] cc = {Brand.NAVY, Brand.PURPLE, Brand.INK, Brand.GREEN, Brand.GOLD};
            float s = t * .6f;
            int n = (int) Math.floor(s);
            float u = s - n;
            for (int k = 19; k >= 0; k--) {
                float v = k + u, size = 28 * (float) Math.pow(1.34, v);
                c.save();
                c.translate(960, 540);
                c.rotate(v * 9 + t * 12);
                box(c, cc[Math.floorMod(k - n, 5)], -size, -size, size, size);
                c.restore();
            }
            float pulse = (float) Math.exp(-7 * frac(t * 2));
            ring(c, 960, 540, 190 + 22 * pulse, 12, Brand.YELLOW);
            disc(c, 960, 540, 180 + 22 * pulse, Brand.INK);
            txt(c, "GT", 960, 540 + 66, 210, block, Brand.PAPER, Brand.GOLD, 9, Paint.Align.CENTER, .02f);
            for (int j = 0; j < 4; j++) {
                float k = frac(t * .5f + j / 4f);
                ring(c, 960, 540, 200 + k * 1100, 6 + 22 * k, alpha(j % 2 == 0 ? Brand.YELLOW : MINT, 1 - k));
            }
        }

    }
}
