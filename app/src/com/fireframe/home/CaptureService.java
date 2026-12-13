package com.fireframe.home;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioPlaybackCaptureConfiguration;
import android.media.AudioRecord;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.os.Build;
import android.os.IBinder;

// Listens to what the TV is playing through Android 10's playback capture, so Party mode can
// follow the beat on Fire OS 8 where the older Visualizer gets silence. The user confirms
// once with the remote when Party mode opens. Players can opt out of being captured, and
// then BeatDetector simply sees silence and the party screen falls back to a calm glow.
public class CaptureService extends Service {
    static final String EXTRA_CODE = "code", EXTRA_DATA = "data";
    private volatile boolean run;
    private MediaProjection projection;
    private AudioRecord rec;
    private Thread worker;

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public int onStartCommand(Intent intent, int flags, int id) {
        if (intent == null || intent.getParcelableExtra(EXTRA_DATA) == null) { stopSelf(); return START_NOT_STICKY; }
        if (Build.VERSION.SDK_INT < 29) { stopSelf(); return START_NOT_STICKY; }
        startForeground(41, notification());
        try {
            MediaProjectionManager m = (MediaProjectionManager) getSystemService(Context.MEDIA_PROJECTION_SERVICE);
            projection = m.getMediaProjection(intent.getIntExtra(EXTRA_CODE, 0), (Intent) intent.getParcelableExtra(EXTRA_DATA));
            AudioPlaybackCaptureConfiguration cfg = new AudioPlaybackCaptureConfiguration.Builder(projection)
                .addMatchingUsage(AudioAttributes.USAGE_MEDIA)
                .addMatchingUsage(AudioAttributes.USAGE_GAME)
                .addMatchingUsage(AudioAttributes.USAGE_UNKNOWN)
                .build();
            AudioFormat fmt = new AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(44100).setChannelMask(AudioFormat.CHANNEL_IN_STEREO).build();
            rec = new AudioRecord.Builder().setAudioPlaybackCaptureConfig(cfg).setAudioFormat(fmt)
                .setBufferSizeInBytes(1 << 16).build();
            rec.startRecording();
        } catch (Throwable t) {
            BeatDetector.get().captureStopped("capture failed: " + t.getClass().getSimpleName());
            stopSelf();
            return START_NOT_STICKY;
        }
        BeatDetector.get().captureStarted();
        run = true;
        worker = new Thread(new Runnable() { public void run() { loop(); } }, "capture");
        worker.setDaemon(true);
        worker.start();
        return START_NOT_STICKY;
    }

    private void loop() {
        short[] buf = new short[1024 * 2];
        BeatDetector bd = BeatDetector.get();
        while (run) {
            int n = rec.read(buf, 0, buf.length);
            if (n <= 0) { if (n < 0) break; continue; }
            bd.fromPcm(buf, n / 2, 2, 44100);
        }
        bd.captureStopped("capture ended");
    }

    private Notification notification() {
        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            nm.createNotificationChannel(new NotificationChannel("party", "Party mode", NotificationManager.IMPORTANCE_LOW));
            b = new Notification.Builder(this, "party");
        } else b = new Notification.Builder(this);
        return b.setContentTitle("Party mode is listening").setSmallIcon(android.R.drawable.ic_media_play).build();
    }

    @Override public void onDestroy() {
        run = false;
        if (rec != null) try { rec.stop(); rec.release(); } catch (Throwable ignored) { }
        if (projection != null) try { projection.stop(); } catch (Throwable ignored) { }
        BeatDetector.get().captureStopped("stopped");
    }
}
