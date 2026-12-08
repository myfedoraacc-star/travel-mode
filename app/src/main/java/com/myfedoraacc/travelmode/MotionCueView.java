package com.myfedoraacc.travelmode;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.view.View;

/**
 * Motion cues against car sickness.
 *
 * Two columns of dots run down each edge of the screen. When the vehicle speeds up,
 * brakes or turns, the dots slide the way loose objects would (opposite to the
 * acceleration), so what your eyes see matches what your inner ear feels.
 *
 * Works on phones with only an accelerometer (gravity is estimated with a low-pass
 * filter) and uses the fused gravity / linear-acceleration sensors when present.
 * The view never takes touches, so everything underneath stays usable.
 */
public class MotionCueView extends View implements SensorEventListener {

    private final SensorManager sensors;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private boolean running;
    private boolean fused;

    private final float[] gravity = new float[3];
    private boolean haveGravity;
    private final float[] linear = new float[3];
    private long lastAccelTs;

    // Vehicle acceleration in m/s^2: forward (+ = speeding up) and lateral (+ = to the right).
    private volatile float forward;
    private volatile float lateral;

    private float offX, offY, shownMag;
    private float sensitivity = 1f;

    public MotionCueView(Context c) {
        super(c);
        sensors = (SensorManager) c.getSystemService(Context.SENSOR_SERVICE);
        paint.setColor(0xFFFFFFFF);
        setClickable(false);
        setFocusable(false);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        setWillNotDraw(false);
    }

    public void setSensitivity(float s) {
        sensitivity = s;
    }

    public boolean isRunning() {
        return running;
    }

    public void start() {
        if (running || sensors == null) return;
        Sensor lin = sensors.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION);
        Sensor grav = sensors.getDefaultSensor(Sensor.TYPE_GRAVITY);
        Sensor acc = sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        haveGravity = false;
        lastAccelTs = 0;
        forward = lateral = 0;
        for (int i = 0; i < 3; i++) linear[i] = 0;
        if (lin != null && grav != null) {
            fused = true;
            sensors.registerListener(this, grav, SensorManager.SENSOR_DELAY_GAME);
            sensors.registerListener(this, lin, SensorManager.SENSOR_DELAY_GAME);
        } else if (acc != null) {
            fused = false;
            sensors.registerListener(this, acc, SensorManager.SENSOR_DELAY_GAME);
        } else {
            return; // no motion sensor at all
        }
        running = true;
        setVisibility(VISIBLE);
        postInvalidateOnAnimation();
    }

    public void stop() {
        if (sensors != null) sensors.unregisterListener(this);
        running = false;
        setVisibility(GONE);
    }

    @Override
    public void onSensorChanged(SensorEvent e) {
        float[] v = e.values;
        switch (e.sensor.getType()) {
            case Sensor.TYPE_GRAVITY:
                System.arraycopy(v, 0, gravity, 0, 3);
                haveGravity = true;
                break;
            case Sensor.TYPE_LINEAR_ACCELERATION:
                smoothLinear(v[0], v[1], v[2]);
                project();
                break;
            case Sensor.TYPE_ACCELEROMETER: {
                // Estimate gravity with a ~1 s low-pass filter; the rest is vehicle motion.
                float dt = lastAccelTs == 0 ? 0f : (e.timestamp - lastAccelTs) / 1e9f;
                lastAccelTs = e.timestamp;
                if (!haveGravity) {
                    System.arraycopy(v, 0, gravity, 0, 3);
                    haveGravity = true;
                }
                float a = dt / (1.0f + dt);
                for (int i = 0; i < 3; i++) gravity[i] += a * (v[i] - gravity[i]);
                smoothLinear(v[0] - gravity[0], v[1] - gravity[1], v[2] - gravity[2]);
                project();
                break;
            }
            default:
                break;
        }
    }

    private void smoothLinear(float x, float y, float z) {
        final float k = 0.3f;
        linear[0] += k * (x - linear[0]);
        linear[1] += k * (y - linear[1]);
        linear[2] += k * (z - linear[2]);
    }

    /**
     * Turn device-frame acceleration into vehicle-frame forward / lateral components.
     * "Forward" is the horizontal direction the user faces: the back of the phone when it
     * is held upright, or the top of the phone when it lies flat. Both are covered by
     * projecting (0, 1, -1) onto the horizontal plane.
     */
    private void project() {
        if (!haveGravity) return;
        float gn = norm(gravity);
        if (gn < 1e-3f) return;
        float gx = gravity[0] / gn, gy = gravity[1] / gn, gz = gravity[2] / gn;

        // forward = horizontal part of (0, 1, -1)
        float d = gy - gz;
        float fx = -d * gx, fy = 1f - d * gy, fz = -1f - d * gz;
        float fn = (float) Math.sqrt(fx * fx + fy * fy + fz * fz);
        // right = horizontal part of (1, 0, 0)
        float rx = 1f - gx * gx, ry = -gx * gy, rz = -gx * gz;
        float rn = (float) Math.sqrt(rx * rx + ry * ry + rz * rz);
        if (fn < 1e-3f || rn < 1e-3f) return;

        forward = (linear[0] * fx + linear[1] * fy + linear[2] * fz) / fn;
        lateral = (linear[0] * rx + linear[1] * ry + linear[2] * rz) / rn;
    }

    private static float norm(float[] v) {
        return (float) Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
    }

    private static float deadZone(float v, float dz) {
        if (Math.abs(v) < dz) return 0f;
        return v > 0 ? v - dz : v + dz;
    }

    private static float clamp(float v, float max) {
        return Math.max(-max, Math.min(max, v));
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (!running) return;

        float density = getResources().getDisplayMetrics().density;
        float f = deadZone(forward, 0.12f);
        float l = deadZone(lateral, 0.12f);

        // Dots move opposite to the acceleration: speeding up -> dots slide down,
        // turning left (acceleration to the left) -> dots slide right.
        float targetX = clamp(-l * 6f * density * sensitivity, 12f * density);
        float targetY = clamp(f * 14f * density * sensitivity, 40f * density);
        offX += (targetX - offX) * 0.12f;
        offY += (targetY - offY) * 0.12f;

        float mag = (float) Math.hypot(f, l);
        shownMag += (mag - shownMag) * 0.05f;
        int alpha = (int) (55 + Math.min(150f, shownMag * 90f * sensitivity));
        paint.setAlpha(alpha);

        float w = getWidth();
        float h = getHeight();
        float r = 4.5f * density;
        float spacing = 64f * density;
        float outer = 12f * density;
        float inner = 28f * density;

        for (int col = 0; col < 2; col++) {
            float inset = col == 0 ? outer : inner;
            float stagger = col == 0 ? 0f : spacing / 2f;
            for (float y = -spacing + stagger; y < h + spacing; y += spacing) {
                float yy = y + offY;
                canvas.drawCircle(inset + offX, yy, r, paint);
                canvas.drawCircle(w - inset + offX, yy, r, paint);
            }
        }
        postInvalidateOnAnimation();
    }

    @Override
    protected void onDetachedFromWindow() {
        stop();
        super.onDetachedFromWindow();
    }
}
