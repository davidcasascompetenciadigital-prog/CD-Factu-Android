package com.cdfactu.app.ui;

import android.os.Bundle;
import android.widget.EditText;

import com.cdfactu.app.R;
import com.cdfactu.app.data.Data;
import com.cdfactu.app.model.Cliente;
import com.cdfactu.app.util.Dialogs;
import com.google.android.material.switchmaterial.SwitchMaterial;

public class ClienteEditActivity extends BaseActivity {

    private Data data;
    private long clienteId = 0;
    private EditText etNombre, etApellidos, etEmpresa, etDni, etTelefono, etMovil, etEmail,
            etDireccion, etCp, etCiudad, etComunidad, etPais, etNotas;
    private SwitchMaterial swRecargo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cliente_edit);
        data = new Data(this);
        clienteId = getIntent().getLongExtra("cliente_id", 0);
        setTitleBar(clienteId > 0 ? getString(R.string.cliente_editar) : getString(R.string.cliente_nuevo));

        etNombre = findViewById(R.id.et_nombre);
        etApellidos = findViewById(R.id.et_apellidos);
        etEmpresa = findViewById(R.id.et_empresa);
        etDni = findViewById(R.id.et_dni);
        etTelefono = findViewById(R.id.et_telefono);
        etMovil = findViewById(R.id.et_movil);
        etEmail = findViewById(R.id.et_email);
        etDireccion = findViewById(R.id.et_direccion);
        etCp = findViewById(R.id.et_cp);
        etCiudad = findViewById(R.id.et_ciudad);
        etComunidad = findViewById(R.id.et_comunidad);
        etPais = findViewById(R.id.et_pais);
        etNotas = findViewById(R.id.et_notas);
        swRecargo = findViewById(R.id.sw_recargo);

        findViewById(R.id.btn_guardar).setOnClickListener(v -> guardar());

        if (clienteId > 0) {
            findViewById(R.id.btn_eliminar).setVisibility(android.view.View.VISIBLE);
            findViewById(R.id.btn_eliminar).setOnClickListener(v -> eliminar());
            cargar();
        }
    }

    private void cargar() {
        Cliente c = data.getCliente(clienteId);
        if (c == null) {
            finish();
            return;
        }
        etNombre.setText(c.nombre);
        etApellidos.setText(c.apellidos);
        etEmpresa.setText(c.empresa);
        etDni.setText(c.dniCif);
        etTelefono.setText(c.telefono);
        etMovil.setText(c.telefonoMovil);
        etEmail.setText(c.email);
        etDireccion.setText(c.direccion);
        etCp.setText(c.cp);
        etCiudad.setText(c.ciudad);
        etComunidad.setText(c.comunidadAutonoma);
        etPais.setText(c.pais);
        etNotas.setText(c.notas);
        swRecargo.setChecked(c.recargoEquivalencia == 1);
    }

    private void guardar() {
        String nombre = txt(etNombre);
        String empresa = txt(etEmpresa);
        if (nombre.isEmpty() && empresa.isEmpty()) {
            Dialogs.error(this, "Indica al menos el nombre o la empresa del cliente.");
            return;
        }
        Cliente c = clienteId > 0 ? data.getCliente(clienteId) : new Cliente();
        if (c == null) c = new Cliente();
        c.nombre = nombre;
        c.apellidos = txt(etApellidos);
        c.empresa = empresa;
        c.dniCif = txt(etDni);
        c.telefono = txt(etTelefono);
        c.telefonoMovil = txt(etMovil);
        c.email = txt(etEmail);
        c.direccion = txt(etDireccion);
        c.cp = txt(etCp);
        c.ciudad = txt(etCiudad);
        c.comunidadAutonoma = txt(etComunidad);
        c.pais = txt(etPais).isEmpty() ? "España" : txt(etPais);
        c.notas = txt(etNotas);
        c.recargoEquivalencia = swRecargo.isChecked() ? 1 : 0;
        data.saveCliente(c);
        Dialogs.toast(this, getString(R.string.cliente_guardado));
        finish();
    }

    private void eliminar() {
        Dialogs.confirm(this, getString(R.string.confirmar_eliminar_cliente), () -> {
            if (data.deleteCliente(clienteId)) {
                Dialogs.toast(this, getString(R.string.cliente_eliminado));
                finish();
            } else {
                Dialogs.error(this, "No se puede eliminar: el cliente tiene facturas asociadas.");
            }
        });
    }

    private String txt(EditText e) {
        return e.getText() == null ? "" : e.getText().toString().trim();
    }
}
