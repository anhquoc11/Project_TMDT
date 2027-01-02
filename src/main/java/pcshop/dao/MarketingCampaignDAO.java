package pcshop.dao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import pcshop.business.marketing.MarketingCampaign;

import java.util.List;
import java.util.Locale;

public class MarketingCampaignDAO {

    public List<MarketingCampaign> findAll() {
        EntityManager em = DBUtil.getEntityManager();
        try {
            return em.createQuery(
                            "SELECT c FROM MarketingCampaign c ORDER BY c.createdAt DESC, c.id DESC",
                            MarketingCampaign.class)
                    .getResultList();
        } finally {
            em.close();
        }
    }

    public MarketingCampaign findById(int id) {
        EntityManager em = DBUtil.getEntityManager();
        try {
            return em.find(MarketingCampaign.class, id);
        } finally {
            em.close();
        }
    }

    public boolean existsByUtmCampaign(String utmCampaign, Integer excludeId) {
        EntityManager em = DBUtil.getEntityManager();
        try {
            String jpql = "SELECT COUNT(c) FROM MarketingCampaign c WHERE LOWER(c.utmCampaign) = :name";
            if (excludeId != null) {
                jpql += " AND c.id <> :excludeId";
            }
            var query = em.createQuery(jpql, Long.class)
                    .setParameter("name", utmCampaign.trim().toLowerCase(Locale.ROOT));
            if (excludeId != null) {
                query.setParameter("excludeId", excludeId);
            }
            return query.getSingleResult() > 0;
        } finally {
            em.close();
        }
    }

    public void save(MarketingCampaign campaign) {
        EntityManager em = DBUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            if (campaign.getId() == null) {
                em.persist(campaign);
            } else {
                em.merge(campaign);
            }
            tx.commit();
        } catch (RuntimeException e) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw e;
        } finally {
            em.close();
        }
    }

    public boolean toggleActive(int id) {
        EntityManager em = DBUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            MarketingCampaign campaign = em.find(MarketingCampaign.class, id);
            if (campaign == null) {
                tx.rollback();
                return false;
            }
            campaign.setActive(!campaign.isActive());
            tx.commit();
            return true;
        } catch (RuntimeException e) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw e;
        } finally {
            em.close();
        }
    }
}
