package com.cdfactu.app.ui;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.cdfactu.app.R;
import com.cdfactu.app.model.Factura;
import com.cdfactu.app.util.Formats;

import java.util.ArrayList;
import java.util.List;

public class FacturaAdapter extends RecyclerView.Adapter<FacturaAdapter.Holder> {

    public interface Listener {
        void onClick(Factura f);
    }

    private final List<Factura> items = new ArrayList<>();
    private final Listener listener;

    public FacturaAdapter(Listener listener) {
        this.listener = listener;
    }

    public void setItems(List<Factura> list) {
        items.clear();
        items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_factura, parent, false);
        return new Holder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        Factura f = items.get(position);
        h.numero.setText(f.numero);
        h.cliente.setText(f.clienteNombre == null || f.clienteNombre.isEmpty() ? "—" : f.clienteNombre);
        h.fecha.setText(Formats.human(f.fechaEmision));
        double total = f.totalFactura;
        h.total.setText(Formats.money(total));

        String etiqueta;
        int color;
        if ("anulada".equals(f.estado)) {
            etiqueta = "Anulada";
            color = Color.parseColor("#9E9E9E");
        } else if ("pagada".equals(f.estadoCobro)) {
            etiqueta = "Pagada";
            color = Color.parseColor("#2E7D32");
        } else if ("parcial".equals(f.estadoCobro)) {
            etiqueta = "Parcial";
            color = Color.parseColor("#F9A825");
        } else {
            etiqueta = "Pendiente";
            color = Color.parseColor("#C62828");
        }
        h.estado.setText(etiqueta);
        if (h.estado.getBackground() instanceof GradientDrawable) {
            ((GradientDrawable) h.estado.getBackground().mutate()).setColor(color);
        }
        h.itemView.setOnClickListener(v -> listener.onClick(f));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final TextView numero, cliente, fecha, total, estado;

        Holder(@NonNull View itemView) {
            super(itemView);
            numero = itemView.findViewById(R.id.fac_numero);
            cliente = itemView.findViewById(R.id.fac_cliente);
            fecha = itemView.findViewById(R.id.fac_fecha);
            total = itemView.findViewById(R.id.fac_total);
            estado = itemView.findViewById(R.id.fac_estado);
        }
    }
}
