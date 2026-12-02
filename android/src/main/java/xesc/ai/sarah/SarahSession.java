package xesc.ai.sarah;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import java.io.File;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;

/**
 * Coordinates Sarah conversation session across all Android apps.
 * Streams sentences from the laptop through CloudClient and plays each with SarahVoicePlayer.
 */
public final class SarahSession {
    private static final String TAG = "SarahSession";
    private static final String[] END = new String[0];

    public interface Listener {
        void onThinking();
        void onReply(String textSoFar, String mood);
        void onSpoken();
        void onFailed(String message);
    }

    private final Context context;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final ExecutorService network = Executors.newSingleThreadExecutor();
    private final ExecutorService speaker = Executors.newSingleThreadExecutor();
    private final SarahVoicePlayer voice;
    private final SarahLineLibrary library;
    private BlockingQueue<String[]> sentences = new LinkedBlockingQueue<>();
    private volatile boolean cancelled;

    public SarahSession(Context context) {
        this.context = context.getApplicationContext();
        this.voice = new SarahVoicePlayer(this.context);
        this.library = new SarahLineLibrary(this.context);
    }

    public void stop() {
        cancelled = true;
        voice.stop();
        sentences.clear();
        sentences.add(END);
    }

    public void ask(String text, Listener listener) {
        stop();
        cancelled = false;
        sentences = new LinkedBlockingQueue<>();
        ui.post(listener::onThinking);

        final SarahCloudClient cloud = new SarahCloudClient(context);

        // Background audio playback thread
        speaker.execute(() -> {
            try {
                for (String[] part; (part = sentences.take()) != END; ) {
                    if (cancelled) break;
                    play(cloud, part[0], part[1], part[2]);
                }
            } catch (InterruptedException ignored) {
            } finally {
                if (!cancelled) ui.post(listener::onSpoken);
            }
        });

        // Network communication thread
        network.execute(() -> {
            try {
                StringBuilder accum = new StringBuilder();
                final String[] firstMood = new String[]{"neutral"};
                SarahCloudClient.PartListener onPart = (sentence, mood, audioUrl) -> {
                    if (cancelled) return;
                    if (accum.length() > 0) accum.append(" ");
                    accum.append(sentence);
                    if ("neutral".equals(firstMood[0])) firstMood[0] = mood;
                    final String shown = accum.toString();
                    final String m = firstMood[0];
                    ui.post(() -> listener.onReply(shown, m));
                    sentences.add(new String[]{sentence, mood, audioUrl});
                };

                // Check for laptop commands or chat
                cloud.chat(text, onPart);
                sentences.add(END);
            } catch (Exception e) {
                Log.e(TAG, "Request error: " + e.getMessage());
                if (!cancelled) ui.post(() -> listener.onFailed(e.getMessage() != null ? e.getMessage() : "Error"));
                sentences.add(END);
            }
        });
    }

    private void play(SarahCloudClient cloud, String text, String mood, String audioUrl) {
        String h = SarahLineLibrary.hash(text, mood);
        File cached = library.cacheFile(h);
        try {
            if (!cached.exists()) {
                cloud.download(audioUrl, cached);
            }
        } catch (Exception e) {
            Log.e(TAG, "Line download failed: " + e.getMessage());
            return;
        }

        final Object lock = new Object();
        synchronized (lock) {
            voice.play(cached, () -> {
                synchronized (lock) {
                    lock.notifyAll();
                }
            });
            try {
                lock.wait(15000);
            } catch (InterruptedException ignored) {}
        }
    }
}
