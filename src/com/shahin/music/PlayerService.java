package com.shahin.music;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.media.MediaMetadata;
import android.media.MediaPlayer;
import android.media.PlaybackParams;
import android.media.audiofx.BassBoost;
import android.media.audiofx.Equalizer;
import android.media.audiofx.Virtualizer;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class PlayerService extends Service implements MediaPlayer.OnCompletionListener,
        MediaPlayer.OnPreparedListener, MediaPlayer.OnErrorListener {
    public interface Listener { void onPlayerChanged(); }
    public static Listener listener;
    public static PlayerService instance;

    public static final String A_PLAY_PAUSE = "com.shahin.music.PLAY_PAUSE";
    public static final String A_NEXT = "com.shahin.music.NEXT";
    public static final String A_PREV = "com.shahin.music.PREV";
    public static final String A_STOP = "com.shahin.music.STOP";

    private MediaPlayer player;
    private MediaSession session;
    private AudioManager audioManager;
    private AudioFocusRequest focusRequest;
    private Store store;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Random random = new Random();

    public List<Song> queue = new ArrayList<>();
    public int index = -1;
    public boolean prepared = false, playing = false, pendingPlay = false;
    private int pendingSeek = 0, listenedBuffer = 0;
    private Equalizer equalizer;
    private BassBoost bassBoost;
    private Virtualizer virtualizer;
    private int effectsSession = -1;
    private boolean resumeOnFocus = false;

    private final BroadcastReceiver noisy = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) { if (playing) pause(); }
    };
    private final Runnable ticker = new Runnable() {
        @Override public void run() {
            if (playing) {
                listenedBuffer++;
                if (listenedBuffer >= 10) { store.addListened(listenedBuffer); listenedBuffer = 0; }
                Song s = current();
                if (s != null) store.saveLast(s.id, position());
            }
            handler.postDelayed(this, 1000);
        }
    };

    @Override public void onCreate() {
        super.onCreate();
        instance = this; store = new Store(this);
        audioManager = (AudioManager) getSystemService(AUDIO_SERVICE);
        player = new MediaPlayer();
        player.setWakeMode(getApplicationContext(), PowerManager.PARTIAL_WAKE_LOCK);
        player.setAudioAttributes(new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());
        player.setOnCompletionListener(this);
        player.setOnPreparedListener(this);
        player.setOnErrorListener(this);
        session = new MediaSession(this, "DuoMusic");
        session.setCallback(new MediaSession.Callback() {
            @Override public void onPlay() { resume(); }
            @Override public void onPause() { pause(); }
            @Override public void onSkipToNext() { next(true); }
            @Override public void onSkipToPrevious() { prev(); }
            @Override public void onSeekTo(long pos) { seekTo((int) pos); }
            @Override public void onStop() { stopPlayback(); }
        });
        session.setActive(true);
        registerReceiver(noisy, new IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY));
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        nm.createNotificationChannel(new NotificationChannel("playback", "Playback",
                NotificationManager.IMPORTANCE_LOW));
        handler.postDelayed(ticker, 1000);
        applyAudioSettings();
    }

    /** (Re)attach EQ/bass/virtualizer to the player session and apply the
     *  saved settings. Safe to call any time; effects survive track changes
     *  because they bind to the audio session, and levels are re-applied
     *  on every load/prepare. */
    public void applyAudioSettings() {
        if (player == null) return;
        try {
            int sessionId = player.getAudioSessionId();
            if (sessionId != effectsSession) {
                releaseEffects();
                equalizer = new Equalizer(0, sessionId);
                bassBoost = new BassBoost(0, sessionId);
                virtualizer = new Virtualizer(0, sessionId);
                effectsSession = sessionId;
            }
            boolean on = store.eqEnabled();
            if (equalizer != null) {
                equalizer.setEnabled(on);
                if (on) {
                    short bands = equalizer.getNumberOfBands();
                    short[] range = equalizer.getBandLevelRange();
                    float[] levels = store.eqBands();
                    for (short b = 0; b < bands; b++) {
                        int logical = bands <= 1 ? 2
                                : Math.round(b * 4f / (bands - 1));
                        int mb = Math.round(levels[logical] * 100f);
                        mb = Math.max(range[0], Math.min(range[1], mb));
                        try { equalizer.setBandLevel(b, (short) mb); }
                        catch (Exception ignored) {}
                    }
                }
            }
            if (bassBoost != null) {
                bassBoost.setEnabled(on && store.bass() > 0);
                if (bassBoost.getStrengthSupported())
                    bassBoost.setStrength((short) store.bass());
            }
            if (virtualizer != null) {
                virtualizer.setEnabled(on && store.virtualizer() > 0);
                if (virtualizer.getStrengthSupported())
                    virtualizer.setStrength((short) store.virtualizer());
            }
        } catch (Exception ignored) {}
        if (playing) applyPlaybackParams();
    }
    private void releaseEffects() {
        try { if (equalizer != null) equalizer.release(); } catch (Exception ignored) {}
        try { if (bassBoost != null) bassBoost.release(); } catch (Exception ignored) {}
        try { if (virtualizer != null) virtualizer.release(); } catch (Exception ignored) {}
        equalizer = null; bassBoost = null; virtualizer = null;
    }
    /** Speed + pitch (voice change). Applied only while playing so that
     *  adjusting sliders never starts a paused song by itself. */
    public void applyPlaybackParams() {
        if (player == null || !prepared) return;
        float speed = Math.max(0.5f, Math.min(2f, store.speed()));
        float pitch = Math.max(0.5f, Math.min(2f, store.pitch()));
        try {
            player.setPlaybackParams(new PlaybackParams()
                    .setSpeed(speed).setPitch(pitch)
                    .setAudioFallbackMode(PlaybackParams.AUDIO_FALLBACK_MODE_FAIL));
        } catch (Exception e) {
            try {
                player.setPlaybackParams(new PlaybackParams().setSpeed(speed));
            } catch (Exception ignored) {}
        }
    }
    public boolean eqAvailable() {
        try {
            if (equalizer == null) applyAudioSettings();
            return equalizer != null;
        } catch (Exception e) { return false; }
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && intent.getAction() != null) {
            switch (intent.getAction()) {
                case A_PLAY_PAUSE: toggle(); break;
                case A_NEXT: next(true); break;
                case A_PREV: prev(); break;
                case A_STOP: stopPlayback(); break;
            }
        }
        return START_STICKY;
    }
    @Override public IBinder onBind(Intent intent) { return null; }

    public Song current() {
        return (index >= 0 && index < queue.size()) ? queue.get(index) : null;
    }
    public int position() {
        try { return prepared ? player.getCurrentPosition() : pendingSeek; }
        catch (Exception e) { return 0; }
    }
    public int duration() {
        Song s = current();
        try { return prepared ? player.getDuration() : (s != null ? (int) s.duration : 0); }
        catch (Exception e) { return s != null ? (int) s.duration : 0; }
    }
    public int audioSessionId() { return player != null ? player.getAudioSessionId() : 0; }

    public void playQueue(List<Song> songs, int start, int seekMs) {
        if (songs == null || songs.isEmpty()) return;
        queue = new ArrayList<>(songs);
        index = Math.max(0, Math.min(start, queue.size() - 1));
        load(true, seekMs, true);
    }
    /** Restore last track paused (mini-player) without auto-playing. */
    public void restore(Song s, int seekMs) {
        if (s == null || current() != null) return;
        queue = new ArrayList<>(); queue.add(s); index = 0;
        load(false, seekMs, false);
    }
    private void load(boolean autoplay, int seekMs, boolean countPlay) {
        Song s = current(); if (s == null) return;
        try {
            player.reset(); prepared = false; playing = false;
            pendingPlay = autoplay; pendingSeek = seekMs;
            player.setDataSource(this, s.uri);
            player.prepareAsync();
            if (countPlay) { store.incPlay(s.id); store.addHistory(s.id); }
            store.saveLast(s.id, seekMs);
            updateNotification(); notifyChanged();
        } catch (Exception e) {
            playing = false; notifyChanged();
        }
    }
    @Override public void onPrepared(MediaPlayer mp) {
        prepared = true;
        if (pendingSeek > 0) { try { player.seekTo(pendingSeek); } catch (Exception ignored) {} }
        applyAudioSettings();
        if (pendingPlay) startPlaying();
        updateNotification(); notifyChanged();
    }
    private boolean requestFocus() {
        if (Build.VERSION.SDK_INT >= 26) {
            focusRequest = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                    .setOnAudioFocusChangeListener(change -> {
                        if (change == AudioManager.AUDIOFOCUS_LOSS) pause();
                        else if (change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) {
                            resumeOnFocus = playing; pause();
                        } else if (change == AudioManager.AUDIOFOCUS_GAIN && resumeOnFocus) {
                            resumeOnFocus = false; resume();
                        }
                    }).build();
            return audioManager.requestAudioFocus(focusRequest) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED;
        }
        return true;
    }
    private void startPlaying() {
        if (!prepared) { pendingPlay = true; return; }
        requestFocus();
        player.start(); playing = true; pendingPlay = false;
        applyAudioSettings();
        updateNotification(); notifyChanged();
    }
    public void resume() { if (current() != null) startPlaying(); }
    public void pause() {
        if (prepared && playing) { try { player.pause(); } catch (Exception ignored) {} }
        playing = false; pendingPlay = false;
        Song s = current();
        if (s != null) store.saveLast(s.id, position());
        if (listenedBuffer > 0) { store.addListened(listenedBuffer); listenedBuffer = 0; }
        updateNotification(); notifyChanged();
    }
    public void toggle() { if (playing) pause(); else resume(); }
    public void seekTo(int ms) {
        if (prepared) { try { player.seekTo(ms); } catch (Exception ignored) {} }
        else pendingSeek = ms;
        notifyChanged();
    }
    public void next(boolean manual) {
        if (queue.isEmpty()) return;
        if (!manual && store.repeat() == 2) { load(true, 0, true); return; }
        int n;
        if (store.shuffle() && queue.size() > 1) {
            do { n = random.nextInt(queue.size()); } while (n == index);
        } else {
            n = index + 1;
            if (n >= queue.size()) {
                if (!manual && store.repeat() == 0) { pause(); seekTo(0); return; }
                n = 0;
            }
        }
        index = n; load(true, 0, true);
    }
    public void prev() {
        if (queue.isEmpty()) return;
        if (position() > 4000) { seekTo(0); if (!playing) resume(); return; }
        index = index - 1 < 0 ? queue.size() - 1 : index - 1;
        load(true, 0, true);
    }
    public void jumpTo(int i) {
        if (i < 0 || i >= queue.size()) return;
        index = i; load(true, 0, true);
    }
    @Override public void onCompletion(MediaPlayer mp) { playing = false; next(false); }
    @Override public boolean onError(MediaPlayer mp, int what, int extra) {
        playing = false; prepared = false; notifyChanged(); return true;
    }
    public void stopPlayback() {
        pause();
        stopForeground(true);
        notifyChanged();
    }
    private void notifyChanged() {
        updateSession();
        if (listener != null) listener.onPlayerChanged();
    }
    private void updateSession() {
        Song s = current(); if (s == null || session == null) return;
        session.setMetadata(new MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, s.title)
                .putString(MediaMetadata.METADATA_KEY_ARTIST, s.artist)
                .putString(MediaMetadata.METADATA_KEY_ALBUM, s.album)
                .putLong(MediaMetadata.METADATA_KEY_DURATION, duration()).build());
        session.setPlaybackState(new PlaybackState.Builder()
                .setActions(PlaybackState.ACTION_PLAY | PlaybackState.ACTION_PAUSE |
                        PlaybackState.ACTION_SKIP_TO_NEXT | PlaybackState.ACTION_SKIP_TO_PREVIOUS |
                        PlaybackState.ACTION_SEEK_TO | PlaybackState.ACTION_STOP)
                .setState(playing ? PlaybackState.STATE_PLAYING : PlaybackState.STATE_PAUSED,
                        position(), playing ? 1f : 0f).build());
    }
    private PendingIntent actionIntent(String action, int code) {
        Intent i = new Intent(this, PlayerService.class).setAction(action);
        return PendingIntent.getForegroundService(this, code, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
    private void updateNotification() {
        Song s = current(); if (s == null) return;
        Intent open = new Intent(this, MainActivity.class);
        PendingIntent content = PendingIntent.getActivity(this, 0, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b = new Notification.Builder(this, "playback")
                .setSmallIcon(R.drawable.logo)
                .setColor(0xFF6D5DF6)
                .setContentTitle(s.title)
                .setContentText(s.artist)
                .setSubText("Duo Music")
                .setContentIntent(content)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setOngoing(playing)
                .addAction(new Notification.Action.Builder(
                        android.R.drawable.ic_media_previous, "Previous", actionIntent(A_PREV, 1)).build())
                .addAction(new Notification.Action.Builder(
                        playing ? android.R.drawable.ic_media_pause : android.R.drawable.ic_media_play,
                        playing ? "Pause" : "Play", actionIntent(A_PLAY_PAUSE, 2)).build())
                .addAction(new Notification.Action.Builder(
                        android.R.drawable.ic_media_next, "Next", actionIntent(A_NEXT, 3)).build())
                .setStyle(new Notification.MediaStyle()
                        .setMediaSession(session.getSessionToken())
                        .setShowActionsInCompactView(0, 1, 2));
        boolean artSet = false;
        try {
            Uri art = Uri.parse("content://media/external/audio/albumart/" + s.albumId);
            try (InputStream in = getContentResolver().openInputStream(art)) {
                if (in != null) {
                    Bitmap bmp = BitmapFactory.decodeStream(in);
                    if (bmp != null) { b.setLargeIcon(bmp); artSet = true; }
                }
            }
        } catch (Exception ignored) {}
        if (!artSet) {
            try {
                Bitmap logo = BitmapFactory.decodeResource(getResources(), R.drawable.logo);
                if (logo != null) b.setLargeIcon(logo);
            } catch (Exception ignored) {}
        }
        try { startForeground(7, b.build()); } catch (Exception ignored) {}
    }
    @Override public void onDestroy() {
        handler.removeCallbacks(ticker);
        try { unregisterReceiver(noisy); } catch (Exception ignored) {}
        if (listenedBuffer > 0) store.addListened(listenedBuffer);
        releaseEffects();
        if (player != null) player.release();
        if (session != null) session.release();
        instance = null;
        super.onDestroy();
    }
}
