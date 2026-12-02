package com.cdfactu.app.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.cdfactu.app.R;
import com.cdfactu.app.model.Cliente;

import java.util.ArrayList;
import java.util.List;

public class ClienteAdapter extends RecyclerView.Adapter<ClienteAdapter.Holder> {

    public interface Listener {
        void onClick(Cliente c);
    }

    private final List<Cliente> items = new ArrayList<>();
    private final Listener listener;

    public ClienteAdapter(Listener listener) {
        this.listener = listener;
    }

    public void setItems(List<Cliente> list) {
        items.clear();
        items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_cliente, parent, false);
        return new Holder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        Cliente c = items.get(position);
        String titulo = (c.nombre + " " + c.apellidos).trim();
        if (titulo.isEmpty()) titulo = c.empresa == null ? "(Sin nombre)" : c.empresa;
        h.title.setText(titulo);

        StringBuilder sub = new StringBuilder();
        if (c.empresa != null && !c.empresa.trim().isEmpty()) sub.append("Empresa: ").append(c.empresa.trim());
        if (c.dniCif != null && !c.dniCif.trim().isEmpty()) {
            if (sub.length() > 0) sub.append(" · ");
            sub.append(c.dniCif.trim());
        }
        h.subtitle.setText(sub.length() == 0 ? "—" : sub.toString());

        StringBuilder contact = new StringBuilder();
        if (c.telefono != null && !c.telefono.trim().isEmpty()) contact.append(c.telefono.trim());
        else if (c.telefonoMovil != null && !c.telefonoMovil.trim().isEmpty()) contact.append(c.telefonoMovil.trim());
        if (c.email != null && !c.email.trim().isEmpty()) {
            if (contact.length() > 0) contact.append(" · ");
            contact.append(c.email.trim());
        }
        h.contact.setText(contact.length() == 0 ? "" : contact.toString());
        h.contact.setVisibility(contact.length() == 0 ? View.GONE : View.VISIBLE);

        h.itemView.setOnClickListener(v -> listener.onClick(c));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final TextView title, subtitle, contact;

        Holder(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.cli_title);
            subtitle = itemView.findViewById(R.id.cli_subtitle);
            contact = itemView.findViewById(R.id.cli_contact);
        }
    }
}
