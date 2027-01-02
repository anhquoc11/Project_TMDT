<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<aside class="admin-sidebar">
    <div class="sidebar-brand">
        <a href="${pageContext.request.contextPath}/admin/dashboard" class="logo" style="text-decoration: none; display: flex; align-items: center; gap: 10px; color: #fff; font-weight: 800; font-size: 1.25rem;">
            <svg width="26" height="26" viewBox="0 0 24 24" fill="none" stroke="#38bdf8" stroke-width="2.5">
                <rect x="3" y="3" width="18" height="18" rx="4"/>
                <path d="M9 9h6v6H9z"/>
            </svg>
            PC<span style="color: #38bdf8;">Shop</span>
        </a>
        <div style="font-size: 0.72rem; color: #94a3b8; margin-top: 4px; letter-spacing: 0.06em; text-transform: uppercase;">Admin Panel</div>
    </div>

    <nav class="sidebar-nav">
        <div class="nav-section-label">Tổng quan</div>
        <a href="${pageContext.request.contextPath}/admin/dashboard" class="${param.active == 'dashboard' ? 'nav-item active' : 'nav-item'}">📊 Dashboard &amp; Analytics</a>
        <a href="${pageContext.request.contextPath}/admin/analytics" class="${param.active == 'analytics' ? 'nav-item active' : 'nav-item'}">📈 Phân tích chuyên sâu</a>

        <div class="nav-section-label">Bán hàng &amp; Kho</div>
        <a href="${pageContext.request.contextPath}/admin/products" class="${param.active == 'products' ? 'nav-item active' : 'nav-item'}">🖥️ Sản phẩm</a>
        <a href="${pageContext.request.contextPath}/admin/categories" class="${param.active == 'categories' ? 'nav-item active' : 'nav-item'}">📁 Danh mục</a>
        <a href="${pageContext.request.contextPath}/admin/products?view=components#component-specs" class="${param.active == 'components' ? 'nav-item active' : 'nav-item'}">⚙️ Thông số linh kiện</a>
        <a href="${pageContext.request.contextPath}/admin/inventory" class="${param.active == 'inventory' ? 'nav-item active' : 'nav-item'}">📦 Quản lý kho</a>
        <a href="${pageContext.request.contextPath}/admin/orders" class="${param.active == 'orders' ? 'nav-item active' : 'nav-item'}">🛍️ Đơn hàng</a>
        <a href="${pageContext.request.contextPath}/pc-builder#quote" class="nav-item">📄 Báo giá PDF/QR</a>
        <a href="${pageContext.request.contextPath}/admin/transactions" class="${param.active == 'transactions' ? 'nav-item active' : 'nav-item'}">💳 Giao dịch VNPay</a>

        <div class="nav-section-label">Khách hàng &amp; Marketing</div>
        <a href="${pageContext.request.contextPath}/admin/users" class="${param.active == 'users' ? 'nav-item active' : 'nav-item'}">👥 Người dùng</a>
        <a href="${pageContext.request.contextPath}/admin/vouchers" class="${param.active == 'vouchers' ? 'nav-item active' : 'nav-item'}">🎟️ Voucher</a>
        <a href="${pageContext.request.contextPath}/admin/marketing.jsp" class="${param.active == 'marketing' ? 'nav-item active' : 'nav-item'}">📣 Chiến dịch &amp; UTM</a>

        <div class="nav-section-label">Hệ thống</div>
        <a href="${pageContext.request.contextPath}/admin/audit-logs" class="${param.active == 'audit' ? 'nav-item active' : 'nav-item'}">🛡️ Nhật ký bảo mật</a>
        <a href="${pageContext.request.contextPath}/" class="nav-item" style="margin-top: 16px; border-top: 1px solid rgba(255,255,255,0.08); padding-top: 14px;">← Về trang cửa hàng</a>
    </nav>
</aside>