<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Kết quả thanh toán | PCShop</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/styles/main.css?v=5">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/styles/page.css?v=2">
</head>
<body>

    <jsp:include page="/includes/header.jsp" />

    <main class="container page-shell">
        <div class="panel-card" style="max-width: 560px; margin: 24px auto; text-align: center; padding: 48px 32px;"
             <c:if test="${status == 'success'}">
                 data-purchase-value="${not empty orderAmount ? orderAmount : ''}"
                 data-order-id="<c:out value='${orderCode}'/>"
                 data-event-id="<c:if test='${not empty orderCode}'>purchase_order_${orderCode}</c:if>"
                 data-payment-method="<c:out value='${paymentMethod}'/>"
             </c:if>
             <c:if test="${status != 'success'}">
                 data-payment-failed="true"
                 data-order-id="<c:out value='${orderCode}'/>"
                 data-event-id="<c:if test='${not empty orderCode}'>payment_failed_order_${orderCode}</c:if>"
                 data-payment-method="<c:out value='${paymentMethod}'/>"
             </c:if>>
            <c:choose>
                <c:when test="${status == 'success'}">
                    <div style="width: 64px; height: 64px; border-radius: 50%; background: #ecfdf5; color: #059669; display: flex; align-items: center; justify-content: center; font-size: 2rem; margin: 0 auto 18px;">✓</div>
                    <h1 style="font-size: 1.5rem; font-weight: 800; color: var(--navy-dark); margin-bottom: 8px;">Thanh toán thành công!</h1>
                    <p style="color: var(--text-muted); font-size: 0.95rem; margin-bottom: 24px;">
                        Đơn hàng <strong>#${orderCode}</strong> đã được ghi nhận và xác nhận thanh toán.
                        <c:if test="${not empty transactionCode}">
                            <br><span style="font-size:0.84rem;">Mã giao dịch: <code><c:out value="${transactionCode}"/></code></span>
                        </c:if>
                    </p>
                </c:when>
                <c:otherwise>
                    <div style="width: 64px; height: 64px; border-radius: 50%; background: #fef2f2; color: #dc2626; display: flex; align-items: center; justify-content: center; font-size: 2rem; margin: 0 auto 18px;">✕</div>
                    <h1 style="font-size: 1.5rem; font-weight: 800; color: var(--navy-dark); margin-bottom: 8px;">Giao dịch chưa hoàn tất</h1>
                    <p style="color: var(--text-muted); font-size: 0.95rem; margin-bottom: 24px;">
                        ${not empty message ? message : 'Thanh toán bị hủy hoặc gặp sự cố trong quá trình xử lý.'}
                    </p>
                </c:otherwise>
            </c:choose>

            <div style="display: flex; justify-content: center; gap: 12px; flex-wrap: wrap;">
                <a href="${pageContext.request.contextPath}/profile" class="btn-primary-hero" style="text-decoration: none;">Xem đơn hàng</a>
                <a href="${pageContext.request.contextPath}/" class="btn-secondary-hero" style="text-decoration: none;">Về trang chủ</a>
            </div>
        </div>
    </main>

    <jsp:include page="/includes/footer.jsp" />
</body>
</html>