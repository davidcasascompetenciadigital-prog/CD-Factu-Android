package com.cdfactu.app.service;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;

import com.cdfactu.app.model.Cliente;
import com.cdfactu.app.model.Cobro;
import com.cdfactu.app.model.Empresa;
import com.cdfactu.app.model.Factura;
import com.cdfactu.app.model.LineaFactura;
import com.cdfactu.app.util.Formats;

import java.io.File;
import java.io.FileOutputStream;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Genera la factura en PDF (A4) con PdfDocument. */
public final class PdfService {

    private static final int PW = 595;
    private static final int PH = 842;
    private static final int M = 42;

    private PdfService() {}

    public static File generar(File destino, Factura f, Empresa e, Cliente c, File qrFile) {
        PdfDocument doc = new PdfDocument();
        try {
            Builder b = new Builder(doc, f, e, c, qrFile);
            b.render();
            File parent = destino.getParentFile();
            if (parent != null && !parent.exists()) parent.mkdirs();
            FileOutputStream out = new FileOutputStream(destino);
            doc.writeTo(out);
            out.close();
        } catch (Exception ex) {
            throw new RuntimeException("No se pudo generar el PDF", ex);
        } finally {
            doc.close();
        }
        return destino;
    }

    private static final class Builder {
        private final PdfDocument doc;
        private final Factura f;
        private final Empresa e;
        private final Cliente c;
        private final File qrFile;

        private PdfDocument.Page page;
        private Canvas canvas;
        private int pageNumber = 1;
        private float y;

        private final Paint pText = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint pBold = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint pTitle = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint pSection = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint pSmall = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint pCell = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint pTotal = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint pFillHeader = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint pFillTotals = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint pGrid = new Paint(Paint.ANTI_ALIAS_FLAG);

        Builder(PdfDocument doc, Factura f, Empresa e, Cliente c, File qrFile) {
            this.doc = doc;
            this.f = f;
            this.e = e;
            this.c = c;
            this.qrFile = qrFile;

            pText.setColor(Color.BLACK);
            pText.setTextSize(10f);

            pBold.setColor(Color.BLACK);
            pBold.setTextSize(10f);
            pBold.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));

            pTitle.setColor(Color.BLACK);
            pTitle.setTextSize(17f);
            pTitle.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));

            pSection.setColor(Color.BLACK);
            pSection.setTextSize(10.5f);
            pSection.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));

            pSmall.setColor(Color.DKGRAY);
            pSmall.setTextSize(8.5f);

            pCell.setColor(Color.BLACK);
            pCell.setTextSize(9f);

            pTotal.setColor(Color.parseColor("#1B5E20"));
            pTotal.setTextSize(13f);
            pTotal.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));

            pFillHeader.setColor(Color.parseColor("#EEEEEE"));
            pFillHeader.setStyle(Paint.Style.FILL);

            pFillTotals.setColor(Color.parseColor("#E8F5E9"));
            pFillTotals.setStyle(Paint.Style.FILL);

            pGrid.setColor(Color.parseColor("#BDBDBD"));
            pGrid.setStrokeWidth(0.6f);
            pGrid.setStyle(Paint.Style.STROKE);
        }

        void render() {
            startPage();
            drawEmpresa();
            drawFacturaCabecera();
            drawRectificativa();
            drawCliente();
            drawLineas();
            drawDesgloseYtotales();
            drawCobros();
            drawRegistroMercantil();
            drawQr();
            finishPage();
        }

        private void startPage() {
            page = doc.startPage(new PdfDocument.PageInfo.Builder(PW, PH, pageNumber++).create());
            canvas = page.getCanvas();
            y = M;
        }

        private void finishPage() {
            if (page != null) {
                doc.finishPage(page);
                page = null;
            }
        }

        private void ensure(float need) {
            if (y + need > PH - M - 10) {
                finishPage();
                startPage();
            }
        }

        private float lh(Paint p) {
            return -p.ascent() + p.descent();
        }

        private void text(String s, Paint p, float x, float top) {
            canvas.drawText(s == null ? "" : s, x, top - p.ascent(), p);
        }

        private void textRight(String s, Paint p, float right, float top) {
            if (s == null) s = "";
            canvas.drawText(s, right - p.measureText(s), top - p.ascent(), p);
        }

        private float paragraph(String s, Paint p, float x, float top, float maxW) {
            if (s == null || s.trim().isEmpty()) return top;
            String[] words = s.trim().split("\\s+");
            StringBuilder line = new StringBuilder();
            float yy = top;
            for (String w : words) {
                String test = line.length() == 0 ? w : line + " " + w;
                if (p.measureText(test) > maxW && line.length() > 0) {
                    text(line.toString(), p, x, yy);
                    yy += lh(p) + 2;
                    line = new StringBuilder(w);
                } else {
                    line = new StringBuilder(test);
                }
            }
            if (line.length() > 0) {
                text(line.toString(), p, x, yy);
                yy += lh(p) + 2;
            }
            return yy;
        }

        private String fit(String s, Paint p, float maxW) {
            if (s == null) return "";
            if (p.measureText(s) <= maxW) return s;
            String ell = "…";
            int i = s.length();
            while (i > 0 && p.measureText(s.substring(0, i) + ell) > maxW) i--;
            return s.substring(0, Math.max(0, i)) + ell;
        }

        private void drawEmpresa() {
            if (e.logoPath != null && !e.logoPath.isEmpty()) {
                Bitmap bmp = decode(e.logoPath);
                if (bmp != null) {
                    float maxW = 110f, maxH = 52f;
                    float scale = Math.min(maxW / bmp.getWidth(), maxH / bmp.getHeight());
                    float w = bmp.getWidth() * scale, h = bmp.getHeight() * scale;
                    RectF dst = new RectF(M, y, M + w, y + h);
                    canvas.drawBitmap(bmp, null, dst, new Paint(Paint.FILTER_BITMAP_FLAG));
                    y += h + 6;
                }
            }
            text(safe(e.nombre), pTitle, M, y);
            y += lh(pTitle) + 2;
            text("NIF: " + safe(e.nif), pText, M, y);
            y += lh(pText) + 1;
            y = paragraph(join(e.direccion, join(e.cp, e.ciudad)), pText, M, y, PW - 2 * M);
            if (!safe(e.comunidadAutonoma).isEmpty() || !safe(e.pais).isEmpty()) {
                y = paragraph(join(e.comunidadAutonoma, e.pais), pText, M, y, PW - 2 * M);
            }
            y += 10;
        }

        private void drawFacturaCabecera() {
            text("FACTURA Nº " + safe(f.numero), pTitle, M, y);
            y += lh(pTitle) + 2;
            text("Fecha: " + Formats.human(f.fechaEmision), pText, M, y);
            y += lh(pText) + 6;
        }

        private void drawRectificativa() {
            if (f.facturaOriginalId == null || f.facturaOriginalId <= 0) return;
            ensure(40);
            text("FACTURA RECTIFICATIVA", pSection, M, y);
            y += lh(pSection) + 2;
            if (f.tipoRectificativa != null) {
                text("Tipo: " + f.tipoRectificativa + (f.metodoRectificativa != null ? " - Método: " + (f.metodoRectificativa.equals("S") ? "sustitución" : "diferencias") : ""), pText, M, y);
                y += lh(pText) + 1;
            }
            if (f.facturaOriginalNumero != null) {
                text("Rectifica a la factura Nº " + f.facturaOriginalNumero
                        + (f.facturaOriginalFecha != null ? " de fecha " + Formats.human(f.facturaOriginalFecha) : ""), pText, M, y);
                y += lh(pText) + 1;
            }
            if (f.motivoRectificacion != null && !f.motivoRectificacion.isEmpty()) {
                y = paragraph("Motivo: " + f.motivoRectificacion, pText, M, y, PW - 2 * M);
            }
            y += 6;
        }

        private void drawCliente() {
            text("Cliente:", pBold, M, y);
            y += lh(pBold) + 2;
            text(c == null ? "" : c.nombreMostrar(), pText, M, y);
            y += lh(pText) + 1;
            text("NIF/CIF: " + (c == null ? "" : safe(c.dniCif)), pText, M, y);
            y += lh(pText) + 1;
            if (c != null) {
                y = paragraph(join(c.direccion, join(c.cp, c.ciudad)), pText, M, y, PW - 2 * M);
            }
            y += 8;
        }

        private void drawLineas() {
            float[] bx = {M, M + 210, M + 255, M + 330, M + 380, M + 425, M + 511};
            ensure(40);
            drawTableHeader(bx);
            for (LineaFactura l : f.lineas) {
                if (y + 18 > PH - M - 40) {
                    finishPage();
                    startPage();
                    drawTableHeader(bx);
                }
                float top = y + 3;
                text(fit(l.concepto, pCell, bx[1] - bx[0] - 6), pCell, bx[0] + 3, top);
                textRight(fmtQty(l.cantidad), pCell, bx[2] - 3, top);
                textRight(Formats.money(l.importeBase), pCell, bx[3] - 3, top);
                textRight(fmtPct(l.descuento), pCell, bx[4] - 3, top);
                textRight(fmtPct(l.porcentajeIva), pCell, bx[5] - 3, top);
                textRight(Formats.money(l.totalLinea), pCell, bx[6] - 3, top);
                y += 18;
                canvas.drawLine(bx[0], y, bx[6], y, pGrid);
            }
            y += 8;
        }

        private void drawTableHeader(float[] bx) {
            canvas.drawRect(bx[0], y, bx[6], y + 20, pFillHeader);
            float top = y + 4;
            text("Concepto", pBold, bx[0] + 3, top);
            text("Cant.", pBold, bx[1] + 3, top);
            text("Precio", pBold, bx[2] + 3, top);
            text("Dto.%", pBold, bx[3] + 3, top);
            text("IVA%", pBold, bx[4] + 3, top);
            text("Total", pBold, bx[5] + 3, top);
            y += 20;
            for (float x : bx) canvas.drawLine(x, y - 20, x, y, pGrid);
            canvas.drawLine(bx[0], y, bx[6], y, pGrid);
        }

        private void drawDesgloseYtotales() {
            ensure(150);
            text("Desglose de IVA", pSection, M, y);
            y += lh(pSection) + 2;
            for (Map.Entry<Double, double[]> en : f.desgloseIva.entrySet()) {
                double pct = en.getKey();
                double base = en.getValue()[0];
                double cuota = en.getValue()[1];
                text("IVA " + fmtPct(pct) + ": base " + Formats.money(base) + " + cuota " + Formats.money(cuota), pText, M, y);
                y += lh(pText) + 1;
            }
            y += 8;

            double totalDescuento = 0.0;
            for (LineaFactura l : f.lineas) {
                totalDescuento += l.cantidad * l.importeBase * (l.descuento / 100.0);
            }

            float boxH = 74;
            if (f.recargoImporte > 0) boxH += 14;
            if (f.irpfPorcentaje > 0) boxH += 14;
            ensure(boxH + 10);
            RectF box = new RectF(M, y, PW - M, y + boxH);
            canvas.drawRoundRect(box, 8, 8, pFillTotals);
            float ty = y + 8;
            row("Base imponible total", Formats.money(f.baseImponible), ty);
            ty += 15;
            row("Total descuento", Formats.money(totalDescuento), ty);
            ty += 15;
            row("Total factura", Formats.money(f.totalFactura), ty);
            ty += 17;
            if (f.recargoImporte > 0) {
                row("Recargo de equivalencia", Formats.money(f.recargoImporte), ty);
                ty += 14;
            }
            if (f.irpfPorcentaje > 0) {
                row("Retención IRPF (" + fmtPct(f.irpfPorcentaje) + "%)", "-" + Formats.money(f.irpfImporte), ty);
                ty += 14;
                text("TOTAL A PAGAR: " + Formats.money(f.totalAPagar), pTotal, M + 8, ty);
                ty += lh(pTotal) + 2;
            } else {
                text("TOTAL FACTURA: " + Formats.money(f.totalFactura), pTotal, M + 8, ty);
                ty += lh(pTotal) + 2;
            }
            y += Math.max(boxH, ty - y) + 10;
        }

        private void row(String label, String value, float top) {
            text(label, pText, M + 8, top);
            textRight(value, pBold, PW - M - 8, top);
        }

        private void drawCobros() {
            ensure(70);
            text("Cobros", pSection, M, y);
            y += lh(pSection) + 2;
            String estado = "no_cobrada".equals(f.estadoCobro) ? "Pendiente"
                    : ("pagada".equals(f.estadoCobro) ? "Pagada" : ("parcial".equals(f.estadoCobro) ? "Parcial" : safe(f.estadoCobro)));
            text("Estado de cobro: " + estado, pText, M, y);
            y += lh(pText) + 1;
            text("Pendiente de cobro: " + Formats.money(f.pendiente), pText, M, y);
            y += lh(pText) + 3;
            if (f.cobros.isEmpty()) {
                text("Sin cobros registrados.", pSmall, M, y);
                y += lh(pSmall) + 2;
            } else {
                text("Fecha", pBold, M, y);
                text("Importe", pBold, M + 90, y);
                text("Forma de pago", pBold, M + 180, y);
                y += lh(pBold) + 1;
                for (Cobro co : f.cobros) {
                    if (y + 14 > PH - M - 30) {
                        finishPage();
                        startPage();
                    }
                    text(Formats.human(co.fechaCobro), pSmall, M, y);
                    text(Formats.money(co.importe), pSmall, M + 90, y);
                    text(safe(co.formaPago), pSmall, M + 180, y);
                    y += lh(pSmall) + 1;
                }
            }
            y += 8;
        }

        private void drawRegistroMercantil() {
            if (e.registroMercantil != null && !e.registroMercantil.trim().isEmpty()) {
                ensure(20);
                text("Registro Mercantil: " + e.registroMercantil, pSmall, M, y);
                y += lh(pSmall) + 4;
            }
        }

        private void drawQr() {
            if (qrFile == null || !qrFile.exists()) return;
            Bitmap bmp = decode(qrFile.getAbsolutePath());
            if (bmp == null) return;
            ensure(110);
            RectF dst = new RectF(M, y, M + 88, y + 88);
            canvas.drawBitmap(bmp, null, dst, new Paint(Paint.FILTER_BITMAP_FLAG));
            y += 92;
            text("Código de verificación (Verifactu)", pSmall, M, y);
            y += lh(pSmall) + 2;
        }

        private Bitmap decode(String path) {
            try {
                return BitmapFactory.decodeFile(path);
            } catch (Exception ex) {
                return null;
            }
        }

        private static String safe(String s) {
            return s == null ? "" : s;
        }

        private static String join(String a, String b) {
            String x = safe(a).trim();
            String yy = safe(b).trim();
            if (x.isEmpty()) return yy;
            if (yy.isEmpty()) return x;
            return x + ", " + yy;
        }

        private static String fmtQty(double v) {
            if (v == Math.rint(v)) return String.format(Locale.US, "%.0f", v);
            String s = String.format(Locale.US, "%.4f", v);
            s = s.replaceAll("0+$", "");
            if (s.endsWith(".")) s = s.substring(0, s.length() - 1);
            return s;
        }

        private static String fmtPct(double v) {
            if (v == Math.rint(v)) return String.format(Locale.US, "%.0f", v);
            String s = String.format(Locale.US, "%.4f", v);
            s = s.replaceAll("0+$", "");
            if (s.endsWith(".")) s = s.substring(0, s.length() - 1);
            return s;
        }
    }
}
