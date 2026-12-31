<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Nhật ký bảo mật | PCShop Admin</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/styles/admin.css?v=10">
</head>
<body class="admin-body">
<div class="admin-layout">
    <jsp:include page="/admin/_sidebar.jsp">
        <jsp:param name="active" value="audit" />
    </jsp:include>

    <main class="admin-main">
        <div class="admin-topbar">
            <div>
                <h1>Nhật ký bảo mật (Audit Logs)</h1>
                <p>Ghi nhận toàn bộ sự kiện đăng nhập, phân quyền, thanh toán, báo giá và thao tác quản trị hệ thống.</p>
            </div>
        </div>

        <section class="inv-kpi-grid" style="grid-template-columns: repeat(4, minmax(0, 1fr));">
            <div class="inv-kpi-card">
                <span class="inv-kpi-label">Tổng sự kiện</span>
                <span class="inv-kpi-value"><fmt:formatNumber value="${totalAuditLogs}" type="number" groupingUsed="true"/></span>
                <span class="inv-kpi-sub">Toàn thời gian</span>
            </div>
            <div class="inv-kpi-card">
                <span class="inv-kpi-label">Bảo mật (SECURITY)</span>
                <span class="inv-kpi-value accent"><fmt:formatNumber value="${securityAuditCount}" type="number" groupingUsed="true"/></span>
                <span class="inv-kpi-sub">Admin login / access denied</span>
            </div>
            <div class="inv-kpi-card">
                <span class="inv-kpi-label">Cảnh báo (WARN)</span>
                <span class="inv-kpi-value warn"><fmt:formatNumber value="${warnAuditCount}" type="number" groupingUsed="true"/></span>
                <span class="inv-kpi-sub">Login sai / thanh toán hủy</span>
            </div>
            <div class="inv-kpi-card">
                <span class="inv-kpi-label">Thông tin (INFO)</span>
                <span class="inv-kpi-value" style="color:#059669;"><fmt:formatNumber value="${infoAuditCount}" type="number" groupingUsed="true"/></span>
                <span class="inv-kpi-sub">Nghiệp vụ bình thường</span>
            </div>
        </section>

        <section class="panel-card">
            <form class="inv-filter-bar" method="GET" action="${pageContext.request.contextPath}/admin/audit-logs">
                <div class="inv-filter-field grow">
                    <label for="q">Tìm kiếm</label>
                    <input type="text" id="q" name="q" value="<c:out value='${keyword}'/>"
                           placeholder="Tài khoản, hành động, đối tượng, IP, chi tiết...">
                </div>
                <div class="inv-filter-field">
                    <label for="severity">Mức độ</label>
                    <select id="severity" name="severity">
                        <option value="">Tất cả</option>
                        <option value="SECURITY" ${selectedSeverity == 'SECURITY' ? 'selected' : ''}>SECURITY</option>
                        <option value="WARN" ${selectedSeverity == 'WARN' ? 'selected' : ''}>WARN</option>
                        <option value="INFO" ${selectedSeverity == 'INFO' ? 'selected' : ''}>INFO</option>
                    </select>
                </div>
                <div class="inv-filter-field">
                    <label for="actionFilter">Hành động</label>
                    <select id="actionFilter" name="action">
                        <option value="">Tất cả</option>
                        <c:forEach var="act" items="${availableActions}">
                            <option value="${act}" ${selectedAction == act ? 'selected' : ''}><c:out value="${act}"/></option>
                        </c:forEach>
                    </select>
                </div>
                <button type="submit" class="btn btn-primary-solid" style="height:36px;">Lọc</button>
                <a href="${pageContext.request.contextPath}/admin/audit-logs" class="btn btn-outline btn-rounded" style="height:36px; display:inline-flex; align-items:center;">Đặt lại</a>
            </form>

            <div class="admin-table-wrap">
                <table class="admin-table admin-feature-table">
                    <thead>
                    <tr>
                        <th>Thời gian</th>
                        <th>Mức độ</th>
                        <th>Hành động</th>
                        <th>Người thực hiện</th>
                        <th>IP</th>
                        <th>Đối tượng</th>
                        <th>Chi tiết</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:choose>
                        <c:when test="${empty auditLogs}">
                            <tr><td colspan="7" class="admin-table-empty">Chưa có bản ghi nhật ký bảo mật nào.</td></tr>
                        </c:when>
                        <c:otherwise>
                            <c:forEach var="a" items="${auditLogs}">
                                <tr>
                                    <td style="white-space:nowrap; font-size:0.8rem; color:#475569;">
                                        <fmt:formatDate value="${a.createdAt}" pattern="dd/MM/yyyy HH:mm:ss"/>
                                    </td>
                                    <td>
                                        <c:choose>
                                            <c:when test="${a.severity == 'SECURITY'}">
                                                <span class="stock-state stock-state-out">SECURITY</span>
                                            </c:when>
                                            <c:when test="${a.severity == 'WARN'}">
                                                <span class="stock-state stock-state-low">WARN</span>
                                            </c:when>
                                            <c:otherwise>
                                                <span class="stock-state stock-state-ok"><c:out value="${a.severity}"/></span>
                                            </c:otherwise>
                                        </c:choose>
                                    </td>
                                    <td><span class="inv-ref-code"><c:out value="${a.action}"/></span></td>
                                    <td style="font-weight:600;"><c:out value="${empty a.actorName ? '-' : a.actorName}"/></td>
                                    <td style="font-family:Consolas, monospace; font-size:0.78rem;"><c:out value="${a.ipAddress}"/></td>
                                    <td><span class="power-chip"><c:out value="${empty a.targetRef ? '-' : a.targetRef}"/></span></td>
                                    <td style="max-width:300px; font-size:0.82rem; color:#475569;"><c:out value="${a.detail}"/></td>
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
