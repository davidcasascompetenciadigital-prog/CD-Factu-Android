package com.cdfactu.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cdfactu.app.R;
import com.cdfactu.app.data.Data;
import com.cdfactu.app.model.Cliente;

import java.util.List;

public class ClientesActivity extends BaseActivity {

    private Data data;
    private ClienteAdapter adapter;
    private EditText etBuscar;
    private TextView lblCount, lblEmpty;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_clientes);
        setTitleBar(getString(R.string.clientes_titulo));
        data = new Data(this);

        etBuscar = findViewById(R.id.et_buscar);
        lblCount = findViewById(R.id.lbl_count);
        lblEmpty = findViewById(R.id.lbl_empty);
        RecyclerView recycler = findViewById(R.id.recycler);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ClienteAdapter(c -> {
            Intent i = new Intent(this, ClienteEditActivity.class);
            i.putExtra("cliente_id", c.id);
            startActivity(i);
        });
        recycler.setAdapter(adapter);

        etBuscar.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) { refrescar(); }
        });

        findViewById(R.id.fab_add).setOnClickListener(v ->
                startActivity(new Intent(this, ClienteEditActivity.class)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        refrescar();
    }

    private void refrescar() {
        List<Cliente> list = data.listClientes(etBuscar.getText().toString());
        adapter.setItems(list);
        lblCount.setText(list.size() + " clientes");
        lblEmpty.setVisibility(list.isEmpty() ? android.view.View.VISIBLE : android.view.View.GONE);
    }
}
