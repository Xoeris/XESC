package xesc.ai.verbate;

import android.content.Context;
import android.util.Log;
import xime.system.optimization.zenith.BackgroundZenith;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public class IndonesianWordsVerbate {

    private static final String TAG = "IndonesianWordsVerbate";
    private static final Map<String, Double> WEIGHTS = new HashMap<>();
    private static volatile boolean initialized = false;
    private static volatile boolean loading = false;
    private static final CountDownLatch latch = new CountDownLatch(1);

    /**
     * Initializes loading from assets/id_words.zip on a background thread.
     */
    public static synchronized void init(Context context) {
        if (initialized || loading) return;
        loading = true;

        BackgroundZenith.execute(() -> {
            try (ZipInputStream zis = new ZipInputStream(context.getAssets().open("id_words.zip"))) {
                ZipEntry entry = zis.getNextEntry();
                if (entry != null) {
                    try (BufferedReader reader = new BufferedReader(new InputStreamReader(zis))) {
                        String line;
                        Map<String, Double> tempMap = new HashMap<>();
                        while ((line = reader.readLine()) != null) {
                            parseLine(line, tempMap);
                        }
                        synchronized (WEIGHTS) {
                            WEIGHTS.clear();
                            WEIGHTS.putAll(tempMap);
                        }
                    }
                }
                initialized = true;
                loading = false;
                latch.countDown();
                Log.d(TAG, "Successfully loaded id_words.zip from assets (Total words: " + WEIGHTS.size() + ")");
            } catch (IOException e) {
                Log.e(TAG, "Failed to load id_words.zip from assets", e);
                loading = false;
                latch.countDown(); // Still countdown to unblock
            }
        });
    }

    public static boolean waitReady(long timeoutMs) {
        try {
            return latch.await(timeoutMs, TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            return false;
        }
    }

    private static void parseLine(String line, Map<String, Double> target) {
        if (line == null || line.trim().isEmpty() || line.trim().startsWith("#")) return;

        String[] parts = line.split(",", 2);
        String word = parts[0].trim().toUpperCase();
        double weight = 1.0;

        if (parts.length == 2) {
            try {
                weight = Double.parseDouble(parts[1].trim());
            } catch (NumberFormatException e) {
                weight = 1.0;
            }
        }
        target.put(word, weight);
    }

    public static boolean isInitialized() {
        return initialized;
    }

    public static Map<String, Double> getWeights() {
        synchronized (WEIGHTS) {
            return Collections.unmodifiableMap(new HashMap<>(WEIGHTS));
        }
    }

    public static double getWeight(String word) {
        synchronized (WEIGHTS) {
            return WEIGHTS.getOrDefault(word.toUpperCase(), 0.0);
        }
    }

    public static boolean contains(String word) {
        synchronized (WEIGHTS) {
            return WEIGHTS.containsKey(word.toUpperCase());
        }
    }

    public static int size() {
        synchronized (WEIGHTS) {
            return WEIGHTS.size();
        }
    }

    private IndonesianWordsVerbate() {
    }
}
