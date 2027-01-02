<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Dashboard &amp; Analytics | PCShop Admin</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/styles/main.css?v=5">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/styles/page.css?v=2">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/styles/admin.css?v=11">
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
            color: var(--text-muted);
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
            margin-bottom: 20px;
        }
        .chart-box {
            width: 100%;
            height: 310px;
        }
        .chart-box-tall {
            width: 100%;
            height: 380px;
        }
        .analytics-table {
            width: 100%;
            border-collapse: collapse;
            font-size: 0.85rem;
        }
        .analytics-table th,
        .analytics-table td {
            padding: 10px 12px;
            border-bottom: 1px solid var(--border);
            text-align: left;
        }
        .analytics-table th {
            font-weight: 700;
            color: var(--navy-dark);
            background: #f8fafc;
        }
        .badge-sev {
            display: inline-block;
            padding: 2px 8px;
            border-radius: 999px;
            font-size: 0.75rem;
            font-weight: 700;
        }
        .sev-SECURITY, .sev-ERROR {
            background: #fee2e2;
            color: #b91c1c;
        }
        .sev-WARN {
            background: #fef3c7;
            color: #b45309;
        }
        .sev-INFO {
            background: #e0f2fe;
            color: #0369a1;
        }
        .sec-mini-grid {
            display: grid;
            grid-template-columns: repeat(4, 1fr);
            gap: 12px;
            margin-bottom: 16px;
        }
        .sec-mini-card {
            background: #f8fafc;
            border: 1px solid var(--border);
            border-radius: 10px;
            padding: 12px 14px;
        }
        @media (max-width: 1100px) {
            .kpi-grid, .sec-mini-grid { grid-template-columns: repeat(2, 1fr); }
            .chart-grid-2, .chart-grid-equal { grid-template-columns: 1fr; }
        }
    </style>
</head>
<body class="admin-body">

    <div class="admin-layout" data-analytics-root data-context-path="${pageContext.request.contextPath}">
        <jsp:include page="/admin/_sidebar.jsp">
            <jsp:param name="active" value="dashboard" />
        </jsp:include>

        <main class="admin-main">
            <div class="admin-topbar">
                <div>
                    <h1 style="font-size: 1.5rem; font-weight: 800; color: var(--navy-dark); margin: 0;">Dashboard &amp; Analytics</h1>
                    <p id="analyticsRangeLabel" style="font-size: 0.85rem; color: var(--text-muted); margin: 4px 0 0;">Đang tải dữ liệu phân tích từ PostgreSQL...</p>
                </div>
                <div style="display: flex; gap: 10px; align-items: center; flex-wrap: wrap;">
                    <select id="analyticsRange" class="form-control" style="width: auto; padding: 8px 14px; font-size: 0.88rem;">
                        <option value="30d" selected>30 ngày gần nhất</option>
                        <option value="7d">7 ngày gần nhất</option>
                        <option value="90d">90 ngày gần nhất</option>
                        <option value="custom">Tùy chọn</option>
                    </select>
                    <div id="customRangeBox" style="display: none; gap: 8px; align-items: center;">
                        <input id="analyticsFrom" type="date" class="form-control" style="width: auto; padding: 6px 10px; font-size: 0.85rem;">
                        <span>-</span>
                        <input id="analyticsTo" type="date" class="form-control" style="width: auto; padding: 6px 10px; font-size: 0.85rem;">
                        <button id="applyAnalyticsRange" type="button" class="btn btn-primary" style="padding: 7px 14px; font-size: 0.85rem;">Áp dụng</button>
                    </div>
                </div>
            </div>

            <!-- 4 THẺ KPI THỰC TẾ -->
            <section class="kpi-grid">
                <div class="kpi-card">
                    <div class="kpi-label">Doanh thu thuần</div>
                    <div id="kpiRevenue" class="kpi-value">--</div>
                    <div id="kpiAov" class="kpi-trend" style="color: #059669;">AOV: --</div>
                </div>
                <div class="kpi-card">
                    <div class="kpi-label">Biên lợi nhuận gộp</div>
                    <div id="kpiMargin" class="kpi-value">--</div>
                    <div id="kpiProfit" class="kpi-trend" style="color: #059669;">Lợi nhuận gộp: --</div>
                </div>
                <div class="kpi-card">
                    <div class="kpi-label">Đơn hàng hợp lệ</div>
                    <div id="kpiOrders" class="kpi-value">--</div>
                    <div id="kpiPending" class="kpi-trend" style="color: var(--primary);">--</div>
                </div>
                <div class="kpi-card">
                    <div class="kpi-label">Phiên Build PC</div>
                    <div id="kpiBuilds" class="kpi-value">--</div>
                    <div id="kpiBuildCr" class="kpi-trend" style="color: #d97706;">CR: --</div>
                </div>
            </section>

            <!-- HÀNG BIỂU ĐỒ 1: DOANH THU & NGUỒN TRAFFIC -->
            <section class="chart-grid-2">
                <div class="panel-card">
                    <h3 style="font-size: 1rem; font-weight: 700; color: var(--navy-dark); margin-bottom: 12px;">Doanh thu &amp; Lợi nhuận gộp theo thời gian</h3>
                    <div id="revenueChart" class="chart-box"></div>
                </div>
                <div class="panel-card">
                    <h3 style="font-size: 1rem; font-weight: 700; color: var(--navy-dark); margin-bottom: 12px;">Nguồn Traffic (UTM)</h3>
                    <div id="trafficChart" class="chart-box"></div>
                </div>
            </section>

            <!-- GIÁM SÁT AN TOÀN & LỐI TẮT PHÂN TÍCH CHUYÊN SÂU -->
            <section class="panel-card">
                <div style="display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 10px; margin-bottom: 14px;">
                    <h3 style="font-size: 1rem; font-weight: 700; color: var(--navy-dark); margin: 0;">Giám sát An toàn &amp; Sự cố hệ thống</h3>
                    <a href="${pageContext.request.contextPath}/admin/analytics" class="btn btn-primary" style="padding: 7px 14px; font-size: 0.84rem; text-decoration: none;">
                        Xem Phân tích chuyên sâu (Network, Funnel, Biên LN) →
                    </a>
                </div>
                <div class="sec-mini-grid">
                    <div class="sec-mini-card">
                        <div style="font-size:0.75rem;color:var(--text-muted);">Tổng Audit Logs</div>
                        <div id="secTotalLogs" style="font-size:1.2rem;font-weight:800;color:var(--navy-dark);">--</div>
                    </div>
                    <div class="sec-mini-card">
                        <div style="font-size:0.75rem;color:var(--text-muted);">Cảnh báo Security/Error</div>
                        <div id="secAlertsCount" style="font-size:1.2rem;font-weight:800;color:#b91c1c;">--</div>
                    </div>
                    <div class="sec-mini-card">
                        <div style="font-size:0.75rem;color:var(--text-muted);">Login Fail / 403</div>
                        <div id="secAuthFail" style="font-size:1.2rem;font-weight:800;color:#b45309;">--</div>
                    </div>
                    <div class="sec-mini-card">
                        <div style="font-size:0.75rem;color:var(--text-muted);">Lỗi thanh toán</div>
                        <div id="secPayFail" style="font-size:1.2rem;font-weight:800;color:#b45309;">--</div>
                    </div>
                </div>
                <div style="overflow-x: auto;">
                    <table class="analytics-table">
                        <thead>
                            <tr>
                                <th>Mức độ</th>
                                <th>Hành động</th>
                                <th>Tác nhân</th>
                                <th>IP</th>
                                <th>Chi tiết</th>
                            </tr>
                        </thead>
                        <tbody id="securityAlertsBody">
                            <tr><td colspan="5" style="text-align:center;color:#64748b;">Đang tải...</td></tr>
                        </tbody>
                    </table>
                </div>
            </section>
        </main>
    </div>

    <script src="${pageContext.request.contextPath}/js/admin-dashboard.js?v=2" defer></script>
</body>
</html>
