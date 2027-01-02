<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="pageTitle" value="${product.name} - PCShop" scope="request"/>
<c:set var="extraCss" value="catalog.css" scope="request"/>
<jsp:include page="/includes/header.jsp" />

<style>
    .pd-shell { padding: 28px 0 64px; }
    .pd-breadcrumb {
        font-size: 0.86rem;
        color: #64748b;
        margin-bottom: 18px;
    }
    .pd-breadcrumb a {
        color: #64748b;
        text-decoration: none;
    }
    .pd-breadcrumb a:hover { color: #2563eb; }
    .pd-breadcrumb span { color: #0f172a; font-weight: 600; }

    .pd-card {
        background: #ffffff;
        border: 1px solid #e2e8f0;
        border-radius: 16px;
        padding: 28px;
        box-shadow: 0 2px 10px rgba(15, 23, 42, 0.04);
        margin-bottom: 24px;
    }
    .pd-grid {
        display: grid;
        grid-template-columns: 420px 1fr;
        gap: 32px;
        align-items: start;
    }
    .pd-main-img {
        background: #f8fafc;
        border: 1px solid #e2e8f0;
        border-radius: 14px;
        padding: 24px;
        display: flex;
        align-items: center;
        justify-content: center;
        min-height: 360px;
    }
    .pd-main-img img {
        max-width: 100%;
        max-height: 320px;
        object-fit: contain;
    }
    .pd-thumbs {
        display: flex;
        gap: 10px;
        margin-top: 12px;
        flex-wrap: wrap;
    }
    .pd-thumbs img {
        width: 68px;
        height: 68px;
        object-fit: contain;
        border: 1px solid #cbd5e1;
        border-radius: 10px;
        padding: 4px;
        background: #fff;
        cursor: pointer;
    }
    .pd-thumbs img:hover { border-color: #2563eb; }

    .pd-brand {
        display: inline-block;
        font-size: 0.78rem;
        font-weight: 800;
        text-transform: uppercase;
        color: #2563eb;
        background: #eff6ff;
        padding: 4px 10px;
        border-radius: 6px;
        margin-bottom: 10px;
    }
    .pd-info h1 {
        font-size: 1.65rem;
        font-weight: 800;
        color: #0f172a;
        line-height: 1.3;
        margin: 0 0 10px;
    }
    .pd-rating {
        display: inline-flex;
        align-items: center;
        gap: 6px;
        font-size: 0.9rem;
        font-weight: 700;
        color: #f59e0b;
        margin-bottom: 16px;
    }
    .pd-desc {
        font-size: 0.95rem;
        line-height: 1.65;
        color: #475569;
        margin: 0 0 22px;
    }
    .pd-table-wrap { overflow-x: auto; }
    .pd-table {
        width: 100%;
        border-collapse: collapse;
        font-size: 0.9rem;
    }
    .pd-table th {
        text-align: left;
        font-size: 0.78rem;
        text-transform: uppercase;
        color: #64748b;
        background: #f8fafc;
        padding: 11px 12px;
        border-bottom: 1px solid #e2e8f0;
    }
    .pd-table td {
        padding: 12px;
        border-bottom: 1px solid #e2e8f0;
        vertical-align: middle;
        color: #0f172a;
    }
    .pd-table tr:last-child td { border-bottom: none; }
    .pd-badge {
        display: inline-block;
        padding: 4px 10px;
        border-radius: 999px;
        font-size: 0.76rem;
        font-weight: 700;
    }
    .pd-badge-ok { background: #ecfdf5; color: #059669; }
    .pd-badge-off { background: #fef2f2; color: #dc2626; }

    .pd-btn {
        display: inline-flex;
        align-items: center;
        justify-content: center;
        padding: 8px 14px;
        border-radius: 10px;
        font-size: 0.85rem;
        font-weight: 700;
        border: none;
        cursor: pointer;
        text-decoration: none;
        transition: background 0.2s;
    }
    .pd-btn-primary { background: #2563eb; color: #fff; }
    .pd-btn-primary:hover { background: #1d4ed8; }
    .pd-btn-outline { background: #fff; color: #0f172a; border: 1px solid #cbd5e1; }
    .pd-btn-outline:hover { background: #f1f5f9; }

    .pd-review-form {
        background: #f8fafc;
        border: 1px solid #e2e8f0;
        border-radius: 14px;
        padding: 20px;
        margin-bottom: 24px;
    }
    .pd-review-form label {
        display: block;
        font-size: 0.88rem;
        font-weight: 700;
        color: #0f172a;
        margin: 0 0 6px;
    }
    .pd-review-form select,
    .pd-review-form textarea {
        width: 100%;
        padding: 10px 12px;
        border: 1px solid #cbd5e1;
        border-radius: 10px;
        font-family: inherit;
        font-size: 0.92rem;
        margin-bottom: 12px;
        box-sizing: border-box;
    }
    .pd-review-item {
        padding: 16px 0;
        border-bottom: 1px solid #e2e8f0;
    }
    .pd-review-item:last-child { border-bottom: none; }
    .pd-review-meta {
        display: flex;
        justify-content: space-between;
        align-items: center;
        font-size: 0.86rem;
        margin-bottom: 6px;
        color: #64748b;
    }
    .pd-review-meta strong { color: #0f172a; }

    @media (max-width: 960px) {
        .pd-grid { grid-template-columns: 1fr; }
    }
</style>

<div class="container pd-shell" data-product-view data-product-id="${product.id}">
    <div class="pd-breadcrumb">
        <a href="${pageContext.request.contextPath}/index.jsp">Trang chủ</a> /
        <a href="${pageContext.request.contextPath}/catalog">Sản phẩm</a> /
        <span><c:out value="${product.name}" /></span>
    </div>

    <!-- Thông tin chính -->
    <section class="pd-card">
        <div class="pd-grid">
            <div>
                <div class="pd-main-img">
                    <c:choose>
                        <c:when test="${not empty product.displayImageUrl}">
                            <img id="mainProductImg"
                                 src="${pageContext.request.contextPath}/picture/${product.displayImageUrl}"
                                 alt="<c:out value='${product.name}'/>">
                        </c:when>
                        <c:otherwise>
                            <img src="https://via.placeholder.com/360x300?text=No+Image" alt="No image">
                        </c:otherwise>
                    </c:choose>
                </div>
                <c:if test="${not empty product.firstActiveVariant}">
                    <div class="pd-thumbs">
                        <c:forEach var="img" items="${product.firstActiveVariant.productImages}">
                            <img src="${pageContext.request.contextPath}/picture/${img.imageUrl}"
                                 alt="Thumbnail"
                                 onclick="document.getElementById('mainProductImg').src=this.src;">
                        </c:forEach>
                    </div>
                </c:if>
            </div>

            <div class="pd-info">
                <span class="pd-brand"><c:out value="${product.brand}" /></span>
                <h1><c:out value="${product.name}" /></h1>

                <div class="pd-rating">
                    ★ <fmt:formatNumber value="${avgRating}" maxFractionDigits="1" /> / 5
                    <span style="color: #64748b; font-weight: 400;">(${reviewCount} đánh giá)</span>
                </div>

                <p class="pd-desc"><c:out value="${product.description}" /></p>

                <h3 style="font-size: 1rem; font-weight: 800; color: #0f172a; margin: 0 0 12px;">Các phiên bản (Variants)</h3>
                <div class="pd-table-wrap">
                    <table class="pd-table">
                        <thead>
                            <tr>
                                <th>SKU</th>
                                <th>Thuộc tính</th>
                                <th>Bảo hành</th>
                                <th>Tồn kho</th>
                                <th>Giá</th>
                                <th>Trạng thái</th>
                                <th></th>
                            </tr>
                        </thead>
                        <tbody>
                            <c:forEach var="v" items="${product.variants}">
                                <tr>
                                    <td><strong><c:out value="${v.sku}" /></strong></td>
                                    <td><c:out value="${v.attributes}" /></td>
                                    <td>${v.warrantyMonths} tháng</td>
                                    <td>${v.stockQuantity}</td>
                                    <td style="color: #e11d48; font-weight: 800; white-space: nowrap;">
                                        <fmt:formatNumber value="${v.price}" type="number" groupingUsed="true" /> đ
                                    </td>
                                    <td>
                                        <c:choose>
                                            <c:when test="${!v.active}">
                                                <span class="pd-badge pd-badge-off">Ngừng kinh doanh</span>
                                            </c:when>
                                            <c:when test="${v.inStock}">
                                                <span class="pd-badge pd-badge-ok">Còn hàng</span>
                                            </c:when>
                                            <c:otherwise>
                                                <span class="pd-badge pd-badge-off">Hết hàng</span>
                                            </c:otherwise>
                                        </c:choose>
                                    </td>
                                    <td style="text-align: right; white-space: nowrap;">
                                        <c:if test="${v.inStock}">
                                            <form action="${pageContext.request.contextPath}/cart" method="POST"
                                                  data-track-event="add_to_cart" data-product-id="${product.id}"
                                                  data-product-price="${v.price}" style="margin: 0;">
                                                <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                                                <input type="hidden" name="action" value="add">
                                                <input type="hidden" name="variantId" value="${v.id}">
                                                <button type="submit" class="pd-btn pd-btn-primary">
                                                    Thêm giỏ hàng
                                                </button>
                                            </form>
                                        </c:if>
                                    </td>
                                </tr>
                            </c:forEach>
                        </tbody>
                    </table>
                </div>
            </div>
        </div>
    </section>

    <!-- Thông số kỹ thuật -->
    <section class="pd-card">
        <h2 style="font-size: 1.2rem; font-weight: 800; color: #0f172a; margin: 0 0 12px;">Thông số kỹ thuật</h2>
        <p style="font-size: 0.94rem; color: #475569; line-height: 1.6; margin: 0 0 16px;">
            <c:out value="${product.specifications}" />
        </p>

        <c:if test="${product.productType == 'PCComponent'}">
            <div class="pd-table-wrap">
                <table class="pd-table">
                    <tbody>
                        <c:if test="${not empty product.componentType}">
                            <tr><th style="width: 220px;">Loại linh kiện</th><td><c:out value="${product.componentType}" /></td></tr>
                        </c:if>
                        <c:if test="${not empty product.socket}">
                            <tr><th style="width: 220px;">Socket</th><td><c:out value="${product.socket}" /></td></tr>
                        </c:if>
                        <c:if test="${not empty product.ramType}">
                            <tr><th style="width: 220px;">Chuẩn RAM / VRAM</th><td><c:out value="${product.ramType}" /></td></tr>
                        </c:if>
                        <c:if test="${not empty product.formFactor}">
                            <tr><th style="width: 220px;">Form Factor</th><td><c:out value="${product.formFactor}" /></td></tr>
                        </c:if>
                        <c:if test="${product.powerConsumptionW > 0}">
                            <tr><th style="width: 220px;">Công suất tiêu thụ</th><td>${product.powerConsumptionW} W</td></tr>
                        </c:if>
                    </tbody>
                </table>
            </div>
        </c:if>

        <c:if test="${product.productType == 'Peripheral'}">
            <div class="pd-table-wrap">
                <table class="pd-table">
                    <tbody>
                        <c:if test="${not empty product.connectionType}">
                            <tr><th style="width: 220px;">Chuẩn kết nối</th><td><c:out value="${product.connectionType}" /></td></tr>
                        </c:if>
                        <c:if test="${not empty product.supportedOS}">
                            <tr><th style="width: 220px;">Hệ điều hành hỗ trợ</th><td><c:out value="${product.supportedOS}" /></td></tr>
                        </c:if>
                    </tbody>
                </table>
            </div>
        </c:if>
    </section>

    <!-- Đánh giá -->
    <section class="pd-card">
        <h2 style="font-size: 1.2rem; font-weight: 800; color: #0f172a; margin: 0 0 16px;">Đánh giá từ khách hàng</h2>

        <c:choose>
            <c:when test="${not empty sessionScope.user}">
                <form action="${pageContext.request.contextPath}/product" method="POST" class="pd-review-form">
                    <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                    <input type="hidden" name="productId" value="${product.id}">

                    <label for="rating">Chấm điểm:</label>
                    <select id="rating" name="rating" required>
                        <option value="5">5 sao - Rất tốt</option>
                        <option value="4">4 sao - Tốt</option>
                        <option value="3">3 sao - Bình thường</option>
                        <option value="2">2 sao - Tệ</option>
                        <option value="1">1 sao - Rất tệ</option>
                    </select>

                    <label for="comment">Nhận xét:</label>
                    <textarea id="comment" name="comment" rows="3" required
                              placeholder="Chia sẻ trải nghiệm của bạn về sản phẩm..."></textarea>

                    <button type="submit" class="pd-btn pd-btn-primary">Gửi đánh giá</button>
                </form>
            </c:when>
            <c:otherwise>
                <p style="font-size: 0.92rem; color: #475569; margin-bottom: 18px;">
                    Vui lòng <a href="${pageContext.request.contextPath}/login.jsp" style="color: #2563eb; font-weight: 700; text-decoration: none;">đăng nhập</a> để viết đánh giá.
                </p>
            </c:otherwise>
        </c:choose>

        <div>
            <c:choose>
                <c:when test="${empty reviews}">
                    <p style="color: #64748b; font-size: 0.92rem;">Chưa có đánh giá nào cho sản phẩm này.</p>
                </c:when>
                <c:otherwise>
                    <c:forEach var="r" items="${reviews}">
                        <div class="pd-review-item">
                            <div class="pd-review-meta">
                                <strong>Khách hàng #${r.customerId} — <span style="color: #f59e0b;">${r.rating} ★</span></strong>
                                <span><fmt:formatDate value="${r.createdAt}" pattern="dd/MM/yyyy HH:mm" /></span>
                            </div>
                            <p style="margin: 0; font-size: 0.94rem; color: #334155;"><c:out value="${r.comment}" /></p>
                            <c:if test="${not empty sessionScope.user and sessionScope.user.id == r.customerId}">
                                <div style="margin-top: 10px; display: flex; gap: 8px; flex-wrap: wrap; align-items: center;">
                                    <form action="${pageContext.request.contextPath}/product" method="POST" style="display: inline-flex; gap: 6px; align-items: center;">
                                        <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                                        <input type="hidden" name="action" value="updateReview">
                                        <input type="hidden" name="productId" value="${product.id}">
                                        <input type="hidden" name="reviewId" value="${r.id}">
                                        <select name="rating" style="padding: 5px 8px; border: 1px solid #cbd5e1; border-radius: 8px;">
                                            <c:forEach begin="1" end="5" var="star">
                                                <option value="${star}" ${r.rating == star ? 'selected' : ''}>${star} ★</option>
                                            </c:forEach>
                                        </select>
                                        <input type="text" name="comment" value="<c:out value='${r.comment}'/>" required style="padding: 5px 10px; border: 1px solid #cbd5e1; border-radius: 8px;">
                                        <button type="submit" class="pd-btn pd-btn-outline">Sửa</button>
                                    </form>
                                    <form action="${pageContext.request.contextPath}/product" method="POST" style="display: inline;" onsubmit="return confirm('Xóa đánh giá này?');">
                                        <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                                        <input type="hidden" name="action" value="deleteReview">
                                        <input type="hidden" name="productId" value="${product.id}">
                                        <input type="hidden" name="reviewId" value="${r.id}">
                                        <button type="submit" class="pd-btn pd-btn-outline" style="color: #dc2626; border-color: #fecaca;">Xóa</button>
                                    </form>
                                </div>
                            </c:if>
                        </div>
                    </c:forEach>
                </c:otherwise>
            </c:choose>
        </div>
    </section>
</div>

<jsp:include page="/includes/footer.jsp" />