package pcshop.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.LockModeType;
import pcshop.business.enums.InventoryTransactionType;
import pcshop.business.enums.OrderStatus;
import pcshop.business.order.Cart;
import pcshop.business.order.LineItem;
import pcshop.business.order.Order;
import pcshop.business.order.Payment;
import pcshop.business.product.ProductVariant;
import pcshop.business.user.Customer;
import pcshop.business.voucher.Voucher;
import pcshop.dao.DBUtil;
import pcshop.dao.OrderDAO;
import pcshop.dao.VoucherDAO;
import pcshop.util.MailUtil;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class OrderService {

    private final OrderDAO orderDAO = new OrderDAO();
    private final VoucherDAO voucherDAO = new VoucherDAO();
    private final VoucherService voucherService = new VoucherService();
    private final InventoryService inventoryService = new InventoryService();

    public Order placeOrder(Customer customer,
                            Cart cart,
                            String receiverName,
                            String phone,
                            String shippingAddress,
                            String note,
                            String paymentMethod,
                            Voucher appliedVoucher,
                            double shippingFee) {

        if (cart == null || cart.getItems() == null || cart.getItems().isEmpty()) {
            throw new IllegalStateException("Giỏ hàng đang trống, không thể đặt hàng.");
        }

        EntityManager em = DBUtil.getEntityManager();
        EntityTransaction trans = em.getTransaction();

        try {
            trans.begin();

            double subtotal = cart.getTotalAmount();
            double discountAmount = 0.0;
            Voucher managedVoucher = null;

            if (appliedVoucher != null && appliedVoucher.getId() > 0) {
                managedVoucher = em.find(Voucher.class, appliedVoucher.getId(), LockModeType.PESSIMISTIC_WRITE);
                if (managedVoucher == null || !managedVoucher.isActive()) {
                    throw new IllegalStateException("Mã giảm giá không còn hiệu lực.");
                }
                if (managedVoucher.getUsageLimit() > 0 && managedVoucher.getUsedCount() >= managedVoucher.getUsageLimit()) {
                    throw new IllegalStateException("Mã giảm giá đã hết lượt sử dụng.");
                }
                // Xác thực lại đầy đủ điều kiện ngay trong transaction để tránh race condition
                voucherService.validateVoucher(managedVoucher.getCode(), subtotal, cart, shippingAddress);
                discountAmount = voucherService.calculateDiscount(managedVoucher, subtotal, shippingFee);
                managedVoucher.setUsedCount(managedVoucher.getUsedCount() + 1);
                voucherDAO.update(managedVoucher, em);
            }

            double finalTotal = Math.max(0.0, subtotal - discountAmount + shippingFee);

            Order order = new Order();
            order.setCreatedAt(new Date());
            order.setStatus(OrderStatus.PENDING);
            order.setReceiverName(receiverName);
            order.setPhone(phone);
            order.setShippingAddress(shippingAddress);
            order.setNote(note);
            order.setShippingFee(shippingFee);
            order.setDiscountAmount(discountAmount);
            order.setTotalAmount(finalTotal);
            order.setVoucher(managedVoucher);

            if (customer != null && customer.getId() > 0) {
                order.setCustomerId(customer.getId());
                Customer managedCustomer = em.find(Customer.class, customer.getId());
                if (managedCustomer != null) {
                    managedCustomer.setTotalSpent(managedCustomer.getTotalSpent() + finalTotal);
                    em.merge(managedCustomer);
                }
            } else {
                order.setCustomerId(0);
            }

            List<PendingStockMovement> stockMovements = new ArrayList<>();
            for (LineItem cartItem : cart.getItems()) {
                int variantId = cartItem.getProductVariantId();
                ProductVariant matchedVariant = null;
                if (variantId > 0) {
                    ProductVariant variant = em.find(ProductVariant.class, variantId, LockModeType.PESSIMISTIC_WRITE);
                    if (variant == null || !variant.isActive()) {
                        throw new IllegalStateException("Sản phẩm hiện đã ngừng kinh doanh.");
                    }
                    if (variant.getStockQuantity() < cartItem.getQuantity()) {
                        throw new IllegalStateException("Sản phẩm " + variant.getSku()
                                + " không đủ tồn kho (còn " + variant.getStockQuantity() + ").");
                    }
                    int before = variant.getStockQuantity();
                    int after = before - cartItem.getQuantity();
                    variant.setStockQuantity(after);
                    em.merge(variant);
                    stockMovements.add(new PendingStockMovement(variant, before, after));
                    matchedVariant = variant;
                }
                LineItem orderItem = new LineItem();
                orderItem.setProductVariantId(variantId);
                orderItem.setQuantity(cartItem.getQuantity());
                if (matchedVariant != null) {
                    orderItem.setUnitPrice(matchedVariant.getPrice());
                    orderItem.setCostPrice(matchedVariant.getCostPrice());
                    if (matchedVariant.getProduct() != null) {
                        orderItem.setProductName(matchedVariant.getProduct().getName());
                        if (matchedVariant.getProduct().getCategory() != null) {
                            orderItem.setCategoryName(matchedVariant.getProduct().getCategory().getName());
                        }
                    }
                } else {
                    orderItem.setUnitPrice(cartItem.getUnitPrice());
                    orderItem.setCostPrice(0.0);
                    if (cartItem.getProduct() != null) {
                        orderItem.setProductName(cartItem.getProduct().getName());
                        if (cartItem.getProduct().getCategory() != null) {
                            orderItem.setCategoryName(cartItem.getProduct().getCategory().getName());
                        }
                    }
                }
                orderItem.setOrder(order);
                order.getOrderItems().add(orderItem);
            }

            Payment payment = new Payment();
            payment.setProvider(paymentMethod != null ? paymentMethod : "COD");
            payment.setAmount(finalTotal);
            payment.setStatus("UNPAID");
            payment.setPaidAt(new Date());
            order.setPayment(payment);

            orderDAO.insert(order, em);
            em.flush();

            String buyerLabel = (customer != null && customer.getFullName() != null && !customer.getFullName().isBlank())
                    ? customer.getFullName()
                    : (receiverName != null && !receiverName.isBlank() ? receiverName : "Khách hàng");
            String orderRef = "ORD-#" + order.getId();
            for (PendingStockMovement mv : stockMovements) {
                inventoryService.recordMovementInTransaction(
                        em,
                        mv.variant,
                        InventoryTransactionType.SALE,
                        mv.before,
                        mv.after,
                        orderRef,
                        "Trừ tồn kho khi đặt đơn hàng",
                        buyerLabel
                );
            }

            trans.commit();

            String email = (customer != null && customer.getEmail() != null) ? customer.getEmail() : "";
            MailUtil.sendOrderConfirmation(email, receiverName, order.getId(), finalTotal);

            return order;
        } catch (Exception e) {
            if (trans.isActive()) {
                trans.rollback();
            }
            throw new RuntimeException("Đặt hàng thất bại: " + e.getMessage(), e);
        } finally {
            em.close();
        }
    }

    private record PendingStockMovement(ProductVariant variant, int before, int after) {
    }
}
