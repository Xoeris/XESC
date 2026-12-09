package xesc.ai.assistant;

import android.content.Context;
import android.content.SharedPreferences;

/** Configuration for Assistant cloud communication via the account backend. */
public final class AssistantConfig {
    public static final String SERVER = "";
    private static final String PREF_NAME = "assistant";
    private static final String KEY_DEVICE_KEY = "deviceKey";

    private AssistantConfig() {}

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public static String getKey(Context c) {
        String saved = prefs(c).getString(KEY_DEVICE_KEY, null);
        if (saved != null && !saved.isEmpty()) return saved;
        String dev = (android.os.Build.DEVICE + " " + android.os.Build.MODEL + " " + android.os.Build.PRODUCT).toLowerCase(java.util.Locale.US);
        if (dev.contains("miro") || dev.contains("poco") || dev.contains("24122rkc7g")) {
            return "POCOF7Ultra";
        }
        return "LenovoIdeaTabProGen2";
    }

    public static void setKey(Context c, String key) {
        prefs(c).edit().putString(KEY_DEVICE_KEY, key != null ? key.trim() : "").apply();
    }

    public static boolean isLinked(Context c) {
        String k = getKey(c);
        return k != null && !k.isEmpty();
    }
}
