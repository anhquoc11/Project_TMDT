<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Giao dịch thanh toán | PCShop Admin</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/styles/admin.css?v=11">
</head>
<body class="admin-body">
<div class="admin-layout">
    <jsp:include page="/admin/_sidebar.jsp">
        <jsp:param name="active" value="transactions" />
    </jsp:include>

    <main class="admin-main">
        <div class="admin-topbar">
            <div>
                <h1>Giao dịch thanh toán &amp; VNPay</h1>
                <p>Theo dõi trạng thái thanh toán COD, VNPay Sandbox và Trả góp theo thời gian thực.</p>
            </div>
            <div class="inv-header-actions">
                <a class="btn btn-outline btn-rounded" href="${pageContext.request.contextPath}/admin/orders">Quản lý đơn hàng</a>
            </div>
        </div>

        <section class="inv-kpi-grid">
            <div class="inv-kpi-card">
                <span class="inv-kpi-label">Tổng giao dịch</span>
                <span class="inv-kpi-value"><fmt:formatNumber value="${paymentStats.totalCount}" type="number" groupingUsed="true"/></span>
                <span class="inv-kpi-sub">Tất cả phương thức</span>
            </div>
            <div class="inv-kpi-card">
                <span class="inv-kpi-label">Đã thanh toán</span>
                <span class="inv-kpi-value" style="color:#059669;"><fmt:formatNumber value="${paymentStats.paidCount}" type="number" groupingUsed="true"/></span>
                <span class="inv-kpi-sub">Xác nhận thành công</span>
            </div>
            <div class="inv-kpi-card">
                <span class="inv-kpi-label">Chờ thanh toán</span>
                <span class="inv-kpi-value warn"><fmt:formatNumber value="${paymentStats.unpaidCount}" type="number" groupingUsed="true"/></span>
                <span class="inv-kpi-sub">COD / chưa hoàn tất</span>
            </div>
            <div class="inv-kpi-card">
                <span class="inv-kpi-label">Thất bại / Hủy</span>
                <span class="inv-kpi-value danger"><fmt:formatNumber value="${paymentStats.failedCount}" type="number" groupingUsed="true"/></span>
                <span class="inv-kpi-sub">Đã tự động hoàn kho</span>
            </div>
            <div class="inv-kpi-card">
                <span class="inv-kpi-label">Tổng tiền đã thu</span>
                <span class="inv-kpi-value accent">
                    <fmt:formatNumber value="${paymentStats.totalPaidAmount}" type="number" maxFractionDigits="0" groupingUsed="true"/> đ
                </span>
                <span class="inv-kpi-sub">Các giao dịch PAID</span>
            </div>
        </section>

        <section class="panel-card">
            <form class="inv-filter-bar" method="GET" action="${pageContext.request.contextPath}/admin/transactions">
                <div class="inv-filter-field grow">
                    <label for="q">Tìm kiếm</label>
                    <input type="text" id="q" name="q" value="<c:out value='${keyword}'/>"
                           placeholder="Mã đơn, mã giao dịch, người nhận, SĐT...">
                </div>
                <div class="inv-filter-field">
                    <label for="provider">Phương thức</label>
                    <select id="provider" name="provider">
                        <option value="">Tất cả</option>
                        <option value="COD" ${selectedProvider == 'COD' ? 'selected' : ''}>COD</option>
                        <option value="VNPAY" ${selectedProvider == 'VNPAY' ? 'selected' : ''}>VNPay</option>
                        <option value="INSTALLMENT" ${selectedProvider == 'INSTALLMENT' ? 'selected' : ''}>Trả góp</option>
                    </select>
                </div>
                <div class="inv-filter-field">
                    <label for="status">Trạng thái</label>
                    <select id="status" name="status">
                        <option value="">Tất cả</option>
                        <option value="PAID" ${selectedStatus == 'PAID' ? 'selected' : ''}>PAID</option>
                        <option value="UNPAID" ${selectedStatus == 'UNPAID' ? 'selected' : ''}>UNPAID</option>
                        <option value="FAILED" ${selectedStatus == 'FAILED' ? 'selected' : ''}>FAILED</option>
                    </select>
                </div>
                <button type="submit" class="btn btn-primary-solid" style="height:36px;">Lọc</button>
                <a href="${pageContext.request.contextPath}/admin/transactions" class="btn btn-outline btn-rounded" style="height:36px; display:inline-flex; align-items:center;">Đặt lại</a>
            </form>

            <div class="admin-table-wrap">
                <table class="admin-table admin-feature-table">
                    <thead>
                    <tr>
                        <th>Đơn hàng</th>
                        <th>Khách hàng</th>
                        <th>Phương thức</th>
                        <th>Mã giao dịch</th>
                        <th style="text-align:right;">Số tiền</th>
                        <th>Trạng thái GD</th>
                        <th>Trạng thái đơn</th>
                        <th>Thời gian</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:choose>
                        <c:when test="${empty paymentOrders}">
                            <tr><td colspan="8" class="admin-table-empty">Chưa có giao dịch nào phù hợp.</td></tr>
                        </c:when>
                        <c:otherwise>
                            <c:forEach var="o" items="${paymentOrders}">
                                <tr>
                                    <td><strong>#${o.id}</strong></td>
                                    <td>
                                        <div class="inv-product-meta">
                                            <strong class="admin-table-primary"><c:out value="${empty o.receiverName ? '-' : o.receiverName}"/></strong>
                                            <span class="inv-product-sub"><c:out value="${o.phone}"/></span>
                                        </div>
                                    </td>
                                    <td><span class="spec-chip"><c:out value="${o.payment.provider}"/></span></td>
                                    <td>
                                        <c:choose>
                                            <c:when test="${not empty o.payment.transactionCode}">
                                                <span class="inv-ref-code"><c:out value="${o.payment.transactionCode}"/></span>
                                            </c:when>
                                            <c:otherwise><span style="color:#94a3b8;">-</span></c:otherwise>
                                        </c:choose>
                                    </td>
                                    <td style="text-align:right; white-space:nowrap; font-weight:700;">
                                        <fmt:formatNumber value="${o.payment.amount}" type="number" maxFractionDigits="0" groupingUsed="true"/> đ
                                    </td>
                                    <td>
                                        <c:choose>
                                            <c:when test="${o.payment.status == 'PAID'}">
                                                <span class="stock-state stock-state-ok">PAID</span>
                                            </c:when>
                                            <c:when test="${o.payment.status == 'FAILED'}">
                                                <span class="stock-state stock-state-out">FAILED</span>
                                            </c:when>
                                            <c:otherwise>
                                                <span class="stock-state stock-state-low">UNPAID</span>
                                            </c:otherwise>
                                        </c:choose>
                                    </td>
                                    <td><span class="power-chip">${o.status}</span></td>
                                    <td style="white-space:nowrap; font-size:0.8rem; color:#475569;">
                                        <fmt:formatDate value="${o.payment.paidAt != null ? o.payment.paidAt : o.createdAt}" pattern="dd/MM/yyyy HH:mm"/>
                                    </td>
                                </tr>
                            </c:forEach>
                        </c:otherwise>
                    </c:choose>
                    </tbody>
                </table>
            </div>
        </section>
    </main>
</div>
</body>
</html>
