# CD Factu · Android

Aplicación Android nativa (Java + SQLite) que replica la facturación de CD Factu
de escritorio: empresa, clientes, productos, emisión de facturas con numeración
`AAAA-000001`, encadenamiento de hash, QR Verifactu, PDF A4, cobros y copias de
seguridad / exportación CSV.

## APK generados

| Archivo | Uso |
|---|---|
| `dist/CD-Factu-0.0.2-release.apk` | **Instalación normal** (firmado) |
| `dist/CD-Factu-0.0.2-debug.apk` | Pruebas / depuración |

- Paquete: `com.cdfactu.app`
- Versión: `0.0.2` (versionCode 1)
- Android mínimo: 7.0 (API 24) · objetivo: Android 14 (API 34)
- Firma release: APK Signature Scheme v2, alias `cdfactu`

### Instalar en el móvil

1. Copia `CD-Factu-0.0.2-release.apk` al teléfono.
2. Abre el archivo y permite "Instalar apps desconocidas" para el explorador.
3. Si ya había una versión anterior con otra firma, desinstálala primero.

También se puede instalar por cable:

```bash
adb install -r "dist/CD-Factu-0.0.2-release.apk"
```

## Compilar de nuevo

```bash
export JAVA_HOME=/home/houses/.jdks/temurin-17
export ANDROID_HOME=/home/houses/Android/Sdk
/home/houses/.gradle-dist/gradle-8.7/bin/gradle assembleDebug assembleRelease
```

Salidas: `app/build/outputs/apk/debug/` y `app/build/outputs/apk/release/`.

La firma release se lee de `keystore.properties` (incluido en esta carpeta):

```
storeFile=cdfactu-release.jks
storePassword=cdfactu2026
keyAlias=cdfactu
keyPassword=cdfactu2026
```

> Guarda `cdfactu-release.jks` y sus contraseñas: sin ellos no se podrán publicar
> actualizaciones que Android acepte sobre la misma app.

## Datos y archivos

- Base de datos SQLite: `facturas.db` en el almacenamiento interno de la app.
- PDFs y QR: `Android/data/com.cdfactu.app/files/Facturas/<año>/`.
- Copias: `Android/data/com.cdfactu.app/files/Backup_Facturas/`.
- Exportaciones CSV: `Android/data/com.cdfactu.app/files/Exportaciones/`.

Las copias `.db` de la versión de escritorio se pueden restaurar desde
**Copias de seguridad → Restaurar**. Al abrir la base restaurada se añaden
automáticamente las columnas que falten (`descuento`, recargo, IRPF, etc.).

## Reglas de negocio (idénticas al escritorio)

- Numeración por año: `AAAA-000001`, contando todas las facturas del año.
- Hash: SHA-256 del JSON canónico con claves ordenadas y base/total a 2 decimales.
- QR: `ValidarQR` si VERI*FACTU está activo; si no, `ValidarQRNoVerifactu`.
- Recargo de equivalencia: 21 % → 5,2 · 10 % → 1,4 · 4 % → 0,5 · 0 % → 0,0.
- Totales: `total_factura = base + IVA`; `total_a_pagar = total_factura − IRPF`.
- Cobros: pendiente = total − cobros; `pagada` si pendiente ≤ 0,001; si no, `parcial`.
- Anulación: registra un alta `-ANUL` encadenada y deja la factura como `anulada`.
- Las facturas y los registros de facturación no se pueden borrar (triggers SQLite).
