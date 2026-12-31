package pcshop.business.security;

import jakarta.persistence.*;

import java.util.Date;

@Entity
@Table(
        name = "audit_logs",
        indexes = {
                @Index(name = "idx_audit_created_at", columnList = "created_at"),
                @Index(name = "idx_audit_action", columnList = "action"),
                @Index(name = "idx_audit_severity", columnList = "severity")
        }
)
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    @Column(nullable = false, length = 60)
    private String action;

    @Column(nullable = false, length = 20)
    private String severity = "INFO"; // INFO, WARN, SECURITY, ERROR

    @Column(name = "actor_id")
    private Integer actorId;

    @Column(name = "actor_name", length = 150)
    private String actorName;

    @Column(name = "ip_address", length = 64)
    private String ipAddress;

    @Column(name = "target_ref", length = 100)
    private String targetRef;

    @Column(columnDefinition = "TEXT")
    private String detail;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "created_at", nullable = false)
    private Date createdAt;

    public AuditLog() {
    }

    public AuditLog(String action,
                    String severity,
                    Integer actorId,
                    String actorName,
                    String ipAddress,
                    String targetRef,
                    String detail) {
        this.action = action;
        this.severity = severity != null ? severity : "INFO";
        this.actorId = actorId;
        this.actorName = actorName;
        this.ipAddress = ipAddress;
        this.targetRef = targetRef;
        this.detail = detail;
    }

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = new Date();
        }
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getSeverity() {
        return severity;
    }

    public void setSeverity(String severity) {
        this.severity = severity;
    }

    public Integer getActorId() {
        return actorId;
    }

    public void setActorId(Integer actorId) {
        this.actorId = actorId;
    }

    public String getActorName() {
        return actorName;
    }

    public void setActorName(String actorName) {
        this.actorName = actorName;
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public void setIpAddress(String ipAddress) {
        this.ipAddress = ipAddress;
    }

    public String getTargetRef() {
        return targetRef;
    }

    public void setTargetRef(String targetRef) {
        this.targetRef = targetRef;
    }

    public String getDetail() {
        return detail;
    }

    public void setDetail(String detail) {
        this.detail = detail;
    }

    public Date getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Date createdAt) {
        this.createdAt = createdAt;
    }
}
