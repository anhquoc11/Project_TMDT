<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Phân tích chuyên sâu | PCShop Admin</title>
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
        .kpi-label { font-size: 0.82rem; font-weight: 600; color: var(--text-muted); margin-bottom: 8px; }
        .kpi-value { font-size: 1.55rem; font-weight: 800; color: var(--navy-dark); margin-bottom: 4px; }
        .kpi-sub { font-size: 0.8rem; color: var(--text-muted); }
        .chart-grid-2 {
            display: grid;
            grid-template-columns: 1.4fr 1fr;
            gap: 20px;
            margin-bottom: 20px;
        }
        .chart-grid-equal {
            display: grid;
            grid-template-columns: 1fr 1fr;
            gap: 20px;
            margin-bottom: 20px;
        }
        .chart-box { width: 100%; height: 320px; }
        .chart-box-tall { width: 100%; height: 400px; }
        .analytics-table { width: 100%; border-collapse: collapse; font-size: 0.85rem; }
        .analytics-table th, .analytics-table td {
            padding: 10px 12px;
            border-bottom: 1px solid var(--border);
            text-align: left;
        }
        .analytics-table th { font-weight: 700; color: var(--navy-dark); background: #f8fafc; }
        .filter-pill-bar {
            display: none;
            align-items: center;
            gap: 10px;
            flex-wrap: wrap;
            margin-bottom: 16px;
            padding: 10px 14px;
            background: #eff6ff;
            border: 1px solid #bfdbfe;
            border-radius: 10px;
            font-size: 0.85rem;
            color: #1e40af;
        }
        .drilldown-backdrop {
            display: none;
            position: fixed;
            inset: 0;
            background: rgba(15, 23, 42, 0.55);
            z-index: 2000;
            align-items: center;
            justify-content: center;
            padding: 20px;
        }
        .drilldown-backdrop.is-open { display: flex; }
        .drilldown-modal {
            background: #fff;
            border-radius: 14px;
            width: 100%;
            max-width: 820px;
            max-height: 82vh;
            display: flex;
            flex-direction: column;
            box-shadow: 0 20px 50px rgba(15, 23, 42, 0.25);
        }
        .drilldown-head {
            display: flex;
            justify-content: space-between;
            align-items: center;
            padding: 16px 20px;
            border-bottom: 1px solid var(--border);
        }
        .drilldown-body { padding: 16px 20px; overflow-y: auto; }
        @media (max-width: 1100px) {
            .kpi-grid { grid-template-columns: repeat(2, 1fr); }
            .chart-grid-2, .chart-grid-equal { grid-template-columns: 1fr; }
        }
    </style>
</head>
<body class="admin-body">

    <div class="admin-layout" data-analytics-root data-context-path="${pageContext.request.contextPath}">
        <jsp:include page="/admin/_sidebar.jsp">
            <jsp:param name="active" value="analytics" />
        </jsp:include>

        <main class="admin-main">
            <div class="admin-topbar">
                <div>
                    <h1 style="font-size: 1.5rem; font-weight: 800; color: var(--navy-dark); margin: 0;">Phân tích chuyên sâu (Deep-dive Analytics)</h1>
                    <p id="analyticsRangeLabel" style="font-size: 0.85rem; color: var(--text-muted); margin: 4px 0 0;">Đang tải dữ liệu phân tích...</p>
                </div>
                <div style="display: flex; gap: 10px; align-items: center; flex-wrap: wrap;">
                    <select id="analyticsRange" class="form-control" style="width: auto; padding: 8px 14px; font-size: 0.88rem;">
                        <option value="30d" selected>30 ngày gần nhất</option>
                        <option value="7d">7 ngày gần nhất</option>
                        <option value="90d">90 ngày gần nhất</option>
                        <option value="custom">Tùy chọn</option>
                    </select>
                    <select id="analyticsCategory" class="form-control" style="width: auto; padding: 8px 14px; font-size: 0.88rem;">
                        <option value="">Tất cả danh mục</option>
                    </select>
                    <select id="analyticsUtmSource" class="form-control" style="width: auto; padding: 8px 14px; font-size: 0.88rem;">
                        <option value="">Tất cả kênh UTM</option>
                    </select>
                    <div id="customRangeBox" style="display: none; gap: 8px; align-items: center;">
                        <input id="analyticsFrom" type="date" class="form-control" style="width: auto; padding: 6px 10px; font-size: 0.85rem;">
                        <span>-</span>
                        <input id="analyticsTo" type="date" class="form-control" style="width: auto; padding: 6px 10px; font-size: 0.85rem;">
                        <button id="applyAnalyticsRange" type="button" class="btn btn-primary" style="padding: 7px 14px; font-size: 0.85rem;">Áp dụng</button>
                    </div>
                </div>
            </div>

            <div id="activeFilterBar" class="filter-pill-bar">
                <span id="activeFilterText"></span>
                <button id="clearAnalyticsFilters" type="button" class="btn" style="padding: 4px 10px; font-size: 0.8rem; background: #fff; border: 1px solid #93c5fd; color: #1e40af; border-radius: 6px; cursor: pointer;">Xóa bộ lọc chéo</button>
            </div>

            <!-- KPI CHUYỂN ĐỔI BUILD PC -->
            <section class="kpi-grid">
                <div class="kpi-card">
                    <div class="kpi-label">Phiên bắt đầu Build PC</div>
                    <div id="anaBuildStarted" class="kpi-value">--</div>
                    <div class="kpi-sub">Số session duy nhất có <code>build_started</code></div>
                </div>
                <div class="kpi-card">
                    <div class="kpi-label">Phiên Build PC → Mua hàng</div>
                    <div id="anaBuildConverted" class="kpi-value">--</div>
                    <div class="kpi-sub">Cùng session có <code>purchase</code> sau <code>build_started</code></div>
                </div>
                <div class="kpi-card">
                    <div class="kpi-label">Tỷ lệ chuyển đổi Build PC</div>
                    <div id="anaBuildCr" class="kpi-value" style="color: #059669;">--</div>
                    <div class="kpi-sub">Build Converted / Build Started</div>
                </div>
                <div class="kpi-card">
                    <div class="kpi-label">Cấu hình lưu / Báo giá PDF</div>
                    <div id="anaSavedQuotes" class="kpi-value">--</div>
                    <div class="kpi-sub">UserPCConfig / Quote trong kỳ</div>
                </div>
            </section>

            <!-- NETWORK GRAPH + BẢNG CẶP MUA KÈM -->
            <section class="chart-grid-2">
                <div class="panel-card">
                    <div style="display: flex; justify-content: space-between; align-items: baseline; flex-wrap: wrap; gap: 8px; margin-bottom: 12px;">
                        <h3 style="font-size: 1rem; font-weight: 700; color: var(--navy-dark); margin: 0;">Mạng lưới cặp linh kiện hay được mua kèm nhau</h3>
                        <span style="font-size: 0.78rem; color: var(--text-muted);">Bấm vào nút sản phẩm để xem đơn hàng (Drill-down)</span>
                    </div>
                    <div id="coPurchaseChart" class="chart-box-tall"></div>
                </div>
                <div class="panel-card">
                    <h3 style="font-size: 1rem; font-weight: 700; color: var(--navy-dark); margin-bottom: 12px;">Top cặp linh kiện mua kèm (theo số đơn)</h3>
                    <div style="overflow-y: auto; max-height: 400px;">
                        <table class="analytics-table">
                            <thead>
                                <tr>
                                    <th>Linh kiện A</th>
                                    <th>Linh kiện B</th>
                                    <th style="text-align:right;">Số đơn</th>
                                </tr>
                            </thead>
                            <tbody id="coPurchasePairsBody">
                                <tr><td colspan="3" style="text-align:center;color:#64748b;">Đang tải...</td></tr>
                            </tbody>
                        </table>
                    </div>
                </div>
            </section>

            <!-- BIÊN LỢI NHUẬN DANH MỤC (BIỂU ĐỒ + BẢNG CHI TIẾT) -->
            <section class="chart-grid-equal">
                <div class="panel-card">
                    <h3 style="font-size: 1rem; font-weight: 700; color: var(--navy-dark); margin-bottom: 12px;">Phễu chuyển đổi Build PC (Funnel)</h3>
                    <div id="funnelChart" class="chart-box"></div>
                </div>
                <div class="panel-card">
                    <div style="display: flex; justify-content: space-between; align-items: baseline; flex-wrap: wrap; gap: 8px; margin-bottom: 12px;">
                        <h3 style="font-size: 1rem; font-weight: 700; color: var(--navy-dark); margin: 0;">Biên lợi nhuận theo danh mục</h3>
                        <span style="font-size: 0.78rem; color: var(--text-muted);">Bấm vào thanh để lọc chéo (Cross-filter)</span>
                    </div>
                    <div id="categoryChart" class="chart-box"></div>
                </div>
            </section>

            <section class="panel-card" style="margin-bottom: 20px;">
                <h3 style="font-size: 1rem; font-weight: 700; color: var(--navy-dark); margin-bottom: 12px;">Bảng đối soát Biên lợi nhuận theo danh mục (Snapshot tại thời điểm bán)</h3>
                <div style="overflow-x: auto;">
                    <table class="analytics-table">
                        <thead>
                            <tr>
                                <th>Danh mục</th>
                                <th style="text-align:right;">SL bán</th>
                                <th style="text-align:right;">Doanh thu</th>
                                <th style="text-align:right;">Giá vốn</th>
                                <th style="text-align:right;">Lợi nhuận gộp</th>
                                <th style="text-align:right;">Biên LN (%)</th>
                            </tr>
                        </thead>
                        <tbody id="categoryMarginBody">
                            <tr><td colspan="6" style="text-align:center;color:#64748b;">Đang tải...</td></tr>
                        </tbody>
                    </table>
                </div>
            </section>

            <!-- CHI TIẾT UTM -->
            <section class="panel-card">
                <div style="display: flex; justify-content: space-between; align-items: baseline; flex-wrap: wrap; gap: 8px; margin-bottom: 12px;">
                    <h3 style="font-size: 1rem; font-weight: 700; color: var(--navy-dark); margin: 0;">Hiệu quả nguồn Traffic UTM &amp; Chia sẻ cấu hình</h3>
                    <span style="font-size: 0.8rem; color: var(--text-muted);">Đo theo phiên duy nhất (<code>session_id</code>) trong khoảng ngày lọc; UTM attribution lưu tối đa 30 ngày.</span>
                </div>
                <div style="overflow-x: auto;">
                    <table class="analytics-table">
                        <thead>
                            <tr>
                                <th>Source</th>
                                <th>Medium</th>
                                <th>Campaign</th>
                                <th style="text-align:right;">Phiên</th>
                                <th style="text-align:right;">Phiên có chia sẻ</th>
                                <th style="text-align:right;">Phiên mua</th>
                                <th style="text-align:right;">CR (Phiên)</th>
                            </tr>
                        </thead>
                        <tbody id="utmTableBody">
                            <tr><td colspan="7" style="text-align:center;color:#64748b;">Đang tải...</td></tr>
                        </tbody>
                    </table>
                </div>
            </section>
        </main>
    </div>

    <div id="drilldownModal" class="drilldown-backdrop" role="dialog" aria-modal="true" aria-labelledby="drilldownTitle">
        <div class="drilldown-modal">
            <div class="drilldown-head">
                <h3 id="drilldownTitle" style="margin: 0; font-size: 1.05rem; color: var(--navy-dark);">Chi tiết đơn hàng (Drill-down)</h3>
                <button id="closeDrilldown" type="button" style="border: none; background: transparent; font-size: 1.3rem; cursor: pointer; color: #64748b;">&times;</button>
            </div>
            <div class="drilldown-body">
                <table class="analytics-table">
                    <thead>
                        <tr>
                            <th>Mã đơn</th>
                            <th>Thời gian</th>
                            <th>Khách hàng</th>
                            <th>Sản phẩm</th>
                            <th style="text-align:right;">SL</th>
                            <th style="text-align:right;">Doanh thu</th>
                            <th>Trạng thái</th>
                        </tr>
                    </thead>
                    <tbody id="drilldownBody">
                        <tr><td colspan="7" style="text-align:center;color:#64748b;">Đang tải...</td></tr>
                    </tbody>
                </table>
            </div>
        </div>
    </div>

    <script src="${pageContext.request.contextPath}/js/admin-dashboard.js?v=3" defer></script>
</body>
</html>
