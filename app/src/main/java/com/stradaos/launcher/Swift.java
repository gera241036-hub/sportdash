package com.stradaos.launcher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.view.View;

import java.io.InputStream;

/**
 * Tema «Swift Sport» (fork personal): negro carbón con acentos rojo sport. Reutiliza el mapa, el reproductor, el clima,
 * los mantenimientos y la barra de apps de Faro; la columna del velocímetro es una escena con el coche en marcha.
 * Todo está dibujado con Canvas (ilustración propia, sin logos ni fotos de la marca).
 */
final class Swift {
    private Swift() { }

    static final String ID = "swift";
    static final int RED = 0xFFE10F1B, RED_HOT = 0xFFFF3B30, RED_DEEP = 0xFF7A0710;

    // ── colores de las piezas compartidas con Faro (oscuro / claro) ──
    static int base(boolean l) { return l ? 0xFFEDEDEF : 0xFF0A0A0C; }
    static int glass(boolean l) { return l ? 0xD9FFFFFF : 0xD6141316; }
    static int glassEdge(boolean l) { return l ? 0x40E10F1B : 0x66E10F1B; }
    static int pill(boolean l) { return l ? 0xE6FFFFFF : 0xEE111013; }
    static int pillEdge(boolean l) { return l ? 0x55E10F1B : 0x80E10F1B; }
    static int pillIcon(boolean l) { return l ? 0xFF1B1B1F : 0xFFF4F4F5; }
    static int soft(boolean l) { return l ? 0x14E10F1B : 0x22E10F1B; }
    static int tile(boolean l) { return l ? 0xFFFFFFFF : 0xFF1D1B1F; }
    static int track(boolean l) { return l ? 0xFFD9D9DD : 0xFF2C2A2F; }

    /** Fondo: carbón (o gris perla) con trama de fibra de carbono y un resplandor rojo desde abajo. */
    static void paint(Canvas c, float w, float h, boolean light) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
        p.setShader(new LinearGradient(0, 0, 0, h,
            light ? new int[]{0xFFF5F5F6, 0xFFE4E4E8} : new int[]{0xFF101013, 0xFF060607}, null, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, p);
        p.setShader(null);
        // trama de carbono: cuadritos alternos muy tenues
        float cell = Math.max(3f, w / 170f);
        p.setColor(light ? 0x0A000000 : 0x0CFFFFFF);
        int row = 0;
        for (float y = 0; y < h; y += cell, row++)
            for (float x = (row % 2) * cell; x < w; x += cell * 2) c.drawRect(x, y, x + cell, y + cell * 0.55f, p);
        p.setShader(new RadialGradient(w * 0.24f, h * 1.05f, w * 0.62f,
            new int[]{Aurora.a(RED, light ? 0.20f : 0.34f), Aurora.a(RED, 0.08f), 0}, new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, p);
        // franja deportiva diagonal
        p.setShader(null);
        Path s = new Path();
        for (int i = 0; i < 3; i++) {
            float x = w * (0.80f + i * 0.035f), t = w * (0.020f - i * 0.005f);
            s.reset();
            s.moveTo(x, 0);
            s.lineTo(x + t, 0);
            s.lineTo(x + t - h * 0.45f, h);
            s.lineTo(x - h * 0.45f, h);
            s.close();
            p.setColor(Aurora.a(RED, 0.10f - i * 0.025f));
            c.drawPath(s, p);
        }
    }

    // ── imagen del coche (assets/swift/car.png, render propio sin logos) y sus dos rines ──

    private static final float CAR_W = 900f, CAR_H = 344f, WHEEL_Y = 277f, REAR_X = 136.5f, FRONT_X = 718f, RIM_R = 59f;
    private static Bitmap car, rimRear, rimFront;

    private static void loadCar(Context c) {
        if (car != null) return;
        try {
            InputStream in = c.getAssets().open("swift/car.png");
            Bitmap b = BitmapFactory.decodeStream(in);
            in.close();
            if (b == null) return;
            rimRear = rim(b, REAR_X);
            rimFront = rim(b, FRONT_X);
            car = b;
        } catch (Throwable ignored) { }
    }

    /** Recorte circular de un rin, para hacerlo girar sobre el coche. */
    private static Bitmap rim(Bitmap src, float cx) {
        float k = src.getWidth() / CAR_W;
        int r = Math.round(RIM_R * k);
        Bitmap out = Bitmap.createBitmap(r * 2, r * 2, Bitmap.Config.ARGB_8888);
        Paint q = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        BitmapShader sh = new BitmapShader(src, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
        android.graphics.Matrix m = new android.graphics.Matrix();
        m.setTranslate(r - cx * k, r - WHEEL_Y * k);
        sh.setLocalMatrix(m);
        q.setShader(sh);
        new Canvas(out).drawCircle(r, r, r, q);
        return out;
    }

    // ── escena ──

    /**
     * El coche de perfil sobre la carretera. Las ruedas, las líneas de la calzada y el paisaje avanzan según la velocidad
     * real; detenido no se mueve nada (ni se vuelve a dibujar). Arriba van la velocidad y el tacómetro.
     */
    static final class Scene extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final RectF r = new RectF();
        private final boolean day;
        private float kmh, shownKmh, rpm = Float.NaN;
        private boolean gpsOk, lights, mph;
        private float lampsNow;                    // 0 apagadas … 1 encendidas (transición suave)
        private float road, wheel;                 // avance acumulado (unidades de la escena) y giro (grados)
        private long last;
        private float boost = Float.NaN, coolant = Float.NaN, volt = Float.NaN, peak = Float.NaN;
        private long peakAt;

        Scene(Context c, boolean day, boolean lights, boolean mph) {
            super(c);
            this.day = day;
            this.lights = lights;
            this.mph = mph;
            lampsNow = lights ? 1f : 0f;
            loadCar(c);
            tp.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD_ITALIC));
        }

        /** Velocidad ya convertida a la unidad elegida. */
        void setSpeed(float v, boolean ok) {
            gpsOk = ok;
            kmh = ok ? Math.max(0, v) : 0;
            last = 0;
            invalidate();
        }

        /** Datos reales del OBD (NaN = sin dato): presión del turbo en bar (negativa = vacío), refrigerante en °C y batería en V. */
        void setObd(float boostBar, float coolantC, float volts) {
            boolean same = Float.floatToIntBits(boostBar) == Float.floatToIntBits(boost) && Float.floatToIntBits(coolantC) == Float.floatToIntBits(coolant)
                && Float.floatToIntBits(volts) == Float.floatToIntBits(volt);
            if (same) return;
            boost = boostBar; coolant = coolantC; volt = volts;
            if (!Float.isNaN(boost)) {
                long now = android.os.SystemClock.elapsedRealtime();
                if (Float.isNaN(peak) || boost >= peak || now - peakAt > 4000) { peak = boost; peakAt = now; }
            } else peak = Float.NaN;
            invalidate();
        }

        void setRpm(float v) {
            if (Float.isNaN(v) && Float.isNaN(rpm)) return;
            rpm = v;
            invalidate();
        }

        void setLights(boolean on) {
            if (on == lights) return;
            lights = on;
            last = 0;
            invalidate();
        }

        boolean lights() { return lights; }

        /** Tacómetro de adorno cuando no hay OBD: imita los cambios de una caja de 6. */
        private float fakeRpm(float v) {
            if (v < 1) return gpsOk ? 850 : 0;
            float[] top = {18, 35, 55, 78, 105, 200};
            float low = 0;
            for (int g = 0; g < top.length; g++) {
                if (v <= top[g] || g == top.length - 1) {
                    float f = Math.min(1f, (v - low) / (top[g] - low));
                    return (g == 0 ? 1100 : 2100) + f * (g == 0 ? 3400 : 2600);
                }
                low = top[g];
            }
            return 850;
        }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            long now = SystemClock.uptimeMillis();
            float dt = last == 0 ? 0.033f : Math.min(0.08f, (now - last) / 1000f);
            last = now;
            shownKmh += (kmh - shownKmh) * Math.min(1f, dt * 4f);
            if (Math.abs(kmh - shownKmh) < 0.3f) shownKmh = kmh;
            float target = lights ? 1f : 0f;
            lampsNow = target > lampsNow ? Math.min(target, lampsNow + dt * 2.5f) : Math.max(target, lampsNow - dt * 2.5f);

            float groundY = h * 0.86f;
            float cw = Math.min(w * 0.90f, h * 1.45f);     // largo del coche
            float u = cw / 400f;                            // el coche está dibujado en 400 × 150 unidades
            float wheelR = 32 * u;
            float adv = shownKmh * u * 7f * dt;             // avance visual, proporcional a la velocidad
            road = (road + adv) % 100000f;
            wheel = (wheel + (float) Math.toDegrees(adv / wheelR)) % 360f;

            drawScenery(c, w, h, groundY, u);
            float carX = w * 0.5f - cw / 2, carY = groundY - CAR_H * cw / CAR_W + 2 * u;
            // leve suspensión al rodar
            if (shownKmh > 1) carY += (float) Math.sin(road * 0.045f / Math.max(0.3f, u)) * 1.1f * u;
            drawBeams(c, carX, carY, u, w, groundY);
            drawShadow(c, carX, groundY, u);
            drawCar(c, carX, carY, cw);
            drawDash(c, w, h);

            boolean moving = shownKmh > 0.5f || kmh > 0.5f || lampsNow != target;
            // 30 fps y solo con esta ventana al frente: detrás de Android Auto o de otra app no gasta procesador
            if (moving && getWindowVisibility() == VISIBLE && isShown() && hasWindowFocus()) postInvalidateDelayed(33);
            else last = 0;
        }

        private Shader shGlow, shRoad, shRedLine;
        private float shKey;

        /** Los degradados del paisaje solo cambian con el tamaño o el día/noche: se arman una vez, no en cada cuadro. */
        private void buildScenerySh(float w, float h, float horizon, int glow) {
            int road1 = day ? 0xFF4A4C54 : 0xFF141317;
            shGlow = new RadialGradient(w / 2, horizon, w * 0.5f,
                new int[]{Aurora.a(glow, day ? 0.30f : 0.60f), Aurora.a(glow, 0.14f), 0}, new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP);
            shRoad = new LinearGradient(0, 0, w, 0,
                new int[]{road1 & 0x00FFFFFF, road1, road1, road1 & 0x00FFFFFF}, new float[]{0f, 0.14f, 0.86f, 1f}, Shader.TileMode.CLAMP);
            shRedLine = new LinearGradient(0, 0, w, 0,
                new int[]{RED & 0x00FFFFFF, RED, RED & 0x00FFFFFF}, null, Shader.TileMode.CLAMP);
            shKey = w + h * 7919f + (day ? 1 : 0);
        }

        /** Luces de ciudad lejanas, postes, carretera y líneas. */
        private void drawScenery(Canvas c, float w, float h, float groundY, float u) {
            p.setStyle(Paint.Style.FILL);
            float horizon = groundY - 62 * u;
            int glow = day ? 0xFFFF8A65 : RED_DEEP;
            p.setColor(0xFF000000);
            if (shGlow == null || shKey != w + h * 7919f + (day ? 1 : 0)) buildScenerySh(w, h, horizon, glow);
            p.setShader(shGlow);
            c.drawRect(0, 0, w, horizon, p);
            p.setShader(null);
            // siluetas de edificios (lentas)
            float bw = 46 * u;
            float off = (road * 0.12f) % bw;
            int first = (int) ((road * 0.12f) / bw);
            for (int i = -1; i < w / bw + 2; i++) {
                int k = first + i;
                float bh = (26 + Math.abs((k * 37) % 53)) * u, x = i * bw - off;
                float edge = Math.max(0, Math.min(1, Math.min(x + bw / 2, w - x - bw / 2) / (w * 0.22f)));
                p.setColor(Aurora.a(day ? 0xFF585A66 : 0xFF121115, (day ? 0.33f : 1f) * edge));
                c.drawRect(x, horizon - bh, x + bw * 0.86f, horizon, p);
                if (!day && edge > 0.5f) {
                    p.setColor(0x99FFC46B);
                    for (int j = 0; j < 3; j++)
                        if (((k * 7 + j * 3) & 3) == 0) c.drawRect(x + bw * (0.14f + j * 0.23f), horizon - bh * 0.62f, x + bw * (0.22f + j * 0.23f), horizon - bh * 0.50f, p);
                }
            }
            // asfalto
            int road1 = day ? 0xFF4A4C54 : 0xFF141317;
            p.setColor(0xFF000000);
            p.setShader(shRoad);
            c.drawRect(0, horizon, w, h, p);
            p.setShader(null);
            p.setColor(0xFF000000);
            p.setShader(shRedLine);
            c.drawRect(0, horizon, w, horizon + 2.2f * u, p);
            p.setShader(null);
            // postes de la orilla (media distancia)
            float gap = 120 * u, po = (road * 0.55f) % gap;
            p.setColor(day ? 0xFFBFC2CA : 0xFF3A3940);
            for (float x = -po; x < w + gap; x += gap) {
                c.drawRect(x, horizon - 20 * u, x + 3 * u, horizon + 8 * u, p);
                p.setColor(RED_HOT);
                c.drawRect(x - u, horizon - 20 * u, x + 4 * u, horizon - 15 * u, p);
                p.setColor(day ? 0xFFBFC2CA : 0xFF3A3940);
            }
            // líneas de la calzada (primer plano, a la velocidad de las ruedas)
            float dash = 70 * u, step = 130 * u, o = road % step, ly = groundY + 9 * u;
            p.setColor(day ? 0xE6F4F4F4 : 0x99F4F4F4);
            for (float x = -o; x < w + step; x += step) {
                path.reset();
                path.moveTo(x + 8 * u, ly);
                path.lineTo(x + 8 * u + dash, ly);
                path.lineTo(x + dash, ly + 5 * u);
                path.lineTo(x, ly + 5 * u);
                path.close();
                c.drawPath(path, p);
            }
            // estelas de velocidad
            if (shownKmh > 25) {
                p.setColor(Aurora.a(0xFFFFFFFF, Math.min(0.22f, (shownKmh - 25) / 400f)));
                for (int i = 0; i < 5; i++) {
                    float len = (40 + i * 18) * u * Math.min(2f, shownKmh / 60f);
                    float x = w - ((road * (1.3f + i * 0.17f) + i * 211 * u) % (w + len));
                    float y = groundY - (30 + i * 24) * u;
                    c.drawRect(x, y, x + len, y + 1.6f * u, p);
                }
            }
        }

        private void drawShadow(Canvas c, float x, float groundY, float u) {
            p.setColor(0xFF000000);
            p.setShader(new RadialGradient(x + 200 * u, groundY, 205 * u,
                new int[]{0xCC000000, 0x66000000, 0}, new float[]{0f, 0.65f, 1f}, Shader.TileMode.CLAMP));
            c.save();
            c.scale(1f, 0.10f, x + 200 * u, groundY);
            c.drawCircle(x + 200 * u, groundY, 205 * u, p);
            c.restore();
            p.setShader(null);
        }

        /** Haz de los faros hacia adelante (derecha) y resplandor rojo atrás. */
        private void drawBeams(Canvas c, float x, float y, float u, float w, float groundY) {
            if (lampsNow <= 0.01f) return;
            float hx = x + 372 * u, hy = y + 74 * u;
            float end = Math.max(hx + 120 * u, w);
            path.reset();
            path.moveTo(hx, hy - 5 * u);
            path.lineTo(end, hy - 34 * u);
            path.lineTo(end, groundY + 12 * u);
            path.lineTo(hx, hy + 8 * u);
            path.close();
            p.setColor(0xFF000000);
            p.setShader(new LinearGradient(hx, 0, end, 0,
                new int[]{Aurora.a(0xFFFFF2CC, 0.80f * lampsNow), Aurora.a(0xFFFFF2CC, 0.22f * lampsNow), 0},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
            c.drawPath(path, p);
            float tx = x + 16 * u, ty = y + 60 * u;
            p.setColor(0xFF000000);
            p.setShader(new RadialGradient(tx, ty, 70 * u,
                new int[]{Aurora.a(0xFFFF2020, 0.75f * lampsNow), Aurora.a(0xFFFF2020, 0.22f * lampsNow), 0},
                new float[]{0f, 0.4f, 1f}, Shader.TileMode.CLAMP));
            c.drawCircle(tx, ty, 70 * u, p);
            p.setShader(null);
        }

        /** El coche, los rines girando y, con las luces puestas, el brillo del faro y la calavera. */
        private void drawCar(Canvas c, float x, float y, float cw) {
            if (car == null) return;
            float k = cw / CAR_W;
            p.setColor(0xFF000000);
            p.setFilterBitmap(true);
            r.set(x, y, x + cw, y + CAR_H * k);
            c.drawBitmap(car, null, r, p);
            drawRim(c, rimRear, x + REAR_X * k, y + WHEEL_Y * k, RIM_R * k);
            drawRim(c, rimFront, x + FRONT_X * k, y + WHEEL_Y * k, RIM_R * k);
            if (lampsNow > 0.01f) {
                glow(c, x + 836 * k, y + 170 * k, 40 * k, 0xFFFFF6DA);
                glow(c, x + 46 * k, y + 135 * k, 46 * k, 0xFFFF2A2A);
            }
        }

        private void drawRim(Canvas c, Bitmap rim, float cx, float cy, float rr) {
            c.save();
            c.rotate(wheel, cx, cy);
            r.set(cx - rr, cy - rr, cx + rr, cy + rr);
            c.drawBitmap(rim, null, r, p);
            c.restore();
        }

        private void glow(Canvas c, float cx, float cy, float rr, int color) {
            p.setColor(0xFF000000);
            p.setShader(new RadialGradient(cx, cy, rr,
                new int[]{Aurora.a(color, 0.90f * lampsNow), Aurora.a(color, 0.30f * lampsNow), Aurora.a(color, 0)},
                new float[]{0f, 0.35f, 1f}, Shader.TileMode.CLAMP));
            c.drawCircle(cx, cy, rr, p);
            p.setShader(null);
        }

        /** Velocidad grande a la izquierda y tacómetro a la derecha. */
        private void drawDash(Canvas c, float w, float h) {
            float th = Math.min(h * 0.24f, w * 0.17f);
            int ink = day ? 0xFF17171B : 0xFFFFFFFF;
            tp.setTextAlign(Paint.Align.LEFT);
            tp.setColor(ink);
            tp.setTextSize(th);
            String v = gpsOk ? String.valueOf(Math.round(shownKmh < 2 ? 0 : shownKmh)) : "--";
            float x = w * 0.04f, y = th * 1.02f;
            c.drawText(v, x, y, tp);
            tp.setTextSize(th * 0.24f);
            tp.setColor(RED_HOT);
            c.drawText(mph ? "mph" : "km/h", x + th * 0.06f, y + th * 0.32f, tp);

            boolean real = !Float.isNaN(rpm);
            float val = real ? rpm : fakeRpm(mph ? shownKmh / 0.621371f : shownKmh);
            float rad = th * 0.82f, cx = w - rad - w * 0.04f, cy = rad + h * 0.02f;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.BUTT);
            p.setStrokeWidth(rad * 0.17f);
            r.set(cx - rad, cy - rad, cx + rad, cy + rad);
            float frac = Math.max(0, Math.min(1, val / 8000f));
            for (int i = 0; i < 32; i++) {
                float f = i / 32f;
                p.setColor(f < frac ? (f >= 0.8f ? RED_HOT : RED) : (f >= 0.8f ? 0x66E10F1B : day ? 0x33000000 : 0x2EFFFFFF));
                c.drawArc(r, 135 + f * 270, 270f / 32 - 2.2f, false, p);
            }
            double a = Math.toRadians(135 + frac * 270);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeWidth(rad * 0.075f);
            p.setColor(RED_HOT);
            c.drawLine(cx, cy, cx + (float) Math.cos(a) * rad * 0.78f, cy + (float) Math.sin(a) * rad * 0.78f, p);
            p.setStrokeCap(Paint.Cap.BUTT);
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFF2A2B30);
            c.drawCircle(cx, cy, rad * 0.11f, p);
            tp.setTextAlign(Paint.Align.CENTER);
            tp.setColor(ink);
            tp.setTextSize(rad * 0.24f);
            c.drawText(real ? String.valueOf(Math.round(val / 100f) * 100) : "RPM", cx, cy + rad * 0.58f, tp);
            drawBoost(c, cx - rad - w * 0.03f - rad * 0.62f, cy - rad * 0.10f, rad * 0.62f, ink);
            // temperatura del motor y batería, junto a la unidad de la velocidad
            if (!Float.isNaN(coolant) || !Float.isNaN(volt)) {
                tp.setTextAlign(Paint.Align.LEFT);
                tp.setTextSize(th * 0.2f);
                float tx = x + th * 1.02f, ty = y + th * 0.32f;
                if (!Float.isNaN(coolant)) {
                    tp.setColor(coolant >= 105 ? RED_HOT : ink);
                    String t = Math.round(coolant) + "°C";
                    c.drawText(t, tx, ty, tp);
                    tx += tp.measureText(t) + th * 0.25f;
                }
                if (!Float.isNaN(volt)) {
                    tp.setColor(volt < 12.0f ? RED_HOT : ink);
                    c.drawText(String.format(java.util.Locale.US, "%.1fV", volt), tx, ty, tp);
                }
            }
        }

        /** Manómetro del turbo: de -0.8 a 1.6 bar, con la marca del pico de los últimos segundos. */
        private void drawBoost(Canvas c, float cx, float cy, float rad, int ink) {
            final float lo = -0.8f, hi = 1.6f;
            boolean real = !Float.isNaN(boost);
            float frac = real ? Math.max(0, Math.min(1, (boost - lo) / (hi - lo))) : 0;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.BUTT);
            p.setStrokeWidth(rad * 0.17f);
            r.set(cx - rad, cy - rad, cx + rad, cy + rad);
            float zero = (0 - lo) / (hi - lo);
            for (int i = 0; i < 24; i++) {
                float f = i / 24f;
                boolean on = real && f < frac;
                int base = f < zero ? 0xFF4FA8FF : (f >= 0.8f ? RED_HOT : RED);
                p.setColor(on ? base : day ? 0x33000000 : 0x2EFFFFFF);
                c.drawArc(r, 135 + f * 270, 270f / 24 - 2.6f, false, p);
            }
            if (!Float.isNaN(peak)) {
                double pa = Math.toRadians(135 + Math.max(0, Math.min(1, (peak - lo) / (hi - lo))) * 270);
                p.setStrokeWidth(rad * 0.06f);
                p.setColor(0xFFFFFFFF);
                c.drawLine(cx + (float) Math.cos(pa) * rad * 0.62f, cy + (float) Math.sin(pa) * rad * 0.62f,
                    cx + (float) Math.cos(pa) * rad * 1.14f, cy + (float) Math.sin(pa) * rad * 1.14f, p);
            }
            double a = Math.toRadians(135 + frac * 270);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeWidth(rad * 0.075f);
            p.setColor(real ? RED_HOT : day ? 0x55000000 : 0x55FFFFFF);
            c.drawLine(cx, cy, cx + (float) Math.cos(a) * rad * 0.76f, cy + (float) Math.sin(a) * rad * 0.76f, p);
            p.setStrokeCap(Paint.Cap.BUTT);
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFF2A2B30);
            c.drawCircle(cx, cy, rad * 0.11f, p);
            tp.setTextAlign(Paint.Align.CENTER);
            tp.setColor(ink);
            tp.setTextSize(rad * 0.30f);
            c.drawText(real ? String.format(java.util.Locale.US, "%.1f", boost) : "--", cx, cy + rad * 0.50f, tp);
            tp.setColor(RED_HOT);
            tp.setTextSize(rad * 0.20f);
            c.drawText("BOOST bar", cx, cy + rad * 0.82f, tp);
        }

        private static int blend(int a, int b, float t) {
            int ar = (a >> 16) & 255, ag = (a >> 8) & 255, ab = a & 255;
            int br = (b >> 16) & 255, bg = (b >> 8) & 255, bb = b & 255;
            return 0xFF000000 | (int) (ar + (br - ar) * t) << 16 | (int) (ag + (bg - ag) * t) << 8 | (int) (ab + (bb - ab) * t);
        }

        @Override protected void onWindowVisibilityChanged(int visibility) {
            super.onWindowVisibilityChanged(visibility);
            if (visibility == VISIBLE) { last = 0; invalidate(); }
        }

        @Override public void onWindowFocusChanged(boolean hasFocus) {
            super.onWindowFocusChanged(hasFocus);
            if (hasFocus) { last = 0; invalidate(); }
        }
    }

    // ── miniatura para la galería ──

    static final class Thumb extends View {
        private final boolean portrait, light;
        boolean selected;
        private final float s;
        private final Scene scene;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        Thumb(Context c, float s, boolean portrait, boolean light) {
            super(c);
            this.s = s;
            this.portrait = portrait;
            this.light = light;
            scene = new Scene(c, light, !light, false);
        }

        @Override protected void onMeasure(int wSpec, int hSpec) {
            int w = MeasureSpec.getSize(wSpec);
            setMeasuredDimension(w, (int) (w * (portrait ? 1.42f : 0.586f)));
        }

        @Override protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            paint(c, w, h, light);
            int sw = portrait ? w : (int) (w * 0.56f), sh = portrait ? (int) (h * 0.5f) : (int) (h * 0.66f);
            scene.layout(0, 0, sw, sh);
            scene.draw(c);
            p.setStyle(Paint.Style.FILL);
            p.setColor(glass(light));
            RectF b = portrait ? new RectF(w * 0.05f, h * 0.54f, w * 0.95f, h * 0.94f) : new RectF(w * 0.59f, h * 0.10f, w * 0.97f, h * 0.90f);
            c.drawRoundRect(b, 8 * s, 8 * s, p);
            if (selected) {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(2.5f * s);
                p.setColor(RED);
                c.drawRoundRect(new RectF(1.25f * s, 1.25f * s, w - 1.25f * s, h - 1.25f * s), 10 * s, 10 * s, p);
            }
        }
    }
}
