package pcshop.dao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;

import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * DAO truy vấn dữ liệu phân tích (KPI, doanh thu, biên lợi nhuận, cặp mua kèm, funnel, UTM, bảo mật).
 * Tách biệt hoàn toàn khỏi các DAO nghiệp vụ của SV1.
 */
public class AnalyticsDAO {

    public Map<String, Object> getOrderKpis(Date from, Date to) {
        EntityManager em = DBUtil.getEntityManager();
        Map<String, Object> result = new LinkedHashMap<>();
        try {
            String sql = """
                    SELECT
                        COUNT(DISTINCT o.id) AS valid_orders,
                        COALESCE(SUM(o.total_amount), 0) AS revenue,
                        COALESCE((
                            SELECT COUNT(*) FROM orders o2
                            WHERE o2.created_at >= :from AND o2.created_at < :to
                              AND o2.status = 'PENDING'
                        ), 0) AS pending_orders,
                        COALESCE((
                            SELECT COUNT(*) FROM orders o3
                            WHERE o3.created_at >= :from AND o3.created_at < :to
                              AND o3.status IN ('CANCELLED', 'RETURNED')
                        ), 0) AS cancelled_orders
                    FROM orders o
                    WHERE o.created_at >= :from AND o.created_at < :to
                      AND o.status NOT IN ('CANCELLED', 'RETURNED')
                    """;
            Object[] row = (Object[]) em.createNativeQuery(sql)
                    .setParameter("from", from)
                    .setParameter("to", to)
                    .getSingleResult();

            long validOrders = toLong(row[0]);
            double revenue = toDouble(row[1]);
            long pendingOrders = toLong(row[2]);
            long cancelledOrders = toLong(row[3]);

            String costSql = """
                    SELECT
                        COALESCE(SUM(COALESCE(li.unit_price, pv.price, 0) * li.quantity), 0) AS gross_sales,
                        COALESCE(SUM(COALESCE(li.cost_price, pv.cost_price, 0) * li.quantity), 0) AS total_cost
                    FROM line_items li
                    JOIN orders o ON o.id = li.order_id
                    LEFT JOIN product_variants pv ON pv.id = li.product_variant_id
                    WHERE o.created_at >= :from AND o.created_at < :to
                      AND o.status NOT IN ('CANCELLED', 'RETURNED')
                    """;
            Object[] costRow = (Object[]) em.createNativeQuery(costSql)
                    .setParameter("from", from)
                    .setParameter("to", to)
                    .getSingleResult();

            double grossSales = toDouble(costRow[0]);
            double totalCost = toDouble(costRow[1]);
            double grossProfit = revenue - totalCost;
            double marginPct = revenue > 0 ? (grossProfit / revenue) * 100.0 : 0.0;
            double aov = validOrders > 0 ? revenue / validOrders : 0.0;

            result.put("validOrders", validOrders);
            result.put("pendingOrders", pendingOrders);
            result.put("cancelledOrders", cancelledOrders);
            result.put("revenue", revenue);
            result.put("grossSales", grossSales);
            result.put("totalCost", totalCost);
            result.put("grossProfit", grossProfit);
            result.put("marginPct", marginPct);
            result.put("aov", aov);
            return result;
        } finally {
            em.close();
        }
    }

    public List<Map<String, Object>> getRevenueSeries(Date from, Date to, boolean groupByWeek) {
        EntityManager em = DBUtil.getEntityManager();
        try {
            String periodExpr = groupByWeek
                    ? "TO_CHAR(DATE_TRUNC('week', o.created_at), 'YYYY-MM-DD')"
                    : "TO_CHAR(o.created_at, 'YYYY-MM-DD')";

            String sql = """
                    SELECT
                        %s AS period_label,
                        COUNT(DISTINCT o.id) AS orders_count,
                        COALESCE(SUM(o.total_amount), 0) AS revenue,
                        COALESCE(SUM(item_costs.order_cost), 0) AS cost
                    FROM orders o
                    LEFT JOIN (
                        SELECT li.order_id,
                               SUM(COALESCE(li.cost_price, pv.cost_price, 0) * li.quantity) AS order_cost
                        FROM line_items li
                        LEFT JOIN product_variants pv ON pv.id = li.product_variant_id
                        GROUP BY li.order_id
                    ) item_costs ON item_costs.order_id = o.id
                    WHERE o.created_at >= :from AND o.created_at < :to
                      AND o.status NOT IN ('CANCELLED', 'RETURNED')
                    GROUP BY period_label
                    ORDER BY period_label ASC
                    """.formatted(periodExpr);

            @SuppressWarnings("unchecked")
            List<Object[]> rows = em.createNativeQuery(sql)
                    .setParameter("from", from)
                    .setParameter("to", to)
                    .getResultList();

            List<Map<String, Object>> series = new ArrayList<>();
            for (Object[] r : rows) {
                double rev = toDouble(r[2]);
                double cost = toDouble(r[3]);
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("label", String.valueOf(r[0]));
                item.put("orders", toLong(r[1]));
                item.put("revenue", rev);
                item.put("cost", cost);
                item.put("profit", rev - cost);
                series.add(item);
            }
            return series;
        } finally {
            em.close();
        }
    }

    public List<Map<String, Object>> getCategoryMargin(Date from, Date to) {
        EntityManager em = DBUtil.getEntityManager();
        try {
            String sql = """
                    SELECT
                        COALESCE(NULLIF(li.category_name, ''), c.name, 'Khác') AS cat_name,
                        COALESCE(SUM(li.quantity), 0) AS units_sold,
                        COALESCE(SUM(COALESCE(li.unit_price, pv.price, 0) * li.quantity), 0) AS revenue,
                        COALESCE(SUM(COALESCE(li.cost_price, pv.cost_price, 0) * li.quantity), 0) AS cost
                    FROM line_items li
                    JOIN orders o ON o.id = li.order_id
                    LEFT JOIN product_variants pv ON pv.id = li.product_variant_id
                    LEFT JOIN products p ON p.id = pv.product_id
                    LEFT JOIN categories c ON c.id = p.category_id
                    WHERE o.created_at >= :from AND o.created_at < :to
                      AND o.status NOT IN ('CANCELLED', 'RETURNED')
                    GROUP BY cat_name
                    ORDER BY revenue DESC
                    """;

            @SuppressWarnings("unchecked")
            List<Object[]> rows = em.createNativeQuery(sql)
                    .setParameter("from", from)
                    .setParameter("to", to)
                    .getResultList();

            List<Map<String, Object>> list = new ArrayList<>();
            for (Object[] r : rows) {
                double rev = toDouble(r[2]);
                double cost = toDouble(r[3]);
                double profit = rev - cost;
                double marginPct = rev > 0 ? (profit / rev) * 100.0 : 0.0;
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("category", String.valueOf(r[0]));
                item.put("unitsSold", toLong(r[1]));
                item.put("revenue", rev);
                item.put("cost", cost);
                item.put("profit", profit);
                item.put("marginPct", marginPct);
                list.add(item);
            }
            return list;
        } finally {
            em.close();
        }
    }

    /**
     * Truy vấn các cặp linh kiện thường xuyên xuất hiện trong cùng một đơn hàng.
     * Loại bỏ cặp trùng trong cùng đơn bằng điều kiện p1.id < p2.id.
     */
    public List<Map<String, Object>> getCoPurchasedPairs(Date from, Date to, int limit) {
        EntityManager em = DBUtil.getEntityManager();
        try {
            String sql = """
                    SELECT
                        p1.id AS source_id,
                        COALESCE(NULLIF(p1.name, ''), 'SP #' || p1.id) AS source_name,
                        COALESCE(c1.name, 'Linh kiện') AS source_cat,
                        p2.id AS target_id,
                        COALESCE(NULLIF(p2.name, ''), 'SP #' || p2.id) AS target_name,
                        COALESCE(c2.name, 'Linh kiện') AS target_cat,
                        COUNT(DISTINCT o.id) AS pair_count
                    FROM orders o
                    JOIN line_items li1 ON li1.order_id = o.id
                    JOIN line_items li2 ON li2.order_id = o.id
                    JOIN product_variants pv1 ON pv1.id = li1.product_variant_id
                    JOIN product_variants pv2 ON pv2.id = li2.product_variant_id
                    JOIN products p1 ON p1.id = pv1.product_id
                    JOIN products p2 ON p2.id = pv2.product_id
                    LEFT JOIN categories c1 ON c1.id = p1.category_id
                    LEFT JOIN categories c2 ON c2.id = p2.category_id
                    WHERE o.created_at >= :from AND o.created_at < :to
                      AND o.status NOT IN ('CANCELLED', 'RETURNED')
                      AND p1.id < p2.id
                    GROUP BY p1.id, p1.name, c1.name, p2.id, p2.name, c2.name
                    ORDER BY pair_count DESC, p1.id ASC
                    """;

            Query q = em.createNativeQuery(sql)
                    .setParameter("from", from)
                    .setParameter("to", to);
            q.setMaxResults(Math.max(1, Math.min(limit, 50)));

            @SuppressWarnings("unchecked")
            List<Object[]> rows = q.getResultList();

            List<Map<String, Object>> pairs = new ArrayList<>();
            for (Object[] r : rows) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("sourceId", toLong(r[0]));
                row.put("sourceName", String.valueOf(r[1]));
                row.put("sourceCategory", String.valueOf(r[2]));
                row.put("targetId", toLong(r[3]));
                row.put("targetName", String.valueOf(r[4]));
                row.put("targetCategory", String.valueOf(r[5]));
                row.put("count", toLong(r[6]));
                pairs.add(row);
            }
            return pairs;
        } finally {
            em.close();
        }
    }

    public Map<String, Long> getFunnelCounts(Date from, Date to) {
        EntityManager em = DBUtil.getEntityManager();
        Map<String, Long> counts = new LinkedHashMap<>();
        try {
            String sql = """
                    SELECT
                        t.event_name,
                        COUNT(DISTINCT COALESCE(NULLIF(t.session_id, ''), t.event_id)) AS unique_sessions
                    FROM tracking_events t
                    WHERE t.occurred_at >= :from AND t.occurred_at < :to
                    GROUP BY t.event_name
                    """;
            @SuppressWarnings("unchecked")
            List<Object[]> rows = em.createNativeQuery(sql)
                    .setParameter("from", from)
                    .setParameter("to", to)
                    .getResultList();
            for (Object[] r : rows) {
                counts.put(String.valueOf(r[0]), toLong(r[1]));
            }
            return counts;
        } finally {
            em.close();
        }
    }

    /**
     * Đếm số phiên (session_id) vừa có sự kiện build_started vừa có purchase sau đó trong cùng kỳ.
     */
    public long countBuildConvertedSessions(Date from, Date to) {
        EntityManager em = DBUtil.getEntityManager();
        try {
            String sql = """
                    SELECT COUNT(DISTINCT b.session_id)
                    FROM tracking_events b
                    JOIN tracking_events p ON p.session_id = b.session_id
                    WHERE b.occurred_at >= :from AND b.occurred_at < :to
                      AND p.occurred_at >= :from AND p.occurred_at < :to
                      AND b.session_id IS NOT NULL AND b.session_id <> ''
                      AND b.event_name = 'build_started'
                      AND p.event_name = 'purchase'
                      AND p.occurred_at >= b.occurred_at
                    """;
            Object val = em.createNativeQuery(sql)
                    .setParameter("from", from)
                    .setParameter("to", to)
                    .getSingleResult();
            return toLong(val);
        } finally {
            em.close();
        }
    }

    public List<Map<String, Object>> getUtmTraffic(Date from, Date to) {
        EntityManager em = DBUtil.getEntityManager();
        try {
            String sql = """
                    SELECT
                        COALESCE(NULLIF(t.utm_source, ''), 'Direct / Organic') AS source,
                        COALESCE(NULLIF(t.utm_medium, ''), '-') AS medium,
                        COALESCE(NULLIF(t.utm_campaign, ''), '-') AS campaign,
                        COUNT(DISTINCT COALESCE(NULLIF(t.session_id, ''), t.event_id)) AS sessions,
                        COUNT(DISTINCT CASE WHEN t.event_name = 'share_configuration'
                            THEN COALESCE(NULLIF(t.session_id, ''), t.event_id) END) AS shares,
                        COUNT(DISTINCT CASE WHEN t.event_name = 'purchase'
                            THEN COALESCE(NULLIF(t.session_id, ''), t.event_id) END) AS purchases,
                        COALESCE(SUM(CASE WHEN t.event_name = 'purchase' THEN COALESCE(t.event_value, 0) ELSE 0 END), 0) AS revenue
                    FROM tracking_events t
                    WHERE t.occurred_at >= :from AND t.occurred_at < :to
                    GROUP BY source, medium, campaign
                    ORDER BY sessions DESC, purchases DESC
                    """;
            Query q = em.createNativeQuery(sql)
                    .setParameter("from", from)
                    .setParameter("to", to);
            q.setMaxResults(15);

            @SuppressWarnings("unchecked")
            List<Object[]> rows = q.getResultList();

            List<Map<String, Object>> list = new ArrayList<>();
            for (Object[] r : rows) {
                long sessions = toLong(r[3]);
                long purchases = toLong(r[5]);
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("source", String.valueOf(r[0]));
                item.put("medium", String.valueOf(r[1]));
                item.put("campaign", String.valueOf(r[2]));
                item.put("sessions", sessions);
                item.put("shares", toLong(r[4]));
                item.put("purchases", purchases);
                item.put("revenue", toDouble(r[6]));
                item.put("conversionRate", sessions > 0 ? (purchases * 100.0 / sessions) : 0.0);
                list.add(item);
            }
            return list;
        } finally {
            em.close();
        }
    }

    public Map<String, Object> getSecuritySummary(Date from, Date to) {
        EntityManager em = DBUtil.getEntityManager();
        Map<String, Object> summary = new LinkedHashMap<>();
        try {
            String sql = """
                    SELECT
                        COUNT(*) AS total_logs,
                        COUNT(*) FILTER (WHERE severity = 'SECURITY') AS security_count,
                        COUNT(*) FILTER (WHERE severity = 'ERROR') AS error_count,
                        COUNT(*) FILTER (WHERE severity = 'WARN') AS warn_count,
                        COUNT(*) FILTER (WHERE action IN ('LOGIN_FAILED', 'ACCESS_DENIED')) AS auth_fail_count
                    FROM audit_logs
                    WHERE created_at >= :from AND created_at < :to
                    """;
            Object[] row = (Object[]) em.createNativeQuery(sql)
                    .setParameter("from", from)
                    .setParameter("to", to)
                    .getSingleResult();

            summary.put("totalLogs", toLong(row[0]));
            summary.put("securityCount", toLong(row[1]));
            summary.put("errorCount", toLong(row[2]));
            summary.put("warnCount", toLong(row[3]));
            summary.put("authFailCount", toLong(row[4]));

            String payFailSql = """
                    SELECT COUNT(*) FROM tracking_events
                    WHERE occurred_at >= :from AND occurred_at < :to
                      AND event_name = 'payment_failed'
                    """;
            Object payFail = em.createNativeQuery(payFailSql)
                    .setParameter("from", from)
                    .setParameter("to", to)
                    .getSingleResult();
            summary.put("paymentFailedCount", toLong(payFail));

            String recentSql = """
                    SELECT id, action, severity, COALESCE(actor_name, 'System'),
                           COALESCE(ip_address, '-'), COALESCE(detail, ''), created_at
                    FROM audit_logs
                    WHERE created_at >= :from AND created_at < :to
                      AND severity IN ('SECURITY', 'ERROR', 'WARN')
                    ORDER BY created_at DESC, id DESC
                    """;
            Query rq = em.createNativeQuery(recentSql)
                    .setParameter("from", from)
                    .setParameter("to", to);
            rq.setMaxResults(8);

            @SuppressWarnings("unchecked")
            List<Object[]> alertRows = rq.getResultList();
            List<Map<String, Object>> alerts = new ArrayList<>();
            for (Object[] r : alertRows) {
                Map<String, Object> a = new LinkedHashMap<>();
                a.put("id", toLong(r[0]));
                a.put("action", String.valueOf(r[1]));
                a.put("severity", String.valueOf(r[2]));
                a.put("actor", String.valueOf(r[3]));
                a.put("ip", String.valueOf(r[4]));
                a.put("detail", String.valueOf(r[5]));
                a.put("createdAt", r[6] != null ? r[6].toString() : "");
                alerts.add(a);
            }
            summary.put("recentAlerts", alerts);
            return summary;
        } finally {
            em.close();
        }
    }

    public long countSavedConfigs(Date from, Date to) {
        EntityManager em = DBUtil.getEntityManager();
        try {
            Object val = em.createNativeQuery(
                            "SELECT COUNT(*) FROM user_pc_configs WHERE created_at >= :from AND created_at < :to")
                    .setParameter("from", from)
                    .setParameter("to", to)
                    .getSingleResult();
            return toLong(val);
        } catch (Exception e) {
            return 0L;
        } finally {
            em.close();
        }
    }

    public long countQuotes(Date from, Date to) {
        EntityManager em = DBUtil.getEntityManager();
        try {
            Object val = em.createNativeQuery(
                            "SELECT COUNT(*) FROM quotes WHERE created_at >= :from AND created_at < :to")
                    .setParameter("from", from)
                    .setParameter("to", to)
                    .getSingleResult();
            return toLong(val);
        } catch (Exception e) {
            return 0L;
        } finally {
            em.close();
        }
    }

    private long toLong(Object val) {
        return val instanceof Number n ? n.longValue() : 0L;
    }

    private double toDouble(Object val) {
        return val instanceof Number n ? n.doubleValue() : 0.0;
    }
}
