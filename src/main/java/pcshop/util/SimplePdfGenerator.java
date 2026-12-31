package pcshop.util;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;

/**
 * Trình tạo file PDF 1.4 thuần Java (không phụ thuộc thư viện ngoài).
 * Hỗ trợ nhiều dòng văn bản, bảng báo giá, tiêu đề, chữ ký xác thực HMAC.
 */
public class SimplePdfGenerator {

    private SimplePdfGenerator() {
    }

    public static byte[] generateQuotePdf(String quoteCode,
                                          String createdAtStr,
                                          String expiresAtStr,
                                          String customerName,
                                          boolean compatible,
                                          int estimatedPowerW,
                                          int recommendedPsuW,
                                          double totalPrice,
                                          String verifyUrl,
                                          String hmacSignature,
                                          List<PdfLine> items) {
        StringBuilder content = new StringBuilder();

        // Header banner
        content.append("0.059 0.090 0.165 rg 36 742 523 64 re f\n");
        drawText(content, "F2", 18, 52, 778, "1 1 1 rg", "PCSHOP - BAO GIA CAU HINH PC");
        drawText(content, "F1", 10, 52, 758, "0.78 0.85 0.96 rg",
                "He thong linh kien may tinh & Build PC tu dong | Ma bao gia: " + ascii(quoteCode));

        // Meta block
        int y = 716;
        drawText(content, "F2", 10, 42, y, "0.06 0.09 0.16 rg", "Thong tin bao gia");
        y -= 16;
        drawText(content, "F1", 9.5, 42, y, "0.2 0.25 0.33 rg", "Khach hang: " + ascii(customerName));
        drawText(content, "F1", 9.5, 320, y, "0.2 0.25 0.33 rg", "Ngay lap: " + ascii(createdAtStr));
        y -= 15;
        drawText(content, "F1", 9.5, 42, y, "0.2 0.25 0.33 rg",
                "Trang thai tuong thich: " + (compatible ? "TUONG THICH (OK)" : "CAN KIEM TRA LAI"));
        drawText(content, "F1", 9.5, 320, y, "0.2 0.25 0.33 rg", "Hieu luc den: " + ascii(expiresAtStr));
        y -= 15;
        drawText(content, "F1", 9.5, 42, y, "0.2 0.25 0.33 rg",
                "Cong suat uoc tinh: " + estimatedPowerW + " W"
                        + (recommendedPsuW > 0 ? " (Khuyen nghi PSU >= " + recommendedPsuW + " W)" : ""));

        // Table header
        y -= 28;
        content.append("0.945 0.961 0.976 rg 36 ").append(y - 6).append(" 523 22 re f\n");
        drawText(content, "F2", 9, 44, y + 1, "0.12 0.16 0.23 rg", "LOAI");
        drawText(content, "F2", 9, 118, y + 1, "0.12 0.16 0.23 rg", "TEN LINH KIEN");
        drawText(content, "F2", 9, 395, y + 1, "0.12 0.16 0.23 rg", "SKU");
        drawText(content, "F2", 9, 480, y + 1, "0.12 0.16 0.23 rg", "DON GIA (VND)");

        y -= 22;
        for (PdfLine item : items) {
            if (y < 140) break; // keep single crisp A4 page
            String name = truncate(ascii(item.name()), 48);
            String type = truncate(ascii(item.type()), 12);
            String sku = truncate(ascii(item.sku()), 15);
            String price = String.format("%,d", Math.round(item.price()));

            drawText(content, "F1", 8.5, 44, y, "0.2 0.25 0.33 rg", type);
            drawText(content, "F1", 8.5, 118, y, "0.06 0.09 0.16 rg", name);
            drawText(content, "F1", 8, 395, y, "0.35 0.42 0.50 rg", sku);
            drawText(content, "F1", 8.5, 480, y, "0.06 0.09 0.16 rg", price);

            content.append("0.88 0.91 0.94 RG 0.5 w 36 ").append(y - 7).append(" m 559 ").append(y - 7).append(" l S\n");
            y -= 20;
        }

        // Total row
        y -= 10;
        content.append("0.937 0.965 1.0 rg 36 ").append(y - 10).append(" 523 28 re f\n");
        drawText(content, "F2", 11, 44, y, "0.06 0.09 0.16 rg", "TONG GIA THAM KHAO:");
        drawText(content, "F2", 12, 445, y, "0.86 0.15 0.15 rg", String.format("%,d VND", Math.round(totalPrice)));

        // Verification footer box
        y -= 58;
        content.append("0.97 0.98 0.99 rg 0.80 0.84 0.88 RG 0.7 w 36 ").append(y - 34).append(" 523 68 re B\n");
        drawText(content, "F2", 9.5, 48, y + 18, "0.11 0.31 0.85 rg", "XAC THUC BAO GIA (HMAC-SHA256)");
        drawText(content, "F1", 8, 48, y + 2, "0.2 0.25 0.33 rg", "Ma bao gia: " + ascii(quoteCode));
        drawText(content, "F1", 7.2, 48, y - 11, "0.2 0.25 0.33 rg",
                "Chu ky: " + truncate(ascii(hmacSignature), 88));
        drawText(content, "F1", 7.2, 48, y - 24, "0.2 0.25 0.33 rg",
                "Link xac minh: " + truncate(ascii(verifyUrl), 88));

        drawText(content, "F1", 7.5, 36, 42, "0.45 0.50 0.58 rg",
                "Luu y: Gia va ton kho co the thay doi theo thoi diem dat hang. Vui long xac minh bao gia qua he thong PCShop.");

        return assembleSinglePagePdf(content.toString());
    }

    private static void drawText(StringBuilder sb, String font, double size, double x, double y, String colorCmd, String text) {
        sb.append(colorCmd).append('\n');
        sb.append("BT /").append(font).append(' ').append(size).append(" Tf ")
                .append(x).append(' ').append(y).append(" Td (")
                .append(escapePdfString(text))
                .append(") Tj ET\n");
    }

    private static String escapePdfString(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\")
                .replace("(", "\\(")
                .replace(")", "\\)");
    }

    private static String ascii(String input) {
        if (input == null) return "";
        String norm = Normalizer.normalize(input, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .replace('\u0111', 'd')
                .replace('\u0110', 'D');
        StringBuilder out = new StringBuilder(norm.length());
        for (int i = 0; i < norm.length(); i++) {
            char c = norm.charAt(i);
            out.append((c >= 32 && c <= 126) ? c : ' ');
        }
        return out.toString().trim();
    }

    private static String truncate(String s, int max) {
        if (s == null) return "";
        if (s.length() <= max) return s;
        return s.substring(0, Math.max(0, max - 3)) + "...";
    }

    private static byte[] assembleSinglePagePdf(String streamContent) {
        byte[] streamBytes = streamContent.getBytes(StandardCharsets.ISO_8859_1);
        List<byte[]> objects = new ArrayList<>();

        objects.add("1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n".getBytes(StandardCharsets.ISO_8859_1));
        objects.add("2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n".getBytes(StandardCharsets.ISO_8859_1));
        objects.add("3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Resources << /Font << /F1 4 0 R /F2 5 0 R >> >> /Contents 6 0 R >>\nendobj\n".getBytes(StandardCharsets.ISO_8859_1));
        objects.add("4 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n".getBytes(StandardCharsets.ISO_8859_1));
        objects.add("5 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold >>\nendobj\n".getBytes(StandardCharsets.ISO_8859_1));

        ByteArrayOutputStream obj6 = new ByteArrayOutputStream();
        byte[] header6 = ("6 0 obj\n<< /Length " + streamBytes.length + " >>\nstream\n").getBytes(StandardCharsets.ISO_8859_1);
        byte[] footer6 = "\nendstream\nendobj\n".getBytes(StandardCharsets.ISO_8859_1);
        obj6.writeBytes(header6);
        obj6.writeBytes(streamBytes);
        obj6.writeBytes(footer6);
        objects.add(obj6.toByteArray());

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.writeBytes("%PDF-1.4\n".getBytes(StandardCharsets.ISO_8859_1));

        List<Integer> offsets = new ArrayList<>();
        for (byte[] obj : objects) {
            offsets.add(out.size());
            out.writeBytes(obj);
        }

        int xrefOffset = out.size();
        StringBuilder xref = new StringBuilder();
        xref.append("xref\n0 ").append(objects.size() + 1).append('\n');
        xref.append("0000000000 65535 f \n");
        for (int off : offsets) {
            xref.append(String.format("%010d 00000 n \n", off));
        }
        xref.append("trailer\n<< /Size ").append(objects.size() + 1).append(" /Root 1 0 R >>\n");
        xref.append("startxref\n").append(xrefOffset).append("\n%%EOF\n");
        out.writeBytes(xref.toString().getBytes(StandardCharsets.ISO_8859_1));

        return out.toByteArray();
    }

    public record PdfLine(String type, String name, String sku, double price) {
    }
}
