(function () {
    "use strict";

    const root = document.querySelector("[data-analytics-root]");
    if (!root) return;

    const ctxPath = root.dataset.contextPath || "";
    const endpoint = ctxPath + "/admin/analytics/data";

    const rangeSelect = document.getElementById("analyticsRange");
    const customRangeBox = document.getElementById("customRangeBox");
    const fromInput = document.getElementById("analyticsFrom");
    const toInput = document.getElementById("analyticsTo");
    const applyBtn = document.getElementById("applyAnalyticsRange");
    const rangeLabel = document.getElementById("analyticsRangeLabel");

    const vndFmt = new Intl.NumberFormat("vi-VN", { maximumFractionDigits: 0 });
    const numFmt = new Intl.NumberFormat("vi-VN");

    function initChart(id) {
        const el = document.getElementById(id);
        return el ? echarts.init(el) : null;
    }

    const charts = {
        revenue: initChart("revenueChart"),
        traffic: initChart("trafficChart"),
        funnel: initChart("funnelChart"),
        category: initChart("categoryChart"),
        network: initChart("coPurchaseChart")
    };

    function setText(id, value) {
        const el = document.getElementById(id);
        if (el) el.textContent = value;
    }

    function formatCurrency(val) {
        const n = Number(val) || 0;
        if (Math.abs(n) >= 1_000_000_000) {
            return (n / 1_000_000_000).toFixed(2) + " tỷ";
        }
        if (Math.abs(n) >= 1_000_000) {
            return (n / 1_000_000).toFixed(1) + " triệu";
        }
        return vndFmt.format(n) + " đ";
    }

    function escapeHtml(text) {
        const div = document.createElement("div");
        div.textContent = text == null ? "" : String(text);
        return div.innerHTML;
    }

    function emptyGraphic(message) {
        return {
            title: {
                text: message || "Chưa có dữ liệu trong khoảng thời gian này",
                left: "center",
                top: "middle",
                textStyle: { color: "#64748b", fontSize: 13, fontWeight: 500 }
            }
        };
    }

    function renderKpis(kpis) {
        setText("kpiRevenue", formatCurrency(kpis.revenue));
        setText("kpiAov", "AOV: " + formatCurrency(kpis.aov));

        setText("kpiMargin", (Number(kpis.marginPct) || 0).toFixed(1) + "%");
        setText("kpiProfit", "Lợi nhuận gộp: " + formatCurrency(kpis.grossProfit));

        setText("kpiOrders", numFmt.format(kpis.validOrders || 0));
        setText("kpiPending", (kpis.pendingOrders || 0) + " chờ xử lý · " + (kpis.cancelledOrders || 0) + " hủy/trả");

        setText("kpiBuilds", numFmt.format(kpis.buildStarted || 0));
        setText("kpiBuildCr", "CR: " + (Number(kpis.buildConversionRate) || 0).toFixed(1) + "% (" + (kpis.buildConverted || 0) + " đơn) · " + (kpis.quotesCreated || 0) + " báo giá");

        setText("anaBuildStarted", numFmt.format(kpis.buildStarted || 0));
        setText("anaBuildConverted", numFmt.format(kpis.buildConverted || 0));
        setText("anaBuildCr", (Number(kpis.buildConversionRate) || 0).toFixed(1) + "%");
        setText("anaSavedQuotes", numFmt.format(kpis.savedConfigs || 0) + " / " + numFmt.format(kpis.quotesCreated || 0));
    }

    function renderRevenueChart(series) {
        if (!charts.revenue) return;
        if (!series || series.length === 0) {
            charts.revenue.clear();
            charts.revenue.setOption(emptyGraphic("Chưa có đơn hàng hợp lệ trong kỳ"));
            return;
        }
        charts.revenue.clear();
        charts.revenue.setOption({
            tooltip: {
                trigger: "axis",
                valueFormatter: (v) => vndFmt.format(v) + " đ"
            },
            legend: { data: ["Doanh thu", "Lợi nhuận gộp"] },
            grid: { left: 60, right: 20, top: 40, bottom: 32 },
            xAxis: { type: "category", data: series.map((s) => s.label) },
            yAxis: {
                type: "value",
                axisLabel: {
                    formatter: (v) => v >= 1_000_000 ? (v / 1_000_000) + "tr" : vndFmt.format(v)
                }
            },
            series: [
                {
                    name: "Doanh thu",
                    type: "bar",
                    data: series.map((s) => s.revenue),
                    itemStyle: { color: "#2563eb", borderRadius: [6, 6, 0, 0] }
                },
                {
                    name: "Lợi nhuận gộp",
                    type: "line",
                    smooth: true,
                    data: series.map((s) => s.profit),
                    itemStyle: { color: "#059669" }
                }
            ]
        });
    }

    function renderTrafficChart(utmList) {
        const tbody = document.getElementById("utmTableBody");
        if (tbody) {
            if (!utmList || utmList.length === 0) {
                tbody.innerHTML = '<tr><td colspan="7" style="text-align:center;color:#64748b;">Chưa ghi nhận dữ liệu UTM/Traffic.</td></tr>';
            } else {
                tbody.innerHTML = utmList.map((r) => `
                    <tr>
                        <td><strong>${escapeHtml(r.source)}</strong></td>
                        <td>${escapeHtml(r.medium)}</td>
                        <td>${escapeHtml(r.campaign)}</td>
                        <td style="text-align:right;">${numFmt.format(r.sessions)}</td>
                        <td style="text-align:right;">${numFmt.format(r.shares)}</td>
                        <td style="text-align:right;">${numFmt.format(r.purchases)}</td>
                        <td style="text-align:right;">${(Number(r.conversionRate) || 0).toFixed(1)}%</td>
                    </tr>
                `).join("");
            }
        }

        if (!charts.traffic) return;
        if (!utmList || utmList.length === 0) {
            charts.traffic.clear();
            charts.traffic.setOption(emptyGraphic("Chưa ghi nhận dữ liệu UTM/Traffic"));
            return;
        }
        const bySource = {};
        utmList.forEach((row) => {
            const key = row.source || "Direct / Organic";
            bySource[key] = (bySource[key] || 0) + (Number(row.sessions) || 0);
        });
        const pieData = Object.keys(bySource).map((k) => ({ name: k, value: bySource[k] }));

        charts.traffic.clear();
        charts.traffic.setOption({
            tooltip: { trigger: "item", formatter: "{b}: {c} phiên ({d}%)" },
            legend: {
                orient: "vertical",
                right: 8,
                top: "middle",
                width: "36%",
                itemWidth: 10,
                itemHeight: 10,
                textStyle: { fontSize: 11 }
            },
            series: [{
                type: "pie",
                center: ["34%", "50%"],
                radius: ["40%", "66%"],
                label: { show: false },
                data: pieData
            }]
        });
    }

    function renderFunnelChart(funnel) {
        if (!charts.funnel) return;
        const hasAny = funnel && funnel.some((s) => (Number(s.value) || 0) > 0);
        if (!hasAny) {
            charts.funnel.clear();
            charts.funnel.setOption(emptyGraphic("Chưa có sự kiện phễu Build PC"));
            return;
        }
        charts.funnel.clear();
        charts.funnel.setOption({
            tooltip: { trigger: "item", formatter: "{b}: {c} phiên" },
            series: [{
                type: "funnel",
                left: "10%",
                width: "76%",
                top: 16,
                bottom: 16,
                sort: "none",
                label: { show: true, position: "inside", formatter: "{b}: {c}" },
                data: funnel
            }]
        });
    }

    function renderCategoryMarginChart(categories) {
        const tbody = document.getElementById("categoryMarginBody");
        if (tbody) {
            if (!categories || categories.length === 0) {
                tbody.innerHTML = '<tr><td colspan="6" style="text-align:center;color:#64748b;">Chưa có dữ liệu bán hàng theo danh mục.</td></tr>';
            } else {
                tbody.innerHTML = categories.map((c) => `
                    <tr>
                        <td><strong>${escapeHtml(c.category)}</strong></td>
                        <td style="text-align:right;">${numFmt.format(c.unitsSold)}</td>
                        <td style="text-align:right;">${vndFmt.format(c.revenue)} đ</td>
                        <td style="text-align:right;">${vndFmt.format(c.cost)} đ</td>
                        <td style="text-align:right;color:#059669;font-weight:600;">${vndFmt.format(c.profit)} đ</td>
                        <td style="text-align:right;font-weight:700;">${(Number(c.marginPct) || 0).toFixed(1)}%</td>
                    </tr>
                `).join("");
            }
        }

        if (!charts.category) return;
        if (!categories || categories.length === 0) {
            charts.category.clear();
            charts.category.setOption(emptyGraphic("Chưa có dữ liệu bán hàng theo danh mục"));
            return;
        }
        const sorted = categories.slice().reverse();
        charts.category.clear();
        charts.category.setOption({
            tooltip: {
                trigger: "axis",
                axisPointer: { type: "shadow" },
                formatter: (params) => {
                    const idx = params[0].dataIndex;
                    const item = sorted[idx];
                    return `<strong>${escapeHtml(item.category)}</strong><br/>`
                        + `Doanh thu: ${vndFmt.format(item.revenue)} đ<br/>`
                        + `Lợi nhuận: ${vndFmt.format(item.profit)} đ<br/>`
                        + `Biên lợi nhuận: ${(Number(item.marginPct) || 0).toFixed(1)}%`;
                }
            },
            legend: { data: ["Doanh thu", "Lợi nhuận"] },
            grid: { left: 100, right: 24, top: 36, bottom: 28 },
            xAxis: {
                type: "value",
                axisLabel: {
                    formatter: (v) => v >= 1_000_000 ? (v / 1_000_000) + "tr" : vndFmt.format(v)
                }
            },
            yAxis: { type: "category", data: sorted.map((c) => c.category) },
            series: [
                {
                    name: "Doanh thu",
                    type: "bar",
                    data: sorted.map((c) => c.revenue),
                    itemStyle: { color: "#0f172a", borderRadius: [0, 4, 4, 0] }
                },
                {
                    name: "Lợi nhuận",
                    type: "bar",
                    data: sorted.map((c) => c.profit),
                    itemStyle: { color: "#10b981", borderRadius: [0, 4, 4, 0] }
                }
            ]
        });
    }

    function renderCoPurchaseNetwork(network) {
        const tbody = document.getElementById("coPurchasePairsBody");
        if (tbody) {
            const linksList = (network && network.links) ? network.links : [];
            if (linksList.length === 0) {
                tbody.innerHTML = '<tr><td colspan="3" style="text-align:center;color:#64748b;">Chưa có cặp linh kiện mua kèm.</td></tr>';
            } else {
                tbody.innerHTML = linksList.map((l) => `
                    <tr>
                        <td>${escapeHtml(l.sourceName)}</td>
                        <td>${escapeHtml(l.targetName)}</td>
                        <td style="text-align:right;font-weight:700;">${numFmt.format(l.value)}</td>
                    </tr>
                `).join("");
            }
        }

        if (!charts.network) return;
        if (!network || !network.nodes || network.nodes.length === 0 || !network.links || network.links.length === 0) {
            charts.network.clear();
            charts.network.setOption(emptyGraphic("Chưa đủ đơn hàng nhiều sản phẩm để vẽ mạng mua kèm"));
            return;
        }

        const catSet = Array.from(new Set(network.nodes.map((n) => n.category || "Linh kiện")));
        const categories = catSet.map((name) => ({ name }));

        const nodes = network.nodes.map((n) => ({
            id: n.id,
            name: n.name,
            value: n.value,
            category: catSet.indexOf(n.category || "Linh kiện"),
            symbolSize: Math.max(18, Math.min(48, 16 + Math.sqrt(Number(n.value) || 1) * 6))
        }));

        const links = network.links.map((l) => ({
            source: l.source,
            target: l.target,
            value: l.value,
            lineStyle: {
                width: Math.max(1.5, Math.min(8, Number(l.value) || 1)),
                curveness: 0.15,
                opacity: 0.75
            }
        }));

        charts.network.clear();
        charts.network.setOption({
            tooltip: {
                formatter: (params) => {
                    if (params.dataType === "edge") {
                        const d = network.links[params.dataIndex];
                        return `${escapeHtml(d.sourceName)} + ${escapeHtml(d.targetName)}<br/><strong>${d.value}</strong> đơn mua kèm`;
                    }
                    return `<strong>${escapeHtml(params.data.name)}</strong><br/>Tổng lượt ghép cặp: ${params.data.value}`;
                }
            },
            legend: [{ data: categories.map((c) => c.name), type: "scroll", bottom: 0 }],
            series: [{
                type: "graph",
                layout: "force",
                roam: true,
                draggable: true,
                categories: categories,
                data: nodes,
                links: links,
                label: { show: true, position: "right", fontSize: 11 },
                force: { repulsion: 260, edgeLength: [70, 140] },
                emphasis: { focus: "adjacency" }
            }]
        });
    }

    function renderSecurity(security) {
        if (!security) return;
        setText("secTotalLogs", numFmt.format(security.totalLogs || 0));
        setText("secAlertsCount", numFmt.format((security.securityCount || 0) + (security.errorCount || 0)));
        setText("secAuthFail", numFmt.format(security.authFailCount || 0));
        setText("secPayFail", numFmt.format(security.paymentFailedCount || 0));

        const tbody = document.getElementById("securityAlertsBody");
        if (!tbody) return;
        const alerts = security.recentAlerts || [];
        if (alerts.length === 0) {
            tbody.innerHTML = '<tr><td colspan="5" style="text-align:center;color:#64748b;">Không có cảnh báo bảo mật/lỗi trong kỳ.</td></tr>';
            return;
        }
        tbody.innerHTML = alerts.map((a) => `
            <tr>
                <td><span class="badge-sev sev-${escapeHtml(a.severity)}">${escapeHtml(a.severity)}</span></td>
                <td><code>${escapeHtml(a.action)}</code></td>
                <td>${escapeHtml(a.actor)}</td>
                <td>${escapeHtml(a.ip)}</td>
                <td>${escapeHtml(a.detail)}</td>
            </tr>
        `).join("");
    }

    function renderAll(payload) {
        if (!payload) return;
        if (payload.range && rangeLabel) {
            rangeLabel.textContent = `Dữ liệu từ ${payload.range.startDate} đến ${payload.range.endDate}`;
        }
        renderKpis(payload.kpis || {});
        renderRevenueChart(payload.revenueSeries || []);
        renderTrafficChart(payload.utmTraffic || []);
        renderFunnelChart(payload.funnel || []);
        renderCategoryMarginChart(payload.categoryMargins || []);
        renderCoPurchaseNetwork(payload.coPurchaseNetwork || {});
        renderSecurity(payload.security || {});
    }

    function loadData() {
        const range = rangeSelect ? rangeSelect.value : "30d";
        const params = new URLSearchParams({ range });
        if (range === "custom" && fromInput && toInput && fromInput.value && toInput.value) {
            params.set("from", fromInput.value);
            params.set("to", toInput.value);
        }
        fetch(endpoint + "?" + params.toString(), { credentials: "same-origin" })
            .then((res) => {
                if (!res.ok) throw new Error("HTTP " + res.status);
                return res.json();
            })
            .then(renderAll)
            .catch((err) => {
                console.error("[Dashboard] Không thể tải dữ liệu phân tích:", err);
            });
    }

    if (rangeSelect) {
        rangeSelect.addEventListener("change", () => {
            const isCustom = rangeSelect.value === "custom";
            if (customRangeBox) {
                customRangeBox.style.display = isCustom ? "flex" : "none";
            }
            if (!isCustom) {
                loadData();
            }
        });
    }

    if (applyBtn) {
        applyBtn.addEventListener("click", loadData);
    }

    window.addEventListener("resize", () => {
        Object.values(charts).forEach((c) => {
            if (c) c.resize();
        });
    });

    loadData();
})();
