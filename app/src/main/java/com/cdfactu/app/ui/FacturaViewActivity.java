package com.cdfactu.app.ui;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import com.cdfactu.app.R;
import com.cdfactu.app.data.Data;
import com.cdfactu.app.model.Cliente;
import com.cdfactu.app.model.Cobro;
import com.cdfactu.app.model.Empresa;
import com.cdfactu.app.model.Factura;
import com.cdfactu.app.model.LineaFactura;
import com.cdfactu.app.service.PdfService;
import com.cdfactu.app.service.QrService;
import com.cdfactu.app.util.Dialogs;
import com.cdfactu.app.util.Formats;
import com.cdfactu.app.util.Storage;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.io.File;
import java.util.Map;

public class FacturaViewActivity extends BaseActivity {

    private Data data;
    private long facturaId;
    private Factura factura;

    private TextView lblNumero, lblEstado, lblFecha, lblCliente, lblBase, lblIva, lblTotal,
            lblRecargo, lblIrpf, lblPagar, lblPendiente, lblHash;
    private LinearLayout rowRecargo, rowIrpf, linesContainer, cobrosContainer;
    private ImageView imgQr;
    private View btnCobro, btnAnular, btnRectificar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_factura_view);
        data = new Data(this);
        facturaId = getIntent().getLongExtra("factura_id", 0);

        lblNumero = findViewById(R.id.lbl_numero);
        lblEstado = findViewById(R.id.lbl_estado);
        lblFecha = findViewById(R.id.lbl_fecha);
        lblCliente = findViewById(R.id.lbl_cliente);
        lblBase = findViewById(R.id.lbl_base);
        lblIva = findViewById(R.id.lbl_iva);
        lblTotal = findViewById(R.id.lbl_total);
        lblRecargo = findViewById(R.id.lbl_recargo);
        lblIrpf = findViewById(R.id.lbl_irpf);
        lblPagar = findViewById(R.id.lbl_pagar);
        lblPendiente = findViewById(R.id.lbl_pendiente);
        lblHash = findViewById(R.id.lbl_hash);
        rowRecargo = findViewById(R.id.row_recargo);
        rowIrpf = findViewById(R.id.row_irpf);
        linesContainer = findViewById(R.id.lines_container);
        cobrosContainer = findViewById(R.id.cobros_container);
        imgQr = findViewById(R.id.img_qr);
        btnCobro = findViewById(R.id.btn_cobro);
        btnAnular = findViewById(R.id.btn_anular);
        btnRectificar = findViewById(R.id.btn_rectificar);

        findViewById(R.id.btn_pdf).setOnClickListener(v -> verPdf());
        findViewById(R.id.btn_share).setOnClickListener(v -> compartirPdf());
        btnCobro.setOnClickListener(v -> dialogoCobro());
        btnAnular.setOnClickListener(v -> anular());
        btnRectificar.setOnClickListener(v -> dialogoRectificar());
    }

    @Override
    protected void onResume() {
        super.onResume();
        cargar();
    }

    private void cargar() {
        factura = data.getFactura(facturaId);
        if (factura == null) {
            finish();
            return;
        }
        setTitleBar(getString(R.string.factura_detalle) + " " + factura.numero);
        lblNumero.setText(factura.numero);
        lblFecha.setText("Fecha: " + Formats.human(factura.fechaEmision));
        lblCliente.setText(factura.clienteNombre);
        lblBase.setText(Formats.money(factura.baseImponible));
        lblIva.setText(Formats.money(factura.totalIva));
        lblTotal.setText(Formats.money(factura.totalFactura));
        if (factura.recargoImporte > 0) {
            rowRecargo.setVisibility(View.VISIBLE);
            lblRecargo.setText(Formats.money(factura.recargoImporte));
        } else {
            rowRecargo.setVisibility(View.GONE);
        }
        if (factura.irpfPorcentaje > 0) {
            rowIrpf.setVisibility(View.VISIBLE);
            lblIrpf.setText("-" + Formats.money(factura.irpfImporte));
            lblPagar.setText(Formats.money(factura.totalAPagar));
        } else {
            rowIrpf.setVisibility(View.GONE);
            lblPagar.setText(Formats.money(factura.totalFactura));
        }
        lblPendiente.setText("Pendiente: " + Formats.money(factura.pendiente));

        boolean anulada = "anulada".equals(factura.estado);
        String etiqueta;
        int color;
        if (anulada) {
            etiqueta = "Anulada";
            color = 0xFF9E9E9E;
        } else if ("rectificada".equals(factura.estado)) {
            etiqueta = "Rectificada";
            color = 0xFF1565C0;
        } else if (factura.facturaOriginalId != null && factura.facturaOriginalId > 0) {
            etiqueta = "Rectificativa";
            color = 0xFF6A1B9A;
        } else if ("pagada".equals(factura.estadoCobro)) {
            etiqueta = "Pagada";
            color = 0xFF2E7D32;
        } else if ("parcial".equals(factura.estadoCobro)) {
            etiqueta = "Parcial";
            color = 0xFFF9A825;
        } else {
            etiqueta = "Pendiente";
            color = 0xFFC62828;
        }
        lblEstado.setText(etiqueta);
        if (lblEstado.getBackground() instanceof GradientDrawable) {
            ((GradientDrawable) lblEstado.getBackground().mutate()).setColor(color);
        }
        btnCobro.setVisibility(anulada ? View.GONE : View.VISIBLE);
        btnAnular.setVisibility(anulada ? View.GONE : View.VISIBLE);
        btnRectificar.setVisibility(anulada ? View.GONE : View.VISIBLE);
        btnRectificar.setEnabled(!anulada && !"rectificada".equals(factura.estado));
        if ("rectificada".equals(factura.estado)) {
            btnRectificar.setVisibility(View.GONE);
        }

        linesContainer.removeAllViews();
        LayoutInflater inf = LayoutInflater.from(this);
        for (LineaFactura l : factura.lineas) {
            View row = inf.inflate(android.R.layout.simple_list_item_2, linesContainer, false);
            TextView t1 = row.findViewById(android.R.id.text1);
            TextView t2 = row.findViewById(android.R.id.text2);
            t1.setText(l.concepto);
            t1.setTextColor(0xFF212121);
            String detalle = Formats.money(l.cantidad == 1 ? l.importeBase : l.importeBase)
                    + " × " + Formats.pct(l.cantidad)
                    + " · IVA " + Formats.pct(l.porcentajeIva) + "%";
            if (l.descuento > 0) detalle += " · Dto. " + Formats.pct(l.descuento) + "%";
            t2.setText(detalle + "  →  " + Formats.money(l.totalLinea));
            t2.setTextColor(0xFF757575);
            linesContainer.addView(row);
        }
        if (factura.lineas.isEmpty()) {
            TextView tv = new TextView(this);
            tv.setText("Sin líneas.");
            tv.setTextColor(0xFF757575);
            linesContainer.addView(tv);
        }

        cobrosContainer.removeAllViews();
        if (factura.cobros.isEmpty()) {
            TextView tv = new TextView(this);
            tv.setText("Sin cobros registrados.");
            tv.setTextColor(0xFF757575);
            tv.setPadding(0, 4, 0, 4);
            cobrosContainer.addView(tv);
        } else {
            for (Cobro c : factura.cobros) {
                View row = inf.inflate(android.R.layout.simple_list_item_2, cobrosContainer, false);
                TextView t1 = row.findViewById(android.R.id.text1);
                TextView t2 = row.findViewById(android.R.id.text2);
                t1.setText(Formats.human(c.fechaCobro) + " · " + Formats.money(c.importe));
                t1.setTextColor(0xFF212121);
                t2.setText(c.formaPago + (c.nota == null || c.nota.isEmpty() ? "" : " · " + c.nota));
                t2.setTextColor(0xFF757575);
                cobrosContainer.addView(row);
            }
        }

        if (factura.qrPayload != null && !factura.qrPayload.isEmpty()) {
            Bitmap bmp = QrService.bitmap(factura.qrPayload, 400);
            imgQr.setImageBitmap(bmp);
            imgQr.setVisibility(bmp == null ? View.GONE : View.VISIBLE);
        } else {
            imgQr.setVisibility(View.GONE);
        }
        lblHash.setText(factura.hashRegistro == null ? "" : "Hash: " + factura.hashRegistro);
        if (factura.facturaOriginalId != null && factura.facturaOriginalId > 0) {
            String ref = "Rectificativa de la factura Nº " + (factura.facturaOriginalNumero != null ? factura.facturaOriginalNumero : factura.facturaOriginalId);
            lblHash.setText(lblHash.getText() + "\n" + ref);
        } else if ("rectificada".equals(factura.estado)) {
            String rectNum = data.getRectificativaNumero(factura.id);
            if (rectNum != null) lblHash.setText(lblHash.getText() + "\nRectificada por la factura Nº " + rectNum);
        }
    }

    private File pdfFile() {
        if (factura == null) return null;
        if (factura.pdfPath != null && !factura.pdfPath.isEmpty()) {
            File f = new File(factura.pdfPath);
            if (f.exists()) return f;
        }
        return new File(Storage.facturasYearDir(this, year(factura)), factura.numero + ".pdf");
    }

    private int year(Factura f) {
        try {
            return Integer.parseInt(f.fechaEmision.substring(0, 4));
        } catch (Exception e) {
            return 2026;
        }
    }

    private void verPdf() {
        File pdf = asegurarPdf();
        if (pdf != null) Dialogs.openPdf(this, pdf);
    }

    private void compartirPdf() {
        File pdf = asegurarPdf();
        if (pdf != null) Dialogs.shareFile(this, pdf, "application/pdf", getString(R.string.compartir_pdf));
    }

    private File asegurarPdf() {
        File pdf = pdfFile();
        if (pdf != null && pdf.exists()) return pdf;
        try {
            Empresa e = data.getEmpresa();
            Cliente c = data.getCliente(factura.clienteId);
            File qr = new File(Storage.facturasYearDir(this, year(factura)), factura.numero + ".png");
            if (!qr.exists()) {
                Bitmap bmp = QrService.bitmap(factura.qrPayload, 512);
                if (bmp != null) {
                    try (java.io.FileOutputStream out = new java.io.FileOutputStream(qr)) {
                        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
                    }
                }
            }
            PdfService.generar(pdf, factura, e, c, qr);
            data.updatePdfPath(factura.id, pdf.getAbsolutePath());
            return pdf;
        } catch (Exception ex) {
            Dialogs.error(this, "No se pudo generar el PDF: " + ex.getMessage());
            return null;
        }
    }

    private void dialogoCobro() {
        if (factura == null || factura.pendiente <= 0.001) {
            Dialogs.info(this, "Esta factura no tiene importe pendiente.");
            return;
        }
        View v = LayoutInflater.from(this).inflate(R.layout.dialog_cobro, null);
        EditText etImporte = v.findViewById(R.id.et_importe);
        EditText etFecha = v.findViewById(R.id.et_fecha);
        EditText etNota = v.findViewById(R.id.et_nota);
        Spinner spForma = v.findViewById(R.id.sp_forma);
        etImporte.setText(Formats.moneyPlain(factura.pendiente));
        etFecha.setText(Formats.today());
        etFecha.setOnClickListener(x -> Dialogs.pickDate(this, etFecha));

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.registrar_cobro)
                .setView(v)
                .setPositiveButton(R.string.guardar, (d, w) -> {
                    double imp = Formats.parse(etImporte.getText().toString());
                    if (imp <= 0) {
                        Dialogs.error(this, getString(R.string.importe_invalido));
                        return;
                    }
                    String forma = spForma.getSelectedItem() == null ? "Transferencia" : spForma.getSelectedItem().toString();
                    int res = data.registrarCobro(factura.id, etFecha.getText().toString(), imp, forma,
                            etNota.getText().toString().trim());
                    if (res == Data.COBRO_OK) {
                        Dialogs.toast(this, getString(R.string.cobro_registrado));
                        cargar();
                    } else if (res == Data.COBRO_MAYOR) {
                        Dialogs.error(this, getString(R.string.importe_mayor_pendiente));
                    } else {
                        Dialogs.error(this, "No se pudo registrar el cobro.");
                    }
                })
                .setNegativeButton(R.string.cancelar, null)
                .show();
    }

    private void dialogoRectificar() {
        if (factura == null || !"emitida".equals(factura.estado)) {
            Dialogs.error(this, "Solo se pueden rectificar facturas emitidas.");
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle("Motivos legales de rectificación (VeriFactu)")
                .setMessage("R1 - Error fundado en derecho o causas del art. 80 LIVA (descuentos posteriores, devoluciones, IVA mal aplicado, etc.).\n"
                        + "R2 - Cliente en concurso de acreedores.\n"
                        + "R3 - Crédito incobrable (tras plazos y reclamación legales).\n"
                        + "R4 - Resto de casos (datos no monetarios erróneos, otras causas).\n"
                        + "R5 - Rectificación de una factura simplificada (ticket).\n\n"
                        + "Método: por sustitución (S) reemplaza la original completa; por diferencias (I) solo registra el ajuste.")
                .setPositiveButton("Continuar", (d, w) -> dialogoRectificarCodigo())
                .setNegativeButton(R.string.cancelar, null)
                .show();
    }

    private void dialogoRectificarCodigo() {
        final String[] codigos = {
                "R1 - Error fundado en derecho / art. 80 LIVA",
                "R2 - Concurso de acreedores",
                "R3 - Crédito incobrable",
                "R4 - Resto de casos",
                "R5 - Rectificativa de factura simplificada"
        };
        final String[] codVals = {"R1", "R2", "R3", "R4", "R5"};
        new MaterialAlertDialogBuilder(this)
                .setTitle("Tipo de rectificativa")
                .setItems(codigos, (d, which) -> {
                    final String codigo = codVals[which];
                    new MaterialAlertDialogBuilder(this)
                            .setTitle("Método de rectificación")
                            .setItems(new String[]{"Por sustitución (S)", "Por diferencias (I)"}, (d2, which2) -> {
                                final String metodo = (which2 == 0) ? "S" : "I";
                                EditText et = new EditText(this);
                                et.setHint("Motivo de la rectificación");
                                new MaterialAlertDialogBuilder(this)
                                        .setTitle("Motivo")
                                        .setView(et)
                                        .setPositiveButton("Continuar", (d3, w3) -> {
                                            String motivo = et.getText() == null ? "" : et.getText().toString().trim();
                                            if (motivo.isEmpty()) motivo = "Rectificación";
                                            Intent i = new Intent(this, EmitirActivity.class);
                                            i.putExtra("rect_original_id", factura.id);
                                            i.putExtra("rect_codigo", codigo);
                                            i.putExtra("rect_metodo", metodo);
                                            i.putExtra("rect_motivo", motivo);
                                            startActivity(i);
                                        })
                                        .setNegativeButton(R.string.cancelar, null)
                                        .show();
                            })
                            .setNegativeButton(R.string.cancelar, null)
                            .show();
                })
                .setNegativeButton(R.string.cancelar, null)
                .show();
    }

    private void anular() {
        Dialogs.confirm(this, getString(R.string.confirmar_anular), () -> {
            if (data.anular(facturaId)) {
                Dialogs.toast(this, getString(R.string.factura_anulada));
                cargar();
            } else {
                Dialogs.error(this, "No se pudo anular la factura.");
            }
        });
    }
}
