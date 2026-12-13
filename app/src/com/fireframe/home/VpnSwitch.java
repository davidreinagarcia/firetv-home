package com.fireframe.home;

import android.content.Context;
import android.graphics.*;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;

// The VPN button on the home screen. Tailscale does the VPN; this reads whether it is up, and while it is being
// switched HomeService presses Tailscale's own switch behind a cover that shows the home screen, so its dashboard
// is never on screen. (Tailscale's intents don't work on this build: its worker throws on the TV.)
final class VpnSwitch {
    static final String TAILSCALE = "com.tailscale.ipn";

    private VpnSwitch() {}

    // Is any VPN up? On this TV the only one is Tailscale's.
    static boolean up(Context c) {
        ConnectivityManager cm = (ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) return false;
        try {
            for (Network n : cm.getAllNetworks()) {
                NetworkCapabilities nc = cm.getNetworkCapabilities(n);
                if (nc != null && nc.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) return true;
            }
        } catch (RuntimeException e) { /* no permission: reads as off */ }
        return false;
    }

    // Tells the home screen when the VPN comes or goes, so its button is right without asking.
    static final class Watch {
        private final ConnectivityManager cm;
        private final ConnectivityManager.NetworkCallback cb;
        private boolean on;

        Watch(Context c, final Runnable changed) {
            cm = (ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE);
            final Handler h = new Handler(Looper.getMainLooper());
            cb = new ConnectivityManager.NetworkCallback() {
                @Override public void onAvailable(Network n) { h.post(changed); }
                @Override public void onLost(Network n) { h.post(changed); }
            };
            try {
                cm.registerNetworkCallback(new NetworkRequest.Builder()
                        .addTransportType(NetworkCapabilities.TRANSPORT_VPN)
                        .removeCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN).build(), cb);
                on = true;
            } catch (RuntimeException e) { /* the button then only changes after it is pressed */ }
        }

        void stop() {
            if (!on) return;
            on = false;
            try { cm.unregisterNetworkCallback(cb); } catch (RuntimeException e) { /* already gone */ }
        }
    }

    // Tailscale's switch is the first node that can be checked.
    static AccessibilityNodeInfo findSwitch(AccessibilityNodeInfo n, int depth) {
        if (n == null || depth > 30) return null;
        if (n.isCheckable()) return n;
        for (int i = 0; i < n.getChildCount(); i++) {
            AccessibilityNodeInfo r = findSwitch(n.getChild(i), depth + 1);
            if (r != null) return r;
        }
        return null;
    }

    // The screen over Tailscale while it is switched: the home screen as it was, dimmed, with a card in the middle.
    static final class Cover extends View {
        private final Ui ui;
        private final Bitmap snap;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Rect all = new Rect();
        private final RectF arc = new RectF();
        private final boolean want;
        private final long t0 = SystemClock.uptimeMillis();
        private String failure;
        private boolean finished, ok;
        private long tDone;

        Cover(Context c, Bitmap snap, boolean want) {
            super(c);
            ui = new Ui(c);
            this.snap = snap;
            this.want = want;
        }

        void done(boolean ok, String failure) {
            this.ok = ok;
            this.failure = failure;
            finished = true;
            tDone = SystemClock.uptimeMillis();
            postInvalidateOnAnimation();
        }

        @Override protected void onDraw(Canvas c) {
            long now = SystemClock.uptimeMillis();
            all.set(0, 0, getWidth(), getHeight());
            if (snap != null) c.drawBitmap(snap, null, all, p); else c.drawColor(0xff241342);
            float in = Math.min(1f, (now - t0) / 200f);
            c.drawColor(((int) (140 * in)) << 24);
            c.save();
            Ui.fit(c, getWidth(), getHeight());
            float pop = 1f - (1f - in) * (1f - in);
            c.translate(960, 540 + (1 - pop) * 24);
            c.scale(.94f + .06f * pop, .94f + .06f * pop);
            c.translate(-960, -540);
            Chrome.card(c, ui, 560, 410, 1360, 670, Chrome.PAPER, 7);
            ui.frame(c, 566, 416, 1354, 664, finished && !ok ? 0xffd7263d : Chrome.GOLD, 2);
            int col = finished ? (!ok ? 0xffd7263d : want ? 0xff2f9e5f : Chrome.MUTED) : Chrome.PURPLE;
            shield(c, 700, 540, 62, col);
            if (!finished) {
                arc.set(700 - 84, 540 - 84, 700 + 84, 540 + 84);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(7);
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setColor(Chrome.GOLD);
                c.drawArc(arc, (now % 900) / 900f * 360f, 100, false, p);
                p.setStyle(Paint.Style.FILL);
            } else {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(7);
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setStrokeJoin(Paint.Join.ROUND);
                p.setColor(col);
                Path m = new Path();
                if (!ok) { m.moveTo(680, 520); m.lineTo(720, 560); m.moveTo(720, 520); m.lineTo(680, 560); }
                else if (want) { m.moveTo(676, 542); m.lineTo(693, 559); m.lineTo(726, 520); }
                else { m.moveTo(678, 540); m.lineTo(722, 540); }
                c.drawPath(m, p);
                p.setStyle(Paint.Style.FILL);
            }
            String head = finished && !ok ? "NOT SWITCHED" : want ? "VPN ON" : "VPN OFF";
            String sub = !finished ? (want ? "CONNECTING TO ALEXANDRIA" : "DISCONNECTING")
                    : !ok ? (failure == null ? "TRY AGAIN IN A MOMENT" : failure) : want ? "CONNECTED TO ALEXANDRIA" : "DISCONNECTED";
            ui.text(c, head, 810, 556, 76, finished && !ok ? 0xffd7263d : Chrome.INK, Chrome.SLAB, Paint.Align.LEFT);
            ui.caps(c, sub, 812, 610, 22, Chrome.MUTED, 5, Paint.Align.LEFT);
            c.restore();
            if (!finished || now - tDone < 1200) postInvalidateOnAnimation();
        }

        private void shield(Canvas c, float cx, float cy, float r, int col) {
            Path s = new Path();
            s.moveTo(cx, cy - r);
            s.lineTo(cx + r * .86f, cy - r * .6f);
            s.lineTo(cx + r * .86f, cy + r * .1f);
            s.quadTo(cx + r * .86f, cy + r * .78f, cx, cy + r);
            s.quadTo(cx - r * .86f, cy + r * .78f, cx - r * .86f, cy + r * .1f);
            s.lineTo(cx - r * .86f, cy - r * .6f);
            s.close();
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(7);
            p.setStrokeJoin(Paint.Join.ROUND);
            p.setColor(col);
            c.drawPath(s, p);
            p.setStyle(Paint.Style.FILL);
        }
    }
}
