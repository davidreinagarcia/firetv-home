package com.fireframe.home;

import android.media.audiofx.Visualizer;

// Turns the audio that is really playing into a beat and a spectrum. Two sources feed it:
//  1. Android's Visualizer on the global output mix. Works on older Fire OS (Android 9 and
//     below). On Android 10 and newer (Fire OS 8) it returns silence, which is detected here.
//  2. Playback capture through MediaProjection (CaptureService), allowed from Android 10.
//     The player app must allow capture and the user confirms once with the remote.
// If neither delivers sound, live() stays false and the party screen falls back to a plain
// breathing glow instead of pretending to follow the beat.
final class BeatDetector {
    static final int BANDS = 24;
    private static final BeatDetector INSTANCE = new BeatDetector();
    static BeatDetector get() { return INSTANCE; }

    volatile float bass, mid, high;
    volatile long beatAt, lastSound;
    volatile int beats;
    volatile boolean running;          // a source is attached
    volatile String source = "none";   // "visualizer" or "capture"
    volatile String status = "not started";
    final float[] bands = new float[BANDS];
    private Visualizer viz;
    private final float[] history = new float[24];
    private int hi;
    private float peakBass = 1, peakMid = 1, peakHigh = 1;
    private volatile long startedAt;

    // True only while real sound has been seen recently.
    boolean live() { return running && System.currentTimeMillis() - lastSound < 2500; }

    // True when a source has been attached for a while and has produced nothing.
    boolean silent(long forMs) {
        long now = System.currentTimeMillis();
        return running && now - startedAt > forMs && now - lastSound > forMs;
    }

    // The Visualizer delivers its data on the thread that created it. Creating it on its own
    // thread keeps the beat steady even when the drawing thread is busy.
    private android.os.HandlerThread vizThread;

    boolean startVisualizer() {
        stopVisualizer();
        vizThread = new android.os.HandlerThread("visualizer");
        vizThread.start();
        final boolean[] ok = new boolean[1];
        final java.util.concurrent.CountDownLatch done = new java.util.concurrent.CountDownLatch(1);
        new android.os.Handler(vizThread.getLooper()).post(new Runnable() {
            public void run() { ok[0] = createVisualizer(); done.countDown(); }
        });
        try { done.await(3, java.util.concurrent.TimeUnit.SECONDS); } catch (InterruptedException ignored) { }
        if (!ok[0]) stopVisualizer();
        return ok[0];
    }

    private boolean createVisualizer() {
        try {
            viz = new Visualizer(0);
            viz.setEnabled(false);
            int[] range = Visualizer.getCaptureSizeRange();
            viz.setCaptureSize(Math.min(1024, range[1]));
            viz.setDataCaptureListener(new Visualizer.OnDataCaptureListener() {
                public void onWaveFormDataCapture(Visualizer v, byte[] wave, int rate) { }
                public void onFftDataCapture(Visualizer v, byte[] fft, int rate) { fromVisualizer(fft, rate); }
            }, Visualizer.getMaxCaptureRate(), false, true);
            viz.setEnabled(true);
            running = true;
            source = "visualizer";
            startedAt = System.currentTimeMillis();
            lastSound = 0;
            status = "listening";
            return true;
        } catch (Throwable t) {
            running = false;
            source = "none";
            status = t.getClass().getSimpleName() + (t.getMessage() == null ? "" : ": " + t.getMessage());
            return false;
        }
    }

    void stopVisualizer() {
        if (viz != null) {
            try { viz.setEnabled(false); viz.release(); } catch (Throwable ignored) { }
            viz = null;
        }
        if (vizThread != null) { vizThread.quit(); vizThread = null; }
        if ("visualizer".equals(source)) { running = false; source = "none"; }
    }

    // CaptureService calls these.
    void captureStarted() {
        stopVisualizer();
        running = true;
        source = "capture";
        startedAt = System.currentTimeMillis();
        lastSound = 0;
        status = "capturing playback";
    }

    void captureStopped(String why) {
        if ("capture".equals(source)) { running = false; source = "none"; }
        status = why;
    }

    void stopAll() {
        stopVisualizer();
        running = false;
        source = "none";
    }

    // Visualizer FFT layout: DC value, Nyquist value, then a real and imaginary byte per bin.
    private void fromVisualizer(byte[] fft, int rateMilliHz) {
        int n = fft.length / 2;
        if (n < 8) return;
        float[] mag = new float[n];
        for (int k = 1; k < n; k++) mag[k] = (float) Math.hypot(fft[2 * k], fft[2 * k + 1]);
        analyse(mag, rateMilliHz / 1000f / 2f / n);
    }

    // Plain PCM from playback capture. Stereo 16 bit is mixed down, windowed and transformed.
    private final double[] re = new double[1024], im = new double[1024];

    // The last 1024 samples of each channel as unsigned bytes centred on 128, which is what
    // the MilkDrop style (Butterchurn) wants. Stays flat at 128 when nothing is captured.
    final byte[] waveL = new byte[1024], waveR = new byte[1024];
    volatile float beatPower;  // 0 to 1, how hard the last beat hit compared with the recent loudest bass
    volatile float level;      // 0 to 1, loudness of the last block
    private float peakHold = 8000;
    {
        java.util.Arrays.fill(waveL, (byte) 128);
        java.util.Arrays.fill(waveR, (byte) 128);
    }

    void fromPcm(short[] pcm, int frames, int channels, int rate) {
        if (frames < 1024) return;
        // Loudness of this block, and a slow automatic gain so the picture reacts the same
        // whether the TV volume is low or high (capture is taken before the volume knob).
        int peakNow = 1;
        double sq = 0;
        for (int i = 0; i < 1024; i++) {
            int l = pcm[i * channels];
            int a = Math.abs(l);
            if (a > peakNow) peakNow = a;
            sq += (double) l * l;
        }
        level = (float) Math.sqrt(sq / 1024) / 32768f;
        peakHold = Math.max(peakNow, peakHold * 0.9995f);
        float gain = Math.max(1f, Math.min(24f, 0.75f * 32768f / peakHold));
        synchronized (waveL) {
            for (int i = 0; i < 1024; i++) {
                float l = pcm[i * channels] * gain, r = (channels > 1 ? pcm[i * channels + 1] : pcm[i * channels]) * gain;
                waveL[i] = (byte) (128 + Math.max(-128, Math.min(127, (int) l >> 8)));
                waveR[i] = (byte) (128 + Math.max(-128, Math.min(127, (int) r >> 8)));
            }
        }
        for (int i = 0; i < 1024; i++) {
            double s = 0;
            for (int c = 0; c < channels; c++) s += pcm[i * channels + c];
            s /= channels * 32768.0;
            double w = 0.5 - 0.5 * Math.cos(2 * Math.PI * i / 1023.0);
            re[i] = s * w;
            im[i] = 0;
        }
        fft(re, im);
        float[] mag = new float[512];
        // Scaled so a full scale sine lands near the Visualizer's 127.
        for (int k = 1; k < 512; k++) mag[k] = (float) (Math.hypot(re[k], im[k]) / 256.0 * 127.0);
        analyse(mag, rate / 1024f);
    }

    static void fft(double[] re, double[] im) {
        int n = re.length;
        for (int i = 1, j = 0; i < n; i++) {
            int bit = n >> 1;
            for (; (j & bit) != 0; bit >>= 1) j ^= bit;
            j ^= bit;
            if (i < j) {
                double t = re[i]; re[i] = re[j]; re[j] = t;
                t = im[i]; im[i] = im[j]; im[j] = t;
            }
        }
        for (int len = 2; len <= n; len <<= 1) {
            double ang = -2 * Math.PI / len;
            double wr = Math.cos(ang), wi = Math.sin(ang);
            for (int i = 0; i < n; i += len) {
                double cr = 1, ci = 0;
                for (int k = 0; k < len / 2; k++) {
                    int a = i + k, b = i + k + len / 2;
                    double tr = re[b] * cr - im[b] * ci, ti = re[b] * ci + im[b] * cr;
                    re[b] = re[a] - tr; im[b] = im[a] - ti;
                    re[a] += tr; im[a] += ti;
                    double nr = cr * wr - ci * wi;
                    ci = cr * wi + ci * wr;
                    cr = nr;
                }
            }
        }
    }

    // mag[k] is the magnitude of bin k, hz is the width of a bin.
    private void analyse(float[] mag, float hz) {
        float b = 0, m = 0, h = 0, total = 0;
        float[] raw = new float[BANDS];
        for (int k = 1; k < mag.length; k++) {
            float f = k * hz, v = mag[k];
            total += v;
            if (f < 150) b += v; else if (f < 2000) m += v; else if (f < 9000) h += v;
            if (f > 40 && f < 12000) {
                int band = (int) (Math.log(f / 40f) / Math.log(12000f / 40f) * BANDS);
                if (band >= 0 && band < BANDS) raw[band] = Math.max(raw[band], v);
            }
        }
        long now = System.currentTimeMillis();
        if (total > 2f) lastSound = now;
        peakBass = Math.max(b, peakBass * 0.995f);
        peakMid = Math.max(m, peakMid * 0.995f);
        peakHigh = Math.max(h, peakHigh * 0.995f);
        float nb = b / Math.max(peakBass, 1f);
        bass = nb; mid = m / Math.max(peakMid, 1f); high = h / Math.max(peakHigh, 1f);
        for (int i = 0; i < BANDS; i++) bands[i] = Math.min(1f, raw[i] / 90f);
        float avg = 0;
        for (float v : history) avg += v;
        avg /= history.length;
        history[hi++ % history.length] = nb;
        // A beat is a clear jump in bass, and the bass must dominate the spectrum so cymbals and noise do not count.
        if (total > 2f && nb > 0.5f && nb > avg * 1.7f && b > total * 0.35f && now - beatAt > 280) { beatAt = now; beats++; beatPower = Math.min(1f, nb); }
    }
}
