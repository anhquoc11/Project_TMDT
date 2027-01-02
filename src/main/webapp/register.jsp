<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Đăng ký | PCShop</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/styles/main.css?v=5">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/styles/page.css?v=2">
</head>
<body>

    <jsp:include page="/includes/header.jsp" />

    <main class="auth-wrapper">
        <div class="auth-card">
            <div style="text-align: center; margin-bottom: 24px;">
                <h1 style="font-size: 1.5rem; font-weight: 800; color: var(--navy-dark); margin-bottom: 6px;">Tạo tài khoản mới</h1>
                <p style="font-size: 0.9rem; color: var(--text-muted);">Lưu cấu hình PC, nhận báo giá PDF và theo dõi đơn hàng</p>
            </div>

            <c:if test="${not empty error}">
                <div style="background: #fef2f2; border: 1px solid #fecaca; color: #dc2626; padding: 11px 14px; border-radius: 10px; font-size: 0.88rem; margin-bottom: 18px;">
                    ${error}
                </div>
            </c:if>

            <form action="${pageContext.request.contextPath}/auth" method="post">
                <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                <input type="hidden" name="action" value="register">
                <div class="form-group">
                    <label for="fullName">Họ và tên *</label>
                    <input id="fullName" type="text" name="fullName" class="form-control" required placeholder="Nguyễn Văn A" value="${param.fullName}">
                </div>
                <div class="form-group">
                    <label for="email">Email *</label>
                    <input id="email" type="email" name="email" class="form-control" required placeholder="you@example.com" value="${param.email}">
                </div>
                <div class="form-group">
                    <label for="phone">Số điện thoại</label>
                    <input id="phone" type="tel" name="phone" class="form-control" placeholder="09xx xxx xxx" value="${param.phone}">
                </div>
                <div class="form-group">
                    <label for="password">Mật khẩu *</label>
                    <input id="password" type="password" name="password" class="form-control" required minlength="6" placeholder="Tối thiểu 6 ký tự">
                </div>
                <div class="form-group">
                    <label for="confirmPassword">Xác nhận mật khẩu *</label>
                    <input id="confirmPassword" type="password" name="confirmPassword" class="form-control" required minlength="6" placeholder="Nhập lại mật khẩu">
                </div>
                <button type="submit" class="btn-primary-hero" style="width: 100%; border: none; cursor: pointer; margin-top: 8px; font-size: 0.95rem;">
                    Đăng ký tài khoản
                </button>
            </form>

            <p style="text-align: center; font-size: 0.88rem; color: var(--text-muted); margin-top: 22px;">
                Đã có tài khoản?
                <a href="${pageContext.request.contextPath}/login" style="color: var(--primary); font-weight: 700; text-decoration: none;">Đăng nhập</a>
            </p>
        </div>
    </main>

    <jsp:include page="/includes/footer.jsp" />
</body>
</html>