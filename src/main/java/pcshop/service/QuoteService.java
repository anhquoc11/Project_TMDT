package pcshop.service;

import pcshop.business.pcbuilder.Quote;
import pcshop.business.pcbuilder.UserPCConfig;
import pcshop.business.product.PCComponent;
import pcshop.business.product.ProductVariant;
import pcshop.business.user.User;
import pcshop.dao.QuoteDAO;
import pcshop.util.SimplePdfGenerator;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.text.SimpleDateFormat;
import java.util.*;

public class QuoteService {

    private static final String QUOTE_SECRET = PaymentService.getEnvOrDefault(
            "PCSHOP_QUOTE_SECRET", "pcshop-quote-hmac-secret-2026");
    private static final long QUOTE_TTL_MS = 7L * 24L * 60L * 60L * 1000L; // 7 ngày
    private static final String CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final QuoteDAO quoteDAO = new QuoteDAO();
    private final PCBuilderService pcBuilderService = new PCBuilderService();

    public Quote createQuote(List<PCComponent> components, UserPCConfig baseConfig, User creator) {
        if (components == null || components.isEmpty()) {
            throw new IllegalArgumentException("Vui lòng chọn ít nhất một linh kiện để tạo báo giá.");
        }

        PCBuilderService.BuildEvaluation eval = pcBuilderService.evaluateFullBuild(components, baseConfig);

        String datePart = new SimpleDateFormat("yyyyMMdd").format(new Date());
        String quoteCode = "QT-" + datePart + "-" + randomCode(5);

        // Snapshot compact format (safe delimiter) + build share JSON
        StringBuilder snapshot = new StringBuilder();
        StringBuilder buildJson = new StringBuilder("[");
        boolean first = true;
        for (PCComponent c : components) {
            ProductVariant v = c.getFirstActiveVariant();
            String sku = v != null ? sanitizeField(v.getSku()) : "-";
            String type = sanitizeField(c.getComponentType() != null ? c.getComponentType() : "Linh kien");
            String name = sanitizeField(c.getName());
            long price = Math.round(c.getPrice());
            if (!first) {
                snapshot.append('\n');
                buildJson.append(',');
            }
            first = false;
            snapshot.append(c.getId()).append('|')
                    .append(type).append('|')
                    .append(name).append('|')
                    .append(sku).append('|')
                    .append(price);

            buildJson.append("{\"type\":\"").append(escapeJson(c.getComponentType() != null ? c.getComponentType() : ""))
                    .append("\",\"id\":\"").append(c.getId()).append("\"}");
        }
        buildJson.append(']');

        Date now = new Date();
        Date expiresAt = new Date(now.getTime() + QUOTE_TTL_MS);

        String signature = computeSignature(quoteCode, snapshot.toString(), eval.totalPrice(), expiresAt.getTime());

        Quote quote = new Quote();
        quote.setQuoteCode(quoteCode);
        quote.setCreatedByUserId(creator != null ? creator.getId() : null);
        quote.setCreatedByName(creator != null ? creator.getFullName() : "Khách hàng");
        quote.setBuildJson(buildJson.toString());
        quote.setItemsSnapshot(snapshot.toString());
        quote.setTotalPrice(eval.totalPrice());
        quote.setEstimatedPowerW(eval.estimatedPowerW());
        quote.setRecommendedPsuW(eval.recommendedPsuW());
        quote.setCompatible(eval.compatible());
        quote.setHmacSignature(signature);
        quote.setCreatedAt(now);
        quote.setExpiresAt(expiresAt);

        quoteDAO.save(quote);
        return quote;
    }

    public VerificationResult verifyQuote(String quoteCode, String providedSig) {
        Quote quote = quoteDAO.findByCode(quoteCode);
        if (quote == null) {
            return new VerificationResult(null, "NOT_FOUND", false, "Không tìm thấy báo giá với mã " + quoteCode + ".");
        }

        String recomputed = computeSignature(
                quote.getQuoteCode(),
                quote.getItemsSnapshot(),
                quote.getTotalPrice(),
                quote.getExpiresAt().getTime()
        );

        boolean storedMatch = MessageDigest.isEqual(
                recomputed.getBytes(StandardCharsets.UTF_8),
                quote.getHmacSignature().getBytes(StandardCharsets.UTF_8)
        );
        boolean paramMatch = (providedSig == null || providedSig.isBlank())
                || MessageDigest.isEqual(
                recomputed.getBytes(StandardCharsets.UTF_8),
                providedSig.trim().toLowerCase().getBytes(StandardCharsets.UTF_8)
        );

        if (!storedMatch || !paramMatch) {
            return new VerificationResult(quote, "TAMPERED", false,
                    "Cảnh báo: Chữ ký xác thực HMAC-SHA256 không khớp. Nội dung báo giá có thể đã bị chỉnh sửa!");
        }

        if (quote.getExpiresAt().before(new Date())) {
            return new VerificationResult(quote, "EXPIRED", false,
                    "Báo giá hợp lệ nhưng đã quá thời hạn hiệu lực. Giá và tồn kho cần được cập nhật lại.");
        }

        return new VerificationResult(quote, "VALID", true,
                "Báo giá chính hãng PCShop — Chữ ký HMAC-SHA256 hợp lệ và còn thời hạn hiệu lực.");
    }

    public List<QuoteItem> parseSnapshotItems(Quote quote) {
        List<QuoteItem> items = new ArrayList<>();
        if (quote == null || quote.getItemsSnapshot() == null || quote.getItemsSnapshot().isBlank()) {
            return items;
        }
        for (String line : quote.getItemsSnapshot().split("\\R")) {
            String[] parts = line.split("\\|", 5);
            if (parts.length < 5) continue;
            int id = 0;
            double price = 0.0;
            try { id = Integer.parseInt(parts[0]); } catch (NumberFormatException ignored) {}
            try { price = Double.parseDouble(parts[4]); } catch (NumberFormatException ignored) {}
            items.add(new QuoteItem(id, parts[1], parts[2], parts[3], price));
        }
        return items;
    }

    public byte[] renderPdf(Quote quote, String verifyUrl) {
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm");
        List<SimplePdfGenerator.PdfLine> lines = new ArrayList<>();
        for (QuoteItem item : parseSnapshotItems(quote)) {
            lines.add(new SimplePdfGenerator.PdfLine(item.type(), item.name(), item.sku(), item.price()));
        }
        return SimplePdfGenerator.generateQuotePdf(
                quote.getQuoteCode(),
                sdf.format(quote.getCreatedAt()),
                sdf.format(quote.getExpiresAt()),
                quote.getCreatedByName() != null ? quote.getCreatedByName() : "Khach hang",
                quote.isCompatible(),
                quote.getEstimatedPowerW(),
                quote.getRecommendedPsuW(),
                quote.getTotalPrice(),
                verifyUrl,
                quote.getHmacSignature(),
                lines
        );
    }

    private String computeSignature(String quoteCode, String snapshot, double totalPrice, long expiresAtMs) {
        String payload = quoteCode + "|" + Math.round(totalPrice) + "|" + expiresAtMs + "|" + snapshot;
        return PaymentService.hmacSha256Hex(QUOTE_SECRET, payload);
    }

    private String randomCode(int length) {
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(CODE_CHARS.charAt(RANDOM.nextInt(CODE_CHARS.length())));
        }
        return sb.toString();
    }

    private String sanitizeField(String value) {
        if (value == null) return "";
        return value.replace("|", "/").replace("\n", " ").replace("\r", " ").trim();
    }

    private String escapeJson(String value) {
        if (value == null) return "";
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    public record QuoteItem(int productId, String type, String name, String sku, double price) {
    }

    public record VerificationResult(Quote quote, String status, boolean valid, String message) {
    }
}
