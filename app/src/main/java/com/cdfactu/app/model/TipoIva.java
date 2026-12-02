package com.cdfactu.app.model;

public class TipoIva {
    public long id = 0;
    public double porcentaje = 0.0;
    public String descripcion = "";
    public int activo = 1;
    public int orden = 0;
    public double recargoPorcentaje = 0.0;

    @Override
    public String toString() {
        if (descripcion == null || descripcion.isEmpty()) {
            return com.cdfactu.app.util.Formats.pct(porcentaje) + " %";
        }
        return com.cdfactu.app.util.Formats.pct(porcentaje) + " % · " + descripcion;
    }
}
