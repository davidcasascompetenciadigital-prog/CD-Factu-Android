package com.cdfactu.app.util;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Utilidades de formato numérico y de fechas (idénticas a la versión de escritorio). */
public final class Formats {

    private Formats() {}

    /** Importe con dos decimales y símbolo € (punto decimal, como en escritorio). */
    public static String money(double v) {
        return String.format(Locale.US, "%.2f €", v);
    }

    /** Importe sin símbolo. */
    public static String moneyPlain(double v) {
        return String.format(Locale.US, "%.2f", v);
    }

    /** Porcentaje sin decimales innecesarios. */
    public static String pct(double v) {
        if (v == Math.rint(v)) return String.format(Locale.US, "%.0f", v);
        String s = String.format(Locale.US, "%.4f", v);
        s = s.replaceAll("0+$", "");
        if (s.endsWith(".")) s = s.substring(0, s.length() - 1);
        return s;
    }

    /** Acepta coma o punto decimal y símbolo €. */
    public static double parse(String s) {
        if (s == null) return 0.0;
        String t = s.trim().replace("€", "").replace(" ", "");
        if (t.isEmpty()) return 0.0;
        if (t.contains(",") && t.contains(".")) {
            // formato español: 1.234,56
            t = t.replace(".", "").replace(',', '.');
        } else if (t.contains(",")) {
            t = t.replace(',', '.');
        }
        t = t.replaceAll("[^0-9.\\-]", "");
        if (t.isEmpty() || t.equals("-") || t.equals(".")) return 0.0;
        try {
            return Double.parseDouble(t);
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }

    public static String today() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
    }

    public static String now() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date());
    }

    /** yyyy-MM-dd -> dd/MM/yyyy para mostrar. */
    public static String human(String iso) {
        if (iso == null || iso.length() < 10) return iso == null ? "" : iso;
        try {
            return iso.substring(8, 10) + "/" + iso.substring(5, 7) + "/" + iso.substring(0, 4);
        } catch (Exception e) {
            return iso;
        }
    }
}
