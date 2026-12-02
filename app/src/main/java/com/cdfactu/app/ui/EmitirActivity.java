package com.cdfactu.app.ui;

import android.graphics.Bitmap;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.cdfactu.app.R;
import com.cdfactu.app.data.Data;
import com.cdfactu.app.model.Cliente;
import com.cdfactu.app.model.Cobro;
import com.cdfactu.app.model.Empresa;
import com.cdfactu.app.model.Factura;
import com.cdfactu.app.model.LineaFactura;
import com.cdfactu.app.model.Producto;
import com.cdfactu.app.model.TipoIva;
import com.cdfactu.app.service.PdfService;
import com.cdfactu.app.service.QrService;
import com.cdfactu.app.util.Dialogs;
import com.cdfactu.app.util.Formats;
import com.cdfactu.app.util.Storage;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class EmitirActivity extends BaseActivity {

    private Data data;
    private long clienteId = 0;
    private Cliente cliente;
    private final List<LineRow> filas = new ArrayList<>();
    private final List<TipoIva> tiposIva = new ArrayList<>();

    // Modo rectificativa
    private long rectOriginalId = 0;
    private String rectCodigo = null, rectMetodo = null, rectMotivo = null;

    private TextView lblCliente, lblBase, lblIva, lblTotal, lblRecargo, lblIrpf, lblPagar;
    private LinearLayout rowRecargo, rowIrpf, cobroExtra, linesContainer;
    private EditText etFecha, etIrpf, etImporteCobro, etFechaCobro;
    private Spinner spCobro, spForma;
    private View btnEmitir;

    private static final class LineRow {
        View root;
        EditText concepto, cantidad, precio, dto, iva;
        Long productoId = null;
        Long tipoIvaId = null;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_emitir);
        data = new Data(this);
        tiposIva.addAll(data.getTiposIva());

        rectOriginalId = getIntent().getLongExtra("rect_original_id", 0);
        rectCodigo = getIntent().getStringExtra("rect_codigo");
        rectMetodo = getIntent().getStringExtra("rect_metodo");
        rectMotivo = getIntent().getStringExtra("rect_motivo");

        if (rectOriginalId > 0) {
            setTitleBar(getString(R.string.rectificar_factura));
        } else {
            setTitleBar(getString(R.string.emitir_titulo));
        }

        lblCliente = findViewById(R.id.lbl_cliente);
        lblBase = findViewById(R.id.lbl_base);
        lblIva = findViewById(R.id.lbl_iva);
        lblTotal = findViewById(R.id.lbl_total);
        lblRecargo = findViewById(R.id.lbl_recargo);
        lblIrpf = findViewById(R.id.lbl_irpf);
        lblPagar = findViewById(R.id.lbl_pagar);
        rowRecargo = findViewById(R.id.row_recargo);
        rowIrpf = findViewById(R.id.row_irpf);
        cobroExtra = findViewById(R.id.cobro_extra);
        linesContainer = findViewById(R.id.lines_container);
        etFecha = findViewById(R.id.et_fecha);
        etIrpf = findViewById(R.id.et_irpf);
        etImporteCobro = findViewById(R.id.et_importe_cobro);
        etFechaCobro = findViewById(R.id.et_fecha_cobro);
        spCobro = findViewById(R.id.sp_cobro);
        spForma = findViewById(R.id.sp_forma);
        btnEmitir = findViewById(R.id.btn_emitir);

        etFecha.setText(Formats.today());
        etFecha.setOnClickListener(v -> Dialogs.pickDate(this, etFecha));
        etFechaCobro.setText(Formats.today());
        etFechaCobro.setOnClickListener(v -> Dialogs.pickDate(this, etFechaCobro));

        etIrpf.addTextChangedListener(simpleWatcher(this::recalcular));

        spCobro.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                cobroExtra.setVisibility(position == 0 ? View.GONE : View.VISIBLE);
                if (position == 2) {
                    double t = totalActual();
                    etImporteCobro.setText(Formats.moneyPlain(t));
                }
                recalcular();
            }

            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) {
            }
        });

        findViewById(R.id.btn_elegir_cliente).setOnClickListener(v -> elegirCliente());
        findViewById(R.id.btn_add_linea).setOnClickListener(v -> addLinea(null));
        findViewById(R.id.btn_add_producto).setOnClickListener(v -> elegirProducto());
        btnEmitir.setOnClickListener(v -> emitir());

        if (rectOriginalId > 0) {
            Factura orig = data.getFactura(rectOriginalId);
            if (orig != null) {
                clienteId = orig.clienteId;
                cliente = data.getCliente(clienteId);
                if (cliente != null) {
                    lblCliente.setText(cliente.nombreMostrar()
                            + (cliente.dniCif.isEmpty() ? "" : " · " + cliente.dniCif));
                }
                linesContainer.removeAllViews();
                filas.clear();
                for (LineaFactura l : orig.lineas) {
                    addLinea(null);
                    LineRow row = filas.get(filas.size() - 1);
                    row.concepto.setText(l.concepto);
                    row.cantidad.setText(Formats.pct(l.cantidad));
                    row.precio.setText(Formats.moneyPlain(l.importeBase));
                    row.dto.setText(Formats.pct(l.descuento));
                    row.iva.setText(Formats.pct(l.porcentajeIva));
                    row.productoId = l.productoId;
                    row.tipoIvaId = l.tipoIvaId;
                }
                if (orig.lineas.isEmpty()) addLinea(null);
                if (orig.irpfPorcentaje > 0) etIrpf.setText(Formats.pct(orig.irpfPorcentaje));
            } else {
                addLinea(null);
            }
        } else {
            addLinea(null);
        }
        recalcular();
    }

    // ------------------------------------------------------------- clientes
    private void elegirCliente() {
        List<Cliente> clientes = data.listClientes("");
        if (clientes.isEmpty()) {
            Dialogs.error(this, "No hay clientes. Crea primero un cliente.");
            return;
        }
        View v = LayoutInflater.from(this).inflate(R.layout.dialog_lista, null);
        EditText filtro = v.findViewById(R.id.et_filtro);
        ListView listView = v.findViewById(R.id.list_view);
        List<Cliente> filtrados = new ArrayList<>(clientes);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_2,
                android.R.id.text1, labels(clientes));
        listView.setAdapter(adapter);
        AlertDialog dlg = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.elegir_cliente)
                .setView(v)
                .setNegativeButton(R.string.cancelar, null)
                .create();
        listView.setOnItemClickListener((parent, view, position, id) -> {
            Cliente c = filtrados.get(position);
            clienteId = c.id;
            cliente = c;
            lblCliente.setText(c.nombreMostrar() + (c.dniCif.isEmpty() ? "" : " · " + c.dniCif));
            recalcular();
            dlg.dismiss();
        });
        filtro.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) {
                filtrados.clear();
                filtrados.addAll(data.listClientes(s.toString()));
                adapter.clear();
                adapter.addAll(labels(filtrados));
                adapter.notifyDataSetChanged();
            }
        });
        dlg.show();
    }

    private List<String> labels(List<Cliente> clientes) {
        List<String> labels = new ArrayList<>();
        for (Cliente c : clientes) {
            String s = c.nombreMostrar();
            if (c.dniCif != null && !c.dniCif.trim().isEmpty()) s += " · " + c.dniCif.trim();
            labels.add(s);
        }
        return labels;
    }

    // ------------------------------------------------------------- productos
    private void elegirProducto() {
        List<Producto> productos = data.listProductos("");
        if (productos.isEmpty()) {
            Dialogs.error(this, "No hay productos. Crea primero un producto.");
            return;
        }
        View v = LayoutInflater.from(this).inflate(R.layout.dialog_lista, null);
        EditText filtro = v.findViewById(R.id.et_filtro);
        ListView listView = v.findViewById(R.id.list_view);
        List<Producto> filtrados = new ArrayList<>(productos);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_2,
                android.R.id.text1, prodLabels(productos));
        listView.setAdapter(adapter);
        AlertDialog dlg = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.anadir_desde_producto)
                .setView(v)
                .setNegativeButton(R.string.cancelar, null)
                .create();
        listView.setOnItemClickListener((parent, view, position, id) -> {
            addLinea(filtrados.get(position));
            dlg.dismiss();
        });
        filtro.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) {
                filtrados.clear();
                filtrados.addAll(data.listProductos(s.toString()));
                adapter.clear();
                adapter.addAll(prodLabels(filtrados));
                adapter.notifyDataSetChanged();
            }
        });
        dlg.show();
    }

    private List<String> prodLabels(List<Producto> productos) {
        List<String> labels = new ArrayList<>();
        for (Producto p : productos) {
            String s = p.nombre;
            if (p.referencia != null && !p.referencia.trim().isEmpty()) s += " (" + p.referencia.trim() + ")";
            s += " · " + Formats.money(p.importeBase) + " · IVA " + Formats.pct(p.porcentajeIva) + "%";
            labels.add(s);
        }
        return labels;
    }

    // ------------------------------------------------------------- líneas
    private void addLinea(Producto p) {
        View root = LayoutInflater.from(this).inflate(R.layout.item_linea_edit, linesContainer, false);
        LineRow row = new LineRow();
        row.root = root;
        row.concepto = root.findViewById(R.id.et_concepto);
        row.cantidad = root.findViewById(R.id.et_cantidad);
        row.precio = root.findViewById(R.id.et_precio);
        row.dto = root.findViewById(R.id.et_dto);
        row.iva = root.findViewById(R.id.et_iva);

        if (p != null) {
            row.productoId = p.id;
            row.tipoIvaId = p.tipoIvaId;
            row.concepto.setText(p.nombre);
            row.precio.setText(Formats.moneyPlain(p.importeBase));
            row.iva.setText(Formats.pct(p.porcentajeIva));
        }

        ImageButton del = root.findViewById(R.id.btn_del);
        del.setOnClickListener(v -> {
            if (filas.size() <= 1) {
                Dialogs.toast(this, "Debe haber al menos una línea.");
                return;
            }
            filas.remove(row);
            linesContainer.removeView(root);
            recalcular();
        });

        TextWatcher w = simpleWatcher(this::recalcular);
        row.concepto.addTextChangedListener(w);
        row.cantidad.addTextChangedListener(w);
        row.precio.addTextChangedListener(w);
        row.dto.addTextChangedListener(w);
        row.iva.addTextChangedListener(w);

        filas.add(row);
        linesContainer.addView(root);
        recalcular();
    }

    private TextWatcher simpleWatcher(Runnable action) {
        return new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) { action.run(); }
        };
    }

    private boolean recargoActivo() {
        Empresa e = data.getEmpresa();
        boolean emp = e.recargoEquivalenciaEnabled == 1;
        boolean cli = cliente != null && cliente.recargoEquivalencia == 1;
        return emp || cli;
    }

    private Factura construir() {
        Factura f = new Factura();
        for (LineRow row : filas) {
            String concepto = txt(row.concepto);
            String cantidadTxt = txt(row.cantidad);
            double cantidad = cantidadTxt.isEmpty() ? 1.0 : Formats.parse(cantidadTxt);
            double precio = Formats.parse(txt(row.precio));
            double dto = Formats.parse(txt(row.dto));
            double iva = Formats.parse(txt(row.iva));
            if (concepto.isEmpty() && precio == 0) continue;
            LineaFactura l = new LineaFactura();
            l.concepto = concepto.isEmpty() ? "(Sin concepto)" : concepto;
            l.cantidad = cantidad;
            l.importeBase = precio;
            l.descuento = dto;
            l.porcentajeIva = iva;
            l.productoId = row.productoId;
            l.tipoIvaId = row.tipoIvaId != null ? row.tipoIvaId : tipoIvaIdPara(iva);
            l.porcentajeRecargo = recargoActivo() ? data.recargoParaIva(iva) : 0.0;
            l.recalcular();
            f.lineas.add(l);
        }
        f.irpfPorcentaje = Formats.parse(txt(etIrpf));
        if (rectOriginalId > 0) {
            f.serie = "R";
            f.facturaOriginalId = rectOriginalId;
            f.motivoRectificacion = rectMotivo;
            f.tipoRectificativa = rectCodigo;
            f.metodoRectificativa = rectMetodo;
        }
        f.recalcularTotales();
        return f;
    }

    private Long tipoIvaIdPara(double pct) {
        for (TipoIva t : tiposIva) {
            if (Math.abs(t.porcentaje - pct) < 0.01) return t.id;
        }
        return null;
    }

    /** Total factura (base + IVA), como en el escritorio. */
    private double totalActual() {
        return construir().totalFactura;
    }

    private void recalcular() {
        Factura f = construir();
        lblBase.setText(Formats.money(f.baseImponible));
        lblIva.setText(Formats.money(f.totalIva));
        lblTotal.setText(Formats.money(f.totalFactura));
        if (f.recargoImporte > 0) {
            rowRecargo.setVisibility(View.VISIBLE);
            lblRecargo.setText(Formats.money(f.recargoImporte));
        } else {
            rowRecargo.setVisibility(View.GONE);
        }
        if (f.irpfPorcentaje > 0) {
            rowIrpf.setVisibility(View.VISIBLE);
            lblIrpf.setText("-" + Formats.money(f.irpfImporte));
        } else {
            rowIrpf.setVisibility(View.GONE);
        }
        lblPagar.setText(Formats.money(f.totalAPagar));
    }

    // ------------------------------------------------------------- emitir
    private void emitir() {
        if (clienteId <= 0) {
            Dialogs.error(this, getString(R.string.falta_cliente));
            return;
        }
        Factura f = construir();
        if (f.lineas.isEmpty()) {
            Dialogs.error(this, getString(R.string.falta_lineas));
            return;
        }
        String fecha = txt(etFecha);
        if (fecha.isEmpty()) fecha = Formats.today();
        f.fechaEmision = fecha;

        // cobro inicial
        int pos = spCobro.getSelectedItemPosition();
        String forma = spForma.getSelectedItem() == null ? "Transferencia" : spForma.getSelectedItem().toString();
        if (pos == 2) {
            Cobro co = new Cobro();
            co.fechaCobro = Formats.today();
            co.importe = Factura.round2(f.totalFactura);
            co.formaPago = forma;
            f.cobros.add(co);
        } else if (pos == 1) {
            double imp = Formats.parse(txt(etImporteCobro));
            if (imp <= 0 || imp > f.totalFactura + 0.001) {
                Dialogs.error(this, getString(R.string.importe_invalido));
                return;
            }
            Cobro co = new Cobro();
            co.fechaCobro = txt(etFechaCobro).isEmpty() ? Formats.today() : txt(etFechaCobro);
            co.importe = imp;
            co.formaPago = forma;
            f.cobros.add(co);
        }

        final Factura factura = f;
        String nombre = cliente == null ? "" : cliente.nombreMostrar();
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.emitir_titulo)
                .setMessage("Vas a emitir una factura a " + nombre + " por "
                        + Formats.money(f.totalFactura) + ". ¿Es correcto?")
                .setPositiveButton("Emitir", (d, w) -> doEmitir(factura))
                .setNegativeButton(R.string.cancelar, null)
                .show();
    }

    private void doEmitir(Factura f) {
        try {
            // Misma regla que el escritorio: el pendiente se calcula sobre el total factura.
            Factura emitida = data.emitir(f, clienteId);

            // QR
            File qrFile = null;
            Bitmap bmp = QrService.bitmap(emitida.qrPayload, 512);
            if (bmp != null) {
                File yearDir = Storage.facturasYearDir(this,
                        Integer.parseInt(emitida.fechaEmision.substring(0, 4)));
                qrFile = new File(yearDir, emitida.numero + ".png");
                try (FileOutputStream out = new FileOutputStream(qrFile)) {
                    bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
                }
            }

            // PDF
            Empresa emp = data.getEmpresa();
            Cliente cli = cliente != null ? cliente : data.getCliente(clienteId);
            emitida.lineas = f.lineas;
            emitida.desgloseIva = f.desgloseIva;
            emitida.irpfPorcentaje = f.irpfPorcentaje;
            emitida.irpfImporte = f.irpfImporte;
            emitida.totalAPagar = f.totalAPagar;
            emitida.recargoImporte = f.recargoImporte;
            emitida.cobros = f.cobros;
            File yearDir = Storage.facturasYearDir(this,
                    Integer.parseInt(emitida.fechaEmision.substring(0, 4)));
            File pdf = new File(yearDir, emitida.numero + ".pdf");
            PdfService.generar(pdf, emitida, emp, cli, qrFile);
            data.updatePdfPath(emitida.id, pdf.getAbsolutePath());

            new MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.factura_emitida)
                    .setMessage(emitida.numero + "\n" + Formats.money(emitida.totalFactura))
                    .setPositiveButton(R.string.ver_pdf, (d, w) -> Dialogs.openPdf(this, pdf))
                    .setNeutralButton(R.string.compartir_pdf, (d, w) ->
                            Dialogs.shareFile(this, pdf, "application/pdf", getString(R.string.compartir_pdf)))
                    .setNegativeButton(R.string.cerrar, (d, w) -> finish())
                    .show();
            resetForm();
        } catch (Exception ex) {
            Dialogs.error(this, "No se pudo emitir la factura: " + ex.getMessage());
        }
    }

    private void resetForm() {
        clienteId = 0;
        cliente = null;
        lblCliente.setText("Ningún cliente seleccionado");
        linesContainer.removeAllViews();
        filas.clear();
        addLinea(null);
        etIrpf.setText("0");
        spCobro.setSelection(0);
        etFecha.setText(Formats.today());
        recalcular();
    }

    private String txt(EditText e) {
        return e.getText() == null ? "" : e.getText().toString().trim();
    }
}
