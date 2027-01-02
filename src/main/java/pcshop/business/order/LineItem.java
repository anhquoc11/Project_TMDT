package pcshop.business.order;

import jakarta.persistence.*;
import pcshop.business.product.Product;

@Entity
@Table(name = "line_items")
public class LineItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    @Column(name = "product_variant_id", nullable = false)
    private int productVariantId;

    private int quantity;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id")
    private Order order;

    @Transient
    private Product product;

    @Column(name = "unit_price")
    private Double unitPrice;

    @Column(name = "cost_price")
    private Double costPrice;

    @Column(name = "product_name", length = 200)
    private String productName;

    @Column(name = "category_name", length = 100)
    private String categoryName;

    public LineItem() {
    }

    public LineItem(Product product, int quantity) {
        this.product = product;
        this.quantity = quantity;
        if (product != null) {
            if (product.getFirstActiveVariant() != null) {
                this.productVariantId = product.getFirstActiveVariant().getId();
                this.unitPrice = product.getFirstActiveVariant().getPrice();
            } else {
                this.unitPrice = product.getPrice();
            }
        }
    }

    public LineItem(Product product, int productVariantId, double unitPrice, int quantity) {
        this.product = product;
        this.productVariantId = productVariantId;
        this.unitPrice = unitPrice;
        this.quantity = quantity;
    }

    public double getSubtotal() {
        double price = getUnitPrice() > 0 ? getUnitPrice() : (product != null ? product.getPrice() : 0.0);
        return price * quantity;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getProductVariantId() {
        return productVariantId;
    }

    public void setProductVariantId(int productVariantId) {
        this.productVariantId = productVariantId;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public Order getOrder() {
        return order;
    }

    public void setOrder(Order order) {
        this.order = order;
    }

    public Product getProduct() {
        return product;
    }

    public void setProduct(Product product) {
        this.product = product;
    }

    public double getUnitPrice() {
        return unitPrice != null ? unitPrice : 0.0;
    }

    public void setUnitPrice(double unitPrice) {
        this.unitPrice = unitPrice;
    }

    public double getCostPrice() {
        return costPrice != null ? costPrice : 0.0;
    }

    public void setCostPrice(Double costPrice) {
        this.costPrice = costPrice;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }
}
