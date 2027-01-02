package pcshop.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import pcshop.business.order.Cart;
import pcshop.business.voucher.Voucher;
import pcshop.service.CartService;
import pcshop.service.VoucherService;

import java.io.IOException;

@WebServlet("/cart")
public class CartServlet extends HttpServlet {

    private static final double DEFAULT_SHIPPING_FEE = 30000.0;
    private final CartService cartService = new CartService();
    private final VoucherService voucherService = new VoucherService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession();
        Cart cart = cartService.getOrCreateCart((Cart) session.getAttribute("cart"));
        session.setAttribute("cart", cart);
        session.setAttribute("cartCount", cartService.getTotalItemCount(cart));

        populateCartView(request, session, cart);
        request.getRequestDispatcher("/cart.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        HttpSession session = request.getSession();
        Cart cart = cartService.getOrCreateCart((Cart) session.getAttribute("cart"));
        String action = request.getParameter("action");

        if (action == null) {
            action = "view";
        }

        switch (action) {
            case "add": {
                int variantId = parseInt(request.getParameter("variantId"), 0);
                int productId = parseInt(request.getParameter("productId"), 0);
                int quantity = parseInt(request.getParameter("quantity"), 1);
                boolean added = variantId > 0
                        ? cartService.addVariantToCart(cart, variantId, quantity)
                        : cartService.addToCart(cart, productId, quantity);
                if (added) {
                    request.setAttribute("message", "Đã thêm sản phẩm vào giỏ hàng.");
                } else {
                    request.setAttribute("error", "Không thể thêm sản phẩm vào giỏ hàng (sản phẩm hết hàng hoặc không tồn tại).");
                }
                break;
            }
            case "update": {
                int id = parseInt(request.getParameter("variantId"), parseInt(request.getParameter("productId"), 0));
                int quantity = parseInt(request.getParameter("quantity"), 1);
                cartService.updateQuantity(cart, id, quantity);
                request.setAttribute("message", "Đã cập nhật số lượng.");
                break;
            }
            case "addBuildToCart": {
                String idsRaw = request.getParameter("productIds");
                int addedCount = 0;
                int skippedCount = 0;
                if (idsRaw != null && !idsRaw.isBlank()) {
                    for (String token : idsRaw.split(",")) {
                        int pid = parseInt(token, 0);
                        if (pid > 0) {
                            if (cartService.addToCart(cart, pid, 1)) {
                                addedCount++;
                            } else {
                                skippedCount++;
                            }
                        }
                    }
                }
                session.setAttribute("cart", cart);
                session.setAttribute("cartCount", cartService.getTotalItemCount(cart));
                if (addedCount > 0) {
                    request.setAttribute("message", "Đã thêm " + addedCount + " linh kiện từ cấu hình Build PC vào giỏ hàng"
                            + (skippedCount > 0 ? " (" + skippedCount + " mục hết hàng/không khả dụng đã bỏ qua)." : "."));
                } else {
                    request.setAttribute("error", "Không có linh kiện hợp lệ nào được thêm vào giỏ hàng.");
                }
                break;
            }
            case "remove": {
                int id = parseInt(request.getParameter("variantId"), parseInt(request.getParameter("productId"), 0));
                cartService.removeFromCart(cart, id);
                request.setAttribute("message", "Đã xóa sản phẩm khỏi giỏ hàng.");
                break;
            }
            case "applyVoucher": {
                String code = request.getParameter("voucherCode");
                try {
                    Voucher voucher = voucherService.validateVoucher(code, cart.getTotalAmount(), cart, null);
                    double discount = voucherService.calculateDiscount(voucher, cart.getTotalAmount(), DEFAULT_SHIPPING_FEE);
                    session.setAttribute("appliedVoucher", voucher);
                    session.setAttribute("discountAmount", discount);
                    request.setAttribute("message", "Áp dụng mã giảm giá " + voucher.getCode() + " thành công!");
                } catch (IllegalArgumentException e) {
                    session.removeAttribute("appliedVoucher");
                    session.removeAttribute("discountAmount");
                    request.setAttribute("error", e.getMessage());
                }
                break;
            }
            default:
                break;
        }

        session.setAttribute("cart", cart);
        session.setAttribute("cartCount", cartService.getTotalItemCount(cart));

        populateCartView(request, session, cart);
        request.getRequestDispatcher("/cart.jsp").forward(request, response);
    }

    private void populateCartView(HttpServletRequest request, HttpSession session, Cart cart) {
        double subtotal = cart.getTotalAmount();
        double discount = 0.0;
        Voucher appliedVoucher = (Voucher) session.getAttribute("appliedVoucher");
        if (appliedVoucher != null) {
            discount = voucherService.calculateDiscount(appliedVoucher, subtotal, DEFAULT_SHIPPING_FEE);
            session.setAttribute("discountAmount", discount);
        } else {
            session.removeAttribute("discountAmount");
        }

        double shippingFee = cart.getItems().isEmpty() ? 0.0 : DEFAULT_SHIPPING_FEE;
        request.setAttribute("cartItems", cart.getItems());
        request.setAttribute("cartTotal", subtotal);
        request.setAttribute("discount", discount);
        request.setAttribute("discountAmount", discount);
        request.setAttribute("shippingFee", shippingFee);
        request.setAttribute("finalTotal", Math.max(0.0, subtotal - discount + shippingFee));
    }

    private int parseInt(String value, int defaultVal) {
        if (value == null || value.isBlank()) return defaultVal;
        try {
            return Integer.parseInt(value.trim());
        } catch (Exception e) {
            return defaultVal;
        }
    }
}
