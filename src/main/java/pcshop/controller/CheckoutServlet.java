package pcshop.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import pcshop.business.order.Cart;
import pcshop.business.order.Order;
import pcshop.business.user.Customer;
import pcshop.business.voucher.Voucher;
import pcshop.service.AuditLogService;
import pcshop.service.ConversionTrackingService;
import pcshop.service.OrderService;
import pcshop.service.PaymentService;
import pcshop.service.VoucherService;

import java.io.IOException;
import java.util.Set;

@WebServlet("/checkout")
public class CheckoutServlet extends HttpServlet {

    private static final double DEFAULT_SHIPPING_FEE = 30000.0;
    private static final String PHONE_REGEX = "^[0-9+\\-\\s]{8,15}$";
    private static final Set<String> ALLOWED_METHODS = Set.of("COD", "VNPAY", "INSTALLMENT");

    private final OrderService orderService = new OrderService();
    private final VoucherService voucherService = new VoucherService();
    private final PaymentService paymentService = new PaymentService();
    private final AuditLogService auditLogService = new AuditLogService();
    private final ConversionTrackingService conversionTrackingService = new ConversionTrackingService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession();
        Cart cart = (Cart) session.getAttribute("cart");

        if (cart == null || cart.getItems() == null || cart.getItems().isEmpty()) {
            response.sendRedirect(request.getContextPath() + "/cart");
            return;
        }

        populateCheckoutAttributes(request, session, cart);
        request.getRequestDispatcher("/checkout.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        HttpSession session = request.getSession();
        Cart cart = (Cart) session.getAttribute("cart");

        if (cart == null || cart.getItems() == null || cart.getItems().isEmpty()) {
            response.sendRedirect(request.getContextPath() + "/cart");
            return;
        }

        String receiverName = request.getParameter("receiverName");
        String phone = request.getParameter("phone");
        String shippingAddress = request.getParameter("shippingAddress");
        String note = request.getParameter("note");
        String paymentMethod = request.getParameter("paymentMethod");
        if (paymentMethod == null || !ALLOWED_METHODS.contains(paymentMethod.trim().toUpperCase())) {
            paymentMethod = "COD";
        } else {
            paymentMethod = paymentMethod.trim().toUpperCase();
        }

        if (receiverName == null || receiverName.isBlank()
                || phone == null || phone.isBlank()
                || shippingAddress == null || shippingAddress.isBlank()) {
            request.setAttribute("error", "Vui lòng điền đầy đủ thông tin người nhận, số điện thoại và địa chỉ.");
            populateCheckoutAttributes(request, session, cart);
            request.getRequestDispatcher("/checkout.jsp").forward(request, response);
            return;
        }
        if (!phone.trim().matches(PHONE_REGEX)) {
            request.setAttribute("error", "Số điện thoại người nhận không hợp lệ.");
            populateCheckoutAttributes(request, session, cart);
            request.getRequestDispatcher("/checkout.jsp").forward(request, response);
            return;
        }

        Customer customer = (session.getAttribute("user") instanceof Customer c) ? c : null;
        Voucher appliedVoucher = (Voucher) session.getAttribute("appliedVoucher");

        try {
            Order order = orderService.placeOrder(
                    customer,
                    cart,
                    receiverName.trim(),
                    phone.trim(),
                    shippingAddress.trim(),
                    note != null ? note.trim() : "",
                    paymentMethod,
                    appliedVoucher,
                    DEFAULT_SHIPPING_FEE
            );

            session.removeAttribute("cart");
            session.removeAttribute("appliedVoucher");
            session.removeAttribute("discountAmount");
            session.setAttribute("cartCount", 0);

            auditLogService.logFromRequest(
                    request,
                    "ORDER_CREATED",
                    "INFO",
                    "ORD-#" + order.getId(),
                    "Đặt hàng thành công (" + paymentMethod + ") - Tổng tiền: " + Math.round(order.getTotalAmount()) + "đ"
            );

            // Lưu UTM theo đơn để giữ nguyên attribution khi redirect sang VNPay/Sandbox
            conversionTrackingService.rememberOrderUtm(request, order.getId());

            if ("VNPAY".equals(paymentMethod)) {
                if (paymentService.isLiveVnpayConfigured()) {
                    String returnUrl = getBaseUrl(request) + request.getContextPath() + "/payment/vnpay-return";
                    String redirectUrl = paymentService.buildVnpayPaymentUrl(
                            order, AuditLogService.extractClientIp(request), returnUrl);
                    response.sendRedirect(redirectUrl);
                    return;
                }
                String sig = paymentService.signSandboxOrder(order.getId(), order.getTotalAmount());
                response.sendRedirect(request.getContextPath() + "/payment/sandbox?orderId=" + order.getId() + "&sig=" + sig);
                return;
            }
            if ("INSTALLMENT".equals(paymentMethod)) {
                String sig = paymentService.signSandboxOrder(order.getId(), order.getTotalAmount());
                response.sendRedirect(request.getContextPath() + "/payment/sandbox?orderId=" + order.getId() + "&sig=" + sig);
                return;
            }

            // COD: phát sự kiện purchase server-side với event_id cố định purchase_order_{id}
            conversionTrackingService.recordPurchase(request, order, paymentMethod);

            request.setAttribute("order", order);
            request.getRequestDispatcher("/thanks.jsp").forward(request, response);
        } catch (Exception e) {
            request.setAttribute("error", e.getMessage());
            populateCheckoutAttributes(request, session, cart);
            request.getRequestDispatcher("/checkout.jsp").forward(request, response);
        }
    }

    private void populateCheckoutAttributes(HttpServletRequest request, HttpSession session, Cart cart) {
        double subtotal = cart.getTotalAmount();
        double discountAmount = 0.0;
        Voucher appliedVoucher = (Voucher) session.getAttribute("appliedVoucher");
        if (appliedVoucher != null) {
            discountAmount = voucherService.calculateDiscount(appliedVoucher, subtotal, DEFAULT_SHIPPING_FEE);
        }
        double finalTotal = Math.max(0.0, subtotal - discountAmount + DEFAULT_SHIPPING_FEE);

        request.setAttribute("cartItems", cart.getItems());
        request.setAttribute("subtotal", subtotal);
        request.setAttribute("discountAmount", discountAmount);
        request.setAttribute("shippingFee", DEFAULT_SHIPPING_FEE);
        request.setAttribute("finalTotal", finalTotal);
        request.setAttribute("appliedVoucher", appliedVoucher);
    }

    private String getBaseUrl(HttpServletRequest req) {
        String scheme = req.getScheme();
        int port = req.getServerPort();
        boolean standardPort = ("http".equalsIgnoreCase(scheme) && port == 80)
                || ("https".equalsIgnoreCase(scheme) && port == 443);
        return scheme + "://" + req.getServerName() + (standardPort ? "" : ":" + port);
    }
}
