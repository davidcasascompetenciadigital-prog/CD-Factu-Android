package com.cdfactu.app.ui;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cdfactu.app.R;
import com.cdfactu.app.data.Data;
import com.cdfactu.app.model.Producto;

import java.util.List;

public class ProductosActivity extends BaseActivity {

    private Data data;
    private ProductoAdapter adapter;
    private EditText etBuscar;
    private TextView lblCount, lblEmpty;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_productos);
        setTitleBar(getString(R.string.productos_titulo));
        data = new Data(this);

        etBuscar = findViewById(R.id.et_buscar);
        lblCount = findViewById(R.id.lbl_count);
        lblEmpty = findViewById(R.id.lbl_empty);
        RecyclerView recycler = findViewById(R.id.recycler);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ProductoAdapter(p -> {
            android.content.Intent i = new android.content.Intent(this, ProductoEditActivity.class);
            i.putExtra("producto_id", p.id);
            startActivity(i);
        });
        recycler.setAdapter(adapter);

        etBuscar.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) { refrescar(); }
        });

        findViewById(R.id.fab_add).setOnClickListener(v ->
                startActivity(new android.content.Intent(this, ProductoEditActivity.class)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        refrescar();
    }

    private void refrescar() {
        List<Producto> list = data.listProductos(etBuscar.getText().toString());
        adapter.setItems(list);
        lblCount.setText(list.size() + " productos");
        lblEmpty.setVisibility(list.isEmpty() ? android.view.View.VISIBLE : android.view.View.GONE);
    }
}
