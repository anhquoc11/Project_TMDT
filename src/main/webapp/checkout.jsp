<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Thanh toán | PCShop</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/styles/main.css?v=5">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/styles/page.css?v=2">
    <style>
        .pay-option {
            display: flex;
            align-items: center;
            gap: 12px;
            border: 1px solid var(--border);
            border-radius: 12px;
            padding: 14px 16px;
            margin-bottom: 10px;
            cursor: pointer;
            transition: border-color 0.2s, background 0.2s;
        }
        .pay-option:hover {
            border-color: var(--primary);
            background: #f8fafc;
        }
        .pay-option input[type="radio"] {
            accent-color: var(--primary);
            width: 18px;
            height: 18px;
        }
    </style>
</head>
<body>

    <jsp:include page="/includes/header.jsp" />

    <main class="container page-shell">
        <div style="margin-bottom: 24px;">
            <h1 class="page-title">Thanh toán đơn hàng</h1>
            <p class="page-subtitle" style="margin-bottom: 0;">Điền thông tin nhận hàng và chọn phương thức thanh toán phù hợp.</p>
        </div>

        <form action="${pageContext.request.contextPath}/checkout" method="post"
              data-track-event="begin_checkout" data-utm-attach>
            <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
            <c:if test="${not empty error}">
                <div class="alert alert-error" role="alert"><c:out value="${error}" /></div>
            </c:if>
            <div class="split-layout">
                <!-- CỘT TRÁI: ĐỊA CHỈ & PHƯƠNG THỨC THANH TOÁN -->
                <div style="display: flex; flex-direction: column; gap: 20px;">
                    <div class="panel-card">
                        <h3 style="font-size: 1.05rem; font-weight: 800; color: var(--navy-dark); margin-bottom: 16px;">1. Thông tin người nhận</h3>
                        <div style="display: grid; grid-template-columns: 1fr 1fr; gap: 14px;">
                            <div class="form-group">
                                <label for="receiverName">Họ và tên *</label>
                                <input id="receiverName" type="text" name="receiverName" class="form-control" required
                                       value="<c:out value='${not empty param.receiverName ? param.receiverName : sessionScope.user.fullName}'/>"
                                       placeholder="Nguyễn Văn A">
                            </div>
                            <div class="form-group">
                                <label for="phone">Số điện thoại *</label>
                                <input id="phone" type="tel" name="phone" class="form-control" required
                                       value="<c:out value='${not empty param.phone ? param.phone : sessionScope.user.phone}'/>"
                                       placeholder="09xx xxx xxx">
                            </div>
                        </div>
                        <div class="form-group">
                            <label for="email">Email nhận hóa đơn / xác nhận</label>
                            <input id="email" type="email" name="email" class="form-control"
                                   value="<c:out value='${not empty param.email ? param.email : sessionScope.user.email}'/>"
                                   placeholder="email@example.com">
                        </div>
                        <div class="form-group">
                            <label for="shippingAddress">Địa chỉ giao hàng chi tiết *</label>
                            <textarea id="shippingAddress" name="shippingAddress" rows="3" class="form-control" required placeholder="Số nhà, tên đường, phường/xã, quận/huyện, tỉnh/thành..."></textarea>
                        </div>
                    </div>

                    <div class="panel-card">
                        <h3 style="font-size: 1.05rem; font-weight: 800; color: var(--navy-dark); margin-bottom: 16px;">2. Phương thức thanh toán</h3>

                        <label class="pay-option">
                            <input type="radio" name="paymentMethod" value="COD" checked>
                            <div>
                                <div style="font-weight: 700; color: var(--navy-dark); font-size: 0.95rem;">Thanh toán khi nhận hàng (COD)</div>
                                <div style="font-size: 0.82rem; color: var(--text-muted);">Kiểm tra linh kiện trước khi thanh toán cho đơn vị vận chuyển.</div>
                            </div>
                        </label>

                        <label class="pay-option">
                            <input type="radio" name="paymentMethod" value="VNPAY">
                            <div>
                                <div style="font-weight: 700; color: var(--navy-dark); font-size: 0.95rem;">Thanh toán trực tuyến qua VNPay Sandbox</div>
                                <div style="font-size: 0.82rem; color: var(--text-muted);">Hỗ trợ thẻ ATM nội địa, QR Code ngân hàng (môi trường thử nghiệm).</div>
                            </div>
                        </label>

                        <label class="pay-option">
                            <input type="radio" name="paymentMethod" value="INSTALLMENT">
                            <div>
                                <div style="font-weight: 700; color: var(--navy-dark); font-size: 0.95rem;">Trả góp 0% (Mô phỏng Sandbox)</div>
                                <div style="font-size: 0.82rem; color: var(--text-muted);">Kỳ hạn linh hoạt 6 - 12 tháng dành cho đơn hàng cấu hình PC.</div>
                            </div>
                        </label>
                    </div>
                </div>

                <!-- CỘT PHẢI: TÓM TẮT ĐƠN HÀNG -->
                <aside class="sticky-box">
                    <div class="panel-card">
                        <h3 style="font-size: 1.1rem; font-weight: 800; color: var(--navy-dark); margin-bottom: 16px;">Đơn hàng của bạn</h3>

                        <div style="display: flex; flex-direction: column; gap: 10px; border-bottom: 1px solid var(--border); padding-bottom: 14px; margin-bottom: 14px;">
                            <c:forEach var="item" items="${cartItems}">
                                <div style="display: flex; justify-content: space-between; font-size: 0.88rem; gap: 10px;">
                                    <span style="color: var(--text-main);">${item.product.name} <strong>×${item.quantity}</strong></span>
                                    <span style="font-weight: 600; white-space: nowrap;">
                                        <fmt:formatNumber value="${item.subtotal}" type="number" groupingUsed="true"/>₫
                                    </span>
                                </div>
                            </c:forEach>
                        </div>

                        <div style="display: flex; justify-content: space-between; padding: 6px 0; font-size: 0.9rem;">
                            <span style="color: var(--text-muted);">Tạm tính</span>
                            <strong><fmt:formatNumber value="${not empty subtotal ? subtotal : 0}" type="number" groupingUsed="true"/>₫</strong>
                        </div>
                        <c:if test="${not empty discountAmount and discountAmount > 0}">
                            <div style="display: flex; justify-content: space-between; padding: 6px 0; font-size: 0.9rem;">
                                <span style="color: var(--text-muted);">Giảm giá <c:if test="${not empty appliedVoucher}">(<c:out value="${appliedVoucher.code}"/>)</c:if></span>
                                <strong style="color: #059669;">-<fmt:formatNumber value="${discountAmount}" type="number" groupingUsed="true"/>₫</strong>
                            </div>
                        </c:if>
                        <div style="display: flex; justify-content: space-between; padding: 6px 0; font-size: 0.9rem;">
                            <span style="color: var(--text-muted);">Phí vận chuyển</span>
                            <strong><fmt:formatNumber value="${not empty shippingFee ? shippingFee : 0}" type="number" groupingUsed="true"/>₫</strong>
                        </div>
                        <div style="display: flex; justify-content: space-between; align-items: baseline; padding: 14px 0;">
                            <span style="font-weight: 700; color: var(--navy-dark);">Tổng thanh toán</span>
                            <span style="font-size: 1.45rem; font-weight: 800; color: var(--accent);">
                                <fmt:formatNumber value="${not empty finalTotal ? finalTotal : 0}" type="number" groupingUsed="true"/>₫
                            </span>
                        </div>

                        <button type="submit" class="btn-primary-hero" style="width: 100%; border: none; cursor: pointer; font-size: 0.95rem;">
                            Xác nhận đặt hàng
                        </button>
                    </div>
                </aside>
            </div>
        </form>
    </main>

    <jsp:include page="/includes/footer.jsp" />
</body>
</html>