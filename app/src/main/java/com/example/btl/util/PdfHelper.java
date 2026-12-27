package com.example.btl.util;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import com.example.btl.data.entity.Contract;
import com.example.btl.data.entity.Invoice;

import java.io.File;
import java.io.FileOutputStream;

/**
 * Xuất Hợp đồng thuê phòng và Hóa đơn thanh toán ra file PDF bằng Android PdfDocument.
 */
public class PdfHelper {

    public static void exportAndOpenContractPdf(Context context, Contract contract) {
        PdfDocument doc = new PdfDocument();
        PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(595, 842, 1).create();
        PdfDocument.Page page = doc.startPage(pageInfo);
        Canvas canvas = page.getCanvas();

        Paint titlePaint = new Paint();
        titlePaint.setColor(Color.BLACK);
        titlePaint.setTextSize(18f);
        titlePaint.setFakeBoldText(true);

        Paint textPaint = new Paint();
        textPaint.setColor(Color.DKGRAY);
        textPaint.setTextSize(13f);

        int x = 40;
        int y = 55;
        canvas.drawText("CỘNG HÒA XÃ HỘI CHỦ NGHĨA VIỆT NAM", 120, y, titlePaint);
        y += 26;
        canvas.drawText("HỢP ĐỒNG THUÊ PHÒNG TRỌ", 170, y, titlePaint);
        y += 36;

        String statusLabel = Contract.STATUS_ACTIVE.equals(contract.status) ? "Đang hiệu lực" : "Đã thanh lý";
        String[] lines = {
                "Mã hợp đồng: HD-" + contract.id + " (" + statusLabel + ")",
                "Phòng thuê: " + contract.roomName,
                "Khách thuê (Bên B): " + contract.tenantName,
                "Số điện thoại: " + contract.tenantPhone,
                "Người ở ghép: " + (contract.roommates == null || contract.roommates.isEmpty() ? "Không" : contract.roommates),
                "Biển số xe: " + (contract.licensePlate == null || contract.licensePlate.isEmpty() ? "Không" : contract.licensePlate),
                "Thời hạn thuê: Từ " + contract.startDate + " đến " + contract.endDate,
                "Giá thuê hàng tháng: " + FormatUtils.money(contract.rentPrice),
                "Tiền đặt cọc: " + FormatUtils.money(contract.deposit),
                "Phí dịch vụ (Wifi, rác...): " + FormatUtils.money(contract.serviceFee),
                "",
                "Điều khoản cam kết:",
                "1. Bên B có trách nhiệm thanh toán tiền phòng đúng hạn hàng tháng.",
                "2. Giữ gìn tài sản chung và tuân thủ nội quy khu trọ.",
                "3. Báo trước ít nhất 30 ngày nếu muốn chấm dứt hợp đồng trước hạn."
        };

        for (String line : lines) {
            canvas.drawText(line, x, y, textPaint);
            y += 24;
        }

        y += 20;
        canvas.drawText("Chữ ký điện tử xác nhận:", x, y, titlePaint);
        y += 15;

        if (contract.signaturePath != null && !contract.signaturePath.isEmpty()) {
            Bitmap sig = BitmapFactory.decodeFile(contract.signaturePath);
            if (sig != null) {
                Bitmap scaled = Bitmap.createScaledBitmap(sig, 220, 100, true);
                canvas.drawBitmap(scaled, x, y, null);
                if (scaled != sig) scaled.recycle();
                sig.recycle();
            }
        } else {
            canvas.drawText("(Đã xác nhận trên ứng dụng Quản Lý Phòng Trọ)", x, y + 25, textPaint);
        }

        doc.finishPage(page);
        saveAndOpenPdf(context, doc, "HopDong_" + sanitizeFileName(contract.roomName) + "_" + contract.id + ".pdf");
    }

    public static void exportAndOpenInvoicePdf(Context context, Invoice invoice) {
        PdfDocument doc = new PdfDocument();
        PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(595, 842, 1).create();
        PdfDocument.Page page = doc.startPage(pageInfo);
        Canvas canvas = page.getCanvas();

        Paint titlePaint = new Paint();
        titlePaint.setColor(Color.BLACK);
        titlePaint.setTextSize(18f);
        titlePaint.setFakeBoldText(true);

        Paint textPaint = new Paint();
        textPaint.setColor(Color.DKGRAY);
        textPaint.setTextSize(13f);

        int x = 40;
        int y = 60;
        canvas.drawText("HÓA ĐƠN TIỀN PHÒNG TRỌ", 175, y, titlePaint);
        y += 35;

        int eUsed = invoice.electricNew - invoice.electricOld;
        int wUsed = invoice.waterNew - invoice.waterOld;

        String[] lines = {
                "Mã hóa đơn: INV-" + invoice.id,
                "Phòng: " + invoice.roomName + "   |   Kỳ thu: Tháng " + invoice.month,
                "Trạng thái: " + (Invoice.STATUS_PAID.equals(invoice.status) ? "ĐÃ THANH TOÁN" : "CHƯA THANH TOÁN"),
                "------------------------------------------------------------",
                "1. Tiền phòng: " + FormatUtils.money(invoice.roomFee),
                "2. Tiền điện (" + invoice.electricOld + " -> " + invoice.electricNew + " = " + eUsed + " kWh): " + FormatUtils.money(invoice.electricFee),
                "3. Tiền nước (" + invoice.waterOld + " -> " + invoice.waterNew + " = " + wUsed + " m3): " + FormatUtils.money(invoice.waterFee),
                "4. Phí dịch vụ: " + FormatUtils.money(invoice.serviceFee),
                "5. Phát sinh (+/-): " + FormatUtils.money(invoice.extraFee),
                "------------------------------------------------------------",
                "TỔNG CỘNG THANH TOÁN: " + FormatUtils.money(invoice.totalAmount),
                "",
                "Ngày lập: " + FormatUtils.dateTime(invoice.createdAt),
                "Cảm ơn quý khách đã thanh toán đúng hạn!"
        };

        for (String line : lines) {
            Paint p = line.startsWith("TỔNG CỘNG") ? titlePaint : textPaint;
            canvas.drawText(line, x, y, p);
            y += 26;
        }

        doc.finishPage(page);
        saveAndOpenPdf(context, doc, "HoaDon_" + sanitizeFileName(invoice.roomName) + "_" + invoice.id + ".pdf");
    }

    private static String sanitizeFileName(String raw) {
        if (raw == null || raw.trim().isEmpty()) return "Phong";
        return raw.trim().replaceAll("[^a-zA-Z0-9_-]", "_");
    }

    private static void saveAndOpenPdf(Context context, PdfDocument doc, String fileName) {
        try {
            File dir = new File(context.getFilesDir(), "pdfs");
            if (!dir.exists()) dir.mkdirs();
            File file = new File(dir, fileName);
            try (FileOutputStream fos = new FileOutputStream(file)) {
                doc.writeTo(fos);
            }
            doc.close();

            Uri uri = FileProvider.getUriForFile(context, context.getPackageName() + ".fileprovider", file);
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(uri, "application/pdf");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

            try {
                context.startActivity(Intent.createChooser(intent, "Mở file PDF"));
            } catch (Exception e) {
                Toast.makeText(context, "Đã lưu PDF tại: " + file.getName(), Toast.LENGTH_LONG).show();
            }
        } catch (Exception e) {
            doc.close();
            Toast.makeText(context, "Lỗi xuất PDF: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
}
