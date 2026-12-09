package xesc.ai.assistant;

import android.content.Context;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/** Local cache of Assistant's speech line recordings on Android. */
public final class AssistantLineLibrary {
    private final Context context;

    public AssistantLineLibrary(Context context) {
        this.context = context.getApplicationContext();
    }

    public static String hash(String text, String mood) {
        try {
            byte[] sum = MessageDigest.getInstance("SHA-1").digest((mood + "\n" + text.trim()).getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : sum) hex.append(String.format("%02x", b));
            return hex.toString();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private File folder() {
        File dir = new File(context.getCacheDir(), "assistant_lines");
        if (!dir.exists()) dir.mkdirs();
        return dir;
    }

    public File cacheFile(String hash) {
        return new File(folder(), hash + ".mp3");
    }

    public int size() {
        String[] names = folder().list();
        return names == null ? 0 : names.length;
    }
}
