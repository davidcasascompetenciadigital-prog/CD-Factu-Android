package com.cdfactu.app;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.cdfactu.app.data.Data;
import com.cdfactu.app.model.Empresa;
import com.cdfactu.app.ui.BackupActivity;
import com.cdfactu.app.ui.ClientesActivity;
import com.cdfactu.app.ui.EmitirActivity;
import com.cdfactu.app.ui.EmpresaActivity;
import com.cdfactu.app.ui.FacturasActivity;
import com.cdfactu.app.ui.ProductosActivity;
import com.cdfactu.app.util.Formats;

public class MainActivity extends AppCompatActivity {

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
