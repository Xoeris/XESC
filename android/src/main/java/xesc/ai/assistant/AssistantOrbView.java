package xesc.ai.assistant;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.view.View;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Assistant's Canvas renderer with dotted glowing particles. */
public final class AssistantOrbView extends View {
    public static final int BREATHING = 0, LISTENING = 1, WORKING = 2, SPEAKING = 3, REFUSED = 4;
    private static final double GOLDEN = Math.PI * (3 - Math.sqrt(5));
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int mode = BREATHING;
    private String mood = "neutral";
    private float level;
    private long started = System.nanoTime();

    public AssistantOrbView(Context context) {
        super(context);
        setLayerType(View.LAYER_TYPE_SOFTWARE, null);
    }

    public void setMode(int mode) {
        this.mode = mode;
        postInvalidateOnAnimation();
    }

    public void setMood(String mood) {
        this.mood = mood != null ? mood : "neutral";
        postInvalidateOnAnimation();
    }

    public void setLevel(float level) {
        this.level = Math.max(0f, Math.min(1f, level));
        postInvalidateOnAnimation();
    }

    private static final class Dot {
        float x, y, z, r, a;
        Dot(float x, float y, float z, float r, float a) {
            this.x = x; this.y = y; this.z = z; this.r = r; this.a = a;
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        float cx = w / 2f, cy = h / 2f;
        float baseR = Math.min(w, h) * 0.42f;
        double t = (System.nanoTime() - started) * 1e-9;

        // Base glow color: warm emerald / cyan / gold depending on mode
        int glowColor = (mode == REFUSED) ? Color.argb(160, 255, 59, 48)
                      : (mode == WORKING) ? Color.argb(160, 52, 199, 89)
                      : (mode == SPEAKING) ? Color.argb(180, 255, 214, 0)
                      : Color.argb(140, 10, 132, 255);

        glowPaint.setShader(new RadialGradient(cx, cy, baseR * 1.25f, glowColor, Color.TRANSPARENT, Shader.TileMode.CLAMP));
        canvas.drawCircle(cx, cy, baseR * 1.25f, glowPaint);

        // Render particles
        int count = 90;
        List<Dot> dots = new ArrayList<>(count);
        double rotY = t * 0.6;
        double rotX = Math.sin(t * 0.3) * 0.25;

        for (int i = 0; i < count; i++) {
            double phi = Math.acos(1 - 2.0 * (i + 0.5) / count);
            double theta = i * GOLDEN;
            double x = Math.sin(phi) * Math.cos(theta);
            double y = Math.cos(phi);
            double z = Math.sin(phi) * Math.sin(theta);

            // Rotate
            double x1 = x * Math.cos(rotY) + z * Math.sin(rotY);
            double z1 = -x * Math.sin(rotY) + z * Math.cos(rotY);
            double y1 = y * Math.cos(rotX) - z1 * Math.sin(rotX);
            double z2 = y * Math.sin(rotX) + z1 * Math.cos(rotX);

            float scale = (float) (1.0 + 0.28 * z2);
            float px = cx + (float) (x1 * baseR * scale);
            float py = cy + (float) (y1 * baseR * scale);
            float dotR = (float) (2.4 * scale);
            float alpha = (float) Math.max(0.2, Math.min(1.0, 0.6 + 0.4 * z2));

            dots.add(new Dot(px, py, (float) z2, dotR, alpha));
        }

        dots.sort(Comparator.comparingDouble(d -> d.z));

        for (Dot d : dots) {
            dotPaint.setColor(Color.argb((int) (d.a * 255), 255, 255, 255));
            canvas.drawCircle(d.x, d.y, d.r, dotPaint);
        }

        postInvalidateOnAnimation();
    }
}
