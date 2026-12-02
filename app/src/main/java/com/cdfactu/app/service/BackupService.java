package com.cdfactu.app.service;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;

import com.cdfactu.app.data.DbHelper;
import com.cdfactu.app.util.Storage;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Copias de seguridad, restauración y exportación CSV de registros. */
public final class BackupService {

    private BackupService() {}

    public static File crearBackup(Context c) {
        SQLiteDatabase db = DbHelper.get(c).getWritableDatabase();
        try {
            Cursor cur = db.rawQuery("PRAGMA wal_checkpoint(FULL)", null);
            cur.moveToFirst();
            cur.close();
        } catch (Exception ignored) {
        }
        File dbFile = c.getDatabasePath(DbHelper.DB_NAME);
        String stamp = new SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(new Date());
        File destino = new File(Storage.backupsDir(c), "backup_" + stamp + ".db");
        try {
            copyFile(dbFile, destino);
            return destino;
        } catch (Exception e) {
            return null;
        }
    }

    public static List<File> listarBackups(Context c) {
        File dir = Storage.backupsDir(c);
        File[] files = dir.listFiles((d, name) -> name.startsWith("backup_") && name.endsWith(".db"));
        List<File> list = new ArrayList<>();
        if (files != null) list.addAll(Arrays.asList(files));
        Collections.sort(list, new Comparator<File>() {
            @Override
            public int compare(File a, File b) {
                return b.getName().compareTo(a.getName());
            }
        });
        return list;
    }

    public static boolean restaurar(Context c, Uri uri) {
        File dbFile = c.getDatabasePath(DbHelper.DB_NAME);
        DbHelper.closeInstance();
        // Copia de seguridad previa a la restauración (igual que el escritorio).
        if (dbFile.exists()) {
            String stamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
            try {
                copyFile(dbFile, new File(Storage.backupsDir(c), "pre_restore_" + stamp + ".db"));
            } catch (Exception ignored) {
            }
        }
        File wal = new File(dbFile.getPath() + "-wal");
        File shm = new File(dbFile.getPath() + "-shm");
        if (wal.exists()) wal.delete();
        if (shm.exists()) shm.delete();
        File parent = dbFile.getParentFile();
        if (parent != null && !parent.exists()) parent.mkdirs();
        try (InputStream in = c.getContentResolver().openInputStream(uri);
             OutputStream out = new FileOutputStream(dbFile)) {
            if (in == null) return false;
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            out.flush();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public static File exportarCsv(Context c) {
        SQLiteDatabase db = DbHelper.get(c).getWritableDatabase();
        String stamp = new SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(new Date());
        File destino = new File(Storage.exportsDir(c), "registros_" + stamp + ".csv");
        Cursor cur = null;
        try (OutputStream out = new FileOutputStream(destino);
             OutputStreamWriter w = new OutputStreamWriter(out, StandardCharsets.UTF_8)) {
            out.write(0xEF);
            out.write(0xBB);
            out.write(0xBF);
            w.write("Numero;Fecha;NIF Emisor;NIF Receptor;Base;Total;Hash;Hash Anterior;Generado;QR Payload\n");
            cur = db.rawQuery("SELECT numero_factura, fecha_emision, nif_emisor, nif_receptor, "
                    + "base_imponible, total_factura, hash_registro, hash_anterior, fecha_generacion, qr_payload "
                    + "FROM registros_facturacion ORDER BY id", null);
            while (cur.moveToNext()) {
                StringBuilder line = new StringBuilder();
                for (int i = 0; i < 10; i++) {
                    if (i > 0) line.append(';');
                    String val = cur.isNull(i) ? "" : cur.getString(i);
                    line.append(escapeCsv(val));
                }
                w.write(line.toString());
                w.write("\n");
            }
            w.flush();
            return destino;
        } catch (Exception e) {
            return null;
        } finally {
            if (cur != null) cur.close();
        }
    }

    private static String escapeCsv(String s) {
        if (s == null) return "";
        if (s.contains(";") || s.contains("\"") || s.contains("\n")) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }

    private static void copyFile(File src, File dst) throws Exception {
        try (InputStream in = new java.io.FileInputStream(src);
             OutputStream out = new FileOutputStream(dst)) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        }
    }
}
