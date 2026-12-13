package com.fireframe.home;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

// Thin line icons to match the buttons at the top: the grid and the gear are the ones from there.
final class HudIcon extends View {
    final HomeScreen s;
    final int kind;
    final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    final RectF box = new RectF();
    Bitmap bmp;
    boolean filled;

    void setFilled(boolean f) {
        if (f != filled) {
            filled = f;
            invalidate();
        }
    }

    HudIcon(HomeScreen s, int kind) {
        super(s.ctx);
        this.s = s;
        this.kind = kind;
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeWidth(Math.max(2, s.px(3.5f)));
        line.setStrokeCap(Paint.Cap.ROUND);
        line.setStrokeJoin(Paint.Join.ROUND);
        line.setColor(0xFFFFFFFF);
        if (kind == QuickMenu.HUD_APPS) bmp = s.bitmap("ui/grid_view.png");
        if (kind == QuickMenu.HUD_SETTINGS) bmp = s.bitmap("ui/settings.png");
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        if (bmp != null) {
            box.set(w * 0.14f, h * 0.14f, w * 0.86f, h * 0.86f);
            c.drawBitmap(bmp, null, box, line);
            return;
        }
        if (kind == QuickMenu.HUD_PROFILE) {
            c.drawCircle(w * 0.5f, h * 0.34f, w * 0.17f, line);
            box.set(w * 0.2f, h * 0.6f, w * 0.8f, h * 1.2f);
            c.drawArc(box, 180, 180, false, line); // shoulders
        } else if (kind == QuickMenu.HUD_SLEEP) {
            Path moon = new Path(), bite = new Path();
            moon.addCircle(w * 0.48f, h * 0.52f, w * 0.34f, Path.Direction.CW);
            bite.addCircle(w * 0.64f, h * 0.4f, w * 0.3f, Path.Direction.CW);
            moon.op(bite, Path.Op.DIFFERENCE);
            line.setStyle(filled ? Paint.Style.FILL_AND_STROKE : Paint.Style.STROKE);
            c.drawPath(moon, line);
            line.setStyle(Paint.Style.STROKE);
        } else if (kind == QuickMenu.HUD_GAMES) { // Game Night: a die showing five
            box.set(w * 0.14f, h * 0.14f, w * 0.86f, h * 0.86f);
            c.drawRoundRect(box, s.px(9), s.px(9), line);
            line.setStyle(Paint.Style.FILL);
            for (float[] d : new float[][] {{.3f, .3f}, {.7f, .3f}, {.5f, .5f}, {.3f, .7f}, {.7f, .7f}})
                c.drawCircle(w * d[0], h * d[1], w * 0.045f, line);
            line.setStyle(Paint.Style.STROKE);
        } else if (kind == QuickMenu.HUD_VPN) { // VPN: a shield, green with a check when it is on, a dash when it is off
            Path sh = new Path(), mark = new Path();
            sh.moveTo(w * .5f, h * .12f);
            sh.lineTo(w * .84f, h * .26f);
            sh.lineTo(w * .84f, h * .52f);
            sh.quadTo(w * .84f, h * .78f, w * .5f, h * .9f);
            sh.quadTo(w * .16f, h * .78f, w * .16f, h * .52f);
            sh.lineTo(w * .16f, h * .26f);
            sh.close();
            if (filled) { mark.moveTo(w * .34f, h * .5f); mark.lineTo(w * .46f, h * .62f); mark.lineTo(w * .68f, h * .38f); }
            else { mark.moveTo(w * .36f, h * .5f); mark.lineTo(w * .64f, h * .5f); }
            int keep = line.getColor();
            line.setColor(filled ? 0xFF4CD08A : 0xB3FFFFFF);
            c.drawPath(sh, line);
            c.drawPath(mark, line);
            line.setColor(keep);
        } else if (kind == QuickMenu.HUD_MOVIES) { // Movies: a clapperboard
            box.set(w * 0.14f, h * 0.36f, w * 0.86f, h * 0.84f);
            c.drawRoundRect(box, s.px(5), s.px(5), line);
            Path top = new Path();
            top.moveTo(w * 0.14f, h * 0.36f); top.lineTo(w * 0.2f, h * 0.16f); top.lineTo(w * 0.86f, h * 0.24f); top.lineTo(w * 0.86f, h * 0.36f);
            c.drawPath(top, line);
            for (float sx : new float[] {.34f, .52f, .7f}) c.drawLine(w * sx, h * 0.36f, w * (sx - .1f), h * 0.19f + (sx - .34f) * .12f * h, line);
            c.drawLine(w * 0.14f, h * 0.5f, w * 0.86f, h * 0.5f, line);
        } else if (kind == QuickMenu.HUD_PARTY) { // Party Mode: equalizer bars
            float[] top = {.5f, .2f, .38f, .12f, .44f};
            for (int i = 0; i < top.length; i++) {
                float x = w * (.2f + .15f * i);
                c.drawLine(x, h * .82f, x, h * top[i] + h * .02f, line);
            }
        } else { // mirroring: a screen with waves reaching it
            box.set(w * 0.1f, h * 0.2f, w * 0.9f, h * 0.72f);
            c.drawRoundRect(box, s.px(6), s.px(6), line);
            c.drawLine(w * 0.36f, h * 0.84f, w * 0.64f, h * 0.84f, line);
            float cx = w * 0.2f, cy = h * 0.62f;
            for (float r : new float[] {w * 0.1f, w * 0.18f, w * 0.26f}) {
                box.set(cx - r, cy - r, cx + r, cy + r);
                c.drawArc(box, 270, 90, false, line);
            }
        }
    }
}
