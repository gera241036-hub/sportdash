package com.stradaos.launcher;

import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.provider.Settings;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Detector de las luces del carro para pantallas que no son FYT. Muchas pantallas chinas avisan que se encendieron las luces
 * (cable ILL) cambiando algún ajuste del sistema (Settings.System / Global / Secure). Aquí se toma una foto de todos los
 * ajustes con las luces apagadas y otra con las luces encendidas; los que cambiaron son los candidatos. El usuario elige
 * uno y la app lo sigue desde entonces (prefs lights_ns, lights_key, lights_on). Se lee sin permisos.
 */
final class LightProbe {
    private LightProbe() { }

    static final String NS_SYSTEM = "system", NS_GLOBAL = "global", NS_SECURE = "secure";

    /** Un ajuste que cambió: de dónde, cómo se llama y su valor antes y después. */
    static final class Diff {
        String ns, key, before, after;
        String label() { return ns + ": " + key + "  " + cut(before) + " → " + cut(after); }
    }

    private static Uri uri(String ns) {
        if (NS_GLOBAL.equals(ns)) return Settings.Global.CONTENT_URI;
        if (NS_SECURE.equals(ns)) return Settings.Secure.CONTENT_URI;
        return Settings.System.CONTENT_URI;
    }

    /** Todos los ajustes legibles de un espacio: nombre → valor. */
    private static void readAll(Context c, String ns, Map<String, String> out) {
        Cursor cur = null;
        try {
            cur = c.getContentResolver().query(uri(ns), new String[]{"name", "value"}, null, null, null);
            if (cur == null) return;
            while (cur.moveToNext()) {
                String k = cur.getString(0), v = cur.getString(1);
                if (k != null) out.put(ns + "\u0001" + k, v == null ? "" : v);
            }
        } catch (Throwable ignored) {
        } finally {
            if (cur != null) try { cur.close(); } catch (Throwable ignored) { }
        }
    }

    /** Foto de todos los ajustes (System, Global y Secure). */
    static Map<String, String> snapshot(Context c) {
        Map<String, String> m = new HashMap<String, String>();
        readAll(c, NS_SYSTEM, m);
        readAll(c, NS_GLOBAL, m);
        readAll(c, NS_SECURE, m);
        return m;
    }

    /** Ajustes que cambiaron entre las dos fotos, sin los que cambian solos todo el tiempo (reloj, red, etc.). */
    static List<Diff> compare(Map<String, String> a, Map<String, String> b) {
        TreeMap<String, Diff> out = new TreeMap<String, Diff>();
        for (Map.Entry<String, String> e : b.entrySet()) {
            String before = a.get(e.getKey());
            if (before == null) before = "(no existía)";
            if (before.equals(e.getValue())) continue;
            String[] p = e.getKey().split("\u0001", 2);
            if (p.length < 2 || noisy(p[1])) continue;
            Diff d = new Diff();
            d.ns = p[0]; d.key = p[1]; d.before = before; d.after = e.getValue();
            // lo que suena a luces va primero
            out.put((likely(p[1]) ? "0" : "1") + p[0] + p[1], d);
        }
        return new ArrayList<Diff>(out.values());
    }

    private static String cut(String s) { return s.length() > 24 ? s.substring(0, 24) + "…" : s; }

    private static boolean likely(String k) {
        String s = k.toLowerCase();
        return s.contains("light") || s.contains("lamp") || s.contains("ill") || s.contains("night") || s.contains("car")
            || s.contains("headl") || s.contains("backl") || s.contains("dark") || s.contains("bright");
    }

    private static boolean noisy(String k) {
        String s = k.toLowerCase();
        return s.contains("time") || s.contains("clock") || s.contains("wifi") || s.contains("network") || s.contains("uptime")
            || s.contains("count") || s.contains("last_") || s.contains("boot") || s.contains("stat") || s.contains("tick")
            || s.contains("bluetooth_address") || s.contains("random") || s.contains("uuid") || s.contains("token");
    }

    // ───────── señal elegida ─────────

    static boolean has(SharedPreferences p) { return p.getString("lights_key", "").length() > 0; }

    static void save(SharedPreferences p, Diff d) {
        p.edit().putString("lights_ns", d.ns).putString("lights_key", d.key)
            .putString("lights_on", d.after).putString("lights_off", d.before).apply();
    }

    static void clear(SharedPreferences p) {
        p.edit().remove("lights_ns").remove("lights_key").remove("lights_on").remove("lights_off").apply();
    }

    /** Estado de la señal elegida: 1 luces encendidas, 0 apagadas, -1 si no hay señal elegida o no se puede leer. */
    static int read(Context c, SharedPreferences p) {
        String key = p.getString("lights_key", "");
        if (key.length() == 0) return -1;
        try {
            String ns = p.getString("lights_ns", NS_SYSTEM), v = null;
            if (NS_GLOBAL.equals(ns)) v = Settings.Global.getString(c.getContentResolver(), key);
            else if (NS_SECURE.equals(ns)) v = Settings.Secure.getString(c.getContentResolver(), key);
            else v = Settings.System.getString(c.getContentResolver(), key);
            if (v == null) v = "";
            return v.equals(p.getString("lights_on", "")) ? 1 : 0;
        } catch (Throwable e) { return -1; }
    }

    static String describe(SharedPreferences p) {
        return p.getString("lights_ns", "") + ": " + p.getString("lights_key", "") + " = " + p.getString("lights_on", "");
    }
}
