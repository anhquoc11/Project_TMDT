package pcshop.dao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;

import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * DAO truy vấn dữ liệu phân tích (KPI, doanh thu, biên lợi nhuận, cặp mua kèm, funnel, UTM, bảo mật, drill-down).
 * Tách biệt hoàn toàn khỏi các DAO nghiệp vụ của SV1.
 */
public class AnalyticsDAO {

    public Map<String, Object> getFilterOptions() {
        EntityManager em = DBUtil.getEntityManager();
        Map<String, Object> options = new LinkedHashMap<>();
        try {
            @SuppressWarnings("unchecked")
            List<Object[]> catRows = em.createNativeQuery(
                    "SELECT id, name FROM categories ORDER BY name ASC")
                    .getResultList();
            List<Map<String, Object>> categories = new ArrayList<>();
            for (Object[] r : catRows) {
                Map<String, Object> c = new LinkedHashMap<>();
                c.put("id", toLong(r[0]));
                c.put("name", String.valueOf(r[1]));
                categories.add(c);
            }
            options.put("categories", categories);

            @SuppressWarnings("unchecked")
            List<Object> srcRows = em.createNativeQuery(
                    "SELECT DISTINCT COALESCE(NULLIF(utm_source, ''), 'Direct / Organic') AS src "
                            + "FROM tracking_events ORDER BY src ASC")
                    .getResultList();
            List<String> utmSources = new ArrayList<>();
            for (Object s : srcRows) {
                if (s != null) {
                    utmSources.add(String.valueOf(s));
                }
            }
            options.put("utmSources", utmSources);
            return options;
        } catch (Exception e) {
            options.put("categories", List.of());
            options.put("utmSources", List.of());
            return options;
        } finally {
            em.close();
        }
    }

    public Map<String, Object> getOrderKpis(Date from, Date to, Integer categoryId) {
        EntityManager em = DBUtil.getEntityManager();
        Map<String, Object> result = new LinkedHashMap<>();
        try {
            boolean hasCategory = categoryId != null && categoryId > 0;
            String catJoin = hasCategory
                    ? " JOIN line_items li_f ON li_f.order_id = o.id "
                    + "JOIN product_variants pv_f ON pv_f.id = li_f.product_variant_id "
                    + "JOIN products p_f ON p_f.id = pv_f.product_id "
                    : "";
            String catWhere = hasCategory ? " AND p_f.category_id = :catId " : "";

            String sql = """
                    SELECT
                        COUNT(DISTINCT CASE WHEN o.status NOT IN ('CANCELLED', 'RETURNED') THEN o.id END) AS valid_orders,
                        COUNT(DISTINCT CASE WHEN o.status = 'PENDING' THEN o.id END) AS pending_orders,
                        COUNT(DISTINCT CASE WHEN o.status IN ('CANCELLED', 'RETURNED') THEN o.id END) AS cancelled_orders,
                        COUNT(DISTINCT o.id) AS total_orders
                    FROM orders o
                    %s
                    WHERE o.created_at >= :from AND o.created_at < :to
                    %s
                    """.formatted(catJoin, catWhere);

            Query q = em.createNativeQuery(sql)
                    .setParameter("from", from)
                    .setParameter("to", to);
            if (hasCategory) {
                q.setParameter("catId", categoryId);
            }
            Object[] row = (Object[]) q.getSingleResult();

            long validOrders = toLong(row[0]);
            long pendingOrders = toLong(row[1]);
            long cancelledOrders = toLong(row[2]);
            long totalOrders = toLong(row[3]);

            String itemSql;
            if (hasCategory) {
                itemSql = """
                        SELECT
                            COALESCE(SUM(COALESCE(li.unit_price, pv.price, 0) * li.quantity), 0) AS revenue,
                            COALESCE(SUM(COALESCE(li.cost_price, pv.cost_price, 0) * li.quantity), 0) AS total_cost
                        FROM line_items li
                        JOIN orders o ON o.id = li.order_id
                        JOIN product_variants pv ON pv.id = li.product_variant_id
                        JOIN products p ON p.id = pv.product_id
                        WHERE o.created_at >= :from AND o.created_at < :to
                          AND o.status NOT IN ('CANCELLED', 'RETURNED')
                          AND p.category_id = :catId
                        """;
            } else {
                itemSql = """
                        SELECT
                            COALESCE((
                                SELECT SUM(o2.total_amount) FROM orders o2
                                WHERE o2.created_at >= :from AND o2.created_at < :to
                                  AND o2.status NOT IN ('CANCELLED', 'RETURNED')
                            ), 0) AS revenue,
                            COALESCE(SUM(COALESCE(li.cost_price, pv.cost_price, 0) * li.quantity), 0) AS total_cost
                        FROM line_items li
                        JOIN orders o ON o.id = li.order_id
                        LEFT JOIN product_variants pv ON pv.id = li.product_variant_id
                        WHERE o.created_at >= :from AND o.created_at < :to
                          AND o.status NOT IN ('CANCELLED', 'RETURNED')
                        """;
            }

            Query cq = em.createNativeQuery(itemSql)
                    .setParameter("from", from)
                    .setParameter("to", to);
            if (hasCategory) {
                cq.setParameter("catId", categoryId);
            }
            Object[] costRow = (Object[]) cq.getSingleResult();

            double revenue = toDouble(costRow[0]);
            double totalCost = toDouble(costRow[1]);
            double grossProfit = revenue - totalCost;
            double marginPct = revenue > 0 ? (grossProfit / revenue) * 100.0 : 0.0;
            double aov = validOrders > 0 ? revenue / validOrders : 0.0;
            double cancelRate = totalOrders > 0 ? (cancelledOrders * 100.0 / totalOrders) : 0.0;

            result.put("validOrders", validOrders);
            result.put("pendingOrders", pendingOrders);
            result.put("cancelledOrders", cancelledOrders);
            result.put("totalOrders", totalOrders);
            result.put("cancelRate", cancelRate);
            result.put("revenue", revenue);
            result.put("totalCost", totalCost);
            result.put("grossProfit", grossProfit);
            result.put("marginPct", marginPct);
            result.put("aov", aov);
            return result;
        } finally {
            em.close();
        }
    }

    public List<Map<String, Object>> getRevenueSeries(Date from, Date to, boolean groupByWeek, Integer categoryId) {
        EntityManager em = DBUtil.getEntityManager();
        try {
            boolean hasCategory = categoryId != null && categoryId > 0;
            String periodExpr = groupByWeek
                    ? "TO_CHAR(DATE_TRUNC('week', o.created_at), 'YYYY-MM-DD')"
                    : "TO_CHAR(o.created_at, 'YYYY-MM-DD')";

            String sql;
            if (hasCategory) {
                sql = """
                        SELECT
                            %s AS period_label,
                            COUNT(DISTINCT o.id) AS orders_count,
                            COALESCE(SUM(COALESCE(li.unit_price, pv.price, 0) * li.quantity), 0) AS revenue,
                            COALESCE(SUM(COALESCE(li.cost_price, pv.cost_price, 0) * li.quantity), 0) AS cost
                        FROM orders o
                        JOIN line_items li ON li.order_id = o.id
                        JOIN product_variants pv ON pv.id = li.product_variant_id
                        JOIN products p ON p.id = pv.product_id
                        WHERE o.created_at >= :from AND o.created_at < :to
                          AND o.status NOT IN ('CANCELLED', 'RETURNED')
                          AND p.category_id = :catId
                        GROUP BY period_label
                        ORDER BY period_label ASC
                        """.formatted(periodExpr);
            } else {
                sql = """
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
            }

            Query q = em.createNativeQuery(sql)
                    .setParameter("from", from)
                    .setParameter("to", to);
            if (hasCategory) {
                q.setParameter("catId", categoryId);
            }

            @SuppressWarnings("unchecked")
            List<Object[]> rows = q.getResultList();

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

    public List<Map<String, Object>> getCategoryMargin(Date from, Date to, Integer categoryId) {
        EntityManager em = DBUtil.getEntityManager();
        try {
            boolean hasCategory = categoryId != null && categoryId > 0;
            String catWhere = hasCategory ? " AND p.category_id = :catId " : "";
            String sql = """
                    SELECT
                        COALESCE(c.id, 0) AS cat_id,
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
                      %s
                    GROUP BY cat_id, cat_name
                    ORDER BY revenue DESC
                    """.formatted(catWhere);

            Query q = em.createNativeQuery(sql)
                    .setParameter("from", from)
                    .setParameter("to", to);
            if (hasCategory) {
                q.setParameter("catId", categoryId);
            }

            @SuppressWarnings("unchecked")
            List<Object[]> rows = q.getResultList();

            List<Map<String, Object>> list = new ArrayList<>();
            for (Object[] r : rows) {
                double rev = toDouble(r[3]);
                double cost = toDouble(r[4]);
                double profit = rev - cost;
                double marginPct = rev > 0 ? (profit / rev) * 100.0 : 0.0;
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("categoryId", toLong(r[0]));
                item.put("category", String.valueOf(r[1]));
                item.put("unitsSold", toLong(r[2]));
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

    public List<Map<String, Object>> getCoPurchasedPairs(Date from, Date to, Integer categoryId, int limit) {
        EntityManager em = DBUtil.getEntityManager();
        try {
            boolean hasCategory = categoryId != null && categoryId > 0;
            String catWhere = hasCategory ? " AND (p1.category_id = :catId OR p2.category_id = :catId) " : "";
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
                      %s
                    GROUP BY p1.id, p1.name, c1.name, p2.id, p2.name, c2.name
                    ORDER BY pair_count DESC, p1.id ASC
                    """.formatted(catWhere);

            Query q = em.createNativeQuery(sql)
                    .setParameter("from", from)
                    .setParameter("to", to);
            if (hasCategory) {
                q.setParameter("catId", categoryId);
            }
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

    public Map<String, Long> getFunnelCounts(Date from, Date to, String utmSource) {
        EntityManager em = DBUtil.getEntityManager();
        Map<String, Long> counts = new LinkedHashMap<>();
        try {
            boolean hasUtm = utmSource != null && !utmSource.isBlank();
            String utmWhere = hasUtm
                    ? " AND COALESCE(NULLIF(t.utm_source, ''), 'Direct / Organic') = :utmSource "
                    : "";
            String sql = """
                    SELECT
                        t.event_name,
                        COUNT(DISTINCT COALESCE(NULLIF(t.session_id, ''), t.event_id)) AS unique_sessions
                    FROM tracking_events t
                    WHERE t.occurred_at >= :from AND t.occurred_at < :to
                      %s
                    GROUP BY t.event_name
                    """.formatted(utmWhere);
            Query q = em.createNativeQuery(sql)
                    .setParameter("from", from)
                    .setParameter("to", to);
            if (hasUtm) {
                q.setParameter("utmSource", utmSource.trim());
            }
            @SuppressWarnings("unchecked")
            List<Object[]> rows = q.getResultList();
            for (Object[] r : rows) {
                counts.put(String.valueOf(r[0]), toLong(r[1]));
            }
            return counts;
        } finally {
            em.close();
        }
    }

    public long countBuildConvertedSessions(Date from, Date to, String utmSource) {
        EntityManager em = DBUtil.getEntityManager();
        try {
            boolean hasUtm = utmSource != null && !utmSource.isBlank();
            String utmWhere = hasUtm
                    ? " AND COALESCE(NULLIF(b.utm_source, ''), 'Direct / Organic') = :utmSource "
                    : "";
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
                      %s
                    """.formatted(utmWhere);
            Query q = em.createNativeQuery(sql)
                    .setParameter("from", from)
                    .setParameter("to", to);
            if (hasUtm) {
                q.setParameter("utmSource", utmSource.trim());
            }
            return toLong(q.getSingleResult());
        } finally {
            em.close();
        }
    }

    public List<Map<String, Object>> getUtmTraffic(Date from, Date to, String utmSource) {
        EntityManager em = DBUtil.getEntityManager();
        try {
            boolean hasUtm = utmSource != null && !utmSource.isBlank();
            String utmWhere = hasUtm
                    ? " AND COALESCE(NULLIF(t.utm_source, ''), 'Direct / Organic') = :utmSource "
                    : "";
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
                      %s
                    GROUP BY source, medium, campaign
                    ORDER BY sessions DESC, purchases DESC
                    """.formatted(utmWhere);
            Query q = em.createNativeQuery(sql)
                    .setParameter("from", from)
                    .setParameter("to", to);
            if (hasUtm) {
                q.setParameter("utmSource", utmSource.trim());
            }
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

            String paySql = """
                    SELECT
                        COUNT(*) FILTER (WHERE event_name = 'payment_failed') AS pay_fail,
                        COUNT(*) FILTER (WHERE event_name = 'purchase') AS pay_ok
                    FROM tracking_events
                    WHERE occurred_at >= :from AND occurred_at < :to
                    """;
            Object[] payRow = (Object[]) em.createNativeQuery(paySql)
                    .setParameter("from", from)
                    .setParameter("to", to)
                    .getSingleResult();
            long payFail = toLong(payRow[0]);
            long payOk = toLong(payRow[1]);
            double payFailRate = (payFail + payOk) > 0 ? (payFail * 100.0 / (payFail + payOk)) : 0.0;
            summary.put("paymentFailedCount", payFail);
            summary.put("paymentFailedRate", payFailRate);

            String seriesSql = """
                    SELECT
                        d.day_label,
                        COALESCE(a.auth_fail, 0) AS auth_fail,
                        COALESCE(a.sec_err, 0) AS sec_err,
                        COALESCE(t.pay_fail, 0) AS pay_fail,
                        COALESCE(o.cancelled, 0) AS cancelled
                    FROM (
                        SELECT TO_CHAR(gs::date, 'YYYY-MM-DD') AS day_label
                        FROM generate_series(CAST(:from AS date), CAST(:to AS date) - INTERVAL '1 day', INTERVAL '1 day') gs
                    ) d
                    LEFT JOIN (
                        SELECT TO_CHAR(created_at, 'YYYY-MM-DD') AS day_label,
                               COUNT(*) FILTER (WHERE action IN ('LOGIN_FAILED', 'ACCESS_DENIED')) AS auth_fail,
                               COUNT(*) FILTER (WHERE severity IN ('SECURITY', 'ERROR')) AS sec_err
                        FROM audit_logs
                        WHERE created_at >= :from AND created_at < :to
                        GROUP BY day_label
                    ) a ON a.day_label = d.day_label
                    LEFT JOIN (
                        SELECT TO_CHAR(occurred_at, 'YYYY-MM-DD') AS day_label,
                               COUNT(*) FILTER (WHERE event_name = 'payment_failed') AS pay_fail
                        FROM tracking_events
                        WHERE occurred_at >= :from AND occurred_at < :to
                        GROUP BY day_label
                    ) t ON t.day_label = d.day_label
                    LEFT JOIN (
                        SELECT TO_CHAR(created_at, 'YYYY-MM-DD') AS day_label,
                               COUNT(*) FILTER (WHERE status IN ('CANCELLED', 'RETURNED')) AS cancelled
                        FROM orders
                        WHERE created_at >= :from AND created_at < :to
                        GROUP BY day_label
                    ) o ON o.day_label = d.day_label
                    ORDER BY d.day_label ASC
                    """;
            @SuppressWarnings("unchecked")
            List<Object[]> secRows = em.createNativeQuery(seriesSql)
                    .setParameter("from", from)
                    .setParameter("to", to)
                    .getResultList();
            List<Map<String, Object>> secSeries = new ArrayList<>();
            for (Object[] sr : secRows) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("label", String.valueOf(sr[0]));
                item.put("authFail", toLong(sr[1]));
                item.put("secError", toLong(sr[2]));
                item.put("payFail", toLong(sr[3]));
                item.put("cancelled", toLong(sr[4]));
                secSeries.add(item);
            }
            summary.put("series", secSeries);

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

    /**
     * Truy vấn Drill-down: danh sách đơn hàng chi tiết theo danh mục hoặc sản phẩm.
     */
    public List<Map<String, Object>> getDrilldownOrders(Date from, Date to, Integer categoryId, Integer productId, int limit) {
        EntityManager em = DBUtil.getEntityManager();
        try {
            StringBuilder where = new StringBuilder(" WHERE o.created_at >= :from AND o.created_at < :to ");
            if (categoryId != null && categoryId > 0) {
                where.append(" AND p.category_id = :catId ");
            }
            if (productId != null && productId > 0) {
                where.append(" AND p.id = :prodId ");
            }

            String sql = """
                    SELECT
                        o.id AS order_id,
                        TO_CHAR(o.created_at, 'YYYY-MM-DD HH24:MI') AS created_at,
                        COALESCE(NULLIF(o.receiver_name, ''), 'Khách lẻ') AS customer_name,
                        o.status,
                        COALESCE(NULLIF(li.product_name, ''), p.name, 'Sản phẩm #' || pv.id) AS product_name,
                        li.quantity,
                        COALESCE(li.unit_price, pv.price, 0) * li.quantity AS line_revenue
                    FROM orders o
                    JOIN line_items li ON li.order_id = o.id
                    LEFT JOIN product_variants pv ON pv.id = li.product_variant_id
                    LEFT JOIN products p ON p.id = pv.product_id
                    """ + where + """
                    ORDER BY o.created_at DESC, o.id DESC
                    """;

            Query q = em.createNativeQuery(sql)
                    .setParameter("from", from)
                    .setParameter("to", to);
            if (categoryId != null && categoryId > 0) {
                q.setParameter("catId", categoryId);
            }
            if (productId != null && productId > 0) {
                q.setParameter("prodId", productId);
            }
            q.setMaxResults(Math.max(1, Math.min(limit, 50)));

            @SuppressWarnings("unchecked")
            List<Object[]> rows = q.getResultList();
            List<Map<String, Object>> list = new ArrayList<>();
            for (Object[] r : rows) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("orderId", toLong(r[0]));
                item.put("createdAt", String.valueOf(r[1]));
                item.put("customerName", String.valueOf(r[2]));
                item.put("status", String.valueOf(r[3]));
                item.put("productName", String.valueOf(r[4]));
                item.put("quantity", toLong(r[5]));
                item.put("lineRevenue", toDouble(r[6]));
                list.add(item);
            }
            return list;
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
