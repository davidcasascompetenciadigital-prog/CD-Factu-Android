package com.cdfactu.app.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/**
 * Esquema SQLite de CD Factu para Android.
 * Reproduce el esquema de la versión de escritorio más la columna "descuento"
 * en lineas_factura (necesaria para reimprimir PDFs sin perder el descuento).
 */
public class DbHelper extends SQLiteOpenHelper {

    public static final String DB_NAME = "facturas.db";
    public static final int DB_VERSION = 1;

    private static DbHelper instance;

    public static synchronized DbHelper get(Context context) {
        if (instance == null) {
            instance = new DbHelper(context.getApplicationContext());
        }
        return instance;
    }

    /** Cierra la instancia (necesario antes de restaurar una copia de seguridad). */
    public static synchronized void closeInstance() {
        if (instance != null) {
            try {
                instance.close();
            } catch (Exception ignored) {
            }
            instance = null;
        }
    }

    private DbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        for (String sql : SCHEMA) {
            db.execSQL(sql);
        }
        ensureColumns(db);
        seed(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Migraciones incrementales: asegura columnas añadidas en versiones posteriores.
        ensureColumns(db);
    }

    /**
     * Añade columnas que pueden faltar al restaurar una base de datos creada por
     * la versión de escritorio (que no usa user_version) o por versiones previas.
     */
    private void ensureColumns(SQLiteDatabase db) {
        ensureColumn(db, "lineas_factura", "descuento", "REAL DEFAULT 0");
        ensureColumn(db, "lineas_factura", "porcentaje_recargo", "REAL DEFAULT 0");
        ensureColumn(db, "lineas_factura", "recargo_linea", "REAL DEFAULT 0");
        ensureColumn(db, "facturas", "irpf_porcentaje", "REAL DEFAULT 0");
        ensureColumn(db, "facturas", "irpf_importe", "REAL DEFAULT 0");
        ensureColumn(db, "facturas", "total_a_pagar", "REAL");
        ensureColumn(db, "facturas", "recargo_importe", "REAL DEFAULT 0");
        ensureColumn(db, "facturas", "tipo_rectificativa", "TEXT");
        ensureColumn(db, "facturas", "metodo_rectificativa", "TEXT");
        ensureColumn(db, "empresa", "verifactu_mode", "TEXT DEFAULT 'prueba'");
        ensureColumn(db, "empresa", "verifactu_enabled", "INTEGER DEFAULT 0");
        ensureColumn(db, "empresa", "registro_mercantil", "TEXT");
        ensureColumn(db, "empresa", "notas", "TEXT");
        ensureColumn(db, "empresa", "recargo_equivalencia_enabled", "INTEGER DEFAULT 0");
        ensureColumn(db, "clientes", "telefono", "TEXT");
        ensureColumn(db, "clientes", "telefono_movil", "TEXT");
        ensureColumn(db, "clientes", "email", "TEXT");
        ensureColumn(db, "clientes", "notas", "TEXT");
        ensureColumn(db, "clientes", "recargo_equivalencia", "INTEGER DEFAULT 0");
        ensureColumn(db, "tipos_iva", "recargo_porcentaje", "REAL DEFAULT 0");
    }

    private void ensureColumn(SQLiteDatabase db, String table, String column, String definition) {
        boolean exists = false;
        android.database.Cursor c = db.rawQuery("PRAGMA table_info(" + table + ")", null);
        try {
            int nameIdx = c.getColumnIndex("name");
            while (c.moveToNext()) {
                if (column.equalsIgnoreCase(c.getString(nameIdx))) {
                    exists = true;
                    break;
                }
            }
        } finally {
            c.close();
        }
        if (!exists) {
            db.execSQL("ALTER TABLE " + table + " ADD COLUMN " + column + " " + definition);
        }
    }

    private void seed(SQLiteDatabase db) {
        long tipos = android.database.DatabaseUtils.queryNumEntries(db, "tipos_iva");
        if (tipos == 0) {
            insertTipo(db, 21, "IVA general", 1, 1.0);
            insertTipo(db, 10, "IVA reducido", 2, 2.0);
            insertTipo(db, 4, "IVA superreducido", 3, 3.0);
            insertTipo(db, 0, "Exento", 4, 4.0);
        }
        long empresa = android.database.DatabaseUtils.queryNumEntries(db, "empresa");
        if (empresa == 0) {
            ContentValues v = new ContentValues();
            v.put("id", 1);
            v.put("nombre", "");
            v.put("nif", "");
            v.put("direccion", "");
            v.put("cp", "");
            v.put("ciudad", "");
            v.put("comunidad_autonoma", "");
            v.put("pais", "España");
            v.put("verifactu_mode", "prueba");
            v.put("verifactu_enabled", 0);
            v.put("recargo_equivalencia_enabled", 0);
            v.put("creado_en", com.cdfactu.app.util.Formats.now());
            v.put("actualizado_en", com.cdfactu.app.util.Formats.now());
            db.insert("empresa", null, v);
        }
    }

    private void insertTipo(SQLiteDatabase db, double pct, String desc, int orden, double recargo) {
        ContentValues v = new ContentValues();
        v.put("porcentaje", pct);
        v.put("descripcion", desc);
        v.put("activo", 1);
        v.put("orden", orden);
        v.put("recargo_porcentaje", 0.0);
        db.insert("tipos_iva", null, v);
    }

    private static final String[] SCHEMA = new String[]{

            "CREATE TABLE IF NOT EXISTS empresa (" +
                    "id INTEGER PRIMARY KEY CHECK (id = 1)," +
                    "nombre TEXT NOT NULL," +
                    "nif TEXT NOT NULL," +
                    "direccion TEXT NOT NULL," +
                    "cp TEXT NOT NULL," +
                    "ciudad TEXT NOT NULL," +
                    "comunidad_autonoma TEXT NOT NULL," +
                    "pais TEXT NOT NULL DEFAULT 'España'," +
                    "logo_path TEXT," +
                    "verifactu_mode TEXT DEFAULT 'prueba'," +
                    "verifactu_cert_path TEXT," +
                    "verifactu_key_path TEXT," +
                    "verifactu_cert_password TEXT," +
                    "verifactu_enabled INTEGER DEFAULT 0," +
                    "registro_mercantil TEXT," +
                    "notas TEXT," +
                    "recargo_equivalencia_enabled INTEGER DEFAULT 0," +
                    "creado_en TEXT NOT NULL DEFAULT (datetime('now','localtime'))," +
                    "actualizado_en TEXT NOT NULL DEFAULT (datetime('now','localtime'))" +
                    ")",

            "CREATE TABLE IF NOT EXISTS tipos_iva (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "porcentaje REAL NOT NULL," +
                    "descripcion TEXT," +
                    "activo INTEGER NOT NULL DEFAULT 1," +
                    "orden INTEGER NOT NULL DEFAULT 0," +
                    "recargo_porcentaje REAL DEFAULT 0" +
                    ")",

            "CREATE TABLE IF NOT EXISTS clientes (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "nombre TEXT NOT NULL," +
                    "apellidos TEXT," +
                    "empresa TEXT," +
                    "dni_cif TEXT," +
                    "telefono TEXT," +
                    "telefono_movil TEXT," +
                    "email TEXT," +
                    "notas TEXT," +
                    "direccion TEXT," +
                    "cp TEXT," +
                    "ciudad TEXT," +
                    "comunidad_autonoma TEXT," +
                    "pais TEXT DEFAULT 'España'," +
                    "recargo_equivalencia INTEGER DEFAULT 0," +
                    "creado_en TEXT NOT NULL DEFAULT (datetime('now','localtime'))," +
                    "actualizado_en TEXT NOT NULL DEFAULT (datetime('now','localtime'))" +
                    ")",

            "CREATE TABLE IF NOT EXISTS contactos_cliente (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "cliente_id INTEGER NOT NULL REFERENCES clientes(id) ON DELETE CASCADE," +
                    "nombre TEXT NOT NULL," +
                    "telefono TEXT," +
                    "email TEXT," +
                    "tipo TEXT NOT NULL DEFAULT 'Facturación'" +
                    ")",

            "CREATE TABLE IF NOT EXISTS productos (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "referencia TEXT," +
                    "codigo_barras TEXT," +
                    "nombre TEXT NOT NULL," +
                    "importe_base REAL NOT NULL," +
                    "tipo_iva_id INTEGER REFERENCES tipos_iva(id)," +
                    "activo INTEGER NOT NULL DEFAULT 1," +
                    "creado_en TEXT NOT NULL DEFAULT (datetime('now','localtime'))" +
                    ")",

            "CREATE TABLE IF NOT EXISTS facturas (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "numero TEXT NOT NULL UNIQUE," +
                    "serie TEXT NOT NULL DEFAULT 'A'," +
                    "fecha_emision TEXT NOT NULL," +
                    "cliente_id INTEGER NOT NULL REFERENCES clientes(id)," +
                    "contacto_fact_id INTEGER REFERENCES contactos_cliente(id)," +
                    "base_imponible REAL NOT NULL," +
                    "total_iva REAL NOT NULL," +
                    "total_factura REAL NOT NULL," +
                    "estado TEXT NOT NULL DEFAULT 'emitida'," +
                    "estado_cobro TEXT NOT NULL DEFAULT 'no_cobrada'," +
                    "pendiente REAL NOT NULL," +
                    "pdf_path TEXT," +
                    "factura_original_id INTEGER REFERENCES facturas(id)," +
                    "motivo_rectificacion TEXT," +
                    "hash_registro TEXT NOT NULL," +
                    "hash_anterior TEXT," +
                    "irpf_porcentaje REAL DEFAULT 0," +
                    "irpf_importe REAL DEFAULT 0," +
                    "total_a_pagar REAL," +
                    "recargo_importe REAL DEFAULT 0," +
                    "creado_en TEXT NOT NULL DEFAULT (datetime('now','localtime'))" +
                    ")",

            "CREATE TABLE IF NOT EXISTS lineas_factura (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "factura_id INTEGER NOT NULL REFERENCES facturas(id) ON DELETE CASCADE," +
                    "orden INTEGER NOT NULL," +
                    "producto_id INTEGER REFERENCES productos(id)," +
                    "concepto TEXT NOT NULL," +
                    "cantidad REAL NOT NULL DEFAULT 1," +
                    "importe_base REAL NOT NULL," +
                    "tipo_iva_id INTEGER REFERENCES tipos_iva(id)," +
                    "porcentaje_iva REAL NOT NULL," +
                    "descuento REAL DEFAULT 0," +
                    "porcentaje_recargo REAL DEFAULT 0," +
                    "base_linea REAL NOT NULL," +
                    "iva_linea REAL NOT NULL," +
                    "recargo_linea REAL DEFAULT 0," +
                    "total_linea REAL NOT NULL" +
                    ")",

            "CREATE TABLE IF NOT EXISTS desglose_iva_factura (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "factura_id INTEGER NOT NULL REFERENCES facturas(id) ON DELETE CASCADE," +
                    "tipo_iva_id INTEGER REFERENCES tipos_iva(id)," +
                    "porcentaje REAL NOT NULL," +
                    "base REAL NOT NULL," +
                    "cuota REAL NOT NULL" +
                    ")",

            "CREATE TABLE IF NOT EXISTS cobros (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "factura_id INTEGER NOT NULL REFERENCES facturas(id)," +
                    "fecha_cobro TEXT NOT NULL," +
                    "importe REAL NOT NULL," +
                    "forma_pago TEXT NOT NULL," +
                    "nota TEXT," +
                    "creado_en TEXT NOT NULL DEFAULT (datetime('now','localtime'))" +
                    ")",

            "CREATE TABLE IF NOT EXISTS registros_facturacion (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "factura_id INTEGER NOT NULL REFERENCES facturas(id)," +
                    "tipo TEXT NOT NULL," +
                    "numero_factura TEXT NOT NULL," +
                    "fecha_emision TEXT NOT NULL," +
                    "nif_emisor TEXT NOT NULL," +
                    "nif_receptor TEXT," +
                    "base_imponible REAL NOT NULL," +
                    "total_factura REAL NOT NULL," +
                    "hash_registro TEXT NOT NULL," +
                    "hash_anterior TEXT," +
                    "fecha_generacion TEXT NOT NULL DEFAULT (datetime('now','localtime'))," +
                    "qr_payload TEXT NOT NULL" +
                    ")",

            "CREATE INDEX IF NOT EXISTS idx_facturas_fecha ON facturas(fecha_emision)",
            "CREATE INDEX IF NOT EXISTS idx_facturas_cliente ON facturas(cliente_id)",
            "CREATE INDEX IF NOT EXISTS idx_facturas_estado_cobro ON facturas(estado_cobro)",
            "CREATE INDEX IF NOT EXISTS idx_cobros_factura ON cobros(factura_id)",
            "CREATE INDEX IF NOT EXISTS idx_registros_factura ON registros_facturacion(factura_id)",

            "CREATE TRIGGER IF NOT EXISTS trg_registros_no_update BEFORE UPDATE ON registros_facturacion " +
                    "BEGIN SELECT RAISE(ABORT, 'Los registros de facturación no se pueden modificar'); END",
            "CREATE TRIGGER IF NOT EXISTS trg_registros_no_delete BEFORE DELETE ON registros_facturacion " +
                    "BEGIN SELECT RAISE(ABORT, 'Los registros de facturación no se pueden borrar'); END",
            "CREATE TRIGGER IF NOT EXISTS trg_facturas_no_delete BEFORE DELETE ON facturas " +
                    "BEGIN SELECT RAISE(ABORT, 'Las facturas no se pueden borrar'); END"
    };
}
