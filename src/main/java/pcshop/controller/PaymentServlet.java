package pcshop.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import pcshop.business.order.Order;
import pcshop.dao.OrderDAO;
import pcshop.service.AuditLogService;
import pcshop.service.ConversionTrackingService;
import pcshop.service.PaymentService;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

@WebServlet(urlPatterns = {"/payment/sandbox", "/payment/vnpay-return"})
public class PaymentServlet extends HttpServlet {

    private final OrderDAO orderDAO = new OrderDAO();
    private final PaymentService paymentService = new PaymentService();
    private final AuditLogService auditLogService = new AuditLogService();
    private final ConversionTrackingService conversionTrackingService = new ConversionTrackingService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String path = req.getServletPath();
        if ("/payment/vnpay-return".equals(path)) {
            handleVnpayReturn(req, resp);
        } else {
            showSandboxPage(req, resp);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        if (!"/payment/sandbox".equals(req.getServletPath())) {
            resp.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            return;
        }

        int orderId = parseInt(req.getParameter("orderId"), 0);
        String sig = req.getParameter("sig");
        String result = req.getParameter("result");

        Order order = orderId > 0 ? orderDAO.findById(orderId) : null;
        if (order == null || !paymentService.verifySandboxOrder(orderId, order.getTotalAmount(), sig)) {
            auditLogService.logFromRequest(
                    req, "PAYMENT_SIGNATURE_INVALID", "SECURITY",
                    "ORD-#" + orderId, "Chữ ký xác thực thanh toán Sandbox không hợp lệ.");
            req.setAttribute("status", "failed");
            req.setAttribute("orderCode", orderId);
            req.setAttribute("message", "Liên kết thanh toán không hợp lệ hoặc đã bị chỉnh sửa.");
            req.getRequestDispatcher("/payment_result.jsp").forward(req, resp);
            return;
        }

        boolean success = "success".equalsIgnoreCase(result);
        String provider = order.getPayment() != null && order.getPayment().getProvider() != null
                ? order.getPayment().getProvider() : "VNPAY";
        String txCode = (success ? provider : "CANCEL") + "-SBX-" + orderId + "-" + (System.currentTimeMillis() % 10000);

        PaymentService.PaymentOutcome outcome = paymentService.completePayment(
                orderId, txCode, success, Math.round(order.getTotalAmount()), "Sandbox " + provider);

        auditLogService.logFromRequest(
                req,
                success ? "PAYMENT_PAID" : "PAYMENT_FAILED",
                success ? "INFO" : "WARN",
                "ORD-#" + orderId,
                outcome.message() + " | Mã GD: " + txCode
        );

        // Phát sự kiện server-side idempotent với event_id cố định theo mã đơn
        if (outcome.success()) {
            conversionTrackingService.recordPurchase(req, outcome.order(), provider);
        } else {
            conversionTrackingService.recordPaymentFailed(req, outcome.order(), provider);
        }

        req.setAttribute("status", outcome.success() ? "success" : "failed");
        req.setAttribute("orderCode", orderId);
        req.setAttribute("orderAmount", outcome.order().getTotalAmount());
        req.setAttribute("paymentMethod", provider);
        req.setAttribute("transactionCode", txCode);
        req.setAttribute("message", outcome.message());
        req.getRequestDispatcher("/payment_result.jsp").forward(req, resp);
    }

    private void showSandboxPage(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        int orderId = parseInt(req.getParameter("orderId"), 0);
        String sig = req.getParameter("sig");
        Order order = orderId > 0 ? orderDAO.findById(orderId) : null;
        if (order == null || !paymentService.verifySandboxOrder(orderId, order.getTotalAmount(), sig)) {
            req.setAttribute("status", "failed");
            req.setAttribute("orderCode", orderId);
            req.setAttribute("message", "Liên kết thanh toán không hợp lệ.");
            req.getRequestDispatcher("/payment_result.jsp").forward(req, resp);
            return;
        }
        req.setAttribute("order", order);
        req.setAttribute("sig", sig);
        req.getRequestDispatcher("/payment_sandbox.jsp").forward(req, resp);
    }

    private void handleVnpayReturn(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        Map<String, String> params = new HashMap<>();
        req.getParameterMap().forEach((k, vals) -> {
            if (vals != null && vals.length > 0) params.put(k, vals[0]);
        });

        String txnRef = params.getOrDefault("vnp_TxnRef", "");
        int orderId = 0;
        if (!txnRef.isBlank()) {
            String first = txnRef.split("_")[0];
            orderId = parseInt(first, 0);
        }

        if (!paymentService.verifyVnpaySignature(params)) {
            auditLogService.logFromRequest(
                    req, "PAYMENT_SIGNATURE_INVALID", "SECURITY",
                    "ORD-#" + orderId, "Sai chữ ký HMAC-SHA512 từ VNPay callback.");
            req.setAttribute("status", "failed");
            req.setAttribute("orderCode", orderId);
            req.setAttribute("message", "Chữ ký xác thực từ VNPay không hợp lệ.");
            req.getRequestDispatcher("/payment_result.jsp").forward(req, resp);
            return;
        }

        String responseCode = params.get("vnp_ResponseCode");
        String txNo = params.get("vnp_TransactionNo");
        Long amountVnd = null;
        try {
            if (params.get("vnp_Amount") != null) {
                amountVnd = Long.parseLong(params.get("vnp_Amount")) / 100L;
            }
        } catch (NumberFormatException ignored) {
        }

        boolean success = "00".equals(responseCode);
        PaymentService.PaymentOutcome outcome = paymentService.completePayment(
                orderId, txNo, success, amountVnd, "VNPay Callback");

        auditLogService.logFromRequest(
                req,
                success ? "PAYMENT_PAID" : "PAYMENT_FAILED",
                success ? "INFO" : "WARN",
                "ORD-#" + orderId,
                outcome.message() + " | ResponseCode=" + responseCode + " | Mã GD=" + txNo
        );

        String provider = outcome.order().getPayment() != null && outcome.order().getPayment().getProvider() != null
                ? outcome.order().getPayment().getProvider() : "VNPAY";
        if (outcome.success()) {
            conversionTrackingService.recordPurchase(req, outcome.order(), provider);
        } else {
            conversionTrackingService.recordPaymentFailed(req, outcome.order(), provider);
        }

        req.setAttribute("status", outcome.success() ? "success" : "failed");
        req.setAttribute("orderCode", orderId);
        req.setAttribute("orderAmount", outcome.order().getTotalAmount());
        req.setAttribute("paymentMethod", provider);
        req.setAttribute("transactionCode", txNo);
        req.setAttribute("message", outcome.message());
        req.getRequestDispatcher("/payment_result.jsp").forward(req, resp);
    }

    private int parseInt(String value, int defaultVal) {
        if (value == null || value.isBlank()) return defaultVal;
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return defaultVal;
        }
    }
}
