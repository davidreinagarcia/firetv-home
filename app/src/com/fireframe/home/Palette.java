package com.fireframe.home;

import android.graphics.Bitmap;
import android.graphics.Color;

// Picks three strong, different colours from album art. The idea is the one used by
// projects such as ColoredTunes and Artify (cover art drives the lights), kept tiny and
// dependency free. Pure logic on an int[] so it can be tested without Android bitmaps.
final class Palette {
    static final int[] FALLBACK = {Brand.YELLOW, Brand.PURPLE, Brand.GREEN};

    static int[] from(Bitmap b) {
        if (b == null || b.getWidth() < 1 || b.getHeight() < 1) return FALLBACK.clone();
        Bitmap s = Bitmap.createScaledBitmap(b, 32, 32, true);
        int[] px = new int[32 * 32];
        s.getPixels(px, 0, 32, 0, 0, 32, 32);
        if (s != b) s.recycle();
        return pick(px);
    }

    // Twelve hue buckets, weighted by saturation times brightness so dull pixels count for little.
    static int[] pick(int[] px) {
        double[] w = new double[12], r = new double[12], g = new double[12], bl = new double[12];
        float[] hsv = new float[3];
        for (int c : px) {
            if (Color.alpha(c) < 128) continue;
            Color.colorToHSV(c, hsv);
            if (hsv[2] < 0.25f || hsv[1] < 0.3f) continue;
            int bin = ((int) (hsv[0] / 30f)) % 12;
            double wt = hsv[1] * hsv[2];
            w[bin] += wt;
            r[bin] += Color.red(c) * wt;
            g[bin] += Color.green(c) * wt;
            bl[bin] += Color.blue(c) * wt;
        }
        int[] out = FALLBACK.clone();
        float[] hues = new float[3];
        int count = 0;
        boolean[] used = new boolean[12];
        while (count < 3) {
            int best = -1;
            for (int i = 0; i < 12; i++) {
                if (used[i] || w[i] <= 0.5) continue;
                if (best < 0 || w[i] > w[best]) best = i;
            }
            if (best < 0) break;
            used[best] = true;
            int col = Color.rgb((int) (r[best] / w[best]), (int) (g[best] / w[best]), (int) (bl[best] / w[best]));
            Color.colorToHSV(col, hsv);
            // Keep it only if its real hue is clearly different from the ones already picked.
            boolean close = false;
            for (int k = 0; k < count; k++) {
                float d = Math.abs(hsv[0] - hues[k]);
                if (Math.min(d, 360f - d) < 25f) close = true;
            }
            if (close) continue;
            hues[count] = hsv[0];
            out[count++] = vivid(col);
        }
        return out;
    }

    // Lights and flat poster colours need to be punchy, so pull saturation and brightness up.
    static int vivid(int c) {
        float[] hsv = new float[3];
        Color.colorToHSV(c, hsv);
        hsv[1] = Math.max(hsv[1], 0.7f);
        hsv[2] = Math.max(hsv[2], 0.9f);
        return Color.HSVToColor(hsv);
    }
}
