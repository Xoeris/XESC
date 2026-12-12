package xesc.ai.assistant;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.util.Log;
import java.io.File;

/** Plays downloaded voice line MP3s through Android USAGE_ASSISTANT. */
public final class AssistantVoicePlayer {
    private static final String TAG = "AssistantVoicePlayer";
    private final Context context;
    private MediaPlayer player;

    public AssistantVoicePlayer(Context context) {
        this.context = context.getApplicationContext();
    }

    public synchronized void stop() {
        if (player != null) {
            try { player.release(); } catch (Exception ignored) {}
            player = null;
        }
    }

    public synchronized void play(File file, Runnable onCompletion) {
        stop();
        if (file == null || !file.exists()) {
            if (onCompletion != null) onCompletion.run();
            return;
        }
        try {
            MediaPlayer mp = new MediaPlayer();
            mp.setAudioAttributes(new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANT)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build());
            mp.setDataSource(file.getPath());
            mp.setOnCompletionListener(mediaPlayer -> {
                mediaPlayer.release();
                synchronized (AssistantVoicePlayer.this) {
                    if (player == mediaPlayer) player = null;
                }
                if (onCompletion != null) onCompletion.run();
            });
            mp.prepare();
            mp.start();
            player = mp;
        } catch (Exception e) {
            Log.e(TAG, "Audio playback error: " + e.getMessage());
            player = null;
            if (onCompletion != null) onCompletion.run();
        }
    }
}
