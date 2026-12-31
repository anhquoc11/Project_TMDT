package pcshop.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.LockModeType;
import pcshop.business.enums.InventoryTransactionType;
import pcshop.business.inventory.InventoryTransaction;
import pcshop.business.product.ProductVariant;
import pcshop.dao.DBUtil;
import pcshop.dao.InventoryDAO;

import java.util.List;

public class InventoryService {

    public static final int DEFAULT_LOW_STOCK_THRESHOLD = 5;

    private final InventoryDAO inventoryDAO = new InventoryDAO();

    public ProductVariant adjustStock(int variantId,
                                      InventoryTransactionType type,
                                      int quantity,
                                      String referenceCode,
                                      String note,
                                      String performedBy) {
        if (variantId <= 0) {
            throw new IllegalArgumentException("Biến thể sản phẩm không hợp lệ.");
        }
        if (type != InventoryTransactionType.IMPORT
                && type != InventoryTransactionType.EXPORT
                && type != InventoryTransactionType.ADJUSTMENT) {
            throw new IllegalArgumentException("Loại thao tác kho không hợp lệ.");
        }
        if (type == InventoryTransactionType.ADJUSTMENT) {
            if (quantity < 0) {
                throw new IllegalArgumentException("Số lượng kiểm kê phải >= 0.");
            }
        } else if (quantity <= 0) {
            throw new IllegalArgumentException("Số lượng nhập/xuất kho phải > 0.");
        }

        EntityManager em = DBUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();

            ProductVariant variant = em.find(ProductVariant.class, variantId, LockModeType.PESSIMISTIC_WRITE);
            if (variant == null) {
                throw new IllegalStateException("Không tìm thấy biến thể sản phẩm #" + variantId + ".");
            }

            int before = variant.getStockQuantity();
            int after = switch (type) {
                case IMPORT -> before + quantity;
                case EXPORT -> before - quantity;
                case ADJUSTMENT -> quantity;
                default -> before;
            };

            if (after < 0) {
                throw new IllegalStateException(
                        "Không thể xuất " + quantity + " sản phẩm cho SKU " + variant.getSku()
                                + " (tồn kho hiện tại chỉ còn " + before + ").");
            }
            if (after == before) {
                throw new IllegalStateException(
                        "Số lượng tồn kho sau kiểm kê không thay đổi (" + before + ").");
            }

            variant.setStockQuantity(after);
            em.merge(variant);

            String productName = (variant.getProduct() != null) ? variant.getProduct().getName() : "";
            String cleanRef = trimToNull(referenceCode);
            String cleanNote = trimToNull(note);
            String actor = (performedBy != null && !performedBy.isBlank()) ? performedBy.trim() : "Admin";

            InventoryTransaction log = new InventoryTransaction(
                    variant.getId(),
                    variant.getSku(),
                    productName,
                    type,
                    before,
                    after,
                    cleanRef,
                    cleanNote,
                    actor
            );
            inventoryDAO.insertTransaction(log, em);

            tx.commit();
            return variant;
        } catch (RuntimeException e) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw e;
        } finally {
            em.close();
        }
    }

    public ProductVariant toggleVariantActive(int variantId) {
        EntityManager em = DBUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            ProductVariant variant = em.find(ProductVariant.class, variantId, LockModeType.PESSIMISTIC_WRITE);
            if (variant == null) {
                throw new IllegalStateException("Không tìm thấy biến thể sản phẩm #" + variantId + ".");
            }
            variant.setActive(!variant.isActive());
            em.merge(variant);
            tx.commit();
            return variant;
        } catch (RuntimeException e) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw e;
        } finally {
            em.close();
        }
    }

    public void recordMovementInTransaction(EntityManager em,
                                            ProductVariant variant,
                                            InventoryTransactionType type,
                                            int quantityBefore,
                                            int quantityAfter,
                                            String referenceCode,
                                            String note,
                                            String performedBy) {
        if (variant == null || quantityBefore == quantityAfter) {
            return;
        }
        String productName = (variant.getProduct() != null) ? variant.getProduct().getName() : "";
        String actor = (performedBy != null && !performedBy.isBlank()) ? performedBy.trim() : "Hệ thống";
        InventoryTransaction log = new InventoryTransaction(
                variant.getId(),
                variant.getSku(),
                productName,
                type,
                quantityBefore,
                quantityAfter,
                trimToNull(referenceCode),
                trimToNull(note),
                actor
        );
        inventoryDAO.insertTransaction(log, em);
    }

    public String buildInventoryCsv(List<ProductVariant> variants, int lowStockThreshold) {
        StringBuilder sb = new StringBuilder();
        sb.append('\uFEFF'); // UTF-8 BOM for Excel
        sb.append("SKU,Sản phẩm,Hãng,Danh mục,Giá bán (VND),Tồn kho,Giá trị tồn (VND),Trạng thái\r\n");

        for (ProductVariant v : variants) {
            String productName = v.getProduct() != null ? v.getProduct().getName() : "";
            String brand = v.getProduct() != null && v.getProduct().getBrand() != null ? v.getProduct().getBrand() : "";
            String category = v.getProduct() != null && v.getProduct().getCategory() != null
                    ? v.getProduct().getCategory().getName() : "";
            String status;
            if (!v.isActive()) {
                status = "Ngừng bán";
            } else if (v.getStockQuantity() == 0) {
                status = "Hết hàng";
            } else if (v.getStockQuantity() <= lowStockThreshold) {
                status = "Sắp hết";
            } else {
                status = "Còn hàng";
            }
            double stockValue = v.getPrice() * v.getStockQuantity();

            sb.append(csvCell(v.getSku())).append(',')
                    .append(csvCell(productName)).append(',')
                    .append(csvCell(brand)).append(',')
                    .append(csvCell(category)).append(',')
                    .append(Math.round(v.getPrice())).append(',')
                    .append(v.getStockQuantity()).append(',')
                    .append(Math.round(stockValue)).append(',')
                    .append(csvCell(status))
                    .append("\r\n");
        }
        return sb.toString();
    }

    private String csvCell(String value) {
        if (value == null) return "";
        String escaped = value.replace("\"", "\"\"");
        if (escaped.contains(",") || escaped.contains("\"") || escaped.contains("\n") || escaped.contains("\r")) {
            return "\"" + escaped + "\"";
        }
        return escaped;
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) return null;
        return value.trim();
    }
}
