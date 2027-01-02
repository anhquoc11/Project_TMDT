<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Quản lý kho | PCShop Admin</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/styles/admin.css?v=11">
</head>
<body class="admin-body">
<div class="admin-layout">
    <jsp:include page="/admin/_sidebar.jsp">
        <jsp:param name="active" value="inventory" />
    </jsp:include>

    <main class="admin-main">
        <div class="admin-topbar">
            <div>
                <h1>Quản lý kho hàng</h1>
                <p>Theo dõi tồn kho theo SKU, nhập / xuất / kiểm kê và tra cứu lịch sử biến động theo thời gian thực.</p>
            </div>
            <div class="inv-header-actions">
                <c:url var="csvExportUrl" value="/admin/inventory">
                    <c:param name="export" value="csv" />
                    <c:param name="q" value="${keyword}" />
                    <c:param name="categoryId" value="${selectedCategoryId}" />
                    <c:param name="status" value="${selectedStatus}" />
                    <c:param name="threshold" value="${threshold}" />
                </c:url>
                <a class="btn btn-outline btn-rounded" href="${csvExportUrl}">
                    Xuất CSV
                </a>
                <a class="btn btn-outline btn-rounded"
                   href="${pageContext.request.contextPath}/admin/products">
                    Sản phẩm
                </a>
                <button type="button" class="btn btn-primary-solid" id="btnOpenStockModal">
                    + Nhập / Xuất / Kiểm kê
                </button>
            </div>
        </div>

        <c:if test="${not empty successMsg}">
            <div class="alert-success"><c:out value="${successMsg}" /></div>
        </c:if>
        <c:if test="${not empty errorMsg}">
            <div class="alert-error"><c:out value="${errorMsg}" /></div>
        </c:if>

        <!-- KPI CARDS -->
        <section class="inv-kpi-grid">
            <a class="inv-kpi-card ${selectedStatus == 'all' and activeTab == 'stock' ? 'is-selected' : ''}"
               href="${pageContext.request.contextPath}/admin/inventory?status=all&amp;threshold=${threshold}">
                <span class="inv-kpi-label">Tổng SKU</span>
                <span class="inv-kpi-value"><fmt:formatNumber value="${stats.totalSkus}" type="number" groupingUsed="true" /></span>
                <span class="inv-kpi-sub">${stats.inactiveCount} SKU tạm ngừng bán</span>
            </a>

            <div class="inv-kpi-card">
                <span class="inv-kpi-label">Tổng số lượng tồn</span>
                <span class="inv-kpi-value"><fmt:formatNumber value="${stats.totalUnits}" type="number" groupingUsed="true" /></span>
                <span class="inv-kpi-sub">Sản phẩm đang kinh doanh</span>
            </div>

            <a class="inv-kpi-card ${selectedStatus == 'low_stock' and activeTab == 'stock' ? 'is-selected' : ''}"
               href="${pageContext.request.contextPath}/admin/inventory?status=low_stock&amp;threshold=${threshold}">
                <span class="inv-kpi-label">Sắp hết hàng</span>
                <span class="inv-kpi-value warn"><fmt:formatNumber value="${stats.lowStockCount}" type="number" groupingUsed="true" /></span>
                <span class="inv-kpi-sub">Tồn từ 1 đến ${threshold} sản phẩm</span>
            </a>

            <a class="inv-kpi-card ${selectedStatus == 'out_of_stock' and activeTab == 'stock' ? 'is-selected' : ''}"
               href="${pageContext.request.contextPath}/admin/inventory?status=out_of_stock&amp;threshold=${threshold}">
                <span class="inv-kpi-label">Hết hàng</span>
                <span class="inv-kpi-value danger"><fmt:formatNumber value="${stats.outOfStockCount}" type="number" groupingUsed="true" /></span>
                <span class="inv-kpi-sub">Cần nhập thêm ngay</span>
            </a>

            <div class="inv-kpi-card">
                <span class="inv-kpi-label">Giá trị tồn kho</span>
                <span class="inv-kpi-value accent">
                    <fmt:formatNumber value="${stats.inventoryValue}" type="number" maxFractionDigits="0" groupingUsed="true" /> đ
                </span>
                <span class="inv-kpi-sub">Tính theo giá bán hiện hành</span>
            </div>
        </section>

        <section class="panel-card">
            <!-- TABS -->
            <nav class="inv-tabs" role="tablist">
                <a class="inv-tab ${activeTab == 'stock' ? 'active' : ''}"
                   href="${pageContext.request.contextPath}/admin/inventory?tab=stock&amp;threshold=${threshold}">
                    Tồn kho theo SKU
                    <span class="inv-tab-count">${variants.size()}</span>
                </a>
                <a class="inv-tab ${activeTab == 'history' ? 'active' : ''}"
                   href="${pageContext.request.contextPath}/admin/inventory?tab=history&amp;threshold=${threshold}">
                    Lịch sử nhập / xuất kho
                    <span class="inv-tab-count">${transactions.size()}</span>
                </a>
            </nav>

            <!-- TAB 1: TỒN KHO THEO SKU -->
            <c:if test="${activeTab == 'stock'}">
                <form class="inv-filter-bar" method="GET" action="${pageContext.request.contextPath}/admin/inventory">
                    <input type="hidden" name="tab" value="stock">
                    <div class="inv-filter-field grow">
                        <label for="q">Tìm kiếm</label>
                        <input type="text" id="q" name="q" value="<c:out value='${keyword}'/>"
                               placeholder="Nhập tên sản phẩm, hãng hoặc SKU...">
                    </div>
                    <div class="inv-filter-field">
                        <label for="categoryId">Danh mục</label>
                        <select id="categoryId" name="categoryId">
                            <option value="0">Tất cả danh mục</option>
                            <c:forEach var="cat" items="${categories}">
                                <option value="${cat.id}" ${selectedCategoryId == cat.id ? 'selected' : ''}>
                                    <c:out value="${cat.name}" />
                                </option>
                            </c:forEach>
                        </select>
                    </div>
                    <div class="inv-filter-field">
                        <label for="status">Trạng thái kho</label>
                        <select id="status" name="status">
                            <option value="all" ${selectedStatus == 'all' ? 'selected' : ''}>Tất cả</option>
                            <option value="in_stock" ${selectedStatus == 'in_stock' ? 'selected' : ''}>Còn hàng</option>
                            <option value="low_stock" ${selectedStatus == 'low_stock' ? 'selected' : ''}>Sắp hết</option>
                            <option value="out_of_stock" ${selectedStatus == 'out_of_stock' ? 'selected' : ''}>Hết hàng</option>
                            <option value="inactive" ${selectedStatus == 'inactive' ? 'selected' : ''}>Ngừng bán</option>
                        </select>
                    </div>
                    <div class="inv-filter-field" style="min-width: 110px; max-width: 120px;">
                        <label for="threshold">Ngưỡng cảnh báo</label>
                        <input type="number" id="threshold" name="threshold" min="1" max="100" value="${threshold}">
                    </div>
                    <button type="submit" class="btn btn-primary-solid" style="height: 36px;">Lọc</button>
                    <a href="${pageContext.request.contextPath}/admin/inventory" class="btn btn-outline btn-rounded" style="height: 36px; display: inline-flex; align-items: center;">Đặt lại</a>
                </form>

                <div class="admin-table-wrap">
                    <table class="admin-table admin-feature-table">
                        <thead>
                        <tr>
                            <th>Sản phẩm</th>
                            <th>SKU</th>
                            <th style="text-align: right;">Đơn giá</th>
                            <th>Tồn kho</th>
                            <th style="text-align: right;">Giá trị tồn</th>
                            <th>Trạng thái</th>
                            <th>Thao tác nhanh</th>
                        </tr>
                        </thead>
                        <tbody>
                        <c:choose>
                            <c:when test="${empty variants}">
                                <tr>
                                    <td colspan="7" class="admin-table-empty">
                                        Không tìm thấy SKU nào phù hợp với bộ lọc hiện tại.
                                    </td>
                                </tr>
                            </c:when>
                            <c:otherwise>
                                <c:forEach var="v" items="${variants}">
                                    <tr>
                                        <td>
                                            <div class="inv-product-cell">
                                                <c:choose>
                                                    <c:when test="${not empty v.productImages}">
                                                        <img class="inv-product-thumb"
                                                             src="${pageContext.request.contextPath}/picture/${v.productImages[0].imageUrl}"
                                                             alt="<c:out value='${v.product.name}'/>">
                                                    </c:when>
                                                    <c:otherwise>
                                                        <span class="inv-product-thumb-placeholder">NO IMG</span>
                                                    </c:otherwise>
                                                </c:choose>
                                                <div class="inv-product-meta">
                                                    <strong class="admin-table-primary"><c:out value="${v.product.name}" /></strong>
                                                    <span class="inv-product-sub">
                                                        <c:out value="${empty v.product.brand ? '-' : v.product.brand}" />
                                                        &middot;
                                                        <c:out value="${v.product.category != null ? v.product.category.name : 'Chưa phân loại'}" />
                                                        <c:if test="${not empty v.attributes}">
                                                            &middot; <c:out value="${v.attributes}" />
                                                        </c:if>
                                                    </span>
                                                </div>
                                            </div>
                                        </td>
                                        <td><span class="sku-code"><c:out value="${v.sku}" /></span></td>
                                        <td style="text-align: right; white-space: nowrap;">
                                            <fmt:formatNumber value="${v.price}" type="number" maxFractionDigits="0" groupingUsed="true" /> đ
                                        </td>
                                        <td>
                                            <div>
                                                <strong class="stock-quantity">${v.stockQuantity}</strong>
                                                <span class="stock-unit">sp</span>
                                            </div>
                                            <c:set var="barPct" value="${v.stockQuantity >= 20 ? 100 : (v.stockQuantity * 5)}" />
                                            <c:set var="barClass" value="${v.stockQuantity == 0 ? 'out' : (v.stockQuantity <= threshold ? 'low' : 'ok')}" />
                                            <div class="inv-stock-bar-wrap">
                                                <div class="inv-stock-bar ${barClass}" style="width: ${barPct}%;"></div>
                                            </div>
                                        </td>
                                        <td style="text-align: right; white-space: nowrap;">
                                            <fmt:formatNumber value="${v.price * v.stockQuantity}" type="number" maxFractionDigits="0" groupingUsed="true" /> đ
                                        </td>
                                        <td>
                                            <c:choose>
                                                <c:when test="${not v.active}">
                                                    <span class="stock-state stock-state-disabled">Ngừng bán</span>
                                                </c:when>
                                                <c:when test="${v.stockQuantity == 0}">
                                                    <span class="stock-state stock-state-out">Hết hàng</span>
                                                </c:when>
                                                <c:when test="${v.stockQuantity <= threshold}">
                                                    <span class="stock-state stock-state-low">Sắp hết</span>
                                                </c:when>
                                                <c:otherwise>
                                                    <span class="stock-state stock-state-ok">Còn hàng</span>
                                                </c:otherwise>
                                            </c:choose>
                                        </td>
                                        <td>
                                            <div class="inv-actions">
                                                <button type="button" class="btn-inv btn-inv-import js-open-movement"
                                                        data-variant-id="${v.id}"
                                                        data-sku="<c:out value='${v.sku}'/>"
                                                        data-stock="${v.stockQuantity}"
                                                        data-type="IMPORT">+ Nhập</button>
                                                <button type="button" class="btn-inv btn-inv-export js-open-movement"
                                                        data-variant-id="${v.id}"
                                                        data-sku="<c:out value='${v.sku}'/>"
                                                        data-stock="${v.stockQuantity}"
                                                        data-type="EXPORT">- Xuất</button>
                                                <button type="button" class="btn-inv btn-inv-adjust js-open-movement"
                                                        data-variant-id="${v.id}"
                                                        data-sku="<c:out value='${v.sku}'/>"
                                                        data-stock="${v.stockQuantity}"
                                                        data-type="ADJUSTMENT">Kiểm kê</button>
                                                <a class="btn-inv btn-inv-neutral"
                                                   href="${pageContext.request.contextPath}/admin/inventory?tab=history&amp;variantId=${v.id}"
                                                   title="Xem lịch sử biến động SKU này">Lịch sử</a>
                                                <form action="${pageContext.request.contextPath}/admin/inventory" method="POST" class="inline-form">
                                                    <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                                                    <input type="hidden" name="action" value="toggleVariantActive">
                                                    <input type="hidden" name="variantId" value="${v.id}">
                                                    <button type="submit" class="btn-inv btn-inv-neutral">
                                                        ${v.active ? 'Ngừng' : 'Mở bán'}
                                                    </button>
                                                </form>
                                            </div>
                                        </td>
                                    </tr>
                                </c:forEach>
                            </c:otherwise>
                        </c:choose>
                        </tbody>
                    </table>
                </div>
            </c:if>

            <!-- TAB 2: LỊCH SỬ NHẬP / XUẤT KHO -->
            <c:if test="${activeTab == 'history'}">
                <form class="inv-filter-bar" method="GET" action="${pageContext.request.contextPath}/admin/inventory">
                    <input type="hidden" name="tab" value="history">
                    <input type="hidden" name="threshold" value="${threshold}">
                    <div class="inv-filter-field grow">
                        <label for="hq">Tìm trong nhật ký</label>
                        <input type="text" id="hq" name="hq" value="<c:out value='${historyQuery}'/>"
                               placeholder="SKU, tên sản phẩm, mã phiếu/đơn, ghi chú, người thực hiện...">
                    </div>
                    <div class="inv-filter-field">
                        <label for="type">Loại biến động</label>
                        <select id="type" name="type">
                            <option value="">Tất cả loại</option>
                            <c:forEach var="t" items="${transactionTypes}">
                                <option value="${t.name()}" ${selectedType == t.name() ? 'selected' : ''}>
                                    <c:out value="${t.displayName}" />
                                </option>
                            </c:forEach>
                        </select>
                    </div>
                    <c:if test="${historyVariantId > 0}">
                        <input type="hidden" name="variantId" value="${historyVariantId}">
                    </c:if>
                    <button type="submit" class="btn btn-primary-solid" style="height: 36px;">Lọc</button>
                    <a href="${pageContext.request.contextPath}/admin/inventory?tab=history&amp;threshold=${threshold}"
                       class="btn btn-outline btn-rounded" style="height: 36px; display: inline-flex; align-items: center;">Đặt lại</a>
                </form>

                <div class="admin-table-wrap">
                    <table class="admin-table admin-feature-table">
                        <thead>
                        <tr>
                            <th>Thời gian</th>
                            <th>Loại biến động</th>
                            <th>Sản phẩm / SKU</th>
                            <th>Biến động tồn kho</th>
                            <th>Mã tham chiếu</th>
                            <th>Ghi chú</th>
                            <th>Người thực hiện</th>
                        </tr>
                        </thead>
                        <tbody>
                        <c:choose>
                            <c:when test="${empty transactions}">
                                <tr>
                                    <td colspan="7" class="admin-table-empty">
                                        Chưa có lịch sử nhập/xuất kho nào. Các thao tác nhập, xuất, kiểm kê, đặt đơn và hủy đơn sẽ tự động được ghi nhận tại đây.
                                    </td>
                                </tr>
                            </c:when>
                            <c:otherwise>
                                <c:forEach var="tx" items="${transactions}">
                                    <tr>
                                        <td style="white-space: nowrap; color: #475569; font-size: 0.8rem;">
                                            <fmt:formatDate value="${tx.createdAt}" pattern="dd/MM/yyyy HH:mm" />
                                        </td>
                                        <td>
                                            <span class="txn-badge txn-badge-${tx.type.cssKey}">
                                                <c:out value="${tx.type.displayName}" />
                                            </span>
                                        </td>
                                        <td>
                                            <div class="inv-product-meta">
                                                <strong class="admin-table-primary"><c:out value="${empty tx.productName ? 'Sản phẩm đã xóa' : tx.productName}" /></strong>
                                                <span><span class="sku-code"><c:out value="${tx.sku}" /></span></span>
                                            </div>
                                        </td>
                                        <td>
                                            <div class="inv-flow-text">
                                                <span>${tx.quantityBefore}</span>
                                                <span class="inv-flow-arrow">&rarr;</span>
                                                <strong>${tx.quantityAfter}</strong>
                                                <span class="${tx.quantityChange >= 0 ? 'delta-pos' : 'delta-neg'}">
                                                    (${tx.quantityChange >= 0 ? '+' : ''}${tx.quantityChange})
                                                </span>
                                            </div>
                                        </td>
                                        <td>
                                            <c:choose>
                                                <c:when test="${not empty tx.referenceCode}">
                                                    <span class="inv-ref-code"><c:out value="${tx.referenceCode}" /></span>
                                                </c:when>
                                                <c:otherwise><span style="color:#94a3b8;">-</span></c:otherwise>
                                            </c:choose>
                                        </td>
                                        <td style="max-width: 260px; color: #475569; font-size: 0.82rem;">
                                            <c:out value="${empty tx.note ? '-' : tx.note}" />
                                        </td>
                                        <td style="white-space: nowrap; font-size: 0.82rem; font-weight: 600; color: #334155;">
                                            <c:out value="${empty tx.performedBy ? 'Hệ thống' : tx.performedBy}" />
                                        </td>
                                    </tr>
                                </c:forEach>
                            </c:otherwise>
                        </c:choose>
                        </tbody>
                    </table>
                </div>
            </c:if>
        </section>
    </main>
</div>

<!-- MODAL NHẬP / XUẤT / KIỂM KÊ -->
<div class="inv-modal-backdrop" id="stockModal" hidden>
    <div class="inv-modal" role="dialog" aria-modal="true" aria-labelledby="stockModalTitle">
        <div class="inv-modal-header">
            <h3 id="stockModalTitle">Điều chỉnh tồn kho</h3>
            <button type="button" class="inv-modal-close" id="btnCloseStockModal" aria-label="Đóng">&times;</button>
        </div>
        <form action="${pageContext.request.contextPath}/admin/inventory" method="POST" id="stockMovementForm">
            <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
            <input type="hidden" name="action" value="stockMovement">
            <input type="hidden" name="tab" value="${activeTab}">

            <div class="inv-modal-body">
                <div class="form-group">
                    <label for="mVariantId">Sản phẩm / SKU *</label>
                    <select id="mVariantId" name="variantId" required>
                        <c:forEach var="av" items="${allVariants}">
                            <option value="${av.id}" data-stock="${av.stockQuantity}" data-sku="<c:out value='${av.sku}'/>">
                                <c:out value="${av.sku}" /> — <c:out value="${av.product.name}" /> (Tồn: ${av.stockQuantity})
                            </option>
                        </c:forEach>
                    </select>
                </div>

                <div class="form-grid">
                    <div class="form-group">
                        <label for="mType">Loại thao tác *</label>
                        <select id="mType" name="type" required>
                            <option value="IMPORT">Nhập kho (+)</option>
                            <option value="EXPORT">Xuất kho (-)</option>
                            <option value="ADJUSTMENT">Kiểm kê (đặt lại số lượng)</option>
                        </select>
                    </div>
                    <div class="form-group">
                        <label for="mQuantity" id="mQuantityLabel">Số lượng nhập *</label>
                        <input type="number" id="mQuantity" name="quantity" min="1" value="1" required>
                    </div>
                </div>

                <div class="inv-preview-box" id="stockPreviewBox">
                    <span>Tồn kho hiện tại: <strong id="previewBefore">0</strong></span>
                    <span class="inv-flow-arrow">&rarr;</span>
                    <span>Sau cập nhật: <strong id="previewAfter">0</strong></span>
                </div>

                <div class="form-group" style="margin-top: 12px;">
                    <label for="mReferenceCode">Mã phiếu / Tham chiếu (tùy chọn)</label>
                    <input type="text" id="mReferenceCode" name="referenceCode" maxlength="80"
                           placeholder="VD: PN-20261231, PX-001, KK-T12">
                </div>

                <div class="form-group">
                    <label for="mNote">Ghi chú / Lý do</label>
                    <textarea id="mNote" name="note" rows="2"
                              placeholder="VD: Nhập hàng từ nhà phân phối, xuất bảo hành, kiểm kê cuối tháng..."></textarea>
                </div>
            </div>

            <div class="inv-modal-footer">
                <button type="button" class="btn btn-outline btn-rounded" id="btnCancelStockModal">Hủy</button>
                <button type="submit" class="btn btn-primary-solid" id="btnSubmitStockModal">Xác nhận cập nhật</button>
            </div>
        </form>
    </div>
</div>

<script>
    (function () {
        const modal = document.getElementById('stockModal');
        const openBtn = document.getElementById('btnOpenStockModal');
        const closeBtn = document.getElementById('btnCloseStockModal');
        const cancelBtn = document.getElementById('btnCancelStockModal');
        const variantSelect = document.getElementById('mVariantId');
        const typeSelect = document.getElementById('mType');
        const qtyInput = document.getElementById('mQuantity');
        const qtyLabel = document.getElementById('mQuantityLabel');
        const previewBox = document.getElementById('stockPreviewBox');
        const previewBefore = document.getElementById('previewBefore');
        const previewAfter = document.getElementById('previewAfter');
        const submitBtn = document.getElementById('btnSubmitStockModal');
        const titleEl = document.getElementById('stockModalTitle');

        function getCurrentStock() {
            const opt = variantSelect.options[variantSelect.selectedIndex];
            return opt ? parseInt(opt.getAttribute('data-stock') || '0', 10) : 0;
        }

        function updatePreview() {
            const before = getCurrentStock();
            const type = typeSelect.value;
            const rawQty = parseInt(qtyInput.value || '0', 10);
            const qty = isNaN(rawQty) ? 0 : rawQty;

            let after = before;
            if (type === 'IMPORT') {
                titleEl.textContent = 'Nhập kho sản phẩm';
                qtyLabel.textContent = 'Số lượng nhập *';
                qtyInput.min = '1';
                after = before + qty;
            } else if (type === 'EXPORT') {
                titleEl.textContent = 'Xuất kho sản phẩm';
                qtyLabel.textContent = 'Số lượng xuất *';
                qtyInput.min = '1';
                after = before - qty;
            } else {
                titleEl.textContent = 'Kiểm kê / Điều chỉnh tồn kho';
                qtyLabel.textContent = 'Số lượng thực tế *';
                qtyInput.min = '0';
                after = qty;
            }

            previewBefore.textContent = String(before);
            previewAfter.textContent = String(after);

            const invalid = (type !== 'ADJUSTMENT' && qty <= 0)
                || (type === 'ADJUSTMENT' && qty < 0)
                || after < 0
                || (type === 'ADJUSTMENT' && after === before);

            previewBox.classList.toggle('is-error', after < 0);
            submitBtn.disabled = invalid || variantSelect.options.length === 0;
        }

        function openModal(variantId, type) {
            if (variantId) {
                variantSelect.value = String(variantId);
            }
            if (type) {
                typeSelect.value = type;
            }
            const before = getCurrentStock();
            if (typeSelect.value === 'ADJUSTMENT') {
                qtyInput.value = String(before);
            } else {
                qtyInput.value = '1';
            }
            modal.hidden = false;
            updatePreview();
            qtyInput.focus();
            qtyInput.select();
        }

        function closeModal() {
            modal.hidden = true;
        }

        if (openBtn) {
            openBtn.addEventListener('click', function () {
                openModal(null, 'IMPORT');
            });
        }
        if (closeBtn) closeBtn.addEventListener('click', closeModal);
        if (cancelBtn) cancelBtn.addEventListener('click', closeModal);

        modal.addEventListener('click', function (e) {
            if (e.target === modal) closeModal();
        });
        document.addEventListener('keydown', function (e) {
            if (e.key === 'Escape' && !modal.hidden) closeModal();
        });

        document.querySelectorAll('.js-open-movement').forEach(function (btn) {
            btn.addEventListener('click', function () {
                openModal(btn.getAttribute('data-variant-id'), btn.getAttribute('data-type'));
            });
        });

        variantSelect.addEventListener('change', function () {
            if (typeSelect.value === 'ADJUSTMENT') {
                qtyInput.value = String(getCurrentStock());
            }
            updatePreview();
        });
        typeSelect.addEventListener('change', function () {
            if (typeSelect.value === 'ADJUSTMENT') {
                qtyInput.value = String(getCurrentStock());
            } else if (parseInt(qtyInput.value || '0', 10) <= 0) {
                qtyInput.value = '1';
            }
            updatePreview();
        });
        qtyInput.addEventListener('input', updatePreview);

        updatePreview();
    })();
</script>
</body>
</html>
