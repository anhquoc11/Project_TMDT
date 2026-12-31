<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Xác minh báo giá | PCShop</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/styles/main.css?v=5">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/styles/page.css?v=2">
</head>
<body>
    <jsp:include page="/includes/header.jsp" />

    <main class="container page-shell">
        <div class="panel-card" style="max-width: 780px; margin: 20px auto; padding: 32px;">
            <c:choose>
                <c:when test="${result.valid}">
                    <div style="padding: 16px 18px; border-radius: 12px; background: #ecfdf5; border: 1px solid #6ee7b7; color: #065f46; margin-bottom: 22px;">
                        <strong style="font-size: 1.05rem;">✓ BÁO GIÁ HỢP LỆ &amp; CHÍNH HÃNG</strong>
                        <p style="margin: 6px 0 0; font-size: 0.88rem;"><c:out value="${result.message}"/></p>
                    </div>
                </c:when>
                <c:when test="${result.status == 'EXPIRED'}">
                    <div style="padding: 16px 18px; border-radius: 12px; background: #fffbeb; border: 1px solid #fcd34d; color: #92400e; margin-bottom: 22px;">
                        <strong style="font-size: 1.05rem;">! BÁO GIÁ ĐÃ HẾT HẠN</strong>
                        <p style="margin: 6px 0 0; font-size: 0.88rem;"><c:out value="${result.message}"/></p>
                    </div>
                </c:when>
                <c:otherwise>
                    <div style="padding: 16px 18px; border-radius: 12px; background: #fef2f2; border: 1px solid #fca5a5; color: #991b1b; margin-bottom: 22px;">
                        <strong style="font-size: 1.05rem;">✕ XÁC MINH THẤT BẠI</strong>
                        <p style="margin: 6px 0 0; font-size: 0.88rem;"><c:out value="${result.message}"/></p>
                    </div>
                </c:otherwise>
            </c:choose>

            <c:if test="${not empty quote}">
                <div style="display:grid; grid-template-columns:1fr 1fr; gap:10px 20px; font-size:0.9rem; margin-bottom:20px;">
                    <div><strong>Mã báo giá:</strong> <code><c:out value="${quote.quoteCode}"/></code></div>
                    <div><strong>Ngày lập:</strong> <fmt:formatDate value="${quote.createdAt}" pattern="dd/MM/yyyy HH:mm"/></div>
                    <div><strong>Hiệu lực đến:</strong> <fmt:formatDate value="${quote.expiresAt}" pattern="dd/MM/yyyy HH:mm"/></div>
                    <div><strong>Công suất ước tính:</strong> ${quote.estimatedPowerW} W</div>
                </div>

                <table style="width:100%; border-collapse:collapse; font-size:0.9rem; margin-bottom:20px;">
                    <thead>
                        <tr style="background:#f8fafc;">
                            <th style="padding:10px; border-bottom:1px solid #e2e8f0; text-align:left;">Loại</th>
                            <th style="padding:10px; border-bottom:1px solid #e2e8f0; text-align:left;">Linh kiện</th>
                            <th style="padding:10px; border-bottom:1px solid #e2e8f0; text-align:left;">SKU</th>
                            <th style="padding:10px; border-bottom:1px solid #e2e8f0; text-align:right;">Giá</th>
                        </tr>
                    </thead>
                    <tbody>
                        <c:forEach var="item" items="${items}">
                            <tr>
                                <td style="padding:10px; border-bottom:1px solid #edf2f7;"><strong><c:out value="${item.type}"/></strong></td>
                                <td style="padding:10px; border-bottom:1px solid #edf2f7;"><c:out value="${item.name}"/></td>
                                <td style="padding:10px; border-bottom:1px solid #edf2f7;"><code><c:out value="${item.sku}"/></code></td>
                                <td style="padding:10px; border-bottom:1px solid #edf2f7; text-align:right;">
                                    <fmt:formatNumber value="${item.price}" type="number" maxFractionDigits="0" groupingUsed="true"/>₫
                                </td>
                            </tr>
                        </c:forEach>
                    </tbody>
                </table>

                <div style="display:flex; justify-content:space-between; align-items:center; padding:14px 16px; background:#f8fafc; border-radius:10px; margin-bottom:18px;">
                    <strong>Tổng giá ghi nhận</strong>
                    <strong style="font-size:1.25rem; color:#dc2626;">
                        <fmt:formatNumber value="${quote.totalPrice}" type="number" maxFractionDigits="0" groupingUsed="true"/>₫
                    </strong>
                </div>

                <div style="font-size:0.76rem; color:#64748b; word-break:break-all; margin-bottom:22px;">
                    <strong>Chữ ký HMAC-SHA256:</strong> <code><c:out value="${quote.hmacSignature}"/></code>
                </div>

                <div style="display:flex; gap:10px; flex-wrap:wrap;">
                    <a href="${pageContext.request.contextPath}/quote/pdf?code=${quote.quoteCode}" class="btn-primary-hero" style="text-decoration:none;">Tải PDF</a>
                    <a href="${pageContext.request.contextPath}/quote/print?code=${quote.quoteCode}" class="btn-secondary-hero" style="text-decoration:none;">Xem bản in A4</a>
                    <c:url var="reloadUrl" value="/pc-builder">
                        <c:param name="build" value="${quote.buildJson}"/>
                    </c:url>
                    <a href="${reloadUrl}" class="btn-secondary-hero" style="text-decoration:none;">Mở lại trong Build PC</a>
                </div>
            </c:if>
        </div>
    </main>

    <jsp:include page="/includes/footer.jsp" />
</body>
</html>
