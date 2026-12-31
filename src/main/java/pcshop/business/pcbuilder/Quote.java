package pcshop.business.pcbuilder;

import jakarta.persistence.*;

import java.util.Date;

@Entity
@Table(
        name = "quotes",
        indexes = {
                @Index(name = "idx_quote_code", columnList = "quote_code", unique = true),
                @Index(name = "idx_quote_created_at", columnList = "created_at")
        }
)
public class Quote {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    @Column(name = "quote_code", nullable = false, unique = true, length = 40)
    private String quoteCode;

    @Column(name = "created_by_user_id")
    private Integer createdByUserId;

    @Column(name = "created_by_name", length = 150)
    private String createdByName;

    @Column(name = "build_json", columnDefinition = "TEXT", nullable = false)
    private String buildJson;

    @Column(name = "items_snapshot", columnDefinition = "TEXT", nullable = false)
    private String itemsSnapshot;

    @Column(name = "total_price", nullable = false)
    private double totalPrice;

    @Column(name = "estimated_power_w", nullable = false)
    private int estimatedPowerW;

    @Column(name = "recommended_psu_w", nullable = false)
    private int recommendedPsuW;

    @Column(nullable = false)
    private boolean compatible;

    @Column(name = "hmac_signature", nullable = false, length = 128)
    private String hmacSignature;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "created_at", nullable = false)
    private Date createdAt;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "expires_at", nullable = false)
    private Date expiresAt;

    public Quote() {
    }

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = new Date();
        }
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getQuoteCode() { return quoteCode; }
    public void setQuoteCode(String quoteCode) { this.quoteCode = quoteCode; }

    public Integer getCreatedByUserId() { return createdByUserId; }
    public void setCreatedByUserId(Integer createdByUserId) { this.createdByUserId = createdByUserId; }

    public String getCreatedByName() { return createdByName; }
    public void setCreatedByName(String createdByName) { this.createdByName = createdByName; }

    public String getBuildJson() { return buildJson; }
    public void setBuildJson(String buildJson) { this.buildJson = buildJson; }

    public String getItemsSnapshot() { return itemsSnapshot; }
    public void setItemsSnapshot(String itemsSnapshot) { this.itemsSnapshot = itemsSnapshot; }

    public double getTotalPrice() { return totalPrice; }
    public void setTotalPrice(double totalPrice) { this.totalPrice = totalPrice; }

    public int getEstimatedPowerW() { return estimatedPowerW; }
    public void setEstimatedPowerW(int estimatedPowerW) { this.estimatedPowerW = estimatedPowerW; }

    public int getRecommendedPsuW() { return recommendedPsuW; }
    public void setRecommendedPsuW(int recommendedPsuW) { this.recommendedPsuW = recommendedPsuW; }

    public boolean isCompatible() { return compatible; }
    public void setCompatible(boolean compatible) { this.compatible = compatible; }

    public String getHmacSignature() { return hmacSignature; }
    public void setHmacSignature(String hmacSignature) { this.hmacSignature = hmacSignature; }

    public Date getCreatedAt() { return createdAt; }
    public void setCreatedAt(Date createdAt) { this.createdAt = createdAt; }

    public Date getExpiresAt() { return expiresAt; }
    public void setExpiresAt(Date expiresAt) { this.expiresAt = expiresAt; }
}
