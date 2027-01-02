<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="pageTitle" value="Danh sách sản phẩm - PCShop" scope="request"/>
<c:set var="pageDescription" value="Tìm kiếm và lọc linh kiện máy tính, thiết bị công nghệ theo danh mục, mức giá và đánh giá tại PCShop." scope="request"/>
<c:set var="extraCss" value="catalog.css" scope="request"/>
<jsp:include page="/includes/header.jsp" />

<style>
    .catalog-shell { padding: 32px 0 64px; }
    .catalog-layout {
        display: grid;
        grid-template-columns: 255px minmax(0, 1fr);
        gap: 20px;
        align-items: start;
    }
    .filter-card {
        background: #ffffff;
        border: 1px solid #e2e8f0;
        border-top: 3px solid #2563eb;
        border-radius: 6px;
        padding: 16px;
        box-shadow: 0 2px 8px rgba(15, 23, 42, 0.04);
        position: sticky;
        top: 88px;
    }
    .filter-card h3 {
        font-size: 1.05rem;
        font-weight: 800;
        color: #0f172a;
        margin: 0 0 16px;
    }
    .filter-group { margin-bottom: 16px; }
    .filter-group label {
        display: block;
        font-size: 0.85rem;
        font-weight: 700;
        color: #0f172a;
        margin-bottom: 6px;
    }
    .filter-group input,
    .filter-group select {
        width: 100%;
        padding: 9px 12px;
        border: 1px solid #cbd5e1;
        border-radius: 4px;
        font-family: inherit;
        font-size: 0.9rem;
        color: #0f172a;
        background: #fff;
        box-sizing: border-box;
    }
    .filter-group input:focus,
    .filter-group select:focus {
        outline: none;
        border-color: #2563eb;
        box-shadow: 0 0 0 3px rgba(37, 99, 235, 0.12);
    }
    .price-inputs {
        display: grid;
        grid-template-columns: 1fr 1fr;
        gap: 8px;
    }
    .catalog-toolbar {
        display: flex;
        justify-content: space-between;
        align-items: center;
        flex-wrap: wrap;
        gap: 12px;
        border-bottom: 2px solid #e2e8f0;
        padding: 0 0 12px;
        margin-bottom: 14px;
    }
    .catalog-toolbar h2 {
        font-size: 1.25rem;
        font-weight: 800;
        color: #0f172a;
        margin: 0;
    }
    .result-count {
        font-size: 0.9rem;
        color: #64748b;
        font-weight: 600;
        background: #e2e8f0;
        padding: 3px 10px;
        border-radius: 12px;
    }
    .product-grid-modern {
        display: grid;
        grid-template-columns: repeat(3, 1fr);
        gap: 20px;
    }
    .p-card {
        background: #ffffff;
        border: 1px solid #e2e8f0;
        border-radius: 6px;
        padding: 14px;
        display: flex;
        flex-direction: column;
        transition: transform 0.2s, box-shadow 0.2s, border-color 0.2s;
    }
    .p-card:hover {
        transform: translateY(-4px);
        box-shadow: 0 12px 24px rgba(15, 23, 42, 0.08);
        border-color: #93c5fd;
    }
    .p-img-wrap {
        height: 165px;
        display: flex;
        align-items: center;
        justify-content: center;
        background: #ffffff;
        border-radius: 4px;
        padding: 8px;
        margin-bottom: 10px;
        overflow: hidden;
    }
    .p-img-wrap img {
        max-width: 100%;
        max-height: 100%;
        object-fit: contain;
    }
    .p-no-image {
        width: 84%;
        height: 100%;
        display: flex;
        align-items: center;
        justify-content: center;
        background: #d1d1d1;
        color: #8a8a8a;
        font-size: 1rem;
    }
    .p-brand {
        display: inline-block;
        font-size: 0.75rem;
        font-weight: 700;
        text-transform: uppercase;
        color: #2563eb;
        margin-bottom: 5px;
    }
    .p-name {
        font-size: 0.9rem;
        font-weight: 700;
        color: #0f172a;
        text-decoration: none;
        line-height: 1.4;
        margin-bottom: 10px;
        display: -webkit-box;
        -webkit-line-clamp: 2;
        -webkit-box-orient: vertical;
        overflow: hidden;
        min-height: 2.66em;
    }
    .p-name:hover { color: #2563eb; }
    .p-price {
        font-size: 1.15rem;
        font-weight: 800;
        color: #e11d48;
        margin-bottom: 14px;
    }
    .p-actions {
        margin-top: auto;
        display: flex;
        flex-direction: column;
        gap: 6px;
    }
    .btn-modern {
        display: inline-flex;
        align-items: center;
        justify-content: center;
        padding: 9px 14px;
        border-radius: 4px;
        font-size: 0.88rem;
        font-weight: 700;
        text-decoration: none;
        cursor: pointer;
        border: none;
        transition: background 0.2s, border-color 0.2s;
    }
    .btn-modern-primary {
        background: #2563eb;
        color: #ffffff;
    }
    .btn-modern-primary:hover { background: #1d4ed8; }
    .btn-modern-outline {
        background: transparent;
        color: #64748b;
        font-size: 0.8rem;
        padding: 2px 8px;
    }
    .btn-modern-outline:hover { color: #2563eb; }
    .pagination-modern {
        display: flex;
        justify-content: center;
        gap: 8px;
        margin-top: 32px;
    }
    .pagination-modern a,
    .pagination-modern span {
        min-width: 38px;
        height: 38px;
        display: inline-flex;
        align-items: center;
        justify-content: center;
        border-radius: 10px;
        font-size: 0.9rem;
        font-weight: 700;
        text-decoration: none;
        border: 1px solid #e2e8f0;
        background: #fff;
        color: #0f172a;
    }
    .pagination-modern span.active {
        background: #2563eb;
        border-color: #2563eb;
        color: #fff;
    }
    @media (max-width: 1024px) {
        .catalog-layout { grid-template-columns: 1fr; }
        .filter-card { position: static; }
        .product-grid-modern { grid-template-columns: repeat(2, 1fr); }
    }
    @media (max-width: 600px) {
        .product-grid-modern { grid-template-columns: 1fr; }
    }
</style>

<div class="container catalog-shell">
    <div class="catalog-layout">
        <!-- Sidebar bộ lọc -->
        <aside class="filter-card">
            <h3>Bộ lọc sản phẩm</h3>
            <form action="${pageContext.request.contextPath}/catalog" method="GET">
                <div class="filter-group">
                    <label for="keyword">Từ khóa</label>
                    <input type="text" id="keyword" name="keyword"
                           value="<c:out value='${keyword}'/>"
                           placeholder="Tên sản phẩm, hãng...">
                </div>

                <div class="filter-group">
                    <label for="category">Danh mục</label>
                    <select id="category" name="category">
                        <option value="">-- Tất cả danh mục --</option>
                        <c:forEach var="cat" items="${categories}">
                            <option value="${cat.id}" ${selectedCategory == cat.id ? 'selected' : ''}>
                                <c:out value="${cat.name}" />
                            </option>
                        </c:forEach>
                    </select>
                </div>

                <div class="filter-group">
                    <label for="type">Phân loại</label>
                    <select id="type" name="type">
                        <option value="">-- Tất cả --</option>
                        <option value="PCComponent" ${selectedType == 'PCComponent' ? 'selected' : ''}>Linh kiện PC</option>
                        <option value="Peripheral" ${selectedType == 'Peripheral' ? 'selected' : ''}>Thiết bị ngoại vi</option>
                    </select>
                </div>

                <div class="filter-group">
                    <label>Khoảng giá (VNĐ)</label>
                    <div class="price-inputs">
                        <input type="number" name="minPrice" min="0" placeholder="Từ" value="${minPrice}">
                        <input type="number" name="maxPrice" min="0" placeholder="Đến" value="${maxPrice}">
                    </div>
                </div>

                <div class="filter-group">
                    <label for="sort">Sắp xếp</label>
                    <select id="sort" name="sort">
                        <option value="newest" ${selectedSort == 'newest' or empty selectedSort ? 'selected' : ''}>Mới nhất</option>
                        <option value="price_asc" ${selectedSort == 'price_asc' ? 'selected' : ''}>Giá tăng dần</option>
                        <option value="price_desc" ${selectedSort == 'price_desc' ? 'selected' : ''}>Giá giảm dần</option>
                        <option value="rating_desc" ${selectedSort == 'rating_desc' ? 'selected' : ''}>Đánh giá cao nhất</option>
                    </select>
                </div>

                <div style="display: flex; flex-direction: column; gap: 8px; margin-top: 12px;">
                    <button type="submit" class="btn-modern btn-modern-primary">Áp dụng lọc</button>
                    <a href="${pageContext.request.contextPath}/catalog" class="btn-modern btn-modern-outline">Xóa bộ lọc</a>
                </div>
            </form>
        </aside>

        <!-- Danh sách sản phẩm -->
        <section>
            <div class="catalog-toolbar">
                <h2>Sản phẩm</h2>
                <span class="result-count">Tìm thấy <strong style="color: #0f172a;">${totalProducts}</strong> sản phẩm</span>
            </div>

            <div class="product-grid-modern">
                <c:choose>
                    <c:when test="${empty products}">
                        <div style="grid-column: 1 / -1; background: #fff; border: 1px solid #e2e8f0; border-radius: 16px; padding: 48px 20px; text-align: center; color: #64748b;">
                            Không tìm thấy sản phẩm phù hợp với bộ lọc.
                        </div>
                    </c:when>
                    <c:otherwise>
                        <c:forEach var="p" items="${products}">
                            <article class="p-card">
                                <a href="${pageContext.request.contextPath}/product?id=${p.id}" class="p-img-wrap">
                                    <c:choose>
                                        <c:when test="${not empty p.displayImageUrl}">
                                            <img src="${pageContext.request.contextPath}/picture/${p.displayImageUrl}"
                                                 alt="<c:out value='${p.name}'/>"
                                                 onerror="this.onerror=null;this.hidden=true;this.nextElementSibling.hidden=false;">
                                            <span class="p-no-image" role="img" aria-label="Chưa có ảnh sản phẩm" hidden>No Image</span>
                                        </c:when>
                                        <c:otherwise>
                                            <span class="p-no-image" role="img" aria-label="Chưa có ảnh sản phẩm">No Image</span>
                                        </c:otherwise>
                                    </c:choose>
                                </a>
                                <div>
                                    <span class="p-brand"><c:out value="${p.brand}" /></span>
                                </div>
                                <a href="${pageContext.request.contextPath}/product?id=${p.id}" class="p-name">
                                    <c:out value="${p.name}" />
                                </a>

                                <c:if test="${not empty p.firstActiveVariant}">
                                    <div class="p-price">
                                        <fmt:formatNumber value="${p.firstActiveVariant.price}" type="number" groupingUsed="true" /> đ
                                    </div>
                                </c:if>

                                <div class="p-actions">
                                    <a href="${pageContext.request.contextPath}/product?id=${p.id}" class="btn-modern btn-modern-primary">Xem chi tiết</a>
                                    <a href="${pageContext.request.contextPath}/pc-builder?add=${p.id}" class="btn-modern btn-modern-outline" title="Thêm vào Build PC">+ Build</a>
                                </div>
                            </article>
                        </c:forEach>
                    </c:otherwise>
                </c:choose>
            </div>

            <!-- Phân trang -->
            <c:if test="${totalPages > 1}">
                <nav class="pagination-modern" aria-label="Phân trang">
                    <c:forEach begin="1" end="${totalPages}" var="i">
                        <c:choose>
                            <c:when test="${i == currentPage}">
                                <span class="active">${i}</span>
                            </c:when>
                            <c:otherwise>
                                <a href="${pageContext.request.contextPath}/catalog?page=${i}&category=${selectedCategory}&keyword=${keyword}&type=${selectedType}&minPrice=${minPrice}&maxPrice=${maxPrice}&sort=${selectedSort}">
                                    ${i}
                                </a>
                            </c:otherwise>
                        </c:choose>
                    </c:forEach>
                </nav>
            </c:if>
        </section>
    </div>
</div>

<jsp:include page="/includes/footer.jsp" />