package com.cdfactu.app.model;

public class Producto {
    public long id = 0;
    public String referencia = "";
    public String codigoBarras = "";
    public String nombre = "";
    public double importeBase = 0.0;
    public Long tipoIvaId = null;
    public double porcentajeIva = 21.0;
    public boolean activo = true;
}
