package com.fireframe.home;

import java.util.Locale;

// The small text helpers of the movie screens and the download card. Plain Java, so they are tested.
final class MovieMath {
    private MovieMath() {}

    // Radarr's time left, "HH:MM:SS" or "D.HH:MM:SS", as words: "12 MIN LEFT", "1H 05M LEFT", "AN INSTANT LEFT".
    static String eta(String t) {
        if (t == null || t.isEmpty()) return "";
        try {
            int days = 0;
            String hms = t;
            int dot = t.indexOf('.');
            int colon = t.indexOf(':');
            if (dot >= 0 && dot < colon) { days = Integer.parseInt(t.substring(0, dot)); hms = t.substring(dot + 1); }
            String[] p = hms.split(":");
            int h = Integer.parseInt(p[0]) + days * 24, m = Integer.parseInt(p[1]), s = p.length > 2 ? (int) Double.parseDouble(p[2]) : 0;
            if (h > 0) return h + "H " + (m < 10 ? "0" : "") + m + "M LEFT";
            if (m > 0) return m + " MIN LEFT";
            return s > 5 ? s + " SEC LEFT" : "ALMOST DONE";
        } catch (Exception e) {
            return "";
        }
    }

    static String gb(long bytes) {
        if (bytes <= 0) return "0 GB";
        double g = bytes / 1073741824.0;
        if (g >= 1) return String.format(Locale.US, "%.1f GB", g);
        return String.format(Locale.US, "%d MB", Math.round(bytes / 1048576.0));
    }

    static String runtime(int minutes) {
        if (minutes <= 0) return "";
        return minutes >= 60 ? (minutes / 60) + "H " + (minutes % 60 < 10 ? "0" : "") + (minutes % 60) + "M" : minutes + "M";
    }

    static int percent(float progress) {
        return Math.max(0, Math.min(100, Math.round(progress * 100)));
    }

    // "https://tv.example.com/" and "tv.example.com" both become "https://tv.example.com".
    static String baseUrl(String u) {
        if (u == null) return "";
        u = u.trim();
        while (u.endsWith("/")) u = u.substring(0, u.length() - 1);
        if (u.isEmpty()) return "";
        if (!u.startsWith("http://") && !u.startsWith("https://")) u = "https://" + u;
        return u;
    }

    // The text on a card's eyebrow while it downloads, for example "DOWNLOADING  1080P  ES+EN".
    static String eyebrow(String state, String quality, boolean dual) {
        String head;
        switch (state == null ? "" : state) {
            case "searching": return "LOOKING FOR A GOOD COPY";
            case "queued": head = "WAITING IN LINE"; break;
            case "paused": head = "PAUSED"; break;
            case "importing": head = "ALMOST READY"; break;
            case "problem": head = "A PROBLEM, TRYING AGAIN"; break;
            case "done": return "READY TO WATCH";
            default: head = "DOWNLOADING";
        }
        String q = quality == null ? "" : quality.toUpperCase(Locale.US).replace("BLURAY-", "").replace("WEBDL-", "").replace("WEB ", "");
        StringBuilder b = new StringBuilder(head);
        if (!q.isEmpty()) b.append("   ").append(q);
        if (dual) b.append("   ES+EN");
        return b.toString();
    }
}
