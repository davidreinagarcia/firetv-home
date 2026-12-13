package com.fireframe.home;

import android.app.Activity;
import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.View;
import java.util.Random;

// A gag on the home screen. Thirty seconds after landing there is a fifty percent chance (then seventy five after
// every miss, one roll a minute) that Buzz walks along the
// bottom of the banner, stops under the T of TECH, takes it, and leaves by the other side. Ten seconds later
// a crane lowers the T back into its place. Nothing here takes focus or keys: it is only drawn, over the banner
// and under the menus.
final class BuzzGag extends View {
    static final float FEET = 654, HEIGHT = 214;      // where he stands, and how tall he is, in the 1920 by 1080 canvas
    static final float SPEED = 170, RAMP = 0.4f;     // pixels a second, seconds to get up to speed or stop
    static final float STRIDE = 52;                  // one step, in pixels
    static final long PAUSE = 650, FALL = 1100, BEAT = 200, WAIT = 10000, LOWER = 3800, SETTLE = 520, RETRACT = 1500;

    private final HomeScreen home;
    private final Ui ui;
    private final Random rng = new Random();
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint blob = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sprite = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF box = new RectF();
    // What each frame touches, so only that part of the screen is redrawn (the whole banner and dock under it is not cheap).
    private final RectF cur = new RectF(), prev = new RectF();
    private boolean hasPrev;

    private int state; // 0 nothing, 1 Buzz walking, 2 waiting for the crane, 3 crane
    private long t0, craneAt;
    private int dir; // +1 he walks to the right, -1 to the left
    private float x0, xs, x1, enterS, exitS;

    BuzzGag(HomeScreen home) {
        super(home.ctx);
        this.home = home;
        ui = new Ui(home.ctx);
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeCap(Paint.Cap.ROUND);
        line.setStrokeJoin(Paint.Join.ROUND);
        blob.setStyle(Paint.Style.FILL);
    }

    // ---- when it happens ----

    // Landing on the home screen: the first roll comes after 30 s at 50 percent. A miss raises the next roll to
    // 75 percent, a minute later, and it stays there until Buzz shows up. After he shows up and the gag is over,
    // wait a minute and go back to 50 percent.
    private long firstMs = 30000, nextMs = 60000;
    private float pFirst = .5f, pAfterMiss = .75f;
    private float chance = pFirst;

    private final Runnable roll = new Runnable() {
        @Override public void run() {
            if (!canRun()) { // a menu, a move or another app is in the way: try again soon, the roll is not spent
                postDelayed(this, 5000);
                return;
            }
            boolean hit = rng.nextFloat() < chance;
            android.util.Log.i("FFBuzz", "roll at " + Math.round(chance * 100) + "%: hit=" + hit);
            if (hit) {
                chance = pFirst; // the next roll is scheduled when the gag ends
                start(rng.nextBoolean() ? 1 : -1);
            } else {
                chance = pAfterMiss;
                postDelayed(this, nextMs);
            }
        }
    };

    // Back at the start: 30 s, then a fifty fifty roll.
    private void restart() {
        removeCallbacks(roll);
        chance = pFirst;
        postDelayed(roll, firstMs);
    }

    // From adb, to try the trigger without waiting: --el buzzroll 12000 --ef buzzchance 1 (milliseconds before the first roll and between rolls, chance from 0 to 1).
    void configure(long ms, float p) {
        firstMs = nextMs = Math.max(1000, ms);
        pFirst = pAfterMiss = Math.max(0f, Math.min(1f, p));
        restart();
    }

    private boolean canRun() {
        return state == 0 && home.ctx instanceof Activity && home.hasWindowFocus() && home.layers.isEmpty()
            && home.move.moving == null && home.campus() && getWindowVisibility() == VISIBLE;
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        restart();
    }

    @Override protected void onDetachedFromWindow() {
        removeCallbacks(roll);
        reset();
        super.onDetachedFromWindow();
    }

    // Leaving the home screen mid-gag must never leave the T missing.
    @Override protected void onWindowVisibilityChanged(int v) {
        super.onWindowVisibilityChanged(v);
        if (v != VISIBLE) {
            reset();
            removeCallbacks(roll);
        } else restart(); // landing on the home screen again
    }

    private void reset() {
        removeCallbacks(startCrane);
        state = 0;
        if (Brand.tGone) {
            Brand.tGone = false;
            home.brand.invalidate();
        }
    }

    // From "adb shell am start ... --ez buzz true [--ei buzzdir -1]", to see it without waiting.
    void startNow(int d) {
        if (state != 0) return;
        start(d == 0 ? (rng.nextBoolean() ? 1 : -1) : d);
    }

    private void start(int d) {
        Brand.layout(ui);
        dir = d;
        x0 = d > 0 ? -190 : 2110;
        x1 = d > 0 ? 2110 : -190;
        xs = Brand.LX[Brand.T_AT] + Brand.tW / 2f;
        enterS = trapezoidSeconds(Math.abs(xs - x0), true);
        exitS = trapezoidSeconds(Math.abs(x1 - xs), false);
        t0 = SystemClock.uptimeMillis();
        state = 1;
        postInvalidateOnAnimation();
    }

    // ---- motion ----

    // Seconds to cover a distance: up to speed over RAMP, then steady, and (arriving) slowing over RAMP.
    private static float trapezoidSeconds(float dist, boolean stops) {
        return dist / SPEED + RAMP * (stops ? 1f : 0.5f);
    }

    // Distance walked after t seconds of the same profile.
    private static float walked(float t, float total, boolean stops) {
        float T = trapezoidSeconds(total, stops);
        if (t <= 0) return 0;
        if (t >= T) return total;
        if (t < RAMP) return 0.5f * SPEED * t * t / RAMP;
        if (stops && t > T - RAMP) {
            float r = T - t;
            return total - 0.5f * SPEED * r * r / RAMP;
        }
        return 0.5f * SPEED * RAMP + SPEED * (t - RAMP);
    }

    private static float smooth(float u) {
        u = Math.max(0f, Math.min(1f, u));
        return u * u * (3 - 2 * u);
    }

    // ---- drawing ----

    @Override protected void onDraw(Canvas c) {
        if (state == 0) return;
        long now = SystemClock.uptimeMillis();
        cur.setEmpty();
        c.save();
        Ui.fit(c, getWidth(), getHeight());
        Brand.layout(ui);
        if (state == 1) walk(c, now - t0);
        else if (state == 3) crane(c, now - craneAt);
        c.restore();
        // Redraw only where something was or is now.
        RectF d = new RectF(cur);
        if (hasPrev) d.union(prev);
        if (!cur.isEmpty()) { prev.set(cur); hasPrev = true; }
        if (!d.isEmpty()) {
            float sc = Math.min(getWidth() / 1920f, getHeight() / 1080f);
            float ox = (getWidth() - 1920 * sc) / 2f, oy = (getHeight() - 1080 * sc) / 2f;
            int l = (int) (ox + d.left * sc) - 8, t = (int) (oy + d.top * sc) - 8, r = (int) (ox + d.right * sc) + 8, bt = (int) (oy + d.bottom * sc) + 8;
            if (state == 1 || state == 3) postInvalidateOnAnimation(l, t, r, bt);
            else postInvalidateOnAnimation(l, t, r, bt); // once more, to wipe the last frame
        }
        if (state != 1 && state != 3) hasPrev = false;
    }

    private void touch(float l, float t, float r, float b) {
        if (cur.isEmpty()) cur.set(l, t, r, b); else cur.union(l, t, r, b);
    }

    private void walk(Canvas c, long e) {
        float es = e / 1000f;
        float inS = enterS, grab = PAUSE / 1000f, fall = FALL / 1000f, beat = BEAT / 1000f;
        float fallAt = inS + grab, outAt = fallAt + fall + beat;
        float bx, speedNow;
        boolean walking = true;
        if (es < inS) {
            bx = x0 + dir * walked(es, Math.abs(xs - x0), true);
            speedNow = (walked(es + .016f, Math.abs(xs - x0), true) - walked(es, Math.abs(xs - x0), true)) / .016f;
        } else if (es < outAt) {
            bx = xs;
            speedNow = 0;
            walking = false;
        } else {
            float t = es - outAt;
            bx = xs + dir * walked(t, Math.abs(x1 - xs), false);
            speedNow = (walked(t + .016f, Math.abs(x1 - xs), false) - walked(t, Math.abs(x1 - xs), false)) / .016f;
            if (es >= outAt + exitS) { // off the screen: the crane is next
                state = 2;
                postDelayed(startCrane, WAIT);
                return;
            }
        }
        touch(bx - 150, FEET - HEIGHT - 40, bx + 150, FEET + 22); // stays clear of the dock, which is costly to redraw
        float amp = Math.min(1f, speedNow / SPEED);
        float phase = bx * dir / STRIDE * (float) Math.PI;
        float bob = -Math.abs((float) Math.sin(phase)) * 8f * amp;
        float sway = (float) Math.sin(phase) * 2.6f * amp;

        // The T: it falls from its place to Buzz's back and then goes wherever he goes.
        float carryX = bx - dir * 92, carryY = FEET - 128 + bob * .6f, carryTilt = -dir * 9 + sway * 1.4f;
        float restCx = Brand.LX[Brand.T_AT] + Brand.tW / 2f, restCy = Brand.lbase - Brand.tCap / 2f;
        if (es >= fallAt && !Brand.tGone) {
            Brand.tGone = true;
            home.brand.invalidate();
        }
        float squash = 1f;
        if (es >= fallAt) {
            float u = Math.min(1f, (es - fallAt) / fall);
            float cx, cy, tilt, sc;
            if (u < 1f) {
                float g = u * u; // gravity: slow, then quicker
                cx = restCx + (xs - dir * 92 - restCx) * smooth(u);
                cy = restCy + (FEET - 128 - restCy) * g;
                tilt = carryTilt * smooth(u) + (float) Math.sin(u * Math.PI * 3) * 6 * (1 - u);
                sc = 1f - .22f * smooth(u);
            } else {
                cx = carryX; cy = carryY; tilt = carryTilt; sc = .78f;
                float since = es - (fallAt + fall);
                if (since < .18f) squash = 1f - .035f * (float) Math.sin(since / .18f * Math.PI); // the weight lands on him
            }
            touch(cx - 90, cy - 100, cx + 90, cy + 100);
            drawT(c, cx, cy, tilt, sc);
        }

        // Buzz, with a soft shadow on the ground.
        Bitmap b = Chrome.bmp("home/buzz.png");
        if (b == null) return;
        float sc = HEIGHT / b.getHeight(), w = b.getWidth() * sc;
        blob.setColor(0x33000000);
        c.drawOval(bx - w * .52f, FEET - 8, bx + w * .52f, FEET + 10, blob);
        c.save();
        c.translate(bx, FEET + bob);
        c.rotate(sway);
        c.scale(dir > 0 ? -1f : 1f, squash * (1f + (walking ? 0f : .012f * (float) Math.sin(es * 3.2f))));
        box.set(-w / 2f, -HEIGHT, w / 2f, 0);
        c.drawBitmap(b, null, box, sprite);
        c.restore();
    }

    // The T by its centre, tilted and scaled. Same lettering as the banner, so it matches when it lands.
    private void drawT(Canvas c, float cx, float cy, float tilt, float sc) {
        c.save();
        c.translate(cx, cy);
        c.rotate(tilt);
        c.scale(sc, sc);
        Brand.letter(c, ui, 'T', -Brand.tW / 2f, Brand.tCap / 2f, Brand.lsize, true);
        c.restore();
    }

    // ---- the crane ----

    private final Runnable startCrane = new Runnable() {
        @Override public void run() {
            if (state != 2) return;
            craneAt = SystemClock.uptimeMillis();
            state = 3;
            postInvalidateOnAnimation();
        }
    };

    private void crane(Canvas c, long e) {
        float hx = Brand.LX[Brand.T_AT] + Brand.tW / 2f;
        float top = Brand.lbase - Brand.tCap;           // top edge of the T in its place
        float hookY = top - 96;                          // centre of the hook ring when the T is home
        float dy, angle = 0, lift = 0;
        boolean showT = true;
        if (e < LOWER) {
            float p = e / (float) LOWER, ease = 1f - (1f - p) * (1f - p) * (1f - p);
            dy = -(hookY + 230) * (1f - ease);
            angle = (float) Math.sin(e * 0.0046) * 0.11f * (float) Math.pow(1f - p, 1.3);
        } else if (e < LOWER + SETTLE) {
            float u = (e - LOWER) / (float) SETTLE;
            dy = -11f * (float) Math.sin(u * Math.PI) * (1f - u); // a small bounce as it meets the card
            angle = (float) Math.sin(u * Math.PI * 2) * 0.012f * (1f - u);
        } else {
            long r = e - LOWER - SETTLE;
            if (Brand.tGone) { // home now: the banner draws the T itself
                Brand.tGone = false;
                home.brand.invalidate();
            }
            showT = r < 90;
            dy = 0;
            lift = (float) Math.pow(Math.min(1f, r / (float) RETRACT), 2) * (hookY + 260);
            if (r >= RETRACT) {
                state = 0;
                removeCallbacks(roll);
                postDelayed(roll, nextMs); // a minute after the gag, at 50 percent again
                return;
            }
        }
        float py = hookY + dy - lift; // pivot: the hook ring
        touch(hx - 190, -40, hx + 190, Math.max(py + 120, showT ? Brand.lbase + dy + 90 : 0));
        line.setColor(Chrome.INK);
        line.setStrokeWidth(5);
        c.drawLine(hx, -30, hx, py - 14, line);

        c.save();
        c.translate(hx, py);
        c.rotate((float) Math.toDegrees(angle));
        // ring, shackle block and the two slings down to the corners of the T's bar
        line.setStrokeWidth(5);
        c.drawCircle(0, 0, 11, line);
        blob.setColor(Chrome.INK2);
        box.set(-17, 12, 17, 38);
        c.drawRoundRect(box, 5, 5, blob);
        line.setStrokeWidth(3);
        float reach = Brand.tW * 0.46f, drop = top - hookY;
        c.drawLine(0, 38, -reach, drop, line);
        c.drawLine(0, 38, reach, drop, line);
        if (showT) {
            // the T is carried by the slings, so it hangs from the pivot; once released only the hook goes up
            float tyRel = Brand.lbase - hookY;
            Brand.letter(c, ui, 'T', -Brand.tW / 2f, tyRel + lift, Brand.lsize, true);
        }
        c.restore();
    }
}
