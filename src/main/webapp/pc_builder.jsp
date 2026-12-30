<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Build PC Tự Động &amp; Kiểm Tra Tương Thích | PCShop</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/styles/main.css?v=5">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/styles/page.css?v=2">
</head>
<body>

    <jsp:include page="/includes/header.jsp" />

    <main class="container page-shell">
        <div style="display: flex; justify-content: space-between; align-items: flex-end; flex-wrap: wrap; gap: 16px; margin-bottom: 24px;">
            <div>
                <h1 class="page-title">Build PC Tự Động</h1>
                <p class="page-subtitle" style="margin-bottom: 0;">Chọn từng linh kiện — hệ thống sẽ kiểm tra tương thích Socket, chuẩn RAM, kích thước Case và công suất nguồn TDP.</p>
            </div>
            <div style="display: flex; gap: 10px;">
                <button type="button" class="btn-secondary-hero" style="padding: 10px 18px; font-size: 0.88rem; cursor: pointer;" onclick="resetBuild()">Làm mới cấu hình</button>
                <a href="${pageContext.request.contextPath}/catalog" class="btn-secondary-hero" style="padding: 10px 18px; font-size: 0.88rem;">Xem toàn bộ linh kiện</a>
            </div>
        </div>

        <div class="split-layout">
            <!-- CỘT TRÁI: DANH SÁCH 8 LINH KIỆN -->
            <div class="panel-card" style="padding: 16px 24px;">
                <table class="clean-table">
                    <thead>
                        <tr>
                            <th style="width: 140px;">Linh kiện</th>
                            <th>Sản phẩm đã chọn</th>
                            <th style="width: 150px; text-align: right;">Đơn giá</th>
                            <th style="width: 120px; text-align: right;">Thao tác</th>
                        </tr>
                    </thead>
                    <tbody>
                        <c:set var="slots" value="CPU,Mainboard,RAM,VGA,SSD,PSU,Case,Tản nhiệt" />
                        <c:forTokens items="${slots}" delims="," var="slotName">
                            <tr>
                                <td>
                                    <div style="font-weight: 700; color: var(--navy-dark);">${slotName}</div>
                                    <span class="status-badge status-warn" style="margin-top: 4px; font-size: 0.7rem;">Bắt buộc</span>
                                </td>
                                <td>
                                    <div style="color: var(--text-muted); font-size: 0.92rem;">Chưa chọn ${slotName}</div>
                                </td>
                                <td style="text-align: right; font-weight: 700; color: var(--text-muted);">—</td>
                                <td style="text-align: right;">
                                    <a href="${pageContext.request.contextPath}/catalog?category=${slotName}" class="btn-add-to-cart" style="display: inline-block; width: auto; padding: 8px 14px; text-decoration: none;">
                                        + Chọn
                                    </a>
                                </td>
                            </tr>
                        </c:forTokens>
                    </tbody>
                </table>
            </div>

            <!-- CỘT PHẢI: HỘP TÓM TẮT DÍNH (STICKY) -->
            <aside class="sticky-box">
                <div class="panel-card">
                    <h3 style="font-size: 1.1rem; font-weight: 800; color: var(--navy-dark); margin-bottom: 16px;">Tóm tắt cấu hình</h3>

                    <!-- Trạng thái tương thích -->
                    <div id="compatBox" style="background: #ecfdf5; border: 1px solid #a7f3d0; border-radius: 12px; padding: 14px; margin-bottom: 18px;">
                        <div style="display: flex; align-items: center; gap: 8px; font-weight: 700; color: #059669; font-size: 0.9rem;">
                            <span>✓</span> Sẵn sàng kiểm tra tương thích
                        </div>
                        <p style="font-size: 0.8rem; color: #065f46; margin-top: 4px;">
                            Chưa phát hiện xung đột Socket, chuẩn RAM hoặc công suất nguồn.
                        </p>
                    </div>

                    <!-- Chỉ số TDP -->
                    <div style="display: flex; justify-content: space-between; align-items: center; padding: 12px 0; border-bottom: 1px solid var(--border); font-size: 0.9rem;">
                        <span style="color: var(--text-muted);">Công suất ước tính (TDP)</span>
                        <strong style="color: var(--navy-dark);">0 W</strong>
                    </div>
                    <div style="display: flex; justify-content: space-between; align-items: center; padding: 12px 0; border-bottom: 1px solid var(--border); font-size: 0.9rem;">
                        <span style="color: var(--text-muted);">Số linh kiện đã chọn</span>
                        <strong style="color: var(--navy-dark);">0 / 8</strong>
                    </div>

                    <!-- Tổng tiền -->
                    <div style="display: flex; justify-content: space-between; align-items: baseline; padding: 18px 0;">
                        <span style="font-weight: 700; color: var(--navy-dark);">Tổng cộng</span>
                        <span style="font-size: 1.5rem; font-weight: 800; color: var(--accent);">0₫</span>
                    </div>

                    <!-- Các nút hành động -->
                    <div style="display: flex; flex-direction: column; gap: 10px;">
                        <form action="${pageContext.request.contextPath}/pc-builder" method="post">
                            <input type="hidden" name="action" value="add_all_to_cart">
                            <button type="submit" class="btn-primary-hero" style="width: 100%; border: none; cursor: pointer; font-size: 0.95rem;">
                                Thêm cả bộ vào giỏ hàng
                            </button>
                        </form>
                        <a href="${pageContext.request.contextPath}/quote?action=export" class="btn-secondary-hero" style="text-align: center; font-size: 0.9rem;">
                            📄 Xuất báo giá PDF (kèm mã QR)
                        </a>
                        <button type="button" class="btn-secondary-hero" style="cursor: pointer; font-size: 0.9rem;" onclick="alert('Đã chuẩn bị khung chia sẻ liên kết cấu hình!')">
                            🔗 Lưu &amp; Chia sẻ cấu hình
                        </button>
                    </div>
                </div>
            </aside>
        </div>
    </main>

    <jsp:include page="/includes/footer.jsp" />

    <script>
        function resetBuild() {
            if (confirm('Bạn có chắc muốn xóa toàn bộ linh kiện đã chọn?')) {
                window.location.href = '${pageContext.request.contextPath}/pc-builder?action=reset';
            }
        }
    </script>
</body>
</html>