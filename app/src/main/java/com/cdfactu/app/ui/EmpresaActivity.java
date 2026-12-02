package com.cdfactu.app.ui;

import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import com.cdfactu.app.R;
import com.cdfactu.app.data.Data;
import com.cdfactu.app.model.Empresa;
import com.cdfactu.app.util.Dialogs;
import com.cdfactu.app.util.Storage;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

public class EmpresaActivity extends BaseActivity {

    private Data data;
    private EditText etNombre, etNif, etDireccion, etCp, etCiudad, etComunidad, etPais, etRegistro, etNotas;
    private ImageView imgLogo;
    private SwitchMaterial swVerifactu, swRecargo;
    private MaterialAutoCompleteTextView acModo;
    private String logoPath = "";
    private ActivityResultLauncher<String> logoPicker;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_empresa);
        setTitleBar(getString(R.string.empresa_titulo));
        data = new Data(this);

        etNombre = findViewById(R.id.et_nombre);
        etNif = findViewById(R.id.et_nif);
        etDireccion = findViewById(R.id.et_direccion);
        etCp = findViewById(R.id.et_cp);
        etCiudad = findViewById(R.id.et_ciudad);
        etComunidad = findViewById(R.id.et_comunidad);
        etPais = findViewById(R.id.et_pais);
        etRegistro = findViewById(R.id.et_registro);
        etNotas = findViewById(R.id.et_notas);
        imgLogo = findViewById(R.id.img_logo);
        swVerifactu = findViewById(R.id.sw_verifactu);
        swRecargo = findViewById(R.id.sw_recargo);
        acModo = findViewById(R.id.ac_modo);

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_1, new String[]{"prueba", "produccion"});
        acModo.setAdapter(adapter);
        acModo.setOnClickListener(v -> acModo.showDropDown());

        logoPicker = registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
            if (uri != null) copyLogo(uri);
        });

        findViewById(R.id.btn_logo).setOnClickListener(v -> logoPicker.launch("image/*"));
        findViewById(R.id.btn_quitar_logo).setOnClickListener(v -> {
            logoPath = "";
            imgLogo.setImageDrawable(null);
        });
        findViewById(R.id.btn_guardar).setOnClickListener(v -> guardar());

        cargar();
    }

    private void cargar() {
        Empresa e = data.getEmpresa();
        etNombre.setText(e.nombre);
        etNif.setText(e.nif);
        etDireccion.setText(e.direccion);
        etCp.setText(e.cp);
        etCiudad.setText(e.ciudad);
        etComunidad.setText(e.comunidadAutonoma);
        etPais.setText(e.pais);
        etRegistro.setText(e.registroMercantil);
        etNotas.setText(e.notas);
        swVerifactu.setChecked(e.verifactuEnabled == 1);
        acModo.setText(e.verifactuMode == null || e.verifactuMode.isEmpty() ? "prueba" : e.verifactuMode, false);
        swRecargo.setChecked(e.recargoEquivalenciaEnabled == 1);
        logoPath = e.logoPath == null ? "" : e.logoPath;
        mostrarLogo();
    }

    private void mostrarLogo() {
        if (logoPath == null || logoPath.isEmpty()) {
            imgLogo.setImageDrawable(null);
            return;
        }
        try {
            imgLogo.setImageBitmap(BitmapFactory.decodeFile(logoPath));
        } catch (Exception e) {
            imgLogo.setImageDrawable(null);
        }
    }

    private void copyLogo(Uri uri) {
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            if (in == null) return;
            File dest = new File(Storage.logosDir(this), "logo_" + System.currentTimeMillis() + ".img");
            try (OutputStream out = new FileOutputStream(dest)) {
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            }
            logoPath = dest.getAbsolutePath();
            mostrarLogo();
        } catch (Exception e) {
            Dialogs.error(this, "No se pudo copiar el logotipo.");
        }
    }

    private void guardar() {
        String nombre = txt(etNombre);
        String nif = txt(etNif);
        if (nombre.isEmpty()) {
            Dialogs.error(this, "El nombre de la empresa es obligatorio.");
            return;
        }
        if (nif.isEmpty()) {
            Dialogs.error(this, "El NIF de la empresa es obligatorio.");
            return;
        }
        Empresa e = data.getEmpresa();
        e.nombre = nombre;
        e.nif = nif;
        e.direccion = txt(etDireccion);
        e.cp = txt(etCp);
        e.ciudad = txt(etCiudad);
        e.comunidadAutonoma = txt(etComunidad);
        e.pais = txt(etPais).isEmpty() ? "España" : txt(etPais);
        e.registroMercantil = txt(etRegistro);
        e.notas = txt(etNotas);
        e.logoPath = logoPath;
        e.verifactuEnabled = swVerifactu.isChecked() ? 1 : 0;
        String modo = acModo.getText() == null ? "" : acModo.getText().toString().trim();
        e.verifactuMode = modo.isEmpty() ? "prueba" : modo;
        e.recargoEquivalenciaEnabled = swRecargo.isChecked() ? 1 : 0;
        data.saveEmpresa(e);
        Dialogs.toast(this, getString(R.string.empresa_guardada));
        finish();
    }

    private String txt(EditText e) {
        return e.getText() == null ? "" : e.getText().toString().trim();
    }
}
