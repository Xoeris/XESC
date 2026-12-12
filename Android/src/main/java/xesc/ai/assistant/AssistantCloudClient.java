package xesc.ai.assistant;

import android.content.Context;
import android.util.Log;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * Android client communicating with the account backend/api/assistant/*.
 * Supports chat, speak, command, and downloading rendered MP3 lines.
 */
public final class AssistantCloudClient {
    private static final String TAG = "AssistantCloudClient";
    private final Context context;

    public interface PartListener {
        void onPart(String text, String mood, String audioUrl) throws Exception;
    }

    public AssistantCloudClient(Context context) {
        this.context = context.getApplicationContext();
    }

    public void chat(String message, PartListener listener) throws Exception {
        JSONObject res = post("/api/assistant/chat", new JSONObject().put("message", message));
        follow(res.getString("id"), listener);
    }

    public void command(String text, PartListener listener) throws Exception {
        JSONObject res = post("/api/assistant/command", new JSONObject().put("text", text));
        follow(res.getString("id"), listener);
    }

    public String speak(String text, String mood) throws Exception {
        JSONObject res = post("/api/assistant/speak", new JSONObject().put("text", text).put("mood", mood));
        if ("done".equals(res.optString("status"))) {
            return res.getString("audioUrl");
        }
        String id = res.getString("id");
        long deadline = System.currentTimeMillis() + 60_000;
        while (System.currentTimeMillis() < deadline) {
            JSONObject job = get("/api/assistant/job/" + id);
            if ("done".equals(job.optString("status"))) {
                return job.getString("audioUrl");
            }
            if ("error".equals(job.optString("status"))) {
                throw new Exception(job.optString("message", "Rendering failed"));
            }
            Thread.sleep(300);
        }
        throw new Exception("Timeout waiting for audio line");
    }

    private void follow(String id, PartListener listener) throws Exception {
        long deadline = System.currentTimeMillis() + 180_000;
        int seen = 0;
        while (System.currentTimeMillis() < deadline) {
            JSONObject job = get("/api/assistant/job/" + id);
            JSONArray parts = job.optJSONArray("parts");
            if (parts != null) {
                for (; seen < parts.length(); seen++) {
                    JSONObject p = parts.getJSONObject(seen);
                    listener.onPart(p.getString("text"), p.optString("mood", "neutral"), p.getString("audioUrl"));
                }
            }
            String status = job.optString("status");
            if ("done".equals(status)) {
                JSONObject reply = job.optJSONObject("reply");
                if (seen == 0 && reply != null && !job.isNull("audioUrl")) {
                    listener.onPart(reply.optString("text"), reply.optString("mood", "neutral"), job.getString("audioUrl"));
                }
                return;
            }
            if ("error".equals(status)) {
                throw new Exception(job.optString("message", "Operation failed on laptop"));
            }
            Thread.sleep(350);
        }
        throw new Exception("Laptop did not answer in time");
    }

    public void download(String audioUrl, File destination) throws Exception {
        String fullUrl = audioUrl.startsWith("http") ? audioUrl : AssistantConfig.SERVER + audioUrl;
        HttpURLConnection conn = (HttpURLConnection) new URL(fullUrl).openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(15000);
        conn.setReadTimeout(30000);
        conn.setRequestProperty("Authorization", "Bearer " + AssistantConfig.getKey(context));
        int code = conn.getResponseCode();
        if (code < 200 || code >= 300) {
            throw new Exception("HTTP " + code + " downloading " + audioUrl);
        }
        File temp = new File(destination.getPath() + ".tmp");
        try (InputStream in = conn.getInputStream(); OutputStream out = new FileOutputStream(temp)) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) != -1) {
                out.write(buf, 0, n);
            }
        }
        if (!temp.renameTo(destination)) {
            temp.delete();
        }
    }

    private JSONObject post(String endpoint, JSONObject payload) throws Exception {
        byte[] bytes = payload.toString().getBytes(StandardCharsets.UTF_8);
        HttpURLConnection conn = (HttpURLConnection) new URL(AssistantConfig.SERVER + endpoint).openConnection();
        conn.setRequestMethod("POST");
        conn.setDoOutput(true);
        conn.setConnectTimeout(15000);
        conn.setReadTimeout(30000);
        conn.setRequestProperty("Content-Type", "application/json");
        conn.setRequestProperty("Authorization", "Bearer " + AssistantConfig.getKey(context));
        try (OutputStream out = conn.getOutputStream()) {
            out.write(bytes);
        }
        int code = conn.getResponseCode();
        InputStream stream = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
        String resp = readString(stream);
        if (code < 200 || code >= 300) {
            throw new Exception("HTTP " + code + ": " + resp);
        }
        return new JSONObject(resp);
    }

    private JSONObject get(String endpoint) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(AssistantConfig.SERVER + endpoint).openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(15000);
        conn.setReadTimeout(30000);
        conn.setRequestProperty("Authorization", "Bearer " + AssistantConfig.getKey(context));
        int code = conn.getResponseCode();
        InputStream stream = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
        String resp = readString(stream);
        if (code < 200 || code >= 300) {
            throw new Exception("HTTP " + code + ": " + resp);
        }
        return new JSONObject(resp);
    }

    private static String readString(InputStream stream) throws Exception {
        if (stream == null) return "{}";
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int n;
        while ((n = stream.read(buf)) != -1) {
            baos.write(buf, 0, n);
        }
        return baos.toString(StandardCharsets.UTF_8.name());
    }
}
