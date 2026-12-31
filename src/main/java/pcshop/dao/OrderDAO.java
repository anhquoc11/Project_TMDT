package pcshop.dao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.LockModeType;
import pcshop.business.enums.InventoryTransactionType;
import pcshop.business.enums.OrderStatus;
import pcshop.business.inventory.InventoryTransaction;
import pcshop.business.order.LineItem;
import pcshop.business.order.Order;
import pcshop.business.product.ProductVariant;

import java.util.List;

public class OrderDAO {

    private final InventoryDAO inventoryDAO = new InventoryDAO();

    public List<Order> findAll() {
        EntityManager em = DBUtil.getEntityManager();
        try {
            List<Order> orders = em.createQuery("SELECT o FROM Order o ORDER BY o.createdAt DESC", Order.class)
                    .getResultList();
            for (Order o : orders) {
                if (o.getPayment() != null) {
                    o.getPayment().getAmount();
                }
                o.getOrderItems().size();
            }
            return orders;
        } finally {
            em.close();
        }
    }

    public Order findById(int id) {
        EntityManager em = DBUtil.getEntityManager();
        try {
            Order o = em.find(Order.class, id);
            if (o != null) {
                if (o.getPayment() != null) {
                    o.getPayment().getAmount();
                }
                o.getOrderItems().size();
            }
            return o;
        } finally {
            em.close();
        }
    }

    public void updateStatus(int orderId, OrderStatus newStatus) {
        updateStatus(orderId, newStatus, "Admin");
    }

    public void updateStatus(int orderId, OrderStatus newStatus, String performedBy) {
        EntityManager em = DBUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            Order order = em.find(Order.class, orderId);
            if (order != null) {
                OrderStatus oldStatus = order.getStatus();
                if (!isValidTransition(oldStatus, newStatus)) {
                    throw new IllegalStateException(
                            "Không thể chuyển trạng thái từ " + oldStatus + " sang " + newStatus);
                }
                if ((newStatus == OrderStatus.CANCELLED || newStatus == OrderStatus.RETURNED)
                        && oldStatus != OrderStatus.CANCELLED && oldStatus != OrderStatus.RETURNED) {
                    String note = (newStatus == OrderStatus.CANCELLED)
                            ? "Hoàn kho do hủy đơn hàng"
                            : "Hoàn kho do trả hàng";
                    String actor = (performedBy != null && !performedBy.isBlank()) ? performedBy.trim() : "Admin";
                    for (LineItem item : order.getOrderItems()) {
                        ProductVariant variant = em.find(
                                ProductVariant.class, item.getProductVariantId(), LockModeType.PESSIMISTIC_WRITE);
                        if (variant != null) {
                            int before = variant.getStockQuantity();
                            int after = before + item.getQuantity();
                            variant.setStockQuantity(after);
                            em.merge(variant);

                            String productName = (variant.getProduct() != null) ? variant.getProduct().getName() : "";
                            inventoryDAO.insertTransaction(new InventoryTransaction(
                                    variant.getId(),
                                    variant.getSku(),
                                    productName,
                                    InventoryTransactionType.RETURN,
                                    before,
                                    after,
                                    "ORD-#" + order.getId(),
                                    note,
                                    actor
                            ), em);
                        }
                    }
                }
                order.setStatus(newStatus);
                em.merge(order);
            }
            tx.commit();
        } catch (Exception e) {
            if (tx.isActive()) tx.rollback();
            throw e;
        } finally {
            em.close();
        }
    }

    public boolean isValidTransition(OrderStatus from, OrderStatus to) {
        if (from == to) return true;
        return switch (from) {
            case PENDING -> to == OrderStatus.CONFIRMED || to == OrderStatus.CANCELLED;
            case CONFIRMED -> to == OrderStatus.SHIPPING || to == OrderStatus.CANCELLED;
            case SHIPPING -> to == OrderStatus.DELIVERED || to == OrderStatus.RETURNED;
            case DELIVERED -> to == OrderStatus.RETURNED;
            case CANCELLED, RETURNED -> false;
        };
    }

    public void insert(Order order, EntityManager em) {
        em.persist(order);
    }

    public List<Order> findByCustomerId(int customerId) {
        EntityManager em = DBUtil.getEntityManager();
        try {
            return em.createQuery(
                            "SELECT o FROM Order o WHERE o.customerId = :customerId ORDER BY o.createdAt DESC",
                            Order.class)
                    .setParameter("customerId", customerId)
                    .getResultList();
        } finally {
            em.close();
        }
    }

    public long countAll() {
        EntityManager em = DBUtil.getEntityManager();
        try {
            return em.createQuery("SELECT COUNT(o) FROM Order o", Long.class)
                    .getSingleResult();
        } finally {
            em.close();
        }
    }

    public long countByStatus(OrderStatus status) {
        EntityManager em = DBUtil.getEntityManager();
        try {
            return em.createQuery("SELECT COUNT(o) FROM Order o WHERE o.status = :status", Long.class)
                    .setParameter("status", status)
                    .getSingleResult();
        } finally {
            em.close();
        }
    }

    public double getTotalRevenue() {
        EntityManager em = DBUtil.getEntityManager();
        try {
            Double sum = em.createQuery(
                            "SELECT COALESCE(SUM(o.payment.amount), 0.0) FROM Order o WHERE o.status = :status",
                            Double.class)
                    .setParameter("status", OrderStatus.DELIVERED)
                    .getSingleResult();
            return sum != null ? sum : 0.0;
        } finally {
            em.close();
        }
    }
}
