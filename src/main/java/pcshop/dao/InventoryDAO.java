package pcshop.dao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import pcshop.business.enums.InventoryTransactionType;
import pcshop.business.inventory.InventoryTransaction;
import pcshop.business.product.ProductVariant;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class InventoryDAO {

    public static class InventoryStats {
        private final long totalSkus;
        private final long totalUnits;
        private final long lowStockCount;
        private final long outOfStockCount;
        private final long inactiveCount;
        private final double inventoryValue;

        public InventoryStats(long totalSkus,
                              long totalUnits,
                              long lowStockCount,
                              long outOfStockCount,
                              long inactiveCount,
                              double inventoryValue) {
            this.totalSkus = totalSkus;
            this.totalUnits = totalUnits;
            this.lowStockCount = lowStockCount;
            this.outOfStockCount = outOfStockCount;
            this.inactiveCount = inactiveCount;
            this.inventoryValue = inventoryValue;
        }

        public long getTotalSkus() {
            return totalSkus;
        }

        public long getTotalUnits() {
            return totalUnits;
        }

        public long getLowStockCount() {
            return lowStockCount;
        }

        public long getOutOfStockCount() {
            return outOfStockCount;
        }

        public long getInactiveCount() {
            return inactiveCount;
        }

        public double getInventoryValue() {
            return inventoryValue;
        }
    }

    public List<ProductVariant> findVariants(String keyword,
                                             Integer categoryId,
                                             String stockStatus,
                                             int lowStockThreshold) {
        EntityManager em = DBUtil.getEntityManager();
        try {
            StringBuilder jpql = new StringBuilder(
                    "SELECT v FROM ProductVariant v " +
                    "JOIN FETCH v.product p " +
                    "LEFT JOIN FETCH p.category c " +
                    "WHERE p.isActive = true "
            );
            Map<String, Object> params = new HashMap<>();

            if (keyword != null && !keyword.isBlank()) {
                jpql.append("AND (LOWER(v.sku) LIKE :kw OR LOWER(p.name) LIKE :kw OR LOWER(COALESCE(p.brand, '')) LIKE :kw) ");
                params.put("kw", "%" + keyword.trim().toLowerCase() + "%");
            }

            if (categoryId != null && categoryId > 0) {
                jpql.append("AND c.id = :categoryId ");
                params.put("categoryId", categoryId);
            }

            if (stockStatus != null) {
                switch (stockStatus) {
                    case "in_stock" -> {
                        jpql.append("AND v.isActive = true AND v.stockQuantity > :threshold ");
                        params.put("threshold", lowStockThreshold);
                    }
                    case "low_stock" -> {
                        jpql.append("AND v.isActive = true AND v.stockQuantity > 0 AND v.stockQuantity <= :threshold ");
                        params.put("threshold", lowStockThreshold);
                    }
                    case "out_of_stock" -> jpql.append("AND v.isActive = true AND v.stockQuantity = 0 ");
                    case "inactive" -> jpql.append("AND v.isActive = false ");
                    default -> {
                    }
                }
            }

            jpql.append("ORDER BY v.isActive DESC, v.stockQuantity ASC, p.name ASC, v.sku ASC");

            TypedQuery<ProductVariant> query = em.createQuery(jpql.toString(), ProductVariant.class);
            for (Map.Entry<String, Object> entry : params.entrySet()) {
                query.setParameter(entry.getKey(), entry.getValue());
            }

            List<ProductVariant> variants = query.getResultList();
            if (!variants.isEmpty()) {
                List<Integer> variantIds = variants.stream().map(ProductVariant::getId).toList();
                em.createQuery(
                                "SELECT DISTINCT v FROM ProductVariant v " +
                                "LEFT JOIN FETCH v.productImages " +
                                "WHERE v.id IN :ids",
                                ProductVariant.class)
                        .setParameter("ids", variantIds)
                        .getResultList();
            }
            return variants;
        } finally {
            em.close();
        }
    }

    public List<ProductVariant> findAllActiveProductVariants() {
        return findVariants(null, null, "all", 5);
    }

    public InventoryStats getSummaryStats(int lowStockThreshold) {
        EntityManager em = DBUtil.getEntityManager();
        try {
            Object[] row = em.createQuery(
                            "SELECT " +
                            "COUNT(v), " +
                            "COALESCE(SUM(CASE WHEN v.isActive = true THEN v.stockQuantity ELSE 0 END), 0), " +
                            "COALESCE(SUM(CASE WHEN v.isActive = true AND v.stockQuantity > 0 AND v.stockQuantity <= :threshold THEN 1 ELSE 0 END), 0), " +
                            "COALESCE(SUM(CASE WHEN v.isActive = true AND v.stockQuantity = 0 THEN 1 ELSE 0 END), 0), " +
                            "COALESCE(SUM(CASE WHEN v.isActive = false THEN 1 ELSE 0 END), 0), " +
                            "COALESCE(SUM(CASE WHEN v.isActive = true THEN v.price * v.stockQuantity ELSE 0.0 END), 0.0) " +
                            "FROM ProductVariant v JOIN v.product p " +
                            "WHERE p.isActive = true",
                            Object[].class)
                    .setParameter("threshold", lowStockThreshold)
                    .getSingleResult();

            return new InventoryStats(
                    ((Number) row[0]).longValue(),
                    ((Number) row[1]).longValue(),
                    ((Number) row[2]).longValue(),
                    ((Number) row[3]).longValue(),
                    ((Number) row[4]).longValue(),
                    ((Number) row[5]).doubleValue()
            );
        } finally {
            em.close();
        }
    }

    public List<InventoryTransaction> findTransactions(String keyword,
                                                       InventoryTransactionType type,
                                                       Integer variantId,
                                                       int limit) {
        EntityManager em = DBUtil.getEntityManager();
        try {
            StringBuilder jpql = new StringBuilder("SELECT t FROM InventoryTransaction t WHERE 1=1 ");
            Map<String, Object> params = new HashMap<>();

            if (keyword != null && !keyword.isBlank()) {
                jpql.append("AND (LOWER(COALESCE(t.sku, '')) LIKE :kw " +
                        "OR LOWER(COALESCE(t.productName, '')) LIKE :kw " +
                        "OR LOWER(COALESCE(t.referenceCode, '')) LIKE :kw " +
                        "OR LOWER(COALESCE(t.note, '')) LIKE :kw " +
                        "OR LOWER(COALESCE(t.performedBy, '')) LIKE :kw) ");
                params.put("kw", "%" + keyword.trim().toLowerCase() + "%");
            }

            if (type != null) {
                jpql.append("AND t.type = :type ");
                params.put("type", type);
            }

            if (variantId != null && variantId > 0) {
                jpql.append("AND t.productVariantId = :variantId ");
                params.put("variantId", variantId);
            }

            jpql.append("ORDER BY t.createdAt DESC, t.id DESC");

            TypedQuery<InventoryTransaction> query = em.createQuery(jpql.toString(), InventoryTransaction.class);
            for (Map.Entry<String, Object> entry : params.entrySet()) {
                query.setParameter(entry.getKey(), entry.getValue());
            }
            query.setMaxResults(Math.max(1, Math.min(limit, 500)));

            return query.getResultList();
        } finally {
            em.close();
        }
    }

    public void insertTransaction(InventoryTransaction tx, EntityManager em) {
        em.persist(tx);
    }

    public long countTransactions() {
        EntityManager em = DBUtil.getEntityManager();
        try {
            return em.createQuery("SELECT COUNT(t) FROM InventoryTransaction t", Long.class)
                    .getSingleResult();
        } finally {
            em.close();
        }
    }
}
