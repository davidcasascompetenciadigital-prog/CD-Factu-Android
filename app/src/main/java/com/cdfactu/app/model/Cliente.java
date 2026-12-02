package com.cdfactu.app.model;

public class Cliente {
    public long id = 0;
    public String nombre = "";
    public String apellidos = "";
    public String empresa = "";
    public String dniCif = "";
    public String telefono = "";
    public String telefonoMovil = "";
    public String email = "";
    public String direccion = "";
    public String cp = "";
    public String ciudad = "";
    public String comunidadAutonoma = "";
    public String pais = "España";
    public String notas = "";
    public int recargoEquivalencia = 0;

    public String nombreMostrar() {
        if (empresa != null && !empresa.trim().isEmpty()) {
            return "Empresa: " + empresa.trim();
        }
        String s = (nombre == null ? "" : nombre) + " " + (apellidos == null ? "" : apellidos);
        return s.trim();
    }
}
