package com.cdfactu.app.ui;

import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.EditText;

import com.cdfactu.app.R;
import com.cdfactu.app.data.Data;
import com.cdfactu.app.model.Producto;
import com.cdfactu.app.model.TipoIva;
import com.cdfactu.app.util.Dialogs;
import com.cdfactu.app.util.Formats;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;

import java.util.ArrayList;
import java.util.List;

public class ProductoEditActivity extends BaseActivity {

    private Data data;
    private long productoId = 0;
    private EditText etNombre, etReferencia, etCodigo, etImporte;
    private SwitchMaterial swActivo;
    private MaterialAutoCompleteTextView acIva;
    private final List<TipoIva> tipos = new ArrayList<>();
    private TipoIva seleccionado;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_producto_edit);
        data = new Data(this);
        productoId = getIntent().getLongExtra("producto_id", 0);
        setTitleBar(productoId > 0 ? getString(R.string.producto_editar) : getString(R.string.producto_nuevo));

        etNombre = findViewById(R.id.et_nombre);
        etReferencia = findViewById(R.id.et_referencia);
        etCodigo = findViewById(R.id.et_codigo);
        etImporte = findViewById(R.id.et_importe);
        swActivo = findViewById(R.id.sw_activo);
        acIva = findViewById(R.id.ac_iva);

        tipos.addAll(data.getTiposIva());
        List<String> labels = new ArrayList<>();
        for (TipoIva t : tipos) labels.add(t.toString());
        acIva.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, labels));
        acIva.setOnClickListener(v -> acIva.showDropDown());
        acIva.setOnItemClickListener((parent, view, position, id) -> seleccionado = tipos.get(position));
        if (!tipos.isEmpty()) {
            seleccionado = tipos.get(0);
            acIva.setText(seleccionado.toString(), false);
        }

        findViewById(R.id.btn_guardar).setOnClickListener(v -> guardar());

        if (productoId > 0) {
            findViewById(R.id.btn_eliminar).setVisibility(android.view.View.VISIBLE);
            findViewById(R.id.btn_eliminar).setOnClickListener(v -> eliminar());
            cargar();
        }
    }

    private void cargar() {
        Producto p = data.getProducto(productoId);
        if (p == null) {
            finish();
            return;
        }
        etNombre.setText(p.nombre);
        etReferencia.setText(p.referencia);
        etCodigo.setText(p.codigoBarras);
        etImporte.setText(Formats.moneyPlain(p.importeBase));
        swActivo.setChecked(p.activo);
        for (int i = 0; i < tipos.size(); i++) {
            if (p.tipoIvaId != null && tipos.get(i).id == p.tipoIvaId) {
                seleccionado = tipos.get(i);
                acIva.setText(seleccionado.toString(), false);
                break;
            }
        }
    }

    private void guardar() {
        String nombre = txt(etNombre);
        if (nombre.isEmpty()) {
            Dialogs.error(this, "El nombre del producto es obligatorio.");
            return;
        }
        double importe = Formats.parse(txt(etImporte));
        Producto p = productoId > 0 ? data.getProducto(productoId) : new Producto();
        if (p == null) p = new Producto();
        p.nombre = nombre;
        p.referencia = txt(etReferencia);
        p.codigoBarras = txt(etCodigo);
        p.importeBase = importe;
        p.activo = swActivo.isChecked();
        if (seleccionado != null) {
            p.tipoIvaId = seleccionado.id;
            p.porcentajeIva = seleccionado.porcentaje;
        }
        data.saveProducto(p);
        Dialogs.toast(this, getString(R.string.producto_guardado));
        finish();
    }

    private void eliminar() {
        Dialogs.confirm(this, getString(R.string.confirmar_eliminar_producto), () -> {
            if (data.deleteProducto(productoId)) {
                Dialogs.toast(this, getString(R.string.producto_eliminado));
                finish();
            } else {
                Dialogs.error(this, "No se puede eliminar: el producto se usa en facturas.");
            }
        });
    }

    private String txt(EditText e) {
        return e.getText() == null ? "" : e.getText().toString().trim();
    }
}
