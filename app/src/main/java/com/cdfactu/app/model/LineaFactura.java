package com.cdfactu.app.model;

public class LineaFactura {
    public long id = 0;
    public long facturaId = 0;
    public int orden = 0;
    public Long productoId = null;
    public String concepto = "";
    public double cantidad = 1.0;
    public double importeBase = 0.0;      // unitario sin IVA
    public Long tipoIvaId = null;
    public double porcentajeIva = 21.0;
    public double descuento = 0.0;         // %
    public double porcentajeRecargo = 0.0; // %
    // calculados
    public double baseLinea = 0.0;
    public double ivaLinea = 0.0;
    public double recargoLinea = 0.0;
    public double totalLinea = 0.0;

    public void recalcular() {
        double base = cantidad * importeBase * (1.0 - (descuento / 100.0));
        baseLinea = round2(base);
        ivaLinea = round2(baseLinea * porcentajeIva / 100.0);
        recargoLinea = round2(baseLinea * porcentajeRecargo / 100.0);
        totalLinea = round2(baseLinea + ivaLinea + recargoLinea);
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
