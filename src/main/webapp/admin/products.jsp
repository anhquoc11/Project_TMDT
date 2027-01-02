<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Quản lý Sản phẩm - PC Shop</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/styles/admin.css?v=11">
</head>
<body>
<div class="admin-wrapper">
    <jsp:include page="/admin/_sidebar.jsp">
        <jsp:param name="active" value="${param.view == 'inventory' ? 'inventory' : (param.view == 'components' ? 'components' : 'products')}" />
    </jsp:include>

    <main class="admin-main">
        <div class="admin-header">
            <h1>Quản lý sản phẩm</h1>
        </div>

        <c:if test="${not empty successMsg}">
            <div class="alert-success"><c:out value="${successMsg}" /></div>
        </c:if>
        <c:if test="${not empty errorMsg}">
            <div class="alert-error"><c:out value="${errorMsg}" /></div>
        </c:if>

        <c:if test="${not empty editProduct}">
            <section class="card-box" style="border: 2px solid #2563eb;">
                <h2>Chỉnh sửa sản phẩm #${editProduct.id} — <c:out value="${editProduct.name}" /></h2>
                <form action="${pageContext.request.contextPath}/admin/products" method="POST">
                    <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                    <input type="hidden" name="action" value="updateProduct">
                    <input type="hidden" name="productId" value="${editProduct.id}">

                    <div class="form-grid">
                        <div class="form-group">
                            <label for="epName">Tên sản phẩm</label>
                            <input type="text" id="epName" name="name" required value="<c:out value='${editProduct.name}'/>">
                        </div>
                        <div class="form-group">
                            <label for="epBrand">Hãng sản xuất</label>
                            <input type="text" id="epBrand" name="brand" required value="<c:out value='${editProduct.brand}'/>">
                        </div>
                        <div class="form-group">
                            <label for="epCategory">Danh mục</label>
                            <select id="epCategory" name="categoryId" required>
                                <c:forEach var="cat" items="${categories}">
                                    <option value="${cat.id}" ${editProduct.category != null and editProduct.category.id == cat.id ? 'selected' : ''}>
                                        <c:out value="${cat.name}" />
                                    </option>
                                </c:forEach>
                            </select>
                        </div>
                        <div class="form-group">
                            <label>Phân loại</label>
                            <input type="text" value="${editProduct.productType}" disabled>
                        </div>

                        <c:if test="${editProduct.productType == 'PCComponent'}">
                            <div class="form-group">
                                <label for="epCompType">Loại linh kiện</label>
                                <input type="text" id="epCompType" name="componentType" value="<c:out value='${editProduct.componentType}'/>">
                            </div>
                            <div class="form-group">
                                <label for="epSocket">Socket</label>
                                <input type="text" id="epSocket" name="socket" value="<c:out value='${editProduct.socket}'/>">
                            </div>
                            <div class="form-group">
                                <label for="epRamType">Chuẩn RAM / VRAM</label>
                                <input type="text" id="epRamType" name="ramType" value="<c:out value='${editProduct.ramType}'/>">
                            </div>
                            <div class="form-group">
                                <label for="epFormFactor">Form Factor</label>
                                <input type="text" id="epFormFactor" name="formFactor" value="<c:out value='${editProduct.formFactor}'/>">
                            </div>
                            <div class="form-group">
                                <label for="epPower">Công suất tiêu thụ (W)</label>
                                <input type="number" id="epPower" name="powerConsumptionW" min="0" value="${editProduct.powerConsumptionW}">
                            </div>
                        </c:if>

                        <c:if test="${editProduct.productType == 'Peripheral'}">
                            <div class="form-group">
                                <label for="epConn">Chuẩn kết nối</label>
                                <input type="text" id="epConn" name="connectionType" value="<c:out value='${editProduct.connectionType}'/>">
                            </div>
                            <div class="form-group">
                                <label for="epOS">Hệ điều hành hỗ trợ</label>
                                <input type="text" id="epOS" name="supportedOS" value="<c:out value='${editProduct.supportedOS}'/>">
                            </div>
                        </c:if>

                        <div class="form-group full">
                            <label for="epSpecs">Thông số kỹ thuật</label>
                            <textarea id="epSpecs" name="specifications" rows="2"><c:out value='${editProduct.specifications}'/></textarea>
                        </div>
                        <div class="form-group full">
                            <label for="epDesc">Mô tả</label>
                            <textarea id="epDesc" name="description" rows="2"><c:out value='${editProduct.description}'/></textarea>
                        </div>
                    </div>

                    <button type="submit" class="btn">Lưu sản phẩm</button>
                    <a href="${pageContext.request.contextPath}/admin/products" class="btn btn-outline">Hủy</a>
                </form>
            </section>
        </c:if>

        <c:if test="${not empty editVariant}">
            <section class="card-box" style="border: 2px solid #2563eb;">
                <h2>Chỉnh sửa biến thể #${editVariant.id} — <c:out value="${editVariant.product.name}" /></h2>
                <form action="${pageContext.request.contextPath}/admin/products" method="POST" enctype="multipart/form-data">
                    <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                    <input type="hidden" name="action" value="updateVariant">
                    <input type="hidden" name="variantId" value="${editVariant.id}">

                    <div class="form-grid">
                        <div class="form-group">
                            <label for="eSku">SKU</label>
                            <input type="text" id="eSku" name="sku" required value="<c:out value='${editVariant.sku}'/>">
                        </div>
                        <div class="form-group">
                            <label for="ePrice">Giá bán (VNĐ)</label>
                            <input type="number" id="ePrice" name="price" min="0" required value="${editVariant.price}">
                        </div>
                        <div class="form-group">
                            <label for="eCostPrice">Giá vốn (VNĐ)</label>
                            <input type="number" id="eCostPrice" name="costPrice" min="0" value="${editVariant.costPrice}">
                        </div>
                        <div class="form-group">
                            <label for="eStock">Tồn kho</label>
                            <input type="number" id="eStock" name="stockQuantity" min="0" required value="${editVariant.stockQuantity}">
                        </div>
                        <div class="form-group">
                            <label for="eWarranty">Bảo hành (tháng)</label>
                            <input type="number" id="eWarranty" name="warrantyMonths" min="0" value="${editVariant.warrantyMonths}">
                        </div>
                        <div class="form-group">
                            <label for="eAttr">Thuộc tính</label>
                            <input type="text" id="eAttr" name="attributes" value="<c:out value='${editVariant.attributes}'/>">
                        </div>
                        <div class="form-group">
                            <label>Trạng thái bán</label>
                            <div class="checkbox-row">
                                <label>
                                    <input type="checkbox" name="active" ${editVariant.active ? 'checked' : ''}>
                                    Còn hàng (Đang kích hoạt)
                                </label>
                            </div>
                        </div>
                        <div class="form-group">
                            <label for="eImages">Upload thêm ảnh vào /picture (tùy chọn)</label>
                            <input type="file" id="eImages" name="imageFiles" accept="image/*" multiple>
                        </div>
                    </div>

                    <c:if test="${not empty editVariant.productImages}">
                        <div style="display:flex; gap:8px; margin-bottom:12px; flex-wrap:wrap;">
                            <c:forEach var="img" items="${editVariant.productImages}">
                                <img class="thumb-img" src="${pageContext.request.contextPath}/picture/${img.imageUrl}" alt="Ảnh biến thể">
                            </c:forEach>
                        </div>
                    </c:if>

                    <button type="submit" class="btn">Lưu thay đổi</button>
                    <a href="${pageContext.request.contextPath}/admin/products" class="btn btn-outline">Hủy</a>
                </form>
            </section>
        </c:if>

        <section class="card-box">
            <h2>Thêm sản phẩm mới (kèm biến thể &amp; upload ảnh vào /picture)</h2>
            <form action="${pageContext.request.contextPath}/admin/products" method="POST" enctype="multipart/form-data">
                <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                <input type="hidden" name="action" value="addProduct">

                <div class="form-grid">
                    <div class="form-group">
                        <label for="name">Tên sản phẩm</label>
                        <input type="text" id="name" name="name" required>
                    </div>
                    <div class="form-group">
                        <label for="brand">Hãng sản xuất</label>
                        <input type="text" id="brand" name="brand" required>
                    </div>
                    <div class="form-group">
                        <label for="categoryId">Danh mục</label>
                        <select id="categoryId" name="categoryId" required>
                            <c:forEach var="cat" items="${categories}">
                                <option value="${cat.id}"><c:out value="${cat.name}" /></option>
                            </c:forEach>
                        </select>
                    </div>
                    <div class="form-group">
                        <label for="productType">Phân loại</label>
                        <select id="productType" name="productType" onchange="toggleProductType()">
                            <option value="PCComponent">Linh kiện PC (PCComponent)</option>
                            <option value="Peripheral">Thiết bị ngoại vi (Peripheral)</option>
                        </select>
                    </div>
                </div>

                <!-- Thuộc tính PCComponent -->
                <div id="pcComponentFields" class="form-grid">
                    <div class="form-group">
                        <label for="componentType">Loại linh kiện (CPU, GPU, RAM...)</label>
                        <input type="text" id="componentType" name="componentType">
                    </div>
                    <div class="form-group">
                        <label for="socket">Socket</label>
                        <input type="text" id="socket" name="socket">
                    </div>
                    <div class="form-group">
                        <label for="ramType">Chuẩn RAM / VRAM</label>
                        <input type="text" id="ramType" name="ramType">
                    </div>
                    <div class="form-group">
                        <label for="formFactor">Form Factor</label>
                        <input type="text" id="formFactor" name="formFactor">
                    </div>
                    <div class="form-group">
                        <label for="powerConsumptionW">Công suất tiêu thụ (W)</label>
                        <input type="number" id="powerConsumptionW" name="powerConsumptionW" min="0" value="0">
                    </div>
                </div>

                <!-- Thuộc tính Peripheral -->
                <div id="peripheralFields" class="form-grid" style="display:none;">
                    <div class="form-group">
                        <label for="connectionType">Chuẩn kết nối</label>
                        <input type="text" id="connectionType" name="connectionType" placeholder="USB, Wireless, Bluetooth...">
                    </div>
                    <div class="form-group">
                        <label for="supportedOS">Hệ điều hành hỗ trợ</label>
                        <input type="text" id="supportedOS" name="supportedOS" placeholder="Windows, macOS, Linux">
                    </div>
                </div>

                <div class="form-grid">
                    <div class="form-group full">
                        <label for="specifications">Thông số kỹ thuật</label>
                        <textarea id="specifications" name="specifications" rows="2"></textarea>
                    </div>
                    <div class="form-group full">
                        <label for="description">Mô tả</label>
                        <textarea id="description" name="description" rows="2"></textarea>
                    </div>
                </div>

                <h3>Biến thể đầu tiên &amp; Hình ảnh</h3>
                <div class="form-grid">
                    <div class="form-group">
                        <label for="sku">SKU</label>
                        <input type="text" id="sku" name="sku" required placeholder="VD: MSI-RTX5060-8G">
                    </div>
                    <div class="form-group">
                        <label for="price">Giá bán (VNĐ)</label>
                        <input type="number" id="price" name="price" min="0" required>
                    </div>
                    <div class="form-group">
                        <label for="costPrice">Giá vốn (VNĐ)</label>
                        <input type="number" id="costPrice" name="costPrice" min="0" value="0">
                    </div>
                    <div class="form-group">
                        <label for="stockQuantity">Tồn kho</label>
                        <input type="number" id="stockQuantity" name="stockQuantity" min="0" value="10" required>
                    </div>
                    <div class="form-group">
                        <label for="warrantyMonths">Bảo hành (tháng)</label>
                        <input type="number" id="warrantyMonths" name="warrantyMonths" min="0" value="36">
                    </div>
                    <div class="form-group">
                        <label for="attributes">Thuộc tính biến thể</label>
                        <input type="text" id="attributes" name="attributes" placeholder="VD: 8GB GDDR7 - Đen">
                    </div>
                    <div class="form-group full">
                        <label for="imageFiles">Chọn ảnh sản phẩm (lưu vào thư mục /picture)</label>
                        <input type="file" id="imageFiles" name="imageFiles" accept="image/*" multiple>
                    </div>
                </div>

                <button type="submit" class="btn">Lưu sản phẩm</button>
            </form>
        </section>

        <section class="card-box">
            <h2>Thêm biến thể cho sản phẩm có sẵn</h2>
            <form action="${pageContext.request.contextPath}/admin/products" method="POST" enctype="multipart/form-data">
                <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                <input type="hidden" name="action" value="addVariant">
                <div class="form-grid">
                    <div class="form-group">
                        <label for="variantProductId">Chọn sản phẩm</label>
                        <select id="variantProductId" name="productId" required>
                            <c:forEach var="p" items="${products}">
                                <option value="${p.id}">#${p.id} - <c:out value="${p.name}" /></option>
                            </c:forEach>
                        </select>
                    </div>
                    <div class="form-group">
                        <label for="vSku">SKU mới</label>
                        <input type="text" id="vSku" name="sku" required>
                    </div>
                    <div class="form-group">
                        <label for="vPrice">Giá bán (VNĐ)</label>
                        <input type="number" id="vPrice" name="price" min="0" required>
                    </div>
                    <div class="form-group">
                        <label for="vCostPrice">Giá vốn (VNĐ)</label>
                        <input type="number" id="vCostPrice" name="costPrice" min="0" value="0">
                    </div>
                    <div class="form-group">
                        <label for="vStock">Tồn kho</label>
                        <input type="number" id="vStock" name="stockQuantity" min="0" value="10" required>
                    </div>
                    <div class="form-group">
                        <label for="vWarranty">Bảo hành (tháng)</label>
                        <input type="number" id="vWarranty" name="warrantyMonths" min="0" value="36">
                    </div>
                    <div class="form-group">
                        <label for="vAttr">Thuộc tính</label>
                        <input type="text" id="vAttr" name="attributes">
                    </div>
                    <div class="form-group">
                        <label for="vImages">Ảnh biến thể</label>
                        <input type="file" id="vImages" name="imageFiles" accept="image/*" multiple>
                    </div>
                </div>
                <button type="submit" class="btn">Thêm biến thể</button>
            </form>
        </section>

        <section class="admin-feature-section component-specs-section" id="component-specs">
            <div class="admin-feature-heading">
                <div>
                    <span class="admin-eyebrow">PC COMPONENTS</span>
                    <h2>Thông số linh kiện</h2>
                    <p>Tra cứu thông số kỹ thuật và mở nhanh biểu mẫu chỉnh sửa linh kiện.</p>
                </div>
                <a class="btn btn-outline" href="${pageContext.request.contextPath}/admin/products">Quản lý sản phẩm</a>
            </div>
            <div class="admin-table-wrap">
                <table class="admin-table admin-feature-table">
                    <thead>
                        <tr>
                            <th>Linh kiện</th>
                            <th>Loại</th>
                            <th>Socket</th>
                            <th>Chuẩn RAM</th>
                            <th>Form factor</th>
                            <th>Công suất</th>
                            <th>Hành động</th>
                        </tr>
                    </thead>
                    <tbody>
                        <c:set var="hasComponents" value="${false}" />
                        <c:forEach var="p" items="${products}">
                            <c:if test="${p.productType == 'PCComponent'}">
                                <c:set var="hasComponents" value="${true}" />
                                <tr>
                                    <td><strong class="admin-table-primary"><c:out value="${p.name}" /></strong></td>
                                    <td><span class="spec-chip"><c:out value="${empty p.componentType ? 'Linh kiện PC' : p.componentType}" /></span></td>
                                    <td><c:out value="${empty p.socket ? '-' : p.socket}" /></td>
                                    <td><c:out value="${empty p.ramType ? '-' : p.ramType}" /></td>
                                    <td><c:out value="${empty p.formFactor ? '-' : p.formFactor}" /></td>
                                    <td><span class="power-chip">${p.powerConsumptionW} W</span></td>
                                    <td>
                                        <a href="${pageContext.request.contextPath}/admin/products?editProductId=${p.id}"
                                           class="btn btn-outline btn-sm">Sửa thông số</a>
                                    </td>
                                </tr>
                            </c:if>
                        </c:forEach>
                        <c:if test="${not hasComponents}">
                            <tr><td colspan="7" class="admin-table-empty">Chưa có linh kiện PC nào.</td></tr>
                        </c:if>
                    </tbody>
                </table>
            </div>
        </section>

        <section class="admin-feature-section inventory-section" id="inventory">
            <div class="admin-feature-heading">
                <div>
                    <span class="admin-eyebrow">INVENTORY CONTROL</span>
                    <h2>Quản lý tồn kho</h2>
                    <p>Theo dõi nhanh số lượng từng SKU. Để nhập/xuất/kiểm kê và xem lịch sử kho, hãy mở trang Quản lý kho đầy đủ.</p>
                </div>
                <div style="display:flex; gap:12px; align-items:center; flex-wrap:wrap;">
                    <div class="stock-legend">
                        <span><i class="stock-dot stock-dot-ok"></i>Còn hàng</span>
                        <span><i class="stock-dot stock-dot-low"></i>Sắp hết</span>
                        <span><i class="stock-dot stock-dot-out"></i>Hết hàng</span>
                    </div>
                    <a class="btn btn-primary-solid" href="${pageContext.request.contextPath}/admin/inventory">Mở Quản lý kho &rarr;</a>
                </div>
            </div>
            <div class="admin-table-wrap">
                <table class="admin-table admin-feature-table">
                    <thead>
                        <tr>
                            <th>Sản phẩm</th>
                            <th>SKU</th>
                            <th>Giá bán</th>
                            <th>Tồn kho</th>
                            <th>Trạng thái</th>
                            <th>Hành động</th>
                        </tr>
                    </thead>
                    <tbody>
                        <c:set var="hasVariants" value="${false}" />
                        <c:forEach var="p" items="${products}">
                            <c:forEach var="v" items="${p.variants}">
                                <c:set var="hasVariants" value="${true}" />
                                <tr>
                                    <td><strong class="admin-table-primary"><c:out value="${p.name}" /></strong></td>
                                    <td><span class="sku-code"><c:out value="${v.sku}" /></span></td>
                                    <td><fmt:formatNumber value="${v.price}" type="number" groupingUsed="true" /> đ</td>
                                    <td><strong class="stock-quantity">${v.stockQuantity}</strong><span class="stock-unit">sản phẩm</span></td>
                                    <td>
                                        <c:choose>
                                            <c:when test="${not v.active}">
                                                <span class="stock-state stock-state-disabled">Ngừng bán</span>
                                            </c:when>
                                            <c:when test="${v.stockQuantity == 0}">
                                                <span class="stock-state stock-state-out">Hết hàng</span>
                                            </c:when>
                                            <c:when test="${v.stockQuantity <= 5}">
                                                <span class="stock-state stock-state-low">Sắp hết</span>
                                            </c:when>
                                            <c:otherwise>
                                                <span class="stock-state stock-state-ok">Còn hàng</span>
                                            </c:otherwise>
                                        </c:choose>
                                    </td>
                                    <td>
                                        <a href="${pageContext.request.contextPath}/admin/products?editVariantId=${v.id}"
                                           class="btn btn-outline btn-sm">Cập nhật</a>
                                    </td>
                                </tr>
                            </c:forEach>
                        </c:forEach>
                        <c:if test="${not hasVariants}">
                            <tr><td colspan="6" class="admin-table-empty">Chưa có biến thể sản phẩm để quản lý tồn kho.</td></tr>
                        </c:if>
                    </tbody>
                </table>
            </div>
        </section>

        <section class="card-box">
            <h2>Danh sách sản phẩm</h2>
            <table class="admin-table">
                <thead>
                    <tr>
                        <th>ID</th>
                        <th>Ảnh</th>
                        <th>Tên sản phẩm</th>
                        <th>Hãng / Danh mục</th>
                        <th>Các biến thể (SKU / Giá / Trạng thái)</th>
                        <th>Hành động</th>
                    </tr>
                </thead>
                <tbody>
                    <c:choose>
                        <c:when test="${empty products}">
                            <tr><td colspan="6">Chưa có sản phẩm nào.</td></tr>
                        </c:when>
                        <c:otherwise>
                            <c:forEach var="p" items="${products}">
                                <tr>
                                    <td>${p.id}</td>
                                    <td>
                                        <c:if test="${not empty p.variants and not empty p.variants[0].productImages}">
                                            <img class="thumb-img"
                                                 src="${pageContext.request.contextPath}/picture/${p.variants[0].productImages[0].imageUrl}"
                                                 alt="<c:out value='${p.name}'/>">
                                        </c:if>
                                    </td>
                                    <td><c:out value="${p.name}" /></td>
                                    <td>
                                        <c:out value="${p.brand}" /><br>
                                        <small><c:out value="${p.category != null ? p.category.name : '-'}" /></small>
                                    </td>
                                    <td>
                                        <div class="variant-list">
                                            <c:forEach var="v" items="${p.variants}">
                                                <div class="variant-row">
                                                    <strong><c:out value="${v.sku}" /></strong>
                                                    <span class="variant-price">
                                                        <fmt:formatNumber value="${v.price}" type="number" groupingUsed="true" /> đ
                                                    </span>
                                                    <c:choose>
                                                        <c:when test="${not v.active}">
                                                            <span class="badge badge-off" style="text-align:center;">Ngừng bán</span>
                                                        </c:when>
                                                        <c:when test="${v.stockQuantity == 0}">
                                                            <span class="badge badge-off" style="text-align:center;">Hết hàng (0)</span>
                                                        </c:when>
                                                        <c:when test="${v.stockQuantity <= 5}">
                                                            <span class="badge" style="text-align:center; background:#fffbeb; color:#b45309; border-color:#fcd34d;">Sắp hết (${v.stockQuantity})</span>
                                                        </c:when>
                                                        <c:otherwise>
                                                            <span class="badge badge-on" style="text-align:center;">Còn hàng (${v.stockQuantity})</span>
                                                        </c:otherwise>
                                                    </c:choose>
                                                    <span class="variant-actions">
                                                        <a href="${pageContext.request.contextPath}/admin/products?editVariantId=${v.id}"
                                                           class="btn btn-outline btn-sm">Sửa</a>
                                                        <form action="${pageContext.request.contextPath}/admin/products" method="POST"
                                                              class="inline-form" onsubmit="return confirm('Xóa biến thể này?');">
                                                            <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                                                            <input type="hidden" name="action" value="deleteVariant">
                                                            <input type="hidden" name="variantId" value="${v.id}">
                                                            <button type="submit" class="btn btn-danger btn-sm">Xóa</button>
                                                        </form>
                                                    </span>
                                                </div>
                                            </c:forEach>
                                        </div>
                                    </td>
                                    <td>
                                        <div class="variant-actions">
                                            <a href="${pageContext.request.contextPath}/product?id=${p.id}"
                                               class="btn btn-outline btn-sm" target="_blank">Xem</a>
                                            <a href="${pageContext.request.contextPath}/admin/products?editProductId=${p.id}"
                                               class="btn btn-outline btn-sm">Sửa SP</a>
                                            <form action="${pageContext.request.contextPath}/admin/products" method="POST"
                                                  class="inline-form" onsubmit="return confirm('Xóa sản phẩm này?');">
                                                <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                                                <input type="hidden" name="action" value="deleteProduct">
                                                <input type="hidden" name="id" value="${p.id}">
                                                <button type="submit" class="btn btn-danger btn-sm">Xóa</button>
                                            </form>
                                        </div>
                                    </td>
                                </tr>
                            </c:forEach>
                        </c:otherwise>
                    </c:choose>
                </tbody>
            </table>
        </section>
    </main>
</div>

<script>
    function toggleProductType() {
        var type = document.getElementById('productType').value;
        document.getElementById('pcComponentFields').style.display = (type === 'PCComponent') ? 'grid' : 'none';
        document.getElementById('peripheralFields').style.display = (type === 'Peripheral') ? 'grid' : 'none';
    }
</script>
</body>
</html>
