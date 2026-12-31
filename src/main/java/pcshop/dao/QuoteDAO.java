package pcshop.dao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import pcshop.business.pcbuilder.Quote;

import java.util.List;

public class QuoteDAO {

    public void save(Quote quote) {
        EntityManager em = DBUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            em.persist(quote);
            tx.commit();
        } catch (Exception e) {
            if (tx.isActive()) tx.rollback();
            throw e;
        } finally {
            em.close();
        }
    }

    public Quote findByCode(String quoteCode) {
        if (quoteCode == null || quoteCode.isBlank()) return null;
        EntityManager em = DBUtil.getEntityManager();
        try {
            List<Quote> list = em.createQuery(
                            "SELECT q FROM Quote q WHERE UPPER(q.quoteCode) = :code", Quote.class)
                    .setParameter("code", quoteCode.trim().toUpperCase())
                    .setMaxResults(1)
                    .getResultList();
            return list.isEmpty() ? null : list.get(0);
        } finally {
            em.close();
        }
    }
}
