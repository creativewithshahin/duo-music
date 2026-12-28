package com.shahin.music;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ContentUris;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    static final int HOME = 0, EXPLORE = 1, LIBRARY = 2, PREMIUM = 3,
            DETAIL = 5, SETTINGS = 6, THEMES = 7;
    int libTab = 0; // 0 playlists 1 songs 2 albums 3 artists
    Store store;
    List<Song> songs = new ArrayList<>();
    Map<Long, Song> byId = new HashMap<>();
    int screen = HOME, lastTab = HOME;
    boolean sortAsc = true, gridAlbums = true, gridArtists = true, gridPlaylists = true;
    String detailTitle = "", detailPlaylist = null;
    List<Song> detailSongs = new ArrayList<>();
    Runnable detailExtraAction = null;
    String detailExtraLabel = null;

    FrameLayout root, contentFrame, drawerWrap, nowPlayingWrap, searchWrap, permWrap, eqWrap, aboutWrap;
    LinearLayout miniPlayer, bottomNav, drawerPanel;
    View miniProgress;
    IconView miniPlayIcon;
    TextView miniTitle, miniArtist;
    // now playing refs
    SeekBar npSeek; TextView npPos, npDur, npTitle, npArtist;
    FrameLayout npRing;
    IconView npPlayIcon, npFavIcon, npShuffleIcon, npRepeatIcon;
    TextView npRepeatBadge;
    boolean npSeeking = false;

    final Handler handler = new Handler(Looper.getMainLooper());
    final ExecutorService artPool = Executors.newFixedThreadPool(3);
    final Map<Long, Bitmap> artCache = new HashMap<>();
    final Set<Long> artLoading = new HashSet<>();

    int accent() { return Ui.ACCENT; }
    int dp(float v) { return Ui.dp(this, v); }
    LinearLayout.LayoutParams lp(int w, int h) { return new LinearLayout.LayoutParams(w, h); }
    LinearLayout.LayoutParams lpM(int w, int h, int l, int t, int r, int b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.setMargins(dp(l), dp(t), dp(r), dp(b)); return p;
    }
    void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }
    String t(String english) { return I18n.t(english); }
    void ripple(View v) {
        TypedValue tv = new TypedValue();
        getTheme().resolveAttribute(android.R.attr.selectableItemBackground, tv, true);
        v.setForeground(getDrawable(tv.resourceId));
    }

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        store = new Store(this);
        I18n.set(store.language());
        Ui.applyMode(store.mode(), store.preset());
        applyWindowColors();
        startService(new Intent(this, PlayerService.class));
        PlayerService.listener = () -> handler.post(() -> { refreshMini(); refreshNowPlaying(); });
        buildRoot();
        if (hasPermission()) { loadLibrary(); render(); restoreLast(); }
        else showPermission();
        if (saved == null) showSplash();
        if (Build.VERSION.SDK_INT >= 33 &&
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 44);
        }
        handler.postDelayed(uiTicker, 500);
    }
    @Override protected void onDestroy() {
        handler.removeCallbacks(uiTicker);
        if (PlayerService.listener != null) PlayerService.listener = null;
        super.onDestroy();
    }
    final Runnable uiTicker = new Runnable() {
        @Override public void run() {
            updateProgress();
            handler.postDelayed(this, 500);
        }
    };

    boolean hasPermission() {
        String perm = Build.VERSION.SDK_INT >= 33
                ? Manifest.permission.READ_MEDIA_AUDIO : Manifest.permission.READ_EXTERNAL_STORAGE;
        return checkSelfPermission(perm) == PackageManager.PERMISSION_GRANTED;
    }
    void requestAudioPermission() {
        String perm = Build.VERSION.SDK_INT >= 33
                ? Manifest.permission.READ_MEDIA_AUDIO : Manifest.permission.READ_EXTERNAL_STORAGE;
        requestPermissions(new String[]{perm}, 42);
    }
    @Override public void onRequestPermissionsResult(int code, String[] perms, int[] results) {
        super.onRequestPermissionsResult(code, perms, results);
        if (code == 42 && hasPermission()) {
            if (permWrap != null) permWrap.setVisibility(View.GONE);
            loadLibrary(); render(); restoreLast();
        }
    }
    void showPermission() {
        permWrap = new FrameLayout(this);
        permWrap.addView(new Ui.AmbientBg(this), new FrameLayout.LayoutParams(-1, -1));
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setPadding(dp(32), dp(80), dp(32), dp(32));
        col.addView(logoView(112));
        TextView t = Ui.text(this, t("Duo Music"), 27, Ui.HEAD, true);
        t.setGravity(Gravity.CENTER);
        col.addView(t, lpM(-2, -2, 0, 18, 0, 10));
        TextView d = Ui.text(this,
                "Duo Music needs permission to show the songs on your phone.\nAllow it and your music will list itself automatically.",
                16, Ui.HEAD_MUTED, false);
        d.setGravity(Gravity.CENTER); d.setLineSpacing(dp(4), 1f);
        col.addView(d, lpM(-1, -2, 0, 0, 0, 28));
        TextView btn = Ui.text(this, t("Allow permission"), 17, Ui.ON_ACCENT, true);
        btn.setGravity(Gravity.CENTER);
        btn.setBackground(Ui.accentGlass(this, 26)); Ui.elevate(btn, 6);
        btn.setPadding(dp(36), dp(16), dp(36), dp(16));
        btn.setOnClickListener(v -> requestAudioPermission());
        col.addView(btn, lp(-2, -2));
        permWrap.addView(col, new FrameLayout.LayoutParams(-1, -1));
        root.addView(permWrap, new FrameLayout.LayoutParams(-1, -1));
    }

    void loadLibrary() {
        songs.clear(); byId.clear();
        Uri uri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;
        String[] proj = {MediaStore.Audio.Media._ID, MediaStore.Audio.Media.TITLE,
                MediaStore.Audio.Media.ARTIST, MediaStore.Audio.Media.ALBUM,
                MediaStore.Audio.Media.ALBUM_ID, MediaStore.Audio.Media.DURATION,
                MediaStore.Audio.Media.DATE_ADDED, MediaStore.Audio.Media.DATA};
        try (Cursor c = getContentResolver().query(uri, proj,
                MediaStore.Audio.Media.DURATION + " >= 3000", null,
                MediaStore.Audio.Media.TITLE + " ASC")) {
            if (c != null) while (c.moveToNext()) {
                long id = c.getLong(0);
                String title = c.getString(1);
                String artist = c.getString(2);
                String album = c.getString(3);
                String path = c.getString(7);
                if (path != null && (path.contains("/Ringtones/") || path.contains("/Notifications/")
                        || path.contains("/Alarms/"))) continue;
                if (title == null || title.trim().isEmpty()) title = "Unknown";
                if (artist == null || artist.equals("<unknown>") || artist.trim().isEmpty())
                    artist = "Unknown Artist";
                if (album == null || album.equals("<unknown>") || album.trim().isEmpty())
                    album = Song.folderOf(path);
                Song s = new Song(id, title, artist, album, c.getLong(4), c.getLong(5),
                        c.getLong(6), path, ContentUris.withAppendedId(uri, id));
                songs.add(s); byId.put(id, s);
            }
        } catch (Exception ignored) {}
    }
    void restoreLast() {
        Song s = byId.get(store.lastId());
        if (s != null && PlayerService.instance == null) {
            handler.postDelayed(this::restoreLast, 400);
            return;
        }
        if (s != null) PlayerService.instance.restore(s, store.lastPos());
        refreshMini();
    }
    List<Song> songsOf(List<Long> ids) {
        List<Song> out = new ArrayList<>();
        for (Long id : ids) { Song s = byId.get(id); if (s != null) out.add(s); }
        return out;
    }
    Map<String, List<Song>> grouped(boolean byAlbum) {
        Map<String, List<Song>> map = new LinkedHashMap<>();
        for (Song s : songs) {
            String key = byAlbum ? s.album : s.artist;
            if (!map.containsKey(key)) map.put(key, new ArrayList<>());
            map.get(key).add(s);
        }
        return map;
    }
    Map<String, List<Song>> folders() {
        Map<String, List<Song>> map = new LinkedHashMap<>();
        for (Song s : songs) {
            if (!map.containsKey(s.folder)) map.put(s.folder, new ArrayList<>());
            map.get(s.folder).add(s);
        }
        return map;
    }

    void applyWindowColors() {
        getWindow().setStatusBarColor(Ui.MODE == 4 ? 0xFFECEEF3 : Ui.MODE == 0 ? 0xFFC9F2DC : Ui.MODE == 3 || Ui.MODE == 5 ? 0xFF0B0B10 : Ui.BG);
        getWindow().setNavigationBarColor(Ui.MODE == 4 ? 0xFFDDE0E8 : Ui.MODE == 0 ? 0xFF8FE0BC : Ui.MODE == 3 || Ui.MODE == 5 ? 0xFF0A0709 : Ui.BG);
        int flags = getWindow().getDecorView().getSystemUiVisibility();
        if (Ui.MODE == 0 || Ui.MODE == 1 || Ui.MODE == 4) flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        else flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        getWindow().getDecorView().setSystemUiVisibility(flags);
    }
    void refreshChrome() {
        applyWindowColors();
        root.setBackgroundColor(Ui.BG);
        root.removeViewAt(0);
        root.addView(new Ui.AmbientBg(this), 0, new FrameLayout.LayoutParams(-1, -1));
        if (eqWrap != null) { root.removeView(eqWrap); eqWrap = null; }
        if (aboutWrap != null) { root.removeView(aboutWrap); aboutWrap = null; }
        if (nowPlayingWrap != null) { root.removeView(nowPlayingWrap); nowPlayingWrap = null; }
        if (searchWrap != null) { root.removeView(searchWrap); searchWrap = null; }
        if (allTracksWrap != null) { root.removeView(allTracksWrap); allTracksWrap = null; }
        if (lyricsWrap != null) { root.removeView(lyricsWrap); lyricsWrap = null; }
        buildDrawer();
        render();
    }
    void setMode(int mode) {
        store.setMode(mode);
        Ui.applyMode(mode, store.preset());
        refreshChrome();
    }
    String variantName(int mode) {
        switch (mode) {
            case 5: return "Liquid Glass Dark";
            case 6: return "Midnight Violet";
            case 7: return "Ocean Blue";
            default: return "Liquid Glass Light";
        }
    }
    void setThemeMode(boolean light) { setMode(light ? 4 : 5); }
    void setPreset(int i) {
        store.setPreset(i);
        Ui.applyMode(store.mode(), i);
        refreshChrome();
    }
    ImageView logoView(int sizeDp) {
        ImageView iv = new ImageView(this);
        int resId = getResources().getIdentifier("logo", "drawable", getPackageName());
        if (resId != 0) iv.setImageResource(resId);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setLayoutParams(lp(dp(sizeDp), dp(sizeDp)));
        return iv;
    }
    void showSplash() {
        // Premium cold-start splash: dark navy, logo scale/fade in with one
        // soft gloss sweep, wordmark rises subtly, then cross-fade to Home.
        final FrameLayout splash = new FrameLayout(this);
        GradientDrawable bg = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xFF1B1740, 0xFF12102B, 0xFF0C0A20});
        splash.setBackground(bg);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        FrameLayout logoWrap = new FrameLayout(this);
        logoWrap.setClipChildren(true);
        ImageView logo = logoView(140);
        logoWrap.addView(logo, new FrameLayout.LayoutParams(dp(140), dp(140)));
        View shine = new View(this);
        GradientDrawable shineBg = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{0x00FFFFFF, 0x59FFFFFF, 0x00FFFFFF});
        shine.setBackground(shineBg);
        shine.setRotation(18f);
        FrameLayout.LayoutParams shineLp = new FrameLayout.LayoutParams(dp(56), dp(190));
        shineLp.gravity = Gravity.CENTER;
        logoWrap.addView(shine, shineLp);
        col.addView(logoWrap, lp(dp(140), dp(140)));
        TextView name = Ui.text(this, "Duo Music", 30, 0xFFFFFFFF, true);
        name.setGravity(Gravity.CENTER);
        col.addView(name, lpM(-2, -2, 0, 18, 0, 0));
        TextView sub = Ui.text(this, t("Your music, your way"), 14.5f, 0xFFB9BECB, false);
        sub.setGravity(Gravity.CENTER);
        col.addView(sub, lpM(-2, -2, 0, 8, 0, 0));
        FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(-2, -2);
        cp.gravity = Gravity.CENTER;
        splash.addView(col, cp);
        root.addView(splash, new FrameLayout.LayoutParams(-1, -1));
        android.view.animation.DecelerateInterpolator ease =
                new android.view.animation.DecelerateInterpolator(1.6f);
        logoWrap.setAlpha(0f);
        logoWrap.setScaleX(0.92f); logoWrap.setScaleY(0.92f);
        logoWrap.animate().alpha(1f).scaleX(1f).scaleY(1f)
                .setDuration(560).setInterpolator(ease).start();
        shine.setTranslationX(-dp(150));
        shine.animate().translationX(dp(150)).setStartDelay(260)
                .setDuration(680).setInterpolator(ease).start();
        name.setAlpha(0f); name.setTranslationY(dp(14));
        name.animate().alpha(1f).translationY(0).setStartDelay(300)
                .setDuration(520).setInterpolator(ease).start();
        sub.setAlpha(0f); sub.setTranslationY(dp(10));
        sub.animate().alpha(1f).translationY(0).setStartDelay(420)
                .setDuration(520).setInterpolator(ease).start();
        final boolean[] dismissed = {false};
        Runnable dismiss = () -> {
            if (dismissed[0]) return;
            dismissed[0] = true;
            splash.animate().alpha(0f).setDuration(260)
                    .withEndAction(() -> root.removeView(splash)).start();
        };
        splash.setOnClickListener(v -> dismiss.run());
        handler.postDelayed(dismiss, 1180);
    }

    // ---------- root layout ----------
    void buildRoot() {
        root = new FrameLayout(this);
        root.setBackgroundColor(Ui.BG);
        root.addView(new Ui.AmbientBg(this), new FrameLayout.LayoutParams(-1, -1));
        LinearLayout main = new LinearLayout(this);
        main.setOrientation(LinearLayout.VERTICAL);
        contentFrame = new FrameLayout(this);
        main.addView(contentFrame, lp(-1, 0));
        ((LinearLayout.LayoutParams) contentFrame.getLayoutParams()).weight = 1;
        miniPlayer = new LinearLayout(this);
        main.addView(miniPlayer, lpM(-1, -2, 16, 4, 16, 8));
        bottomNav = new LinearLayout(this);
        main.addView(bottomNav, lpM(-1, -2, 16, 0, 16, 14));
        root.addView(main, new FrameLayout.LayoutParams(-1, -1));
        buildDrawer();
        setContentView(root);
    }
    // ---------- v3 glass helpers ----------
    final Map<String, Bitmap> assetCache = new HashMap<>();
    Bitmap assetBitmap(String name) {
        Bitmap b = assetCache.get(name);
        if (b != null) return b;
        try (InputStream in = getAssets().open(name)) {
            b = BitmapFactory.decodeStream(in);
        } catch (Exception ignored) {}
        if (b != null) assetCache.put(name, b);
        return b;
    }
    ImageView assetImage(String name, float radiusDp) {
        ImageView iv = new ImageView(this);
        Bitmap b = assetBitmap(name);
        if (b != null) iv.setImageBitmap(b);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        iv.setClipToOutline(true);
        iv.setOutlineProvider(new android.view.ViewOutlineProvider() {
            @Override public void getOutline(View view, android.graphics.Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), dp(radiusDp));
            }
        });
        return iv;
    }
    FrameLayout glassIconBtn(String icon, int sizeDp, View.OnClickListener click) {
        FrameLayout f = new FrameLayout(this);
        f.setBackground(Ui.glass(this, sizeDp / 2f, true));
        Ui.elevate(f, 5);
        IconView iv = new IconView(this, icon, Ui.TEXT);
        FrameLayout.LayoutParams ip = new FrameLayout.LayoutParams(dp(21), dp(21));
        ip.gravity = Gravity.CENTER;
        f.addView(iv, ip);
        f.setLayoutParams(lp(dp(sizeDp), dp(sizeDp)));
        f.setOnClickListener(click);
        ripple(f);
        return f;
    }
    LinearLayout searchPill() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackground(Ui.glass(this, 25, true));
        Ui.elevate(bar, 6);
        bar.setPadding(dp(16), 0, dp(5), 0);
        bar.addView(new IconView(this, "search", Ui.MUTED), lp(dp(19), dp(19)));
        TextView hint = Ui.text(this, t("Search songs, artists..."), 14.5f, Ui.MUTED, false);
        hint.setOnClickListener(v -> openSearch());
        bar.addView(hint, lpM(0, -2, 9, 0, 0, 0));
        ((LinearLayout.LayoutParams) hint.getLayoutParams()).weight = 1;
        bar.addView(glassIconBtn("tune", 38, v -> openEqualizer()), lp(dp(38), dp(38)));
        bar.setOnClickListener(v -> openSearch());
        return bar;
    }
    String greeting() {
        int h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (h < 5) return t("Good Night");
        if (h < 12) return t("Good Morning");
        if (h < 17) return t("Good Afternoon");
        if (h < 21) return t("Good Evening");
        return t("Good Night");
    }
    void goLibrary(int tab) { libTab = tab; goTab(LIBRARY); }
    android.graphics.drawable.Drawable panelGlass(float radiusDp) {
        if (Ui.liquid()) return Ui.liquidGlass(this, radiusDp, 0xFF9B5CFF);
        GradientDrawable g = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                Ui.MODE == 3 ? new int[]{0xF21C1C22, 0xF2111116}
                        : Ui.MODE == 0 ? new int[]{0xF2D9F7E6, 0xF2B4EBCF}
                        : Ui.MODE == 1 ? new int[]{0xFFFFFFFF, 0xFFF1F3F9}
                        : new int[]{0xFF1B1F2A, 0xFF12151F});
        g.setCornerRadius(dp(radiusDp));
        g.setStroke(Math.max(1, dp(1)), Ui.GLASS_BORDER);
        return g;
    }

    void render() {
        contentFrame.removeAllViews();
        View v;
        switch (screen) {
            case EXPLORE: v = exploreScreen(); break;
            case LIBRARY: v = libraryScreen(); break;
            case PREMIUM: v = premiumScreen(); break;
            case DETAIL: v = detailScreen(); break;
            case SETTINGS: v = settingsScreen(""); break;
            case THEMES: v = themesScreen(); break;
            default: v = homeScreen();
        }
        contentFrame.addView(v, new FrameLayout.LayoutParams(-1, -1));
        buildBottomNav();
        refreshMini();
    }
    void goTab(int tab) { screen = tab; lastTab = tab; render(); }
    @Override public void onBackPressed() {
        if (lyricsWrap != null && lyricsWrap.getVisibility() == View.VISIBLE) {
            lyricsWrap.setVisibility(View.GONE); return;
        }
        if (allTracksWrap != null && allTracksWrap.getVisibility() == View.VISIBLE) {
            allTracksWrap.setVisibility(View.GONE); return;
        }
        if (eqWrap != null && eqWrap.getVisibility() == View.VISIBLE) {
            eqWrap.setVisibility(View.GONE); return;
        }
        if (aboutWrap != null && aboutWrap.getVisibility() == View.VISIBLE) {
            aboutWrap.setVisibility(View.GONE); return;
        }
        if (nowPlayingWrap != null && nowPlayingWrap.getVisibility() == View.VISIBLE) {
            nowPlayingWrap.setVisibility(View.GONE); return;
        }
        if (searchWrap != null && searchWrap.getVisibility() == View.VISIBLE) {
            searchWrap.setVisibility(View.GONE); hideKeyboard(); return;
        }
        if (drawerWrap != null && drawerWrap.getVisibility() == View.VISIBLE) {
            drawerWrap.setVisibility(View.GONE); return;
        }
        if (screen == THEMES) { screen = SETTINGS; render(); return; }
        if (screen == DETAIL || screen == SETTINGS) { screen = lastTab; render(); return; }
        if (screen != HOME) { goTab(HOME); return; }
        super.onBackPressed();
    }
    void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (getCurrentFocus() != null) imm.hideSoftInputFromWindow(getCurrentFocus().getWindowToken(), 0);
    }
    ScrollView scrollOf(View child) {
        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        sv.addView(child, new FrameLayout.LayoutParams(-1, -2));
        return sv;
    }
    HorizontalScrollView hScrollOf(View child) {
        HorizontalScrollView hsv = new HorizontalScrollView(this);
        hsv.setHorizontalScrollBarEnabled(false);
        hsv.addView(child, new FrameLayout.LayoutParams(-2, -2));
        return hsv;
    }
    LinearLayout column(int padL, int padR) {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(padL), 0, dp(padR), dp(24));
        return col;
    }
    TextView emptyText(String s) {
        TextView t = Ui.text(this, t(s), 16, Ui.HEAD_MUTED, false);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(24), dp(48), dp(24), dp(48));
        return t;
    }

    // ---------- bottom nav + mini player ----------
    void buildBottomNav() {
        bottomNav.removeAllViews();
        bottomNav.setOrientation(LinearLayout.HORIZONTAL);
        bottomNav.setGravity(Gravity.CENTER_VERTICAL);
        bottomNav.setBackground(Ui.glass(this, 30, true));
        Ui.elevate(bottomNav, 12);
        bottomNav.setPadding(dp(10), dp(8), dp(10), dp(8));
        String[] icons = {"home", "library", "shuffle", "disc", "settings"};
        String[] labels = {"Home", "Library", "Explore", "Albums", "Settings"};
        Runnable[] actions = {
                () -> goTab(HOME),
                () -> goLibrary(0),
                () -> goTab(EXPLORE),
                () -> goLibrary(2),
                () -> { screen = SETTINGS; render(); }};
        boolean[] selected = {
                screen == HOME,
                screen == LIBRARY && libTab != 2,
                screen == EXPLORE || screen == PREMIUM,
                screen == LIBRARY && libTab == 2,
                screen == SETTINGS || screen == THEMES};
        for (int i = 0; i < icons.length; i++) {
            final Runnable action = actions[i];
            FrameLayout cell = new FrameLayout(this);
            cell.setContentDescription(t(labels[i]));
            if (selected[i]) {
                if (Ui.liquid()) cell.setBackground(Ui.liquidGlassColor(this, 23, Ui.ACCENT, true));
                else {
                    GradientDrawable g = new GradientDrawable();
                    g.setShape(GradientDrawable.OVAL);
                    g.setColor(Ui.ACCENT);
                    g.setStroke(Math.max(1, dp(1)), Ui.withAlpha(0xFFFFFFFF, 90));
                    cell.setBackground(g);
                }
                Ui.elevate(cell, 6);
            }
            IconView icon = new IconView(this, icons[i],
                    selected[i] ? Ui.ON_ACCENT : Ui.MUTED);
            FrameLayout.LayoutParams ip = new FrameLayout.LayoutParams(dp(22), dp(22));
            ip.gravity = Gravity.CENTER;
            cell.addView(icon, ip);
            cell.setOnClickListener(v -> action.run());
            ripple(cell);
            LinearLayout wrap = new LinearLayout(this);
            wrap.setGravity(Gravity.CENTER);
            wrap.addView(cell, lp(dp(46), dp(46)));
            bottomNav.addView(wrap, lp(0, -2));
            ((LinearLayout.LayoutParams) wrap.getLayoutParams()).weight = 1;
        }
    }
    Song currentSong() {
        return PlayerService.instance != null ? PlayerService.instance.current() : null;
    }
    /** Display-clean a title: underscores/dashes runs become spaces. */
    static String cleanTitle(String title) {
        if (title == null) return "";
        String out = title.replace('_', ' ').replaceAll("\\s+", " ").trim();
        out = out.replaceAll("^(\\W\\s*)+", "").trim();
        return out.isEmpty() ? title : out;
    }
    /** Now Playing subtitle: real album, else artist, else Offline.
     *  Never a folder name such as 'download'. */
    String npSubtitle(Song s) {
        String album = s.album == null ? "" : s.album.trim();
        String low = album.toLowerCase(java.util.Locale.ROOT);
        boolean realAlbum = !album.isEmpty() && !low.equals("unknown")
                && !low.equals("unknown album") && !low.equals("download")
                && !low.equals("downloads") && !low.equals("music")
                && !low.equals(s.folder == null ? "" : s.folder.toLowerCase(java.util.Locale.ROOT));
        if (realAlbum) return cleanTitle(album);
        if (s.artist != null && !s.artist.trim().isEmpty()
                && !s.artist.equals("Unknown Artist")) return s.artist;
        return t("Offline");
    }
    boolean isPlaying() {
        return PlayerService.instance != null && PlayerService.instance.playing;
    }
    void refreshMini() {
        if (miniPlayer == null) return;
        Song s = currentSong();
        miniPlayer.removeAllViews();
        if (s == null) { miniPlayer.setVisibility(View.GONE); return; }
        miniPlayer.setVisibility(View.VISIBLE);
        miniPlayer.setOrientation(LinearLayout.VERTICAL);
        miniPlayer.setBackground(Ui.glass(this, 24, true));
        Ui.elevate(miniPlayer, 7);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(12), dp(8), dp(6), dp(8));
        row.addView(artView(s, 42, false), lp(dp(42), dp(42)));
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        miniTitle = Ui.text(this, cleanTitle(s.title), 15, Ui.TEXT, true);
        miniTitle.setSingleLine(true);
        miniTitle.setEllipsize(TextUtils.TruncateAt.MARQUEE);
        miniTitle.setMarqueeRepeatLimit(-1);
        miniTitle.setSelected(true);
        miniArtist = Ui.text(this, s.artist, 12.5f, Ui.MUTED, false);
        miniArtist.setSingleLine(true);
        texts.addView(miniTitle, lp(-1, -2));
        texts.addView(miniArtist, lpM(-1, -2, 0, 3, 0, 0));
        row.addView(texts, lpM(0, -2, 14, 0, 6, 0));
        ((LinearLayout.LayoutParams) texts.getLayoutParams()).weight = 1;
        miniPlayIcon = new IconView(this, isPlaying() ? "pause" : "play", Ui.TEXT);
        miniPlayIcon.setPadding(dp(11), dp(11), dp(11), dp(11));
        miniPlayIcon.setOnClickListener(v -> {
            if (PlayerService.instance != null) PlayerService.instance.toggle();
        });
        row.addView(miniPlayIcon, lp(dp(44), dp(44)));
        row.setOnClickListener(v -> openNowPlaying());
        miniPlayer.addView(row, lp(-1, -2));
        FrameLayout track = new FrameLayout(this);
        track.setBackgroundColor(Ui.withAlpha(0xFFFFFFFF, 26));
        miniProgress = new View(this);
        miniProgress.setBackgroundColor(accent());
        track.addView(miniProgress, new FrameLayout.LayoutParams(0, dp(2)));
        miniPlayer.addView(track, lpM(-1, dp(2), 0, 0, 60, 0));
        updateProgress();
    }
    void tickEqBars(View v) {
        if (v == null) return;
        if (v instanceof Ui.EqBars) {
            Ui.EqBars eq = (Ui.EqBars) v;
            eq.playing = isPlaying();
            if (eq.playing) eq.tick(); else eq.invalidate();
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) tickEqBars(g.getChildAt(i));
        }
    }
    void updateProgress() {
        PlayerService svc = PlayerService.instance;
        if (svc == null || svc.current() == null) return;
        int dur = Math.max(1, svc.duration()), pos = svc.position();
        if (miniProgress != null && miniPlayer.getVisibility() == View.VISIBLE) {
            int w = miniPlayer.getWidth() - dp(60);
            if (w > 0) {
                FrameLayout.LayoutParams p = (FrameLayout.LayoutParams) miniProgress.getLayoutParams();
                p.width = (int) (w * Math.min(1f, (float) pos / dur));
                miniProgress.setLayoutParams(p);
            }
        }
        if (nowPlayingWrap != null && nowPlayingWrap.getVisibility() == View.VISIBLE && !npSeeking) {
            if (npSeek != null && !npSeeking)
                npSeek.setProgress((int) (1000L * Math.min(pos, dur) / dur));
            if (npPos != null) npPos.setText(Song.fmt(pos));
            if (npDur != null) npDur.setText(Song.fmt(dur));
        }
    }

    // ---------- artwork ----------
    FrameLayout artView(Song s, int sizeDp, boolean artist) {
        FrameLayout f = new FrameLayout(this);
        f.addView(new Ui.DiscArt(this, artist), new FrameLayout.LayoutParams(-1, -1));
        if (s != null && !artist) {
            ImageView gen = assetImage("pl" + (2 + Math.abs(s.album.hashCode()) % 4) + ".jpg", 14);
            f.addView(gen, new FrameLayout.LayoutParams(-1, -1));
        }
        if (s != null && s.albumId > 0) {
            ImageView iv = new ImageView(this);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setTag(s.albumId);
            iv.setClipToOutline(true);
            iv.setOutlineProvider(new android.view.ViewOutlineProvider() {
                @Override public void getOutline(View view, android.graphics.Outline outline) {
                    if (artist) outline.setOval(0, 0, view.getWidth(), view.getHeight());
                    else outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), dp(16));
                }
            });
            f.addView(iv, new FrameLayout.LayoutParams(-1, -1));
            loadArt(s.albumId, iv);
        }
        f.setLayoutParams(lp(dp(sizeDp), dp(sizeDp)));
        return f;
    }
    void loadArt(long albumId, ImageView iv) {
        Bitmap cached = artCache.get(albumId);
        if (cached != null) { iv.setImageBitmap(cached); return; }
        if (artLoading.contains(albumId)) return;
        artLoading.add(albumId);
        artPool.submit(() -> {
            Bitmap bmp = null;
            try {
                Uri art = Uri.parse("content://media/external/audio/albumart/" + albumId);
                try (InputStream in = getContentResolver().openInputStream(art)) {
                    if (in != null) bmp = BitmapFactory.decodeStream(in);
                }
            } catch (Exception ignored) {}
            if (bmp != null && bmp.getWidth() > 240)
                bmp = Bitmap.createScaledBitmap(bmp, 240, 240, true);
            final Bitmap result = bmp;
            handler.post(() -> {
                artLoading.remove(albumId);
                if (result != null) {
                    artCache.put(albumId, result);
                    if (iv.getTag() != null && (Long) iv.getTag() == albumId)
                        iv.setImageBitmap(result);
                }
            });
        });
    }

    // ---------- playback helpers ----------
    void playSongs(List<Song> list, int start) {
        if (list == null || list.isEmpty()) { toast(t("No songs")); return; }
        if (PlayerService.instance == null) {
            startService(new Intent(this, PlayerService.class));
            handler.postDelayed(() -> playSongs(list, start), 350);
            return;
        }
        PlayerService.instance.playQueue(list, start, 0);
        refreshMini();
    }
    void playShuffled(List<Song> list) {
        if (list == null || list.isEmpty()) { toast(t("No songs")); return; }
        List<Song> copy = new ArrayList<>(list);
        Collections.shuffle(copy);
        store.setShuffle(true);
        playSongs(copy, 0);
    }
    List<Song> byPlayCount() {
        List<Song> copy = new ArrayList<>(songs);
        copy.sort((a, b) -> Integer.compare(store.playCount(b.id), store.playCount(a.id)));
        return copy;
    }
    List<Song> favourites() { return songsOf(new ArrayList<>(store.favourites())); }
    List<Song> historySongs() { return songsOf(store.history()); }
    List<Song> recentAdded() {
        List<Song> copy = new ArrayList<>(songs);
        copy.sort((a, b) -> Long.compare(b.dateAdded, a.dateAdded));
        return copy;
    }
    void openDetail(String title, List<Song> list) {
        detailTitle = title; detailSongs = new ArrayList<>(list);
        detailPlaylist = null; detailExtraAction = null; detailExtraLabel = null;
        screen = DETAIL; render();
    }


    // ---------- home (v3 reference clone) ----------
    List<Song> categoryList(String cat) {
        String[] keys;
        switch (cat) {
            case "Chill": keys = new String[]{"chill", "lofi", "lo-fi", "relax", "sura", "nasheed", "quran", "islamic"}; break;
            case "Workout": keys = new String[]{"workout", "gym", "energy", "power", "beat", "edm", "remix"}; break;
            case "Party": keys = new String[]{"party", "dance", "dj", "trending", "funny", "remix"}; break;
            case "Focus": keys = new String[]{"focus", "study", "background", "technology", "synthwave", "instrumental", "piano"}; break;
            default: keys = new String[]{"pop", "love", "song", "collection", "best", "hit"};
        }
        List<Song> out = new ArrayList<>();
        for (Song song : songs) {
            String hay = (song.title + " " + song.album + " " + song.artist).toLowerCase();
            for (String k : keys) if (hay.contains(k)) { out.add(song); break; }
        }
        if (out.size() < 5) {
            // honest fallback: seeded subset so the category is never dead
            for (Song song : seededMix(cat.hashCode(), 30))
                if (!out.contains(song)) out.add(song);
        }
        return out.size() > 50 ? new ArrayList<>(out.subList(0, 50)) : out;
    }
    int homeFilter = 0; // 0 All 1 New Release 2 Trending 3 Top
    List<Song> homeFiltered() {
        switch (homeFilter) {
            case 1: return recentAdded();
            case 2: {
                List<Song> played = new ArrayList<>();
                for (Song s : byPlayCount()) if (store.playCount(s.id) > 0) played.add(s);
                return played.isEmpty() ? byPlayCount() : played;
            }
            case 3: {
                List<Song> out = new ArrayList<>(favourites());
                for (Song s : byPlayCount()) if (!out.contains(s)) out.add(s);
                return out;
            }
            default: return new ArrayList<>(songs);
        }
    }
    void saveMixAsPlaylist(String name, List<Song> list) {
        if (list.isEmpty()) { toast(t("No songs")); return; }
        store.createPlaylist(name);
        List<Long> ids = new ArrayList<>();
        for (Song s : list) ids.add(s.id);
        store.setPlaylistSongs(name, ids);
        toast(name + " " + t("saved as playlist"));
    }
    void favouriteMix(List<Song> list) {
        if (list.isEmpty()) { toast(t("No songs")); return; }
        for (Song s : list) if (!store.isFav(s.id)) store.toggleFav(s.id);
        toast(list.size() + " " + t("songs added to Favorites"));
    }
    View mixPagerCard(String title, String subtitle, String art, boolean darkText,
                      List<Song> list) {
        FrameLayout card = new FrameLayout(this);
        Ui.elevate(card, 10);
        card.addView(assetImage(art, 26), new FrameLayout.LayoutParams(-1, -1));
        View border = new View(this);
        border.setBackground(Ui.liquid() ? Ui.glassFrame(this, 26, 0xFF9B5CFF)
                : Ui.roundStroke(0x00000000, Ui.withAlpha(0xFFFFFFFF, 90), 26, this));
        card.addView(border, new FrameLayout.LayoutParams(-1, -1));
        int fg = darkText ? 0xFF17102A : 0xFFFFFFFF;
        int sub = darkText ? 0xFF3D3358 : Ui.withAlpha(0xFFFFFFFF, 225);
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setPadding(dp(20), dp(18), dp(16), dp(16));
        TextView t = Ui.text(this, title, 21, fg, true);
        if (!darkText) t.setShadowLayer(dp(5), 0, dp(1), Ui.withAlpha(0xFF000000, 140));
        texts.addView(t, lp(-2, -2));
        TextView st = Ui.text(this, subtitle, 12.5f, sub, false);
        st.setLineSpacing(dp(2), 1f);
        texts.addView(st, lpM(dp(190), -2, 0, 6, 0, 0));
        View tsp = new View(this);
        texts.addView(tsp, lp(-1, 0));
        ((LinearLayout.LayoutParams) tsp.getLayoutParams()).weight = 1;
        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.CENTER_VERTICAL);
        FrameLayout playBtn = new FrameLayout(this);
        if (Ui.liquid()) playBtn.setBackground(Ui.liquidGlassColor(this, 23, Ui.ACCENT, true));
        else {
            GradientDrawable pg = new GradientDrawable();
            pg.setShape(GradientDrawable.OVAL);
            pg.setColor(darkText ? 0xFF2A1450 : 0xFF141418);
            pg.setStroke(Math.max(1, dp(1)), Ui.withAlpha(0xFFFFFFFF, 90));
            playBtn.setBackground(pg);
        }
        Ui.elevate(playBtn, 6);
        IconView playIcon = new IconView(this, "play", 0xFFFFFFFF);
        FrameLayout.LayoutParams pip = new FrameLayout.LayoutParams(dp(20), dp(20));
        pip.gravity = Gravity.CENTER;
        playBtn.addView(playIcon, pip);
        playBtn.setOnClickListener(v -> playSongs(list, 0));
        actions.addView(playBtn, lp(dp(46), dp(46)));
        IconView heart = new IconView(this, "heart", fg);
        heart.setPadding(dp(10), dp(10), dp(10), dp(10));
        heart.setOnClickListener(v -> favouriteMix(list));
        actions.addView(heart, lpM(dp(42), dp(42), 6, 0, 0, 0));
        IconView dl = new IconView(this, "download", fg);
        dl.setPadding(dp(10), dp(10), dp(10), dp(10));
        dl.setOnClickListener(v -> saveMixAsPlaylist(title, list));
        actions.addView(dl, lp(dp(42), dp(42)));
        IconView dots = new IconView(this, "dots", fg);
        dots.setPadding(dp(10), dp(10), dp(10), dp(10));
        dots.setOnClickListener(v -> collectionMenu(title, list));
        actions.addView(dots, lp(dp(42), dp(42)));
        texts.addView(actions, lp(-2, -2));
        card.addView(texts, new FrameLayout.LayoutParams(-1, -1));
        card.setOnClickListener(v -> openDetail(title, list));
        ripple(card);
        return card;
    }
    View dailyPlaylistRow(String name, String art, List<Song> list, Runnable open) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(Ui.liquid() ? Ui.liquidGlass(this, 24, Ui.rimTint(name.hashCode()))
                : Ui.glass(this, 24));
        Ui.elevate(row, 5);
        row.setPadding(dp(12), dp(10), dp(12), dp(10));
        if (!list.isEmpty() && art == null) row.addView(artView(list.get(0), 56, false), lp(dp(56), dp(56)));
        else row.addView(assetImage(art != null ? art : "daily2.jpg", 14), lp(dp(56), dp(56)));
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView t = Ui.text(this, name, 15.5f, Ui.TEXT, true);
        t.setSingleLine(true); t.setEllipsize(TextUtils.TruncateAt.END);
        texts.addView(t, lp(-1, -2));
        texts.addView(Ui.text(this, t("By Duo Music") + " • " + list.size()
                        + (list.size() == 1 ? " Song" : " Songs"), 12.5f, Ui.MUTED, false),
                lpM(-1, -2, 0, 4, 0, 0));
        row.addView(texts, lpM(0, -2, 14, 0, 8, 0));
        ((LinearLayout.LayoutParams) texts.getLayoutParams()).weight = 1;
        row.addView(glassIconBtn("play", 38, v -> playSongs(list, 0)), lp(dp(38), dp(38)));
        row.setOnClickListener(v -> open.run());
        ripple(row);
        return row;
    }
    View homeScreen() {
        LinearLayout col = column(0, 0);
        // top row: avatar | search + heart (v5 reference)
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(dp(18), dp(16), dp(18), dp(2));
        FrameLayout avatar = new FrameLayout(this);
        avatar.setBackground(Ui.glass(this, 24, true));
        Ui.elevate(avatar, 6);
        ImageView av = logoView(42);
        FrameLayout.LayoutParams avp = new FrameLayout.LayoutParams(dp(42), dp(42));
        avp.gravity = Gravity.CENTER;
        avatar.addView(av, avp);
        avatar.setContentDescription(t("About"));
        avatar.setOnClickListener(v -> openAbout());
        top.addView(avatar, lp(dp(48), dp(48)));
        View spacer = new View(this);
        top.addView(spacer, lp(0, 1));
        ((LinearLayout.LayoutParams) spacer.getLayoutParams()).weight = 1;
        top.addView(glassIconBtn("search", 44, v -> openSearch()), lp(dp(44), dp(44)));
        top.addView(glassIconBtn("heart", 44,
                v -> openDetail("Favorites", favourites())), lpM(dp(44), dp(44), 10, 0, 0, 0));
        col.addView(top, lp(-1, -2));
        // Generic greeting for every installer: time greeting small,
        // beautiful big line below. No personal name.
        TextView greetSmall = Ui.text(this, greeting(), 13.5f, Ui.HEAD_MUTED, true);
        greetSmall.setLetterSpacing(0.08f);
        col.addView(greetSmall, lpM(-2, -2, 18, 18, 0, 0));
        col.addView(Ui.text(this, t("Enjoy your music"), 28, Ui.HEAD, true), lpM(-2, -2, 18, 4, 0, 0));
        // chips: All / New Release / Trending / Top
        LinearLayout chips = new LinearLayout(this);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        chips.setPadding(dp(18), dp(16), dp(18), dp(2));
        String[] chipNames = {"All", "New Release", "Trending", "Top"};
        for (int i = 0; i < chipNames.length; i++) {
            final int f = i;
            boolean selected = homeFilter == i;
            TextView chip = Ui.text(this, t(chipNames[i]), 13.5f,
                    selected ? Ui.ON_ACCENT : Ui.TEXT, selected);
            chip.setGravity(Gravity.CENTER);
            chip.setBackground(selected ? Ui.glassTint(this, 21, Ui.ACCENT, false)
                    : Ui.glass(this, 21, true));
            Ui.elevate(chip, selected ? 6 : 3);
            chip.setPadding(dp(18), dp(10), dp(18), dp(10));
            chip.setOnClickListener(v -> { homeFilter = f; render(); });
            ripple(chip);
            chips.addView(chip, lpM(-2, -2, i == 0 ? 0 : 9, 0, 0, 0));
        }
        col.addView(hScrollOf(chips), lp(-1, -2));
        if (songs.isEmpty()) {
            col.addView(emptyText("No songs found on this phone.\nAdd music and tap Scan media."));
            LinearLayout wrap = new LinearLayout(this);
            wrap.setGravity(Gravity.CENTER);
            TextView scan = pillButton(t("Scan media"), true);
            scan.setOnClickListener(v -> { loadLibrary(); render(); });
            wrap.addView(scan);
            col.addView(wrap);
            return scrollOf(col);
        }
        List<Song> filtered = homeFiltered();
        // Curated & trending
        col.addView(Ui.text(this, t("Curated & trending"), 19, Ui.HEAD, true),
                lpM(-2, -2, 18, 22, 0, 0));
        LinearLayout pager = new LinearLayout(this);
        pager.setOrientation(LinearLayout.HORIZONTAL);
        pager.setPadding(dp(18), dp(14), dp(8), dp(6));
        int cardW = (int) (getResources().getDisplayMetrics().widthPixels * 0.84f);
        int cardH = dp(196);
        List<Song> weekly = filtered.isEmpty() ? forYouMix()
                : new ArrayList<>(filtered.subList(0, Math.min(30, filtered.size())));
        pager.addView(mixPagerCard(t("Discover weekly"),
                t("The original slow instrumental\nbest playlists. • ") + weekly.size() + " Songs",
                "discover.jpg", true, weekly), lpM(cardW, cardH, 0, 0, 12, 0));
        pager.addView(mixPagerCard(timeMixTitle().replace("\n", " "),
                t("For this hour") + " • " + timeMix().size() + " " + t("Songs"),
                "daily0.jpg", true, timeMix()), lpM(cardW, cardH, 0, 0, 12, 0));
        pager.addView(mixPagerCard(t("Chill Vibes"),
                t("Slow down, breathe • ") + categoryList("Chill").size() + " Songs",
                "daily1.jpg", false, categoryList("Chill")), lpM(cardW, cardH, 0, 0, 12, 0));
        pager.addView(mixPagerCard(t("Top Tracks"),
                t("Most loved right now • ") + byPlayCount().size() + " Songs",
                "daily3.jpg", false,
                new ArrayList<>(byPlayCount().subList(0, Math.min(30, songs.size())))),
                lpM(cardW, cardH, 0, 0, 12, 0));
        col.addView(hScrollOf(pager), lp(-1, -2));
        // Top daily playlists
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(dp(18), dp(20), dp(18), dp(6));
        head.addView(Ui.text(this, t("Top daily playlists"), 19, Ui.HEAD, true), lp(0, -2));
        ((LinearLayout.LayoutParams) head.getChildAt(0).getLayoutParams()).weight = 1;
        TextView seeAll = Ui.text(this, t("See all"), 13, Ui.HEAD_MUTED, false);
        seeAll.setPadding(dp(8), dp(8), dp(2), dp(8));
        seeAll.setOnClickListener(v -> goLibrary(0));
        head.addView(seeAll, lp(-2, -2));
        col.addView(head, lp(-1, -2));
        col.addView(dailyPlaylistRow("Starlit Reverie", "daily2.jpg", forYouMix(),
                () -> openDetail("Starlit Reverie", forYouMix())), lpM(-1, -2, 16, 5, 16, 5));
        col.addView(dailyPlaylistRow("Midnight Confessions", "daily1.jpg", rediscoverMix(),
                () -> openDetail("Midnight Confessions", rediscoverMix())), lpM(-1, -2, 16, 5, 16, 5));
        col.addView(dailyPlaylistRow("Favorites", "pl0.jpg", favourites(),
                () -> openDetail("Favorites", favourites())), lpM(-1, -2, 16, 5, 16, 5));
        for (String name : store.playlistNames()) {
            List<Song> list = songsOf(store.playlistSongs(name));
            col.addView(dailyPlaylistRow(name, null, list, () -> openPlaylist(name)), lpM(-1, -2, 16, 5, 16, 5));
        }
        // filtered songs under the playlists, so chips visibly filter
        String[] heads = {"All songs", "New Release", "Trending", "Top tracks"};
        col.addView(Ui.text(this, t(heads[homeFilter]), 17, Ui.HEAD, true),
                lpM(-2, -2, 18, 22, 0, 4));
        int shown = Math.min(filtered.size(), 8);
        for (int i = 0; i < shown; i++)
            col.addView(songRow(filtered.get(i), filtered), lp(-1, -2));
        if (filtered.size() > shown) {
            TextView more = pillButton(t("See all") + " " + filtered.size() + " " + t("songs"), false);
            more.setOnClickListener(v -> openDetail(heads[homeFilter], filtered));
            LinearLayout wrap = new LinearLayout(this);
            wrap.setGravity(Gravity.CENTER);
            wrap.addView(more);
            col.addView(wrap, lpM(-1, -2, 0, 10, 0, 0));
        }
        if (store.showStats()) col.addView(statsCard(), lpM(-1, -2, 16, 20, 16, 6));
        return scrollOf(col);
    }

    // ---------- my library (v3 reference clone) ----------
    View playlistRow(String name, String artAsset, List<Song> list, Runnable openAction,
                     View.OnClickListener menuAction) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(Ui.liquid() ? Ui.liquidGlass(this, 24, Ui.rimTint(name.hashCode()))
                : Ui.glass(this, 20));
        Ui.elevate(row, 4);
        row.setPadding(dp(10), dp(9), dp(8), dp(9));
        if (!list.isEmpty() && artAsset == null) {
            row.addView(artView(list.get(0), 48, false), lp(dp(48), dp(48)));
        } else {
            row.addView(assetImage(artAsset != null ? artAsset : "pl2.jpg", 13), lp(dp(48), dp(48)));
        }
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView t = Ui.text(this, name, 14.5f, Ui.TEXT, true);
        t.setSingleLine(true); t.setEllipsize(TextUtils.TruncateAt.END);
        texts.addView(t, lp(-1, -2));
        texts.addView(Ui.text(this, list.size() + " " + t(list.size() == 1 ? "Song" : "Songs"),
                12.5f, Ui.MUTED, false), lpM(-1, -2, 0, 3, 0, 0));
        row.addView(texts, lpM(0, -2, 12, 0, 6, 0));
        ((LinearLayout.LayoutParams) texts.getLayoutParams()).weight = 1;
        row.addView(glassIconBtn("play", 34, v -> playSongs(list, 0)), lp(dp(34), dp(34)));
        IconView dots = new IconView(this, "dots", Ui.MUTED);
        dots.setPadding(dp(8), dp(8), dp(8), dp(8));
        dots.setOnClickListener(menuAction);
        row.addView(dots, lp(dp(36), dp(44)));
        row.setOnClickListener(v -> openAction.run());
        ripple(row);
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setPadding(dp(16), dp(5), dp(16), dp(5));
        wrap.addView(row, lp(-1, -2));
        return wrap;
    }
    View libraryScreen() {
        LinearLayout col = column(0, 0);
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(dp(18), dp(16), dp(18), dp(4));
        head.addView(Ui.text(this, t("My Library"), 23, Ui.HEAD, true), lp(0, -2));
        ((LinearLayout.LayoutParams) head.getChildAt(0).getLayoutParams()).weight = 1;
        head.addView(glassIconBtn("search", 38, v -> openSearch()), lp(dp(38), dp(38)));
        head.addView(glassIconBtn("plus", 38, v -> createPlaylistDialog()), lpM(dp(38), dp(38), 10, 0, 0, 0));
        col.addView(head, lp(-1, -2));
        // tab pills
        LinearLayout pills = new LinearLayout(this);
        pills.setOrientation(LinearLayout.HORIZONTAL);
        pills.setPadding(dp(16), dp(12), dp(16), dp(6));
        String[] names = {"Playlists", "Songs", "Albums", "Artists"};
        for (int i = 0; i < names.length; i++) {
            final int tab = i;
            boolean selected = libTab == i;
            TextView pill = Ui.text(this, t(names[i]), 13.5f,
                    selected ? 0xFFFFFFFF : Ui.MUTED, selected);
            pill.setGravity(Gravity.CENTER);
            pill.setBackground(selected ? Ui.glassTint(this, 20, Ui.PILL, false)
                    : Ui.glass(this, 20));
            Ui.elevate(pill, selected ? 6 : 3);
            pill.setPadding(dp(6), dp(9), dp(6), dp(9));
            pill.setOnClickListener(v -> { libTab = tab; render(); });
            ripple(pill);
            pills.addView(pill, lpM(0, -2, i == 0 ? 0 : 8, 0, 0, 0));
            ((LinearLayout.LayoutParams) pill.getLayoutParams()).weight = 1;
        }
        col.addView(pills, lp(-1, -2));
        if (libTab == 0) {
            // Create New Playlist card
            LinearLayout create = new LinearLayout(this);
            create.setOrientation(LinearLayout.HORIZONTAL);
            create.setGravity(Gravity.CENTER_VERTICAL);
            create.setBackground(Ui.glass(this, 20, true));
            Ui.elevate(create, 5);
            create.setPadding(dp(14), dp(14), dp(14), dp(14));
            create.addView(glassIconBtn("plus", 38, v -> createPlaylistDialog()), lp(dp(38), dp(38)));
            LinearLayout ct = new LinearLayout(this);
            ct.setOrientation(LinearLayout.VERTICAL);
            ct.addView(Ui.text(this, t("Create New Playlist"), 14.5f, Ui.TEXT, true), lp(-2, -2));
            ct.addView(Ui.text(this, t("Build your own collection"), 12.5f, Ui.MUTED, false),
                    lpM(-2, -2, 0, 3, 0, 0));
            create.addView(ct, lpM(0, -2, 13, 0, 0, 0));
            ((LinearLayout.LayoutParams) ct.getLayoutParams()).weight = 1;
            create.setOnClickListener(v -> createPlaylistDialog());
            ripple(create);
            col.addView(create, lpM(-1, -2, 16, 10, 16, 8));
            col.addView(playlistRow("Favorites", "pl0.jpg", favourites(),
                    () -> openDetail("Favorites", favourites()),
                    v -> collectionMenu("Favorites", favourites())), lp(-1, -2));
            col.addView(playlistRow("History", "pl1.jpg", historySongs(),
                    () -> openDetail("History", historySongs()),
                    v -> collectionMenu("History", historySongs())), lp(-1, -2));
            List<String> plNames = store.playlistNames();
            plNames.sort(sortAsc ? String::compareToIgnoreCase
                    : (a, b) -> b.compareToIgnoreCase(a));
            for (String name : plNames) {
                List<Song> list = songsOf(store.playlistSongs(name));
                String art = list.isEmpty()
                        ? "pl" + (2 + Math.abs(name.hashCode()) % 4) + ".jpg" : null;
                col.addView(playlistRow(name, art, list,
                        () -> openPlaylist(name), v -> playlistMenu(name)), lp(-1, -2));
            }
            col.addView(toolbarRow(sortPill(),
                    roundIconButton("shuffle", v -> playShuffled(songs))));
        } else if (libTab == 1) {
            List<Song> list = sortedSongs();
            col.addView(toolbarRow(sortPill(),
                    roundIconButton("shuffle", v -> playShuffled(list))));
            if (list.isEmpty()) col.addView(emptyText("No songs found."));
            for (Song song : list) col.addView(songRow(song, list), lp(-1, -2));
        } else if (libTab == 2) {
            Map<String, List<Song>> map = grouped(true);
            List<String> albumNames = new ArrayList<>(map.keySet());
            albumNames.sort(sortAsc ? String::compareToIgnoreCase
                    : (a, b) -> b.compareToIgnoreCase(a));
            col.addView(toolbarRow(sortPill(),
                    roundIconButton("shuffle", v -> playShuffled(songs)),
                    listGridToggle(gridAlbums,
                            () -> { gridAlbums = false; render(); },
                            () -> { gridAlbums = true; render(); })));
            if (albumNames.isEmpty()) col.addView(emptyText("No albums found."));
            else if (gridAlbums) {
                int cellW = (getResources().getDisplayMetrics().widthPixels - dp(42)) / 2;
                List<View> cells = new ArrayList<>();
                for (String name : albumNames) cells.add(albumCard(name, map.get(name), cellW));
                col.addView(gridOf(cells, 2));
            } else {
                for (String name : albumNames) col.addView(collectionRow(name, map.get(name), false));
            }
        } else {
            Map<String, List<Song>> map = grouped(false);
            List<String> artistNames = new ArrayList<>(map.keySet());
            artistNames.sort(sortAsc ? String::compareToIgnoreCase
                    : (a, b) -> b.compareToIgnoreCase(a));
            col.addView(toolbarRow(sortPill(),
                    listGridToggle(gridArtists,
                            () -> { gridArtists = false; render(); },
                            () -> { gridArtists = true; render(); })));
            if (artistNames.isEmpty()) col.addView(emptyText("No artists found."));
            else if (gridArtists) {
                int cellW = (getResources().getDisplayMetrics().widthPixels - dp(42)) / 2;
                List<View> cells = new ArrayList<>();
                for (String name : artistNames) cells.add(artistCard(name, map.get(name), cellW));
                col.addView(gridOf(cells, 2));
            } else {
                for (String name : artistNames) col.addView(collectionRow(name, map.get(name), true));
            }
        }
        return scrollOf(col);
    }

    // ---------- premium (everything unlocked, free) ----------
    View premiumScreen() {
        LinearLayout col = column(16, 16);
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(0, dp(16), 0, dp(4));
        head.addView(Ui.text(this, t("Premium"), 23, Ui.HEAD, true), lp(0, -2));
        ((LinearLayout.LayoutParams) head.getChildAt(0).getLayoutParams()).weight = 1;
        head.addView(glassIconBtn("settings", 38,
                v -> { screen = SETTINGS; render(); }), lp(dp(38), dp(38)));
        col.addView(head, lp(-1, -2));
        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setGravity(Gravity.CENTER_HORIZONTAL);
        hero.setBackground(Ui.glass(this, 28, true));
        Ui.elevate(hero, 9);
        hero.setPadding(dp(22), dp(24), dp(22), dp(24));
        hero.addView(logoView(86));
        TextView ht = Ui.text(this, t("Duo Music Premium"), 21, Ui.TEXT, true);
        ht.setGravity(Gravity.CENTER);
        hero.addView(ht, lpM(-2, -2, 0, 12, 0, 0));
        TextView hs = Ui.text(this, t("Everything unlocked, free forever.\nNo paywall, no ads, open source."),
                13.5f, Ui.MUTED, false);
        hs.setGravity(Gravity.CENTER);
        hs.setLineSpacing(dp(3), 1f);
        hero.addView(hs, lpM(-2, -2, 0, 8, 0, 0));
        col.addView(hero, lpM(-1, -2, 0, 14, 0, 8));
        Object[][] rows = {
                {"eq", "Equalizer", "5-band EQ, presets, bass & virtualizer", (Runnable) this::openEqualizer},
                {"gauge", "Speed & pitch", "Voice change for every song", (Runnable) this::openEqualizer},
                {"palette", "Themes & Colors", "Four beautiful colour variants",
                        (Runnable) () -> { screen = THEMES; render(); }},
                {"stats", "Listening stats", store.totalPlays() + " " + t("plays so far"), (Runnable) this::openStats},
                {"backup", "Backup & restore", "Playlists, favourites and history", (Runnable) this::backupDialog},
                {"info", "About developer", "ShaHin RaHman · @creativewithshahin", (Runnable) this::openAbout},
        };
        for (Object[] r : rows) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(Ui.glass(this, 20));
            Ui.elevate(row, 4);
            row.setPadding(dp(12), dp(12), dp(12), dp(12));
            FrameLayout iconBox = new FrameLayout(this);
            iconBox.setBackground(Ui.glass(this, 14, true));
            IconView iv = new IconView(this, (String) r[0], Ui.TEXT);
            FrameLayout.LayoutParams ip = new FrameLayout.LayoutParams(dp(21), dp(21));
            ip.gravity = Gravity.CENTER;
            iconBox.addView(iv, ip);
            row.addView(iconBox, lp(dp(42), dp(42)));
            LinearLayout texts = new LinearLayout(this);
            texts.setOrientation(LinearLayout.VERTICAL);
            texts.addView(Ui.text(this, t((String) r[1]), 14.5f, Ui.TEXT, true), lp(-2, -2));
            texts.addView(Ui.text(this, t((String) r[2]), 12.5f, Ui.MUTED, false), lpM(-2, -2, 0, 3, 0, 0));
            row.addView(texts, lpM(0, -2, 13, 0, 6, 0));
            ((LinearLayout.LayoutParams) texts.getLayoutParams()).weight = 1;
            row.addView(new IconView(this, "arrow", Ui.MUTED), lp(dp(18), dp(18)));
            Runnable action = (Runnable) r[3];
            row.setOnClickListener(v -> action.run());
            ripple(row);
            col.addView(row, lpM(-1, -2, 0, 10, 0, 0));
        }
        return scrollOf(col);
    }

    // ---------- explore (mixes & sections) ----------
    View exploreScreen() {
        LinearLayout col = column(0, 0);
        if (songs.isEmpty()) {
            col.addView(emptyText("No songs found on this phone.\nAdd music and tap Scan media."));
            TextView scan = pillButton(t("Scan media"), true);
            scan.setOnClickListener(v -> { loadLibrary(); render(); });
            LinearLayout wrap = new LinearLayout(this);
            wrap.setGravity(Gravity.CENTER);
            wrap.addView(scan);
            col.addView(wrap);
            return scrollOf(col);
        }
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(dp(18), dp(16), dp(18), dp(4));
        head.addView(Ui.text(this, t("Explore"), 24, Ui.HEAD, true), lp(0, -2));
        ((LinearLayout.LayoutParams) head.getChildAt(0).getLayoutParams()).weight = 1;
        head.addView(glassIconBtn("shuffle", 40, v -> playShuffled(songs)), lp(dp(40), dp(40)));
        col.addView(head, lp(-1, -2));
        col.addView(searchPill(), lpM(-1, dp(48), 18, 10, 18, 4));
        // 4 circles
        LinearLayout circles = new LinearLayout(this);
        circles.setOrientation(LinearLayout.HORIZONTAL);
        circles.setPadding(dp(14), dp(14), dp(14), dp(6));
        circles.addView(circleButton("history", t("History"), 0xFF8FA8E8, 0xFFFFFFFF,
                v -> openDetail("History", historySongs())), weightLp());
        circles.addView(circleButton("heart", t("Favorites"), 0xFFF08FC0, 0xFFFFFFFF,
                v -> openDetail("Favorites", favourites())), weightLp());
        circles.addView(circleButton("chart", t("Most played"), 0xFFF0C078, 0xFFFFFFFF,
                v -> openDetail("Most played", byPlayCount())), weightLp());
        circles.addView(circleButton("shuffle", t("Shuffle"), 0xFF7FD8C0, 0xFFFFFFFF,
                v -> playShuffled(songs)), weightLp());
        col.addView(circles, lp(-1, -2));

        // large mix cards
        LinearLayout mixes = new LinearLayout(this);
        mixes.setOrientation(LinearLayout.HORIZONTAL);
        mixes.setPadding(dp(14), dp(16), dp(6), dp(4));
        int mixW = (int) (getResources().getDisplayMetrics().widthPixels * 0.70f);
        mixes.addView(mixCard(timeMixTitle(), "FOR THIS HOUR", 0xFF5A3226, 0xFF2A1710,
                0xFFF5D7C8, 0, timeMix()), lpM(mixW, dp(292), 0, 0, 14, 0));
        mixes.addView(mixCard("For You\nNow", "TUNED TO RIGHT NOW", 0xFF2C3550, 0xFF141A2C,
                0xFFAEC6FF, 1, forYouMix()), lpM(mixW, dp(292), 0, 0, 14, 0));
        mixes.addView(mixCard("Rediscover", "FROM YOUR PAST", 0xFF3A2438, 0xFF1D1220,
                0xFFF2B8D8, 2, rediscoverMix()), lpM(mixW, dp(292), 0, 0, 14, 0));
        col.addView(hScrollOf(mixes), lp(-1, -2));

        // daily mixes
        col.addView(sectionHeader(t("Daily mixes"), t("From your routines"), null));
        LinearLayout daily = new LinearLayout(this);
        daily.setOrientation(LinearLayout.HORIZONTAL);
        daily.setPadding(dp(14), dp(6), dp(6), dp(4));
        String[] days = {"Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"};
        int[][] palettes = {{0xFF14532D, 0xFF7FE8A8}, {0xFF5B2A6E, 0xFFF2B8F5},
                {0xFF0E4A5C, 0xFF8FE8F5}, {0xFFF0C078, 0xFFFFFFFF}};
        int today = Calendar.getInstance().get(Calendar.DAY_OF_WEEK) - 1;
        String[] periods = {"Morning", "Afternoon", "Evening", "Night"};
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        for (int i = 0; i < 4; i++) {
            String title = t(days[(today + i) % 7]) + "\n" + t(periods[(hour / 6 + i) % 4]);
            List<Song> mix = seededMix(today * 10 + i, 25);
            int cardW = (int) (getResources().getDisplayMetrics().widthPixels * 0.52f);
            daily.addView(mixCard(title, null, palettes[i][0], Ui.withAlpha(palettes[i][0], 255),
                    palettes[i][1], 3, mix), lpM(cardW, cardW, 0, 0, 14, 0));
        }
        col.addView(hScrollOf(daily), lp(-1, -2));

        addChipSection(col, t("On repeat"), byPlayCount());
        addChipSection(col, t("Top tracks"), byPlayCount());
        addChipSection(col, t("Recently added songs"), recentAdded());

        // recently played albums
        List<String> recentAlbums = new ArrayList<>();
        for (Song s : historySongs()) if (!recentAlbums.contains(s.album)) recentAlbums.add(s.album);
        if (recentAlbums.isEmpty())
            for (String a : grouped(true).keySet()) { recentAlbums.add(a); if (recentAlbums.size() >= 6) break; }
        if (!recentAlbums.isEmpty()) {
            col.addView(sectionHeader(t("Recently played albums"), null,
                    v -> goLibrary(2)));
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(dp(14), dp(8), dp(6), dp(4));
            int cardW = (int) (getResources().getDisplayMetrics().widthPixels * 0.44f);
            for (String album : recentAlbums) {
                List<Song> list = grouped(true).get(album);
                if (list != null) row.addView(albumCard(album, list, cardW), lpM(cardW, -2, 0, 0, 14, 0));
            }
            col.addView(hScrollOf(row), lp(-1, -2));
        }
        // recent artists
        List<String> recentArtists = new ArrayList<>();
        for (Song s : historySongs()) if (!recentArtists.contains(s.artist)) recentArtists.add(s.artist);
        if (recentArtists.isEmpty())
            for (String a : grouped(false).keySet()) { recentArtists.add(a); if (recentArtists.size() >= 6) break; }
        if (!recentArtists.isEmpty()) {
            col.addView(sectionHeader(t("Recent Artists"), null, v -> goLibrary(3)));
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(dp(14), dp(8), dp(6), dp(4));
            int cardW = (int) (getResources().getDisplayMetrics().widthPixels * 0.44f);
            for (String artist : recentArtists) {
                List<Song> list = grouped(false).get(artist);
                if (list != null) row.addView(artistCard(artist, list, cardW), lpM(cardW, -2, 0, 0, 14, 0));
            }
            col.addView(hScrollOf(row), lp(-1, -2));
        }
        if (store.showStats()) col.addView(statsCard(), lpM(-1, -2, 14, 22, 14, 6));
        return scrollOf(col);
    }
    LinearLayout.LayoutParams weightLp() {
        LinearLayout.LayoutParams p = lp(0, -2); p.weight = 1; return p;
    }
    View circleButton(String icon, String label, int bg, int fg, View.OnClickListener click) {
        LinearLayout cell = new LinearLayout(this);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(Gravity.CENTER_HORIZONTAL);
        FrameLayout circle = new FrameLayout(this);
        circle.setBackground(Ui.glassTint(this, 28, bg, true));
        Ui.elevate(circle, 5);
        IconView iv = new IconView(this, icon, fg);
        FrameLayout.LayoutParams ip = new FrameLayout.LayoutParams(dp(24), dp(24));
        ip.gravity = Gravity.CENTER;
        circle.addView(iv, ip);
        cell.addView(circle, lp(dp(56), dp(56)));
        TextView t = Ui.text(this, t(label), 13, Ui.HEAD, false);
        t.setGravity(Gravity.CENTER);
        cell.addView(t, lpM(-2, -2, 0, 8, 0, 0));
        cell.setOnClickListener(click);
        ripple(cell);
        return cell;
    }
    String timeMixTitle() {
        int h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (h < 5) return t("Late Night\nMix");
        if (h < 12) return t("Morning\nMix");
        if (h < 17) return t("Afternoon\nMix");
        if (h < 21) return t("Evening\nMix");
        return t("Late Night\nMix");
    }
    List<Song> timeMix() { return seededMix(Calendar.getInstance().get(Calendar.HOUR_OF_DAY), 30); }
    List<Song> forYouMix() {
        List<Song> out = new ArrayList<>();
        for (Song s : byPlayCount()) { out.add(s); if (out.size() >= 15) break; }
        for (Song s : favourites()) if (!out.contains(s)) out.add(s);
        if (out.isEmpty()) out = seededMix(7, 30);
        return out;
    }
    List<Song> rediscoverMix() {
        List<Song> copy = new ArrayList<>(songs);
        copy.sort((a, b) -> Integer.compare(store.playCount(a.id), store.playCount(b.id)));
        return copy.size() > 30 ? copy.subList(0, 30) : copy;
    }
    List<Song> seededMix(int seed, int max) {
        List<Song> copy = new ArrayList<>(songs);
        Collections.shuffle(copy, new Random(seed * 7919L + songs.size()));
        return copy.size() > max ? new ArrayList<>(copy.subList(0, max)) : copy;
    }
    View mixCard(String title, String eyebrow, int c1, int c2, int accentColor,
                 int variant, List<Song> mix) {
        FrameLayout card = new FrameLayout(this);
        Ui.elevate(card, 7);
        card.addView(new Ui.MixArt(this, c1, c2, accentColor, variant),
                new FrameLayout.LayoutParams(-1, -1));
        if (Ui.liquid()) {
            View frame = new View(this);
            frame.setBackground(Ui.glassFrame(this, 26, accentColor));
            card.addView(frame, new FrameLayout.LayoutParams(-1, -1));
        }
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setPadding(dp(22), 0, dp(16), dp(22));
        if (eyebrow != null) {
            TextView e = Ui.text(this, t(eyebrow), 11.5f, Ui.withAlpha(0xFFFFFFFF, 200), false);
            e.setLetterSpacing(0.12f);
            texts.addView(e, lpM(-2, -2, 0, 0, 0, 8));
        }
        TextView t = Ui.text(this, t(title), 27, 0xFFFFFFFF, true);
        t.setLineSpacing(dp(2), 1f);
        texts.addView(t, lp(-2, -2));
        FrameLayout.LayoutParams tp = new FrameLayout.LayoutParams(-1, -2);
        tp.gravity = Gravity.BOTTOM;
        card.addView(texts, tp);
        card.setOnClickListener(v -> {
            if (mix == null || mix.isEmpty()) toast(t("No songs"));
            else playSongs(mix, 0);
        });
        card.setOnLongClickListener(v -> {
            openDetail(title.replace("\n", " "), mix == null ? new ArrayList<>() : mix);
            return true;
        });
        ripple(card);
        return card;
    }
    View sectionHeader(String title, String subtitle, View.OnClickListener arrowClick) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(18), dp(20), dp(18), dp(2));
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.addView(Ui.text(this, t(title), 16.5f, Ui.HEAD, true), lp(-2, -2));
        if (subtitle != null)
            texts.addView(Ui.text(this, t(subtitle), 12.5f, Ui.HEAD_MUTED, false), lpM(-2, -2, 0, 3, 0, 0));
        row.addView(texts, lp(0, -2));
        ((LinearLayout.LayoutParams) texts.getLayoutParams()).weight = 1;
        if (arrowClick != null) {
            TextView seeAll = Ui.text(this, t("See All"), 12.5f, Ui.MUTED, false);
            seeAll.setPadding(dp(10), dp(8), dp(2), dp(8));
            seeAll.setOnClickListener(arrowClick);
            row.addView(seeAll, lp(-2, -2));
        }
        return row;
    }
    void addChipSection(LinearLayout col, String title, List<Song> list) {
        if (list.isEmpty()) return;
        List<Song> top = list.size() > 12 ? list.subList(0, 12) : list;
        col.addView(sectionHeader(title, null, v -> openDetail(title, list)));
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(dp(14), dp(10), dp(6), dp(2));
        int chipW = (int) (getResources().getDisplayMetrics().widthPixels * 0.78f);
        for (int i = 0; i < top.size(); i += 2) {
            LinearLayout pair = new LinearLayout(this);
            pair.setOrientation(LinearLayout.VERTICAL);
            pair.addView(songChip(top.get(i), list), lpM(chipW, -2, 0, 0, 12, 12));
            if (i + 1 < top.size())
                pair.addView(songChip(top.get(i + 1), list), lpM(chipW, -2, 0, 0, 12, 0));
            row.addView(pair, lp(-2, -2));
        }
        col.addView(hScrollOf(row), lp(-1, -2));
    }
    View songChip(Song s, List<Song> context) {
        LinearLayout chip = new LinearLayout(this);
        chip.setOrientation(LinearLayout.HORIZONTAL);
        chip.setGravity(Gravity.CENTER_VERTICAL);
        chip.setBackground(Ui.glass(this, 22));
        Ui.elevate(chip, 4);
        chip.setPadding(dp(13), dp(13), dp(13), dp(13));
        chip.addView(artView(s, 42, false), lp(dp(42), dp(42)));
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView t = Ui.text(this, s.title, 15, Ui.TEXT, false);
        t.setSingleLine(true); t.setEllipsize(TextUtils.TruncateAt.END);
        TextView a = Ui.text(this, s.artist, 13.5f, Ui.MUTED, false);
        a.setSingleLine(true);
        texts.addView(t, lp(-1, -2));
        texts.addView(a, lpM(-1, -2, 0, 4, 0, 0));
        chip.addView(texts, lpM(0, -2, 14, 0, 0, 0));
        ((LinearLayout.LayoutParams) texts.getLayoutParams()).weight = 1;
        chip.setOnClickListener(v -> playSongs(context, context.indexOf(s)));
        ripple(chip);
        return chip;
    }
    View statsCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(Ui.glass(this, 26, true));
        Ui.elevate(card, 6);
        card.setPadding(dp(20), dp(19), dp(20), dp(20));
        TextView eyebrow = Ui.text(this, t("YOUR LIBRARY"), 12.5f, accent(), true);
        eyebrow.setLetterSpacing(0.14f);
        card.addView(eyebrow, lp(-2, -2));
        card.addView(Ui.text(this, t("Listening stats"), 23, Ui.TEXT, true), lpM(-2, -2, 0, 7, 0, 17));
        long sec = store.listenedSec();
        String listened = (sec / 3600) + "h " + ((sec % 3600) / 60) + "m";
        List<Song> top = byPlayCount();
        String topTrack = (!top.isEmpty() && store.playCount(top.get(0).id) > 0)
                ? top.get(0).title : "—";
        card.addView(statsRow(String.valueOf(store.totalPlays()), "PLAYS", listened, "LISTENED"));
        card.addView(statsRow(String.valueOf(store.exploredCount()), "EXPLORED", topTrack, "TOP TRACK"),
                lpM(-1, -2, 0, 20, 0, 0));
        card.setOnClickListener(v -> openStats());
        ripple(card);
        return card;
    }
    View statsRow(String v1, String l1, String v2, String l2) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.addView(statCell(v1, l1), weightLp());
        row.addView(statCell(v2, l2), weightLp());
        return row;
    }
    View statCell(String value, String label) {
        LinearLayout cell = new LinearLayout(this);
        cell.setOrientation(LinearLayout.VERTICAL);
        TextView v = Ui.text(this, value, 22, Ui.TEXT, true);
        v.setSingleLine(true); v.setEllipsize(TextUtils.TruncateAt.END);
        cell.addView(v, lp(-1, -2));
        TextView l = Ui.text(this, label, 11.5f, Ui.MUTED, false);
        l.setLetterSpacing(0.12f);
        cell.addView(l, lpM(-2, -2, 0, 5, 0, 0));
        return cell;
    }
    void openStats() {
        detailTitle = "Listening stats";
        detailSongs = byPlayCount();
        detailPlaylist = null; detailExtraAction = null; detailExtraLabel = null;
        screen = DETAIL; render();
    }

    // ---------- shared list pieces ----------
    TextView pillButton(String label, boolean filled) {
        TextView t = Ui.text(this, t(label), 14.5f, filled ? Ui.ON_ACCENT : Ui.TEXT, true);
        t.setGravity(Gravity.CENTER);
        t.setBackground(filled ? Ui.accentGlass(this, 23) : Ui.glass(this, 23));
        Ui.elevate(t, filled ? 5 : 3);
        t.setPadding(dp(20), dp(11), dp(20), dp(11));
        ripple(t);
        return t;
    }
    View sortPill() {
        TextView t = Ui.text(this, "NAME  " + (sortAsc ? "↑" : "↓"), 13.5f, Ui.TEXT, true);
        t.setLetterSpacing(0.08f);
        t.setGravity(Gravity.CENTER);
        t.setBackground(Ui.glass(this, 23));
        Ui.elevate(t, 3);
        t.setPadding(dp(18), dp(11), dp(18), dp(11));
        t.setOnClickListener(v -> { sortAsc = !sortAsc; render(); });
        ripple(t);
        return t;
    }
    View roundIconButton(String icon, View.OnClickListener click) {
        FrameLayout f = new FrameLayout(this);
        f.setBackground(Ui.glass(this, 22));
        Ui.elevate(f, 3);
        IconView iv = new IconView(this, icon, Ui.TEXT);
        FrameLayout.LayoutParams ip = new FrameLayout.LayoutParams(dp(21), dp(21));
        ip.gravity = Gravity.CENTER;
        f.addView(iv, ip);
        f.setLayoutParams(lp(dp(44), dp(44)));
        f.setOnClickListener(click);
        ripple(f);
        return f;
    }
    View listGridToggle(boolean grid, Runnable onList, Runnable onGrid) {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.HORIZONTAL);
        wrap.setBackground(Ui.glass(this, 22));
        Ui.elevate(wrap, 3);
        wrap.setPadding(dp(4), dp(4), dp(4), dp(4));
        wrap.addView(toggleCell("list", !grid, onList), lp(dp(44), dp(36)));
        wrap.addView(toggleCell("grid", grid, onGrid), lp(dp(44), dp(36)));
        return wrap;
    }
    View toggleCell(String icon, boolean selected, Runnable action) {
        FrameLayout f = new FrameLayout(this);
        if (selected) f.setBackground(Ui.glassTint(this, 18, Ui.PILL, false));
        IconView iv = new IconView(this, icon, Ui.TEXT);
        FrameLayout.LayoutParams ip = new FrameLayout.LayoutParams(dp(22), dp(22));
        ip.gravity = Gravity.CENTER;
        f.addView(iv, ip);
        f.setOnClickListener(v -> action.run());
        return f;
    }
    LinearLayout toolbarRow(View left, View... right) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(14), dp(14), dp(14), dp(8));
        row.addView(left, lp(-2, -2));
        View spacer = new View(this);
        row.addView(spacer, lp(0, 1));
        ((LinearLayout.LayoutParams) spacer.getLayoutParams()).weight = 1;
        for (View r : right) row.addView(r, lpM(-2, -2, 10, 0, 0, 0));
        return row;
    }
    List<Song> sortedSongs() {
        List<Song> copy = new ArrayList<>(songs);
        Comparator<Song> cmp = (a, b) -> a.title.compareToIgnoreCase(b.title);
        copy.sort(sortAsc ? cmp : cmp.reversed());
        return copy;
    }
    View songRow(Song s, List<Song> context) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(Ui.liquid() ? Ui.liquidGlass(this, 24, Ui.rimTint((int) s.id))
                : Ui.glass(this, 20));
        Ui.elevate(row, 4);
        row.setPadding(dp(10), dp(9), dp(8), dp(9));
        boolean isCurrent = currentSong() != null && currentSong().id == s.id;
        row.addView(artView(s, 48, false), lp(dp(48), dp(48)));
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView t = Ui.text(this, s.title, 14.5f, isCurrent ? Ui.PINK : Ui.TEXT, isCurrent);
        t.setSingleLine(true); t.setEllipsize(TextUtils.TruncateAt.END);
        TextView a = Ui.text(this, s.artist + "  ·  " + Song.fmt(s.duration), 12.5f, Ui.MUTED, false);
        a.setSingleLine(true); a.setEllipsize(TextUtils.TruncateAt.END);
        texts.addView(t, lp(-1, -2));
        texts.addView(a, lpM(-1, -2, 0, 3, 0, 0));
        row.addView(texts, lpM(0, -2, 12, 0, 6, 0));
        ((LinearLayout.LayoutParams) texts.getLayoutParams()).weight = 1;
        if (isCurrent) {
            Ui.EqBars eq = new Ui.EqBars(this);
            eq.playing = isPlaying();
            eq.setTag("eqbars");
            row.addView(eq, lpM(dp(24), dp(18), 0, 0, 6, 0));
        }
        FrameLayout playBtn = glassIconBtn(isCurrent && isPlaying() ? "pause" : "play", 34,
                v -> {
                    if (isCurrent && PlayerService.instance != null) PlayerService.instance.toggle();
                    else playSongs(context, context.indexOf(s));
                });
        row.addView(playBtn, lp(dp(34), dp(34)));
        IconView dots = new IconView(this, "dots", Ui.MUTED);
        dots.setPadding(dp(8), dp(8), dp(8), dp(8));
        dots.setOnClickListener(v -> songMenu(s, context));
        row.addView(dots, lp(dp(36), dp(44)));
        row.setOnClickListener(v -> playSongs(context, context.indexOf(s)));
        ripple(row);
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setPadding(dp(16), dp(5), dp(16), dp(5));
        wrap.addView(row, lp(-1, -2));
        return wrap;
    }
    View albumCard(String album, List<Song> list, int widthPx) {
        LinearLayout cell = new LinearLayout(this);
        cell.setOrientation(LinearLayout.VERTICAL);
        FrameLayout art = new FrameLayout(this);
        Song first = list.isEmpty() ? null : list.get(0);
        FrameLayout artInner = artView(first, 100, false);
        art.addView(artInner, new FrameLayout.LayoutParams(-1, -1));
        IconView dots = new IconView(this, "dots", 0xFFFFFFFF);
        dots.setPadding(dp(8), dp(8), dp(8), dp(8));
        FrameLayout.LayoutParams dp2 = new FrameLayout.LayoutParams(dp(40), dp(40));
        dp2.gravity = Gravity.TOP | Gravity.END;
        art.addView(dots, dp2);
        dots.setOnClickListener(v -> collectionMenu(album, list));
        FrameLayout playBtn = new FrameLayout(this);
        if (Ui.liquid()) playBtn.setBackground(Ui.liquidGlassColor(this, 20, Ui.ACCENT, true));
        else {
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL); g.setColor(Ui.withAlpha(0xFFFFFFFF, 120));
            g.setStroke(Math.max(1, dp(1)), Ui.withAlpha(0xFFFFFFFF, 180));
            playBtn.setBackground(g);
        }
        IconView play = new IconView(this, "play", 0xFFFFFFFF);
        FrameLayout.LayoutParams pp = new FrameLayout.LayoutParams(dp(20), dp(20));
        pp.gravity = Gravity.CENTER;
        playBtn.addView(play, pp);
        FrameLayout.LayoutParams pb = new FrameLayout.LayoutParams(dp(40), dp(40));
        pb.gravity = Gravity.BOTTOM | Gravity.START;
        pb.setMargins(dp(12), 0, 0, dp(12));
        art.addView(playBtn, pb);
        playBtn.setOnClickListener(v -> playSongs(list, 0));
        cell.addView(art, lp(widthPx, widthPx));
        TextView t = Ui.text(this, album, 15, Ui.HEAD, false);
        t.setSingleLine(true); t.setEllipsize(TextUtils.TruncateAt.END);
        cell.addView(t, lpM(-1, -2, 2, 10, 2, 0));
        TextView a = Ui.text(this, list.isEmpty() ? "" : list.get(0).artist, 13.5f, Ui.HEAD_MUTED, false);
        a.setSingleLine(true);
        cell.addView(a, lpM(-1, -2, 2, 3, 2, 0));
        cell.setOnClickListener(v -> openDetail(album, list));
        ripple(cell);
        return cell;
    }
    View artistCard(String artist, List<Song> list, int widthPx) {
        LinearLayout cell = new LinearLayout(this);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(Gravity.CENTER_HORIZONTAL);
        Song first = list.isEmpty() ? null : list.get(0);
        FrameLayout art = artView(first, 100, true);
        cell.addView(art, lp(widthPx, widthPx));
        TextView t = Ui.text(this, artist, 15, Ui.HEAD, false);
        t.setGravity(Gravity.CENTER);
        t.setSingleLine(true); t.setEllipsize(TextUtils.TruncateAt.END);
        cell.addView(t, lpM(-1, -2, 2, 12, 2, 0));
        TextView c = Ui.text(this, list.size() + (list.size() == 1 ? " song" : " songs"),
                13, Ui.HEAD_MUTED, false);
        c.setGravity(Gravity.CENTER);
        cell.addView(c, lpM(-1, -2, 2, 3, 2, 0));
        cell.setOnClickListener(v -> openDetail(artist, list));
        ripple(cell);
        return cell;
    }
    View gridOf(List<View> cells, int columns) {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(14), dp(8), dp(14), dp(8));
        int screenW = getResources().getDisplayMetrics().widthPixels;
        int cellW = (screenW - dp(28) - dp(14) * (columns - 1)) / columns;
        for (int i = 0; i < cells.size(); i += columns) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            for (int j = 0; j < columns; j++) {
                if (i + j < cells.size())
                    row.addView(cells.get(i + j), lpM(cellW, -2, 0, 0, j < columns - 1 ? 14 : 0, 22));
                else {
                    View spacer = new View(this);
                    row.addView(spacer, lpM(cellW, 1, 0, 0, j < columns - 1 ? 14 : 0, 22));
                }
            }
            col.addView(row, lp(-1, -2));
        }
        return col;
    }

    View collectionRow(String name, List<Song> list, boolean artist) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(Ui.liquid() ? Ui.liquidGlass(this, 24, Ui.rimTint(name.hashCode()))
                : Ui.glass(this, 20));
        Ui.elevate(row, 4);
        row.setPadding(dp(10), dp(9), dp(8), dp(9));
        row.addView(artView(list.isEmpty() ? null : list.get(0), 48, artist), lp(dp(48), dp(48)));
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView t = Ui.text(this, name, 14.5f, Ui.TEXT, true);
        t.setSingleLine(true); t.setEllipsize(TextUtils.TruncateAt.END);
        texts.addView(t, lp(-1, -2));
        texts.addView(Ui.text(this, list.size() + " " + t(list.size() == 1 ? "Song" : "Songs"),
                12.5f, Ui.MUTED, false), lpM(-1, -2, 0, 3, 0, 0));
        row.addView(texts, lpM(0, -2, 12, 0, 6, 0));
        ((LinearLayout.LayoutParams) texts.getLayoutParams()).weight = 1;
        row.addView(glassIconBtn("play", 34, v -> playSongs(list, 0)), lp(dp(34), dp(34)));
        IconView dots = new IconView(this, "dots", Ui.MUTED);
        dots.setPadding(dp(8), dp(8), dp(8), dp(8));
        dots.setOnClickListener(v -> collectionMenu(name, list));
        row.addView(dots, lp(dp(36), dp(44)));
        row.setOnClickListener(v -> openDetail(name, list));
        ripple(row);
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setPadding(dp(16), dp(5), dp(16), dp(5));
        wrap.addView(row, lp(-1, -2));
        return wrap;
    }
    void openPlaylist(String name) {
        detailTitle = name;
        detailSongs = songsOf(store.playlistSongs(name));
        detailPlaylist = name;
        detailExtraLabel = "Add songs";
        detailExtraAction = () -> addSongsDialog(name);
        screen = DETAIL; render();
    }
    View detailScreen() {
        LinearLayout col = column(0, 0);
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(8), dp(12), dp(14), dp(4));
        IconView back = new IconView(this, "back", Ui.HEAD);
        back.setPadding(dp(13), dp(13), dp(13), dp(13));
        back.setOnClickListener(v -> { screen = lastTab; render(); });
        header.addView(back, lp(dp(48), dp(48)));
        TextView title = Ui.text(this, t(detailTitle), 21, Ui.HEAD, true);
        title.setSingleLine(true); title.setEllipsize(TextUtils.TruncateAt.END);
        header.addView(title, lpM(0, -2, 6, 0, 0, 0));
        ((LinearLayout.LayoutParams) title.getLayoutParams()).weight = 1;
        col.addView(header, lp(-1, -2));
        if (detailTitle.equals("Listening stats")) {
            col.addView(statsCard(), lpM(-1, -2, 14, 14, 14, 6));
            col.addView(sectionHeader(t("Top tracks"), null, null));
        }
        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setPadding(dp(14), dp(12), dp(14), dp(10));
        TextView playAll = pillButton(t("Play all"), true);
        playAll.setOnClickListener(v -> playSongs(detailSongs, 0));
        actions.addView(playAll, lp(-2, -2));
        TextView shuffleBtn = pillButton(t("Shuffle"), false);
        shuffleBtn.setOnClickListener(v -> playShuffled(detailSongs));
        actions.addView(shuffleBtn, lpM(-2, -2, 10, 0, 0, 0));
        if (detailExtraLabel != null) {
            TextView extra = pillButton(t(detailExtraLabel), false);
            extra.setOnClickListener(v -> detailExtraAction.run());
            actions.addView(extra, lpM(-2, -2, 10, 0, 0, 0));
        }
        col.addView(actions, lp(-1, -2));
        col.addView(Ui.text(this, detailSongs.size() + " " + t(detailSongs.size() == 1 ? "Song" : "Songs"), 13.5f, Ui.HEAD_MUTED, false),
                lpM(-2, -2, 16, 2, 0, 8));
        if (detailSongs.isEmpty())
            col.addView(emptyText("No songs here yet."));
        for (Song s : detailSongs) col.addView(songRow(s, detailSongs), lp(-1, -2));
        return scrollOf(col);
    }

    // ---------- drawer ----------
    void buildDrawer() {
        if (drawerWrap != null) root.removeView(drawerWrap);
        drawerWrap = new FrameLayout(this);
        drawerWrap.setVisibility(View.GONE);
        View scrim = new View(this);
        scrim.setBackgroundColor(Ui.withAlpha(0xFF000000, 140));
        scrim.setOnClickListener(v -> drawerWrap.setVisibility(View.GONE));
        drawerWrap.addView(scrim, new FrameLayout.LayoutParams(-1, -1));
        drawerPanel = new LinearLayout(this);
        drawerPanel.setOrientation(LinearLayout.VERTICAL);
        drawerPanel.setBackground(panelGlass(0)); Ui.elevate(drawerPanel, 10);
        int panelW = (int) (getResources().getDisplayMetrics().widthPixels * 0.84f);
        FrameLayout.LayoutParams pp = new FrameLayout.LayoutParams(panelW, -1);
        pp.gravity = Gravity.START;
        drawerWrap.addView(drawerPanel, pp);
        root.addView(drawerWrap, new FrameLayout.LayoutParams(-1, -1));
    }
    void openDrawer() {
        drawerPanel.removeAllViews();
        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(20), dp(18), dp(20), dp(22));
        // close X (reference top-left)
        IconView close = new IconView(this, "x", Ui.TEXT);
        close.setPadding(dp(9), dp(9), dp(9), dp(9));
        close.setOnClickListener(v -> drawerWrap.setVisibility(View.GONE));
        col.addView(close, lp(dp(42), dp(42)));
        // profile: round avatar, name, Premium
        FrameLayout avatar = new FrameLayout(this);
        avatar.setBackground(Ui.glass(this, 31, true));
        Ui.elevate(avatar, 6);
        ImageView av = logoView(52);
        FrameLayout.LayoutParams avp = new FrameLayout.LayoutParams(dp(52), dp(52));
        avp.gravity = Gravity.CENTER;
        avatar.addView(av, avp);
        avatar.setOnClickListener(v -> { drawerWrap.setVisibility(View.GONE); openAbout(); });
        col.addView(avatar, lpM(dp(62), dp(62), 2, 16, 0, 0));
        col.addView(Ui.text(this, t("ShaHin RaHman"), 18, Ui.TEXT, true), lpM(-2, -2, 2, 14, 0, 0));
        LinearLayout prem = new LinearLayout(this);
        prem.setOrientation(LinearLayout.HORIZONTAL);
        prem.setGravity(Gravity.CENTER_VERTICAL);
        prem.addView(new IconView(this, "crown", accent()), lp(dp(16), dp(16)));
        prem.addView(Ui.text(this, t("Premium"), 13, accent(), true), lpM(-2, -2, 5, 0, 0, 0));
        prem.addView(Ui.text(this, t(" · everything unlocked, free"), 12, Ui.MUTED, false),
                lpM(-2, -2, 0, 0, 0, 0));
        prem.setOnClickListener(v -> { drawerWrap.setVisibility(View.GONE); goTab(PREMIUM); });
        col.addView(prem, lpM(-1, -2, 2, 6, 0, 20));
        // reference menu
        col.addView(drawerItem("note", t("Songs"), String.valueOf(songs.size()), false,
                v -> { drawerWrap.setVisibility(View.GONE); goLibrary(1); }));
        col.addView(drawerItem("artist", t("Artists"), String.valueOf(grouped(false).size()), false,
                v -> { drawerWrap.setVisibility(View.GONE); goLibrary(3); }));
        col.addView(drawerItem("heart", t("Favourite"), String.valueOf(favourites().size()), false,
                v -> { drawerWrap.setVisibility(View.GONE); openDetail("Favorites", favourites()); }));
        col.addView(drawerItem("history", t("Recent history"), String.valueOf(historySongs().size()), false,
                v -> { drawerWrap.setVisibility(View.GONE);
                       openDetail("Recent history", historySongs().isEmpty()
                               ? recentAdded() : historySongs()); }));
        col.addView(drawerItem("download", t("Downloads"), String.valueOf(downloadSongs().size()), false,
                v -> { drawerWrap.setVisibility(View.GONE); openDetail("Downloads", downloadSongs()); }));
        col.addView(drawerItem("disc", t("Albums"), String.valueOf(grouped(true).size()), false,
                v -> { drawerWrap.setVisibility(View.GONE); goLibrary(2); }));
        // extra working tools, same style
        int queueSize = PlayerService.instance != null ? PlayerService.instance.queue.size() : 0;
        col.addView(drawerItem("queue", t("Playing queue"), String.valueOf(queueSize), false,
                v -> { drawerWrap.setVisibility(View.GONE); openQueue(); }));
        col.addView(drawerItem("folder", t("Folders"), String.valueOf(folders().size()), false,
                v -> { drawerWrap.setVisibility(View.GONE); openFolders(); }));
        col.addView(drawerItem("eq", t("Equalizer"), null, false,
                v -> { drawerWrap.setVisibility(View.GONE); openEqualizer(); }));
        col.addView(drawerItem("stats", t("Listening stats"), null, false,
                v -> { drawerWrap.setVisibility(View.GONE); openStats(); }));
        col.addView(drawerItem("refresh", t("Scan media"), null, false, v -> {
            loadLibrary(); drawerWrap.setVisibility(View.GONE); render();
            toast(songs.size() + " " + t("songs found"));
        }));
        col.addView(drawerItem(Ui.MODE == 4 ? "sun" : "moon",
                t(variantName(Ui.MODE)),
                null, false, v -> {
                    drawerWrap.setVisibility(View.GONE);
                    setMode(Ui.MODE >= 7 ? 4 : Ui.MODE + 1);
                }));
        col.addView(drawerItem("palette", t("Themes"), t(variantName(Ui.MODE)), false,
                v -> { drawerWrap.setVisibility(View.GONE); screen = THEMES; render(); }));
        col.addView(drawerItem("settings", t("Settings"), null, false,
                v -> { drawerWrap.setVisibility(View.GONE); screen = SETTINGS; render(); }));
        // Sign Out position -> About (no login in this app)
        LinearLayout aboutRow = new LinearLayout(this);
        aboutRow.setOrientation(LinearLayout.HORIZONTAL);
        aboutRow.setGravity(Gravity.CENTER_VERTICAL);
        aboutRow.setPadding(dp(4), dp(14), dp(4), dp(6));
        aboutRow.addView(new IconView(this, "exit", accent()), lp(dp(22), dp(22)));
        aboutRow.addView(Ui.text(this, t("About"), 15.5f, accent(), true), lpM(-2, -2, 12, 0, 0, 0));
        aboutRow.setOnClickListener(v -> { drawerWrap.setVisibility(View.GONE); openAbout(); });
        ripple(aboutRow);
        col.addView(aboutRow, lpM(-1, -2, 0, 26, 0, 0));
        TextView ver = Ui.text(this, "Duo Music 7.0 · ShaHin RaHman", 12, Ui.FAINT, false);
        col.addView(ver, lpM(-2, -2, 4, 10, 0, 0));
        sv.addView(col, new FrameLayout.LayoutParams(-1, -2));
        drawerPanel.addView(sv, lp(-1, -1));
        drawerWrap.setVisibility(View.VISIBLE);
        drawerWrap.bringToFront();
    }
    List<Song> downloadSongs() {
        List<Song> out = new ArrayList<>();
        for (Song song : songs) {
            String path = song.path == null ? "" : song.path.toLowerCase();
            if (path.contains("download") || song.folder.toLowerCase().contains("download"))
                out.add(song);
        }
        return out.isEmpty() ? recentAdded() : out;
    }
    View drawerItem(String icon, String label, String count, boolean selected,
                    View.OnClickListener click) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        if (selected) row.setBackground(Ui.glass(this, 22, true));
        row.setPadding(dp(6), dp(8), dp(10), dp(8));
        FrameLayout chip = new FrameLayout(this);
        chip.setBackground(Ui.glass(this, 17, true));
        Ui.elevate(chip, 3);
        IconView iv = new IconView(this, icon, Ui.TEXT);
        FrameLayout.LayoutParams ip = new FrameLayout.LayoutParams(dp(18), dp(18));
        ip.gravity = Gravity.CENTER;
        chip.addView(iv, ip);
        row.addView(chip, lp(dp(34), dp(34)));
        TextView t = Ui.text(this, t(label), 15, Ui.TEXT, selected);
        row.addView(t, lpM(0, -2, 14, 0, 0, 0));
        ((LinearLayout.LayoutParams) t.getLayoutParams()).weight = 1;
        if (count != null) row.addView(Ui.text(this, count, 12.5f, Ui.MUTED, false), lp(-2, -2));
        row.setOnClickListener(click);
        ripple(row);
        return row;
    }
    void openFolders() {
        LinearLayout col = column(0, 0);
        // reuse detail screen shell via a custom list in content
        detailTitle = "Folders";
        detailSongs = new ArrayList<>();
        detailPlaylist = null; detailExtraAction = null; detailExtraLabel = null;
        screen = DETAIL;
        // build manually after render override
        contentFrame.removeAllViews();
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(8), dp(12), dp(14), dp(4));
        IconView back = new IconView(this, "back", Ui.HEAD);
        back.setPadding(dp(13), dp(13), dp(13), dp(13));
        back.setOnClickListener(v -> { screen = lastTab; render(); });
        header.addView(back, lp(dp(48), dp(48)));
        header.addView(Ui.text(this, t("Folders"), 21, Ui.HEAD, true), lpM(-2, -2, 6, 0, 0, 0));
        col.addView(header, lp(-1, -2));
        Map<String, List<Song>> map = folders();
        if (map.isEmpty()) col.addView(emptyText("No folders found."));
        for (Map.Entry<String, List<Song>> e : map.entrySet()) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(Ui.liquid() ? Ui.liquidGlass(this, 24, Ui.rimTint(e.getKey().hashCode()))
                    : Ui.glass(this, 20));
            Ui.elevate(row, 4);
            row.setPadding(dp(16), dp(14), dp(16), dp(14));
            row.addView(new IconView(this, "folder", accent()), lp(dp(26), dp(26)));
            LinearLayout texts = new LinearLayout(this);
            texts.setOrientation(LinearLayout.VERTICAL);
            TextView t = Ui.text(this, e.getKey(), 15.5f, Ui.TEXT, false);
            t.setSingleLine(true); t.setEllipsize(TextUtils.TruncateAt.END);
            texts.addView(t, lp(-1, -2));
            texts.addView(Ui.text(this, e.getValue().size() + " " + t("songs"), 13.5f, Ui.MUTED, false),
                    lpM(-1, -2, 0, 4, 0, 0));
            row.addView(texts, lpM(0, -2, 16, 0, 0, 0));
            ((LinearLayout.LayoutParams) texts.getLayoutParams()).weight = 1;
            final List<Song> list = e.getValue();
            final String name = e.getKey();
            row.setOnClickListener(v -> openDetail(name, list));
            ripple(row);
            col.addView(row, lpM(-1, -2, 16, 5, 16, 5));
        }
        contentFrame.addView(scrollOf(col), new FrameLayout.LayoutParams(-1, -1));
        buildBottomNav(); refreshMini();
    }
    void openQueue() { openAllTracks(); }
    FrameLayout allTracksWrap, lyricsWrap;
    void openAllTracks() {
        if (PlayerService.instance == null || PlayerService.instance.queue.isEmpty()) {
            toast(t("Queue is empty, play a song first"));
            return;
        }
        List<Song> queue = new ArrayList<>(PlayerService.instance.queue);
        Song cur = currentSong();
        if (allTracksWrap != null) root.removeView(allTracksWrap);
        allTracksWrap = new FrameLayout(this);
        allTracksWrap.addView(new Ui.AmbientBg(this), new FrameLayout.LayoutParams(-1, -1));
        LinearLayout main = new LinearLayout(this);
        main.setOrientation(LinearLayout.VERTICAL);
        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(20), dp(14), dp(20), dp(18));
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(smallRoundBtn("grid", Ui.TEXT, v -> {
            allTracksWrap.setVisibility(View.GONE); openDrawer();
        }), lp(dp(42), dp(42)));
        TextView head = Ui.text(this, t("All Tracks"), 13.5f, Ui.HEAD_MUTED, true);
        head.setGravity(Gravity.CENTER);
        top.addView(head, lp(0, -2));
        ((LinearLayout.LayoutParams) head.getLayoutParams()).weight = 1;
        top.addView(smallRoundBtn("search", Ui.TEXT, v -> openSearch()), lp(dp(42), dp(42)));
        col.addView(top, lp(-1, -2));
        // round artist circles row
        LinearLayout circles = new LinearLayout(this);
        circles.setOrientation(LinearLayout.HORIZONTAL);
        circles.setPadding(dp(2), dp(18), dp(2), dp(6));
        Map<String, List<Song>> artists = grouped(false);
        int shownArtists = 0;
        for (Map.Entry<String, List<Song>> e : artists.entrySet()) {
            if (shownArtists++ >= 10) break;
            FrameLayout cell = new FrameLayout(this);
            cell.addView(artView(e.getValue().get(0), 56, true), lp(dp(56), dp(56)));
            final String name = e.getKey();
            final List<Song> list = e.getValue();
            cell.setOnClickListener(v -> {
                allTracksWrap.setVisibility(View.GONE); openDetail(name, list);
            });
            circles.addView(cell, lpM(dp(56), dp(56), 0, 0, 12, 0));
        }
        col.addView(hScrollOf(circles), lp(-1, -2));
        if (cur != null) {
            TextView ct = Ui.text(this, cur.title, 17, accent(), true);
            ct.setGravity(Gravity.CENTER);
            ct.setMaxLines(2); ct.setEllipsize(TextUtils.TruncateAt.END);
            col.addView(ct, lpM(-1, -2, 10, 16, 10, 0));
            TextView ca = Ui.text(this, cur.artist, 12.5f, Ui.HEAD_MUTED, false);
            ca.setGravity(Gravity.CENTER);
            col.addView(ca, lpM(-1, -2, 10, 4, 10, 0));
            LinearLayout act = new LinearLayout(this);
            act.setOrientation(LinearLayout.HORIZONTAL);
            act.setGravity(Gravity.CENTER);
            FrameLayout fav = smallRoundBtn(store.isFav(cur.id) ? "heartFill" : "heart",
                    store.isFav(cur.id) ? 0xFFFFFFFF : Ui.MUTED, v -> {
                        store.toggleFav(cur.id);
                        toast(store.isFav(cur.id) ? "Added to Favorites" : "Removed from Favorites");
                        openAllTracks();
                    });
            if (store.isFav(cur.id)) {
                if (Ui.liquid()) fav.setBackground(Ui.liquidGlassColor(this, 23, 0xFFFF4D8D, true));
                else {
                    GradientDrawable g = new GradientDrawable(
                            GradientDrawable.Orientation.TOP_BOTTOM,
                            new int[]{0xFF35C48D, 0xFF149A63});
                    g.setShape(GradientDrawable.OVAL);
                    fav.setBackground(g);
                }
            }
            act.addView(fav, lpM(dp(46), dp(46), 8, 0, 8, 0));
            act.addView(smallRoundBtn(isPlaying() ? "pause" : "play", Ui.TEXT, v -> {
                if (PlayerService.instance != null) PlayerService.instance.toggle();
                handler.postDelayed(this::openAllTracks, 180);
            }), lpM(dp(46), dp(46), 8, 0, 8, 0));
            col.addView(act, lpM(-1, -2, 0, 14, 0, 0));
        }
        col.addView(Ui.text(this, t("Queue"), 13, Ui.HEAD_MUTED, true), lpM(-2, -2, 2, 20, 0, 8));
        for (int i = 0; i < queue.size(); i++) {
            Song song = queue.get(i);
            final int idx = i;
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(Ui.liquid() ? Ui.liquidGlass(this, 22, Ui.rimTint((int) song.id))
                    : Ui.glass(this, 18, cur != null && song.id == cur.id));
            Ui.elevate(row, 3);
            row.setPadding(dp(8), dp(7), dp(4), dp(7));
            row.addView(artView(song, 42, true), lp(dp(42), dp(42)));
            LinearLayout texts = new LinearLayout(this);
            texts.setOrientation(LinearLayout.VERTICAL);
            TextView t = Ui.text(this, song.title, 14.5f,
                    cur != null && song.id == cur.id ? Ui.PINK : Ui.TEXT,
                    cur != null && song.id == cur.id);
            t.setSingleLine(true); t.setEllipsize(TextUtils.TruncateAt.END);
            texts.addView(t, lp(-1, -2));
            texts.addView(Ui.text(this, song.artist + " · " + Song.fmt(song.duration),
                    12, Ui.MUTED, false), lpM(-1, -2, 0, 3, 0, 0));
            row.addView(texts, lpM(0, -2, 12, 0, 6, 0));
            ((LinearLayout.LayoutParams) texts.getLayoutParams()).weight = 1;
            IconView info = new IconView(this, "info", Ui.MUTED);
            info.setPadding(dp(8), dp(8), dp(8), dp(8));
            info.setOnClickListener(v -> songDetails(song));
            row.addView(info, lp(dp(38), dp(42)));
            IconView add = new IconView(this, "plus", Ui.MUTED);
            add.setPadding(dp(8), dp(8), dp(8), dp(8));
            add.setOnClickListener(v -> addToPlaylistDialog(song));
            row.addView(add, lp(dp(38), dp(42)));
            row.setOnClickListener(v -> playSongs(queue, idx));
            ripple(row);
            col.addView(row, lpM(-1, -2, 0, 4, 0, 4));
        }
        sv.addView(col, new FrameLayout.LayoutParams(-1, -2));
        main.addView(sv, lp(-1, 0));
        ((LinearLayout.LayoutParams) sv.getLayoutParams()).weight = 1;
        // bottom glass mini sheet: lyrics + seek + controls
        LinearLayout sheet = new LinearLayout(this);
        sheet.setOrientation(LinearLayout.VERTICAL);
        sheet.setBackground(Ui.glass(this, 26, true));
        Ui.elevate(sheet, 9);
        sheet.setPadding(dp(20), dp(14), dp(20), dp(16));
        TextView lyr = Ui.text(this, t("Tap for full lyrics"), 12.5f, Ui.MUTED, false);
        lyr.setGravity(Gravity.CENTER);
        lyr.setOnClickListener(v -> openLyrics());
        sheet.addView(lyr, lp(-1, -2));
        if (cur != null) {
            SeekBar seek = new SeekBar(this);
            seek.setMax((int) Math.max(1, cur.duration));
            seek.getProgressDrawable().setTint(accent());
            seek.getThumb().setTint(accent());
            if (PlayerService.instance != null)
                seek.setProgress(PlayerService.instance.position());
            seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                public void onProgressChanged(SeekBar sb, int prog, boolean fromUser) {}
                public void onStartTrackingTouch(SeekBar sb) {}
                public void onStopTrackingTouch(SeekBar sb) {
                    if (PlayerService.instance != null)
                        PlayerService.instance.seekTo(sb.getProgress());
                }
            });
            sheet.addView(seek, lpM(-1, -2, 0, 8, 0, 0));
        }
        LinearLayout controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.HORIZONTAL);
        controls.setGravity(Gravity.CENTER_VERTICAL);
        IconView sh = new IconView(this, "shuffle", store.shuffle() ? Ui.PINK : Ui.TEXT);
        sh.setPadding(dp(10), dp(10), dp(10), dp(10));
        sh.setOnClickListener(v -> {
            store.setShuffle(!store.shuffle());
            sh.setColor(store.shuffle() ? Ui.PINK : Ui.TEXT); sh.invalidate();
            toast(t(store.shuffle() ? "Shuffle on" : "Shuffle off"));
        });
        controls.addView(sh, weightLp2(dp(44)));
        IconView prev = new IconView(this, "prev", Ui.HEAD);
        prev.setPadding(dp(10), dp(10), dp(10), dp(10));
        prev.setOnClickListener(v -> { if (PlayerService.instance != null) PlayerService.instance.prev(); });
        controls.addView(prev, weightLp2(dp(48)));
        FrameLayout playBtn = new FrameLayout(this);
        if (Ui.liquid()) {
            playBtn.setBackground(Ui.liquidGlassColor(this, 28, Ui.ACCENT, true));
        } else {
            GradientDrawable pg = new GradientDrawable(
                    GradientDrawable.Orientation.TOP_BOTTOM,
                    Ui.MODE == 3 ? new int[]{0xFFE4FF7A, 0xFFC6E83E}
                            : new int[]{0xFF12805C, 0xFF0A5C3E});
            pg.setShape(GradientDrawable.OVAL);
            playBtn.setBackground(pg);
        }
        Ui.elevate(playBtn, 7);
        IconView playIcon = new IconView(this, isPlaying() ? "pause" : "play", 0xFFFFFFFF);
        FrameLayout.LayoutParams pip = new FrameLayout.LayoutParams(dp(23), dp(23));
        pip.gravity = Gravity.CENTER;
        playBtn.addView(playIcon, pip);
        playBtn.setOnClickListener(v -> {
            if (PlayerService.instance != null) PlayerService.instance.toggle();
            handler.postDelayed(this::openAllTracks, 180);
        });
        LinearLayout playWrap = new LinearLayout(this);
        playWrap.setGravity(Gravity.CENTER);
        playWrap.addView(playBtn, lp(dp(52), dp(52)));
        controls.addView(playWrap, weightLp2(dp(58)));
        IconView next = new IconView(this, "next", Ui.TEXT);
        next.setPadding(dp(10), dp(10), dp(10), dp(10));
        next.setOnClickListener(v -> { if (PlayerService.instance != null) PlayerService.instance.next(true); });
        controls.addView(next, weightLp2(dp(48)));
        IconView vol = new IconView(this, "volume", Ui.TEXT);
        vol.setPadding(dp(10), dp(10), dp(10), dp(10));
        vol.setOnClickListener(v -> volumeDialog());
        controls.addView(vol, weightLp2(dp(44)));
        sheet.addView(controls, lpM(-1, -2, 0, 6, 0, 0));
        main.addView(sheet, lpM(-1, -2, 14, 6, 14, 14));
        allTracksWrap.addView(main, new FrameLayout.LayoutParams(-1, -1));
        root.addView(allTracksWrap, new FrameLayout.LayoutParams(-1, -1));
        allTracksWrap.bringToFront();
    }
    void openLyrics() {
        Song cur = currentSong();
        if (cur == null) { toast(t("Play a song first")); return; }
        if (lyricsWrap != null) root.removeView(lyricsWrap);
        lyricsWrap = new FrameLayout(this);
        lyricsWrap.addView(new Ui.AmbientBg(this), new FrameLayout.LayoutParams(-1, -1));
        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(22), dp(14), dp(22), dp(30));
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(smallRoundBtn("back", Ui.TEXT,
                v -> lyricsWrap.setVisibility(View.GONE)), lp(dp(42), dp(42)));
        TextView head = Ui.text(this, t("Lyrics"), 13.5f, Ui.HEAD_MUTED, true);
        head.setGravity(Gravity.CENTER);
        top.addView(head, lp(0, -2));
        ((LinearLayout.LayoutParams) head.getLayoutParams()).weight = 1;
        top.addView(smallRoundBtn("heart", store.isFav(cur.id) ? Ui.PINK : Ui.MUTED, v -> {
            store.toggleFav(cur.id);
            toast(store.isFav(cur.id) ? "Added to Favorites" : "Removed from Favorites");
            openLyrics();
        }), lp(dp(42), dp(42)));
        col.addView(top, lp(-1, -2));
        LinearLayout artWrap = new LinearLayout(this);
        artWrap.setGravity(Gravity.CENTER_HORIZONTAL);
        artWrap.addView(artView(cur, 120, true), lp(dp(120), dp(120)));
        col.addView(artWrap, lpM(-1, -2, 0, 22, 0, 0));
        TextView t = Ui.text(this, cur.title, 19, Ui.HEAD, true);
        t.setGravity(Gravity.CENTER);
        col.addView(t, lpM(-1, -2, 6, 18, 6, 0));
        TextView a = Ui.text(this, cur.artist + " · " + cur.album, 13.5f, Ui.HEAD_MUTED, false);
        a.setGravity(Gravity.CENTER);
        col.addView(a, lpM(-1, -2, 6, 6, 6, 0));
        String lyrics = null;
        try {
            android.media.MediaMetadataRetriever mmr =
                    new android.media.MediaMetadataRetriever();
            mmr.setDataSource(this, cur.uri);
            lyrics = mmr.extractMetadata(
                    android.media.MediaMetadataRetriever.METADATA_KEY_WRITER);
            mmr.release();
        } catch (Exception ignored) {}
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(Ui.glass(this, 24, true));
        Ui.elevate(card, 5);
        card.setPadding(dp(20), dp(20), dp(20), dp(20));
        if (lyrics != null && lyrics.trim().length() > 40) {
            TextView lv = Ui.text(this, lyrics.trim(), 15.5f, Ui.TEXT, false);
            lv.setLineSpacing(dp(6), 1f);
            card.addView(lv, lp(-1, -2));
        } else {
            TextView lv = Ui.text(this,
                    t("Lyrics not available offline for this song.") + "\n\n"
                            + t("Song details are shown below.")
                            + "",
                    15, Ui.MUTED, false);
            lv.setGravity(Gravity.CENTER);
            lv.setLineSpacing(dp(5), 1f);
            card.addView(lv, lp(-1, -2));
        }
        col.addView(card, lpM(-1, -2, 0, 22, 0, 0));
        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.CENTER);
        TextView add = pillButton(t("Add to playlist"), false);
        add.setOnClickListener(v -> addToPlaylistDialog(cur));
        actions.addView(add, lp(-2, -2));
        TextView det = pillButton(t("Details"), false);
        det.setOnClickListener(v -> songDetails(cur));
        actions.addView(det, lpM(-2, -2, 10, 0, 0, 0));
        col.addView(actions, lpM(-1, -2, 0, 18, 0, 0));
        sv.addView(col, new FrameLayout.LayoutParams(-1, -2));
        lyricsWrap.addView(sv, new FrameLayout.LayoutParams(-1, -1));
        root.addView(lyricsWrap, new FrameLayout.LayoutParams(-1, -1));
        lyricsWrap.bringToFront();
    }

    // ---------- settings & themes ----------

    void languageDialog() {
        LinearLayout col = dialogCol(t("Language"));
        AlertDialog[] holder = new AlertDialog[1];
        for (int i = 0; i < I18n.CODES.length; i++) {
            final String code = I18n.CODES[i];
            boolean selected = I18n.code().equals(code);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(selected ? Ui.accentGlass(this, 22) : Ui.glass(this, 22));
            Ui.elevate(row, selected ? 5 : 3);
            row.setPadding(dp(18), dp(13), dp(14), dp(13));
            TextView name = Ui.text(this, I18n.NATIVE_NAMES[i], 16, Ui.TEXT, selected);
            row.addView(name, lp(0, -2));
            ((LinearLayout.LayoutParams) name.getLayoutParams()).weight = 1;
            if (selected) {
                FrameLayout checkBox = new FrameLayout(this);
                checkBox.setBackground(Ui.glass(this, 9, true));
                IconView check = new IconView(this, "check", 0xFFFFFFFF);
                FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(dp(17), dp(17));
                cp.gravity = Gravity.CENTER;
                checkBox.addView(check, cp);
                row.addView(checkBox, lp(dp(28), dp(28)));
            }
            row.setOnClickListener(v -> {
                holder[0].dismiss();
                store.setLanguage(code);
                I18n.set(code);
                refreshChrome();
                screen = SETTINGS; render();
            });
            ripple(row);
            col.addView(row, lpM(-1, -2, 0, 4, 0, 4));
        }
        holder[0] = themedDialog(col);
        holder[0].show();
    }
    // sleep timer
    Runnable sleepRunnable = null;
    long sleepEndsAt = 0;
    void sleepTimerDialog() {
        LinearLayout col = dialogCol(t("Sleep timer"));
        AlertDialog[] holder = new AlertDialog[1];
        int[] mins = {0, 5, 10, 15, 30, 45, 60};
        for (int m : mins) {
            String label = m == 0 ? t("Off") : m + " " + t("minutes");
            col.addView(dialogItem(label, v -> {
                holder[0].dismiss();
                setSleepTimer(m);
            }));
        }
        holder[0] = themedDialog(col);
        holder[0].show();
    }
    void setSleepTimer(int minutes) {
        if (sleepRunnable != null) handler.removeCallbacks(sleepRunnable);
        sleepRunnable = null; sleepEndsAt = 0;
        if (minutes <= 0) { toast(t("Sleep timer off")); return; }
        sleepEndsAt = System.currentTimeMillis() + minutes * 60000L;
        sleepRunnable = () -> {
            if (PlayerService.instance != null) PlayerService.instance.pause();
            sleepRunnable = null; sleepEndsAt = 0;
            refreshMini(); refreshNowPlaying();
        };
        handler.postDelayed(sleepRunnable, minutes * 60000L);
        toast(t("Music will pause in") + " " + minutes + " " + t("minutes"));
    }
    void shareSong(Song s) {
        if (s == null) return;
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_SUBJECT, s.title);
        intent.putExtra(Intent.EXTRA_TEXT, s.title + " — " + s.artist);
        try {
            startActivity(Intent.createChooser(intent, t("Share")));
        } catch (Exception ignored) {}
    }

    View settingsScreen(String filter) {
        LinearLayout col = column(14, 14);
        IconView back = new IconView(this, "back", Ui.HEAD);
        back.setPadding(dp(13), dp(13), dp(13), dp(13));
        back.setOnClickListener(v -> { screen = lastTab; render(); });
        LinearLayout backRow = new LinearLayout(this);
        backRow.addView(back, lpM(dp(48), dp(48), -14, 10, 0, 0));
        col.addView(backRow, lp(-1, -2));
        col.addView(Ui.text(this, t("Settings"), 32, Ui.HEAD, true), lpM(-2, -2, 2, 6, 0, 16));
        // find a setting
        LinearLayout search = new LinearLayout(this);
        search.setOrientation(LinearLayout.HORIZONTAL);
        search.setGravity(Gravity.CENTER_VERTICAL);
        search.setBackground(Ui.glass(this, 25, true));
        Ui.elevate(search, 4);
        search.setPadding(dp(16), dp(2), dp(16), dp(2));
        search.addView(new IconView(this, "search", Ui.MUTED), lp(dp(21), dp(21)));
        EditText input = new EditText(this);
        input.setHint(t("Find a setting"));
        input.setHintTextColor(Ui.MUTED);
        input.setTextColor(Ui.TEXT);
        input.setTextSize(15);
        input.setBackground(null);
        input.setSingleLine(true);
        input.setText(filter);
        input.setSelection(filter.length());
        search.addView(input, lpM(0, dp(48), 10, 0, 0, 0));
        ((LinearLayout.LayoutParams) input.getLayoutParams()).weight = 1;
        col.addView(search, lpM(-1, -2, 0, 0, 0, 8));
        LinearLayout results = new LinearLayout(this);
        results.setOrientation(LinearLayout.VERTICAL);
        col.addView(results, lp(-1, -2));
        Runnable build = () -> buildSettingsItems(results, input.getText().toString().trim().toLowerCase());
        build.run();
        input.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) { build.run(); }
            public void afterTextChanged(Editable s) {}
        });
        return scrollOf(col);
    }
    void buildSettingsItems(LinearLayout parent, String filter) {
        parent.removeAllViews();
        addSettingsGroup(parent, filter, "LOOK & FEEL", new Object[][]{
                {"language", "Language", I18n.nativeName(),
                        (Runnable) this::languageDialog, null},
                {"palette", "Themes & Colors",
                        t(variantName(Ui.MODE)),
                        (Runnable) () -> { screen = THEMES; render(); }, null},
                {Ui.MODE == 4 ? "sun" : "moon",
                        t(variantName(Ui.MODE)),
                        "Tap to change mode",
                        (Runnable) () -> setMode(Ui.MODE >= 7 ? 4 : Ui.MODE + 1), null},
                {"stats", "Listening stats on Home",
                        t(store.showStats() ? "On" : "Off"),
                        (Runnable) () -> { store.setShowStats(!store.showStats()); render(); },
                        store.showStats()},
        });
        addSettingsGroup(parent, filter, "CONTENT", new Object[][]{
                {"library", "Library", songs.size() + " " + t("songs") + " · " + grouped(true).size() + " " + t("albums"),
                        (Runnable) () -> goLibrary(1), null},
                {"disc", "Albums", grouped(true).size() + " " + t("albums"),
                        (Runnable) () -> goLibrary(2), null},
                {"artist", "Artists", grouped(false).size() + " " + t("artists"),
                        (Runnable) () -> goLibrary(3), null},
                {"playlist", "Playlists", store.playlistNames().size() + " " + t("playlists"),
                        (Runnable) () -> goLibrary(0), null},
                {"folder", "Folders", folders().size() + " " + t("folders"),
                        (Runnable) this::openFolders, null},
                {"refresh", "Scan media", "Find songs on this phone again",
                        (Runnable) () -> { loadLibrary(); render(); toast(songs.size() + " " + t("songs found")); }, null},
        });
        addSettingsGroup(parent, filter, "PLAYBACK", new Object[][]{
                {"eq", "Equalizer",
                        store.eqEnabled() ? t("On") + " · " + t(store.eqPreset()) : t("Off"),
                        (Runnable) this::openEqualizer, store.eqEnabled(),
                        (Runnable) () -> { store.setEqEnabled(!store.eqEnabled()); applyAudio(); render(); }},
                {"gauge", "Speed & pitch",
                        String.format(java.util.Locale.US, "%.2fx speed · %.2fx pitch",
                                store.speed(), store.pitch()),
                        (Runnable) this::openEqualizer, null},
                {"shuffle", "Shuffle", t(store.shuffle() ? "On" : "Off"),
                        (Runnable) () -> { store.setShuffle(!store.shuffle()); render(); },
                        store.shuffle()},
                {"repeat", "Repeat", t(new String[]{"Off", "All", "One"}[store.repeat()]),
                        (Runnable) () -> { store.setRepeat((store.repeat() + 1) % 3); render(); }, null},
                {"timer", "Sleep timer",
                        sleepEndsAt > System.currentTimeMillis()
                                ? Math.max(1, (sleepEndsAt - System.currentTimeMillis()) / 60000) + " " + t("minutes")
                                : t("Off"),
                        (Runnable) this::sleepTimerDialog, null},
                {"queue", "Playing queue",
                        (PlayerService.instance != null ? PlayerService.instance.queue.size() : 0) + " " + t("songs"),
                        (Runnable) this::openQueue, null},
        });
        addSettingsGroup(parent, filter, "APP", new Object[][]{
                {"backup", "Backup & restore", "Save playlists, favourites and history to a file",
                        (Runnable) this::backupDialog, null},
                {"tune", "Reset settings", "Reset theme, equalizer and playback to defaults",
                        (Runnable) this::resetSettingsDialog, null},
                {"info", "About", "Duo Music · Version 7.0", (Runnable) this::openAbout, null},
        });
        if (parent.getChildCount() == 0)
            parent.addView(emptyText("No setting with that name."));
    }
    void resetSettingsDialog() {
        LinearLayout col = dialogCol(t("Reset settings?"));
        col.addView(Ui.text(this,
                "Theme, mode, language, equalizer, speed, pitch, shuffle and repeat will return to defaults. Playlists, favourites and history will stay.",
                14.5f, Ui.MUTED, false), lp(-1, -2));
        AlertDialog dialog = themedDialog(col);
        LinearLayout buttons = new LinearLayout(this);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        buttons.setGravity(Gravity.END);
        TextView cancel = Ui.text(this, t("Cancel"), 15, Ui.MUTED, true);
        cancel.setPadding(dp(16), dp(13), dp(16), dp(13));
        cancel.setOnClickListener(v -> dialog.dismiss());
        TextView reset = Ui.text(this, t("Reset"), 15, accent(), true);
        reset.setPadding(dp(16), dp(13), dp(10), dp(13));
        reset.setOnClickListener(v -> {
            dialog.dismiss();
            store.resetSettings();
            I18n.set(store.language());
            Ui.applyMode(store.mode(), store.preset());
            if (PlayerService.instance != null) PlayerService.instance.applyAudioSettings();
            refreshChrome();
            screen = SETTINGS; render();
            toast(t("Settings reset"));
        });
        buttons.addView(cancel); buttons.addView(reset);
        col.addView(buttons, lpM(-1, -2, 0, 12, 0, 0));
        dialog.show();
    }
    void addSettingsGroup(LinearLayout parent, String filter, String title, Object[][] items) {
        List<Object[]> visible = new ArrayList<>();
        for (Object[] item : items)
            if (filter.isEmpty() || ((String) item[1]).toLowerCase().contains(filter)
                    || t((String) item[1]).toLowerCase().contains(filter))
                visible.add(item);
        if (visible.isEmpty()) return;
        TextView head = Ui.text(this, t(title), 12, Ui.EYEBROW, true);
        head.setLetterSpacing(0.12f);
        parent.addView(head, lpM(-2, -2, 4, 22, 0, 10));
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(Ui.glass(this, 25, true));
        Ui.elevate(card, 5);
        card.setPadding(dp(6), dp(6), dp(6), dp(6));
        for (int i = 0; i < visible.size(); i++) {
            Object[] item = visible.get(i);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(10), dp(11), dp(10), dp(11));
            FrameLayout iconBox = new FrameLayout(this);
            iconBox.setBackground(Ui.glass(this, 14));
            IconView iv = new IconView(this, (String) item[0], Ui.TEXT);
            FrameLayout.LayoutParams ip = new FrameLayout.LayoutParams(dp(22), dp(22));
            ip.gravity = Gravity.CENTER;
            iconBox.addView(iv, ip);
            row.addView(iconBox, lp(dp(43), dp(43)));
            LinearLayout texts = new LinearLayout(this);
            texts.setOrientation(LinearLayout.VERTICAL);
            texts.addView(Ui.text(this, t((String) item[1]), 15.5f, Ui.TEXT, true), lp(-2, -2));
            texts.addView(Ui.text(this, t((String) item[2]), 13, Ui.MUTED, false), lpM(-2, -2, 0, 3, 0, 0));
            row.addView(texts, lpM(0, -2, 13, 0, 8, 0));
            ((LinearLayout.LayoutParams) texts.getLayoutParams()).weight = 1;
            if (item.length > 4 && item[4] instanceof Boolean) {
                View sw = switchView((Boolean) item[4]);
                // the switch itself toggles (item[5] if given, else row action)
                sw.setOnClickListener(v -> {
                    if (item.length > 5 && item[5] instanceof Runnable)
                        ((Runnable) item[5]).run();
                    else ((Runnable) item[3]).run();
                });
                row.addView(sw, lp(dp(46), dp(27)));
            } else {
                IconView chev = new IconView(this, "arrow", Ui.MUTED);
                row.addView(chev, lp(dp(18), dp(18)));
            }
            Runnable action = (Runnable) item[3];
            row.setOnClickListener(v -> action.run());
            ripple(row);
            card.addView(row, lp(-1, -2));
            if (i < visible.size() - 1) {
                View divider = new View(this);
                divider.setBackgroundColor(Ui.withAlpha(Ui.TEXT, 22));
                card.addView(divider, lpM(-1, 1, 66, 0, 10, 0));
            }
        }
        parent.addView(card, lp(-1, -2));
    }
    View switchView(boolean on) {
        // Reference switch: dark glass capsule, blue track, big white knob.
        FrameLayout track = new FrameLayout(this);
        track.setBackground(Ui.liquid()
                ? Ui.liquidGlass(this, 14, on ? 0xFF3E6BFF : 0xFF8A91A3)
                : on ? Ui.accentGlass(this, 14) : Ui.glass(this, 14));
        if (on) {
            View blue = new View(this);
            GradientDrawable bg = new GradientDrawable(
                    GradientDrawable.Orientation.LEFT_RIGHT,
                    new int[]{0xFF2B4BD8, 0xFF4D7CFF});
            bg.setCornerRadius(dp(13));
            blue.setBackground(bg);
            FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(dp(30), dp(21));
            bp.gravity = Gravity.CENTER_VERTICAL | Gravity.END;
            bp.setMargins(0, 0, dp(3), 0);
            track.addView(blue, bp);
        }
        View knob = new View(this);
        GradientDrawable kg = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xFFFFFFFF, 0xFFDDE3EE});
        kg.setShape(GradientDrawable.OVAL);
        kg.setStroke(Math.max(1, dp(1)), Ui.withAlpha(0xFF000000, 36));
        knob.setBackground(kg);
        Ui.elevate(knob, 3);
        FrameLayout.LayoutParams kp = new FrameLayout.LayoutParams(dp(21), dp(21));
        kp.gravity = Gravity.CENTER_VERTICAL | (on ? Gravity.END : Gravity.START);
        kp.setMargins(dp(3), 0, dp(3), 0);
        track.addView(knob, kp);
        return track;
    }
    View themesScreen() {
        // v7: only four beautiful colour variants, large glass cards.
        LinearLayout col = column(18, 18);
        IconView back = new IconView(this, "back", Ui.HEAD);
        back.setPadding(dp(13), dp(13), dp(13), dp(13));
        back.setOnClickListener(v -> { screen = SETTINGS; render(); });
        LinearLayout backRow = new LinearLayout(this);
        backRow.addView(back, lpM(dp(48), dp(48), -14, 10, 0, 0));
        col.addView(backRow, lp(-1, -2));
        col.addView(Ui.text(this, t("Themes & Colors"), 28, Ui.HEAD, true), lpM(-2, -2, 2, 6, 0, 5));
        col.addView(Ui.text(this, t("Choose a colour variant you like."),
                14.5f, Ui.HEAD_MUTED, false), lpM(-2, -2, 2, 0, 0, 20));
        int[] variants = {4, 5, 6, 7};
        for (int r = 0; r < 2; r++) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            for (int i = 0; i < 2; i++) {
                if (i > 0) row.addView(new View(this), lp(dp(12), 1));
                row.addView(variantCard(variants[r * 2 + i]), weightLp());
            }
            col.addView(row, lpM(-1, -2, 0, r == 0 ? 0 : 12, 0, 0));
        }
        return scrollOf(col);
    }
    View variantCard(int mode) {
        boolean selected = Ui.MODE == mode;
        String[] icons = {"sun", "moon", "sparkle", "disc"};
        int[][] previews = {
                {0xFFECEEF3, 0xFF171922, 0xFFFF4D8D, 0xFF4D9FFF},
                {0xFF07080D, 0xFF1D2029, 0xFF8B7CFF, 0xFFFF6FA5},
                {0xFF160A2A, 0xFF261A40, 0xFFFF6FA5, 0xFF8B5CF6},
                {0xFF06203A, 0xFF0F2E47, 0xFF38E1FF, 0xFF2196D8}};
        int[] pv = previews[mode - 4];
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        card.setBackground(selected
                ? Ui.roundStroke(Ui.withAlpha(Ui.MODE == 4 ? 0xFFFFFFFF : Ui.CARD, 240), Ui.PINK, 26, this)
                : Ui.glass(this, 26, true));
        Ui.elevate(card, 6);
        card.setPadding(dp(12), dp(14), dp(12), dp(16));
        FrameLayout preview = new FrameLayout(this);
        GradientDrawable pg = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR, new int[]{pv[0], pv[1]});
        pg.setCornerRadius(dp(18));
        preview.setBackground(pg);
        LinearLayout lines = new LinearLayout(this);
        lines.setOrientation(LinearLayout.VERTICAL);
        lines.setPadding(dp(14), dp(14), dp(14), dp(14));
        View bar1 = new View(this);
        bar1.setBackground(Ui.round(pv[1], 9, this));
        lines.addView(bar1, lp(-1, dp(20)));
        LinearLayout dots = new LinearLayout(this);
        dots.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < 3; i++) {
            View dot = new View(this);
            GradientDrawable dg = new GradientDrawable();
            dg.setShape(GradientDrawable.OVAL);
            dg.setColor(i == 0 ? pv[2] : i == 1 ? pv[3] : 0xFFFFFFFF);
            dot.setBackground(dg);
            dots.addView(dot, lpM(dp(16), dp(16), i == 0 ? 0 : 8, 0, 0, 0));
        }
        lines.addView(dots, lpM(-2, -2, 0, 12, 0, 0));
        preview.addView(lines, new FrameLayout.LayoutParams(-1, -1));
        if (selected) {
            FrameLayout badge = new FrameLayout(this);
            GradientDrawable bg2 = new GradientDrawable();
            bg2.setShape(GradientDrawable.OVAL); bg2.setColor(Ui.PINK);
            badge.setBackground(bg2);
            IconView check = new IconView(this, "check", 0xFFFFFFFF);
            FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(dp(18), dp(18));
            cp.gravity = Gravity.CENTER;
            badge.addView(check, cp);
            FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(dp(32), dp(32));
            bp.gravity = Gravity.TOP | Gravity.END;
            bp.setMargins(0, dp(10), dp(10), 0);
            preview.addView(badge, bp);
        }
        card.addView(preview, lp(-1, dp(104)));
        LinearLayout labelRow = new LinearLayout(this);
        labelRow.setOrientation(LinearLayout.HORIZONTAL);
        labelRow.setGravity(Gravity.CENTER);
        labelRow.addView(new IconView(this, icons[mode - 4], Ui.TEXT), lp(dp(20), dp(20)));
        TextView name = Ui.text(this, t(variantName(mode)), 14.5f, Ui.TEXT, true);
        name.setGravity(Gravity.CENTER);
        labelRow.addView(name, lpM(-2, -2, 7, 0, 0, 0));
        card.addView(labelRow, lpM(-1, -2, 0, 14, 0, 0));
        card.setOnClickListener(v -> { if (Ui.MODE != mode) setMode(mode); });
        ripple(card);
        return card;
    }

    // ---------- search ----------
    void openSearch() {
        if (searchWrap != null) root.removeView(searchWrap);
        searchWrap = new FrameLayout(this);
        searchWrap.addView(new Ui.AmbientBg(this), new FrameLayout.LayoutParams(-1, -1));
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackground(Ui.glass(this, 25, true));
        Ui.elevate(bar, 5);
        bar.setPadding(dp(6), dp(2), dp(12), dp(2));
        IconView back = new IconView(this, "back", Ui.HEAD);
        back.setPadding(dp(13), dp(13), dp(13), dp(13));
        back.setOnClickListener(v -> { searchWrap.setVisibility(View.GONE); hideKeyboard(); });
        bar.addView(back, lp(dp(48), dp(48)));
        EditText input = new EditText(this);
        input.setHint(t("Search your music"));
        input.setHintTextColor(Ui.MUTED);
        input.setTextColor(Ui.TEXT);
        input.setTextSize(17);
        input.setBackground(null);
        input.setSingleLine(true);
        input.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        bar.addView(input, lp(0, dp(52)));
        ((LinearLayout.LayoutParams) input.getLayoutParams()).weight = 1;
        col.addView(bar, lpM(-1, -2, 14, 10, 14, 6));
        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout results = new LinearLayout(this);
        results.setOrientation(LinearLayout.VERTICAL);
        results.setPadding(0, dp(8), 0, dp(24));
        sv.addView(results, new FrameLayout.LayoutParams(-1, -2));
        col.addView(sv, lp(-1, 0));
        ((LinearLayout.LayoutParams) sv.getLayoutParams()).weight = 1;
        searchWrap.addView(col, new FrameLayout.LayoutParams(-1, -1));
        root.addView(searchWrap, new FrameLayout.LayoutParams(-1, -1));
        searchWrap.bringToFront();
        Runnable build = () -> buildSearchResults(results, input.getText().toString().trim().toLowerCase());
        build.run();
        input.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) { build.run(); }
            public void afterTextChanged(Editable s) {}
        });
        input.requestFocus();
        handler.postDelayed(() -> {
            InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            imm.showSoftInput(input, InputMethodManager.SHOW_IMPLICIT);
        }, 200);
    }
    void buildSearchResults(LinearLayout parent, String q) {
        parent.removeAllViews();
        if (q.isEmpty()) {
            parent.addView(emptyText("Type a song, album or artist name."));
            return;
        }
        List<Song> songHits = new ArrayList<>();
        for (Song s : songs)
            if (s.title.toLowerCase().contains(q) || s.artist.toLowerCase().contains(q)
                    || s.album.toLowerCase().contains(q)) songHits.add(s);
        List<String> albumHits = new ArrayList<>();
        for (String a : grouped(true).keySet()) if (a.toLowerCase().contains(q)) albumHits.add(a);
        List<String> artistHits = new ArrayList<>();
        for (String a : grouped(false).keySet()) if (a.toLowerCase().contains(q)) artistHits.add(a);
        if (songHits.isEmpty() && albumHits.isEmpty() && artistHits.isEmpty()) {
            parent.addView(emptyText("Nothing found."));
            return;
        }
        if (!songHits.isEmpty()) {
            parent.addView(sectionHeader(t("Songs"), null, null));
            for (Song s : songHits) {
                View row = songRow(s, songHits);
                row.setOnClickListener(v -> {
                    searchWrap.setVisibility(View.GONE); hideKeyboard();
                    playSongs(songHits, songHits.indexOf(s));
                });
                parent.addView(row, lp(-1, -2));
            }
        }
        if (!albumHits.isEmpty()) {
            parent.addView(sectionHeader(t("Albums"), null, null));
            for (String a : albumHits) {
                List<Song> list = grouped(true).get(a);
                View row = collectionRow(a, list, false);
                row.setOnClickListener(v -> {
                    searchWrap.setVisibility(View.GONE); hideKeyboard(); openDetail(a, list);
                });
                parent.addView(row);
            }
        }
        if (!artistHits.isEmpty()) {
            parent.addView(sectionHeader(t("Artists"), null, null));
            for (String a : artistHits) {
                List<Song> list = grouped(false).get(a);
                View row = collectionRow(a, list, true);
                row.setOnClickListener(v -> {
                    searchWrap.setVisibility(View.GONE); hideKeyboard(); openDetail(a, list);
                });
                parent.addView(row);
            }
        }
    }

    // ---------- now playing ----------
    FrameLayout npArtWrap;
    Ui.EqBars npEq;
    View npGlow;
    float npRotation = 0f;
    final Runnable npAnim = new Runnable() {
        @Override public void run() {
            if (nowPlayingWrap != null && nowPlayingWrap.getVisibility() == View.VISIBLE) {
                if (isPlaying()) {
                    if (npEq != null) { npEq.playing = true; npEq.tick(); }
                    // Subtle premium breathing: art 1.00 -> 1.03 over ~4s,
                    // glow pulsing in sync. No spin, bounce or particles.
                    double ph = Math.sin(System.currentTimeMillis() * 2 * Math.PI / 4000.0);
                    float scale = 1.015f + 0.015f * (float) ph;
                    if (npRing != null) { npRing.setScaleX(scale); npRing.setScaleY(scale); }
                    if (npGlow != null) npGlow.setAlpha(0.62f + 0.20f * (float) ph);
                } else {
                    if (npEq != null && npEq.playing) {
                        npEq.playing = false; npEq.invalidate();
                    }
                    if (npRing != null && npRing.getScaleX() > 1.001f) {
                        float scale = Math.max(1f, npRing.getScaleX() - 0.0016f);
                        npRing.setScaleX(scale); npRing.setScaleY(scale);
                    }
                }
                handler.postDelayed(this, 50);
            }
        }
    };
    FrameLayout smallRoundBtn(String icon, int color, View.OnClickListener click) {
        FrameLayout f = new FrameLayout(this);
        f.setBackground(Ui.glass(this, 21, true));
        Ui.elevate(f, 4);
        IconView iv = new IconView(this, icon, color);
        FrameLayout.LayoutParams ip = new FrameLayout.LayoutParams(dp(22), dp(22));
        ip.gravity = Gravity.CENTER;
        f.addView(iv, ip);
        f.setLayoutParams(lp(dp(42), dp(42)));
        f.setOnClickListener(click);
        ripple(f);
        return f;
    }
    void npMenu() {
        Song cur = currentSong();
        if (cur == null) return;
        LinearLayout col = dialogCol(cur.title);
        AlertDialog[] holder = new AlertDialog[1];
        col.addView(dialogItem(t("Equalizer"), v -> { holder[0].dismiss(); openEqualizer(); }));
        col.addView(dialogItem(t("Share"), v -> { holder[0].dismiss(); shareSong(cur); }));
        col.addView(dialogItem(t("Sleep timer"), v -> { holder[0].dismiss(); sleepTimerDialog(); }));
        col.addView(dialogItem(t("Speed & pitch"), v -> { holder[0].dismiss(); openEqualizer(); }));
        col.addView(dialogItem(t("Add to playlist"), v -> { holder[0].dismiss(); addToPlaylistDialog(cur); }));
        col.addView(dialogItem(t("Details"), v -> { holder[0].dismiss(); songDetails(cur); }));
        holder[0] = themedDialog(col);
        holder[0].show();
    }
    void volumeDialog() {
        android.media.AudioManager am = (android.media.AudioManager)
                getSystemService(AUDIO_SERVICE);
        if (am == null) return;
        LinearLayout col = dialogCol(t("Volume"));
        SeekBar seek = new SeekBar(this);
        int max = am.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC);
        seek.setMax(Math.max(1, max));
        seek.setProgress(am.getStreamVolume(android.media.AudioManager.STREAM_MUSIC));
        seek.getProgressDrawable().setTint(accent());
        seek.getThumb().setTint(accent());
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar sb, int prog, boolean fromUser) {
                if (fromUser) am.setStreamVolume(
                        android.media.AudioManager.STREAM_MUSIC, prog, 0);
            }
            public void onStartTrackingTouch(SeekBar sb) {}
            public void onStopTrackingTouch(SeekBar sb) {}
        });
        col.addView(seek, lpM(-1, -2, 0, 10, 0, 6));
        TextView ok = pillButton(t("OK"), true);
        AlertDialog dialog = themedDialog(col);
        ok.setOnClickListener(v -> dialog.dismiss());
        col.addView(ok, lpM(-1, -2, 0, 14, 0, 6));
        dialog.show();
    }
    void openNowPlaying() {
        Song s = currentSong();
        if (s == null) return;
        if (nowPlayingWrap != null) root.removeView(nowPlayingWrap);
        nowPlayingWrap = new FrameLayout(this);
        nowPlayingWrap.addView(new Ui.AmbientBg(this), new FrameLayout.LayoutParams(-1, -1));
        npGlow = new View(this);
        GradientDrawable glow = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Ui.withAlpha(Ui.ACCENT, 54), Ui.withAlpha(Ui.ACCENT, 0)});
        glow.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        glow.setGradientRadius(getResources().getDisplayMetrics().widthPixels * 0.78f);
        glow.setGradientCenter(0.5f, 0.34f);
        npGlow.setBackground(glow);
        if (Build.VERSION.SDK_INT >= 31) {
            try {
                npGlow.setRenderEffect(RenderEffect.createBlurEffect(
                        dp(46), dp(46), Shader.TileMode.CLAMP));
            } catch (Exception ignored) {}
        }
        nowPlayingWrap.addView(npGlow, new FrameLayout.LayoutParams(-1, -1));
        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(24), dp(14), dp(24), dp(26));
        // top row: chevron-down | Now Playing + subtitle | more
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(smallRoundBtn("chevDown", Ui.HEAD,
                v -> nowPlayingWrap.setVisibility(View.GONE)), lp(dp(44), dp(44)));
        LinearLayout headTexts = new LinearLayout(this);
        headTexts.setOrientation(LinearLayout.VERTICAL);
        headTexts.setGravity(Gravity.CENTER);
        TextView npHead = Ui.text(this, t("Now Playing"), 15, Ui.HEAD, true);
        npHead.setGravity(Gravity.CENTER);
        headTexts.addView(npHead, lp(-1, -2));
        TextView npSub = Ui.text(this, npSubtitle(s), 12, Ui.HEAD_MUTED, false);
        npSub.setGravity(Gravity.CENTER);
        npSub.setSingleLine(true); npSub.setEllipsize(TextUtils.TruncateAt.END);
        headTexts.addView(npSub, lpM(-1, -2, 0, 2, 0, 0));
        top.addView(headTexts, lp(0, -2));
        ((LinearLayout.LayoutParams) headTexts.getLayoutParams()).weight = 1;
        top.addView(smallRoundBtn("dots", Ui.HEAD, v -> npMenu()), lp(dp(44), dp(44)));
        col.addView(top, lp(-1, -2));
        // Large rounded art, subtle glass rim. Fallback: Duo logo on
        // dark navy at balanced size (never a giant note).
        int artSize = getResources().getDisplayMetrics().widthPixels - dp(64);
        npRing = new FrameLayout(this);
        if (Ui.liquid()) {
            npRing.setBackground(Ui.glassFrame(this, 32, Ui.PINK));
        } else {
            GradientDrawable ringBg = new GradientDrawable(
                    GradientDrawable.Orientation.TOP_BOTTOM,
                    Ui.MODE == 3 ? new int[]{0x33FFFFFF, 0x14FFFFFF}
                            : new int[]{0xE6FFFFFF, 0x99DFF7EA});
            ringBg.setCornerRadius(dp(30));
            ringBg.setStroke(Math.max(1, dp(1)), Ui.withAlpha(0xFFFFFFFF, 200));
            npRing.setBackground(ringBg);
        }
        Ui.elevate(npRing, 12);
        npArtWrap = new FrameLayout(this);
        GradientDrawable navy = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF3B1454, 0xFF1B1440, 0xFF0A1E3E});
        navy.setCornerRadius(dp(26));
        npArtWrap.setBackground(navy);
        npArtWrap.setClipToOutline(true);
        npArtWrap.setOutlineProvider(new android.view.ViewOutlineProvider() {
            @Override public void getOutline(View view, android.graphics.Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), dp(26));
            }
        });
        ImageView logo = new ImageView(this);
        Bitmap logoBmp = assetBitmap("logo.png");
        if (logoBmp != null) logo.setImageBitmap(logoBmp);
        logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        int logoSize = (int) (artSize * 0.58f);
        FrameLayout.LayoutParams logoLp = new FrameLayout.LayoutParams(logoSize, logoSize);
        logoLp.gravity = Gravity.CENTER;
        npArtWrap.addView(logo, logoLp);
        if (s.albumId > 0) {
            ImageView art = new ImageView(this);
            art.setScaleType(ImageView.ScaleType.CENTER_CROP);
            art.setTag(s.albumId);
            art.setClipToOutline(true);
            art.setOutlineProvider(new android.view.ViewOutlineProvider() {
                @Override public void getOutline(View view, android.graphics.Outline outline) {
                    outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), dp(24));
                }
            });
            npArtWrap.addView(art, new FrameLayout.LayoutParams(-1, -1));
            loadArt(s.albumId, art);
        }
        // Soft glass gloss across the top of the photo card.
        View gloss = new View(this);
        GradientDrawable glossBg = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0x38FFFFFF, 0x00FFFFFF});
        glossBg.setCornerRadius(dp(26));
        gloss.setBackground(glossBg);
        FrameLayout.LayoutParams glossLp = new FrameLayout.LayoutParams(-1, artSize / 2);
        glossLp.gravity = Gravity.TOP;
        npArtWrap.addView(gloss, glossLp);
        FrameLayout.LayoutParams inner = new FrameLayout.LayoutParams(-1, -1);
        inner.setMargins(dp(6), dp(6), dp(6), dp(6));
        npRing.addView(npArtWrap, inner);
        LinearLayout ringWrap = new LinearLayout(this);
        ringWrap.setGravity(Gravity.CENTER_HORIZONTAL);
        ringWrap.addView(npRing, lp(artSize, artSize));
        col.addView(ringWrap, lpM(-1, -2, 0, 22, 0, 0));
        // small clean EQ bars under the art
        LinearLayout eqWrap = new LinearLayout(this);
        eqWrap.setGravity(Gravity.CENTER_HORIZONTAL);
        npEq = new Ui.EqBars(this);
        npEq.playing = isPlaying();
        eqWrap.addView(npEq, lp(dp(38), dp(15)));
        col.addView(eqWrap, lpM(-1, -2, 0, 16, 0, 0));
        // title + artist, display-cleaned
        npTitle = Ui.text(this, cleanTitle(s.title), 20, Ui.HEAD, true);
        npTitle.setMaxLines(2);
        npTitle.setEllipsize(TextUtils.TruncateAt.END);
        col.addView(npTitle, lpM(-1, -2, 0, 14, 0, 0));
        npArtist = Ui.text(this, s.artist, 14, Ui.HEAD_MUTED, false);
        npArtist.setSingleLine(true); npArtist.setEllipsize(TextUtils.TruncateAt.END);
        col.addView(npArtist, lpM(-1, -2, 0, 5, 0, 0));
        // thin clean seek bar with round thumb + times
        npSeek = new SeekBar(this);
        npSeek.setMax(1000);
        npSeek.setPadding(0, dp(8), 0, dp(4));
        GradientDrawable thumb = new GradientDrawable();
        thumb.setShape(GradientDrawable.OVAL);
        thumb.setColor(Ui.HEAD);
        thumb.setSize(dp(14), dp(14));
        npSeek.setThumb(thumb);
        npSeek.getProgressDrawable().setTint(Ui.ACCENT);
        npSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar sb, int prog, boolean fromUser) {
                if (fromUser && npPos != null)
                    npPos.setText(Song.fmt((long) prog * Math.max(1, s.duration) / 1000));
            }
            public void onStartTrackingTouch(SeekBar sb) { npSeeking = true; }
            public void onStopTrackingTouch(SeekBar sb) {
                npSeeking = false;
                if (PlayerService.instance != null)
                    PlayerService.instance.seekTo(
                            (int) ((long) sb.getProgress() * Math.max(1, s.duration) / 1000));
            }
        });
        col.addView(npSeek, lpM(-1, dp(36), 0, 14, 0, 0));
        LinearLayout timeRow = new LinearLayout(this);
        timeRow.setOrientation(LinearLayout.HORIZONTAL);
        npPos = Ui.text(this, "00:00", 12, Ui.HEAD_MUTED, false);
        timeRow.addView(npPos, lp(-2, -2));
        View spacer = new View(this);
        timeRow.addView(spacer, lp(0, 1));
        ((LinearLayout.LayoutParams) spacer.getLayoutParams()).weight = 1;
        npDur = Ui.text(this, Song.fmt(s.duration), 12, Ui.HEAD_MUTED, false);
        timeRow.addView(npDur, lp(-2, -2));
        col.addView(timeRow, lp(-1, -2));
        // MAIN CONTROLS, clean like reference players:
        // repeat | previous | big glass play orb | next | shuffle
        LinearLayout controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.HORIZONTAL);
        controls.setGravity(Gravity.CENTER_VERTICAL);
        npRepeatIcon = new IconView(this,
                store.repeat() == 2 ? "repeatOne" : "repeat",
                store.repeat() == 0 ? Ui.HEAD_MUTED : Ui.ACCENT);
        npRepeatIcon.setPadding(dp(12), dp(12), dp(12), dp(12));
        npRepeatIcon.setContentDescription(t("Repeat"));
        npRepeatIcon.setOnClickListener(v -> {
            store.setRepeat((store.repeat() + 1) % 3);
            npRepeatIcon.type = store.repeat() == 2 ? "repeatOne" : "repeat";
            npRepeatIcon.setColor(store.repeat() == 0 ? Ui.HEAD_MUTED : Ui.ACCENT);
            npRepeatIcon.invalidate();
            toast(t("Repeat") + ": " + t(new String[]{"Off", "All", "One"}[store.repeat()]));
        });
        controls.addView(npRepeatIcon, weightLp2(dp(48)));
        IconView prev = new IconView(this, "prev", Ui.HEAD);
        prev.setPadding(dp(11), dp(11), dp(11), dp(11));
        prev.setContentDescription(t("Previous"));
        prev.setOnClickListener(v -> { if (PlayerService.instance != null) PlayerService.instance.prev(); });
        controls.addView(prev, weightLp2(dp(52)));
        FrameLayout playBtn = new FrameLayout(this);
        if (Ui.liquid()) {
            playBtn.setBackground(Ui.liquidGlassColor(this, 34, Ui.ACCENT, true));
        } else {
            GradientDrawable pg = new GradientDrawable(
                    GradientDrawable.Orientation.TOP_BOTTOM,
                    Ui.MODE == 3 ? new int[]{0xFFE4FF7A, 0xFFC6E83E}
                            : new int[]{0xFF12805C, 0xFF0A5C3E});
            pg.setShape(GradientDrawable.OVAL);
            pg.setStroke(Math.max(1, dp(1)), Ui.withAlpha(0xFFFFFFFF, 170));
            playBtn.setBackground(pg);
        }
        Ui.elevate(playBtn, 9);
        npPlayIcon = new IconView(this, isPlaying() ? "pause" : "play",
                Ui.MODE == 3 ? Ui.ON_ACCENT : 0xFFFFFFFF);
        FrameLayout.LayoutParams pip = new FrameLayout.LayoutParams(dp(30), dp(30));
        pip.gravity = Gravity.CENTER;
        playBtn.addView(npPlayIcon, pip);
        playBtn.setContentDescription(t("Play"));
        playBtn.setOnClickListener(v -> {
            if (PlayerService.instance != null) PlayerService.instance.toggle();
        });
        LinearLayout playWrap = new LinearLayout(this);
        playWrap.setGravity(Gravity.CENTER);
        playWrap.addView(playBtn, lp(dp(68), dp(68)));
        controls.addView(playWrap, weightLp2(dp(72)));
        IconView next = new IconView(this, "next", Ui.HEAD);
        next.setPadding(dp(11), dp(11), dp(11), dp(11));
        next.setContentDescription(t("Next"));
        next.setOnClickListener(v -> { if (PlayerService.instance != null) PlayerService.instance.next(true); });
        controls.addView(next, weightLp2(dp(52)));
        npShuffleIcon = new IconView(this, "shuffle",
                store.shuffle() ? Ui.ACCENT : Ui.HEAD_MUTED);
        npShuffleIcon.setPadding(dp(12), dp(12), dp(12), dp(12));
        npShuffleIcon.setContentDescription(t("Shuffle"));
        npShuffleIcon.setOnClickListener(v -> {
            store.setShuffle(!store.shuffle());
            npShuffleIcon.setColor(store.shuffle() ? Ui.ACCENT : Ui.HEAD_MUTED);
            npShuffleIcon.invalidate();
            toast(t(store.shuffle() ? "Shuffle on" : "Shuffle off"));
        });
        controls.addView(npShuffleIcon, weightLp2(dp(48)));
        col.addView(controls, lpM(-1, -2, 0, 16, 0, 0));
        // BOTTOM ROW in a glass pill: lyrics | heart | sleep | queue | more
        LinearLayout bottomRow = new LinearLayout(this);
        bottomRow.setOrientation(LinearLayout.HORIZONTAL);
        bottomRow.setGravity(Gravity.CENTER_VERTICAL);
        bottomRow.setBackground(Ui.glass(this, 26, true));
        Ui.elevate(bottomRow, 6);
        bottomRow.setPadding(dp(8), dp(4), dp(8), dp(4));
        IconView lyr = new IconView(this, "lyricsQuote", Ui.HEAD);
        lyr.setPadding(dp(10), dp(10), dp(10), dp(10));
        lyr.setContentDescription(t("Lyrics"));
        lyr.setOnClickListener(v -> openLyrics());
        bottomRow.addView(lyr, weightLp2(dp(44)));
        npFavIcon = new IconView(this, store.isFav(s.id) ? "heartFill" : "heart",
                store.isFav(s.id) ? Ui.PINK : Ui.HEAD);
        npFavIcon.setPadding(dp(10), dp(10), dp(10), dp(10));
        npFavIcon.setContentDescription(t("Favorites"));
        npFavIcon.setOnClickListener(v -> {
            Song cur = currentSong(); if (cur == null) return;
            store.toggleFav(cur.id);
            boolean fav = store.isFav(cur.id);
            npFavIcon.type = fav ? "heartFill" : "heart";
            npFavIcon.setColor(fav ? Ui.PINK : Ui.HEAD);
            npFavIcon.invalidate();
            toast(t(fav ? "Added to Favorites" : "Removed from Favorites"));
        });
        bottomRow.addView(npFavIcon, weightLp2(dp(44)));
        IconView sleep = new IconView(this, "moon", Ui.HEAD);
        sleep.setPadding(dp(10), dp(10), dp(10), dp(10));
        sleep.setContentDescription(t("Sleep timer"));
        sleep.setOnClickListener(v -> sleepTimerDialog());
        bottomRow.addView(sleep, weightLp2(dp(44)));
        IconView queue = new IconView(this, "queue", Ui.HEAD);
        queue.setPadding(dp(10), dp(10), dp(10), dp(10));
        queue.setContentDescription(t("Queue"));
        queue.setOnClickListener(v -> openAllTracks());
        bottomRow.addView(queue, weightLp2(dp(44)));
        IconView more = new IconView(this, "dotsH", Ui.HEAD);
        more.setPadding(dp(10), dp(10), dp(10), dp(10));
        more.setContentDescription(t("Details"));
        more.setOnClickListener(v -> npMenu());
        bottomRow.addView(more, weightLp2(dp(44)));
        col.addView(bottomRow, lpM(-1, -2, 0, 22, 0, 0));
        sv.addView(col, new FrameLayout.LayoutParams(-1, -2));
        nowPlayingWrap.addView(sv, new FrameLayout.LayoutParams(-1, -1));
        root.addView(nowPlayingWrap, new FrameLayout.LayoutParams(-1, -1));
        nowPlayingWrap.bringToFront();
        updateProgress();
        handler.removeCallbacks(npAnim);
        handler.post(npAnim);
    }
    LinearLayout.LayoutParams weightLp2(int heightPx) {
        LinearLayout.LayoutParams p = lp(0, heightPx); p.weight = 1; return p;
    }
    void refreshNowPlaying() {
        if (miniPlayIcon != null) { miniPlayIcon.type = isPlaying() ? "pause" : "play"; miniPlayIcon.invalidate(); }
        if (nowPlayingWrap == null || nowPlayingWrap.getVisibility() != View.VISIBLE) return;
        Song s = currentSong();
        if (s == null) return;
        if (npTitle != null && !npTitle.getText().toString().equals(cleanTitle(s.title))) {
            openNowPlaying(); // track changed: rebuild with new art/title
            return;
        }
        if (npPlayIcon != null) { npPlayIcon.type = isPlaying() ? "pause" : "play"; npPlayIcon.invalidate(); }
        if (npEq != null) { npEq.playing = isPlaying(); npEq.invalidate(); }
        updateProgress();
    }

    // ---------- menus & dialogs ----------
    AlertDialog themedDialog(View content) {
        AlertDialog dialog = new AlertDialog.Builder(this).setView(content).create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(panelGlass(26));
            dialog.getWindow().setDimAmount(0.55f);
        }
        return dialog;
    }
    LinearLayout dialogCol(String title) {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(20), dp(20), dp(20), dp(12));
        if (title != null) {
            TextView t = Ui.text(this, title, 17.5f, Ui.TEXT, true);
            t.setMaxLines(2); t.setEllipsize(TextUtils.TruncateAt.END);
            col.addView(t, lpM(-1, -2, 0, 0, 0, 14));
        }
        return col;
    }
    View dialogItem(String label, View.OnClickListener click) {
        TextView t = Ui.text(this, t(label), 15.5f, Ui.TEXT, false);
        t.setPadding(dp(6), dp(12), dp(6), dp(12));
        t.setOnClickListener(click);
        ripple(t);
        return t;
    }
    void songMenu(Song s, List<Song> context) {
        LinearLayout col = dialogCol(s.title);
        AlertDialog[] holder = new AlertDialog[1];
        col.addView(dialogItem(t("Play"), v -> {
            holder[0].dismiss(); playSongs(context, context.indexOf(s));
        }));
        col.addView(dialogItem(store.isFav(s.id) ? "Remove from Favorites" : "Add to Favorites", v -> {
            holder[0].dismiss(); store.toggleFav(s.id);
            toast(store.isFav(s.id) ? "Added to Favorites" : "Removed from Favorites");
            render();
        }));
        col.addView(dialogItem(t("Add to playlist"), v -> {
            holder[0].dismiss(); addToPlaylistDialog(s);
        }));
        if (detailPlaylist != null) {
            col.addView(dialogItem(t("Remove from this playlist"), v -> {
                holder[0].dismiss();
                List<Long> ids = store.playlistSongs(detailPlaylist);
                ids.remove(Long.valueOf(s.id));
                store.setPlaylistSongs(detailPlaylist, ids);
                openPlaylist(detailPlaylist);
            }));
        }
        col.addView(dialogItem(t("Share"), v -> { holder[0].dismiss(); shareSong(s); }));
        col.addView(dialogItem(t("Details"), v -> { holder[0].dismiss(); songDetails(s); }));
        holder[0] = themedDialog(col);
        holder[0].show();
    }
    void songDetails(Song s) {
        LinearLayout col = dialogCol(s.title);
        String[][] rows = {{"Artist", s.artist}, {"Album", s.album},
                {"Duration", Song.fmt(s.duration)}, {"Folder", s.folder},
                {"Plays", String.valueOf(store.playCount(s.id))}, {"Path", s.path}};
        for (String[] r : rows) {
            col.addView(Ui.text(this, t(r[0]), 12.5f, Ui.MUTED, true), lpM(-2, -2, 0, 10, 0, 2));
            TextView v = Ui.text(this, r[1], 15.5f, Ui.TEXT, false);
            col.addView(v, lp(-1, -2));
        }
        TextView ok = pillButton(t("OK"), true);
        AlertDialog dialog = themedDialog(col);
        ok.setOnClickListener(v -> dialog.dismiss());
        col.addView(ok, lpM(-1, -2, 0, 20, 0, 6));
        dialog.show();
    }
    void collectionMenu(String name, List<Song> list) {
        LinearLayout col = dialogCol(name);
        AlertDialog[] holder = new AlertDialog[1];
        col.addView(dialogItem(t("Play"), v -> { holder[0].dismiss(); playSongs(list, 0); }));
        col.addView(dialogItem(t("Shuffle play"), v -> { holder[0].dismiss(); playShuffled(list); }));
        col.addView(dialogItem(t("Open"), v -> { holder[0].dismiss(); openDetail(name, list); }));
        holder[0] = themedDialog(col);
        holder[0].show();
    }
    void playlistMenu(String name) {
        List<Song> list = songsOf(store.playlistSongs(name));
        LinearLayout col = dialogCol(name);
        AlertDialog[] holder = new AlertDialog[1];
        col.addView(dialogItem(t("Play"), v -> { holder[0].dismiss(); playSongs(list, 0); }));
        col.addView(dialogItem(t("Shuffle play"), v -> { holder[0].dismiss(); playShuffled(list); }));
        col.addView(dialogItem(t("Add songs"), v -> { holder[0].dismiss(); addSongsDialog(name); }));
        col.addView(dialogItem(t("Delete playlist"), v -> {
            holder[0].dismiss(); store.deletePlaylist(name);
            toast(t("Playlist deleted")); render();
        }));
        holder[0] = themedDialog(col);
        holder[0].show();
    }
    void addToPlaylistDialog(Song s) {
        LinearLayout col = dialogCol(t("Add to playlist"));
        AlertDialog[] holder = new AlertDialog[1];
        List<String> names = store.playlistNames();
        if (names.isEmpty())
            col.addView(Ui.text(this, t("No playlists yet. Create one first."),
                    15, Ui.MUTED, false), lpM(-1, -2, 0, 0, 0, 10));
        for (String name : names) {
            col.addView(dialogItem(name, v -> {
                holder[0].dismiss();
                store.addToPlaylist(name, s.id);
                toast(t("Added to playlist"));
            }));
        }
        col.addView(dialogItem(t("+  New playlist"), v -> {
            holder[0].dismiss();
            createPlaylistDialog(() -> {
                List<String> updated = store.playlistNames();
                if (!updated.isEmpty()) {
                    store.addToPlaylist(updated.get(updated.size() - 1), s.id);
                    toast(t("Added to playlist"));
                }
            });
        }));
        holder[0] = themedDialog(col);
        holder[0].show();
    }
    void createPlaylistDialog() { createPlaylistDialog(null); }
    void createPlaylistDialog(Runnable after) {
        LinearLayout col = dialogCol(t("New playlist"));
        EditText input = new EditText(this);
        input.setHint(t("Playlist name"));
        input.setHintTextColor(Ui.MUTED);
        input.setTextColor(Ui.TEXT);
        input.setTextSize(16.5f);
        input.setBackground(Ui.glass(this, 15));
        input.setPadding(dp(16), dp(14), dp(16), dp(14));
        input.setSingleLine(true);
        col.addView(input, lp(-1, -2));
        AlertDialog dialog = themedDialog(col);
        LinearLayout buttons = new LinearLayout(this);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        buttons.setGravity(Gravity.END);
        TextView cancel = Ui.text(this, t("Cancel"), 16, Ui.MUTED, true);
        cancel.setPadding(dp(16), dp(14), dp(16), dp(14));
        cancel.setOnClickListener(v -> dialog.dismiss());
        TextView create = Ui.text(this, t("Create"), 16, accent(), true);
        create.setPadding(dp(16), dp(14), dp(10), dp(14));
        create.setOnClickListener(v -> {
            String name = input.getText().toString().trim();
            if (name.isEmpty()) { toast(t("Enter a name")); return; }
            if (!store.createPlaylist(name)) { toast(t("A playlist with this name already exists")); return; }
            dialog.dismiss();
            toast(t("Playlist created: ") + name);
            if (after != null) after.run();
            render();
        });
        buttons.addView(cancel); buttons.addView(create);
        col.addView(buttons, lpM(-1, -2, 0, 10, 0, 0));
        dialog.show();
        input.requestFocus();
    }
    void addSongsDialog(String playlist) {
        LinearLayout col = dialogCol(t("Add songs"));
        Set<Long> existing = new HashSet<>(store.playlistSongs(playlist));
        Set<Long> chosen = new HashSet<>();
        ScrollView sv = new ScrollView(this);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        for (Song s : sortedSongs()) {
            boolean already = existing.contains(s.id);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(4), dp(10), dp(4), dp(10));
            IconView check = new IconView(this, "check", already ? Ui.FAINT : Ui.withAlpha(Ui.TEXT, 70));
            row.addView(check, lp(dp(26), dp(26)));
            TextView t = Ui.text(this, s.title, 15.5f, already ? Ui.FAINT : Ui.TEXT, false);
            t.setSingleLine(true); t.setEllipsize(TextUtils.TruncateAt.END);
            row.addView(t, lpM(0, -2, 12, 0, 0, 0));
            ((LinearLayout.LayoutParams) t.getLayoutParams()).weight = 1;
            if (!already) {
                row.setOnClickListener(v -> {
                    if (chosen.contains(s.id)) { chosen.remove(s.id); check.setColor(Ui.withAlpha(Ui.TEXT, 70)); }
                    else { chosen.add(s.id); check.setColor(accent()); }
                });
                ripple(row);
            }
            list.addView(row, lp(-1, -2));
        }
        sv.addView(list, new FrameLayout.LayoutParams(-1, -2));
        col.addView(sv, lp(-1, dp(360)));
        AlertDialog dialog = themedDialog(col);
        LinearLayout buttons = new LinearLayout(this);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        buttons.setGravity(Gravity.END);
        TextView cancel = Ui.text(this, t("Cancel"), 16, Ui.MUTED, true);
        cancel.setPadding(dp(16), dp(14), dp(16), dp(14));
        cancel.setOnClickListener(v -> dialog.dismiss());
        TextView add = Ui.text(this, t("Add"), 16, accent(), true);
        add.setPadding(dp(16), dp(14), dp(10), dp(14));
        add.setOnClickListener(v -> {
            List<Long> ids = store.playlistSongs(playlist);
            for (Song s : sortedSongs()) if (chosen.contains(s.id)) ids.add(s.id);
            store.setPlaylistSongs(playlist, ids);
            dialog.dismiss();
            toast(chosen.size() + " " + t("songs added"));
            openPlaylist(playlist);
        });
        buttons.addView(cancel); buttons.addView(add);
        col.addView(buttons, lpM(-1, -2, 0, 10, 0, 0));
        dialog.show();
    }
    // ---------- about (full screen, liquid glass) ----------
    void openAbout() {
        if (aboutWrap != null) root.removeView(aboutWrap);
        aboutWrap = new FrameLayout(this);
        aboutWrap.addView(new Ui.AmbientBg(this), new FrameLayout.LayoutParams(-1, -1));
        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(18), dp(12), dp(18), dp(30));
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        IconView back = new IconView(this, "back", Ui.HEAD);
        back.setPadding(dp(11), dp(11), dp(11), dp(11));
        back.setOnClickListener(v -> aboutWrap.setVisibility(View.GONE));
        top.addView(back, lp(dp(44), dp(44)));
        TextView eyebrow = Ui.text(this, t("ABOUT"), 12, Ui.HEAD_MUTED, true);
        eyebrow.setLetterSpacing(0.16f);
        eyebrow.setGravity(Gravity.CENTER);
        top.addView(eyebrow, lp(0, -2));
        ((LinearLayout.LayoutParams) eyebrow.getLayoutParams()).weight = 1;
        View spacer = new View(this);
        top.addView(spacer, lp(dp(44), dp(44)));
        col.addView(top, lp(-1, -2));
        // hero card
        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setGravity(Gravity.CENTER_HORIZONTAL);
        hero.setBackground(Ui.glass(this, 28, true));
        Ui.elevate(hero, 7);
        hero.setPadding(dp(22), dp(26), dp(22), dp(24));
        hero.addView(logoView(104));
        hero.addView(Ui.text(this, t("Duo Music"), 27, Ui.TEXT, true), lpM(-2, -2, 0, 14, 0, 0));
        hero.addView(Ui.text(this, t("Version 7.0"), 13.5f, Ui.MUTED, false), lpM(-2, -2, 0, 6, 0, 0));
        TextView tag = Ui.text(this,
                "Free and open-source offline music player.",
                14.5f, Ui.MUTED, false);
        tag.setGravity(Gravity.CENTER);
        tag.setLineSpacing(dp(4), 1f);
        hero.addView(tag, lpM(-1, -2, 0, 14, 0, 0));
        TextView counts = Ui.text(this,
                songs.size() + " songs  ·  " + grouped(true).size() + " albums  ·  "
                        + grouped(false).size() + " " + t("artists"),
                13, accent(), true);
        counts.setGravity(Gravity.CENTER);
        hero.addView(counts, lpM(-1, -2, 0, 16, 0, 0));
        col.addView(hero, lpM(-1, -2, 0, 14, 0, 0));
        // developer card
        TextView devHead = Ui.text(this, t("DEVELOPER"), 12, Ui.EYEBROW, true);
        devHead.setLetterSpacing(0.12f);
        col.addView(devHead, lpM(-2, -2, 4, 24, 0, 10));
        LinearLayout dev = new LinearLayout(this);
        dev.setOrientation(LinearLayout.VERTICAL);
        dev.setBackground(Ui.glass(this, 25, true));
        Ui.elevate(dev, 5);
        dev.setPadding(dp(20), dp(18), dp(20), dp(18));
        dev.addView(Ui.text(this, t("ShaHin RaHman"), 20, Ui.TEXT, true), lp(-2, -2));
        dev.addView(Ui.text(this, t("Digital Marketing & Technology Expert"),
                14, accent(), true), lpM(-2, -2, 0, 6, 0, 0));
        dev.addView(Ui.text(this, t("@creativewithshahin"),
                13.5f, Ui.MUTED, false), lpM(-2, -2, 0, 3, 0, 0));
        col.addView(dev, lp(-1, -2));
        // links
        TextView linkHead = Ui.text(this, t("CONNECT"), 12, Ui.EYEBROW, true);
        linkHead.setLetterSpacing(0.12f);
        col.addView(linkHead, lpM(-2, -2, 4, 24, 0, 10));
        LinearLayout links = new LinearLayout(this);
        links.setOrientation(LinearLayout.VERTICAL);
        links.setBackground(Ui.glass(this, 25, true));
        Ui.elevate(links, 5);
        links.setPadding(dp(6), dp(6), dp(6), dp(6));
        String[][] rows = {
                {"globe", "Website", "creativewithshahin.onrender.com",
                        "https://creativewithshahin.onrender.com"},
                {"github", "GitHub", "github.com/creativewithshahin",
                        "https://github.com/creativewithshahin"},
                {"facebook", "Facebook", "@creativewithshahin",
                        "https://facebook.com/creativewithshahin"},
        };
        for (int i = 0; i < rows.length; i++) {
            String[] r = rows[i];
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(10), dp(11), dp(10), dp(11));
            FrameLayout iconBox = new FrameLayout(this);
            iconBox.setBackground(Ui.glass(this, 14));
            IconView iv = new IconView(this, r[0], Ui.TEXT);
            FrameLayout.LayoutParams ip = new FrameLayout.LayoutParams(dp(22), dp(22));
            ip.gravity = Gravity.CENTER;
            iconBox.addView(iv, ip);
            row.addView(iconBox, lp(dp(43), dp(43)));
            LinearLayout texts = new LinearLayout(this);
            texts.setOrientation(LinearLayout.VERTICAL);
            texts.addView(Ui.text(this, t(r[1]), 15.5f, Ui.TEXT, true), lp(-2, -2));
            texts.addView(Ui.text(this, r[2], 13, Ui.MUTED, false), lpM(-2, -2, 0, 3, 0, 0));
            row.addView(texts, lpM(0, -2, 13, 0, 8, 0));
            ((LinearLayout.LayoutParams) texts.getLayoutParams()).weight = 1;
            row.addView(new IconView(this, "external", Ui.MUTED), lp(dp(18), dp(18)));
            final String url = r[3];
            row.setOnClickListener(v -> {
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
                } catch (Exception e) {
                    toast(t("Could not open link"));
                }
            });
            ripple(row);
            links.addView(row, lp(-1, -2));
            if (i < rows.length - 1) {
                View divider = new View(this);
                divider.setBackgroundColor(Ui.withAlpha(Ui.TEXT, 22));
                links.addView(divider, lpM(-1, 1, 66, 0, 10, 0));
            }
        }
        col.addView(links, lp(-1, -2));
        TextView foot = Ui.text(this,
                "Duo Music is free and open source.\nMade with care.",
                12.5f, Ui.HEAD_MUTED, false);
        foot.setGravity(Gravity.CENTER);
        foot.setLineSpacing(dp(4), 1f);
        col.addView(foot, lpM(-1, -2, 0, 24, 0, 0));
        sv.addView(col, new FrameLayout.LayoutParams(-1, -2));
        aboutWrap.addView(sv, new FrameLayout.LayoutParams(-1, -1));
        root.addView(aboutWrap, new FrameLayout.LayoutParams(-1, -1));
        aboutWrap.bringToFront();
    }

    // ---------- equalizer (full screen, liquid glass) ----------
    static final String[] EQ_PRESET_NAMES =
            {"Flat", "Bass", "Treble", "Vocal", "Pop", "Rock", "Classical", "Dance"};
    static final float[][] EQ_PRESETS = {
            {0, 0, 0, 0, 0}, {7, 5, 1, 0, 0}, {0, 0, 1, 5, 7}, {-2, 1, 5, 4, 0},
            {4, 2, 0, 3, 5}, {6, 4, -1, 3, 6}, {5, 3, 0, 3, 5}, {7, 4, 0, 4, 6}};
    static final String[] EQ_BAND_LABELS = {"60 Hz", "230 Hz", "910 Hz", "3.6 kHz", "14 kHz"};

    void applyAudio() {
        if (PlayerService.instance == null) {
            startService(new Intent(this, PlayerService.class));
            handler.postDelayed(this::applyAudio, 350);
            return;
        }
        PlayerService.instance.applyAudioSettings();
    }
    SeekBar glassSeek(int max, int progress) {
        SeekBar sb = new SeekBar(this);
        sb.setMax(max);
        sb.setProgress(progress);
        if (Ui.liquid()) {
            android.graphics.drawable.LayerDrawable track =
                    new android.graphics.drawable.LayerDrawable(
                            new android.graphics.drawable.Drawable[]{
                                    Ui.liquidGlass(this, 9, 0xFF3E8BFF),
                                    new android.graphics.drawable.ClipDrawable(
                                            Ui.liquidGlassColor(this, 9, Ui.ACCENT, false),
                                            Gravity.START,
                                            android.graphics.drawable.ClipDrawable.HORIZONTAL)});
            track.setId(0, android.R.id.background);
            track.setId(1, android.R.id.progress);
            sb.setProgressDrawable(track);
            android.graphics.drawable.Drawable thumb = Ui.liquidGlassOval(this, 0xFF9B5CFF);
            thumb.setBounds(0, 0, dp(26), dp(26));
            sb.setThumb(thumb);
            sb.setThumbOffset(dp(10));
            sb.setPadding(dp(14), dp(10), dp(14), dp(10));
            sb.setMinimumHeight(dp(34));
        } else {
            sb.getProgressDrawable().setTint(accent());
            if (sb.getThumb() != null) sb.getThumb().setTint(accent());
            sb.setPadding(dp(6), dp(8), dp(6), dp(8));
        }
        return sb;
    }
    LinearLayout glassCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(Ui.glass(this, 25, true));
        Ui.elevate(card, 5);
        card.setPadding(dp(18), dp(16), dp(18), dp(16));
        return card;
    }
    View sliderRow(String label, String value, SeekBar seek, TextView valueView) {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(Ui.text(this, label, 14.5f, Ui.TEXT, true), lp(0, -2));
        ((LinearLayout.LayoutParams) head.getChildAt(0).getLayoutParams()).weight = 1;
        valueView.setText(value);
        head.addView(valueView, lp(-2, -2));
        wrap.addView(head, lp(-1, -2));
        wrap.addView(seek, lpM(-1, -2, 0, 2, 0, 6));
        return wrap;
    }

    void openEqualizer() {
        if (eqWrap != null) root.removeView(eqWrap);
        eqWrap = new FrameLayout(this);
        eqWrap.addView(new Ui.AmbientBg(this), new FrameLayout.LayoutParams(-1, -1));
        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(18), dp(12), dp(18), dp(30));
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        IconView back = new IconView(this, "back", Ui.HEAD);
        back.setPadding(dp(11), dp(11), dp(11), dp(11));
        back.setOnClickListener(v -> eqWrap.setVisibility(View.GONE));
        top.addView(back, lp(dp(44), dp(44)));
        TextView eyebrow = Ui.text(this, t("EQUALIZER"), 12, Ui.HEAD_MUTED, true);
        eyebrow.setLetterSpacing(0.16f);
        eyebrow.setGravity(Gravity.CENTER);
        top.addView(eyebrow, lp(0, -2));
        ((LinearLayout.LayoutParams) eyebrow.getLayoutParams()).weight = 1;
        View spacer = new View(this);
        top.addView(spacer, lp(dp(44), dp(44)));
        col.addView(top, lp(-1, -2));
        col.addView(Ui.text(this, t("Equalizer"), 28, Ui.HEAD, true), lpM(-2, -2, 2, 10, 0, 4));
        Song cur = currentSong();
        col.addView(Ui.text(this, cur != null
                        ? t("Now playing: ") + cur.title
                        : "Play a song to hear the effect, or set it up now.",
                13.5f, Ui.MUTED, false), lpM(-1, -2, 2, 0, 0, 16));
        // on/off card
        LinearLayout onCard = glassCard();
        LinearLayout onRow = new LinearLayout(this);
        onRow.setOrientation(LinearLayout.HORIZONTAL);
        onRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout onTexts = new LinearLayout(this);
        onTexts.setOrientation(LinearLayout.VERTICAL);
        onTexts.addView(Ui.text(this, t("Equalizer"), 16, Ui.TEXT, true), lp(-2, -2));
        onTexts.addView(Ui.text(this, t(store.eqEnabled() ? "On" : "Off"),
                13, Ui.MUTED, false), lpM(-2, -2, 0, 3, 0, 0));
        onRow.addView(onTexts, lp(0, -2));
        ((LinearLayout.LayoutParams) onTexts.getLayoutParams()).weight = 1;
        View sw = switchView(store.eqEnabled());
        onRow.addView(sw, lp(dp(46), dp(27)));
        onCard.addView(onRow, lp(-1, -2));
        onCard.setOnClickListener(v -> {
            store.setEqEnabled(!store.eqEnabled());
            applyAudio();
            openEqualizer();
        });
        ripple(onCard);
        col.addView(onCard, lp(-1, -2));
        // presets
        TextView presetHead = Ui.text(this, t("PRESETS"), 12, Ui.EYEBROW, true);
        presetHead.setLetterSpacing(0.12f);
        col.addView(presetHead, lpM(-2, -2, 4, 22, 0, 10));
        LinearLayout chips = new LinearLayout(this);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        chips.setPadding(dp(2), dp(2), dp(2), dp(6));
        for (int i = 0; i < EQ_PRESET_NAMES.length; i++) {
            final int idx = i;
            boolean selected = store.eqPreset().equals(EQ_PRESET_NAMES[i]);
            TextView chip = Ui.text(this, t(EQ_PRESET_NAMES[i]), 14,
                    selected ? Ui.ON_ACCENT : Ui.TEXT, true);
            chip.setGravity(Gravity.CENTER);
            chip.setBackground(selected ? Ui.accentGlass(this, 21) : Ui.glass(this, 21));
            Ui.elevate(chip, 3);
            chip.setPadding(dp(18), dp(10), dp(18), dp(10));
            chip.setOnClickListener(v -> {
                store.setEqPreset(EQ_PRESET_NAMES[idx]);
                store.setEqBands(EQ_PRESETS[idx].clone());
                store.setEqEnabled(true);
                applyAudio();
                openEqualizer();
            });
            ripple(chip);
            chips.addView(chip, lpM(-2, -2, 0, 0, 10, 0));
        }
        col.addView(hScrollOf(chips), lp(-1, -2));
        // 5 bands
        LinearLayout bandCard = glassCard();
        float[] bands = store.eqBands();
        for (int i = 0; i < 5; i++) {
            final int band = i;
            TextView value = Ui.text(this, t(""), 13, accent(), true);
            SeekBar seek = glassSeek(240, Math.round((bands[i] + 12) * 10));
            seek.setEnabled(store.eqEnabled());
            seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                public void onProgressChanged(SeekBar sb, int p, boolean fromUser) {
                    float db = p / 10f - 12f;
                    value.setText(String.format(java.util.Locale.US, "%+.1f dB", db));
                    if (fromUser) {
                        float[] cur2 = store.eqBands();
                        cur2[band] = db;
                        store.setEqBands(cur2);
                        store.setEqPreset("Custom");
                        applyAudio();
                    }
                }
                public void onStartTrackingTouch(SeekBar sb) {}
                public void onStopTrackingTouch(SeekBar sb) {}
            });
            bandCard.addView(sliderRow(EQ_BAND_LABELS[i],
                    String.format(java.util.Locale.US, "%+.1f dB", bands[i]), seek, value),
                    lp(-1, -2));
        }
        col.addView(bandCard, lpM(-1, -2, 0, 8, 0, 0));
        // bass + virtualizer
        TextView fxHead = Ui.text(this, t("EFFECTS"), 12, Ui.EYEBROW, true);
        fxHead.setLetterSpacing(0.12f);
        col.addView(fxHead, lpM(-2, -2, 4, 22, 0, 10));
        LinearLayout fxCard = glassCard();
        TextView bassVal = Ui.text(this, t(""), 13, accent(), true);
        SeekBar bassSeek = glassSeek(100, store.bass() / 10);
        bassSeek.setEnabled(store.eqEnabled());
        bassSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar sb, int p, boolean fromUser) {
                bassVal.setText(p + "%");
                if (fromUser) { store.setBass(p * 10); applyAudio(); }
            }
            public void onStartTrackingTouch(SeekBar sb) {}
            public void onStopTrackingTouch(SeekBar sb) {}
        });
        fxCard.addView(sliderRow(t("Bass boost"), (store.bass() / 10) + "%", bassSeek, bassVal),
                lp(-1, -2));
        TextView virtVal = Ui.text(this, t(""), 13, accent(), true);
        SeekBar virtSeek = glassSeek(100, store.virtualizer() / 10);
        virtSeek.setEnabled(store.eqEnabled());
        virtSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar sb, int p, boolean fromUser) {
                virtVal.setText(p + "%");
                if (fromUser) { store.setVirtualizer(p * 10); applyAudio(); }
            }
            public void onStartTrackingTouch(SeekBar sb) {}
            public void onStopTrackingTouch(SeekBar sb) {}
        });
        fxCard.addView(sliderRow(t("Virtualizer (surround)"), (store.virtualizer() / 10) + "%",
                virtSeek, virtVal), lp(-1, -2));
        col.addView(fxCard, lp(-1, -2));
        // speed + pitch
        TextView spHead = Ui.text(this, t("SPEED & PITCH"), 12, Ui.EYEBROW, true);
        spHead.setLetterSpacing(0.12f);
        col.addView(spHead, lpM(-2, -2, 4, 22, 0, 10));
        LinearLayout spCard = glassCard();
        TextView speedVal = Ui.text(this, t(""), 13, accent(), true);
        SeekBar speedSeek = glassSeek(150, Math.round((store.speed() - 0.5f) * 100));
        speedSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar sb, int p, boolean fromUser) {
                float v = 0.5f + p / 100f;
                speedVal.setText(String.format(java.util.Locale.US, "%.2fx", v));
                if (fromUser) { store.setSpeed(v); applyAudio(); }
            }
            public void onStartTrackingTouch(SeekBar sb) {}
            public void onStopTrackingTouch(SeekBar sb) {}
        });
        spCard.addView(sliderRow(t("Playback speed"),
                String.format(java.util.Locale.US, "%.2fx", store.speed()), speedSeek, speedVal),
                lp(-1, -2));
        LinearLayout speedChips = new LinearLayout(this);
        speedChips.setOrientation(LinearLayout.HORIZONTAL);
        float[] speeds = {0.75f, 1f, 1.25f, 1.5f, 2f};
        for (float sp : speeds) {
            TextView chip = Ui.text(this,
                    String.format(java.util.Locale.US, "%.2fx", sp), 13, Ui.TEXT, true);
            chip.setGravity(Gravity.CENTER);
            chip.setBackground(Ui.glass(this, 19));
            chip.setPadding(dp(14), dp(8), dp(14), dp(8));
            chip.setOnClickListener(v -> {
                store.setSpeed(sp); applyAudio(); openEqualizer();
            });
            ripple(chip);
            speedChips.addView(chip, lpM(-2, -2, 0, 0, 8, 0));
        }
        spCard.addView(hScrollOf(speedChips), lpM(-1, -2, 0, 4, 0, 12));
        TextView pitchVal = Ui.text(this, t(""), 13, accent(), true);
        SeekBar pitchSeek = glassSeek(100, Math.round((store.pitch() - 0.5f) * 100));
        pitchSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar sb, int p, boolean fromUser) {
                float v = 0.5f + p / 100f;
                pitchVal.setText(String.format(java.util.Locale.US, "%.2fx", v));
                if (fromUser) { store.setPitch(v); applyAudio(); }
            }
            public void onStartTrackingTouch(SeekBar sb) {}
            public void onStopTrackingTouch(SeekBar sb) {}
        });
        spCard.addView(sliderRow(t("Pitch (voice change)"),
                String.format(java.util.Locale.US, "%.2fx", store.pitch()), pitchSeek, pitchVal),
                lp(-1, -2));
        col.addView(spCard, lp(-1, -2));
        TextView reset = pillButton(t("Reset equalizer"), false);
        reset.setOnClickListener(v -> {
            store.setEqPreset("Flat");
            store.setEqBands(new float[5]);
            store.setBass(0);
            store.setVirtualizer(0);
            store.setSpeed(1f);
            store.setPitch(1f);
            applyAudio();
            openEqualizer();
            toast(t("Equalizer reset"));
        });
        LinearLayout resetWrap = new LinearLayout(this);
        resetWrap.setGravity(Gravity.CENTER);
        resetWrap.addView(reset);
        col.addView(resetWrap, lpM(-1, -2, 0, 22, 0, 0));
        sv.addView(col, new FrameLayout.LayoutParams(-1, -2));
        eqWrap.addView(sv, new FrameLayout.LayoutParams(-1, -1));
        root.addView(eqWrap, new FrameLayout.LayoutParams(-1, -1));
        eqWrap.bringToFront();
    }
    void backupDialog() {
        LinearLayout col = dialogCol(t("Backup & restore"));
        AlertDialog[] holder = new AlertDialog[1];
        col.addView(dialogItem(t("Backup to file"), v -> {
            holder[0].dismiss();
            Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT)
                    .addCategory(Intent.CATEGORY_OPENABLE)
                    .setType("application/json")
                    .putExtra(Intent.EXTRA_TITLE, "duo-music-backup.json");
            startActivityForResult(intent, 61);
        }));
        col.addView(dialogItem(t("Restore from file"), v -> {
            holder[0].dismiss();
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT)
                    .addCategory(Intent.CATEGORY_OPENABLE)
                    .setType("*/*");
            startActivityForResult(intent, 62);
        }));
        holder[0] = themedDialog(col);
        holder[0].show();
    }
    @Override protected void onActivityResult(int code, int result, Intent data) {
        super.onActivityResult(code, result, data);
        if (result != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        if (code == 61) {
            try (OutputStream out = getContentResolver().openOutputStream(uri)) {
                out.write(store.exportJson().getBytes(StandardCharsets.UTF_8));
                toast(t("Backup saved"));
            } catch (Exception e) { toast(t("Backup failed")); }
        } else if (code == 62) {
            try (InputStream in = getContentResolver().openInputStream(uri);
                 BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) sb.append(line);
                if (store.importJson(sb.toString())) { toast(t("Restore complete")); render(); }
                else toast(t("This file is not a Duo Music backup"));
            } catch (Exception e) { toast(t("Restore failed")); }
        }
    }
}
