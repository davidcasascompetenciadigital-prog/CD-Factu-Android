package com.cdfactu.app.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.cdfactu.app.R;
import com.cdfactu.app.model.Producto;
import com.cdfactu.app.util.Formats;

import java.util.ArrayList;
import java.util.List;

public class ProductoAdapter extends RecyclerView.Adapter<ProductoAdapter.Holder> {

    public interface Listener {
        void onClick(Producto p);
    }

    private final List<Producto> items = new ArrayList<>();
    private final Listener listener;

    public ProductoAdapter(Listener listener) {
        this.listener = listener;
    }

    public void setItems(List<Producto> list) {
        items.clear();
        items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_producto, parent, false);
        return new Holder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        Producto p = items.get(position);
        h.title.setText(p.nombre == null || p.nombre.isEmpty() ? "(Sin nombre)" : p.nombre);
        StringBuilder sub = new StringBuilder();
        if (p.referencia != null && !p.referencia.trim().isEmpty()) sub.append("Ref. ").append(p.referencia.trim());
        if (sub.length() > 0) sub.append(" · ");
        sub.append("IVA ").append(Formats.pct(p.porcentajeIva)).append("%");
        if (!p.activo) sub.append(" · inactivo");
        h.subtitle.setText(sub.toString());
        h.price.setText(Formats.money(p.importeBase));
        h.itemView.setOnClickListener(v -> listener.onClick(p));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final TextView title, subtitle, price;

        Holder(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.prod_title);
            subtitle = itemView.findViewById(R.id.prod_subtitle);
            price = itemView.findViewById(R.id.prod_price);
        }
    }
}
