<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Đăng nhập | PCShop</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/styles/main.css?v=5">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/styles/page.css?v=2">
</head>
<body>

    <jsp:include page="/includes/header.jsp" />

    <main class="auth-wrapper">
        <div class="auth-card">
            <div style="text-align: center; margin-bottom: 24px;">
                <h1 style="font-size: 1.5rem; font-weight: 800; color: var(--navy-dark); margin-bottom: 6px;">Đăng nhập tài khoản</h1>
                <p style="font-size: 0.9rem; color: var(--text-muted);">Quản lý đơn hàng, địa chỉ và cấu hình PC đã lưu</p>
            </div>

            <c:if test="${not empty error}">
                <div style="background: #fef2f2; border: 1px solid #fecaca; color: #dc2626; padding: 11px 14px; border-radius: 10px; font-size: 0.88rem; margin-bottom: 18px;">
                    ${error}
                </div>
            </c:if>

            <c:if test="${not empty success}">
                <div style="background: #ecfdf5; border: 1px solid #a7f3d0; color: #059669; padding: 11px 14px; border-radius: 10px; font-size: 0.88rem; margin-bottom: 18px;">
                    ${success}
                </div>
            </c:if>

            <form action="${pageContext.request.contextPath}/login" method="post">
                <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                <input type="hidden" name="action" value="login">
                <div class="form-group">
                    <label for="email">Email</label>
                    <input id="email" type="email" name="email" class="form-control" required placeholder="you@example.com" value="${param.email}">
                </div>
                <div class="form-group">
                    <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 6px;">
                        <label for="password" style="margin-bottom: 0;">Mật khẩu</label>
                        <a href="${pageContext.request.contextPath}/forgot-password" style="font-size: 0.82rem; color: var(--primary); text-decoration: none; font-weight: 600;">Quên mật khẩu?</a>
                    </div>
                    <input id="password" type="password" name="password" class="form-control" required placeholder="••••••••">
                </div>
                <button type="submit" class="btn-primary-hero" style="width: 100%; border: none; cursor: pointer; margin-top: 8px; font-size: 0.95rem;">
                    Đăng nhập
                </button>
            </form>

            <p style="text-align: center; font-size: 0.88rem; color: var(--text-muted); margin-top: 22px;">
                Chưa có tài khoản?
                <a href="${pageContext.request.contextPath}/register" style="color: var(--primary); font-weight: 700; text-decoration: none;">Đăng ký ngay</a>
            </p>
        </div>
    </main>

    <jsp:include page="/includes/footer.jsp" />
</body>
</html>