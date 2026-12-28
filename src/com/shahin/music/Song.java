package com.shahin.music;

import android.net.Uri;

public class Song {
    public long id;
    public String title, artist, album, folder, path;
    public long albumId, duration, dateAdded;
    public Uri uri;

    public Song(long id, String title, String artist, String album, long albumId,
                long duration, long dateAdded, String path, Uri uri) {
        this.id = id; this.title = title; this.artist = artist; this.album = album;
        this.albumId = albumId; this.duration = duration; this.dateAdded = dateAdded;
        this.path = path == null ? "" : path; this.uri = uri;
        this.folder = folderOf(this.path);
    }
    public static String folderOf(String p) {
        if (p == null || p.isEmpty()) return "Music";
        int slash = p.lastIndexOf('/');
        if (slash <= 0) return "Music";
        String dir = p.substring(0, slash);
        int s2 = dir.lastIndexOf('/');
        String name = s2 >= 0 ? dir.substring(s2 + 1) : dir;
        return name.isEmpty() ? "Music" : name;
    }
    public static String fmt(long ms) {
        if (ms < 0) ms = 0;
        long s = ms / 1000, h = s / 3600, m = (s % 3600) / 60, sec = s % 60;
        if (h > 0) return h + ":" + String.format("%02d:%02d", m, sec);
        return String.format("%02d:%02d", m, sec);
    }
}
