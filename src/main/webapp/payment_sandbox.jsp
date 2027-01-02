<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Cổng thanh toán Sandbox | PCShop</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/styles/main.css?v=5">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/styles/page.css?v=2">
</head>
<body>
    <jsp:include page="/includes/header.jsp" />

    <main class="container page-shell">
        <div class="panel-card" style="max-width: 580px; margin: 24px auto; padding: 36px 32px;">
            <div style="text-align:center; margin-bottom: 24px;">
                <span style="display:inline-block; padding:4px 12px; border-radius:999px; background:#eff6ff; color:#1d4ed8; font-size:0.75rem; font-weight:800; letter-spacing:0.06em;">
                    MÔI TRƯỜNG THỬ NGHIỆM (SANDBOX)
                </span>
                <h1 style="font-size:1.5rem; font-weight:800; color:var(--navy-dark); margin:12px 0 6px;">
                    Xác nhận thanh toán
                    <c:out value="${order.payment != null ? order.payment.provider : 'VNPAY'}" />
                </h1>
                <p style="font-size:0.88rem; color:var(--text-muted); margin:0;">
                    Giao dịch được bảo vệ bằng chữ ký HMAC-SHA256. Khi cấu hình biến môi trường VNPay thật, hệ thống tự chuyển sang cổng VNPay v2.1.0.
                </p>
            </div>

            <div style="background:#f8fafc; border:1px solid #e2e8f0; border-radius:12px; padding:18px 20px; margin-bottom:24px;">
                <div style="display:flex; justify-content:space-between; padding:6px 0; font-size:0.9rem;">
                    <span style="color:#64748b;">Mã đơn hàng</span>
                    <strong>#${order.id}</strong>
                </div>
                <div style="display:flex; justify-content:space-between; padding:6px 0; font-size:0.9rem;">
                    <span style="color:#64748b;">Người nhận</span>
                    <strong><c:out value="${order.receiverName}" /></strong>
                </div>
                <div style="display:flex; justify-content:space-between; padding:6px 0; font-size:0.9rem;">
                    <span style="color:#64748b;">Phương thức</span>
                    <strong><c:out value="${order.payment != null ? order.payment.provider : 'VNPAY'}" /></strong>
                </div>
                <div style="display:flex; justify-content:space-between; padding:10px 0 2px; border-top:1px dashed #cbd5e1; margin-top:8px; font-size:1rem;">
                    <span style="font-weight:700; color:#0f172a;">Số tiền thanh toán</span>
                    <strong style="font-size:1.25rem; color:#dc2626;">
                        <fmt:formatNumber value="${order.totalAmount}" type="number" maxFractionDigits="0" groupingUsed="true" />₫
                    </strong>
                </div>
            </div>

            <form action="${pageContext.request.contextPath}/payment/sandbox" method="POST" style="display:flex; gap:12px; flex-wrap:wrap; justify-content:center;">
                <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                <input type="hidden" name="orderId" value="${order.id}">
                <input type="hidden" name="sig" value="<c:out value='${sig}'/>">
                <button type="submit" name="result" value="success" class="btn-primary-hero" style="border:none; cursor:pointer; flex:1 1 200px;">
                    ✓ Xác nhận thanh toán thành công
                </button>
                <button type="submit" name="result" value="failed" class="btn-secondary-hero" style="cursor:pointer; flex:1 1 160px; color:#dc2626; border-color:#fca5a5;">
                    ✕ Hủy / Thất bại
                </button>
            </form>
        </div>
    </main>

    <jsp:include page="/includes/footer.jsp" />
</body>
</html>
