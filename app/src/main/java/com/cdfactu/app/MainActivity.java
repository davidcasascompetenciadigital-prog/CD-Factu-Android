package com.cdfactu.app;

import android.app.ProgressDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import com.cdfactu.app.data.Data;
import com.cdfactu.app.model.Empresa;
import com.cdfactu.app.ui.BackupActivity;
import com.cdfactu.app.ui.ClientesActivity;
import com.cdfactu.app.ui.EmitirActivity;
import com.cdfactu.app.ui.EmpresaActivity;
import com.cdfactu.app.ui.FacturasActivity;
import com.cdfactu.app.ui.ProductosActivity;
import com.cdfactu.app.util.Dialogs;
import com.cdfactu.app.util.Formats;
import com.cdfactu.app.util.UpdateManager;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.io.File;

public class MainActivity extends AppCompatActivity {

    private static final int REQ_INSTALL_PERMISSION = 4242;

    private static final class Item {
        final int title;
        final int subtitle;
        final Class<?> target;

        Item(int title, int subtitle, Class<?> target) {
            this.title = title;
            this.subtitle = subtitle;
            this.target = target;
        }
    }

    private final Item[] items = new Item[]{
            new Item(R.string.menu_empresa, R.string.menu_empresa_sub, EmpresaActivity.class),
            new Item(R.string.menu_clientes, R.string.menu_clientes_sub, ClientesActivity.class),
            new Item(R.string.menu_productos, R.string.menu_productos_sub, ProductosActivity.class),
            new Item(R.string.menu_emitir, R.string.menu_emitir_sub, EmitirActivity.class),
            new Item(R.string.menu_facturas, R.string.menu_facturas_sub, FacturasActivity.class),
            new Item(R.string.menu_backup, R.string.menu_backup_sub, BackupActivity.class),
    };

    private TextView subtitleEmpresa;
    private TextView lblPendiente;

    private UpdateManager.UpdateInfo pendingUpdate;
    private File pendingApk;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        subtitleEmpresa = findViewById(R.id.subtitle_empresa);
        lblPendiente = findViewById(R.id.lbl_pendiente);

        LinearLayout container = findViewById(R.id.menu_container);
        LayoutInflater inflater = LayoutInflater.from(this);
        for (Item item : items) {
            View row = inflater.inflate(R.layout.row_menu, container, false);
            ((TextView) row.findViewById(R.id.row_title)).setText(item.title);
            ((TextView) row.findViewById(R.id.row_subtitle)).setText(item.subtitle);
            row.setOnClickListener(v -> startActivity(new Intent(MainActivity.this, item.target)));
            container.addView(row);
        }

        checkForUpdates(false);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_check_updates) {
            checkForUpdates(true);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void checkForUpdates(boolean manual) {
        UpdateManager.check(this, info -> {
            if (info == null) {
                if (manual) Dialogs.toast(MainActivity.this, "No hay actualizaciones disponibles.");
                return;
            }
            pendingUpdate = info;
            String msg = "Hay una nueva versión disponible: " + info.version + ".\n";
            if (info.releaseNotes != null && !info.releaseNotes.trim().isEmpty()) {
                msg += "\n" + info.releaseNotes.trim() + "\n";
            }
            msg += "\n¿Descargar e instalar ahora?";
            new MaterialAlertDialogBuilder(MainActivity.this)
                    .setTitle("Actualización disponible")
                    .setMessage(msg)
                    .setPositiveButton("Actualizar", (d, w) -> startUpdate(info))
                    .setNegativeButton("Más tarde", null)
                    .show();
        });
    }

    private void startUpdate(UpdateManager.UpdateInfo info) {
        ProgressDialog pd = new ProgressDialog(this);
        pd.setMessage("Descargando actualización " + info.version + "…");
        pd.setProgressStyle(ProgressDialog.STYLE_HORIZONTAL);
        pd.setIndeterminate(false);
        pd.setMax(100);
        pd.setCancelable(false);
        pd.show();

        new Thread(() -> {
            try {
                File apk = UpdateManager.download(this, info.downloadUrl,
                        (total, done) -> {
                            if (total > 0) {
                                final int pct = (int) (done * 100L / total);
                                runOnUiThread(() -> pd.setProgress(pct));
                            }
                        });
                runOnUiThread(() -> {
                    pd.dismiss();
                    installApk(apk);
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    pd.dismiss();
                    Dialogs.error(MainActivity.this, "No se pudo descargar la actualización: " + e.getMessage());
                });
            }
        }).start();
    }

    private void installApk(File apk) {
        if (apk == null || !apk.exists()) {
            Dialogs.error(this, "El archivo de actualización no existe.");
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (!getPackageManager().canRequestPackageInstalls()) {
                pendingApk = apk;
                Intent intent = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES);
                intent.setData(Uri.parse("package:" + getPackageName()));
                startActivityForResult(intent, REQ_INSTALL_PERMISSION);
                return;
            }
        }
        Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", apk);
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setDataAndType(uri, "application/vnd.android.package-archive");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            startActivity(intent);
        } catch (Exception e) {
            Dialogs.error(this, "No se pudo lanzar el instalador: " + e.getMessage());
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_INSTALL_PERMISSION) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                    && getPackageManager().canRequestPackageInstalls()
                    && pendingApk != null) {
                installApk(pendingApk);
            } else {
                Dialogs.error(this, "Se necesita permiso para instalar aplicaciones desconocidas.");
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        try {
            Data data = new Data(this);
            Empresa e = data.getEmpresa();
            if (e.nombre != null && !e.nombre.trim().isEmpty()) {
                String s = e.nombre.trim();
                if (e.nif != null && !e.nif.trim().isEmpty()) s += " · " + e.nif.trim();
                subtitleEmpresa.setText(s);
            } else {
                subtitleEmpresa.setText("Configura tus datos de empresa");
            }
            lblPendiente.setText(Formats.money(data.pendienteTotal()));
        } catch (Exception ex) {
            subtitleEmpresa.setText("Configura tus datos de empresa");
        }
    }
}
