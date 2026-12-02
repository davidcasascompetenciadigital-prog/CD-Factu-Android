package com.cdfactu.app.model;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class Factura {
    public long id = 0;
    public String numero = "";
    public String serie = "A";
    public String fechaEmision = "";
    public long clienteId = 0;
    public Long contactoFactId = null;
    public String clienteNombre = "";
    public List<LineaFactura> lineas = new ArrayList<>();
    public double baseImponible = 0.0;
    public double totalIva = 0.0;
    public double totalFactura = 0.0;
    /** pct -> {base, cuota} */
    public Map<Double, double[]> desgloseIva = new LinkedHashMap<>();
    public String estado = "emitida";
    public String estadoCobro = "no_cobrada";
    public double pendiente = 0.0;
    public double irpfPorcentaje = 0.0;
    public double irpfImporte = 0.0;
    public double recargoImporte = 0.0;
    public double totalAPagar = 0.0;
    public List<Cobro> cobros = new ArrayList<>();
    public String pdfPath = "";
    public String hashRegistro = "";
    public String hashAnterior = null;
    public Long facturaOriginalId = null;
    public String motivoRectificacion = null;
    public String tipoRectificativa = null;   // R1..R5
    public String metodoRectificativa = null; // S / I
    public String facturaOriginalNumero = null;
    public String facturaOriginalFecha = null;
    // Campos transitorios (no persistidos directamente)
    public String qrPayload = "";

    public void recalcularTotales() {
        baseImponible = 0.0;
        totalIva = 0.0;
        recargoImporte = 0.0;
        for (LineaFactura l : lineas) {
            baseImponible += l.baseLinea;
            totalIva += l.ivaLinea;
            recargoImporte += l.recargoLinea;
        }
        baseImponible = round2(baseImponible);
        totalIva = round2(totalIva);
        recargoImporte = round2(recargoImporte);
        totalFactura = round2(baseImponible + totalIva);
        pendiente = totalFactura;
        irpfImporte = round2(baseImponible * (irpfPorcentaje / 100.0));
        totalAPagar = round2(totalFactura - irpfImporte);

        desgloseIva.clear();
        for (LineaFactura l : lineas) {
            double pct = l.porcentajeIva;
            double[] acc = desgloseIva.get(pct);
            if (acc == null) {
                acc = new double[]{0.0, 0.0};
                desgloseIva.put(pct, acc);
            }
            acc[0] = round2(acc[0] + l.baseLinea);
            acc[1] = round2(acc[1] + l.ivaLinea);
        }
    }

    public static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
