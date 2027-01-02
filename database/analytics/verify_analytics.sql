
-- 1. KPI Tổng quan đơn hàng & Biên lợi nhuận gộp (30 ngày gần nhất)
SELECT
    COUNT(DISTINCT o.id) AS valid_orders,
    COALESCE(SUM(o.total_amount), 0) AS revenue,
    COALESCE(SUM(COALESCE(li.cost_price, pv.cost_price, 0) * li.quantity), 0) AS total_cost,
    COALESCE(SUM(o.total_amount), 0) - COALESCE(SUM(COALESCE(li.cost_price, pv.cost_price, 0) * li.quantity), 0) AS gross_profit
FROM orders o
LEFT JOIN line_items li ON li.order_id = o.id
LEFT JOIN product_variants pv ON pv.id = li.product_variant_id
WHERE o.created_at >= NOW() - INTERVAL '30 days'
  AND o.status NOT IN ('CANCELLED', 'RETURNED');

-- 2. Biên lợi nhuận theo danh mục
SELECT
    COALESCE(NULLIF(li.category_name, ''), c.name, 'Khác') AS category_name,
    COALESCE(SUM(li.quantity), 0) AS units_sold,
    COALESCE(SUM(COALESCE(li.unit_price, pv.price, 0) * li.quantity), 0) AS revenue,
    COALESCE(SUM(COALESCE(li.cost_price, pv.cost_price, 0) * li.quantity), 0) AS cost
FROM line_items li
JOIN orders o ON o.id = li.order_id
LEFT JOIN product_variants pv ON pv.id = li.product_variant_id
LEFT JOIN products p ON p.id = pv.product_id
LEFT JOIN categories c ON c.id = p.category_id
WHERE o.created_at >= NOW() - INTERVAL '30 days'
  AND o.status NOT IN ('CANCELLED', 'RETURNED')
GROUP BY category_name
ORDER BY revenue DESC;

-- 3. Top cặp linh kiện mua kèm (Network Graph)
SELECT
    p1.id AS source_id,
    p1.name AS source_name,
    p2.id AS target_id,
    p2.name AS target_name,
    COUNT(DISTINCT o.id) AS pair_count
FROM orders o
JOIN line_items li1 ON li1.order_id = o.id
JOIN line_items li2 ON li2.order_id = o.id
JOIN product_variants pv1 ON pv1.id = li1.product_variant_id
JOIN product_variants pv2 ON pv2.id = li2.product_variant_id
JOIN products p1 ON p1.id = pv1.product_id
JOIN products p2 ON p2.id = pv2.product_id
WHERE o.created_at >= NOW() - INTERVAL '30 days'
  AND o.status NOT IN ('CANCELLED', 'RETURNED')
  AND p1.id < p2.id
GROUP BY p1.id, p1.name, p2.id, p2.name
ORDER BY pair_count DESC
LIMIT 18;

-- 4. Phễu chuyển đổi Build PC & Tỷ lệ chuyển đổi thực từ Build PC (cùng session)
SELECT
    event_name,
    COUNT(DISTINCT COALESCE(NULLIF(session_id, ''), event_id)) AS unique_sessions
FROM tracking_events
WHERE occurred_at >= NOW() - INTERVAL '30 days'
GROUP BY event_name
ORDER BY unique_sessions DESC;

SELECT
    COUNT(DISTINCT b.session_id) AS build_converted_sessions
FROM tracking_events b
JOIN tracking_events p ON p.session_id = b.session_id
WHERE b.occurred_at >= NOW() - INTERVAL '30 days'
  AND p.occurred_at >= NOW() - INTERVAL '30 days'
  AND b.session_id IS NOT NULL AND b.session_id <> ''
  AND b.event_name = 'build_started'
  AND p.event_name = 'purchase'
  AND p.occurred_at >= b.occurred_at;

-- 5. Giám sát an toàn hệ thống (Audit Logs)
SELECT
    severity,
    action,
    COUNT(*) AS total
FROM audit_logs
WHERE created_at >= NOW() - INTERVAL '30 days'
GROUP BY severity, action
ORDER BY total DESC;

-- 6. Đối soát hiệu quả nguồn Traffic UTM & Chia sẻ cấu hình (đo theo phiên duy nhất)
SELECT
    COALESCE(NULLIF(utm_source, ''), 'Direct / Organic') AS source,
    COALESCE(NULLIF(utm_medium, ''), '-') AS medium,
    COALESCE(NULLIF(utm_campaign, ''), '-') AS campaign,
    COUNT(DISTINCT COALESCE(NULLIF(session_id, ''), event_id)) AS sessions,
    COUNT(DISTINCT CASE WHEN event_name = 'share_configuration'
        THEN COALESCE(NULLIF(session_id, ''), event_id) END) AS shared_sessions,
    COUNT(DISTINCT CASE WHEN event_name = 'purchase'
        THEN COALESCE(NULLIF(session_id, ''), event_id) END) AS purchase_sessions,
    ROUND(
        COUNT(DISTINCT CASE WHEN event_name = 'purchase'
            THEN COALESCE(NULLIF(session_id, ''), event_id) END) * 100.0
        / NULLIF(COUNT(DISTINCT COALESCE(NULLIF(session_id, ''), event_id)), 0),
        1
    ) AS conversion_rate_pct
FROM tracking_events
WHERE occurred_at >= NOW() - INTERVAL '30 days'
GROUP BY source, medium, campaign
ORDER BY sessions DESC, purchase_sessions DESC;

-- 7. Kiểm tra chống trùng lặp event_id (kỳ vọng trả về 0 dòng)
SELECT event_id, COUNT(*) AS dup_count
FROM tracking_events
GROUP BY event_id
HAVING COUNT(*) > 1;

-- 8. Quy mô dữ liệu để ghi vào báo cáo nghiệm thu
SELECT
    (SELECT COUNT(*) FROM products) AS product_count,
    (SELECT COUNT(*) FROM product_variants WHERE is_active = TRUE) AS active_variant_count,
    (SELECT COUNT(*) FROM orders WHERE note = '[DEMO_SEED]') AS demo_order_count,
    (SELECT MIN(created_at) FROM orders WHERE note = '[DEMO_SEED]') AS first_demo_order_at,
    (SELECT MAX(created_at) FROM orders WHERE note = '[DEMO_SEED]') AS last_demo_order_at,
    (SELECT COUNT(*) FROM tracking_events WHERE event_id LIKE 'demo_%') AS demo_event_count,
    (SELECT COUNT(DISTINCT session_id) FROM tracking_events WHERE event_id LIKE 'demo_%') AS demo_session_count,
    (SELECT MIN(occurred_at) FROM tracking_events WHERE event_id LIKE 'demo_%') AS first_demo_event_at,
    (SELECT MAX(occurred_at) FROM tracking_events WHERE event_id LIKE 'demo_%') AS last_demo_event_at;
