package pcshop.business.analytics;

import jakarta.persistence.*;

import java.util.Date;

/**
 * Sự kiện hành vi người dùng và UTM attribution phục vụ phân tích phễu & traffic.
 */
@Entity
@Table(
        name = "tracking_events",
        indexes = {
                @Index(name = "idx_te_event_id", columnList = "event_id", unique = true),
                @Index(name = "idx_te_event_name", columnList = "event_name"),
                @Index(name = "idx_te_occurred_at", columnList = "occurred_at"),
                @Index(name = "idx_te_session_id", columnList = "session_id"),
                @Index(name = "idx_te_utm_source", columnList = "utm_source")
        }
)
public class TrackingEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @Column(name = "event_id", nullable = false, unique = true, length = 64)
    private String eventId;

    @Column(name = "event_name", nullable = false, length = 40)
    private String eventName;

    @Column(name = "session_id", length = 80)
    private String sessionId;

    @Column(name = "user_id")
    private Integer userId;

    @Column(name = "page_path", length = 255)
    private String pagePath;

    @Column(name = "product_id")
    private Integer productId;

    @Column(name = "variant_id")
    private Integer variantId;

    @Column(name = "component_type", length = 60)
    private String componentType;

    @Column(name = "component_count")
    private Integer componentCount;

    @Column(name = "event_value")
    private Double eventValue;

    @Column(length = 10)
    private String currency;

    @Column(name = "payment_method", length = 40)
    private String paymentMethod;

    @Column(name = "utm_source", length = 120)
    private String utmSource;

    @Column(name = "utm_medium", length = 120)
    private String utmMedium;

    @Column(name = "utm_campaign", length = 120)
    private String utmCampaign;

    @Column(name = "utm_content", length = 120)
    private String utmContent;

    @Column(name = "utm_term", length = 120)
    private String utmTerm;

    @Column(name = "ip_address", length = 64)
    private String ipAddress;

    @Column(name = "device_type", length = 20)
    private String deviceType;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "occurred_at", nullable = false)
    private Date occurredAt;

    public TrackingEvent() {
    }

    @PrePersist
    protected void onCreate() {
        if (occurredAt == null) {
            occurredAt = new Date();
        }
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getEventId() {
        return eventId;
    }

    public void setEventId(String eventId) {
        this.eventId = eventId;
    }

    public String getEventName() {
        return eventName;
    }

    public void setEventName(String eventName) {
        this.eventName = eventName;
    }

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    public String getPagePath() {
        return pagePath;
    }

    public void setPagePath(String pagePath) {
        this.pagePath = pagePath;
    }

    public Integer getProductId() {
        return productId;
    }

    public void setProductId(Integer productId) {
        this.productId = productId;
    }

    public Integer getVariantId() {
        return variantId;
    }

    public void setVariantId(Integer variantId) {
        this.variantId = variantId;
    }

    public String getComponentType() {
        return componentType;
    }

    public void setComponentType(String componentType) {
        this.componentType = componentType;
    }

    public Integer getComponentCount() {
        return componentCount;
    }

    public void setComponentCount(Integer componentCount) {
        this.componentCount = componentCount;
    }

    public Double getEventValue() {
        return eventValue;
    }

    public void setEventValue(Double eventValue) {
        this.eventValue = eventValue;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public String getUtmSource() {
        return utmSource;
    }

    public void setUtmSource(String utmSource) {
        this.utmSource = utmSource;
    }

    public String getUtmMedium() {
        return utmMedium;
    }

    public void setUtmMedium(String utmMedium) {
        this.utmMedium = utmMedium;
    }

    public String getUtmCampaign() {
        return utmCampaign;
    }

    public void setUtmCampaign(String utmCampaign) {
        this.utmCampaign = utmCampaign;
    }

    public String getUtmContent() {
        return utmContent;
    }

    public void setUtmContent(String utmContent) {
        this.utmContent = utmContent;
    }

    public String getUtmTerm() {
        return utmTerm;
    }

    public void setUtmTerm(String utmTerm) {
        this.utmTerm = utmTerm;
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public void setIpAddress(String ipAddress) {
        this.ipAddress = ipAddress;
    }

    public String getDeviceType() {
        return deviceType;
    }

    public void setDeviceType(String deviceType) {
        this.deviceType = deviceType;
    }

    public Date getOccurredAt() {
        return occurredAt;
    }

    public void setOccurredAt(Date occurredAt) {
        this.occurredAt = occurredAt;
    }
}
