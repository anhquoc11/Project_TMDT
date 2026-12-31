package pcshop.dao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import pcshop.business.order.Order;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PaymentDAO {

    public static class PaymentStats {
        private final long totalCount;
        private final long paidCount;
        private final long unpaidCount;
        private final long failedCount;
        private final double totalPaidAmount;

        public PaymentStats(long totalCount, long paidCount, long unpaidCount, long failedCount, double totalPaidAmount) {
            this.totalCount = totalCount;
            this.paidCount = paidCount;
            this.unpaidCount = unpaidCount;
            this.failedCount = failedCount;
            this.totalPaidAmount = totalPaidAmount;
        }

        public long getTotalCount() { return totalCount; }
        public long getPaidCount() { return paidCount; }
        public long getUnpaidCount() { return unpaidCount; }
        public long getFailedCount() { return failedCount; }
        public double getTotalPaidAmount() { return totalPaidAmount; }
    }

    public List<Order> findOrdersWithPayments(String keyword, String provider, String status, int limit) {
        EntityManager em = DBUtil.getEntityManager();
        try {
            StringBuilder jpql = new StringBuilder(
                    "SELECT o FROM Order o JOIN FETCH o.payment p WHERE 1=1 "
            );
            Map<String, Object> params = new HashMap<>();

            if (keyword != null && !keyword.isBlank()) {
                String kw = keyword.trim().toLowerCase();
                jpql.append("AND (LOWER(COALESCE(p.transactionCode, '')) LIKE :kw "
                        + "OR LOWER(COALESCE(o.receiverName, '')) LIKE :kw "
                        + "OR LOWER(COALESCE(o.phone, '')) LIKE :kw "
                        + "OR CAST(o.id AS string) LIKE :kw) ");
                params.put("kw", "%" + kw + "%");
            }
            if (provider != null && !provider.isBlank()) {
                jpql.append("AND UPPER(COALESCE(p.provider, '')) = :provider ");
                params.put("provider", provider.trim().toUpperCase());
            }
            if (status != null && !status.isBlank()) {
                jpql.append("AND UPPER(COALESCE(p.status, '')) = :status ");
                params.put("status", status.trim().toUpperCase());
            }

            jpql.append("ORDER BY o.createdAt DESC, o.id DESC");
            TypedQuery<Order> q = em.createQuery(jpql.toString(), Order.class);
            for (Map.Entry<String, Object> e : params.entrySet()) {
                q.setParameter(e.getKey(), e.getValue());
            }
            q.setMaxResults(Math.max(1, Math.min(limit, 300)));
            return q.getResultList();
        } finally {
            em.close();
        }
    }

    public PaymentStats getStats() {
        EntityManager em = DBUtil.getEntityManager();
        try {
            Object[] row = em.createQuery(
                    "SELECT COUNT(p), "
                    + "COALESCE(SUM(CASE WHEN UPPER(p.status) = 'PAID' THEN 1 ELSE 0 END), 0), "
                    + "COALESCE(SUM(CASE WHEN UPPER(p.status) = 'UNPAID' THEN 1 ELSE 0 END), 0), "
                    + "COALESCE(SUM(CASE WHEN UPPER(p.status) = 'FAILED' THEN 1 ELSE 0 END), 0), "
                    + "COALESCE(SUM(CASE WHEN UPPER(p.status) = 'PAID' THEN p.amount ELSE 0.0 END), 0.0) "
                    + "FROM Payment p",
                    Object[].class
            ).getSingleResult();
            return new PaymentStats(
                    ((Number) row[0]).longValue(),
                    ((Number) row[1]).longValue(),
                    ((Number) row[2]).longValue(),
                    ((Number) row[3]).longValue(),
                    ((Number) row[4]).doubleValue()
            );
        } finally {
            em.close();
        }
    }
}
