package com.cdfactu.app.util;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.EditText;
import android.widget.Toast;

import com.cdfactu.app.R;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.io.File;
import java.util.Calendar;
import java.util.Locale;

public final class Dialogs {

    private Dialogs() {}

    public static void info(Activity a, String msg) {
        new MaterialAlertDialogBuilder(a).setTitle(R.string.app_name)
                .setMessage(msg).setPositiveButton(R.string.aceptar, null).show();
    }

    public static void error(Activity a, String msg) {
        new MaterialAlertDialogBuilder(a).setTitle("Aviso")
                .setMessage(msg).setPositiveButton(R.string.aceptar, null).show();
    }

    public static void confirm(Activity a, String msg, Runnable onYes) {
        new MaterialAlertDialogBuilder(a).setMessage(msg)
                .setPositiveButton("Sí", (d, w) -> onYes.run())
                .setNegativeButton(R.string.cancelar, null).show();
    }

    public static void toast(Context c, String msg) {
        Toast.makeText(c, msg, Toast.LENGTH_LONG).show();
    }

    public static void pickDate(Activity a, EditText field) {
        Calendar cal = Calendar.getInstance();
        String cur = field.getText() == null ? "" : field.getText().toString();
        try {
            String[] p = cur.split("-");
            cal.set(Integer.parseInt(p[0]), Integer.parseInt(p[1]) - 1, Integer.parseInt(p[2]));
        } catch (Exception ignored) {
        }
        new android.app.DatePickerDialog(a, (view, yy, mm, dd) ->
                field.setText(String.format(Locale.US, "%04d-%02d-%02d", yy, mm + 1, dd)),
                cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
    }

    public static void openPdf(Activity a, File pdf) {
        if (pdf == null || !pdf.exists()) {
            error(a, a.getString(R.string.sin_pdf));
            return;
        }
        try {
            Uri uri = Storage.uriFor(a, pdf);
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(uri, "application/pdf");
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            a.startActivity(Intent.createChooser(i, a.getString(R.string.ver_pdf)));
        } catch (ActivityNotFoundException e) {
            error(a, a.getString(R.string.no_pdf_app));
        } catch (Exception e) {
            error(a, a.getString(R.string.no_pdf_app));
        }
    }

    public static void shareFile(Activity a, File file, String mime, String title) {
        if (file == null || !file.exists()) {
            error(a, "El archivo no existe.");
            return;
        }
        try {
            Uri uri = Storage.uriFor(a, file);
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType(mime);
            i.putExtra(Intent.EXTRA_STREAM, uri);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            a.startActivity(Intent.createChooser(i, title));
        } catch (Exception e) {
            error(a, "No se pudo compartir el archivo.");
        }
    }
}
