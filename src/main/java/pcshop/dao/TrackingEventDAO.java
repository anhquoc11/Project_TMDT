package pcshop.dao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import pcshop.business.analytics.TrackingEvent;

/**
 * DAO lưu trữ và kiểm tra trùng lặp sự kiện tracking.
 */
public class TrackingEventDAO {

    /**
     * Lưu sự kiện mới, bỏ qua nếu event_id đã tồn tại để đảm bảo idempotent.
     */
    public boolean saveIfNotExists(TrackingEvent event) {
        if (event == null || event.getEventId() == null || event.getEventId().isBlank()) {
            return false;
        }
        EntityManager em = DBUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            Long existing = em.createQuery(
                            "SELECT COUNT(t) FROM TrackingEvent t WHERE t.eventId = :eid", Long.class)
                    .setParameter("eid", event.getEventId())
                    .getSingleResult();
            if (existing != null && existing > 0) {
                return false;
            }
            tx.begin();
            em.persist(event);
            tx.commit();
            return true;
        } catch (Exception e) {
            if (tx.isActive()) {
                tx.rollback();
            }
            System.err.println("[TrackingEventDAO] Lỗi lưu tracking event: " + e.getMessage());
            return false;
        } finally {
            em.close();
        }
    }
}
