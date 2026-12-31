package pcshop.dao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.LockModeType;
import jakarta.persistence.TypedQuery;
import pcshop.business.enums.InventoryTransactionType;
import pcshop.business.inventory.InventoryTransaction;
import pcshop.business.product.PCComponent;
import pcshop.business.product.Peripheral;
import pcshop.business.product.Product;
import pcshop.business.product.ProductVariant;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ProductDAO {

    private final InventoryDAO inventoryDAO = new InventoryDAO();

    public List<Product> findProducts(String keyword, Integer categoryId, String type,
                                      Double minPrice, Double maxPrice, String sort, int page, int pageSize) {
        EntityManager em = DBUtil.getEntityManager();
        try {
            Map<String, Object> params = new HashMap<>();
            String whereClause = buildFilterWhereClause(keyword, categoryId, type, minPrice, maxPrice, params);
            String orderClause = buildOrderClause(sort);

            String jpql = "SELECT p FROM Product p " + whereClause + orderClause;
            TypedQuery<Product> query = em.createQuery(jpql, Product.class);
            for (Map.Entry<String, Object> entry : params.entrySet()) {
                query.setParameter(entry.getKey(), entry.getValue());
            }

            int offset = Math.max(0, (page - 1) * pageSize);
            query.setFirstResult(offset);
            query.setMaxResults(pageSize);

            List<Product> products = query.getResultList();
            loadProductDetails(em, products);
            return products;
        } finally {
            em.close();
        }
    }

    private String buildOrderClause(String sort) {
        if ("price_asc".equals(sort)) {
            return "ORDER BY (SELECT COALESCE(MIN(v.price), 0) FROM ProductVariant v WHERE v.product = p AND v.isActive = true) ASC, p.id DESC";
        }
        if ("price_desc".equals(sort)) {
            return "ORDER BY (SELECT COALESCE(MIN(v.price), 0) FROM ProductVariant v WHERE v.product = p AND v.isActive = true) DESC, p.id DESC";
        }
        if ("rating_desc".equals(sort)) {
            return "ORDER BY (SELECT COALESCE(AVG(r.rating), 0.0) FROM Review r WHERE r.product = p) DESC, p.id DESC";
        }
        return "ORDER BY p.id DESC";
    }

    public long countProducts(String keyword, Integer categoryId, String type,
                              Double minPrice, Double maxPrice) {
        EntityManager em = DBUtil.getEntityManager();
        try {
            Map<String, Object> params = new HashMap<>();
            String whereClause = buildFilterWhereClause(keyword, categoryId, type, minPrice, maxPrice, params);

            String jpql = "SELECT COUNT(p) FROM Product p " + whereClause;
            TypedQuery<Long> query = em.createQuery(jpql, Long.class);
            for (Map.Entry<String, Object> entry : params.entrySet()) {
                query.setParameter(entry.getKey(), entry.getValue());
            }
            return query.getSingleResult();
        } finally {
            em.close();
        }
    }

    private String buildFilterWhereClause(String keyword, Integer categoryId, String type,
                                          Double minPrice, Double maxPrice, Map<String, Object> params) {
        StringBuilder sb = new StringBuilder("WHERE p.isActive = true ");

        if (keyword != null && !keyword.isBlank()) {
            sb.append("AND (LOWER(p.name) LIKE :keyword OR LOWER(p.brand) LIKE :keyword ")
              .append("OR EXISTS (SELECT v FROM ProductVariant v WHERE v.product = p AND v.isActive = true AND LOWER(v.sku) LIKE :keyword)) ");
            params.put("keyword", "%" + keyword.trim().toLowerCase() + "%");
        }

        if (categoryId != null && categoryId > 0) {
            sb.append("AND p.category.id = :categoryId ");
            params.put("categoryId", categoryId);
        }

        if ("PCComponent".equals(type)) {
            sb.append("AND TYPE(p) = :productType ");
            params.put("productType", PCComponent.class);
        } else if ("Peripheral".equals(type)) {
            sb.append("AND TYPE(p) = :productType ");
            params.put("productType", Peripheral.class);
        }

        if (minPrice != null || maxPrice != null) {
            sb.append("AND EXISTS (SELECT v FROM ProductVariant v WHERE v.product = p AND v.isActive = true ");
            if (minPrice != null) {
                sb.append("AND v.price >= :minPrice ");
                params.put("minPrice", minPrice);
            }
            if (maxPrice != null) {
                sb.append("AND v.price <= :maxPrice ");
                params.put("maxPrice", maxPrice);
            }
            sb.append(") ");
        }

        return sb.toString();
    }

    public Product findByIdWithDetails(int id) {
        EntityManager em = DBUtil.getEntityManager();
        try {
            Product product = em.find(Product.class, id);
            if (product != null) {
                loadProductDetails(em, List.of(product));
            }
            return product;
        } finally {
            em.close();
        }
    }

    public Product findById(int id) {
        EntityManager em = DBUtil.getEntityManager();
        try {
            return em.find(Product.class, id);
        } finally {
            em.close();
        }
    }

    public List<Product> findAll() {
        EntityManager em = DBUtil.getEntityManager();
        try {
            List<Product> products = em.createQuery(
                            "SELECT p FROM Product p WHERE p.isActive = true ORDER BY p.id DESC",
                            Product.class)
                    .getResultList();
            loadProductDetails(em, products);
            return products;
        } finally {
            em.close();
        }
    }

    public List<PCComponent> findAllActiveComponents() {
        EntityManager em = DBUtil.getEntityManager();
        try {
            List<PCComponent> components = em.createQuery(
                            "SELECT c FROM PCComponent c WHERE c.isActive = true ORDER BY c.componentType ASC, c.id DESC",
                            PCComponent.class)
                    .getResultList();
            loadProductDetails(em, components);
            return components;
        } finally {
            em.close();
        }
    }

    private void loadProductDetails(EntityManager em, List<? extends Product> products) {
        if (products.isEmpty()) {
            return;
        }

        List<Integer> productIds = products.stream()
                .map(Product::getId)
                .toList();

        em.createQuery(
                        "SELECT DISTINCT p FROM Product p "
                                + "LEFT JOIN FETCH p.category "
                                + "LEFT JOIN FETCH p.variants "
                                + "WHERE p.id IN :productIds",
                        Product.class)
                .setParameter("productIds", productIds)
                .getResultList();

        em.createQuery(
                        "SELECT DISTINCT v FROM ProductVariant v "
                                + "LEFT JOIN FETCH v.productImages "
                                + "WHERE v.product.id IN :productIds",
                        ProductVariant.class)
                .setParameter("productIds", productIds)
                .getResultList();
    }

    public void save(Product product) {
        save(product, "Admin");
    }

    public void save(Product product, String performedBy) {
        EntityManager em = DBUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            em.persist(product);
            em.flush();
            String actor = (performedBy != null && !performedBy.isBlank()) ? performedBy.trim() : "Admin";
            if (product.getVariants() != null) {
                for (ProductVariant v : product.getVariants()) {
                    if (v.getStockQuantity() > 0) {
                        inventoryDAO.insertTransaction(new InventoryTransaction(
                                v.getId(),
                                v.getSku(),
                                product.getName(),
                                InventoryTransactionType.INITIAL,
                                0,
                                v.getStockQuantity(),
                                "NEW-PRD-#" + product.getId(),
                                "Tồn kho khởi tạo khi thêm sản phẩm",
                                actor
                        ), em);
                    }
                }
            }
            tx.commit();
        } catch (Exception e) {
            if (tx.isActive()) tx.rollback();
            throw e;
        } finally {
            em.close();
        }
    }

    public void update(Product product) {
        EntityManager em = DBUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            em.merge(product);
            tx.commit();
        } catch (Exception e) {
            if (tx.isActive()) tx.rollback();
            throw e;
        } finally {
            em.close();
        }
    }

    public void delete(int id) {
        EntityManager em = DBUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            Product product = em.find(Product.class, id);
            if (product != null) {
                em.remove(product);
            }
            tx.commit();
        } catch (Exception e) {
            if (tx.isActive()) tx.rollback();
            throw e;
        } finally {
            em.close();
        }
    }

    public void softDelete(int id) {
        EntityManager em = DBUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            Product product = em.find(Product.class, id);
            if (product != null) {
                product.setActive(false);
                em.merge(product);
            }
            tx.commit();
        } catch (Exception e) {
            if (tx.isActive()) tx.rollback();
            throw e;
        } finally {
            em.close();
        }
    }

    public boolean existsBySku(String sku, Integer excludeVariantId) {
        if (sku == null || sku.isBlank()) return false;
        EntityManager em = DBUtil.getEntityManager();
        try {
            String jpql = "SELECT COUNT(v) FROM ProductVariant v WHERE LOWER(v.sku) = :sku";
            if (excludeVariantId != null) {
                jpql += " AND v.id <> :excludeId";
            }
            TypedQuery<Long> query = em.createQuery(jpql, Long.class)
                    .setParameter("sku", sku.trim().toLowerCase());
            if (excludeVariantId != null) {
                query.setParameter("excludeId", excludeVariantId);
            }
            return query.getSingleResult() > 0;
        } finally {
            em.close();
        }
    }

    public List<ProductVariant> findLowStockVariants(int threshold) {
        EntityManager em = DBUtil.getEntityManager();
        try {
            return em.createQuery(
                            "SELECT v FROM ProductVariant v JOIN FETCH v.product p " +
                            "WHERE v.stockQuantity <= :threshold AND v.isActive = true AND p.isActive = true " +
                            "ORDER BY v.stockQuantity ASC",
                            ProductVariant.class)
                    .setParameter("threshold", threshold)
                    .getResultList();
        } finally {
            em.close();
        }
    }

    public long countAll() {
        EntityManager em = DBUtil.getEntityManager();
        try {
            return em.createQuery("SELECT COUNT(p) FROM Product p WHERE p.isActive = true", Long.class)
                    .getSingleResult();
        } finally {
            em.close();
        }
    }

    public ProductVariant findVariantById(int variantId) {
        EntityManager em = DBUtil.getEntityManager();
        try {
            ProductVariant variant = em.find(ProductVariant.class, variantId);
            if (variant != null) {
                variant.getProductImages().size();
                if (variant.getProduct() != null) {
                    variant.getProduct().getName();
                }
            }
            return variant;
        } finally {
            em.close();
        }
    }

    public void addVariantToProduct(int productId, ProductVariant variant, String performedBy) {
        EntityManager em = DBUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            Product product = em.find(Product.class, productId);
            if (product != null) {
                product.addVariant(variant);
                em.persist(variant);
                em.flush();
                if (variant.getStockQuantity() > 0) {
                    String actor = (performedBy != null && !performedBy.isBlank()) ? performedBy.trim() : "Admin";
                    inventoryDAO.insertTransaction(new InventoryTransaction(
                            variant.getId(),
                            variant.getSku(),
                            product.getName(),
                            InventoryTransactionType.INITIAL,
                            0,
                            variant.getStockQuantity(),
                            "NEW-VAR-#" + variant.getId(),
                            "Tồn kho khởi tạo khi thêm biến thể",
                            actor
                    ), em);
                }
            }
            tx.commit();
        } catch (Exception e) {
            if (tx.isActive()) tx.rollback();
            throw e;
        } finally {
            em.close();
        }
    }

    public void updateVariant(ProductVariant variant) {
        updateVariant(variant, "Admin");
    }

    public void updateVariant(ProductVariant variant, String performedBy) {
        EntityManager em = DBUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            ProductVariant existing = em.find(ProductVariant.class, variant.getId(), LockModeType.PESSIMISTIC_WRITE);
            int oldStock = existing != null ? existing.getStockQuantity() : variant.getStockQuantity();
            String productName = (existing != null && existing.getProduct() != null)
                    ? existing.getProduct().getName()
                    : (variant.getProduct() != null ? variant.getProduct().getName() : "");

            em.merge(variant);

            if (existing != null && oldStock != variant.getStockQuantity()) {
                String actor = (performedBy != null && !performedBy.isBlank()) ? performedBy.trim() : "Admin";
                inventoryDAO.insertTransaction(new InventoryTransaction(
                        variant.getId(),
                        variant.getSku(),
                        productName,
                        InventoryTransactionType.ADJUSTMENT,
                        oldStock,
                        variant.getStockQuantity(),
                        "PRD-EDIT-#" + variant.getId(),
                        "Cập nhật tồn kho từ trang quản lý sản phẩm",
                        actor
                ), em);
            }
            tx.commit();
        } catch (Exception e) {
            if (tx.isActive()) tx.rollback();
            throw e;
        } finally {
            em.close();
        }
    }

    public void deleteVariant(int variantId) {
        EntityManager em = DBUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            ProductVariant variant = em.find(ProductVariant.class, variantId);
            if (variant != null) {
                Product product = variant.getProduct();
                if (product != null) {
                    product.getVariants().remove(variant);
                    variant.setProduct(null);
                }
                em.remove(variant);
            }
            tx.commit();
        } catch (Exception e) {
            if (tx.isActive()) tx.rollback();
            throw e;
        } finally {
            em.close();
        }
    }
}
