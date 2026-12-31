package pcshop.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.LockModeType;
import pcshop.business.enums.InventoryTransactionType;
import pcshop.business.enums.OrderStatus;
import pcshop.business.inventory.InventoryTransaction;
import pcshop.business.order.LineItem;
import pcshop.business.order.Order;
import pcshop.business.order.Payment;
import pcshop.business.product.ProductVariant;
import pcshop.dao.DBUtil;
import pcshop.dao.InventoryDAO;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.*;

public class PaymentService {

    private static final String VNP_VERSION = "2.1.0";
    private static final String VNP_COMMAND = "pay";
    private static final String VNP_ORDER_TYPE = "other";

    private static final String SANDBOX_SECRET = getEnvOrDefault("PCSHOP_SIGNING_SECRET", "pcshop-sv1-hmac-secret-2026");

    private final InventoryDAO inventoryDAO = new InventoryDAO();

    public static String getEnvOrDefault(String key, String fallback) {
        String v = System.getenv(key);
        return (v != null && !v.isBlank()) ? v.trim() : fallback;
    }

    public boolean isLiveVnpayConfigured() {
        String tmn = System.getenv("VNPAY_TMN_CODE");
        String secret = System.getenv("VNPAY_HASH_SECRET");
        return tmn != null && !tmn.isBlank() && secret != null && !secret.isBlank();
    }

    public String signSandboxOrder(int orderId, double amount) {
        String payload = orderId + "|" + Math.round(amount);
        return hmacSha256Hex(SANDBOX_SECRET, payload);
    }

    public boolean verifySandboxOrder(int orderId, double amount, String providedSig) {
        if (providedSig == null || providedSig.isBlank()) return false;
        String expected = signSandboxOrder(orderId, amount);
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                providedSig.trim().toLowerCase().getBytes(StandardCharsets.UTF_8)
        );
    }

    public String buildVnpayPaymentUrl(Order order, String clientIp, String returnUrl) {
        String tmnCode = System.getenv("VNPAY_TMN_CODE");
        String hashSecret = System.getenv("VNPAY_HASH_SECRET");
        String payUrl = getEnvOrDefault("VNPAY_URL", "https://sandbox.vnpayment.vn/paymentv2/vpcpay.html");

        Map<String, String> vnpParams = new TreeMap<>();
        vnpParams.put("vnp_Version", VNP_VERSION);
        vnpParams.put("vnp_Command", VNP_COMMAND);
        vnpParams.put("vnp_TmnCode", tmnCode);
        vnpParams.put("vnp_Amount", String.valueOf(Math.round(order.getTotalAmount() * 100)));
        vnpParams.put("vnp_CurrCode", "VND");
        vnpParams.put("vnp_TxnRef", order.getId() + "_" + System.currentTimeMillis());
        vnpParams.put("vnp_OrderInfo", "Thanh toan don hang PCShop #" + order.getId());
        vnpParams.put("vnp_OrderType", VNP_ORDER_TYPE);
        vnpParams.put("vnp_Locale", "vn");
        vnpParams.put("vnp_ReturnUrl", returnUrl);
        vnpParams.put("vnp_IpAddr", (clientIp != null && !clientIp.isBlank()) ? clientIp : "127.0.0.1");

        TimeZone tz = TimeZone.getTimeZone("Asia/Ho_Chi_Minh");
        SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMddHHmmss");
        sdf.setTimeZone(tz);
        Calendar cld = Calendar.getInstance(tz);
        vnpParams.put("vnp_CreateDate", sdf.format(cld.getTime()));
        cld.add(Calendar.MINUTE, 15);
        vnpParams.put("vnp_ExpireDate", sdf.format(cld.getTime()));

        StringBuilder hashData = new StringBuilder();
        StringBuilder query = new StringBuilder();
        Iterator<Map.Entry<String, String>> it = vnpParams.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, String> e = it.next();
            String encName = URLEncoder.encode(e.getKey(), StandardCharsets.US_ASCII);
            String encVal = URLEncoder.encode(e.getValue(), StandardCharsets.US_ASCII);
            hashData.append(e.getKey()).append('=').append(encVal);
            query.append(encName).append('=').append(encVal);
            if (it.hasNext()) {
                hashData.append('&');
                query.append('&');
            }
        }

        String secureHash = hmacSha512Hex(hashSecret, hashData.toString());
        return payUrl + "?" + query + "&vnp_SecureHash=" + secureHash;
    }

    public boolean verifyVnpaySignature(Map<String, String> rawParams) {
        String hashSecret = System.getenv("VNPAY_HASH_SECRET");
        if (hashSecret == null || hashSecret.isBlank()) return false;
        String receivedHash = rawParams.get("vnp_SecureHash");
        if (receivedHash == null || receivedHash.isBlank()) return false;

        Map<String, String> sorted = new TreeMap<>();
        for (Map.Entry<String, String> e : rawParams.entrySet()) {
            String k = e.getKey();
            if ("vnp_SecureHash".equals(k) || "vnp_SecureHashType".equals(k)) continue;
            if (e.getValue() != null && !e.getValue().isBlank()) {
                sorted.put(k, e.getValue());
            }
        }

        StringBuilder hashData = new StringBuilder();
        Iterator<Map.Entry<String, String>> it = sorted.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, String> e = it.next();
            hashData.append(e.getKey())
                    .append('=')
                    .append(URLEncoder.encode(e.getValue(), StandardCharsets.US_ASCII));
            if (it.hasNext()) hashData.append('&');
        }

        String expected = hmacSha512Hex(hashSecret, hashData.toString());
        return MessageDigest.isEqual(
                expected.toLowerCase().getBytes(StandardCharsets.UTF_8),
                receivedHash.trim().toLowerCase().getBytes(StandardCharsets.UTF_8)
        );
    }

    public PaymentOutcome completePayment(int orderId,
                                          String transactionCode,
                                          boolean success,
                                          Long callbackAmountVnd,
                                          String actorName) {
        EntityManager em = DBUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            Order order = em.find(Order.class, orderId, LockModeType.PESSIMISTIC_WRITE);
            if (order == null) {
                throw new IllegalStateException("Không tìm thấy đơn hàng #" + orderId + ".");
            }

            Payment payment = order.getPayment();
            if (payment == null) {
                payment = new Payment();
                payment.setAmount(order.getTotalAmount());
                payment.setProvider("VNPAY");
                order.setPayment(payment);
            }

            // Chống xử lý lặp (idempotent) khi callback gửi nhiều lần
            if ("PAID".equalsIgnoreCase(payment.getStatus())) {
                tx.commit();
                return new PaymentOutcome(order, true, "Đơn hàng đã được xác nhận thanh toán trước đó.");
            }

            if (callbackAmountVnd != null && Math.abs(callbackAmountVnd - Math.round(order.getTotalAmount())) > 1) {
                payment.setStatus("FAILED");
                payment.setTransactionCode(transactionCode);
                em.merge(payment);
                tx.commit();
                return new PaymentOutcome(order, false, "Số tiền thanh toán không khớp với giá trị đơn hàng.");
            }

            String txCode = (transactionCode != null && !transactionCode.isBlank())
                    ? transactionCode.trim()
                    : (payment.getProvider() + "-" + order.getId() + "-" + (System.currentTimeMillis() % 100000));
            payment.setTransactionCode(txCode);
            payment.setPaidAt(new Date());

            if (success) {
                payment.setStatus("PAID");
                if (order.getStatus() == OrderStatus.PENDING) {
                    order.setStatus(OrderStatus.CONFIRMED);
                }
                em.merge(order);
                tx.commit();
                return new PaymentOutcome(order, true, "Thanh toán thành công qua " + payment.getProvider() + ".");
            } else {
                payment.setStatus("FAILED");
                OrderStatus oldStatus = order.getStatus();
                if (oldStatus != OrderStatus.CANCELLED && oldStatus != OrderStatus.RETURNED) {
                    String actor = (actorName != null && !actorName.isBlank()) ? actorName : "Cổng thanh toán";
                    for (LineItem item : order.getOrderItems()) {
                        ProductVariant variant = em.find(
                                ProductVariant.class, item.getProductVariantId(), LockModeType.PESSIMISTIC_WRITE);
                        if (variant != null) {
                            int before = variant.getStockQuantity();
                            int after = before + item.getQuantity();
                            variant.setStockQuantity(after);
                            em.merge(variant);
                            inventoryDAO.insertTransaction(new InventoryTransaction(
                                    variant.getId(),
                                    variant.getSku(),
                                    variant.getProduct() != null ? variant.getProduct().getName() : "",
                                    InventoryTransactionType.RETURN,
                                    before,
                                    after,
                                    "ORD-#" + order.getId(),
                                    "Hoàn kho tự động do thanh toán thất bại/bị hủy",
                                    actor
                            ), em);
                        }
                    }
                    order.setStatus(OrderStatus.CANCELLED);
                }
                em.merge(order);
                tx.commit();
                return new PaymentOutcome(order, false, "Giao dịch không thành công. Đơn hàng đã được hủy và hoàn lại tồn kho.");
            }
        } catch (RuntimeException e) {
            if (tx.isActive()) tx.rollback();
            throw e;
        } finally {
            em.close();
        }
    }

    public static String hmacSha256Hex(String secret, String data) {
        return hmacHex("HmacSHA256", secret, data);
    }

    public static String hmacSha512Hex(String secret, String data) {
        return hmacHex("HmacSHA512", secret, data);
    }

    private static String hmacHex(String algorithm, String secret, String data) {
        try {
            Mac mac = Mac.getInstance(algorithm);
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), algorithm));
            byte[] bytes = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(bytes);
        } catch (GeneralSecurityException e) {
            throw new RuntimeException("Lỗi ký số HMAC (" + algorithm + ").", e);
        }
    }

    public record PaymentOutcome(Order order, boolean success, String message) {
    }
}
