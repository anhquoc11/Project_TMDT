package pcshop.dao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.TypedQuery;
import pcshop.business.security.AuditLog;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AuditLogDAO {

    public void save(AuditLog log) {
        EntityManager em = DBUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            em.persist(log);
            tx.commit();
        } catch (Exception e) {
            if (tx.isActive()) tx.rollback();
            System.err.println("[AuditLogDAO] Không thể ghi nhật ký bảo mật: " + e.getMessage());
        } finally {
            em.close();
        }
    }

    public List<AuditLog> findLogs(String keyword, String severity, String action, int limit) {
        EntityManager em = DBUtil.getEntityManager();
        try {
            StringBuilder jpql = new StringBuilder("SELECT a FROM AuditLog a WHERE 1=1 ");
            Map<String, Object> params = new HashMap<>();

            if (keyword != null && !keyword.isBlank()) {
                jpql.append("AND (LOWER(COALESCE(a.actorName, '')) LIKE :kw "
                        + "OR LOWER(COALESCE(a.targetRef, '')) LIKE :kw "
                        + "OR LOWER(COALESCE(a.detail, '')) LIKE :kw "
                        + "OR LOWER(COALESCE(a.ipAddress, '')) LIKE :kw "
                        + "OR LOWER(a.action) LIKE :kw) ");
                params.put("kw", "%" + keyword.trim().toLowerCase() + "%");
            }
            if (severity != null && !severity.isBlank()) {
                jpql.append("AND a.severity = :severity ");
                params.put("severity", severity.trim().toUpperCase());
            }
            if (action != null && !action.isBlank()) {
                jpql.append("AND a.action = :action ");
                params.put("action", action.trim().toUpperCase());
            }

            jpql.append("ORDER BY a.createdAt DESC, a.id DESC");
            TypedQuery<AuditLog> q = em.createQuery(jpql.toString(), AuditLog.class);
            for (Map.Entry<String, Object> e : params.entrySet()) {
                q.setParameter(e.getKey(), e.getValue());
            }
            q.setMaxResults(Math.max(1, Math.min(limit, 500)));
            return q.getResultList();
        } finally {
            em.close();
        }
    }

    public long countBySeverity(String severity) {
        EntityManager em = DBUtil.getEntityManager();
        try {
            return em.createQuery("SELECT COUNT(a) FROM AuditLog a WHERE a.severity = :sev", Long.class)
                    .setParameter("sev", severity)
                    .getSingleResult();
        } finally {
            em.close();
        }
    }

    public long countAll() {
        EntityManager em = DBUtil.getEntityManager();
        try {
            return em.createQuery("SELECT COUNT(a) FROM AuditLog a", Long.class)
                    .getSingleResult();
        } finally {
            em.close();
        }
    }

    public List<String> findDistinctActions() {
        EntityManager em = DBUtil.getEntityManager();
        try {
            return em.createQuery("SELECT DISTINCT a.action FROM AuditLog a ORDER BY a.action ASC", String.class)
                    .getResultList();
        } finally {
            em.close();
        }
    }
}
