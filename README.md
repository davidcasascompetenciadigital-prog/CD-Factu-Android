# CD Factu · Android

Port nativo a Android (Java + SQLite) de **CD Factu**, el programa de facturación
para autónomos y micropymes con Verifactu integrado. Esta es la **versión 0.0.2**, que añade comprobación de actualizaciones
automáticas desde GitHub (descarga e instalación integradas). La v0.0.1 fue
**probada en dispositivo Android real y funcionando correctamente**.


![Captura de CD Factu en Android](screenshots/cdfactu-android.jpg)

## Características

- Empresa (datos fiscales, logotipo, modo Verifactu, recargo de equivalencia).
- Clientes y productos con tipos de IVA configurables.
- Emisión de facturas con numeración `AAAA-000001`, encadenamiento de hash
  SHA-256, QR Verifactu y PDF A4.
- Cobros parciales/totales y anulación con registro rectificativo.
- Copias de seguridad, restauración de bases de datos del escritorio y
  exportación CSV de registros de facturación.

## Compilar

Requiere JDK 17 y Android SDK (API 34). Con el toolchain del proyecto:

```bash
export JAVA_HOME=/home/houses/.jdks/temurin-17
export ANDROID_HOME=/home/houses/Android/Sdk
/home/houses/.gradle-dist/gradle-8.7/bin/gradle assembleDebug assembleRelease
```

Salidas: `app/build/outputs/apk/debug/` y `app/build/outputs/apk/release/`.

Para el APK firmado (release):

1. Copia `keystore.properties.example` a `keystore.properties`.
2. Genera un keystore:
   ```bash
   keytool -genkeypair -v -keystore cdfactu-release.jks -alias cdfactu \
     -keyalg RSA -keysize 2048 -validity 10000
   ```
3. Rellena `keystore.properties` con la ruta y las contraseñas.
4. Ejecuta `assembleRelease`.

> No subas nunca `cdfactu-release.jks` ni `keystore.properties` al repositorio.

## Instalar

```bash
adb install -r app/build/outputs/apk/release/app-release.apk
```

O copia el APK al teléfono y ábrelo permitiendo "instalar apps desconocidas".

## Datos

- Base de datos: `facturas.db` en el almacenamiento interno de la app.
- PDFs y QR: `Android/data/com.cdfactu.app/files/Facturas/<año>/`.
- Copias: `Android/data/com.cdfactu.app/files/Backup_Facturas/`.
- Exportaciones CSV: `Android/data/com.cdfactu.app/files/Exportaciones/`.

Las copias `.db` de la versión de escritorio se pueden restaurar desde
**Copias de seguridad → Restaurar**; al abrir la base restaurada se añaden
automáticamente las columnas que falten.

## Estado

Versión `0.0.2`, con comprobación de actualizaciones automáticas desde GitHub.
La v0.0.1 fue **probada en dispositivo Android real y funcionando correctamente**.

Más detalles en `LEEME-ANDROID.md`.
