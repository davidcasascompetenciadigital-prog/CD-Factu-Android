package com.cdfactu.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cdfactu.app.R;
import com.cdfactu.app.data.Data;
import com.cdfactu.app.model.Factura;
import com.cdfactu.app.util.Formats;

import java.util.List;

public class FacturasActivity extends BaseActivity {

    private Data data;
    private FacturaAdapter adapter;
    private EditText etBuscar;
    private Spinner spFiltro;
    private TextView lblPendiente, lblEmpty;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_facturas);
        setTitleBar(getString(R.string.facturas_titulo));
        data = new Data(this);

        etBuscar = findViewById(R.id.et_buscar);
        spFiltro = findViewById(R.id.sp_filtro);
        lblPendiente = findViewById(R.id.lbl_pendiente);
        lblEmpty = findViewById(R.id.lbl_empty);

        RecyclerView recycler = findViewById(R.id.recycler);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        adapter = new FacturaAdapter(f -> {
            Intent i = new Intent(this, FacturaViewActivity.class);
            i.putExtra("factura_id", f.id);
            startActivity(i);
        });
        recycler.setAdapter(adapter);

        etBuscar.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) { refrescar(); }
        });

        spFiltro.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                refrescar();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        findViewById(R.id.btn_rectificativas).setOnClickListener(v -> spFiltro.setSelection(4));
        findViewById(R.id.btn_rectificadas).setOnClickListener(v -> spFiltro.setSelection(5));
        findViewById(R.id.btn_todas).setOnClickListener(v -> spFiltro.setSelection(0));
    }

    @Override
    protected void onResume() {
        super.onResume();
        refrescar();
    }

    private void refrescar() {
        String filtro;
        switch (spFiltro.getSelectedItemPosition()) {
            case 1: filtro = "no_cobrada"; break;
            case 2: filtro = "parcial"; break;
            case 3: filtro = "pagada"; break;
            case 4: filtro = "rectificativas"; break;
            case 5: filtro = "rectificadas"; break;
            default: filtro = "";
        }
        List<Factura> list = data.listFacturas(filtro, etBuscar.getText().toString());
        adapter.setItems(list);
        lblEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
        lblPendiente.setText(getString(R.string.pendiente_total, Formats.money(data.pendienteTotal())));
    }
}
