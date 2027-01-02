<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Tài khoản của tôi | PCShop</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/styles/main.css?v=5">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/styles/page.css?v=2">
    <style>
        .profile-tabs {
            display: flex;
            gap: 8px;
            border-bottom: 1px solid var(--border);
            margin-bottom: 24px;
            overflow-x: auto;
        }
        .tab-btn {
            background: none;
            border: none;
            border-bottom: 3px solid transparent;
            padding: 12px 18px;
            font-family: inherit;
            font-size: 0.92rem;
            font-weight: 700;
            color: var(--text-muted);
            cursor: pointer;
            white-space: nowrap;
        }
        .tab-btn.active {
            color: var(--primary);
            border-bottom-color: var(--primary);
        }
        .tab-pane { display: none; }
        .tab-pane.active { display: block; }
    </style>
</head>
<body>

    <jsp:include page="/includes/header.jsp" />

    <main class="container page-shell">
        <div style="display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 16px; margin-bottom: 24px;">
            <div>
                <h1 class="page-title">Tài khoản của tôi</h1>
                <p class="page-subtitle" style="margin-bottom: 0;">Xin chào, <strong>${not empty sessionScope.user ? sessionScope.user.fullName : 'Khách hàng'}</strong></p>
            </div>
            <a href="${pageContext.request.contextPath}/auth?action=logout" class="btn-secondary-hero" style="padding: 9px 18px; font-size: 0.88rem; text-decoration: none; color: #dc2626; border-color: #fecaca;">
                Đăng xuất
            </a>
        </div>

        <div class="panel-card">
            <div class="profile-tabs">
                <button type="button" class="tab-btn active" onclick="openTab(event, 'tab-info')">Thông tin cá nhân</button>
                <button type="button" class="tab-btn" onclick="openTab(event, 'tab-orders')">Lịch sử đơn hàng</button>
                <button type="button" class="tab-btn" onclick="openTab(event, 'tab-builds')">Cấu hình PC đã lưu</button>
            </div>

            <!-- TAB 1: THÔNG TIN CÁ NHÂN -->
            <div id="tab-info" class="tab-pane active">
                <form action="${pageContext.request.contextPath}/profile" method="post" style="max-width: 560px;">
                    <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                    <input type="hidden" name="action" value="update_info">
                    <div class="form-group">
                        <label for="pfName">Họ và tên</label>
                        <input id="pfName" type="text" name="fullName" class="form-control" value="${sessionScope.user.fullName}">
                    </div>
                    <div class="form-group">
                        <label for="pfEmail">Email</label>
                        <input id="pfEmail" type="email" class="form-control" value="${sessionScope.user.email}" disabled style="background: #f1f5f9;">
                    </div>
                    <div class="form-group">
                        <label for="pfPhone">Số điện thoại</label>
                        <input id="pfPhone" type="tel" name="phone" class="form-control" value="${sessionScope.user.phone}">
                    </div>
                    <button type="submit" class="btn-primary-hero" style="border: none; cursor: pointer; font-size: 0.92rem;">
                        Lưu thay đổi
                    </button>
                </form>
            </div>

            <!-- TAB 2: LỊCH SỬ ĐƠN HÀNG -->
            <div id="tab-orders" class="tab-pane">
                <c:choose>
                    <c:when test="${not empty orders}">
                        <table class="clean-table">
                            <thead>
                                <tr>
                                    <th>Mã đơn</th>
                                    <th>Ngày đặt</th>
                                    <th style="text-align: right;">Tổng tiền</th>
                                    <th>Trạng thái</th>
                                    <th style="text-align: right;">Chi tiết</th>
                                </tr>
                            </thead>
                            <tbody>
                                <c:forEach var="o" items="${orders}">
                                    <tr>
                                        <td><strong>#${o.orderCode}</strong></td>
                                        <td>${o.createdAt}</td>
                                        <td style="text-align: right; font-weight: 700; color: var(--accent);">
                                            <fmt:formatNumber value="${o.totalAmount}" type="number" groupingUsed="true"/>₫
                                        </td>
                                        <td><span class="status-badge status-warn">${o.status}</span></td>
                                        <td style="text-align: right;">
                                            <a href="${pageContext.request.contextPath}/order?id=${o.id}" style="color: var(--primary); font-weight: 600; text-decoration: none;">Xem</a>
                                        </td>
                                    </tr>
                                </c:forEach>
                            </tbody>
                        </table>
                    </c:when>
                    <c:otherwise>
                        <p style="color: var(--text-muted); padding: 24px 0;">Bạn chưa có đơn hàng nào.</p>
                    </c:otherwise>
                </c:choose>
            </div>

            <!-- TAB 3: CẤU HÌNH PC ĐÃ LƯU -->
            <div id="tab-builds" class="tab-pane">
                <c:choose>
                    <c:when test="${not empty savedConfigs}">
                        <table class="clean-table">
                            <thead>
                                <tr>
                                    <th>Tên cấu hình</th>
                                    <th>Ngày lưu</th>
                                    <th style="text-align: right;">Tổng dự kiến</th>
                                    <th style="text-align: right;">Thao tác</th>
                                </tr>
                            </thead>
                            <tbody>
                                <c:forEach var="cfg" items="${savedConfigs}">
                                    <tr>
                                        <td><strong>${cfg.name}</strong></td>
                                        <td>${cfg.createdAt}</td>
                                        <td style="text-align: right; font-weight: 700;">
                                            <fmt:formatNumber value="${cfg.totalPrice}" type="number" groupingUsed="true"/>₫
                                        </td>
                                        <td style="text-align: right;">
                                            <a href="${pageContext.request.contextPath}/pc-builder?load=${cfg.id}" class="btn-add-to-cart" style="display: inline-block; width: auto; padding: 6px 12px; text-decoration: none;">Mở lại</a>
                                        </td>
                                    </tr>
                                </c:forEach>
                            </tbody>
                        </table>
                    </c:when>
                    <c:otherwise>
                        <p style="color: var(--text-muted); padding: 24px 0;">Chưa có cấu hình PC nào được lưu. <a href="${pageContext.request.contextPath}/pc-builder" style="color: var(--primary); font-weight: 600;">Build ngay</a></p>
                    </c:otherwise>
                </c:choose>
            </div>
        </div>
    </main>

    <jsp:include page="/includes/footer.jsp" />

    <script>
        function openTab(evt, tabId) {
            document.querySelectorAll('.tab-pane').forEach(p => p.classList.remove('active'));
            document.querySelectorAll('.tab-btn').forEach(b => b.classList.remove('active'));
            document.getElementById(tabId).classList.add('active');
            evt.currentTarget.classList.add('active');
        }
    </script>
</body>
</html>