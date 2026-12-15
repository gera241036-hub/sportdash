package com.stradaos.launcher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;

import java.io.InputStream;

/**
 * Animación de arranque del tema Swift Sport: logo, barrido del tacómetro y sonido de motor sintetizado. El logo se toma
 * de assets/swift/logo.png (si no está, se escribe «SPORT DASH»). Un toque la salta.
 */
final class SwiftBoot extends View {
    private static final int TOTAL = 3200;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF r = new RectF();
    private final Bitmap logo;
    private long start;

    private SwiftBoot(Context c) {
        super(c);
        Bitmap b = null;
        try {
            InputStream in = c.getAssets().open("swift/logo.png");
            b = BitmapFactory.decodeStream(in);
            in.close();
        } catch (Throwable ignored) { }
        logo = b;
    }

    static void play(ViewGroup root, boolean sound) {
        for (int i = 0; i < root.getChildCount(); i++) if (root.getChildAt(i) instanceof SwiftBoot) return;
        root.addView(new SwiftBoot(root.getContext()), new ViewGroup.LayoutParams(-1, -1));
        if (sound) engine();
    }

    private void done() {
        if (getParent() instanceof ViewGroup) ((ViewGroup) getParent()).removeView(this);
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (e.getAction() == MotionEvent.ACTION_UP) post(new Runnable() { public void run() { done(); } });
        return true;
    }

    /** Régimen (0…1 del arco): arranque, acelerón, caída a ralentí. */
    private static float rev(float t) {
        if (t < 0.55f) return 0.04f * (t / 0.55f);
        if (t < 1.35f) { float f = (t - 0.55f) / 0.8f; return 0.04f + 0.84f * (1 - (1 - f) * (1 - f)); }
        if (t < 2.3f) { float f = (t - 1.35f) / 0.95f; return 0.88f - 0.76f * f * (2 - f); }
        return 0.12f;
    }

    @Override protected void onDraw(Canvas c) {
        long now = SystemClock.uptimeMillis();
        if (start == 0) start = now;
        int el = (int) (now - start);
        if (el >= TOTAL) { post(new Runnable() { public void run() { done(); } }); return; }
        float w = getWidth(), h = getHeight(), t = el / 1000f;
        float fade = el > TOTAL - 450 ? (TOTAL - el) / 450f : 1f;
        p.setStyle(Paint.Style.FILL);
        p.setColor(Aurora.a(0xFF050506, fade));
        c.drawRect(0, 0, w, h, p);

        float rad = Math.min(w, h) * 0.40f, cx = w / 2, cy = h * 0.54f, v = rev(t);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(rad * 0.09f);
        r.set(cx - rad, cy - rad, cx + rad, cy + rad);
        for (int i = 0; i < 48; i++) {
            float f = i / 48f;
            p.setColor(Aurora.a(f < v ? Swift.RED_HOT : 0xFFFFFFFF, (f < v ? 1f : f >= 0.8f ? 0.28f : 0.12f) * fade));
            c.drawArc(r, 135 + f * 270, 270f / 48 - 1.6f, false, p);
        }
        double a = Math.toRadians(135 + v * 270);
        p.setStrokeWidth(rad * 0.028f);
        p.setColor(Aurora.a(Swift.RED_HOT, fade));
        c.drawLine(cx + (float) Math.cos(a) * rad * 0.66f, cy + (float) Math.sin(a) * rad * 0.66f,
            cx + (float) Math.cos(a) * rad * 0.93f, cy + (float) Math.sin(a) * rad * 0.93f, p);

        float in = Math.max(0, Math.min(1, (t - 0.25f) / 0.7f)) * fade;
        p.setStyle(Paint.Style.FILL);
        if (logo != null) {
            float k = Math.min(rad * 1.15f / logo.getWidth(), rad * 0.75f / logo.getHeight()) * (0.92f + 0.08f * in);
            float lw = logo.getWidth() * k, lh = logo.getHeight() * k;
            r.set(cx - lw / 2, cy - lh / 2, cx + lw / 2, cy + lh / 2);
            p.setAlpha((int) (255 * in));
            c.drawBitmap(logo, null, r, p);
            p.setAlpha(255);
        } else {
            p.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD_ITALIC));
            p.setTextAlign(Paint.Align.CENTER);
            p.setTextSize(rad * 0.30f);
            p.setColor(Aurora.a(0xFFFFFFFF, in));
            c.drawText("SPORT", cx, cy - rad * 0.02f, p);
            p.setColor(Aurora.a(Swift.RED_HOT, in));
            c.drawText("DASH", cx, cy + rad * 0.30f, p);
        }
        postInvalidateDelayed(16);
    }

    /** Motor de 4 cilindros sintetizado (marcha, encendido, acelerón y ralentí), 2,6 s. */
    private static void engine() {
        new Thread(new Runnable() { public void run() {
            AudioTrack tr = null;
            try {
                int rate = 22050, n = (int) (rate * 2.6f);
                short[] pcm = new short[n];
                double phase = 0;
                java.util.Random rnd = new java.util.Random(7);
                double noise = 0;
                for (int i = 0; i < n; i++) {
                    float t = i / (float) rate;
                    // rpm → frecuencia de encendido (4 cilindros: 2 explosiones por vuelta)
                    float rpm = t < 0.55f ? 260 : 800 + Math.max(0, rev(t) - 0.04f) * 6400;
                    phase += rpm / 60.0 * 2 / rate;
                    double x = phase * 2 * Math.PI;
                    double tone = Math.sin(x) * 0.55 + Math.sin(2 * x + 0.6) * 0.28 + Math.sin(0.5 * x) * 0.32 + Math.sin(3 * x) * 0.12;
                    noise += (rnd.nextDouble() * 2 - 1 - noise) * 0.25;
                    double amp = t < 0.55f ? 0.35 * (0.55 + 0.45 * Math.sin(t * 2 * Math.PI * 9)) : 0.55 + 0.35 * rev(t);
                    if (t > 2.1f) amp *= Math.max(0, (2.6f - t) / 0.5f);
                    if (t < 0.03f) amp *= t / 0.03f;
                    double y = Math.tanh((tone + noise * 0.35) * 1.6) * amp * 0.62;
                    pcm[i] = (short) (y * 32767);
                }
                tr = new AudioTrack(AudioManager.STREAM_MUSIC, rate, AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT, n * 2, AudioTrack.MODE_STATIC);
                tr.write(pcm, 0, n);
                tr.play();
                Thread.sleep(2800);
            } catch (Throwable ignored) {
            } finally {
                if (tr != null) try { tr.release(); } catch (Throwable ignored) { }
            }
        }}).start();
    }
}
