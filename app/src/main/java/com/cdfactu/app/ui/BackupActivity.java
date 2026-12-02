package com.cdfactu.app.ui;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import com.cdfactu.app.MainActivity;
import com.cdfactu.app.R;
import com.cdfactu.app.data.DbHelper;
import com.cdfactu.app.service.BackupService;
import com.cdfactu.app.util.Dialogs;

import java.io.File;
import java.util.List;

public class BackupActivity extends BaseActivity {

    private TextView lblBackups, lblUltimoCsv;
    private File ultimoCsv;
    private ActivityResultLauncher<String[]> restorePicker;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_backup);
        setTitleBar(getString(R.string.backup_titulo));

        lblBackups = findViewById(R.id.lbl_backups);
        lblUltimoCsv = findViewById(R.id.lbl_ultimo_csv);

        restorePicker = registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
            if (uri != null) restaurar(uri);
        });

        findViewById(R.id.btn_backup).setOnClickListener(v -> crear());
        findViewById(R.id.btn_restaurar).setOnClickListener(v ->
                restorePicker.launch(new String[]{"application/octet-stream", "application/x-sqlite3", "*/*"}));
        findViewById(R.id.btn_csv).setOnClickListener(v -> exportar());
        findViewById(R.id.btn_share_csv).setOnClickListener(v -> compartirCsv());

        listar();
    }

    private void crear() {
        File f = BackupService.crearBackup(this);
        if (f == null) {
            Dialogs.error(this, "No se pudo crear la copia de seguridad.");
            return;
        }
        Dialogs.toast(this, getString(R.string.backup_creado));
        Dialogs.shareFile(this, f, "application/octet-stream", getString(R.string.crear_backup));
        listar();
    }

    private void listar() {
        List<File> backups = BackupService.listarBackups(this);
        if (backups.isEmpty()) {
            lblBackups.setText(getString(R.string.sin_backups));
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (File f : backups) {
            if (sb.length() > 0) sb.append('\n');
            sb.append(f.getName())
                    .append(" · ").append(String.format("%.1f KB", f.length() / 1024.0));
        }
        lblBackups.setText(sb.toString());
    }

    private void restaurar(Uri uri) {
        Dialogs.confirm(this, getString(R.string.confirmar_restaurar), () -> {
            if (BackupService.restaurar(this, uri)) {
                DbHelper.closeInstance();
                Dialogs.info(this, getString(R.string.backup_restaurado));
                Intent i = new Intent(this, MainActivity.class);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(i);
                finishAffinity();
            } else {
                Dialogs.error(this, "No se pudo restaurar la copia de seguridad.");
            }
        });
    }

    private void exportar() {
        File f = BackupService.exportarCsv(this);
        if (f == null) {
            Dialogs.error(this, "No se pudo exportar el CSV.");
            return;
        }
        ultimoCsv = f;
        lblUltimoCsv.setText("Último CSV: " + f.getName());
        Dialogs.toast(this, getString(R.string.csv_exportado));
    }

    private void compartirCsv() {
        File f = ultimoCsv;
        if (f == null || !f.exists()) {
            f = BackupService.exportarCsv(this);
            ultimoCsv = f;
        }
        if (f == null) {
            Dialogs.error(this, "No se pudo exportar el CSV.");
            return;
        }
        lblUltimoCsv.setText("Último CSV: " + f.getName());
        Dialogs.shareFile(this, f, "text/csv", getString(R.string.compartir_csv));
    }
}
