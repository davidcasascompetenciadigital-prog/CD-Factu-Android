package com.cdfactu.app.util;

import android.content.Context;
import android.net.Uri;

import androidx.core.content.FileProvider;

import java.io.File;

public final class Storage {

    private Storage() {}

    public static File baseDir(Context c) {
        File f = c.getExternalFilesDir(null);
        return f != null ? f : c.getFilesDir();
    }

    public static File facturasDir(Context c) {
        File d = new File(baseDir(c), "Facturas");
        if (!d.exists()) d.mkdirs();
        return d;
    }

    public static File facturasYearDir(Context c, int year) {
        File d = new File(facturasDir(c), String.valueOf(year));
        if (!d.exists()) d.mkdirs();
        return d;
    }

    public static File backupsDir(Context c) {
        File d = new File(baseDir(c), "Backup_Facturas");
        if (!d.exists()) d.mkdirs();
        return d;
    }

    public static File logosDir(Context c) {
        File d = new File(c.getFilesDir(), "logos");
        if (!d.exists()) d.mkdirs();
        return d;
    }

    public static File exportsDir(Context c) {
        File d = new File(baseDir(c), "Exportaciones");
        if (!d.exists()) d.mkdirs();
        return d;
    }

    public static Uri uriFor(Context c, File file) {
        return FileProvider.getUriForFile(c, c.getPackageName() + ".fileprovider", file);
    }
}
