package com.cdfactu.app.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteConstraintException;
import android.database.sqlite.SQLiteDatabase;

import com.cdfactu.app.model.Cliente;
import com.cdfactu.app.model.Cobro;
import com.cdfactu.app.model.Empresa;
import com.cdfactu.app.model.Factura;
import com.cdfactu.app.model.LineaFactura;
import com.cdfactu.app.model.Producto;
import com.cdfactu.app.model.TipoIva;
import com.cdfactu.app.service.HashChain;
import com.cdfactu.app.util.Formats;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Repositorio de acceso a datos. Toda la lógica de negocio de facturación vive aquí. */
public class Data {

    public static final int COBRO_OK = 0;
    public static final int COBRO_MAYOR = 1;
    public static final int COBRO_ERROR = 2;

    private static final double[] RECARGO_PCTS = {21, 10, 4, 0};
    private static final double[] RECARGO_VALS = {5.2, 1.4, 0.5, 0.0};

    private final DbHelper helper;

    public Data(Context context) {
        this.helper = DbHelper.get(context);
    }

    private SQLiteDatabase db() {
        return helper.getWritableDatabase();
    }

    // ------------------------------------------------------------------ EMPRESA
    public Empresa getEmpresa() {
        Empresa e = new Empresa();
        Cursor c = db().query("empresa", null, "id=1", null, null, null, null);
        try {
            if (c.moveToFirst()) {
                e.nombre = str(c, "nombre");
                e.nif = str(c, "nif");
                e.direccion = str(c, "direccion");
                e.cp = str(c, "cp");
                e.ciudad = str(c, "ciudad");
                e.comunidadAutonoma = str(c, "comunidad_autonoma");
                e.pais = str(c, "pais");
                e.logoPath = str(c, "logo_path");
                e.verifactuMode = str(c, "verifactu_mode");
                if (e.verifactuMode.isEmpty()) e.verifactuMode = "prueba";
                e.verifactuEnabled = intv(c, "verifactu_enabled");
                e.registroMercantil = str(c, "registro_mercantil");
                e.notas = str(c, "notas");
                e.recargoEquivalenciaEnabled = intv(c, "recargo_equivalencia_enabled");
            }
        } finally {
            c.close();
        }
        return e;
    }

    public void saveEmpresa(Empresa e) {
        ContentValues v = new ContentValues();
        v.put("nombre", e.nombre);
        v.put("nif", e.nif);
        v.put("direccion", e.direccion);
        v.put("cp", e.cp);
        v.put("ciudad", e.ciudad);
        v.put("comunidad_autonoma", e.comunidadAutonoma);
        v.put("pais", e.pais);
        v.put("logo_path", e.logoPath);
        v.put("verifactu_mode", e.verifactuMode);
        v.put("verifactu_enabled", e.verifactuEnabled);
        v.put("registro_mercantil", e.registroMercantil);
        v.put("notas", e.notas);
        v.put("recargo_equivalencia_enabled", e.recargoEquivalenciaEnabled);
        v.put("actualizado_en", Formats.now());
        int rows = db().update("empresa", v, "id=1", null);
        if (rows == 0) {
            v.put("id", 1);
            v.put("creado_en", Formats.now());
            db().insert("empresa", null, v);
        }
        syncRecargoTipos(e.recargoEquivalenciaEnabled == 1);
    }

    private void syncRecargoTipos(boolean activo) {
        for (int i = 0; i < RECARGO_PCTS.length; i++) {
            ContentValues v = new ContentValues();
            v.put("recargo_porcentaje", activo ? RECARGO_VALS[i] : 0.0);
            db().update("tipos_iva", v, "abs(porcentaje-?)<0.001", new String[]{String.valueOf(RECARGO_PCTS[i])});
        }
    }

    public double recargoParaIva(double pct) {
        for (int i = 0; i < RECARGO_PCTS.length; i++) {
            if (Math.abs(RECARGO_PCTS[i] - pct) < 0.01) return RECARGO_VALS[i];
        }
        return 0.0;
    }

    public List<TipoIva> getTiposIva() {
        List<TipoIva> list = new ArrayList<>();
        Cursor c = db().query("tipos_iva", null, "activo=1", null, null, null, "orden, porcentaje");
        try {
            while (c.moveToNext()) {
                TipoIva t = new TipoIva();
                t.id = c.getLong(c.getColumnIndexOrThrow("id"));
                t.porcentaje = c.getDouble(c.getColumnIndexOrThrow("porcentaje"));
                t.descripcion = str(c, "descripcion");
                t.activo = intv(c, "activo");
                t.orden = intv(c, "orden");
                t.recargoPorcentaje = doublev(c, "recargo_porcentaje");
                list.add(t);
            }
        } finally {
            c.close();
        }
        return list;
    }

    // ------------------------------------------------------------------ CLIENTES
    public List<Cliente> listClientes(String query) {
        List<Cliente> list = new ArrayList<>();
        String sql = "SELECT * FROM clientes";
        List<String> args = new ArrayList<>();
        if (query != null && !query.trim().isEmpty()) {
            sql += " WHERE nombre LIKE ? OR apellidos LIKE ? OR empresa LIKE ? OR dni_cif LIKE ? OR email LIKE ?";
            String like = "%" + query.trim() + "%";
            for (int i = 0; i < 5; i++) args.add(like);
        }
        sql += " ORDER BY nombre COLLATE NOCASE, apellidos COLLATE NOCASE";
        Cursor c = db().rawQuery(sql, args.toArray(new String[0]));
        try {
            while (c.moveToNext()) list.add(mapCliente(c));
        } finally {
            c.close();
        }
        return list;
    }

    public Cliente getCliente(long id) {
        Cursor c = db().query("clientes", null, "id=?", new String[]{String.valueOf(id)}, null, null, null);
        try {
            if (c.moveToFirst()) return mapCliente(c);
        } finally {
            c.close();
        }
        return null;
    }

    public long saveCliente(Cliente cli) {
        ContentValues v = new ContentValues();
        v.put("nombre", cli.nombre);
        v.put("apellidos", cli.apellidos);
        v.put("empresa", cli.empresa);
        v.put("dni_cif", cli.dniCif);
        v.put("telefono", cli.telefono);
        v.put("telefono_movil", cli.telefonoMovil);
        v.put("email", cli.email);
        v.put("notas", cli.notas);
        v.put("direccion", cli.direccion);
        v.put("cp", cli.cp);
        v.put("ciudad", cli.ciudad);
        v.put("comunidad_autonoma", cli.comunidadAutonoma);
        v.put("pais", cli.pais);
        v.put("recargo_equivalencia", cli.recargoEquivalencia);
        v.put("actualizado_en", Formats.now());
        if (cli.id > 0) {
            db().update("clientes", v, "id=?", new String[]{String.valueOf(cli.id)});
            return cli.id;
        }
        v.put("creado_en", Formats.now());
        return db().insert("clientes", null, v);
    }

    public boolean deleteCliente(long id) {
        try {
            return db().delete("clientes", "id=?", new String[]{String.valueOf(id)}) > 0;
        } catch (SQLiteConstraintException e) {
            return false;
        }
    }

    private Cliente mapCliente(Cursor c) {
        Cliente cli = new Cliente();
        cli.id = c.getLong(c.getColumnIndexOrThrow("id"));
        cli.nombre = str(c, "nombre");
        cli.apellidos = str(c, "apellidos");
        cli.empresa = str(c, "empresa");
        cli.dniCif = str(c, "dni_cif");
        cli.telefono = str(c, "telefono");
        cli.telefonoMovil = str(c, "telefono_movil");
        cli.email = str(c, "email");
        cli.notas = str(c, "notas");
        cli.direccion = str(c, "direccion");
        cli.cp = str(c, "cp");
        cli.ciudad = str(c, "ciudad");
        cli.comunidadAutonoma = str(c, "comunidad_autonoma");
        cli.pais = str(c, "pais");
        cli.recargoEquivalencia = intv(c, "recargo_equivalencia");
        return cli;
    }

    // ------------------------------------------------------------------ PRODUCTOS
    public List<Producto> listProductos(String query) {
        List<Producto> list = new ArrayList<>();
        String sql = "SELECT p.*, t.porcentaje AS iva_pct FROM productos p "
                + "LEFT JOIN tipos_iva t ON p.tipo_iva_id = t.id";
        List<String> args = new ArrayList<>();
        if (query != null && !query.trim().isEmpty()) {
            sql += " WHERE p.nombre LIKE ? OR p.referencia LIKE ? OR p.codigo_barras LIKE ?";
            String like = "%" + query.trim() + "%";
            args.add(like);
            args.add(like);
            args.add(like);
        }
        sql += " ORDER BY p.nombre COLLATE NOCASE";
        Cursor c = db().rawQuery(sql, args.toArray(new String[0]));
        try {
            while (c.moveToNext()) list.add(mapProducto(c));
        } finally {
            c.close();
        }
        return list;
    }

    public Producto getProducto(long id) {
        Cursor c = db().rawQuery(
                "SELECT p.*, t.porcentaje AS iva_pct FROM productos p "
                        + "LEFT JOIN tipos_iva t ON p.tipo_iva_id=t.id WHERE p.id=?",
                new String[]{String.valueOf(id)});
        try {
            if (c.moveToFirst()) return mapProducto(c);
        } finally {
            c.close();
        }
        return null;
    }

    public long saveProducto(Producto p) {
        ContentValues v = new ContentValues();
        v.put("referencia", p.referencia);
        v.put("codigo_barras", p.codigoBarras);
        v.put("nombre", p.nombre);
        v.put("importe_base", p.importeBase);
        if (p.tipoIvaId != null) v.put("tipo_iva_id", p.tipoIvaId);
        else v.putNull("tipo_iva_id");
        v.put("activo", p.activo ? 1 : 0);
        if (p.id > 0) {
            db().update("productos", v, "id=?", new String[]{String.valueOf(p.id)});
            return p.id;
        }
        v.put("creado_en", Formats.now());
        return db().insert("productos", null, v);
    }

    public boolean deleteProducto(long id) {
        try {
            return db().delete("productos", "id=?", new String[]{String.valueOf(id)}) > 0;
        } catch (SQLiteConstraintException e) {
            return false;
        }
    }

    private Producto mapProducto(Cursor c) {
        Producto p = new Producto();
        p.id = c.getLong(c.getColumnIndexOrThrow("id"));
        p.referencia = str(c, "referencia");
        p.codigoBarras = str(c, "codigo_barras");
        p.nombre = str(c, "nombre");
        p.importeBase = doublev(c, "importe_base");
        int idxTipo = c.getColumnIndex("tipo_iva_id");
        if (idxTipo >= 0 && !c.isNull(idxTipo)) p.tipoIvaId = c.getLong(idxTipo);
        int idxPct = c.getColumnIndex("iva_pct");
        p.porcentajeIva = (idxPct >= 0 && !c.isNull(idxPct)) ? c.getDouble(idxPct) : 21.0;
        p.activo = intv(c, "activo") != 0;
        return p;
    }

    // ------------------------------------------------------------------ FACTURAS
    public List<Factura> listFacturas(String filtroEstado, String query) {
        List<Factura> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
                "SELECT f.*, c.nombre AS cli_nombre, c.apellidos AS cli_apellidos, c.empresa AS cli_empresa "
                        + "FROM facturas f JOIN clientes c ON f.cliente_id=c.id WHERE 1=1");
        List<String> args = new ArrayList<>();
        if (filtroEstado != null && !filtroEstado.isEmpty()) {
            if ("rectificativas".equals(filtroEstado)) {
                sql.append(" AND f.factura_original_id IS NOT NULL");
            } else if ("rectificadas".equals(filtroEstado)) {
                sql.append(" AND f.estado='rectificada'");
            } else {
                sql.append(" AND f.estado_cobro=?");
                args.add(filtroEstado);
            }
        }
        if (query != null && !query.trim().isEmpty()) {
            sql.append(" AND (f.numero LIKE ? OR c.nombre LIKE ? OR c.apellidos LIKE ? OR c.empresa LIKE ?)");
            String like = "%" + query.trim() + "%";
            for (int i = 0; i < 4; i++) args.add(like);
        }
        sql.append(" ORDER BY f.fecha_emision DESC, f.id DESC");
        Cursor c = db().rawQuery(sql.toString(), args.toArray(new String[0]));
        try {
            while (c.moveToNext()) {
                Factura f = mapFacturaBase(c);
                f.clienteNombre = nombreCliente(c);
                list.add(f);
            }
        } finally {
            c.close();
        }
        return list;
    }

    public Factura getFactura(long id) {
        Cursor c = db().rawQuery(
                "SELECT f.*, c.nombre AS cli_nombre, c.apellidos AS cli_apellidos, c.empresa AS cli_empresa "
                        + "FROM facturas f JOIN clientes c ON f.cliente_id=c.id WHERE f.id=?",
                new String[]{String.valueOf(id)});
        try {
            if (c.moveToFirst()) {
                Factura f = mapFacturaBase(c);
                f.clienteNombre = nombreCliente(c);
                f.lineas = getLineas(id);
                f.cobros = getCobros(id);
                f.desgloseIva = desgloseFromLineas(f.lineas);
                f.qrPayload = getQrPayload(id);
                if (f.facturaOriginalId != null && f.facturaOriginalId > 0) {
                    Factura orig = getFactura(f.facturaOriginalId);
                    if (orig != null) {
                        f.facturaOriginalNumero = orig.numero;
                        f.facturaOriginalFecha = orig.fechaEmision;
                    }
                }
                return f;
            }
        } finally {
            c.close();
        }
        return null;
    }

    private String getQrPayload(long facturaId) {
        Cursor c = db().query("registros_facturacion", new String[]{"qr_payload"},
                "factura_id=? AND tipo='alta'", new String[]{String.valueOf(facturaId)},
                null, null, "id DESC", "1");
        try {
            if (c.moveToFirst()) return str(c, "qr_payload");
        } finally {
            c.close();
        }
        Cursor c2 = db().query("registros_facturacion", new String[]{"qr_payload"},
                "factura_id=?", new String[]{String.valueOf(facturaId)}, null, null, "id DESC", "1");
        try {
            return c2.moveToFirst() ? str(c2, "qr_payload") : "";
        } finally {
            c2.close();
        }
    }

    public List<LineaFactura> getLineas(long facturaId) {
        List<LineaFactura> list = new ArrayList<>();
        Cursor c = db().query("lineas_factura", null, "factura_id=?",
                new String[]{String.valueOf(facturaId)}, null, null, "orden");
        try {
            while (c.moveToNext()) {
                LineaFactura l = new LineaFactura();
                l.id = c.getLong(c.getColumnIndexOrThrow("id"));
                l.facturaId = facturaId;
                l.orden = intv(c, "orden");
                int idxProd = c.getColumnIndex("producto_id");
                if (idxProd >= 0 && !c.isNull(idxProd)) l.productoId = c.getLong(idxProd);
                l.concepto = str(c, "concepto");
                l.cantidad = doublev(c, "cantidad");
                l.importeBase = doublev(c, "importe_base");
                int idxTipo = c.getColumnIndex("tipo_iva_id");
                if (idxTipo >= 0 && !c.isNull(idxTipo)) l.tipoIvaId = c.getLong(idxTipo);
                l.porcentajeIva = doublev(c, "porcentaje_iva");
                l.descuento = doublev(c, "descuento");
                l.porcentajeRecargo = doublev(c, "porcentaje_recargo");
                l.baseLinea = doublev(c, "base_linea");
                l.ivaLinea = doublev(c, "iva_linea");
                l.recargoLinea = doublev(c, "recargo_linea");
                l.totalLinea = doublev(c, "total_linea");
                list.add(l);
            }
        } finally {
            c.close();
        }
        return list;
    }

    public List<Cobro> getCobros(long facturaId) {
        List<Cobro> list = new ArrayList<>();
        Cursor c = db().query("cobros", null, "factura_id=?",
                new String[]{String.valueOf(facturaId)}, null, null, "fecha_cobro, id");
        try {
            while (c.moveToNext()) {
                Cobro co = new Cobro();
                co.id = c.getLong(c.getColumnIndexOrThrow("id"));
                co.facturaId = facturaId;
                co.fechaCobro = str(c, "fecha_cobro");
                co.importe = doublev(c, "importe");
                co.formaPago = str(c, "forma_pago");
                co.nota = str(c, "nota");
                list.add(co);
            }
        } finally {
            c.close();
        }
        return list;
    }

    public Map<Double, double[]> desgloseFromLineas(List<LineaFactura> lineas) {
        Map<Double, double[]> d = new LinkedHashMap<>();
        for (LineaFactura l : lineas) {
            double[] acc = d.get(l.porcentajeIva);
            if (acc == null) {
                acc = new double[]{0.0, 0.0};
                d.put(l.porcentajeIva, acc);
            }
            acc[0] = Factura.round2(acc[0] + l.baseLinea);
            acc[1] = Factura.round2(acc[1] + l.ivaLinea);
        }
        return d;
    }

    private Factura mapFacturaBase(Cursor c) {
        Factura f = new Factura();
        f.id = c.getLong(c.getColumnIndexOrThrow("id"));
        f.numero = str(c, "numero");
        f.serie = str(c, "serie");
        f.fechaEmision = str(c, "fecha_emision");
        f.clienteId = c.getLong(c.getColumnIndexOrThrow("cliente_id"));
        f.baseImponible = doublev(c, "base_imponible");
        f.totalIva = doublev(c, "total_iva");
        f.totalFactura = doublev(c, "total_factura");
        f.estado = str(c, "estado");
        f.estadoCobro = str(c, "estado_cobro");
        f.pendiente = doublev(c, "pendiente");
        f.pdfPath = str(c, "pdf_path");
        f.hashRegistro = str(c, "hash_registro");
        f.hashAnterior = c.isNull(c.getColumnIndexOrThrow("hash_anterior"))
                ? null : c.getString(c.getColumnIndexOrThrow("hash_anterior"));
        f.irpfPorcentaje = doublev(c, "irpf_porcentaje");
        f.irpfImporte = doublev(c, "irpf_importe");
        int idxTP = c.getColumnIndex("total_a_pagar");
        f.totalAPagar = (idxTP >= 0 && !c.isNull(idxTP)) ? c.getDouble(idxTP) : f.totalFactura - f.irpfImporte;
        f.recargoImporte = doublev(c, "recargo_importe");
        int idxOrig = c.getColumnIndex("factura_original_id");
        if (idxOrig >= 0 && !c.isNull(idxOrig)) f.facturaOriginalId = c.getLong(idxOrig);
        f.motivoRectificacion = str(c, "motivo_rectificacion");
        f.tipoRectificativa = str(c, "tipo_rectificativa");
        if (f.tipoRectificativa.isEmpty()) f.tipoRectificativa = null;
        f.metodoRectificativa = str(c, "metodo_rectificativa");
        if (f.metodoRectificativa.isEmpty()) f.metodoRectificativa = null;
        return f;
    }

    private String nombreCliente(Cursor c) {
        String empresa = str(c, "cli_empresa");
        if (!empresa.isEmpty()) return "Empresa: " + empresa;
        return (str(c, "cli_nombre") + " " + str(c, "cli_apellidos")).trim();
    }

    public int countFacturasYear(String year) {
        Cursor c = db().rawQuery("SELECT COUNT(*) FROM facturas WHERE substr(fecha_emision,1,4)=? AND (factura_original_id IS NULL OR factura_original_id=0)",
                new String[]{year});
        try {
            return c.moveToFirst() ? c.getInt(0) : 0;
        } finally {
            c.close();
        }
    }

    public int countRectificativasYear(String year) {
        Cursor c = db().rawQuery("SELECT COUNT(*) FROM facturas WHERE substr(fecha_emision,1,4)=? AND factura_original_id IS NOT NULL",
                new String[]{year});
        try {
            return c.moveToFirst() ? c.getInt(0) : 0;
        } finally {
            c.close();
        }
    }

    public String lastHash() {
        Cursor c = db().rawQuery("SELECT hash_registro FROM registros_facturacion ORDER BY id DESC LIMIT 1", null);
        try {
            return c.moveToFirst() ? c.getString(0) : null;
        } finally {
            c.close();
        }
    }

    /**
     * Emite la factura: asigna número, calcula hash encadenado y QR, y guarda
     * factura + líneas + desglose + registro de facturación en una transacción.
     * Debe llamarse después de f.recalcularTotales() y con f.cobros preparados.
     */
    public Factura emitir(Factura f, long clienteId) {
        Empresa emp = getEmpresa();
        Cliente cli = getCliente(clienteId);
        String fecha = (f.fechaEmision == null || f.fechaEmision.isEmpty()) ? Formats.today() : f.fechaEmision;
        String year = fecha.substring(0, 4);
        int seq;
        boolean esRect = (f.facturaOriginalId != null && f.facturaOriginalId > 0);
        if (esRect) {
            seq = countRectificativasYear(year) + 1;
            Factura orig = getFactura(f.facturaOriginalId);
            if (orig != null) {
                f.facturaOriginalNumero = orig.numero;
                f.facturaOriginalFecha = orig.fechaEmision;
            }
        } else {
            seq = countFacturasYear(year) + 1;
        }
        String numero = year + "-" + String.format(Locale.US, "%06d", seq);
        String hashAnterior = lastHash();
        String nifEmisor = emp.nif == null ? "" : emp.nif;
        String nifReceptor = (cli == null || cli.dniCif == null) ? "" : cli.dniCif;
        String hash = HashChain.hashRegistro(numero, fecha, nifEmisor, nifReceptor,
                f.baseImponible, f.totalFactura, hashAnterior);
        String qr = HashChain.qrPayloadUrl(numero, nifEmisor, fecha, f.totalFactura,
                emp.verifactuEnabled == 1);

        double pagado = 0.0;
        for (Cobro co : f.cobros) pagado += co.importe;
        double pendiente = Factura.round2(f.totalFactura - pagado);
        String estadoCobro;
        if (f.cobros.isEmpty()) estadoCobro = "no_cobrada";
        else if (pendiente <= 0.001) estadoCobro = "pagada";
        else estadoCobro = "parcial";
        if (pendiente < 0) pendiente = 0.0;

        SQLiteDatabase db = db();
        db.beginTransaction();
        try {
            ContentValues v = new ContentValues();
            v.put("numero", numero);
            v.put("serie", f.serie == null ? "A" : f.serie);
            v.put("fecha_emision", fecha);
            v.put("cliente_id", clienteId);
            v.put("base_imponible", f.baseImponible);
            v.put("total_iva", f.totalIva);
            v.put("total_factura", f.totalFactura);
            v.put("estado", "emitida");
            v.put("estado_cobro", estadoCobro);
            v.put("pendiente", pendiente);
            v.put("hash_registro", hash);
            if (hashAnterior != null) v.put("hash_anterior", hashAnterior);
            else v.putNull("hash_anterior");
            v.put("irpf_porcentaje", f.irpfPorcentaje);
            v.put("irpf_importe", f.irpfImporte);
            v.put("total_a_pagar", f.totalAPagar);
            v.put("recargo_importe", f.recargoImporte);
            if (f.facturaOriginalId != null && f.facturaOriginalId > 0) {
                v.put("factura_original_id", f.facturaOriginalId);
            }
            if (f.motivoRectificacion != null) v.put("motivo_rectificacion", f.motivoRectificacion);
            if (f.tipoRectificativa != null) v.put("tipo_rectificativa", f.tipoRectificativa);
            if (f.metodoRectificativa != null) v.put("metodo_rectificativa", f.metodoRectificativa);
            v.put("creado_en", Formats.now());
            long facturaId = db.insertOrThrow("facturas", null, v);

            for (int i = 0; i < f.lineas.size(); i++) {
                LineaFactura l = f.lineas.get(i);
                ContentValues lv = new ContentValues();
                lv.put("factura_id", facturaId);
                lv.put("orden", i);
                if (l.productoId != null) lv.put("producto_id", l.productoId);
                else lv.putNull("producto_id");
                lv.put("concepto", l.concepto);
                lv.put("cantidad", l.cantidad);
                lv.put("importe_base", l.importeBase);
                if (l.tipoIvaId != null) lv.put("tipo_iva_id", l.tipoIvaId);
                else lv.putNull("tipo_iva_id");
                lv.put("porcentaje_iva", l.porcentajeIva);
                lv.put("descuento", l.descuento);
                lv.put("porcentaje_recargo", l.porcentajeRecargo);
                lv.put("base_linea", l.baseLinea);
                lv.put("iva_linea", l.ivaLinea);
                lv.put("recargo_linea", l.recargoLinea);
                lv.put("total_linea", l.totalLinea);
                db.insertOrThrow("lineas_factura", null, lv);
            }

            for (Map.Entry<Double, double[]> e : f.desgloseIva.entrySet()) {
                ContentValues dv = new ContentValues();
                dv.put("factura_id", facturaId);
                Long tid = tipoIvaIdPara(e.getKey());
                if (tid != null) dv.put("tipo_iva_id", tid);
                else dv.putNull("tipo_iva_id");
                dv.put("porcentaje", e.getKey());
                dv.put("base", e.getValue()[0]);
                dv.put("cuota", e.getValue()[1]);
                db.insertOrThrow("desglose_iva_factura", null, dv);
            }

            ContentValues rv = new ContentValues();
            rv.put("factura_id", facturaId);
            String tipoRegistro = (f.facturaOriginalId != null && f.facturaOriginalId > 0)
                    ? "rectificacion" : "alta";
            rv.put("tipo", tipoRegistro);
            rv.put("numero_factura", numero);
            rv.put("fecha_emision", fecha);
            rv.put("nif_emisor", nifEmisor);
            rv.put("nif_receptor", nifReceptor);
            rv.put("base_imponible", f.baseImponible);
            rv.put("total_factura", f.totalFactura);
            rv.put("hash_registro", hash);
            if (hashAnterior != null) rv.put("hash_anterior", hashAnterior);
            else rv.putNull("hash_anterior");
            rv.put("fecha_generacion", Formats.now());
            rv.put("qr_payload", qr);
            db.insertOrThrow("registros_facturacion", null, rv);

            for (Cobro co : f.cobros) {
                ContentValues cv = new ContentValues();
                cv.put("factura_id", facturaId);
                cv.put("fecha_cobro", co.fechaCobro);
                cv.put("importe", co.importe);
                cv.put("forma_pago", co.formaPago);
                cv.put("nota", co.nota);
                cv.put("creado_en", Formats.now());
                db.insertOrThrow("cobros", null, cv);
            }

            if (f.facturaOriginalId != null && f.facturaOriginalId > 0) {
                ContentValues ov = new ContentValues();
                ov.put("estado", "rectificada");
                db.update("facturas", ov, "id=? AND estado='emitida'",
                        new String[]{String.valueOf(f.facturaOriginalId)});
            }

            db.setTransactionSuccessful();
            f.id = facturaId;
            f.numero = numero;
            f.fechaEmision = fecha;
            f.hashRegistro = hash;
            f.hashAnterior = hashAnterior;
            f.qrPayload = qr;
            f.estadoCobro = estadoCobro;
            f.pendiente = pendiente;
            return f;
        } finally {
            db.endTransaction();
        }
    }

    private Long tipoIvaIdPara(double pct) {
        Cursor c = db().rawQuery("SELECT id FROM tipos_iva WHERE abs(porcentaje-?)<0.001 LIMIT 1",
                new String[]{String.valueOf(pct)});
        try {
            return c.moveToFirst() ? c.getLong(0) : null;
        } finally {
            c.close();
        }
    }

    public void updatePdfPath(long facturaId, String path) {
        ContentValues v = new ContentValues();
        v.put("pdf_path", path);
        db().update("facturas", v, "id=?", new String[]{String.valueOf(facturaId)});
    }

    public int registrarCobro(long facturaId, String fecha, double importe, String formaPago, String nota) {
        if (importe <= 0) return COBRO_ERROR;
        Cursor c = db().query("facturas", new String[]{"pendiente"}, "id=?",
                new String[]{String.valueOf(facturaId)}, null, null, null);
        double pendiente;
        try {
            if (!c.moveToFirst()) return COBRO_ERROR;
            pendiente = c.getDouble(0);
        } finally {
            c.close();
        }
        if (importe > pendiente + 0.001) return COBRO_MAYOR;
        SQLiteDatabase db = db();
        db.beginTransaction();
        try {
            ContentValues cv = new ContentValues();
            cv.put("factura_id", facturaId);
            cv.put("fecha_cobro", (fecha == null || fecha.isEmpty()) ? Formats.today() : fecha);
            cv.put("importe", importe);
            cv.put("forma_pago", formaPago);
            cv.put("nota", nota);
            cv.put("creado_en", Formats.now());
            db.insertOrThrow("cobros", null, cv);

            double nuevoPend = Factura.round2(pendiente - importe);
            String estado = nuevoPend <= 0.001 ? "pagada" : "parcial";
            ContentValues u = new ContentValues();
            u.put("estado_cobro", estado);
            u.put("pendiente", Math.max(nuevoPend, 0));
            db.update("facturas", u, "id=?", new String[]{String.valueOf(facturaId)});
            db.setTransactionSuccessful();
            return COBRO_OK;
        } catch (Exception e) {
            return COBRO_ERROR;
        } finally {
            db.endTransaction();
        }
    }

    /** Anula la factura y genera el registro de anulación encadenado (como el escritorio). */
    public boolean anular(long facturaId) {
        Factura f = getFactura(facturaId);
        if (f == null || !"emitida".equals(f.estado)) return false;
        Empresa emp = getEmpresa();
        Cliente cli = getCliente(f.clienteId);
        String nifEmisor = emp.nif == null ? "" : emp.nif;
        String nifReceptor = (cli == null || cli.dniCif == null) ? "" : cli.dniCif;
        String numeroAnul = f.numero + "-ANUL";
        String hashAnterior = lastHash();
        String hash = HashChain.hashRegistro(numeroAnul, f.fechaEmision, nifEmisor, nifReceptor,
                f.baseImponible, f.totalFactura, hashAnterior);
        String qr = HashChain.qrPayloadUrl(numeroAnul, nifEmisor, f.fechaEmision, f.totalFactura, false);

        SQLiteDatabase db = db();
        db.beginTransaction();
        try {
            ContentValues v = new ContentValues();
            v.put("estado", "anulada");
            v.put("estado_cobro", "pagada");
            v.put("pendiente", 0.0);
            db.update("facturas", v, "id=?", new String[]{String.valueOf(facturaId)});

            ContentValues rv = new ContentValues();
            rv.put("factura_id", facturaId);
            rv.put("tipo", "anulacion");
            rv.put("numero_factura", numeroAnul);
            rv.put("fecha_emision", f.fechaEmision);
            rv.put("nif_emisor", nifEmisor);
            rv.put("nif_receptor", nifReceptor);
            rv.put("base_imponible", f.baseImponible);
            rv.put("total_factura", f.totalFactura);
            rv.put("hash_registro", hash);
            if (hashAnterior != null) rv.put("hash_anterior", hashAnterior);
            else rv.putNull("hash_anterior");
            rv.put("fecha_generacion", Formats.now());
            rv.put("qr_payload", qr);
            db.insertOrThrow("registros_facturacion", null, rv);

            db.setTransactionSuccessful();
            return true;
        } catch (Exception e) {
            return false;
        } finally {
            db.endTransaction();
        }
    }

    public String getRectificativaNumero(long originalId) {
        Cursor c = db().rawQuery("SELECT numero FROM facturas WHERE factura_original_id=? ORDER BY id DESC LIMIT 1",
                new String[]{String.valueOf(originalId)});
        try {
            return c.moveToFirst() ? str(c, "numero") : null;
        } finally {
            c.close();
        }
    }

    public double pendienteTotal() {
        Cursor c = db().rawQuery("SELECT COALESCE(SUM(pendiente),0) FROM facturas WHERE estado='emitida'", null);
        try {
            return c.moveToFirst() ? c.getDouble(0) : 0.0;
        } finally {
            c.close();
        }
    }

    // ------------------------------------------------------------------ HELPERS
    private static String str(Cursor c, String col) {
        int i = c.getColumnIndex(col);
        if (i < 0 || c.isNull(i)) return "";
        String s = c.getString(i);
        return s == null ? "" : s;
    }

    private static int intv(Cursor c, String col) {
        int i = c.getColumnIndex(col);
        return (i < 0 || c.isNull(i)) ? 0 : c.getInt(i);
    }

    private static double doublev(Cursor c, String col) {
        int i = c.getColumnIndex(col);
        return (i < 0 || c.isNull(i)) ? 0.0 : c.getDouble(i);
    }
}
