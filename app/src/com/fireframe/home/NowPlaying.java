package com.fireframe.home;

import android.content.ComponentName;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.net.Uri;
import java.io.InputStream;
import java.util.List;

// What is playing right now, read from Android's media sessions. Spotify publishes its track
// and cover art there, and so do most other players. Polled once or twice a second.
// This does not touch the Spotify Web API, whose audio analysis endpoints Spotify closed
// to new apps in November 2024.
final class NowPlaying {
    volatile String title = "", artist = "", app = "";
    volatile boolean playing, access = true, found;
    volatile Bitmap art;
    volatile int[] colors = Palette.FALLBACK.clone();
    volatile long changedAt;
    private final Context ctx;
    private String lastKey = "";
    private boolean weak;

    NowPlaying(Context ctx) { this.ctx = ctx.getApplicationContext(); }

    void poll() {
        try {
            MediaSessionManager m = (MediaSessionManager) ctx.getSystemService(Context.MEDIA_SESSION_SERVICE);
            List<MediaController> list = m.getActiveSessions(new ComponentName(ctx, PartyListener.class));
            access = true;
            MediaController pick = null;
            for (MediaController c : list) if (isPlaying(c)) { pick = c; break; }
            if (pick == null) for (MediaController c : list) if (c.getPackageName().startsWith("com.spotify")) { pick = c; break; }
            if (pick == null && !list.isEmpty()) pick = list.get(0);
            if (pick == null) { found = false; playing = false; return; }
            found = true;
            playing = isPlaying(pick);
            app = pick.getPackageName();
            MediaMetadata md = pick.getMetadata();
            if (md == null) return;
            String t = str(md.getString(MediaMetadata.METADATA_KEY_TITLE));
            String a = str(md.getString(MediaMetadata.METADATA_KEY_ARTIST));
            if (a.length() == 0) a = str(md.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST));
            String key = t + "|" + a;
            if (key.equals(lastKey) && art != null && !weak) return;
            Bitmap bmp = md.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);
            if (bmp == null) bmp = md.getBitmap(MediaMetadata.METADATA_KEY_ART);
            if (bmp == null) bmp = fromUri(md.getString(MediaMetadata.METADATA_KEY_ALBUM_ART_URI));
            if (bmp == null) bmp = fromUri(md.getString(MediaMetadata.METADATA_KEY_ART_URI));
            // Spotify first shows its own logo as the icon and swaps in the cover a moment later,
            // so the icon only counts as a stopgap and is looked at again on the next poll.
            weak = false;
            if (bmp == null) { bmp = md.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON); weak = bmp != null; }
            if (!key.equals(lastKey)) changedAt = System.currentTimeMillis();
            lastKey = key;
            title = t; artist = a; art = bmp;
            colors = Palette.from(bmp);
        } catch (SecurityException e) {
            access = false; found = false; playing = false;
        } catch (RuntimeException e) {
            found = false;
        }
    }

    private static boolean isPlaying(MediaController c) {
        PlaybackState s = c.getPlaybackState();
        return s != null && s.getState() == PlaybackState.STATE_PLAYING;
    }

    private static String str(String s) { return s == null ? "" : s; }

    private Bitmap fromUri(String uri) {
        if (uri == null || uri.length() == 0) return null;
        InputStream in = null;
        try {
            in = ctx.getContentResolver().openInputStream(Uri.parse(uri));
            return in == null ? null : BitmapFactory.decodeStream(in);
        } catch (Exception e) {
            return null;
        } finally {
            if (in != null) try { in.close(); } catch (Exception ignored) { }
        }
    }
}
