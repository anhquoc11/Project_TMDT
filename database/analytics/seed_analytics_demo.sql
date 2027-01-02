
-- 1. Bổ sung giá vốn mặc định (74% - 84% giá bán) cho các biến thể chưa có cost_price
UPDATE product_variants
SET cost_price = ROUND((price * (0.74 + ((id % 11) * 0.01)))::numeric, 0)
WHERE cost_price IS NULL OR cost_price = 0;

-- 2. Sinh 260 đơn hàng mô phỏng trải đều trong 150 ngày gần nhất + line_items
DO $$
DECLARE
    v_variants INT[];
    v_count INT;
    v_order_id INT;
    v_day_offset INT;
    v_created_at TIMESTAMP;
    v_status TEXT;
    v_items_in_order INT;
    v_idx1 INT;
    v_idx2 INT;
    v_idx3 INT;
    v_var_id INT;
    v_qty INT;
    v_price DOUBLE PRECISION;
    v_cost DOUBLE PRECISION;
    v_pname TEXT;
    v_cname TEXT;
    v_order_total DOUBLE PRECISION;
    v_discount DOUBLE PRECISION;
    i INT;
    j INT;
BEGIN
    -- Tránh chạy trùng nếu đã seed trước đó
    IF EXISTS (SELECT 1 FROM orders WHERE note = '[DEMO_SEED]' LIMIT 1) THEN
        RAISE NOTICE 'Dữ liệu [DEMO_SEED] cho orders đã tồn tại, bỏ qua bước sinh đơn hàng.';
        RETURN;
    END IF;

    SELECT ARRAY_AGG(pv.id ORDER BY pv.id)
    INTO v_variants
    FROM product_variants pv
    WHERE pv.is_active = TRUE AND pv.price > 0;

    v_count := COALESCE(array_length(v_variants, 1), 0);
    IF v_count < 2 THEN
        RAISE NOTICE 'Cần ít nhất 2 product_variants đang hoạt động để sinh dữ liệu đơn hàng.';
        RETURN;
    END IF;

    FOR i IN 1..260 LOOP
        v_day_offset := (i * 150) / 260;
        v_created_at := NOW() - (v_day_offset || ' days')::INTERVAL - ((i % 12) || ' hours')::INTERVAL;

        v_status := CASE
            WHEN i % 25 = 0 THEN 'CANCELLED'
            WHEN i % 37 = 0 THEN 'RETURNED'
            WHEN v_day_offset <= 2 AND i % 3 = 0 THEN 'PENDING'
            WHEN v_day_offset <= 5 AND i % 2 = 0 THEN 'SHIPPING'
            WHEN v_day_offset <= 8 AND i % 4 = 0 THEN 'CONFIRMED'
            ELSE 'DELIVERED'
        END;

        v_discount := CASE WHEN i % 4 = 0 THEN 200000 ELSE 0 END;

        INSERT INTO orders (
            customer_id, created_at, receiver_name, phone,
            shipping_address, note, shipping_fee, discount_amount, total_amount, status
        ) VALUES (
            0,
            v_created_at,
            'Khách hàng Demo #' || i,
            '090' || LPAD((1000000 + i)::TEXT, 7, '0'),
            'TP. Hồ Chí Minh',
            '[DEMO_SEED]',
            30000,
            v_discount,
            0,
            v_status
        ) RETURNING id INTO v_order_id;

        -- Chọn cụm 2-3 linh kiện có quy luật lặp lại để tạo Network Graph mua kèm rõ nét
        v_items_in_order := CASE WHEN i % 3 = 0 THEN 3 ELSE 2 END;
        v_idx1 := 1 + ((i % 5) % v_count);
        v_idx2 := 1 + (((i % 5) + 1 + (i % 3)) % v_count);
        v_idx3 := 1 + (((i % 7) + 2) % v_count);
        v_order_total := 0;

        FOR j IN 1..v_items_in_order LOOP
            v_var_id := CASE j
                WHEN 1 THEN v_variants[v_idx1]
                WHEN 2 THEN v_variants[v_idx2]
                ELSE v_variants[v_idx3]
            END;

            SELECT pv.price, COALESCE(NULLIF(pv.cost_price, 0), pv.price * 0.78), p.name, COALESCE(c.name, 'Linh kiện')
            INTO v_price, v_cost, v_pname, v_cname
            FROM product_variants pv
            JOIN products p ON p.id = pv.product_id
            LEFT JOIN categories c ON c.id = p.category_id
            WHERE pv.id = v_var_id;

            v_qty := CASE WHEN j = 2 AND i % 6 = 0 THEN 2 ELSE 1 END;
            v_order_total := v_order_total + (v_price * v_qty);

            INSERT INTO line_items (
                product_variant_id, quantity, order_id,
                unit_price, cost_price, product_name, category_name
            ) VALUES (
                v_var_id, v_qty, v_order_id,
                v_price, v_cost, v_pname, v_cname
            );
        END LOOP;

        UPDATE orders
        SET total_amount = GREATEST(0, v_order_total - v_discount + 30000)
        WHERE id = v_order_id;
    END LOOP;
END $$;

-- 3. Sinh ~300 phiên tracking_events (150 ngày) gồm đầy đủ phễu Build PC, UTM & device_type
DO $$
DECLARE
    i INT;
    v_sess TEXT;
    v_day_offset INT;
    v_ts TIMESTAMP;
    v_src TEXT;
    v_med TEXT;
    v_camp TEXT;
    v_dev TEXT;
    v_prod_id INT;
BEGIN
    IF EXISTS (SELECT 1 FROM tracking_events WHERE event_id LIKE 'demo_%' LIMIT 1) THEN
        RAISE NOTICE 'Dữ liệu demo_ cho tracking_events đã tồn tại, bỏ qua.';
        RETURN;
    END IF;

    SELECT COALESCE(MIN(id), 1) INTO v_prod_id FROM products WHERE is_active = TRUE;

    FOR i IN 1..300 LOOP
        v_sess := 'demo_sess_' || i;
        v_day_offset := (i * 150) / 300;
        v_ts := NOW() - (v_day_offset || ' days')::INTERVAL - ((i % 10) || ' hours')::INTERVAL;

        CASE (i % 5)
            WHEN 0 THEN v_src := 'pcshop';   v_med := 'remarketing'; v_camp := 'remarketing_gaming_2027';
            WHEN 1 THEN v_src := 'pcshop';   v_med := 'share';       v_camp := 'pc_builder';
            WHEN 2 THEN v_src := 'facebook'; v_med := 'cpc';         v_camp := 'fb_build_pc_q1';
            WHEN 3 THEN v_src := 'tiktok';   v_med := 'social';      v_camp := 'tiktok_vga_hot';
            ELSE        v_src := NULL;       v_med := NULL;          v_camp := NULL;
        END CASE;

        v_dev := CASE
            WHEN i % 10 = 0 THEN 'Tablet'
            WHEN i % 3 = 0  THEN 'Mobile'
            ELSE 'Desktop'
        END;

        INSERT INTO tracking_events (event_id, event_name, session_id, page_path, product_id, utm_source, utm_medium, utm_campaign, device_type, occurred_at)
        VALUES ('demo_pv_' || i, 'product_view', v_sess, '/product-detail', v_prod_id, v_src, v_med, v_camp, v_dev, v_ts);

        IF i <= 210 THEN
            INSERT INTO tracking_events (event_id, event_name, session_id, page_path, utm_source, utm_medium, utm_campaign, device_type, occurred_at)
            VALUES ('demo_bs_' || i, 'build_started', v_sess, '/pc-builder', v_src, v_med, v_camp, v_dev, v_ts + INTERVAL '2 minutes');
        END IF;

        IF i <= 175 THEN
            INSERT INTO tracking_events (event_id, event_name, session_id, page_path, product_id, utm_source, utm_medium, utm_campaign, device_type, occurred_at)
            VALUES ('demo_cs_' || i, 'component_selected', v_sess, '/pc-builder', v_prod_id, v_src, v_med, v_camp, v_dev, v_ts + INTERVAL '4 minutes');
        END IF;

        IF i <= 130 THEN
            INSERT INTO tracking_events (event_id, event_name, session_id, page_path, utm_source, utm_medium, utm_campaign, device_type, occurred_at)
            VALUES ('demo_bc_' || i, 'build_completed', v_sess, '/pc-builder', v_src, v_med, v_camp, v_dev, v_ts + INTERVAL '7 minutes');
        END IF;

        IF i <= 85 THEN
            INSERT INTO tracking_events (event_id, event_name, session_id, page_path, utm_source, utm_medium, utm_campaign, device_type, occurred_at)
            VALUES ('demo_sc_' || i, 'share_configuration', v_sess, '/pc-builder', v_src, v_med, v_camp, v_dev, v_ts + INTERVAL '8 minutes');
        END IF;

        IF i <= 95 THEN
            INSERT INTO tracking_events (event_id, event_name, session_id, page_path, utm_source, utm_medium, utm_campaign, device_type, occurred_at)
            VALUES ('demo_co_' || i, 'begin_checkout', v_sess, '/checkout', v_src, v_med, v_camp, v_dev, v_ts + INTERVAL '10 minutes');
        END IF;

        IF i <= 68 THEN
            INSERT INTO tracking_events (event_id, event_name, session_id, page_path, event_value, currency, utm_source, utm_medium, utm_campaign, device_type, occurred_at)
            VALUES ('demo_pu_' || i, 'purchase', v_sess, '/thanks.jsp', 18500000 + (i * 150000), 'VND', v_src, v_med, v_camp, v_dev, v_ts + INTERVAL '14 minutes');
        ELSIF i BETWEEN 69 AND 76 THEN
            INSERT INTO tracking_events (event_id, event_name, session_id, page_path, payment_method, utm_source, utm_medium, utm_campaign, device_type, occurred_at)
            VALUES ('demo_pf_' || i, 'payment_failed', v_sess, '/payment_result.jsp', 'VNPAY', v_src, v_med, v_camp, v_dev, v_ts + INTERVAL '14 minutes');
        END IF;
    END LOOP;
END $$;

-- 4. Sinh dữ liệu Audit Logs mẫu (60 ngày) phục vụ biểu đồ Giám sát an toàn
DO $$
DECLARE
    i INT;
    v_ts TIMESTAMP;
BEGIN
    IF EXISTS (SELECT 1 FROM audit_logs WHERE detail LIKE '[DEMO_SEED]%' LIMIT 1) THEN
        RAISE NOTICE 'Dữ liệu [DEMO_SEED] cho audit_logs đã tồn tại, bỏ qua.';
        RETURN;
    END IF;

    FOR i IN 1..40 LOOP
        v_ts := NOW() - ((i % 30) || ' days')::INTERVAL - ((i % 8) || ' hours')::INTERVAL;
        INSERT INTO audit_logs (action, severity, actor_name, ip_address, target_ref, detail, created_at)
        VALUES (
            CASE WHEN i % 3 = 0 THEN 'ACCESS_DENIED' WHEN i % 2 = 0 THEN 'LOGIN_FAILED' ELSE 'PAYMENT_VERIFY_WARN' END,
            CASE WHEN i % 4 = 0 THEN 'ERROR' WHEN i % 2 = 0 THEN 'SECURITY' ELSE 'WARN' END,
            'demo_user_' || (i % 7),
            '192.168.1.' || (10 + (i % 50)),
            '/admin/dashboard',
            '[DEMO_SEED] Mô phỏng nhật ký giám sát an toàn hệ thống #' || i,
            v_ts
        );
    END LOOP;
END $$;

