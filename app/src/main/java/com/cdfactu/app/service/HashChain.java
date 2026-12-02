package com.cdfactu.app.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Locale;

/**
 * Encadenamiento de registros y QR Verifactu.
 * Replica exactamente hash_chain.py de la versión de escritorio.
 */
public final class HashChain {

    private HashChain() {}

    public static String sha256Hex(String s) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] dig = md.digest(s.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(dig.length * 2);
            for (byte b : dig) sb.append(String.format(Locale.US, "%02x", b));
            return sb.toString();
        } catch (Exception e) {
            throw new RuntimeException("SHA-256 no disponible", e);
        }
    }

    /**
     * Hash encadenado del registro de facturación.
     * La cadena canónica replica json.dumps(payload, sort_keys=True, separators=(",", ":")).
     */
    public static String hashRegistro(String numero, String fechaEmision, String nifEmisor,
                                      String nifReceptor, double baseImponible, double totalFactura,
                                      String hashAnterior) {
        String base = String.format(Locale.US, "%.2f", baseImponible);
        String total = String.format(Locale.US, "%.2f", totalFactura);
        String canonical = "{"
                + "\"base\":\"" + jsonEscape(base) + "\","
                + "\"fecha\":\"" + jsonEscape(nz(fechaEmision)) + "\","
                + "\"hash_anterior\":\"" + jsonEscape(nz(hashAnterior)) + "\","
                + "\"nif_emisor\":\"" + jsonEscape(nz(nifEmisor)) + "\","
                + "\"nif_receptor\":\"" + jsonEscape(nz(nifReceptor)) + "\","
                + "\"numero\":\"" + jsonEscape(nz(numero)) + "\","
                + "\"total\":\"" + jsonEscape(total) + "\""
                + "}";
        return sha256Hex(canonical);
    }

    /** URL de validación AEAT con los 4 parámetros obligatorios. */
    public static String qrPayloadUrl(String numero, String nifEmisor, String fechaEmision,
                                      double totalFactura, boolean verificable) {
        String base = verificable
                ? "https://www2.agenciatributaria.gob.es/wlpl/TIKE-CONT/ValidarQR"
                : "https://www2.agenciatributaria.gob.es/wlpl/TIKE-CONT/ValidarQRNoVerifactu";
        String importe = String.format(Locale.US, "%.2f", totalFactura);
        return base
                + "?nif=" + urlEncode(nz(nifEmisor))
                + "&numserie=" + urlEncode(nz(numero))
                + "&fecha=" + urlEncode(fechaQr(fechaEmision))
                + "&importe=" + urlEncode(importe);
    }

    private static String fechaQr(String iso) {
        try {
            String[] p = iso.split("-");
            return p[2] + "-" + p[1] + "-" + p[0];
        } catch (Exception e) {
            return nz(iso);
        }
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }

    /** Equivalente a json.dumps con ensure_ascii=True. */
    private static String jsonEscape(String s) {
        StringBuilder sb = new StringBuilder(s.length() + 8);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\b': sb.append("\\b"); break;
                case '\f': sb.append("\\f"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (c < 0x20 || c > 0x7e) {
                        sb.append(String.format(Locale.US, "\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        return sb.toString();
    }

    /** Percent-encoding equivalente a urllib.parse.quote(s, safe=''). */
    private static String urlEncode(String s) {
        byte[] bytes = s.getBytes(StandardCharsets.UTF_8);
        StringBuilder sb = new StringBuilder(bytes.length * 3);
        for (byte b : bytes) {
            int c = b & 0xff;
            if ((c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9')
                    || c == '-' || c == '.' || c == '_' || c == '~') {
                sb.append((char) c);
            } else {
                sb.append('%').append(String.format(Locale.US, "%02X", c));
            }
        }
        return sb.toString();
    }
}
