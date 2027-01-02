<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Giỏ hàng | PCShop</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/styles/main.css?v=5">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/styles/page.css?v=2">
</head>
<body>

    <jsp:include page="/includes/header.jsp" />

    <main class="container page-shell">
        <div style="margin-bottom: 24px;">
            <h1 class="page-title">Giỏ hàng của bạn</h1>
            <p class="page-subtitle" style="margin-bottom: 0;">Kiểm tra lại số lượng, áp dụng mã giảm giá trước khi tiến hành đặt hàng.</p>
        </div>

        <c:choose>
            <c:when test="${not empty cartItems}">
                <div class="split-layout">
                    <!-- DANH SÁCH SẢN PHẨM TRONG GIỎ -->
                    <div class="panel-card" style="padding: 16px 24px;">
                        <table class="clean-table">
                            <thead>
                                <tr>
                                    <th>Sản phẩm</th>
                                    <th style="width: 130px; text-align: right;">Đơn giá</th>
                                    <th style="width: 120px; text-align: center;">Số lượng</th>
                                    <th style="width: 140px; text-align: right;">Thành tiền</th>
                                    <th style="width: 60px;"></th>
                                </tr>
                            </thead>
                            <tbody>
                                <c:forEach var="item" items="${cartItems}">
                                    <tr>
                                        <td>
                                            <div style="display: flex; align-items: center; gap: 14px;">
                                                <img src="${item.product.displayImageUrl}" alt="${item.product.name}" style="width: 64px; height: 64px; object-fit: contain; border: 1px solid var(--border); border-radius: 10px; padding: 4px; background: #fff;">
                                                <div>
                                                    <a href="${pageContext.request.contextPath}/product?id=${item.product.id}" style="font-weight: 700; color: var(--navy-dark); text-decoration: none; display: block; margin-bottom: 4px;">
                                                        ${item.product.name}
                                                    </a>
                                                    <span class="status-badge status-ok" style="font-size: 0.72rem;">Còn hàng</span>
                                                </div>
                                            </div>
                                        </td>
                                        <td style="text-align: right; font-weight: 600;">
                                            <fmt:formatNumber value="${item.unitPrice}" type="number" groupingUsed="true"/>₫
                                        </td>
                                        <td style="text-align: center;">
                                            <form action="${pageContext.request.contextPath}/cart" method="post" style="display: inline-flex; align-items: center; gap: 4px;">
                                                <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                                                <input type="hidden" name="action" value="update">
                                                <c:choose>
                                                    <c:when test="${item.productVariantId > 0}">
                                                        <input type="hidden" name="variantId" value="${item.productVariantId}">
                                                    </c:when>
                                                    <c:otherwise>
                                                        <input type="hidden" name="productId" value="${item.product.id}">
                                                    </c:otherwise>
                                                </c:choose>
                                                <input type="number" name="quantity" value="${item.quantity}" min="1" class="form-control" style="width: 68px; text-align: center; padding: 6px 8px;" onchange="this.form.submit()">
                                            </form>
                                        </td>
                                        <td style="text-align: right; font-weight: 700; color: var(--accent);">
                                            <fmt:formatNumber value="${item.subtotal}" type="number" groupingUsed="true"/>₫
                                        </td>
                                        <td style="text-align: right;">
                                            <form action="${pageContext.request.contextPath}/cart" method="post">
                                                <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                                                <input type="hidden" name="action" value="remove">
                                                <c:choose>
                                                    <c:when test="${item.productVariantId > 0}">
                                                        <input type="hidden" name="variantId" value="${item.productVariantId}">
                                                    </c:when>
                                                    <c:otherwise>
                                                        <input type="hidden" name="productId" value="${item.product.id}">
                                                    </c:otherwise>
                                                </c:choose>
                                                <button type="submit" style="background: none; border: none; color: #ef4444; cursor: pointer; font-size: 1.1rem;" title="Xóa">✕</button>
                                            </form>
                                        </td>
                                    </tr>
                                </c:forEach>
                            </tbody>
                        </table>
                    </div>

                    <!-- TÓM TẮT ĐƠN HÀNG & VOUCHER -->
                    <aside class="sticky-box">
                        <div class="panel-card">
                            <h3 style="font-size: 1.1rem; font-weight: 800; color: var(--navy-dark); margin-bottom: 16px;">Tóm tắt giỏ hàng</h3>

                            <form action="${pageContext.request.contextPath}/cart" method="post" style="display: flex; gap: 8px; margin-bottom: 18px;">
                                <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                                <input type="hidden" name="action" value="applyVoucher">
                                <input type="text" name="voucherCode" class="form-control" placeholder="Nhập mã giảm giá..." value="${param.voucherCode}" style="padding: 9px 12px; font-size: 0.9rem;">
                                <button type="submit" class="btn-secondary-hero" style="padding: 9px 14px; font-size: 0.85rem; white-space: nowrap; cursor: pointer;">Áp dụng</button>
                            </form>

                            <div style="display: flex; justify-content: space-between; padding: 10px 0; border-bottom: 1px solid var(--border); font-size: 0.9rem;">
                                <span style="color: var(--text-muted);">Tạm tính</span>
                                <strong><fmt:formatNumber value="${cartTotal}" type="number" groupingUsed="true"/>₫</strong>
                            </div>
                            <div style="display: flex; justify-content: space-between; padding: 10px 0; border-bottom: 1px solid var(--border); font-size: 0.9rem;">
                                <span style="color: var(--text-muted);">Giảm giá Voucher</span>
                                <strong style="color: #059669;">-<fmt:formatNumber value="${not empty discount ? discount : 0}" type="number" groupingUsed="true"/>₫</strong>
                            </div>
                            <div style="display: flex; justify-content: space-between; align-items: baseline; padding: 16px 0;">
                                <span style="font-weight: 700; color: var(--navy-dark);">Tổng cộng</span>
                                <span style="font-size: 1.45rem; font-weight: 800; color: var(--accent);">
                                    <fmt:formatNumber value="${not empty finalTotal ? finalTotal : cartTotal}" type="number" groupingUsed="true"/>₫
                                </span>
                            </div>

                            <a href="${pageContext.request.contextPath}/checkout" class="btn-primary-hero" style="display: block; text-align: center; text-decoration: none; width: 100%;">
                                Tiến hành thanh toán
                            </a>
                            <a href="${pageContext.request.contextPath}/catalog" style="display: block; text-align: center; margin-top: 12px; font-size: 0.88rem; color: var(--text-muted); text-decoration: none;">
                                ← Tiếp tục mua sắm
                            </a>
                        </div>
                    </aside>
                </div>
            </c:when>
            <c:otherwise>
                <div class="panel-card" style="text-align: center; padding: 64px 24px;">
                    <div style="font-size: 3rem; margin-bottom: 12px;">🛒</div>
                    <h2 style="font-size: 1.25rem; font-weight: 700; color: var(--navy-dark); margin-bottom: 8px;">Giỏ hàng của bạn đang trống</h2>
                    <p style="color: var(--text-muted); margin-bottom: 24px;">Hãy chọn thêm linh kiện hoặc sử dụng công cụ Build PC tự động.</p>
                    <div style="display: flex; justify-content: center; gap: 12px; flex-wrap: wrap;">
                        <a href="${pageContext.request.contextPath}/catalog" class="btn-primary-hero" style="text-decoration: none;">Xem linh kiện</a>
                        <a href="${pageContext.request.contextPath}/pc-builder" class="btn-secondary-hero" style="text-decoration: none;">Build PC tự động</a>
                    </div>
                </div>
            </c:otherwise>
        </c:choose>
    </main>

    <jsp:include page="/includes/footer.jsp" />
</body>
</html>