<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Báo giá <c:out value="${quote.quoteCode}"/> | PCShop</title>
    <style>
        body { margin: 0; font-family: Arial, sans-serif; color: #0f172a; background: #f1f5f9; }
        .sheet { max-width: 820px; margin: 24px auto; background: #fff; padding: 36px 40px; border-radius: 12px; box-shadow: 0 8px 28px rgba(15,23,42,.08); }
        .sheet-head { display: flex; justify-content: space-between; align-items: flex-start; border-bottom: 2px solid #0f172a; padding-bottom: 16px; margin-bottom: 20px; }
        .brand { font-size: 1.7rem; font-weight: 900; color: #0f172a; }
        .brand span { color: #2563eb; }
        .meta-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 10px 24px; margin-bottom: 20px; font-size: 0.9rem; }
        table { width: 100%; border-collapse: collapse; margin-bottom: 20px; font-size: 0.9rem; }
        th, td { padding: 10px 12px; border-bottom: 1px solid #e2e8f0; text-align: left; }
        th { background: #f8fafc; font-size: 0.78rem; text-transform: uppercase; color: #475569; }
        .total-row { display: flex; justify-content: space-between; align-items: center; background: #eff6ff; padding: 14px 18px; border-radius: 10px; margin-bottom: 20px; }
        .total-row strong { font-size: 1.35rem; color: #dc2626; }
        .verify-box { display: flex; gap: 18px; align-items: center; border: 1px solid #cbd5e1; border-radius: 10px; padding: 16px; background: #f8fafc; font-size: 0.82rem; }
        .verify-code-box { font-family: Consolas, monospace; word-break: break-all; color: #334155; }
        .print-actions { max-width: 820px; margin: 16px auto 0; display: flex; gap: 10px; justify-content: flex-end; }
        .btn-p { padding: 9px 16px; border-radius: 8px; border: 1px solid #cbd5e1; background: #fff; color: #0f172a; font-weight: 700; cursor: pointer; text-decoration: none; font-size: 0.88rem; }
        .btn-p.primary { background: #2563eb; border-color: #2563eb; color: #fff; }
        @media print {
            body { background: #fff; }
            .print-actions { display: none; }
            .sheet { box-shadow: none; margin: 0; border-radius: 0; padding: 16px; }
        }
    </style>
</head>
<body>
    <div class="print-actions">
        <a class="btn-p" href="${pageContext.request.contextPath}/quote/verify?code=${quote.quoteCode}&amp;sig=${quote.hmacSignature}">Kiểm tra xác thực</a>
        <a class="btn-p" href="${pageContext.request.contextPath}/quote/pdf?code=${quote.quoteCode}">Tải file PDF</a>
        <button class="btn-p primary" onclick="window.print()">In / Lưu PDF (Tiếng Việt)</button>
    </div>

    <div class="sheet">
        <div class="sheet-head">
            <div>
                <div class="brand">PC<span>Shop</span></div>
                <div style="font-size: 0.84rem; color: #64748b;">Hệ thống linh kiện máy tính &amp; Build PC chính hãng</div>
            </div>
            <div style="text-align: right;">
                <div style="font-weight: 800; font-size: 1.15rem;">BÁO GIÁ CẤU HÌNH PC</div>
                <div style="font-family: Consolas, monospace; color: #1d4ed8; font-weight: 700;"><c:out value="${quote.quoteCode}"/></div>
            </div>
        </div>

        <div class="meta-grid">
            <div><strong>Khách hàng:</strong> <c:out value="${empty quote.createdByName ? 'Khách hàng' : quote.createdByName}"/></div>
            <div><strong>Ngày lập:</strong> <fmt:formatDate value="${quote.createdAt}" pattern="dd/MM/yyyy HH:mm"/></div>
            <div><strong>Trạng thái tương thích:</strong>
                <span style="font-weight: 700; color: ${quote.compatible ? '#059669' : '#d97706'};">
                    ${quote.compatible ? 'Tương thích (OK)' : 'Có cảnh báo cần kiểm tra'}
                </span>
            </div>
            <div><strong>Hiệu lực đến:</strong> <fmt:formatDate value="${quote.expiresAt}" pattern="dd/MM/yyyy HH:mm"/></div>
            <div><strong>Công suất ước tính:</strong> ${quote.estimatedPowerW} W
                <c:if test="${quote.recommendedPsuW > 0}">(Khuyến nghị PSU &ge; ${quote.recommendedPsuW} W)</c:if>
            </div>
        </div>

        <table>
            <thead>
                <tr>
                    <th>Loại</th>
                    <th>Tên linh kiện</th>
                    <th>SKU</th>
                    <th style="text-align: right;">Đơn giá</th>
                </tr>
            </thead>
            <tbody>
                <c:forEach var="item" items="${items}">
                    <tr>
                        <td><strong><c:out value="${item.type}"/></strong></td>
                        <td><c:out value="${item.name}"/></td>
                        <td style="font-family: Consolas, monospace; font-size: 0.82rem;"><c:out value="${item.sku}"/></td>
                        <td style="text-align: right; white-space: nowrap;">
                            <fmt:formatNumber value="${item.price}" type="number" maxFractionDigits="0" groupingUsed="true"/>₫
                        </td>
                    </tr>
                </c:forEach>
            </tbody>
        </table>

        <div class="total-row">
            <span style="font-weight: 800; font-size: 1rem;">TỔNG GIÁ THAM KHẢO</span>
            <strong><fmt:formatNumber value="${quote.totalPrice}" type="number" maxFractionDigits="0" groupingUsed="true"/>₫</strong>
        </div>

        <div class="verify-box">
            <div style="flex: 0 0 92px; height: 92px; border: 2px solid #0f172a; border-radius: 8px; display: flex; flex-direction: column; align-items: center; justify-content: center; text-align: center; padding: 6px; background: #fff;">
                <span style="font-size: 0.65rem; font-weight: 800; color: #2563eb;">HMAC-SHA256</span>
                <span style="font-family: Consolas, monospace; font-size: 0.72rem; font-weight: 800; margin-top: 4px;"><c:out value="${quote.quoteCode}"/></span>
                <span style="font-size: 0.6rem; color: #64748b; margin-top: 2px;">XÁC THỰC</span>
            </div>
            <div style="flex: 1;">
                <div style="font-weight: 800; color: #1d4ed8; margin-bottom: 4px;">THÔNG TIN XÁC MINH CHÍNH HÃNG</div>
                <div class="verify-code-box"><strong>Chữ ký:</strong> <c:out value="${quote.hmacSignature}"/></div>
                <div class="verify-code-box" style="margin-top: 4px;"><strong>Link xác minh:</strong> <a href="${verifyUrl}"><c:out value="${verifyUrl}"/></a></div>
            </div>
        </div>

        <p style="font-size: 0.78rem; color: #64748b; margin-top: 16px;">
            Lưu ý: Giá và tồn kho có thể thay đổi theo thời điểm đặt hàng. Vui lòng sử dụng link xác minh để kiểm tra tính toàn vẹn của báo giá.
        </p>
    </div>
</body>
</html>
