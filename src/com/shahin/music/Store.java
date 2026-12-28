package com.shahin.music;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** All persistent user data: favourites, playlists, history, counts, stats. */
public class Store {
    private final SharedPreferences p;
    public Store(Context c) { p = c.getSharedPreferences("shahin_music", Context.MODE_PRIVATE); }

    private JSONArray arr(String key) {
        try { return new JSONArray(p.getString(key, "[]")); } catch (Exception e) { return new JSONArray(); }
    }
    private JSONObject obj(String key) {
        try { return new JSONObject(p.getString(key, "{}")); } catch (Exception e) { return new JSONObject(); }
    }
    private void put(String key, Object v) { p.edit().putString(key, v.toString()).apply(); }

    public List<Long> idList(String key) {
        List<Long> out = new ArrayList<>(); JSONArray a = arr(key);
        for (int i = 0; i < a.length(); i++) out.add(a.optLong(i));
        return out;
    }
    public void saveIdList(String key, List<Long> ids) {
        JSONArray a = new JSONArray(); for (Long id : ids) a.put(id); put(key, a);
    }
    // favourites
    public Set<Long> favourites() { return new LinkedHashSet<>(idList("fav")); }
    public boolean isFav(long id) { return favourites().contains(id); }
    public void toggleFav(long id) {
        List<Long> l = idList("fav");
        if (l.contains(id)) l.remove(Long.valueOf(id)); else l.add(0, id);
        saveIdList("fav", l);
    }
    // history
    public List<Long> history() { return idList("history"); }
    public void addHistory(long id) {
        List<Long> l = idList("history"); l.remove(Long.valueOf(id)); l.add(0, id);
        while (l.size() > 100) l.remove(l.size() - 1);
        saveIdList("history", l);
    }
    // counts / explored / listened
    public int playCount(long id) { return obj("counts").optInt(String.valueOf(id), 0); }
    public void incPlay(long id) {
        JSONObject o = obj("counts");
        try { o.put(String.valueOf(id), o.optInt(String.valueOf(id), 0) + 1); } catch (Exception ignored) {}
        put("counts", o);
        List<Long> ex = idList("explored");
        if (!ex.contains(id)) { ex.add(id); saveIdList("explored", ex); }
    }
    public int totalPlays() {
        JSONObject o = obj("counts"); int t = 0;
        java.util.Iterator<String> it = o.keys();
        while (it.hasNext()) t += o.optInt(it.next(), 0);
        return t;
    }
    public int exploredCount() { return idList("explored").size(); }
    public long listenedSec() { return p.getLong("listened", 0); }
    public void addListened(long sec) { p.edit().putLong("listened", listenedSec() + sec).apply(); }
    // playlists
    public List<String> playlistNames() {
        List<String> out = new ArrayList<>(); JSONArray a = arr("pl_names");
        for (int i = 0; i < a.length(); i++) out.add(a.optString(i));
        return out;
    }
    public boolean createPlaylist(String name) {
        List<String> names = playlistNames();
        if (names.contains(name)) return false;
        names.add(name);
        JSONArray a = new JSONArray(); for (String n : names) a.put(n); put("pl_names", a);
        JSONObject o = obj("playlists");
        try { o.put(name, new JSONArray()); } catch (Exception ignored) {}
        put("playlists", o); return true;
    }
    public void deletePlaylist(String name) {
        List<String> names = playlistNames(); names.remove(name);
        JSONArray a = new JSONArray(); for (String n : names) a.put(n); put("pl_names", a);
        JSONObject o = obj("playlists"); o.remove(name); put("playlists", o);
    }
    public List<Long> playlistSongs(String name) {
        List<Long> out = new ArrayList<>();
        JSONArray a = obj("playlists").optJSONArray(name);
        if (a != null) for (int i = 0; i < a.length(); i++) out.add(a.optLong(i));
        return out;
    }
    public void setPlaylistSongs(String name, List<Long> ids) {
        JSONObject o = obj("playlists"); JSONArray a = new JSONArray();
        for (Long id : ids) a.put(id);
        try { o.put(name, a); } catch (Exception ignored) {}
        put("playlists", o);
    }
    public void addToPlaylist(String name, long id) {
        List<Long> l = playlistSongs(name);
        if (!l.contains(id)) { l.add(id); setPlaylistSongs(name, l); }
    }
    // settings / state
    public int accent() { return p.getInt("accent", 0); }
    public void setAccent(int i) { p.edit().putInt("accent", i).apply(); }
    public boolean lightMode() { return p.getBoolean("lightMode", false); }
    /** v7 variants: 4 Liquid Glass Light (default), 5 Liquid Glass Dark,
     *  6 Midnight Violet, 7 Ocean Blue. Older values migrate to nearest. */
    public int mode() {
        int m = p.getInt("modeV6", 4);
        if (m < 4) m = (m == 0 || m == 1) ? 4 : 5;
        return Math.max(4, Math.min(m, 7));
    }
    public void setMode(int m) {
        if (m < 4) m = (m == 0 || m == 1) ? 4 : 5;
        m = Math.max(4, Math.min(m, 7));
        p.edit().putInt("modeV6", m).putBoolean("lightMode", m == 4).apply();
    }
    /** UI language; English is the default regardless of system locale. */
    public String language() { return p.getString("language", "en"); }
    public void setLanguage(String code) { p.edit().putString("language", code).apply(); }
    public void setLightMode(boolean b) { p.edit().putBoolean("lightMode", b).apply(); }
    public int preset() { return p.getInt("preset", 0); }
    public void setPreset(int i) { p.edit().putInt("preset", i).apply(); }
    public boolean showStats() { return p.getBoolean("showStats", true); }
    public void setShowStats(boolean b) { p.edit().putBoolean("showStats", b).apply(); }
    public boolean shuffle() { return p.getBoolean("shuffle", false); }
    public void setShuffle(boolean b) { p.edit().putBoolean("shuffle", b).apply(); }
    public int repeat() { return p.getInt("repeat", 0); } // 0 off 1 all 2 one
    public void setRepeat(int r) { p.edit().putInt("repeat", r).apply(); }
    public long lastId() { return p.getLong("lastId", -1); }
    public int lastPos() { return p.getInt("lastPos", 0); }
    public void saveLast(long id, int pos) { p.edit().putLong("lastId", id).putInt("lastPos", pos).apply(); }

    // equalizer / audio (v2)
    public boolean eqEnabled() { return p.getBoolean("eqEnabled", true); }
    public void setEqEnabled(boolean b) { p.edit().putBoolean("eqEnabled", b).apply(); }
    public String eqPreset() { return p.getString("eqPreset", "Flat"); }
    public void setEqPreset(String s) { p.edit().putString("eqPreset", s).apply(); }
    /** 5 logical band levels in dB (-12..+12). */
    public float[] eqBands() {
        float[] out = new float[5];
        JSONArray a = arr("eqBands");
        for (int i = 0; i < 5 && i < a.length(); i++) out[i] = (float) a.optDouble(i, 0);
        return out;
    }
    public void setEqBands(float[] bands) {
        JSONArray a = new JSONArray();
        for (float b : bands) { try { a.put((double) b); } catch (Exception ignored) {} }
        put("eqBands", a);
    }
    public int bass() { return p.getInt("bass", 0); }        // 0..1000
    public void setBass(int v) { p.edit().putInt("bass", v).apply(); }
    public int virtualizer() { return p.getInt("virtualizer", 0); } // 0..1000
    public void setVirtualizer(int v) { p.edit().putInt("virtualizer", v).apply(); }
    public float speed() { return p.getFloat("speed", 1f); }
    public void setSpeed(float v) { p.edit().putFloat("speed", v).apply(); }
    public float pitch() { return p.getFloat("pitch", 1f); }
    public void setPitch(float v) { p.edit().putFloat("pitch", v).apply(); }
    public void resetSettings() {
        p.edit().remove("lightMode").remove("modeV6").remove("modeV5").remove("modeV4").remove("language").remove("preset").remove("showStats")
                .remove("shuffle").remove("repeat").remove("eqEnabled")
                .remove("eqPreset").remove("eqBands").remove("bass")
                .remove("virtualizer").remove("speed").remove("pitch").apply();
    }

    public String exportJson() {
        JSONObject o = new JSONObject();
        try {
            o.put("app", "Duo Music"); o.put("version", 6);
            o.put("fav", arr("fav")); o.put("history", arr("history"));
            o.put("counts", obj("counts")); o.put("explored", arr("explored"));
            o.put("listened", listenedSec());
            o.put("pl_names", arr("pl_names")); o.put("playlists", obj("playlists"));
            o.put("eqEnabled", eqEnabled()); o.put("eqPreset", eqPreset());
            o.put("eqBands", arr("eqBands")); o.put("bass", bass());
            o.put("virtualizer", virtualizer());
            o.put("speed", (double) speed()); o.put("pitch", (double) pitch());
        } catch (Exception ignored) {}
        return o.toString();
    }
    public boolean importJson(String s) {
        try {
            JSONObject o = new JSONObject(s);
            if (!o.has("playlists") && !o.has("fav")) return false;
            SharedPreferences.Editor e = p.edit();
            if (o.has("fav")) e.putString("fav", o.getJSONArray("fav").toString());
            if (o.has("history")) e.putString("history", o.getJSONArray("history").toString());
            if (o.has("counts")) e.putString("counts", o.getJSONObject("counts").toString());
            if (o.has("explored")) e.putString("explored", o.getJSONArray("explored").toString());
            if (o.has("listened")) e.putLong("listened", o.optLong("listened", 0));
            if (o.has("pl_names")) e.putString("pl_names", o.getJSONArray("pl_names").toString());
            if (o.has("playlists")) e.putString("playlists", o.getJSONObject("playlists").toString());
            if (o.has("eqEnabled")) e.putBoolean("eqEnabled", o.optBoolean("eqEnabled", true));
            if (o.has("eqPreset")) e.putString("eqPreset", o.optString("eqPreset", "Flat"));
            if (o.has("eqBands")) e.putString("eqBands", o.getJSONArray("eqBands").toString());
            if (o.has("bass")) e.putInt("bass", o.optInt("bass", 0));
            if (o.has("virtualizer")) e.putInt("virtualizer", o.optInt("virtualizer", 0));
            if (o.has("speed")) e.putFloat("speed", (float) o.optDouble("speed", 1));
            if (o.has("pitch")) e.putFloat("pitch", (float) o.optDouble("pitch", 1));
            e.apply(); return true;
        } catch (Exception ex) { return false; }
    }
}
