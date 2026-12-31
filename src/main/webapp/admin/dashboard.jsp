<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Dashboard &amp; Analytics | PCShop Admin</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/styles/main.css?v=5">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/styles/page.css?v=2">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/styles/admin.css?v=8">
    <script src="https://cdn.jsdelivr.net/npm/echarts@5.5.1/dist/echarts.min.js"></script>
    <style>
        .kpi-grid {
            display: grid;
            grid-template-columns: repeat(4, 1fr);
            gap: 20px;
            margin-bottom: 24px;
        }
        .kpi-card {
            background: #fff;
            border: 1px solid var(--border);
            border-radius: 14px;
            padding: 20px;
            box-shadow: var(--shadow-sm);
        }
        .kpi-label {
            font-size: 0.82rem;
            font-weight: 600;
            color: var(--text-muted);
            margin-bottom: 8px;
        }
        .kpi-value {
            font-size: 1.55rem;
            font-weight: 800;
            color: var(--navy-dark);
            margin-bottom: 6px;
        }
        .kpi-trend {
            font-size: 0.8rem;
            font-weight: 600;
        }
        .chart-grid-2 {
            display: grid;
            grid-template-columns: 1.6fr 1fr;
            gap: 20px;
            margin-bottom: 20px;
        }
        .chart-grid-equal {
            display: grid;
            grid-template-columns: 1fr 1fr;
            gap: 20px;
        }
        .chart-box {
            width: 100%;
            height: 300px;
        }
        @media (max-width: 1100px) {
            .kpi-grid { grid-template-columns: repeat(2, 1fr); }
            .chart-grid-2, .chart-grid-equal { grid-template-columns: 1fr; }
        }
    </style>
</head>
<body class="admin-body">

    <div class="admin-layout">
        <jsp:include page="/admin/_sidebar.jsp">
            <jsp:param name="active" value="dashboard" />
        </jsp:include>

        <main class="admin-main">
            <div class="admin-topbar">
                <div>
                    <h1 style="font-size: 1.5rem; font-weight: 800; color: var(--navy-dark); margin: 0;">Dashboard &amp; Analytics</h1>
                    <p style="font-size: 0.85rem; color: var(--text-muted); margin: 4px 0 0;">Dữ liệu hiện hiển thị mẫu mô phỏng phục vụ xem trước giao diện.</p>
                </div>
                <div style="display: flex; gap: 10px;">
                    <select class="form-control" style="width: auto; padding: 8px 14px; font-size: 0.88rem;">
                        <option>30 ngày gần nhất</option>
                        <option>7 ngày gần nhất</option>
                        <option>Quý này</option>
                    </select>
                </div>
            </div>

            <!-- 4 THẺ KPI -->
            <section class="kpi-grid">
                <div class="kpi-card">
                    <div class="kpi-label">Doanh thu tháng</div>
                    <div class="kpi-value">482,5 triệu</div>
                    <div class="kpi-trend" style="color: #059669;">▲ +14.2% so với tháng trước</div>
                </div>
                <div class="kpi-card">
                    <div class="kpi-label">Biên lợi nhuận gộp</div>
                    <div class="kpi-value">18.6%</div>
                    <div class="kpi-trend" style="color: #059669;">▲ +1.4% điểm phần trăm</div>
                </div>
                <div class="kpi-card">
                    <div class="kpi-label">Đơn hàng hoàn tất</div>
                    <div class="kpi-value">146</div>
                    <div class="kpi-trend" style="color: var(--primary);">● 12 đơn đang chờ xử lý</div>
                </div>
                <div class="kpi-card">
                    <div class="kpi-label">Cấu hình Build PC</div>
                    <div class="kpi-value">318</div>
                    <div class="kpi-trend" style="color: #d97706;">↗ 24% chuyển đổi sang giỏ</div>
                </div>
            </section>

            <!-- HÀNG BIỂU ĐỒ 1: DOANH THU & NGUỒN TRAFFIC -->
            <section class="chart-grid-2">
                <div class="panel-card">
                    <h3 style="font-size: 1rem; font-weight: 700; color: var(--navy-dark); margin-bottom: 12px;">Doanh thu &amp; Lợi nhuận theo tuần</h3>
                    <div id="revenueChart" class="chart-box"></div>
                </div>
                <div class="panel-card">
                    <h3 style="font-size: 1rem; font-weight: 700; color: var(--navy-dark); margin-bottom: 12px;">Nguồn Traffic (UTM)</h3>
                    <div id="trafficChart" class="chart-box"></div>
                </div>
            </section>

            <!-- HÀNG BIỂU ĐỒ 2: FUNNEL BUILD PC & DANH MỤC BÁN CHẠY -->
            <section class="chart-grid-equal">
                <div class="panel-card">
                    <h3 style="font-size: 1rem; font-weight: 700; color: var(--navy-dark); margin-bottom: 12px;">Phễu chuyển đổi Build PC (Funnel)</h3>
                    <div id="funnelChart" class="chart-box"></div>
                </div>
                <div class="panel-card">
                    <h3 style="font-size: 1rem; font-weight: 700; color: var(--navy-dark); margin-bottom: 12px;">Doanh thu theo nhóm linh kiện</h3>
                    <div id="categoryChart" class="chart-box"></div>
                </div>
            </section>
        </main>
    </div>

    <script>
        // 1. Doanh thu & Lợi nhuận
        const revChart = echarts.init(document.getElementById('revenueChart'));
        revChart.setOption({
            tooltip: { trigger: 'axis' },
            legend: { data: ['Doanh thu (tr)', 'Lợi nhuận (tr)'] },
            xAxis: { type: 'category', data: ['T1', 'T2', 'T3', 'T4', 'T5', 'T6', 'T7'] },
            yAxis: { type: 'value' },
            series: [
                { name: 'Doanh thu (tr)', type: 'bar', data: [58, 72, 65, 89, 94, 78, 102], itemStyle: { color: '#2563eb', borderRadius: [6, 6, 0, 0] } },
                { name: 'Lợi nhuận (tr)', type: 'line', smooth: true, data: [10, 14, 12, 17, 18, 15, 20], itemStyle: { color: '#059669' } }
            ]
        });

        // 2. Nguồn Traffic UTM
        const trafficChart = echarts.init(document.getElementById('trafficChart'));
        trafficChart.setOption({
            tooltip: { trigger: 'item' },
            legend: {
                orient: 'vertical',
                right: 8,
                top: 'middle',
                width: '34%',
                itemWidth: 10,
                itemHeight: 10,
                itemGap: 12,
                textStyle: { fontSize: 11 }
            },
            series: [{
                type: 'pie',
                center: ['34%', '50%'],
                radius: ['40%', '66%'],
                label: { show: false },
                labelLine: { show: false },
                data: [
                    { value: 42, name: 'Organic SEO' },
                    { value: 28, name: 'Facebook Ads' },
                    { value: 18, name: 'TikTok' },
                    { value: 12, name: 'Direct / Khác' }
                ]
            }]
        });

        // 3. Funnel Build PC
        const funnelChart = echarts.init(document.getElementById('funnelChart'));
        funnelChart.setOption({
            tooltip: { trigger: 'item' },
            series: [{
                type: 'funnel',
                left: '10%',
                width: '80%',
                data: [
                    { value: 100, name: 'Xem sản phẩm' },
                    { value: 62, name: 'Mở Build PC' },
                    { value: 38, name: 'Lưu / Xuất PDF' },
                    { value: 24, name: 'Thêm vào giỏ' },
                    { value: 14, name: 'Thanh toán' }
                ]
            }]
        });

        // 4. Doanh thu theo danh mục
        const catChart = echarts.init(document.getElementById('categoryChart'));
        catChart.setOption({
            tooltip: { trigger: 'axis' },
            xAxis: { type: 'value' },
            yAxis: { type: 'category', data: ['Case/Tản', 'PSU', 'SSD', 'RAM', 'Mainboard', 'CPU', 'VGA'] },
            series: [{
                type: 'bar',
                data: [22, 31, 45, 58, 72, 118, 136],
                itemStyle: { color: '#0f172a', borderRadius: [0, 6, 6, 0] }
            }]
        });

        window.addEventListener('resize', () => {
            revChart.resize();
            trafficChart.resize();
            funnelChart.resize();
            catChart.resize();
        });
    </script>
</body>
</html>