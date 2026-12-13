package com.fireframe.home;

import android.graphics.Canvas;
import android.widget.FrameLayout;

// Keep the existing container and tint preference for both launcher hosts.
final class GlassView extends FrameLayout {
    final Ui ui;
    final boolean bar;
    boolean transparent;
    private int tint;

    GlassView(HomeScreen s, int radius, int tintColor) {
        super(s.ctx);
        ui = new Ui(s.ctx);
        bar = radius > 0;
        tint = tintColor;
        setWillNotDraw(false);
        if (!bar) setLayerType(LAYER_TYPE_HARDWARE, null);
    }

    void setTint(int color) {
        tint = color;
        invalidate();
    }

    @Override protected void onDraw(Canvas c) {
        if (transparent) return;
        if (bar) {
            c.drawColor(Chrome.PURPLE3);
            c.drawColor(tint);
        } else {
            c.save();
            Ui.fit(c, getWidth(), getHeight());
            Chrome.background(c, ui);
            c.restore();
        }
    }
}
