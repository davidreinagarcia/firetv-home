package com.fireframe.home;

import android.content.Context;
import android.net.nsd.NsdManager;
import android.net.nsd.NsdServiceInfo;
import java.io.InputStream;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;

// Drives a WLED LED strip (https://github.com/wled/WLED, one of the most popular open source
// lighting projects) from the TV. Uses WLED's UDP realtime protocol, DRGB:
// byte 0 = 2, byte 1 = seconds before WLED goes back to normal, then red, green, blue for
// every LED, on port 21324, up to 490 LEDs. The strip is found with mDNS (_wled._tcp) or an
// address passed in by adb. Nothing here needs an account or the cloud.
final class WledLink {
    static final int PORT = 21324, MAX_LEDS = 490;
    volatile String host;
    volatile int leds = 60;
    volatile boolean reachable;
    volatile String status = "searching";
    // Updated every frame by the party screen.
    volatile int c1, c2, c3;
    volatile float brightness = 0.5f, phase;
    private volatile boolean run;
    private Thread tx;
    private NsdManager nsd;
    private NsdManager.DiscoveryListener discovery;
    private boolean resolving;

    void start(Context ctx, String fixedHost) {
        run = true;
        if (fixedHost != null && fixedHost.length() > 0) setHost(fixedHost);
        else discover(ctx);
        tx = new Thread(new Runnable() { public void run() { loop(); } }, "wled-tx");
        tx.setDaemon(true);
        tx.start();
    }

    void stop() {
        run = false;
        if (nsd != null && discovery != null) {
            try { nsd.stopServiceDiscovery(discovery); } catch (Exception ignored) { }
        }
        discovery = null;
        if (tx != null) tx.interrupt();
    }

    private void setHost(final String h) {
        host = h;
        status = "found " + h;
        new Thread(new Runnable() {
            public void run() { readLedCount(h); }
        }, "wled-info").start();
    }

    // WLED reports its LED count at /json/info under leds.count. WLED only speaks plain HTTP,
    // which Android blocks in HttpURLConnection. A raw socket to a LAN address avoids loosening
    // that rule for the whole app.
    private void readLedCount(String h) {
        java.net.Socket sock = null;
        try {
            sock = new java.net.Socket();
            sock.connect(new java.net.InetSocketAddress(h, 80), 2500);
            sock.setSoTimeout(2500);
            sock.getOutputStream().write(("GET /json/info HTTP/1.0\r\nHost: " + h + "\r\nConnection: close\r\n\r\n").getBytes("US-ASCII"));
            InputStream in = sock.getInputStream();
            StringBuilder sb = new StringBuilder();
            byte[] buf = new byte[2048];
            int n;
            while ((n = in.read(buf)) > 0) sb.append(new String(buf, 0, n, "UTF-8"));
            String all = sb.toString();
            int body = all.indexOf("\r\n\r\n");
            int count = new org.json.JSONObject(all.substring(body < 0 ? 0 : body + 4)).getJSONObject("leds").getInt("count");
            leds = Math.max(1, Math.min(MAX_LEDS, count));
            reachable = true;
            status = h + ", " + leds + " LEDs";
        } catch (Exception e) {
            status = h + " not answering";
        } finally {
            if (sock != null) try { sock.close(); } catch (Exception ignored) { }
        }
    }

    private void discover(Context ctx) {
        try {
            nsd = (NsdManager) ctx.getApplicationContext().getSystemService(Context.NSD_SERVICE);
            discovery = new NsdManager.DiscoveryListener() {
                public void onStartDiscoveryFailed(String t, int e) { status = "discovery failed"; }
                public void onStopDiscoveryFailed(String t, int e) { }
                public void onDiscoveryStarted(String t) { status = "searching"; }
                public void onDiscoveryStopped(String t) { }
                public void onServiceLost(NsdServiceInfo s) { }
                public void onServiceFound(NsdServiceInfo s) {
                    if (host != null || resolving) return;
                    resolving = true;
                    nsd.resolveService(s, new NsdManager.ResolveListener() {
                        public void onResolveFailed(NsdServiceInfo i, int e) { resolving = false; }
                        public void onServiceResolved(NsdServiceInfo i) {
                            resolving = false;
                            if (host == null && i.getHost() != null) setHost(i.getHost().getHostAddress());
                        }
                    });
                }
            };
            nsd.discoverServices("_wled._tcp", NsdManager.PROTOCOL_DNS_SD, discovery);
        } catch (Exception e) {
            status = "discovery unavailable";
        }
    }

    private void loop() {
        DatagramSocket sock = null;
        InetAddress addr = null;
        String addrFor = null;
        while (run) {
            try {
                String h = host;
                if (h != null) {
                    if (sock == null) sock = new DatagramSocket();
                    if (addr == null || !h.equals(addrFor)) { addr = InetAddress.getByName(h); addrFor = h; }
                    byte[] p = frame();
                    sock.send(new DatagramPacket(p, p.length, addr, PORT));
                }
                Thread.sleep(33);
            } catch (InterruptedException e) {
                break;
            } catch (Exception e) {
                status = "send failed";
                try { Thread.sleep(500); } catch (InterruptedException ie) { break; }
            }
        }
        if (sock != null) sock.close();
    }

    // Three colours laid along the strip, sliding with phase, scaled by brightness.
    byte[] frame() {
        int n = leds;
        byte[] out = new byte[2 + 3 * n];
        out[0] = 2;
        out[1] = 2;
        int[] cols = {c1, c2, c3};
        float br = Math.max(0f, Math.min(1f, brightness));
        for (int i = 0; i < n; i++) {
            float pos = ((i / (float) n) + phase) * 3f;
            int a = ((int) Math.floor(pos)) % 3;
            if (a < 0) a += 3;
            float t = pos - (float) Math.floor(pos);
            int col = Ui.mix(cols[a], cols[(a + 1) % 3], t);
            out[2 + 3 * i] = (byte) (((col >> 16) & 0xff) * br);
            out[3 + 3 * i] = (byte) (((col >> 8) & 0xff) * br);
            out[4 + 3 * i] = (byte) ((col & 0xff) * br);
        }
        return out;
    }
}
